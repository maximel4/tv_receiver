package fr.a850.tnt

import fr.a850.tnt.ts.Service
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Données communes — port de a850/tnt.py : émetteurs, canaux UHF, C/N requis,
 * fichier des chaînes (même format JSON que channels.json côté PC).
 */
object Tnt {
    /** Émetteurs connus : canal -> multiplex. */
    val SITES: Map<String, Pair<String, Map<Int, String>>> = mapOf(
        "mans" to ("Le Mans-Mayet" to mapOf(26 to "R1", 27 to "R2", 35 to "R7", 36 to "R6", 46 to "R4")),
    )

    /** C/N minimal (dB), canal de Rice (ETSI EN 300 744, tableau A.1) : (modulation, FEC) -> dB. */
    val CN_REQUIRED: Map<Pair<String, String>, Double> = mapOf(
        ("QPSK" to "1/2") to 3.6, ("QPSK" to "2/3") to 5.7, ("QPSK" to "3/4") to 6.8,
        ("QPSK" to "5/6") to 8.0, ("QPSK" to "7/8") to 8.7,
        ("16-QAM" to "1/2") to 9.6, ("16-QAM" to "2/3") to 11.6, ("16-QAM" to "3/4") to 13.0,
        ("16-QAM" to "5/6") to 14.4, ("16-QAM" to "7/8") to 15.0,
        ("64-QAM" to "1/2") to 14.7, ("64-QAM" to "2/3") to 17.1, ("64-QAM" to "3/4") to 18.6,
        ("64-QAM" to "5/6") to 20.0, ("64-QAM" to "7/8") to 21.0,
    )

    /** Types de service gardés dans la liste (TV SD/HD, radio). */
    val KEEP_TYPES = setOf(0x01, 0x02, 0x11, 0x16, 0x19, 0x1F)

    fun ch2mhz(ch: Int): Int = 306 + 8 * ch
    fun ch2hz(ch: Int): Long = ch2mhz(ch) * 1_000_000L

    fun sitesJson(): JSONObject = JSONObject().apply {
        for ((k, v) in SITES) {
            val mux = JSONObject()
            for ((ch, name) in v.second) mux.put(ch.toString(), name)
            put(k, JSONObject().put("name", v.first).put("mux", mux))
        }
    }
}

/** Entrée de channels.json. */
data class Channel(
    val name: String, val sid: Int, val channel: Int, val type: Int, val provider: String,
    var lcn: Int?, val radio: Boolean, val streams: List<String>,
) {
    fun toJson(): JSONObject = JSONObject()
        .put("name", name).put("sid", sid).put("channel", channel).put("type", type)
        .put("provider", provider).put("lcn", lcn ?: JSONObject.NULL).put("radio", radio)
        .put("streams", JSONArray(streams))

    companion object {
        fun of(sv: Service, ch: Int) = Channel(sv.name, sv.sid, ch, sv.type, sv.provider, sv.lcn,
            sv.type == 0x02, sv.streams.map { it.describe() })

        fun fromJson(o: JSONObject) = Channel(
            o.getString("name"), o.getInt("sid"), o.getInt("channel"), o.optInt("type"),
            o.optString("provider"), if (o.isNull("lcn")) null else o.optInt("lcn"),
            o.optBoolean("radio"),
            o.optJSONArray("streams")?.let { a -> List(a.length()) { a.getString(it) } } ?: emptyList(),
        )

        val ORDER = compareBy<Channel>({ it.lcn ?: 999 }, { it.name })
    }
}

object ChannelStore {
    fun load(f: File): MutableList<Channel> = try {
        val a = JSONArray(f.readText(Charsets.UTF_8))
        MutableList(a.length()) { Channel.fromJson(a.getJSONObject(it)) }
    } catch (_: Exception) {
        ArrayList()
    }

    fun save(f: File, channels: List<Channel>) {
        val tmp = File(f.path + ".tmp")
        tmp.writeText(JSONArray(channels.map { it.toJson() }).toString(1), Charsets.UTF_8)
        tmp.renameTo(f)
    }

    /** Remplace les chaînes des multiplex trouvés, garde les autres, applique les numéros (NIT). */
    fun merge(old: List<Channel>, found: Map<Int, List<Channel>>, lcn: Map<Int, Int>): MutableList<Channel> {
        val out = (old.filter { it.channel !in found } + found.values.flatten()).toMutableList()
        for (c in out) lcn[c.sid]?.let { c.lcn = it }
        out.sortWith(Channel.ORDER)
        return out
    }
}

/** JSONObject où null devient JSON null (put(k, null) supprimerait la clé). */
fun jobj(vararg kv: Pair<String, Any?>): JSONObject {
    val o = JSONObject()
    for ((k, v) in kv) o.put(k, v ?: JSONObject.NULL)
    return o
}
