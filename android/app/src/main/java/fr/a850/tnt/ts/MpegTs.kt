package fr.a850.tnt.ts

import java.nio.charset.Charset
import java.text.Normalizer

/**
 * MPEG-TS minimal : tables PSI/SI (PAT, PMT, SDT, NIT, EIT) et filtre d'un service.
 * Port ligne à ligne de a850/mpegts.py ; vérifié contre lui par MpegTsTest (même capture,
 * mêmes résultats).
 */
const val TS = 188
const val PID_PAT = 0x0000
const val PID_NIT = 0x0010
const val PID_SDT = 0x0011
const val PID_EIT = 0x0012

val STREAM_TYPES = mapOf(
    0x01 to "MPEG-1 vidéo", 0x02 to "MPEG-2 vidéo", 0x03 to "MPEG-1 audio", 0x04 to "MPEG-2 audio",
    0x06 to "privé", 0x0F to "AAC", 0x11 to "AAC-LATM", 0x1B to "H.264", 0x24 to "HEVC",
)
val SERVICE_TYPES = mapOf(0x01 to "TV", 0x02 to "radio", 0x0C to "données", 0x16 to "TV SD (H.264)",
    0x19 to "TV HD", 0x1F to "TV HEVC")
val TV_TYPES = setOf(0x01, 0x11, 0x16, 0x19, 0x1F)
val GENRES = mapOf(1 to "Film / fiction", 2 to "Information", 3 to "Divertissement", 4 to "Sport",
    5 to "Jeunesse", 6 to "Musique", 7 to "Arts / culture", 8 to "Société / politique",
    9 to "Éducation / science", 10 to "Loisirs", 11 to "Spécial")

// ---------------------------------------------------------------------- utilitaires « à la Python »
private fun ByteArray.u(i: Int): Int = this[i].toInt() and 0xFF

/** b[a:z] avec les bornes tolérantes de Python (indices positifs). */
private fun ByteArray.sl(a: Int, z: Int = size): ByteArray {
    val s = a.coerceIn(0, size)
    val e = z.coerceIn(0, size)
    return if (s >= e) ByteArray(0) else copyOfRange(s, e)
}

/** Caractères que str.strip() de Python retire (str.isspace). */
private fun pyIsSpace(c: Char): Boolean = c in "\t\n\u000b\u000c\r\u001c\u001d\u001e\u001f \u0085\u00a0\u1680" ||
    c in '\u2000'..'\u200a' || c == '\u2028' || c == '\u2029' || c == '\u202f' || c == '\u205f' || c == '\u3000'

private fun pyStrip(s: String): String = s.trim(::pyIsSpace)

// ---------------------------------------------------------------------- CRC-32/MPEG-2
private val CRC = LongArray(256) { i ->
    var c = i.toLong() shl 24
    repeat(8) { c = if (c and 0x80000000L != 0L) (c shl 1) xor 0x04C11DB7L else (c shl 1) }
    c and 0xFFFFFFFFL
}

fun crc32Mpeg(data: ByteArray, off: Int = 0, len: Int = data.size - off): Long {
    var c = 0xFFFFFFFFL
    for (i in off until off + len) {
        c = ((c shl 8) and 0xFFFFFFFFL) xor CRC[((c shr 24) xor (data[i].toLong() and 0xFF)).toInt()]
    }
    return c
}

// ---------------------------------------------------------------------- paquets
/** Appelle f(pid, pusi, cc, charge utile) pour chaque paquet synchronisé et sans erreur. */
inline fun forEachPacket(buf: ByteArray, len: Int = buf.size, f: (Int, Boolean, Int, ByteArray) -> Unit) {
    var o = 0
    while (o <= len - TS) {
        val b1 = buf[o + 1].toInt() and 0xFF
        if ((buf[o].toInt() and 0xFF) == 0x47 && b1 and 0x80 == 0) {          // synchro, pas de TEI
            val pid = ((b1 and 0x1F) shl 8) or (buf[o + 2].toInt() and 0xFF)
            val b3 = buf[o + 3].toInt() and 0xFF
            val afc = (b3 shr 4) and 3
            if (afc and 1 != 0) {
                val p = o + 4 + if (afc and 2 != 0) 1 + (buf[o + 4].toInt() and 0xFF) else 0
                if (p < o + TS) f(pid, b1 and 0x40 != 0, b3 and 0x0F, buf.copyOfRange(p, o + TS))
            }
        }
        o += TS
    }
}

/** Tampon d'octets extensible avec retrait en tête (bytearray Python). */
private class Buf {
    var a = ByteArray(256)
    var n = 0
    fun add(src: ByteArray) {
        if (n + src.size > a.size) a = a.copyOf(maxOf(a.size * 2, n + src.size))
        src.copyInto(a, n)
        n += src.size
    }
    fun drop(k: Int) {
        a.copyInto(a, 0, k, n)
        n -= k
    }
}

/** Réassemble les sections PSI/SI d'un ensemble de PID (CRC vérifié). */
class SectionAssembler {
    private val bufs = HashMap<Int, Buf?>()

    fun feed(pid: Int, pusi: Boolean, payload: ByteArray): List<ByteArray> {
        val out = ArrayList<ByteArray>()
        if (pusi) {
            val ptr = payload.u(0)
            val cur = bufs[pid]
            if (cur != null) {
                cur.add(payload.sl(1, 1 + ptr))
                out += drain(pid)
            }
            bufs[pid] = Buf().apply { add(payload.sl(1 + ptr)) }
        } else {
            val cur = bufs[pid] ?: return out
            cur.add(payload)
        }
        out += drain(pid)
        return out
    }

    private fun drain(pid: Int): List<ByteArray> {
        val out = ArrayList<ByteArray>()
        val b = bufs[pid]
        while (b != null && b.n >= 3) {
            if ((b.a[0].toInt() and 0xFF) == 0xFF) {        // bourrage : fin des sections de ce paquet
                bufs[pid] = null
                break
            }
            val n = (((b.a[1].toInt() and 0x0F) shl 8) or (b.a[2].toInt() and 0xFF)) + 3
            if (b.n < n) break
            val sec = b.a.copyOfRange(0, n)
            b.drop(n)
            if ((sec.u(1) and 0x80) == 0 || crc32Mpeg(sec) == 0L) out += sec  // syntaxe courte : pas de CRC
        }
        return out
    }
}

private inline fun descriptors(b: ByteArray, f: (Int, ByteArray) -> Unit) {
    var i = 0
    while (i + 2 <= b.size) {
        f(b.u(i), b.sl(i + 2, i + 2 + b.u(i + 1)))
        i += 2 + b.u(i + 1)
    }
}

private val ISO8859 = mapOf(0x01 to 5, 0x02 to 6, 0x03 to 7, 0x04 to 8, 0x05 to 9, 0x06 to 10, 0x07 to 11,
    0x09 to 13, 0x0A to 14, 0x0B to 15)

// ISO 6937 (jeu par défaut DVB) : diacritique AVANT la lettre -> forme composée
private val ISO6937 = mapOf(0xC1 to "\u0300", 0xC2 to "\u0301", 0xC3 to "\u0302", 0xC4 to "\u0303",
    0xC5 to "\u0304", 0xC6 to "\u0306", 0xC7 to "\u0307", 0xC8 to "\u0308", 0xCA to "\u030A",
    0xCB to "\u0327", 0xCD to "\u030B", 0xCE to "\u0328", 0xCF to "\u030C")

private fun charset(name: String): Charset =
    try { Charset.forName(name) } catch (_: Exception) { Charsets.ISO_8859_1 }

/** Chaîne DVB (EN 300 468 annexe A) -> String. */
fun dvbText(b0: ByteArray): String {
    if (b0.isEmpty()) return ""
    var b = b0
    var enc: Charset? = null
    val first = b.u(0)
    when {
        first in ISO8859 -> { enc = charset("ISO-8859-${ISO8859.getValue(first)}"); b = b.sl(1) }
        first == 0x10 && b.size >= 3 -> { enc = charset("ISO-8859-${b.u(2)}"); b = b.sl(3) }
        first == 0x15 -> { enc = Charsets.UTF_8; b = b.sl(1) }
        first < 0x20 -> b = b.sl(1)
    }
    b = b.filter { (it.toInt() and 0xFF) != 0x86 && (it.toInt() and 0xFF) != 0x87 }.toByteArray()  // emphase
    val txt = if (enc != null) {
        String(b, enc)
    } else {
        val sb = StringBuilder()
        var i = 0
        while (i < b.size) {
            val c = b.u(i)
            val dia = ISO6937[c]
            if (dia != null && i + 1 < b.size) {
                sb.append(b.u(i + 1).toChar()).append(dia); i += 2; continue
            }
            sb.append(c.toChar()); i += 1
        }
        Normalizer.normalize(sb.toString(), Normalizer.Form.NFC)
    }
    return pyStrip(txt.replace('\u008a', '\n'))
}

private fun bcd(x: Int): Int = (x shr 4) * 10 + (x and 0x0F)

/** 5 octets MJD + BCD hhmmss -> secondes Unix UTC (null si non défini). */
fun mjdUtc(b: ByteArray): Long? {
    if (b.size == 5 && b.all { it == 0xFF.toByte() }) return null
    val mjd = (b.u(0) shl 8) or b.u(1)
    return (mjd - 40587L) * 86400 + bcd(b.u(2)) * 3600L + bcd(b.u(3)) * 60L + bcd(b.u(4))
}

// ---------------------------------------------------------------------- tables
class Stream(val type: Int, val pid: Int, var lang: String = "", var kind: String = "") {
    fun describe(): String {
        val t = STREAM_TYPES[type] ?: String.format("0x%02x", type)
        val k = if (type == 0x06 && kind.isNotEmpty()) kind else t
        return k + if (lang.isNotEmpty()) " $lang" else ""
    }
}

class Event(val eventId: Int, var start: Long?, var duration: Int) {
    var title = ""
    var text = ""
    var genre: Int? = null
    var running = 0          // 4 = en cours
}

class Service(val sid: Int) {
    var name = "?"
    var provider = ""
    var type = 0
    var pmtPid: Int? = null
    var pcrPid: Int? = null
    var streams: MutableList<Stream> = ArrayList()
    var lcn: Int? = null     // numéro logique (NIT, 1 = TF1, 2 = France 2...)

    val isTv get() = type in TV_TYPES
    val pids: Set<Int>
        get() {
            val s = streams.map { it.pid }.toMutableSet()
            pmtPid?.let { s += it }
            pcrPid?.let { if (it != 0x1FFF) s += it }
            return s
        }
}

/** Tables d'un multiplex, alimentées par blocs de paquets. */
class Mux(val eit: Boolean = true) {
    private val asm = SectionAssembler()
    var tsid: Int? = null
    val pat = HashMap<Int, Int>()                    // sid -> PID de la PMT
    val svc = HashMap<Int, Service>()
    var sdtSeen = false
    val pmtVersion = HashMap<Int, Int>()
    val lcn = HashMap<Int, Int>()                    // sid -> numéro (tous multiplex)
    val events = HashMap<Int, HashMap<Int, Event>>() // sid -> event_id -> Event
    val pf = HashMap<Int, Array<Int?>>()             // sid -> [id en cours, id suivant]

    fun feed(buf: ByteArray, len: Int = buf.size) {
        var pmtPids = pat.values.toSet()
        forEachPacket(buf, len) { pid, pusi, _, pl ->
            if (pid == PID_PAT || pid == PID_SDT || pid == PID_NIT || pid in pmtPids || (eit && pid == PID_EIT)) {
                for (sec in asm.feed(pid, pusi, pl)) {
                    // Python lève sur une section mal formée (CRC bon mais longueurs fausses) ;
                    // ici on l'ignore pour ne pas couper le flux.
                    try {
                        section(pid, sec)
                    } catch (_: IndexOutOfBoundsException) {
                    }
                    pmtPids = pat.values.toSet()
                }
            }
        }
    }

    private fun sv(sid: Int): Service = svc.getOrPut(sid) { Service(sid) }

    private fun section(pid: Int, s: ByteArray) {
        val tid = s.u(0)
        if (pid == PID_PAT && tid == 0x00) {
            tsid = (s.u(3) shl 8) or s.u(4)
            var i = 8
            while (i < s.size - 4) {
                val sid = (s.u(i) shl 8) or s.u(i + 1)
                val ppid = ((s.u(i + 2) and 0x1F) shl 8) or s.u(i + 3)
                if (sid != 0) {
                    pat[sid] = ppid
                    sv(sid).pmtPid = ppid
                }
                i += 4
            }
        } else if (tid == 0x02) {
            val sid = (s.u(3) shl 8) or s.u(4)
            if (pat[sid] != pid) return
            val v = sv(sid)
            pmtVersion[sid] = (s.u(5) shr 1) and 0x1F
            v.pcrPid = ((s.u(8) and 0x1F) shl 8) or s.u(9)
            val pil = ((s.u(10) and 0x0F) shl 8) or s.u(11)
            var i = 12 + pil
            v.streams = ArrayList()
            while (i + 5 <= s.size - 4) {
                val st = Stream(s.u(i), ((s.u(i + 1) and 0x1F) shl 8) or s.u(i + 2))
                val il = ((s.u(i + 3) and 0x0F) shl 8) or s.u(i + 4)
                descriptors(s.sl(i + 5, i + 5 + il)) { tag, d ->
                    when {
                        tag == 0x0A && d.size >= 3 -> st.lang = String(d.sl(0, 3), Charsets.ISO_8859_1)
                        tag == 0x6A || tag == 0x7A || tag == 0x7C ->
                            st.kind = mapOf(0x6A to "AC-3", 0x7A to "E-AC-3", 0x7C to "AAC").getValue(tag)
                        tag == 0x59 -> {
                            st.kind = "sous-titres"
                            st.lang = if (d.size >= 3) String(d.sl(0, 3), Charsets.ISO_8859_1) else ""
                        }
                        tag == 0x56 -> st.kind = "télétexte"
                    }
                }
                v.streams.add(st)
                i += 5 + il
            }
        } else if (pid == PID_SDT && tid == 0x42) {             // SDT du multiplex courant
            var i = 11
            while (i + 5 <= s.size - 4) {
                val sid = (s.u(i) shl 8) or s.u(i + 1)
                val dl = ((s.u(i + 3) and 0x0F) shl 8) or s.u(i + 4)
                descriptors(s.sl(i + 5, i + 5 + dl)) { tag, d ->
                    if (tag == 0x48 && d.size >= 3) {
                        val v = sv(sid)
                        v.type = d.u(0)
                        val pl = d.u(1)
                        v.provider = dvbText(d.sl(2, 2 + pl))
                        val nl = d.u(2 + pl)
                        v.name = dvbText(d.sl(3 + pl, 3 + pl + nl))
                    }
                }
                i += 5 + dl
            }
            sdtSeen = true
        } else if (pid == PID_NIT && (tid == 0x40 || tid == 0x41)) {
            val ndl = ((s.u(8) and 0x0F) shl 8) or s.u(9)
            var i = 10 + ndl
            val tsl = ((s.u(i) and 0x0F) shl 8) or s.u(i + 1)
            val end = minOf(i + 2 + tsl, s.size - 4)
            i += 2
            while (i + 6 <= end) {
                val tdl = ((s.u(i + 4) and 0x0F) shl 8) or s.u(i + 5)
                descriptors(s.sl(i + 6, i + 6 + tdl)) { tag, d ->
                    if (tag == 0x83) {                           // logical_channel (EICTA)
                        var k = 0
                        while (k < d.size - 3) {
                            val sid = (d.u(k) shl 8) or d.u(k + 1)
                            val v = (d.u(k + 2) shl 8) or d.u(k + 3)
                            if (v and 0x8000 != 0) lcn[sid] = v and 0x03FF   // visible
                            k += 4
                        }
                    }
                }
                i += 6 + tdl
            }
            for ((sid, n) in lcn) svc[sid]?.lcn = n
        } else if (pid == PID_EIT && tid in 0x4E..0x6F) {
            val sid = (s.u(3) shl 8) or s.u(4)
            val secno = s.u(6)
            var i = 14
            while (i + 12 <= s.size - 4) {
                val eid = (s.u(i) shl 8) or s.u(i + 1)
                val start = mjdUtc(s.sl(i + 2, i + 7))
                val dur = bcd(s.u(i + 7)) * 3600 + bcd(s.u(i + 8)) * 60 + bcd(s.u(i + 9))
                val running = s.u(i + 10) shr 5
                val dl = ((s.u(i + 10) and 0x0F) shl 8) or s.u(i + 11)
                val m = events.getOrPut(sid) { HashMap() }
                val ev = m[eid] ?: Event(eid, start, dur)
                ev.start = start; ev.duration = dur; ev.running = running
                descriptors(s.sl(i + 12, i + 12 + dl)) { tag, d ->
                    if (tag == 0x4D && d.size >= 5) {               // short_event
                        val nl = d.u(3)
                        ev.title = dvbText(d.sl(4, 4 + nl))
                        val tl = if (4 + nl < d.size) d.u(4 + nl) else 0
                        ev.text = dvbText(d.sl(5 + nl, 5 + nl + tl))
                    } else if (tag == 0x54 && d.isNotEmpty()) {     // content (genre)
                        ev.genre = d.u(0) shr 4
                    }
                }
                m[eid] = ev
                if ((tid == 0x4E || tid == 0x4F) && (secno == 0 || secno == 1)) {
                    pf.getOrPut(sid) { arrayOfNulls(2) }[secno] = eid
                }
                i += 12 + dl
            }
            if ((tid == 0x4E || tid == 0x4F) && (secno == 0 || secno == 1) && i == 14) {  // section vide
                pf.getOrPut(sid) { arrayOfNulls(2) }[secno] = null
            }
        }
    }

    fun complete(): Boolean = pat.isNotEmpty() && sdtSeen && pat.keys.all { svc[it]?.pcrPid != null }

    fun nowNext(sid: Int): Pair<Event?, Event?> {
        val ev = events[sid] ?: emptyMap()
        val p = pf[sid] ?: arrayOfNulls(2)
        return (p[0]?.let { ev[it] }) to (p[1]?.let { ev[it] })
    }

    fun services(): List<Service> = pat.keys.sorted().mapNotNull { svc[it] }
}

// ---------------------------------------------------------------------- filtre
/**
 * Ne garde qu'un service : ses PID (PMT, PCR, composantes) + une PAT réécrite.
 * Avant la réception de sa PMT, rien d'autre que la PAT ne sort.
 */
class ServiceFilter(val sid: Int) {
    val mux = Mux()
    private var patCc = 0
    private var patPkt: ByteArray? = null
    var allowed: Set<Int> = emptySet()
        private set

    private fun makePat(tsid: Int, pmtPid: Int): ByteArray {
        val body = byteArrayOf(0x00, 0xB0.toByte(), 13, (tsid shr 8).toByte(), tsid.toByte(), 0xC1.toByte(), 0, 0,
            (sid shr 8).toByte(), sid.toByte(), (0xE0 or (pmtPid shr 8)).toByte(), pmtPid.toByte())
        val crc = crc32Mpeg(body)
        val sec = body + byteArrayOf((crc shr 24).toByte(), (crc shr 16).toByte(), (crc shr 8).toByte(), crc.toByte())
        val pkt = ByteArray(TS) { 0xFF.toByte() }
        byteArrayOf(0x47, 0x40, 0x00, 0x10, 0x00).copyInto(pkt, 0)
        sec.copyInto(pkt, 5)
        return pkt
    }

    fun feed(buf: ByteArray, len: Int = buf.size): ByteArray {
        mux.feed(buf, len)
        val v = mux.svc[sid]
        val ts = mux.tsid
        if (v != null && v.pmtPid != null && ts != null) {
            if (patPkt == null) patPkt = makePat(ts, v.pmtPid!!)
            allowed = if (v.streams.isNotEmpty()) v.pids else setOf(v.pmtPid!!)
        }
        val out = java.io.ByteArrayOutputStream(len)
        var o = 0
        while (o <= len - TS) {
            if ((buf[o].toInt() and 0xFF) == 0x47) {
                val pid = ((buf[o + 1].toInt() and 0x1F) shl 8) or (buf[o + 2].toInt() and 0xFF)
                if (pid == PID_PAT) {
                    patPkt?.let {
                        val p = it.copyOf()
                        p[3] = (0x10 or patCc).toByte()
                        patCc = (patCc + 1) and 0x0F
                        out.write(p)
                    }
                } else if (pid in allowed) {
                    out.write(buf, o, TS)
                }
            }
            o += TS
        }
        return out.toByteArray()
    }
}

/**
 * Blocs TS alignés sur 0x47 (le 1er bloc après stream(on) contient des paquets périmés de la
 * FIFO) : cherche trois octets de synchro espacés de 188 dans tout le tampon — cf. tnt.aligned.
 */
class TsAligner {
    private var pending = ByteArray(0)
    private var synced = false

    /** Rend le bloc aligné, ou null tant que la synchro n'est pas trouvée. */
    fun push(chunk: ByteArray): ByteArray? {
        if (synced) return chunk
        pending += chunk
        var i = -1
        for (k in 0 until pending.size - 376) {
            if (pending[k] == 0x47.toByte() && pending[k + 188] == 0x47.toByte() && pending[k + 376] == 0x47.toByte()) {
                i = k; break
            }
        }
        if (i < 0) {
            pending = pending.copyOfRange(maxOf(0, pending.size - 376), pending.size)
            return null
        }
        synced = true
        val c = pending.copyOfRange(i, pending.size)
        pending = ByteArray(0)
        return c.copyOf(c.size / TS * TS)
    }
}
