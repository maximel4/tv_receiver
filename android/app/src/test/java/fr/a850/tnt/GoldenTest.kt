package fr.a850.tnt

import fr.a850.tnt.driver.A850
import fr.a850.tnt.driver.Af9015
import fr.a850.tnt.driver.Clock
import fr.a850.tnt.driver.UsbLink
import fr.a850.tnt.driver.hex
import fr.a850.tnt.tuner.Mxl5005s
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test

/**
 * Le port Kotlin doit envoyer exactement les mêmes paquets USB que le pilote Python validé sur
 * la clé. Références : tools/golden_a850.py (pilote Python contre une fausse clé déterministe).
 */
class GoldenTest {

    /** Horloge simulée : sleep() avance le temps sans attendre. */
    class FakeClock : Clock {
        var t = 1000.0
        override fun now() = t
        override fun sleep(seconds: Double) {
            if (seconds > 0) t += seconds
        }
    }

    /** Fausse clé : même formule que FakeDev dans tools/golden_a850.py. */
    class FakeLink(val log: MutableList<String>) : UsbLink {
        private var pending: ByteArray? = null

        override fun bulkOut(ep: Int, data: ByteArray, timeoutMs: Int): Int {
            val u = IntArray(data.size) { data[it].toInt() and 0xFF }
            val cmd = u[0]; val seq = u[1]; val i2c = u[2]
            val addr = (u[3] shl 8) or u[4]; val mbox = u[5]; val dlen = u[7]
            if (cmd == 0x11) {
                log += "OUT ${data.hex()}"
                return data.size
            }
            val out = when {
                cmd == 0x10 -> byteArrayOf(0x02)
                cmd == 0x20 || (cmd == 0x22 && (i2c and 1) == 1) ->
                    ByteArray(dlen) { k -> ((addr * 7 + k * 13 + (i2c shr 1) * 3 + mbox) and 0xFF).toByte() }
                else -> ByteArray(0)
            }
            val resp = byteArrayOf(seq.toByte(), 0) + out
            log += "OUT ${data.hex()} IN ${resp.hex()}"
            pending = resp
            return data.size
        }

        override fun bulkIn(ep: Int, buf: ByteArray, timeoutMs: Int): Int {
            val r = pending ?: return -1
            pending = null
            r.copyInto(buf)
            return r.size
        }
    }

    private fun golden(name: String): List<String> =
        javaClass.getResource("/golden/$name")!!.readText().trimEnd('\n').split("\n")

    private fun compare(name: String, expected: List<String>, actual: List<String>) {
        for (i in 0 until minOf(expected.size, actual.size)) {
            if (expected[i] != actual[i]) {
                val ctx = expected.subList(maxOf(0, i - 3), i).joinToString("\n")
                fail("$name : 1re différence ligne ${i + 1}\n…\n$ctx\nattendu : ${expected[i]}\nobtenu  : ${actual[i]}")
            }
        }
        assertEquals("$name : nombre de lignes", expected.size, actual.size)
    }

    @Test
    fun tunerRegistersMatchPython() {
        val log = mutableListOf<String>()
        val t = Mxl5005s({ addr, data -> log += String.format("%02x %s", addr, data.hex()) }, clock = FakeClock())
        log += "# init"
        t.init()
        for (bw in longArrayOf(8_000_000, 7_000_000, 6_000_000)) {
            for (ch in 21..69) {
                val f = (306L + 8 * ch) * 1_000_000
                log += "# set_params $f $bw"
                t.setParams(f, bw)
                log += "# if ${t.ifFrequency()}"
            }
        }
        compare("tuner_writes.txt", golden("tuner_writes.txt"), log)
    }

    @Test
    fun a850SequenceMatchesPython() {
        val log = mutableListOf<String>()
        val clock = FakeClock()
        val b = Af9015(FakeLink(log), clock = clock)
        A850.ensureWarm(b, { error("pas de firmware : clé déjà chaude") }, {}, clock)
        val d = A850(b, clock = clock)
        val steps: List<Pair<String, () -> Unit>> = listOf(
            "open" to { d.open(); Unit },
            "tune 514000000 8000000" to { d.tune(514_000_000, 8_000_000) },
            "status" to { d.status(); Unit },
            "stream on" to { d.stream(true) },
            "stream off" to { d.stream(false) },
            "tune 522000000 8000000" to { d.tune(522_000_000, 8_000_000) },
            "status" to { d.status(); Unit },
            "tune 858000000 7000000" to { d.tune(858_000_000, 7_000_000) },
            "status" to { d.status(); Unit },
        )
        for ((name, fn) in steps) {
            log += "# $name"
            fn()
        }
        compare("a850_sequence.txt", golden("a850_sequence.txt"), log)
    }
}
