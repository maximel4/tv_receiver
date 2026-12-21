@file:Suppress("FunctionName", "PropertyName")

package fr.a850.tnt.tuner

import fr.a850.tnt.driver.Clock
import fr.a850.tnt.driver.SystemClock

/**
 * Tuner MaxLinear MxL5003S/MxL5005S — partie écrite à la main, port de a850/mxl5005s.py.
 * Le calcul des registres vient de Mxl5005sGen.kt (généré depuis mxl5005s_gen.py).
 * L'E/S passe par `i2cWrite(addr7, data)` (porte I2C du démodulateur gérée par l'appelant).
 * ⚠️ Ne jamais LIRE le tuner en I2C : il bloque le bus jusqu'à un débranchement.
 */

// Arithmétique des valeurs C non signées 32 bits, telle que mxl5005s_gen.py la reproduit.
internal fun u32(x: Long): Long = x and 0xFFFFFFFFL
internal fun udiv(a: Long, b: Long): Long = u32(a) / u32(b)
internal fun umod(a: Long, b: Long): Long = u32(a) % u32(b)

class TunerControl {
    var Ctrl_Num = 0L
    var size = 0L
    val addr = LongArray(25)
    val bit = LongArray(25)
    val `val` = LongArray(25)
}

class TunerReg {
    var Reg_Num = 0L
    var Reg_Val = 0L
}

/** Équivalent de af9015_mxl5005_config (af9015.c) pour l'A850. */
data class Mxl5005sConfig(
    val i2cAddress: Int = 0x63,
    val ifFreq: Long = 4_570_000,
    val xtalFreq: Long = 16_000_000,
    val agcMode: Long = 1,          // MXL_SINGLE_AGC
    val trackingFilter: Long = 1,   // MXL_TF_OFF
    val rssiEnable: Long = 1,
    val capSelect: Long = 1,
    val divOut: Long = 1,           // MXL_DIV_OUT_4
    val clockOut: Long = 0,
    val outputLoad: Long = 200,
    val top: Long = 252,            // MXL5005S_TOP_25P2
    val modMode: Long = 1,          // MXL_DIGITAL_MODE
    val ifMode: Long = 0,           // MXL_ZERO_IF
    val agcMasterByte: Int = 0x00,
)

class Mxl5005s(
    private val i2cWrite: (Int, ByteArray) -> Unit,
    private val cfg: Mxl5005sConfig = Mxl5005sConfig(),
    private val log: (String) -> Unit = {},
    private val clock: Clock = SystemClock,
) : Mxl5005sGen() {

    private companion object {
        val MASTER = mapOf(1L to 0xF3, 2L to 0x41, 3L to 0xB1, 4L to 0xF1)   // MXL_GetMasterControl
        val INIT_REGS = longArrayOf(11, 12, 13, 22, 32, 43, 44, 53, 56, 59, 73, 76, 77, 91, 134, 135,
            137, 147, 156, 166, 167, 168, 25)
        val CH_REGS = longArrayOf(14, 15, 16, 17, 22, 43, 68, 69, 70, 73, 92, 93, 106, 107, 108, 109,
            110, 111, 112, 136, 138, 149, 77, 166, 167, 168)        // variante non-_MXL_PRODUCTION
        val CH_REGS_ZEROIF = longArrayOf(43, 136)
    }

    // ------------------------------------------------ fonctions MaxLinear à pointeurs
    override fun MXL_ControlWrite_Group(a0: Long, a1: Long, a2: Long): Long {
        val controlNum = a0
        val value = a1
        val (ctrls, num) = when (a2) {
            1L -> Init_Ctrl to Init_Ctrl_Num
            2L -> CH_Ctrl to CH_Ctrl_Num
            else -> return 0
        }
        for (c in ctrls.take(num.toInt())) {
            if (c.Ctrl_Num == controlNum) {
                val size = minOf(c.size, 25L).toInt()
                if (value < (1L shl size)) {
                    for (j in 0 until size) {
                        val b = (value shr j) and 1
                        c.`val`[j] = b
                        MXL_RegWriteBit(c.addr[j] and 0xFF, c.bit[j] and 0xFF, b)
                    }
                } else {
                    return 0xFFFF       // -1 en u16
                }
            }
        }
        return 0
    }

    fun MXL_RegWriteBit(address: Long, bit: Long, bitVal: Long) {
        for (r in TunerRegs.take(TunerRegs_Num.toInt())) {
            if (r.Reg_Num == address) {
                if (bitVal != 0L) r.Reg_Val = r.Reg_Val or (1L shl bit.toInt())
                else r.Reg_Val = r.Reg_Val and (1L shl bit.toInt()).inv() and 0xFF
                break
            }
        }
    }

    fun MXL_RegRead(regNum: Long): Long {
        for (r in TunerRegs.take(104)) {
            if (r.Reg_Num == regNum) return r.Reg_Val and 0xFF
        }
        throw IllegalStateException("registre tuner $regNum introuvable")
    }

    fun MXL_ControlRead(controlNum: Long): Long {
        for ((ctrls, num) in listOf(Init_Ctrl to Init_Ctrl_Num, CH_Ctrl to CH_Ctrl_Num)) {
            for (c in ctrls.take(num.toInt())) {
                if (c.Ctrl_Num == controlNum) {
                    var s = 0L
                    for (k in 0 until c.size.toInt()) s += c.`val`[k] shl k
                    return s
                }
            }
        }
        throw IllegalStateException("contrôle tuner $controlNum introuvable")
    }

    private fun table(regs: LongArray): List<Pair<Long, Long>> = regs.map { it to MXL_RegRead(it) }

    fun MXL_GetInitRegister(): List<Pair<Long, Long>> {
        MXL_BlockInit()
        return table(INIT_REGS)
    }

    fun MXL_GetCHRegister() = table(CH_REGS)
    fun MXL_GetCHRegister_ZeroIF() = table(CH_REGS_ZEROIF)

    // ------------------------------------------------ E/S (glue Linux)
    private fun writereg(reg: Long, v: Long, latch: Boolean) {
        val data = if (latch) byteArrayOf(reg.toByte(), v.toByte(), MXL5005S_LATCH_BYTE.toByte())
        else byteArrayOf(reg.toByte(), v.toByte())
        i2cWrite(cfg.i2cAddress, data)
    }

    private fun writeregs(t: List<Pair<Long, Long>>) {
        for ((reg, v) in t.dropLast(1)) writereg(reg, v, false)
        val (reg, v) = t.last()
        writereg(reg, v, true)
    }

    private fun master(mc: Long): Long = (MASTER.getValue(mc) or cfg.agcMasterByte).toLong()

    private fun reset() {
        // Linux : en cas d'échec, simple avertissement « mxl5005s I2C reset failed »
        // (le tuner ne semble pas acquitter ce reset) ; on continue de la même façon.
        try {
            i2cWrite(cfg.i2cAddress, byteArrayOf(0xFF.toByte(), 0x00))
        } catch (e: java.io.IOException) {
            log("mxl5005s: reset I2C non acquitté (${e.message}) — ignoré comme sous Linux")
        }
    }

    private fun assignTunerMode(modType: Long, bandwidth: Long) {
        val c = cfg
        InitTunerControls()
        MXL5005_TunerConfig(c.modMode, c.ifMode, bandwidth, c.ifFreq, c.xtalFreq, c.agcMode, c.top,
            c.outputLoad, c.clockOut, c.divOut, c.capSelect, c.rssiEnable, modType, c.trackingFilter)
    }

    private fun reconfigure(modType: Long, bandwidth: Long) {
        log("mxl5005s: reconfigure type=$modType bw=$bandwidth")
        reset()
        writeregs(listOf(MASTER_CONTROL_ADDR to master(MC_SYNTH_RESET)))
        assignTunerMode(modType, bandwidth)
        writeregs(MXL_GetInitRegister())
    }

    fun init() {
        current_mode = MXL_QAM
        reconfigure(MXL_QAM, MXL5005S_BANDWIDTH_6MHZ)
    }

    fun setParams(frequencyHz: Long, bandwidthHz: Long = 8_000_000) {
        require(bandwidthHz == 6_000_000L || bandwidthHz == 7_000_000L || bandwidthHz == 8_000_000L) {
            "bande passante DVB-T : 6, 7 ou 8 MHz"
        }
        if (MXL_DVBT != current_mode || bandwidthHz != Chan_Bandwidth) {
            current_mode = MXL_DVBT
            reconfigure(MXL_DVBT, bandwidthHz)
        }
        setRfFreqHz(frequencyHz)
    }

    private fun setRfFreqHz(freq: Long) {
        // étape 0
        writeregs(listOf(MASTER_CONTROL_ADDR to master(MC_SYNTH_RESET)))
        // étape 1
        MXL_TuneRF(freq)
        val ifDivval = MXL_ControlRead(IF_DIVVAL)
        MXL_ControlWrite(SEQ_FSM_PULSE, 0)
        MXL_ControlWrite(SEQ_EXTPOWERUP, 1)
        MXL_ControlWrite(IF_DIVVAL, 8)
        writeregs(MXL_GetCHRegister() + (MASTER_CONTROL_ADDR to master(MC_LOAD_START)))
        clock.sleep(0.150)
        // étape 2
        MXL_ControlWrite(SEQ_FSM_PULSE, 1)
        MXL_ControlWrite(IF_DIVVAL, ifDivval)
        writeregs(MXL_GetCHRegister_ZeroIF() + (MASTER_CONTROL_ADDR to master(MC_LOAD_START)))
        clock.sleep(0.100)
    }

    fun ifFrequency(): Long = IF_OUT
}
