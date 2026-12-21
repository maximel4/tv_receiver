package fr.a850.tnt

import fr.a850.tnt.driver.Stats
import fr.a850.tnt.driver.UsbTimeoutException
import fr.a850.tnt.ts.GENRES
import fr.a850.tnt.ts.Mux
import fr.a850.tnt.ts.TsAligner
import fr.a850.tnt.usb.OpenStick
import fr.a850.tnt.usb.StickPort
import fr.a850.tnt.usb.TsSource
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.TimeUnit

/**
 * Gestion de la clé pour l'interface : un seul fil la pilote (un seul tuner) — port de
 * a850/receiver.py. Trois activités, par ordre de priorité :
 *   1. flux : un multiplex verrouillé, son TS diffusé à des abonnés (un par lecteur) ;
 *   2. scan : recherche des chaînes canal par canal ;
 *   3. surveillance : rotation sur les canaux choisis, mesures et historique.
 */
class DemodHung : Exception()

class Subscriber(val sid: Int, val ch: Int) {
    companion object {
        val END = ByteArray(0)
    }

    val q = ArrayBlockingQueue<ByteArray>(600)   // ~3 s de flux
    @Volatile var dropped = 0

    fun push(b: ByteArray) {
        if (b === END) {                         // la fin doit toujours passer
            if (!q.offer(END)) { q.clear(); q.offer(END) }
            return
        }
        if (!q.offer(b)) dropped++
    }
}

data class Measure(
    val ch: Int, val t: Double, val lock: Boolean, val signal: Boolean, val dbm: Double?,
    val agc: Pair<Int, Int>?, var cnr: Double?, var cnRequired: Double?, var margin: Double?,
    var ber: Double?, val ucbTotal: Long, var tps: JSONObject?,
) {
    fun toJson(): JSONObject = jobj(
        "ch" to ch, "mhz" to Tnt.ch2mhz(ch).toDouble(), "t" to t, "lock" to lock, "signal" to signal,
        "dbm" to dbm, "agc" to agc?.let { JSONArray(listOf(it.first, it.second)) }, "cnr" to cnr,
        "cn_required" to cnRequired, "margin" to margin, "ber" to ber, "ucb_total" to ucbTotal, "tps" to tps,
    )
}

private fun now(): Double = System.currentTimeMillis() / 1000.0
private fun sleep(s: Double) = Thread.sleep((s * 1000).toLong())

class Receiver(private val port: StickPort, private val dir: File, private val log: (String) -> Unit) {
    private val lock = Object()
    private val channelsFile = File(dir, "channels.json")
    private val epgFile = File(dir, "epg.json")

    @Volatile private var stick: OpenStick? = null
    @Volatile var error: String? = null; private set
    @Volatile var running = true

    // surveillance
    @Volatile private var monitorOn = false
    @Volatile private var monitorChannels: List<Int> = Tnt.SITES.getValue("mans").second.keys.sorted()
    @Volatile private var monitorDwell = 6.0
    private val measures = HashMap<Int, Measure>()
    private val history = HashMap<Int, ArrayDeque<JSONArray>>()
    @Volatile private var measuring: Int? = null

    // flux
    private val subs = HashSet<Subscriber>()
    @Volatile private var wantCh: Int? = null
    @Volatile private var streamCh: Int? = null
    @Volatile private var streamError: String? = null
    @Volatile private var reader: TsSource? = null
    private var bcast: Thread? = null
    private var noSubSince: Double? = null
    @Volatile private var streamMux: Mux? = null
    @Volatile private var streamRate = 0.0

    // scan
    @Volatile private var scanReq: List<Int>? = null
    private var scanRunning = false
    private var scanDone = 0
    private var scanTotal = 0
    private var scanCurrent: Int? = null
    private val scanLog = ArrayList<String>()

    // chaînes et guide : sid -> (event_id -> événement JSON, [en cours, suivant])
    var channels: MutableList<Channel> = ChannelStore.load(channelsFile); private set
    private val epg = HashMap<Int, Pair<HashMap<Int, JSONObject>, Array<Int?>>>()
    @Volatile private var tunedCh: Int? = null

    // détection du démod figé et attente du rebranchement
    private val lastLock = HashMap<Int, Double>()
    private var dead = 0
    private var hungId: String? = null

    private val thread = Thread(::run, "receiver").apply { isDaemon = true }

    init {
        loadEpg()
    }

    // ================================================================== persistance
    private fun loadEpg() {
        try {
            val o = JSONObject(epgFile.readText(Charsets.UTF_8))
            for (k in o.keys()) {
                val e = o.getJSONObject(k)
                val evs = HashMap<Int, JSONObject>()
                val eo = e.getJSONObject("events")
                for (id in eo.keys()) evs[id.toInt()] = eo.getJSONObject(id)
                val pf = e.optJSONArray("pf")
                val p = arrayOfNulls<Int>(2)
                if (pf != null) for (i in 0..1) if (!pf.isNull(i)) p[i] = pf.getInt(i)
                epg[k.toInt()] = evs to p
            }
        } catch (_: Exception) {
        }
    }

    private fun save() {
        val (chs, o) = synchronized(lock) {
            val o = JSONObject()
            for ((sid, e) in epg) {
                val evs = JSONObject()
                for ((id, v) in e.first) evs.put(id.toString(), v)
                o.put(sid.toString(), JSONObject().put("events", evs)
                    .put("pf", JSONArray(e.second.map { it ?: JSONObject.NULL })))
            }
            channels.toList() to o
        }
        try {
            ChannelStore.save(channelsFile, chs)
            epgFile.writeText(o.toString(), Charsets.UTF_8)
        } catch (e: Exception) {
            log("enregistrement : $e")
        }
    }

    private fun evJson(ev: fr.a850.tnt.ts.Event): JSONObject = jobj(
        "id" to ev.eventId, "start" to ev.start, "duration" to ev.duration, "title" to ev.title,
        "text" to ev.text, "genre" to ev.genre?.let { GENRES[it] },
    )

    /** À appeler depuis le fil qui alimente `mux` (pas d'accès concurrent à ses tables). */
    private fun mergeEpg(mux: Mux) {
        val t = now()
        synchronized(lock) {
            // la NIT de chaque multiplex donne les numéros de TOUTES les chaînes du réseau
            var changed = false
            for (c in channels) {
                val n = mux.lcn[c.sid]
                if (n != null && c.lcn != n) { c.lcn = n; changed = true }
            }
            if (changed) channels.sortWith(Channel.ORDER)
            for ((sid, evs) in mux.events) {
                val e = epg.getOrPut(sid) { HashMap<Int, JSONObject>() to arrayOfNulls(2) }
                for (ev in evs.values) {
                    val s = ev.start
                    if (s != null && s + ev.duration > t - 3600) e.first[ev.eventId] = evJson(ev)
                }
                mux.pf[sid]?.let { e.second[0] = it[0]; e.second[1] = it[1] }
                // ménage : événements finis depuis plus d'une heure
                e.first.values.removeAll { v -> v.isNull("start") || v.getLong("start") + v.getInt("duration") <= t - 3600 }
            }
        }
    }

    // ================================================================== API (fils HTTP)
    fun start() = thread.start()

    fun setMonitor(chs: List<Int>?, dwell: Double?, on: Boolean?) {
        synchronized(lock) {
            if (chs != null) monitorChannels = chs.filter { it in 21..69 }.toSortedSet().toList()
            if (dwell != null) monitorDwell = dwell.coerceIn(3.0, 30.0)
            if (on != null) monitorOn = on
        }
    }

    fun requestScan(chs: List<Int>) {
        synchronized(lock) { scanReq = chs.toSortedSet().toList() }
    }

    fun channelFor(sid: Int): Channel? = synchronized(lock) { channels.firstOrNull { it.sid == sid } }

    fun channelList(): List<Channel> = synchronized(lock) { channels.toList() }

    fun subscribe(sid: Int): Subscriber {
        val c = channelFor(sid) ?: throw NoSuchElementException("$sid")
        val s = Subscriber(sid, c.channel)
        synchronized(lock) {
            subs += s
            wantCh = c.channel
            noSubSince = null
            streamError = null
        }
        return s
    }

    fun unsubscribe(s: Subscriber) {
        synchronized(lock) {
            subs -= s
            if (subs.isEmpty()) noSubSince = now()
        }
    }

    fun stopStream() {
        synchronized(lock) {
            for (s in subs) s.push(Subscriber.END)
            subs.clear()
            noSubSince = now() - 60
        }
    }

    fun epgFor(sid: Int): List<JSONObject> = synchronized(lock) {
        epg[sid]?.first?.values?.sortedBy { if (it.isNull("start")) 0L else it.getLong("start") } ?: emptyList()
    }

    fun nowNext(sid: Int): Pair<JSONObject?, JSONObject?> {
        val evs = epgFor(sid).filter { !it.isNull("start") }
        val t = now()
        val cur = evs.firstOrNull { it.getLong("start") <= t && t < it.getLong("start") + it.getInt("duration") }
        val nxt = evs.firstOrNull { it.getLong("start") > t }
        return cur to nxt
    }

    fun state(): JSONObject = synchronized(lock) {
        val activity = when {
            streamCh != null -> "flux"
            scanRunning -> "scan"
            monitorOn && monitorChannels.isNotEmpty() -> "surveillance"
            else -> "repos"
        }
        val ms = JSONObject()
        for ((k, v) in measures) ms.put(k.toString(), v.toJson())
        val hs = JSONObject()
        for ((k, v) in history) hs.put(k.toString(), JSONArray(v))
        jobj(
            "device" to jobj("ok" to (stick != null && error == null), "error" to error, "tuned" to tunedCh),
            "activity" to activity,
            "monitor" to jobj("on" to monitorOn, "channels" to JSONArray(monitorChannels), "dwell" to monitorDwell,
                "measuring" to measuring, "measures" to ms, "history" to hs),
            "stream" to jobj("ch" to streamCh, "want" to wantCh, "error" to streamError, "viewers" to subs.size,
                "rate" to streamRate, "sids" to JSONArray(subs.map { it.sid }.toSortedSet().toList())),
            "scan" to jobj("running" to scanRunning, "done" to scanDone, "total" to scanTotal,
                "current" to scanCurrent, "log" to JSONArray(scanLog.takeLast(30))),
            "sites" to Tnt.sitesJson(),
        )
    }

    // ================================================================== mesures
    private fun tpsJson(st: Stats): JSONObject? = st.tps?.let {
        jobj("mode" to it.mode, "garde" to it.garde, "hiérarchie" to it.hierarchie, "modulation" to it.modulation,
            "bande" to it.bande, "fec_hp" to it.fecHp, "fec_lp" to it.fecLp)
    }

    private fun measure(ch: Int): Measure {
        val st = stick!!.dev.status()
        val req = st.tps?.let { Tnt.CN_REQUIRED[it.modulation to it.fecHp] }
        val cnr = st.cnrDb
        val m = Measure(ch, now(), st.hasLock, st.hasSignal, st.strengthDbm, st.agc, cnr, req,
            if (cnr != null && req != null) cnr - req else null, st.ber, st.ucbTotal, tpsJson(st))
        synchronized(lock) {
            val prev = measures[ch]
            // garde la dernière valeur connue
            if (prev != null && m.signal && prev.t > m.t - 30) {
                if (m.cnr == null) m.cnr = prev.cnr
                if (m.ber == null) m.ber = prev.ber
                if (m.margin == null) m.margin = prev.margin
                if (m.cnRequired == null) m.cnRequired = prev.cnRequired
                if (m.tps == null) m.tps = prev.tps
            }
            measures[ch] = m
        }
        return m
    }

    private fun record(m: Measure) {
        synchronized(lock) {
            val h = history.getOrPut(m.ch) { ArrayDeque() }
            h.addLast(JSONArray().put(Math.round(m.t * 10) / 10.0).put(m.dbm ?: JSONObject.NULL)
                .put(m.cnr ?: JSONObject.NULL).put(m.lock).put(m.ber ?: JSONObject.NULL))
            while (h.size > 240) h.removeFirst()
        }
    }

    private fun tune(ch: Int, timeout: Double = 3.5, preemptible: Boolean = true): Boolean {
        val dev = stick!!.dev
        log("réglage C$ch")
        dev.tune(Tnt.ch2hz(ch))
        tunedCh = ch
        val tEnd = now() + timeout
        var signal = false
        var dbm: Double? = null
        while (now() < tEnd) {
            val st = dev.status()
            signal = signal || st.hasSignal
            if (st.strengthDbm != null) dbm = st.strengthDbm
            if (st.hasLock) {
                lastLock[ch] = now()
                dead = 0
                return true
            }
            if (preemptible && preempted()) return false
            sleep(0.2)
        }
        // Aucune porteuse sur un canal qui verrouillait : démod figé ?
        // (niveau correct exigé : une antenne débranchée n'est pas un démod figé)
        val known = now() - (lastLock[ch] ?: 0.0) < 1800 || synchronized(lock) { channels.any { it.channel == ch } }
        val d = dbm
        if (!signal && known && d != null && d > -70) {
            dead++
            log("C$ch : plus de porteuse ($dead/3)")
            if (dead >= 3) throw DemodHung()
        } else if (signal) {
            dead = 0
        }
        return false
    }

    private fun preempted(): Boolean = wantCh != null && streamCh != wantCh

    // ================================================================== fil principal
    private fun open(): Boolean {
        val p = port.present()
        if (p == null) {
            error = if (hungId == null) "Clé A850 absente : la (re)brancher"
            else "Démodulateur figé : clé débranchée, la rebrancher"
            if (hungId != null) hungId = "débranchée"
            return false
        }
        val (id, perm) = p
        if (hungId != null && hungId == id) return false     // même branchement : pas rebranchée
        if (!perm) {
            error = "Autoriser l'accès à la clé USB (fenêtre Android)"
            port.requestPermission()
            return false
        }
        var s: OpenStick? = null
        try {
            s = port.open(log)
            s.dev.open()
        } catch (e: Exception) {
            try { s?.close?.invoke() } catch (_: Exception) {}
            error = "ouverture de la clé : ${e.message}"
            log(error!!)
            return false
        }
        stick = s
        error = null; hungId = null; dead = 0; tunedCh = null
        log("clé ouverte ($id)")
        return true
    }

    private fun dropDevice(msg: String) {
        log(msg)
        error = msg
        synchronized(lock) {
            for (s in subs) s.push(Subscriber.END)
            subs.clear()
            wantCh = null
        }
        reader?.let { try { it.stop() } catch (_: Exception) {} }
        reader = null
        streamCh = null; measuring = null; streamRate = 0.0
        synchronized(lock) { if (scanRunning) scanLog += "interrompu : $msg" }
        hungId = stick?.id ?: "?"
        try { stick?.close?.invoke() } catch (_: Exception) {}
        stick = null
    }

    fun close() {
        running = false
        thread.join(3000)
        try {
            reader?.stop()
            stick?.dev?.close()
        } catch (_: Exception) {
        }
        try { stick?.close?.invoke() } catch (_: Exception) {}
        stick = null
    }

    private fun run() {
        var rr = 0
        while (running) {
            if (stick == null) {
                if (!open()) { sleep(2.0); continue }
            }
            try {
                when {
                    wantCh != null || streamCh != null -> streamTick()
                    scanReq != null -> doScan()
                    monitorOn && monitorChannels.isNotEmpty() -> {
                        val chs = monitorChannels
                        val ch = chs[rr % chs.size]
                        rr++
                        monitorOne(ch, single = chs.size == 1)
                    }
                    else -> { measuring = null; sleep(0.2) }
                }
            } catch (_: DemodHung) {
                dropDevice("Démodulateur figé (plus aucune porteuse) : débrancher puis rebrancher la clé")
            } catch (e: UsbTimeoutException) {
                dropDevice("Erreur USB (${e.message}) : débrancher puis rebrancher la clé")
            } catch (e: Exception) {
                log("erreur : $e")
                sleep(1.0)
            }
        }
    }

    // ------------------------------------------------------------------ surveillance
    private fun monitorOne(ch: Int, single: Boolean) {
        measuring = ch
        val prev = synchronized(lock) { measures[ch] }
        val lastOk = synchronized(lock) { history[ch]?.filter { it.getBoolean(3) }?.maxOfOrNull { it.getDouble(0) } ?: 0.0 }
        val stale = prev != null && !prev.signal && now() - lastOk > 10
        if (!(single && tunedCh == ch) || stale) tune(ch)
        val dwell = monitorDwell
        val tEnd = now() + if (single) 2.0 else dwell
        var m: Measure? = null
        while (now() < tEnd && !preempted() && scanReq == null) {
            m = measure(ch)
            if (!m.signal && !single && now() > tEnd - dwell + 3.5) break     // rien ici
            sleep(0.5)
        }
        m?.let(::record)
    }

    // ------------------------------------------------------------------ scan
    private fun doScan() {
        val chs = synchronized(lock) {
            val c = scanReq!!
            scanReq = null
            scanRunning = true; scanDone = 0; scanTotal = c.size; scanCurrent = null; scanLog.clear()
            c
        }
        val found = LinkedHashMap<Int, List<Channel>>()
        val lcn = HashMap<Int, Int>()
        try {
            for (ch in chs) {
                if (wantCh != null) {
                    synchronized(lock) { scanLog += "interrompu (lecture demandée)" }
                    break
                }
                scanCurrent = ch
                val ok = tune(ch, timeout = 5.0)
                val m = measure(ch)
                record(m)
                if (!ok) {
                    synchronized(lock) { scanLog += "C$ch : rien" + if (m.signal) " (porteuse seule)" else "" }
                } else {
                    val mux = grabTables(10.0)
                    val svcs = mux.services().filter { it.type in Tnt.KEEP_TYPES }.map { Channel.of(it, ch) }
                    found[ch] = svcs
                    lcn.putAll(mux.lcn)
                    mergeEpg(mux)
                    synchronized(lock) { scanLog += "C$ch : ${svcs.size} chaînes — " + svcs.joinToString(", ") { it.name } }
                }
                synchronized(lock) { scanDone++ }
            }
            if (found.isNotEmpty()) {
                synchronized(lock) { channels = ChannelStore.merge(channels, found, lcn) }
                save()
            }
        } finally {
            synchronized(lock) { scanRunning = false; scanCurrent = null }
        }
    }

    /** Blocs alignés de `r` jusqu'à `stopAt` ; f() rend false pour arrêter. */
    private inline fun aligned(r: TsSource, stopAt: Double, f: (ByteArray) -> Boolean) {
        val a = TsAligner()
        while (now() < stopAt) {
            val chunk = r.get(500) ?: return
            if (chunk.isEmpty()) continue
            val c = a.push(chunk) ?: continue
            if (!f(c)) return
        }
    }

    private fun grabTables(seconds: Double): Mux {
        val s = stick!!
        val mux = Mux()
        s.dev.stream(true)
        val r = s.newReader()
        try {
            val tEnd = now() + seconds
            aligned(r, tEnd) { chunk ->
                mux.feed(chunk)
                !(mux.complete() && mux.services().all { it.sid in mux.pf } && mux.lcn.isNotEmpty() &&
                    now() > tEnd - seconds + 2)
            }
        } finally {
            r.stop()
            s.dev.stream(false)
        }
        return mux
    }

    // ------------------------------------------------------------------ flux
    private fun streamTick() {
        val s = stick!!
        val (want, idle) = synchronized(lock) {
            val ns = noSubSince
            wantCh to (subs.isEmpty() && ns != null && now() - ns > 4)
        }
        if (idle || want == null) {
            streamClose()
            synchronized(lock) { if (subs.isEmpty()) wantCh = null }
            return
        }
        if (streamCh != want) {
            streamClose(keep = want)
            measuring = want
            if (!tune(want, timeout = 6.0, preemptible = false)) {
                synchronized(lock) {
                    streamError = "C$want : pas de verrouillage"
                    for (x in subs) x.push(Subscriber.END)
                    subs.clear()
                    wantCh = null
                }
                return
            }
            streamMux = Mux()
            s.dev.stream(true)
            val r = s.newReader()
            reader = r
            streamCh = want
            bcast = Thread({ broadcast(r, want) }, "ts-bcast").apply { isDaemon = true; start() }
            log("flux C$want")
        }
        val m = measure(streamCh!!)
        record(m)
        sleep(1.0)
    }

    private fun streamClose(keep: Int? = null) {
        val ch = streamCh ?: return
        val r = reader
        reader = null
        r?.stop()
        stick?.dev?.stream(false)
        bcast?.join(2000)
        if (bcast?.isAlive != true) streamMux?.let { mergeEpg(it); save() }   // le mux n'est plus alimenté
        synchronized(lock) {
            // seuls les abonnés du multiplex qu'on quitte
            val it = subs.iterator()
            while (it.hasNext()) {
                val x = it.next()
                if (x.ch == ch && x.ch != keep) { x.push(Subscriber.END); it.remove() }
            }
        }
        log("fin du flux C$ch")
        streamCh = null
        streamRate = 0.0
    }

    private fun broadcast(r: TsSource, ch: Int) {
        val t0 = now()
        var lastEpg = t0
        var total = 0L
        val mux = streamMux
        aligned(r, Double.POSITIVE_INFINITY) { chunk ->
            if ((streamCh != null && streamCh != ch) || reader !== r) return@aligned false
            mux?.feed(chunk)
            total += chunk.size
            val targets = synchronized(lock) { subs.filter { it.ch == ch } }
            for (x in targets) x.push(chunk)
            val t = now()
            if (t - lastEpg > 10 && mux != null) {
                mergeEpg(mux)
                streamRate = total * 8 / (t - t0) / 1e6
                lastEpg = t
            }
            true
        }
    }
}

/** Attente d'un bloc d'un abonné (null = fin ou rien depuis `timeoutS`). */
fun Subscriber.next(timeoutS: Long): ByteArray? {
    val b = q.poll(timeoutS, TimeUnit.SECONDS) ?: return null
    return if (b === Subscriber.END) null else b
}
