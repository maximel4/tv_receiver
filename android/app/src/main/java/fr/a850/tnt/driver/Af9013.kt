package fr.a850.tnt.driver

import kotlin.math.log10

/**
 * Démodulateur DVB-T AF9013 intégré à l'AF9015 — port de a850/af9013.py
 * (lui-même port de Linux drivers/media/dvb-frontends/af9013.c, limité à l'A850).
 */
data class Tps(
    val mode: String, val garde: String, val hierarchie: String, val modulation: String,
    val bande: String, val fecHp: String, val fecLp: String,
)

data class Stats(
    var hasSignal: Boolean = false,      // TPS verrouillé (porteuse/viterbi)
    var hasLock: Boolean = false,        // MPEG2 verrouillé (flux exploitable)
    var strengthDbm: Double? = null,
    var agc: Pair<Int, Int>? = null,     // (rf, if) brut
    var cnrDb: Double? = null,
    var ber: Double? = null,             // bits erronés / bits mesurés (après Viterbi)
    var bitErrors: Long? = null,
    var bitCount: Long? = null,
    var ucb: Int? = null,                // blocs RS non corrigés sur la fenêtre
    var ucbTotal: Long = 0,
    var tps: Tps? = null,
    var tpsLocked: Boolean = false,      // TPS relus après le verrouillage complet
)

class Af9013(
    private val b: Af9015,
    private val clk: Long = 28_000_000,
    private val ifFrequency: Long = 4_570_000,
    private val specInv: Boolean = false,
    private val clock: Clock = SystemClock,
) {
    companion object {
        const val GPIO_ON = 1
        const val GPIO_EN = 2
        const val GPIO_O = 4
        const val GPIO_HI = GPIO_ON or GPIO_EN or GPIO_O
        const val GPIO_TUNER_ON = GPIO_ON or GPIO_EN
        const val TS_MODE_USB = 0

        val MODULATIONS = mapOf(0 to "QPSK", 1 to "16-QAM", 2 to "64-QAM")
        val MODES = mapOf(0 to "2K", 1 to "8K")
        val GUARDS = mapOf(0 to "1/32", 1 to "1/16", 2 to "1/8", 3 to "1/4")
        val CODE_RATES = mapOf(0 to "1/2", 1 to "2/3", 2 to "3/4", 3 to "5/6", 4 to "7/8")
        val HIERARCHY = mapOf(0 to "aucune", 1 to "α=1", 2 to "α=2", 3 to "α=4")

        // Cadences d'accès reprises de af9013_read_status (Linux) : le démod est relié au
        // bridge par un bus I2C interne que le firmware 8051 utilise aussi ; trop de trafic
        // finit par le figer (cf. README).
        const val STATUS_FAST_S = 4.0    // après un réglage : statut lu à chaque appel pendant 4 s
        const val STATUS_PERIOD_S = 2.0  // ensuite : statut, puissance, C/N, BER au plus toutes les 2 s
    }

    private val tsMode = TS_MODE_USB
    private val tsOutputPin = 0
    private val apiVersion = byteArrayOf(0x0, 0x1, 0x9, 0x0)
    private val gpio = intArrayOf(GPIO_HI, 0, 0, GPIO_TUNER_ON)
    private var bandwidthHz = 0L
    private var firstTune = true
    private var strengthEn = 0
    private var agcLimits: IntArray? = null
    private var ucbTotal = 0L
    private var cache = Stats()
    private val lastRead = HashMap<String, Double>()
    private var tuneTime = -1e9

    // ------------------------------------------------------------------ regmap
    // Comme Linux : i2c 0x1c + octet de commande (mbox), adresse sur 3 octets.
    fun rregs(reg: Int, n: Int): ByteArray {
        if ((reg and 0xFF00) != 0xAE00) {
            val cmd = ((n - 1) shl 2) or 0b10
            return b.ctrlMsg(Af9015.READ_MEMORY, Af9015.I2C_DEMOD, reg, mbox = cmd, addrLen = 3, dataLen = n)
        }
        return ByteArray(n) { i ->
            b.ctrlMsg(Af9015.READ_MEMORY, Af9015.I2C_DEMOD, reg + i, mbox = 0b10, addrLen = 3, dataLen = 1)[0]
        }
    }

    fun rreg(reg: Int): Int = rregs(reg, 1)[0].toInt() and 0xFF

    fun wregs(reg: Int, data: ByteArray) {
        if ((reg and 0xFF00) != 0xAE00) {
            var off = 0
            while (off < data.size) {             // message I2C <= 21 octets
                val chunk = data.copyOfRange(off, minOf(off + 18, data.size))
                val cmd = ((chunk.size - 1) shl 2) or 0b11
                b.ctrlMsg(Af9015.WRITE_MEMORY, Af9015.I2C_DEMOD, reg + off, mbox = cmd, addrLen = 3, data = chunk)
                off += 18
            }
        } else {
            for (i in data.indices) {
                b.ctrlMsg(Af9015.WRITE_MEMORY, Af9015.I2C_DEMOD, reg + i, mbox = 0b11, addrLen = 3,
                    data = byteArrayOf(data[i]))
            }
        }
    }

    fun wreg(reg: Int, v: Int) = wregs(reg, byteArrayOf((v and 0xFF).toByte()))

    fun updateBits(reg: Int, mask: Int, v: Int) {
        val orig = rreg(reg)
        val new = (orig and mask.inv()) or (v and mask)
        if (new != orig) wreg(reg, new)
    }

    // ------------------------------------------------------------------ porte I2C vers le tuner
    fun gate(on: Boolean) = updateBits(0xD417, 0x08, if (on) 0x08 else 0x00)

    /** Écriture I2C brute via le bridge (cf. af9015_i2c_xfer), porte ouverte le temps du message. */
    fun tunerI2cWrite(addr7: Int, data: ByteArray) {
        val u = IntArray(data.size) { data[it].toInt() and 0xFF }
        val reg: Int; val mbox: Int; val alen: Int; val payload: ByteArray
        when (data.size) {
            1 -> { reg = u[0]; mbox = 0; alen = 1; payload = ByteArray(0) }
            2 -> { reg = (u[0] shl 8) or u[1]; mbox = 0; alen = 2; payload = ByteArray(0) }
            else -> { reg = (u[0] shl 8) or u[1]; mbox = u[2]; alen = 3; payload = data.copyOfRange(3, data.size) }
        }
        gate(true)
        try {
            b.ctrlMsg(Af9015.WRITE_I2C, addr7, reg, mbox = mbox, addrLen = alen, data = payload)
        } finally {
            gate(false)
        }
    }

    // ------------------------------------------------------------------ probe / init
    fun setGpio(gpio: Int, v: Int) {
        val addr = if (gpio == 0 || gpio == 1) 0xD735 else 0xD736
        val pos = if (gpio == 0 || gpio == 2) 0 else 4
        updateBits(addr, 0x0F shl pos, v shl pos)
    }

    /** Version du firmware du bridge (0x5103), puis GPIO. */
    fun probe(): String {
        val ver = rregs(0x5103, 4).joinToString(".") { (it.toInt() and 0xFF).toString() }
        for (i in gpio.indices) setGpio(i, gpio[i])
        return ver
    }

    // Pas de sleep() (reset 0xAEFF) : non utilisé par le pilote Python non plus (cf. af9013.py).

    fun init() {
        updateBits(0xD73A, 0x08, 0x00)      // ADC on
        updateBits(0xD417, 0x02, 0x00)      // clear reset
        updateBits(0xD417, 0x10, 0x00)      // disable reset
        wregs(0x9BF2, apiVersion)
        val adc = mapOf(28_800_000L to 0, 20_480_000L to 1, 28_000_000L to 2, 25_000_000L to 3).getValue(clk)
        updateBits(0x9BD2, 0x0F, adc)
        val u = clk * 0x80000 / 1_000_000
        wregs(0xD180, byteArrayOf(u.toByte(), (u shr 8).toByte(), (u shr 16).toByte()))
        for (e in Af9013Tables.DEMOD_INIT_TAB) updateBits(e[0], e[1], e[2])
        for (e in Af9013Tables.TUNER_INIT_TAB_MXL5005) updateBits(e[0], e[1], e[2])
        val pin = if (tsOutputPin == 7) 1 shl 3 else 0
        updateBits(0xD500, 0x0E, pin or (tsMode shl 1))
        updateBits(0xD730, 0x01, 0x01)      // LED de verrouillage
        firstTune = true
    }

    // ------------------------------------------------------------------ réglage
    /** Partie démodulateur de af9013_set_frontend (tuner réglé avant par l'appelant), paramètres en auto. */
    fun setFrontend(bandwidthHz: Long, ifFreq: Long? = null) {
        if (bandwidthHz != this.bandwidthHz) {
            wregs(0xAE00, Af9013Tables.COEFF_LUT_28MHZ.getValue(bandwidthHz).also { check(clk == 28_000_000L) })
        }
        if (bandwidthHz != this.bandwidthHz || firstTune) {
            val fIf = if (ifFreq != null && ifFreq != 0L) ifFreq else ifFrequency
            var sampling = fIf
            while (sampling > clk / 2) sampling -= clk
            val inv: Boolean
            if (sampling < 0) {
                sampling = -sampling; inv = specInv
            } else {
                inv = !specInv
            }
            var cw = (sampling * 0x800000 + clk / 2) / clk
            if (inv) cw = 0x800000 - cw
            val cw2 = 0x800000 - cw
            val buf = byteArrayOf(
                cw.toByte(), (cw shr 8).toByte(), ((cw shr 16) and 0x7F).toByte(),
                cw2.toByte(), (cw2 shr 8).toByte(), ((cw2 shr 16) and 0x7F).toByte(),
            )
            wregs(0xD140, buf.copyOfRange(0, 3))
            wregs(0x9BE7, buf)
        }
        updateBits(0xD330, 0x08, 0x08)      // efface verrou TPS
        updateBits(0xD507, 0x40, 0x00)      // efface verrou MPEG2
        updateBits(0x9BFE, 0x01, 0x00)
        updateBits(0x9BC2, 0x01, 0x00)
        val bwBits = mapOf(6_000_000L to 0, 7_000_000L to 1, 8_000_000L to 2).getValue(bandwidthHz)
        // tout en AUTO sauf la bande ; HP sélectionné
        wregs(0xD3C0, byteArrayOf(0x00, ((1 shl 4) or (bwBits shl 2)).toByte(), 0x00))
        wreg(0xAEFD, 0x00)                  // mode auto
        wreg(0xFFFF, 0x00)                  // reset FSM
        this.bandwidthHz = bandwidthHz
        firstTune = false
        ucbTotal = 0
        cache = Stats()
        lastRead.clear()
        tuneTime = clock.now()
    }

    // ------------------------------------------------------------------ mesures
    fun readTps(): Tps {
        val r = rregs(0xD3C0, 3)
        val b0 = r[0].toInt() and 0xFF
        val b1 = r[1].toInt() and 0xFF
        val b2 = r[2].toInt() and 0xFF
        return Tps(
            mode = MODES[b0 and 3] ?: "?",
            garde = GUARDS.getValue((b0 shr 2) and 3),
            hierarchie = HIERARCHY[(b0 shr 4) and 7] ?: "?",
            modulation = MODULATIONS[(b1 shr 6) and 3] ?: "?",
            bande = mapOf(0 to "6 MHz", 1 to "7 MHz", 2 to "8 MHz")[(b1 shr 2) and 3] ?: "?",
            fecHp = CODE_RATES[b2 and 7] ?: "?",
            fecLp = CODE_RATES[(b2 shr 3) and 7] ?: "?",
        )
    }

    private fun due(key: String, period: Double): Boolean {
        val now = clock.now()
        if (now - (lastRead[key] ?: -1e9) >= period) {
            lastRead[key] = now
            return true
        }
        return false
    }

    /** Statut + mesures, avec cache : appelable à n'importe quelle cadence. */
    fun readStatus(): Stats {
        val fast = clock.now() - tuneTime < STATUS_FAST_S
        val c = cache
        if (fast || due("status", STATUS_PERIOD_S)) {
            if ((rreg(0xD507) shr 6) and 1 == 1) {
                c.hasSignal = true; c.hasLock = true
            } else {
                c.hasLock = false
                c.hasSignal = (rreg(0xD330) shr 3) and 1 == 1
            }
        }

        if (due("strength", STATUS_PERIOD_S)) {
            // puissance estimée à partir de l'AGC et des bornes -50/-80 dBm du firmware
            if (strengthEn == 0) {
                if (rreg(0x9BEE) and 1 == 1) {
                    agcLimits = intArrayOf(rreg(0x9BBD), rreg(0x9BD0), rreg(0x9BE2), rreg(0x9BE4))
                    strengthEn = 1
                } else {
                    strengthEn = 2
                }
            }
            val agc = rregs(0xD07C, 2)
            val a0 = agc[0].toInt() and 0xFF
            val a1 = agc[1].toInt() and 0xFF
            c.agc = Pair(a0, a1)
            if (strengthEn == 1) {
                val (rf50, rf80, if50, if80) = agcLimits!!.toList()
                val g = a0 + a1
                val g50 = rf50 + if50
                val g80 = rf80 + if80
                if (g50 != g80) c.strengthDbm = 30.0 * (g - g80) / (g50 - g80) - 80
            }
        }

        if (!c.hasSignal) {
            c.cnrDb = null; c.tps = null
        } else {
            // 0xD2E1 bit 3 = mesure C/N prête. LECTURE SEULE comme Linux (y écrire fige le
            // démod). 1re mesure ~4 s après un réglage ; avant : valeur 0 ignorée.
            if (due("cnr", STATUS_PERIOD_S) && (rreg(0xD2E1) shr 3) and 1 == 1) {
                val r = rregs(0xD2E3, 3)
                val v = ((r[2].toInt() and 0xFF) shl 16) or ((r[1].toInt() and 0xFF) shl 8) or (r[0].toInt() and 0xFF)
                if (v != 0) {
                    val mod = (rreg(0xD3C1) shr 6) and 3
                    c.cnrDb = cnr(v.toLong(), mod)
                }
            }
            if (c.tps == null || (c.hasLock && !c.tpsLocked)) {
                c.tps = readTps()                 // une fois (relu une fois au verrouillage)
                c.tpsLocked = c.hasLock
            }
        }

        c.ucb = null
        if (!c.hasLock) {
            c.ber = null; c.bitErrors = null; c.bitCount = null
        } else if (due("ber", STATUS_PERIOD_S) && (rreg(0xD391) shr 4) and 1 == 1) {
            val r = rregs(0xD385, 7)
            fun u(i: Int) = r[i].toInt() and 0xFF
            val pkts = (u(1) shl 8) or u(0)
            c.bitErrors = ((u(4) shl 16) or (u(3) shl 8) or u(2)).toLong()
            c.bitCount = pkts.toLong() * 204 * 8
            c.ucb = (u(6) shl 8) or u(5)
            if (c.bitCount != 0L) c.ber = c.bitErrors!!.toDouble() / c.bitCount!!
            if (pkts != 10000) wregs(0xD385, byteArrayOf((10000 and 0xFF).toByte(), (10000 shr 8).toByte()))
            updateBits(0xD391, 0x20, 0x20)      // relance la fenêtre de mesure
            ucbTotal += c.ucb!!
        }
        c.ucbTotal = ucbTotal
        return c.copy()
    }
}

/** Formules de af9013_read_status (CNR en dB). */
internal fun cnr(v0: Long, mod: Int): Double? = when (mod) {
    0 -> { val v = v0.coerceIn(653799, 1689999); 13 * log10(v.toDouble() / (1690000 - v)) + 2.6 }
    1 -> { val v = v0.coerceIn(371105, 827999); 6 * log10((v - 370000).toDouble() / (828000 - v)) + 15.7 }
    2 -> { val v = v0.coerceIn(193246, 424999); 8 * log10((v - 193000).toDouble() / (425000 - v)) + 23.8 }
    else -> null
}
