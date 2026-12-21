package fr.a850.tnt

import fr.a850.tnt.ts.Mux
import fr.a850.tnt.ts.ServiceFilter
import fr.a850.tnt.ts.TsAligner
import fr.a850.tnt.ts.crc32Mpeg
import fr.a850.tnt.ts.dvbText
import fr.a850.tnt.ts.mjdUtc
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.security.MessageDigest

class MpegTsTest {

    @Test
    fun crcOfSectionWithItsCrcIsZero() {
        val body = byteArrayOf(0x00, 0xB0.toByte(), 13, 0, 1, 0xC1.toByte(), 0, 0, 1, 1, 0xE0.toByte(), 110)
        val c = crc32Mpeg(body)
        val sec = body + byteArrayOf((c shr 24).toByte(), (c shr 16).toByte(), (c shr 8).toByte(), c.toByte())
        assertEquals(0L, crc32Mpeg(sec))
        assertEquals(0x0376E6E7L, crc32Mpeg("123456789".toByteArray()))   // CRC-32/MPEG-2 « check »
    }

    @Test
    fun dvbTextIso6937AndControls() {
        // « Télé » en ISO 6937 : diacritique (0xC2 = aigu) AVANT la lettre
        assertEquals("Télé", dvbText(byteArrayOf(0x54, 0xC2.toByte(), 0x65, 0x6C, 0xC2.toByte(), 0x65)))
        assertEquals("a\nb", dvbText(byteArrayOf(0x61, 0x8A.toByte(), 0x62, 0x20)))
        assertEquals("é", dvbText(byteArrayOf(0x15, 0xC3.toByte(), 0xA9.toByte())))         // UTF-8
        assertEquals("é", dvbText(byteArrayOf(0x05, 0xE9.toByte())))                         // 8859-9
        assertNull(mjdUtc(ByteArray(5) { 0xFF.toByte() }))
        // 0xC079 = MJD 49273 -> 1993-10-13 ; 12:45:00
        assertEquals(750516300L, mjdUtc(byteArrayOf(0xC0.toByte(), 0x79, 0x12, 0x45, 0x00)))
    }

    @Test
    fun alignerSkipsGarbageAndKeepsWholePackets() {
        val pkt = ByteArray(188) { if (it == 0) 0x47 else 0x11 }
        val garbage = ByteArray(1000) { 0x47 }.also { it[500] = 0 }
        val stream = ByteArray(77) { 0x22 } + pkt + pkt + pkt + pkt
        val a = TsAligner()
        assertNull(a.push(garbage.copyOf(10)))
        val out = a.push(stream)!!
        assertEquals(0, out.size % 188)
        assertArrayEquals(pkt, out.copyOfRange(out.size - 188, out.size))
        assertArrayEquals(pkt, a.push(pkt))                          // ensuite : tel quel
    }

    // ------------------------------------------------ comparaison avec mpegts.py
    private fun esc(s: String) = s.replace("\\", "\\\\").replace("\n", "\\n")
    private fun py(v: Any?): String = when (v) {
        null -> "None"
        true -> "True"
        false -> "False"
        is Collection<*> -> v.joinToString(", ", "[", "]")
        else -> v.toString()
    }

    /** Même résumé que tools/golden_mpegts.py. */
    private fun summary(data: ByteArray): List<String> {
        val chunk = 188 * 348
        fun chunks() = (data.indices step chunk).map { data.copyOfRange(it, minOf(it + chunk, data.size)) }
        val mux = Mux()
        chunks().forEach { mux.feed(it) }
        val out = mutableListOf("tsid ${py(mux.tsid)} complete ${py(mux.complete())}")
        for (sv in mux.services()) {
            out += "svc ${sv.sid} ${esc(sv.name)}|${esc(sv.provider)} type=${sv.type} pmt=${py(sv.pmtPid)} " +
                "pcr=${py(sv.pcrPid)} lcn=${py(sv.lcn)} tv=${py(sv.isTv)} pids=${py(sv.pids.sorted())}"
            for (st in sv.streams) out += "  st ${st.pid} ${st.type} ${esc(st.describe())}"
        }
        out += "lcn " + mux.lcn.toSortedMap().entries.joinToString(" ") { "${it.key}=${it.value}" }
        for (sid in mux.events.keys.sorted()) {
            val m = mux.events.getValue(sid)
            for (eid in m.keys.sorted()) {
                val e = m.getValue(eid)
                out += "ev $sid $eid ${py(e.start)} ${e.duration} ${py(e.genre)} ${e.running} " +
                    "${esc(e.title)}|${esc(e.text)}"
            }
        }
        for (sid in mux.pf.keys.sorted()) {
            val (n, x) = mux.nowNext(sid)
            out += "pf $sid ${py(n?.eventId)} ${py(x?.eventId)}"
        }
        for (sv in mux.services().take(2)) {
            val f = ServiceFilter(sv.sid)
            val h = MessageDigest.getInstance("SHA-256")
            chunks().forEach { h.update(f.feed(it)) }
            val hex = h.digest().joinToString("") { String.format("%02x", it.toInt() and 0xFF) }
            out += "filter ${sv.sid} $hex allowed=${py(f.allowed.sorted())}"
        }
        return out
    }

    /** Captures réelles (non versionnées) : -Dtnt.captures=<dossier de *.ts et *.ts.golden>. */
    @Test
    fun capturesMatchPython() {
        val dir = System.getProperty("tnt.captures")?.let(::File)
        assumeTrue("pas de captures (-Dtnt.captures)", dir != null && dir.isDirectory)
        val caps = dir!!.listFiles { f -> f.name.endsWith(".ts") }!!.filter { File("${it.path}.golden").exists() }
        assumeTrue("aucune paire .ts / .ts.golden", caps.isNotEmpty())
        for (ts in caps.sortedBy { it.name }) {
            val expected = File("${ts.path}.golden").readText(Charsets.UTF_8).trimEnd('\n').split("\n")
            val actual = summary(ts.readBytes())
            for (i in 0 until minOf(expected.size, actual.size)) {
                assertEquals("${ts.name} ligne ${i + 1}", expected[i], actual[i])
            }
            assertEquals("${ts.name} : nombre de lignes", expected.size, actual.size)
            println("${ts.name} : ${actual.size} lignes identiques à mpegts.py")
        }
    }
}
