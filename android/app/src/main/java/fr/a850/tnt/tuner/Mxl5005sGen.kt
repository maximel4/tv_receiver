// FICHIER GÉNÉRÉ par tools/py2kt_mxl5005s.py depuis a850/mxl5005s_gen.py — ne pas éditer.
// Source d'origine : Linux drivers/media/tuners/mxl5005s.c (GPL-2.0). Calcul seul, aucune E/S.
@file:Suppress("FunctionName", "LocalVariableName", "PropertyName", "VariableNaming",
    "ConstPropertyName", "UNUSED_VARIABLE", "UNUSED_VALUE", "ASSIGNED_BUT_NEVER_ACCESSED_VARIABLE",
    "CanBeVal", "RedundantExplicitType", "unused")

package fr.a850.tnt.tuner

const val TUNER_REGS_NUM = 104L
const val INITCTRL_NUM = 40L
const val CHCTRL_NUM = 36L
const val MXLCTRL_NUM = 189L
const val MASTER_CONTROL_ADDR = 9L
const val MXL5005S_REG_WRITING_TABLE_LEN_MAX = 104L
const val MXL5005S_LATCH_BYTE = 0xfeL
const val MXL5005S_BB_IQSWAP_ADDR = 59L
const val MXL5005S_BB_IQSWAP_MSB = 0L
const val MXL5005S_BB_IQSWAP_LSB = 0L
const val MXL5005S_BB_DLPF_BANDSEL_ADDR = 53L
const val MXL5005S_BB_DLPF_BANDSEL_MSB = 4L
const val MXL5005S_BB_DLPF_BANDSEL_LSB = 3L
const val MXL5005S_STANDARD_MODE_NUM = 2L
const val MXL5005S_BANDWIDTH_MODE_NUM = 3L
const val IF_FREQ_4570000HZ = 4570000L
const val IF_FREQ_4571429HZ = 4571429L
const val IF_FREQ_5380000HZ = 5380000L
const val IF_FREQ_36000000HZ = 36000000L
const val IF_FREQ_36125000HZ = 36125000L
const val IF_FREQ_36166667HZ = 36166667L
const val IF_FREQ_44000000HZ = 44000000L
const val CRYSTAL_FREQ_4000000HZ = 4000000L
const val CRYSTAL_FREQ_16000000HZ = 16000000L
const val CRYSTAL_FREQ_25000000HZ = 25000000L
const val CRYSTAL_FREQ_28800000HZ = 28800000L
const val MXL_DUAL_AGC = 0L
const val MXL_SINGLE_AGC = 1L
const val MXL_TF_DEFAULT = 0L
const val MXL_TF_OFF = 1L
const val MXL_TF_C = 2L
const val MXL_TF_C_H = 3L
const val MXL_TF_D = 4L
const val MXL_TF_D_L = 5L
const val MXL_TF_E = 6L
const val MXL_TF_F = 7L
const val MXL_TF_E_2 = 8L
const val MXL_TF_E_NA = 9L
const val MXL_TF_G = 10L
const val MXL_RSSI_DISABLE = 0L
const val MXL_RSSI_ENABLE = 1L
const val MXL_CAP_SEL_DISABLE = 0L
const val MXL_CAP_SEL_ENABLE = 1L
const val MXL_DIV_OUT_1 = 0L
const val MXL_DIV_OUT_4 = 1L
const val MXL_CLOCK_OUT_DISABLE = 0L
const val MXL_CLOCK_OUT_ENABLE = 1L
const val MXL5005S_IF_OUTPUT_LOAD_200_OHM = 200L
const val MXL5005S_IF_OUTPUT_LOAD_300_OHM = 300L
const val MXL5005S_TOP_5P5 = 55L
const val MXL5005S_TOP_7P2 = 72L
const val MXL5005S_TOP_9P2 = 92L
const val MXL5005S_TOP_11P0 = 110L
const val MXL5005S_TOP_12P9 = 129L
const val MXL5005S_TOP_14P7 = 147L
const val MXL5005S_TOP_16P8 = 168L
const val MXL5005S_TOP_19P4 = 194L
const val MXL5005S_TOP_21P2 = 212L
const val MXL5005S_TOP_23P2 = 232L
const val MXL5005S_TOP_25P2 = 252L
const val MXL5005S_TOP_27P1 = 271L
const val MXL5005S_TOP_29P2 = 292L
const val MXL5005S_TOP_31P7 = 317L
const val MXL5005S_TOP_34P9 = 349L
const val MXL_ANALOG_MODE = 0L
const val MXL_DIGITAL_MODE = 1L
const val MXL_ZERO_IF = 0L
const val MXL_LOW_IF = 1L
const val MC_LOAD_START = 1L
const val MC_POWER_DOWN = 2L
const val MC_SYNTH_RESET = 3L
const val MC_SEQ_OFF = 4L
const val MXL_DEFAULT_MODULATION = 0L
const val MXL_DVBT = 1L
const val MXL_ATSC = 2L
const val MXL_QAM = 3L
const val MXL_ANALOG_CABLE = 4L
const val MXL_ANALOG_OTA = 5L
const val DN_IQTN_AMP_CUT = 1L
const val BB_MODE = 2L
const val BB_BUF = 3L
const val BB_BUF_OA = 4L
const val BB_ALPF_BANDSELECT = 5L
const val BB_IQSWAP = 6L
const val BB_DLPF_BANDSEL = 7L
const val RFSYN_CHP_GAIN = 8L
const val RFSYN_EN_CHP_HIGAIN = 9L
const val AGC_IF = 10L
const val AGC_RF = 11L
const val IF_DIVVAL = 12L
const val IF_VCO_BIAS = 13L
const val CHCAL_INT_MOD_IF = 14L
const val CHCAL_FRAC_MOD_IF = 15L
const val DRV_RES_SEL = 16L
const val I_DRIVER = 17L
const val EN_AAF = 18L
const val EN_3P = 19L
const val EN_AUX_3P = 20L
const val SEL_AAF_BAND = 21L
const val SEQ_ENCLK16_CLK_OUT = 22L
const val SEQ_SEL4_16B = 23L
const val XTAL_CAPSELECT = 24L
const val IF_SEL_DBL = 25L
const val RFSYN_R_DIV = 26L
const val SEQ_EXTSYNTHCALIF = 27L
const val SEQ_EXTDCCAL = 28L
const val AGC_EN_RSSI = 29L
const val RFA_ENCLKRFAGC = 30L
const val RFA_RSSI_REFH = 31L
const val RFA_RSSI_REF = 32L
const val RFA_RSSI_REFL = 33L
const val RFA_FLR = 34L
const val RFA_CEIL = 35L
const val SEQ_EXTIQFSMPULSE = 36L
const val OVERRIDE_1 = 37L
const val BB_INITSTATE_DLPF_TUNE = 38L
const val TG_R_DIV = 39L
const val EN_CHP_LIN_B = 40L
const val DN_POLY = 51L
const val DN_RFGAIN = 52L
const val DN_CAP_RFLPF = 53L
const val DN_EN_VHFUHFBAR = 54L
const val DN_GAIN_ADJUST = 55L
const val DN_IQTNBUF_AMP = 56L
const val DN_IQTNGNBFBIAS_BST = 57L
const val RFSYN_EN_OUTMUX = 58L
const val RFSYN_SEL_VCO_OUT = 59L
const val RFSYN_SEL_VCO_HI = 60L
const val RFSYN_SEL_DIVM = 61L
const val RFSYN_RF_DIV_BIAS = 62L
const val DN_SEL_FREQ = 63L
const val RFSYN_VCO_BIAS = 64L
const val CHCAL_INT_MOD_RF = 65L
const val CHCAL_FRAC_MOD_RF = 66L
const val RFSYN_LPF_R = 67L
const val CHCAL_EN_INT_RF = 68L
const val TG_LO_DIVVAL = 69L
const val TG_LO_SELVAL = 70L
const val TG_DIV_VAL = 71L
const val TG_VCO_BIAS = 72L
const val SEQ_EXTPOWERUP = 73L
const val OVERRIDE_2 = 74L
const val OVERRIDE_3 = 75L
const val OVERRIDE_4 = 76L
const val SEQ_FSM_PULSE = 77L
const val GPIO_4B = 78L
const val GPIO_3B = 79L
const val GPIO_4 = 80L
const val GPIO_3 = 81L
const val GPIO_1B = 82L
const val DAC_A_ENABLE = 83L
const val DAC_B_ENABLE = 84L
const val DAC_DIN_A = 85L
const val DAC_DIN_B = 86L
const val MXL5005S_STANDARD_DVBT = 0L
const val MXL5005S_STANDARD_ATSC = 1L
const val MXL5005S_BANDWIDTH_6MHZ = 6000000L
const val MXL5005S_BANDWIDTH_7MHZ = 7000000L
const val MXL5005S_BANDWIDTH_8MHZ = 8000000L

abstract class Mxl5005sGen {
    var Mode = 0L
    var IF_Mode = 0L
    var Chan_Bandwidth = 0L
    var IF_OUT = 0L
    var IF_OUT_LOAD = 0L
    var RF_IN = 0L
    var Fxtal = 0L
    var AGC_Mode = 0L
    var TOP = 0L
    var CLOCK_OUT = 0L
    var DIV_OUT = 0L
    var CAPSELECT = 0L
    var EN_RSSI = 0L
    var Mod_Type = 0L
    var TF_Type = 0L
    var RF_LO = 0L
    var IF_LO = 0L
    var TG_LO = 0L
    var Init_Ctrl_Num = 0L
    var CH_Ctrl_Num = 0L
    var MXL_Ctrl_Num = 0L
    var TunerRegs_Num = 0L
    var current_mode = 0L
    class GenConfig { var qam_gain = 0L }
    val config = GenConfig()
    val Init_Ctrl = Array(INITCTRL_NUM.toInt()) { TunerControl() }
    val CH_Ctrl = Array(CHCTRL_NUM.toInt()) { TunerControl() }
    val MXL_Ctrl = Array(MXLCTRL_NUM.toInt()) { TunerControl() }
    val TunerRegs = Array(TUNER_REGS_NUM.toInt()) { TunerReg() }

    abstract fun MXL_ControlWrite_Group(a0: Long, a1: Long, a2: Long): Long

    fun MXL5005_RegisterInit(): Long {
        this.TunerRegs_Num = TUNER_REGS_NUM
        this.TunerRegs[0].Reg_Num = 9L
        this.TunerRegs[0].Reg_Val = 0x40L
        this.TunerRegs[1].Reg_Num = 11L
        this.TunerRegs[1].Reg_Val = 0x19L
        this.TunerRegs[2].Reg_Num = 12L
        this.TunerRegs[2].Reg_Val = 0x60L
        this.TunerRegs[3].Reg_Num = 13L
        this.TunerRegs[3].Reg_Val = 0x00L
        this.TunerRegs[4].Reg_Num = 14L
        this.TunerRegs[4].Reg_Val = 0x00L
        this.TunerRegs[5].Reg_Num = 15L
        this.TunerRegs[5].Reg_Val = 0xC0L
        this.TunerRegs[6].Reg_Num = 16L
        this.TunerRegs[6].Reg_Val = 0x00L
        this.TunerRegs[7].Reg_Num = 17L
        this.TunerRegs[7].Reg_Val = 0x00L
        this.TunerRegs[8].Reg_Num = 18L
        this.TunerRegs[8].Reg_Val = 0x00L
        this.TunerRegs[9].Reg_Num = 19L
        this.TunerRegs[9].Reg_Val = 0x34L
        this.TunerRegs[10].Reg_Num = 21L
        this.TunerRegs[10].Reg_Val = 0x00L
        this.TunerRegs[11].Reg_Num = 22L
        this.TunerRegs[11].Reg_Val = 0x6BL
        this.TunerRegs[12].Reg_Num = 23L
        this.TunerRegs[12].Reg_Val = 0x35L
        this.TunerRegs[13].Reg_Num = 24L
        this.TunerRegs[13].Reg_Val = 0x70L
        this.TunerRegs[14].Reg_Num = 25L
        this.TunerRegs[14].Reg_Val = 0x3EL
        this.TunerRegs[15].Reg_Num = 26L
        this.TunerRegs[15].Reg_Val = 0x82L
        this.TunerRegs[16].Reg_Num = 31L
        this.TunerRegs[16].Reg_Val = 0x00L
        this.TunerRegs[17].Reg_Num = 32L
        this.TunerRegs[17].Reg_Val = 0x40L
        this.TunerRegs[18].Reg_Num = 33L
        this.TunerRegs[18].Reg_Val = 0x53L
        this.TunerRegs[19].Reg_Num = 34L
        this.TunerRegs[19].Reg_Val = 0x81L
        this.TunerRegs[20].Reg_Num = 35L
        this.TunerRegs[20].Reg_Val = 0xC9L
        this.TunerRegs[21].Reg_Num = 36L
        this.TunerRegs[21].Reg_Val = 0x01L
        this.TunerRegs[22].Reg_Num = 37L
        this.TunerRegs[22].Reg_Val = 0x00L
        this.TunerRegs[23].Reg_Num = 41L
        this.TunerRegs[23].Reg_Val = 0x00L
        this.TunerRegs[24].Reg_Num = 42L
        this.TunerRegs[24].Reg_Val = 0xF8L
        this.TunerRegs[25].Reg_Num = 43L
        this.TunerRegs[25].Reg_Val = 0x43L
        this.TunerRegs[26].Reg_Num = 44L
        this.TunerRegs[26].Reg_Val = 0x20L
        this.TunerRegs[27].Reg_Num = 45L
        this.TunerRegs[27].Reg_Val = 0x80L
        this.TunerRegs[28].Reg_Num = 46L
        this.TunerRegs[28].Reg_Val = 0x88L
        this.TunerRegs[29].Reg_Num = 47L
        this.TunerRegs[29].Reg_Val = 0x86L
        this.TunerRegs[30].Reg_Num = 48L
        this.TunerRegs[30].Reg_Val = 0x00L
        this.TunerRegs[31].Reg_Num = 49L
        this.TunerRegs[31].Reg_Val = 0x00L
        this.TunerRegs[32].Reg_Num = 53L
        this.TunerRegs[32].Reg_Val = 0x94L
        this.TunerRegs[33].Reg_Num = 54L
        this.TunerRegs[33].Reg_Val = 0xFAL
        this.TunerRegs[34].Reg_Num = 55L
        this.TunerRegs[34].Reg_Val = 0x92L
        this.TunerRegs[35].Reg_Num = 56L
        this.TunerRegs[35].Reg_Val = 0x80L
        this.TunerRegs[36].Reg_Num = 57L
        this.TunerRegs[36].Reg_Val = 0x41L
        this.TunerRegs[37].Reg_Num = 58L
        this.TunerRegs[37].Reg_Val = 0xDBL
        this.TunerRegs[38].Reg_Num = 59L
        this.TunerRegs[38].Reg_Val = 0x00L
        this.TunerRegs[39].Reg_Num = 60L
        this.TunerRegs[39].Reg_Val = 0x00L
        this.TunerRegs[40].Reg_Num = 61L
        this.TunerRegs[40].Reg_Val = 0x00L
        this.TunerRegs[41].Reg_Num = 62L
        this.TunerRegs[41].Reg_Val = 0x00L
        this.TunerRegs[42].Reg_Num = 65L
        this.TunerRegs[42].Reg_Val = 0xF8L
        this.TunerRegs[43].Reg_Num = 66L
        this.TunerRegs[43].Reg_Val = 0xE4L
        this.TunerRegs[44].Reg_Num = 67L
        this.TunerRegs[44].Reg_Val = 0x90L
        this.TunerRegs[45].Reg_Num = 68L
        this.TunerRegs[45].Reg_Val = 0xC0L
        this.TunerRegs[46].Reg_Num = 69L
        this.TunerRegs[46].Reg_Val = 0x01L
        this.TunerRegs[47].Reg_Num = 70L
        this.TunerRegs[47].Reg_Val = 0x50L
        this.TunerRegs[48].Reg_Num = 71L
        this.TunerRegs[48].Reg_Val = 0x06L
        this.TunerRegs[49].Reg_Num = 72L
        this.TunerRegs[49].Reg_Val = 0x00L
        this.TunerRegs[50].Reg_Num = 73L
        this.TunerRegs[50].Reg_Val = 0x20L
        this.TunerRegs[51].Reg_Num = 76L
        this.TunerRegs[51].Reg_Val = 0xBBL
        this.TunerRegs[52].Reg_Num = 77L
        this.TunerRegs[52].Reg_Val = 0x13L
        this.TunerRegs[53].Reg_Num = 81L
        this.TunerRegs[53].Reg_Val = 0x04L
        this.TunerRegs[54].Reg_Num = 82L
        this.TunerRegs[54].Reg_Val = 0x75L
        this.TunerRegs[55].Reg_Num = 83L
        this.TunerRegs[55].Reg_Val = 0x00L
        this.TunerRegs[56].Reg_Num = 84L
        this.TunerRegs[56].Reg_Val = 0x00L
        this.TunerRegs[57].Reg_Num = 85L
        this.TunerRegs[57].Reg_Val = 0x00L
        this.TunerRegs[58].Reg_Num = 91L
        this.TunerRegs[58].Reg_Val = 0x70L
        this.TunerRegs[59].Reg_Num = 92L
        this.TunerRegs[59].Reg_Val = 0x00L
        this.TunerRegs[60].Reg_Num = 93L
        this.TunerRegs[60].Reg_Val = 0x00L
        this.TunerRegs[61].Reg_Num = 94L
        this.TunerRegs[61].Reg_Val = 0x00L
        this.TunerRegs[62].Reg_Num = 95L
        this.TunerRegs[62].Reg_Val = 0x0CL
        this.TunerRegs[63].Reg_Num = 96L
        this.TunerRegs[63].Reg_Val = 0x00L
        this.TunerRegs[64].Reg_Num = 97L
        this.TunerRegs[64].Reg_Val = 0x00L
        this.TunerRegs[65].Reg_Num = 98L
        this.TunerRegs[65].Reg_Val = 0xE2L
        this.TunerRegs[66].Reg_Num = 99L
        this.TunerRegs[66].Reg_Val = 0x00L
        this.TunerRegs[67].Reg_Num = 100L
        this.TunerRegs[67].Reg_Val = 0x00L
        this.TunerRegs[68].Reg_Num = 101L
        this.TunerRegs[68].Reg_Val = 0x12L
        this.TunerRegs[69].Reg_Num = 102L
        this.TunerRegs[69].Reg_Val = 0x80L
        this.TunerRegs[70].Reg_Num = 103L
        this.TunerRegs[70].Reg_Val = 0x32L
        this.TunerRegs[71].Reg_Num = 104L
        this.TunerRegs[71].Reg_Val = 0xB4L
        this.TunerRegs[72].Reg_Num = 105L
        this.TunerRegs[72].Reg_Val = 0x60L
        this.TunerRegs[73].Reg_Num = 106L
        this.TunerRegs[73].Reg_Val = 0x83L
        this.TunerRegs[74].Reg_Num = 107L
        this.TunerRegs[74].Reg_Val = 0x84L
        this.TunerRegs[75].Reg_Num = 108L
        this.TunerRegs[75].Reg_Val = 0x9CL
        this.TunerRegs[76].Reg_Num = 109L
        this.TunerRegs[76].Reg_Val = 0x02L
        this.TunerRegs[77].Reg_Num = 110L
        this.TunerRegs[77].Reg_Val = 0x81L
        this.TunerRegs[78].Reg_Num = 111L
        this.TunerRegs[78].Reg_Val = 0xC0L
        this.TunerRegs[79].Reg_Num = 112L
        this.TunerRegs[79].Reg_Val = 0x10L
        this.TunerRegs[80].Reg_Num = 131L
        this.TunerRegs[80].Reg_Val = 0x8AL
        this.TunerRegs[81].Reg_Num = 132L
        this.TunerRegs[81].Reg_Val = 0x10L
        this.TunerRegs[82].Reg_Num = 133L
        this.TunerRegs[82].Reg_Val = 0x24L
        this.TunerRegs[83].Reg_Num = 134L
        this.TunerRegs[83].Reg_Val = 0x00L
        this.TunerRegs[84].Reg_Num = 135L
        this.TunerRegs[84].Reg_Val = 0x00L
        this.TunerRegs[85].Reg_Num = 136L
        this.TunerRegs[85].Reg_Val = 0x7EL
        this.TunerRegs[86].Reg_Num = 137L
        this.TunerRegs[86].Reg_Val = 0x40L
        this.TunerRegs[87].Reg_Num = 138L
        this.TunerRegs[87].Reg_Val = 0x38L
        this.TunerRegs[88].Reg_Num = 146L
        this.TunerRegs[88].Reg_Val = 0xF6L
        this.TunerRegs[89].Reg_Num = 147L
        this.TunerRegs[89].Reg_Val = 0x1AL
        this.TunerRegs[90].Reg_Num = 148L
        this.TunerRegs[90].Reg_Val = 0x62L
        this.TunerRegs[91].Reg_Num = 149L
        this.TunerRegs[91].Reg_Val = 0x33L
        this.TunerRegs[92].Reg_Num = 150L
        this.TunerRegs[92].Reg_Val = 0x80L
        this.TunerRegs[93].Reg_Num = 156L
        this.TunerRegs[93].Reg_Val = 0x56L
        this.TunerRegs[94].Reg_Num = 157L
        this.TunerRegs[94].Reg_Val = 0x17L
        this.TunerRegs[95].Reg_Num = 158L
        this.TunerRegs[95].Reg_Val = 0xA9L
        this.TunerRegs[96].Reg_Num = 159L
        this.TunerRegs[96].Reg_Val = 0x00L
        this.TunerRegs[97].Reg_Num = 160L
        this.TunerRegs[97].Reg_Val = 0x00L
        this.TunerRegs[98].Reg_Num = 161L
        this.TunerRegs[98].Reg_Val = 0x00L
        this.TunerRegs[99].Reg_Num = 162L
        this.TunerRegs[99].Reg_Val = 0x40L
        this.TunerRegs[100].Reg_Num = 166L
        this.TunerRegs[100].Reg_Val = 0xAEL
        this.TunerRegs[101].Reg_Num = 167L
        this.TunerRegs[101].Reg_Val = 0x1BL
        this.TunerRegs[102].Reg_Num = 168L
        this.TunerRegs[102].Reg_Val = 0xF2L
        this.TunerRegs[103].Reg_Num = 195L
        this.TunerRegs[103].Reg_Val = 0x00L
        return 0L
    }

    fun MXL5005_ControlInit(): Long {
        this.Init_Ctrl_Num = INITCTRL_NUM
        this.Init_Ctrl[0].Ctrl_Num = DN_IQTN_AMP_CUT
        this.Init_Ctrl[0].size = 1L
        this.Init_Ctrl[0].addr[0] = 73L
        this.Init_Ctrl[0].bit[0] = 7L
        this.Init_Ctrl[0].`val`[0] = 0L
        this.Init_Ctrl[1].Ctrl_Num = BB_MODE
        this.Init_Ctrl[1].size = 1L
        this.Init_Ctrl[1].addr[0] = 53L
        this.Init_Ctrl[1].bit[0] = 2L
        this.Init_Ctrl[1].`val`[0] = 1L
        this.Init_Ctrl[2].Ctrl_Num = BB_BUF
        this.Init_Ctrl[2].size = 2L
        this.Init_Ctrl[2].addr[0] = 53L
        this.Init_Ctrl[2].bit[0] = 1L
        this.Init_Ctrl[2].`val`[0] = 0L
        this.Init_Ctrl[2].addr[1] = 57L
        this.Init_Ctrl[2].bit[1] = 0L
        this.Init_Ctrl[2].`val`[1] = 1L
        this.Init_Ctrl[3].Ctrl_Num = BB_BUF_OA
        this.Init_Ctrl[3].size = 1L
        this.Init_Ctrl[3].addr[0] = 53L
        this.Init_Ctrl[3].bit[0] = 0L
        this.Init_Ctrl[3].`val`[0] = 0L
        this.Init_Ctrl[4].Ctrl_Num = BB_ALPF_BANDSELECT
        this.Init_Ctrl[4].size = 3L
        this.Init_Ctrl[4].addr[0] = 53L
        this.Init_Ctrl[4].bit[0] = 5L
        this.Init_Ctrl[4].`val`[0] = 0L
        this.Init_Ctrl[4].addr[1] = 53L
        this.Init_Ctrl[4].bit[1] = 6L
        this.Init_Ctrl[4].`val`[1] = 0L
        this.Init_Ctrl[4].addr[2] = 53L
        this.Init_Ctrl[4].bit[2] = 7L
        this.Init_Ctrl[4].`val`[2] = 1L
        this.Init_Ctrl[5].Ctrl_Num = BB_IQSWAP
        this.Init_Ctrl[5].size = 1L
        this.Init_Ctrl[5].addr[0] = 59L
        this.Init_Ctrl[5].bit[0] = 0L
        this.Init_Ctrl[5].`val`[0] = 0L
        this.Init_Ctrl[6].Ctrl_Num = BB_DLPF_BANDSEL
        this.Init_Ctrl[6].size = 2L
        this.Init_Ctrl[6].addr[0] = 53L
        this.Init_Ctrl[6].bit[0] = 3L
        this.Init_Ctrl[6].`val`[0] = 0L
        this.Init_Ctrl[6].addr[1] = 53L
        this.Init_Ctrl[6].bit[1] = 4L
        this.Init_Ctrl[6].`val`[1] = 1L
        this.Init_Ctrl[7].Ctrl_Num = RFSYN_CHP_GAIN
        this.Init_Ctrl[7].size = 4L
        this.Init_Ctrl[7].addr[0] = 22L
        this.Init_Ctrl[7].bit[0] = 4L
        this.Init_Ctrl[7].`val`[0] = 0L
        this.Init_Ctrl[7].addr[1] = 22L
        this.Init_Ctrl[7].bit[1] = 5L
        this.Init_Ctrl[7].`val`[1] = 1L
        this.Init_Ctrl[7].addr[2] = 22L
        this.Init_Ctrl[7].bit[2] = 6L
        this.Init_Ctrl[7].`val`[2] = 1L
        this.Init_Ctrl[7].addr[3] = 22L
        this.Init_Ctrl[7].bit[3] = 7L
        this.Init_Ctrl[7].`val`[3] = 0L
        this.Init_Ctrl[8].Ctrl_Num = RFSYN_EN_CHP_HIGAIN
        this.Init_Ctrl[8].size = 1L
        this.Init_Ctrl[8].addr[0] = 22L
        this.Init_Ctrl[8].bit[0] = 2L
        this.Init_Ctrl[8].`val`[0] = 0L
        this.Init_Ctrl[9].Ctrl_Num = AGC_IF
        this.Init_Ctrl[9].size = 4L
        this.Init_Ctrl[9].addr[0] = 76L
        this.Init_Ctrl[9].bit[0] = 0L
        this.Init_Ctrl[9].`val`[0] = 1L
        this.Init_Ctrl[9].addr[1] = 76L
        this.Init_Ctrl[9].bit[1] = 1L
        this.Init_Ctrl[9].`val`[1] = 1L
        this.Init_Ctrl[9].addr[2] = 76L
        this.Init_Ctrl[9].bit[2] = 2L
        this.Init_Ctrl[9].`val`[2] = 0L
        this.Init_Ctrl[9].addr[3] = 76L
        this.Init_Ctrl[9].bit[3] = 3L
        this.Init_Ctrl[9].`val`[3] = 1L
        this.Init_Ctrl[10].Ctrl_Num = AGC_RF
        this.Init_Ctrl[10].size = 4L
        this.Init_Ctrl[10].addr[0] = 76L
        this.Init_Ctrl[10].bit[0] = 4L
        this.Init_Ctrl[10].`val`[0] = 1L
        this.Init_Ctrl[10].addr[1] = 76L
        this.Init_Ctrl[10].bit[1] = 5L
        this.Init_Ctrl[10].`val`[1] = 1L
        this.Init_Ctrl[10].addr[2] = 76L
        this.Init_Ctrl[10].bit[2] = 6L
        this.Init_Ctrl[10].`val`[2] = 0L
        this.Init_Ctrl[10].addr[3] = 76L
        this.Init_Ctrl[10].bit[3] = 7L
        this.Init_Ctrl[10].`val`[3] = 1L
        this.Init_Ctrl[11].Ctrl_Num = IF_DIVVAL
        this.Init_Ctrl[11].size = 5L
        this.Init_Ctrl[11].addr[0] = 43L
        this.Init_Ctrl[11].bit[0] = 3L
        this.Init_Ctrl[11].`val`[0] = 0L
        this.Init_Ctrl[11].addr[1] = 43L
        this.Init_Ctrl[11].bit[1] = 4L
        this.Init_Ctrl[11].`val`[1] = 0L
        this.Init_Ctrl[11].addr[2] = 43L
        this.Init_Ctrl[11].bit[2] = 5L
        this.Init_Ctrl[11].`val`[2] = 0L
        this.Init_Ctrl[11].addr[3] = 43L
        this.Init_Ctrl[11].bit[3] = 6L
        this.Init_Ctrl[11].`val`[3] = 1L
        this.Init_Ctrl[11].addr[4] = 43L
        this.Init_Ctrl[11].bit[4] = 7L
        this.Init_Ctrl[11].`val`[4] = 0L
        this.Init_Ctrl[12].Ctrl_Num = IF_VCO_BIAS
        this.Init_Ctrl[12].size = 6L
        this.Init_Ctrl[12].addr[0] = 44L
        this.Init_Ctrl[12].bit[0] = 2L
        this.Init_Ctrl[12].`val`[0] = 0L
        this.Init_Ctrl[12].addr[1] = 44L
        this.Init_Ctrl[12].bit[1] = 3L
        this.Init_Ctrl[12].`val`[1] = 0L
        this.Init_Ctrl[12].addr[2] = 44L
        this.Init_Ctrl[12].bit[2] = 4L
        this.Init_Ctrl[12].`val`[2] = 0L
        this.Init_Ctrl[12].addr[3] = 44L
        this.Init_Ctrl[12].bit[3] = 5L
        this.Init_Ctrl[12].`val`[3] = 1L
        this.Init_Ctrl[12].addr[4] = 44L
        this.Init_Ctrl[12].bit[4] = 6L
        this.Init_Ctrl[12].`val`[4] = 0L
        this.Init_Ctrl[12].addr[5] = 44L
        this.Init_Ctrl[12].bit[5] = 7L
        this.Init_Ctrl[12].`val`[5] = 0L
        this.Init_Ctrl[13].Ctrl_Num = CHCAL_INT_MOD_IF
        this.Init_Ctrl[13].size = 7L
        this.Init_Ctrl[13].addr[0] = 11L
        this.Init_Ctrl[13].bit[0] = 0L
        this.Init_Ctrl[13].`val`[0] = 1L
        this.Init_Ctrl[13].addr[1] = 11L
        this.Init_Ctrl[13].bit[1] = 1L
        this.Init_Ctrl[13].`val`[1] = 0L
        this.Init_Ctrl[13].addr[2] = 11L
        this.Init_Ctrl[13].bit[2] = 2L
        this.Init_Ctrl[13].`val`[2] = 0L
        this.Init_Ctrl[13].addr[3] = 11L
        this.Init_Ctrl[13].bit[3] = 3L
        this.Init_Ctrl[13].`val`[3] = 1L
        this.Init_Ctrl[13].addr[4] = 11L
        this.Init_Ctrl[13].bit[4] = 4L
        this.Init_Ctrl[13].`val`[4] = 1L
        this.Init_Ctrl[13].addr[5] = 11L
        this.Init_Ctrl[13].bit[5] = 5L
        this.Init_Ctrl[13].`val`[5] = 0L
        this.Init_Ctrl[13].addr[6] = 11L
        this.Init_Ctrl[13].bit[6] = 6L
        this.Init_Ctrl[13].`val`[6] = 0L
        this.Init_Ctrl[14].Ctrl_Num = CHCAL_FRAC_MOD_IF
        this.Init_Ctrl[14].size = 16L
        this.Init_Ctrl[14].addr[0] = 13L
        this.Init_Ctrl[14].bit[0] = 0L
        this.Init_Ctrl[14].`val`[0] = 0L
        this.Init_Ctrl[14].addr[1] = 13L
        this.Init_Ctrl[14].bit[1] = 1L
        this.Init_Ctrl[14].`val`[1] = 0L
        this.Init_Ctrl[14].addr[2] = 13L
        this.Init_Ctrl[14].bit[2] = 2L
        this.Init_Ctrl[14].`val`[2] = 0L
        this.Init_Ctrl[14].addr[3] = 13L
        this.Init_Ctrl[14].bit[3] = 3L
        this.Init_Ctrl[14].`val`[3] = 0L
        this.Init_Ctrl[14].addr[4] = 13L
        this.Init_Ctrl[14].bit[4] = 4L
        this.Init_Ctrl[14].`val`[4] = 0L
        this.Init_Ctrl[14].addr[5] = 13L
        this.Init_Ctrl[14].bit[5] = 5L
        this.Init_Ctrl[14].`val`[5] = 0L
        this.Init_Ctrl[14].addr[6] = 13L
        this.Init_Ctrl[14].bit[6] = 6L
        this.Init_Ctrl[14].`val`[6] = 0L
        this.Init_Ctrl[14].addr[7] = 13L
        this.Init_Ctrl[14].bit[7] = 7L
        this.Init_Ctrl[14].`val`[7] = 0L
        this.Init_Ctrl[14].addr[8] = 12L
        this.Init_Ctrl[14].bit[8] = 0L
        this.Init_Ctrl[14].`val`[8] = 0L
        this.Init_Ctrl[14].addr[9] = 12L
        this.Init_Ctrl[14].bit[9] = 1L
        this.Init_Ctrl[14].`val`[9] = 0L
        this.Init_Ctrl[14].addr[10] = 12L
        this.Init_Ctrl[14].bit[10] = 2L
        this.Init_Ctrl[14].`val`[10] = 0L
        this.Init_Ctrl[14].addr[11] = 12L
        this.Init_Ctrl[14].bit[11] = 3L
        this.Init_Ctrl[14].`val`[11] = 0L
        this.Init_Ctrl[14].addr[12] = 12L
        this.Init_Ctrl[14].bit[12] = 4L
        this.Init_Ctrl[14].`val`[12] = 0L
        this.Init_Ctrl[14].addr[13] = 12L
        this.Init_Ctrl[14].bit[13] = 5L
        this.Init_Ctrl[14].`val`[13] = 1L
        this.Init_Ctrl[14].addr[14] = 12L
        this.Init_Ctrl[14].bit[14] = 6L
        this.Init_Ctrl[14].`val`[14] = 1L
        this.Init_Ctrl[14].addr[15] = 12L
        this.Init_Ctrl[14].bit[15] = 7L
        this.Init_Ctrl[14].`val`[15] = 0L
        this.Init_Ctrl[15].Ctrl_Num = DRV_RES_SEL
        this.Init_Ctrl[15].size = 3L
        this.Init_Ctrl[15].addr[0] = 147L
        this.Init_Ctrl[15].bit[0] = 2L
        this.Init_Ctrl[15].`val`[0] = 0L
        this.Init_Ctrl[15].addr[1] = 147L
        this.Init_Ctrl[15].bit[1] = 3L
        this.Init_Ctrl[15].`val`[1] = 1L
        this.Init_Ctrl[15].addr[2] = 147L
        this.Init_Ctrl[15].bit[2] = 4L
        this.Init_Ctrl[15].`val`[2] = 1L
        this.Init_Ctrl[16].Ctrl_Num = I_DRIVER
        this.Init_Ctrl[16].size = 2L
        this.Init_Ctrl[16].addr[0] = 147L
        this.Init_Ctrl[16].bit[0] = 0L
        this.Init_Ctrl[16].`val`[0] = 0L
        this.Init_Ctrl[16].addr[1] = 147L
        this.Init_Ctrl[16].bit[1] = 1L
        this.Init_Ctrl[16].`val`[1] = 1L
        this.Init_Ctrl[17].Ctrl_Num = EN_AAF
        this.Init_Ctrl[17].size = 1L
        this.Init_Ctrl[17].addr[0] = 147L
        this.Init_Ctrl[17].bit[0] = 7L
        this.Init_Ctrl[17].`val`[0] = 0L
        this.Init_Ctrl[18].Ctrl_Num = EN_3P
        this.Init_Ctrl[18].size = 1L
        this.Init_Ctrl[18].addr[0] = 147L
        this.Init_Ctrl[18].bit[0] = 6L
        this.Init_Ctrl[18].`val`[0] = 0L
        this.Init_Ctrl[19].Ctrl_Num = EN_AUX_3P
        this.Init_Ctrl[19].size = 1L
        this.Init_Ctrl[19].addr[0] = 156L
        this.Init_Ctrl[19].bit[0] = 0L
        this.Init_Ctrl[19].`val`[0] = 0L
        this.Init_Ctrl[20].Ctrl_Num = SEL_AAF_BAND
        this.Init_Ctrl[20].size = 1L
        this.Init_Ctrl[20].addr[0] = 147L
        this.Init_Ctrl[20].bit[0] = 5L
        this.Init_Ctrl[20].`val`[0] = 0L
        this.Init_Ctrl[21].Ctrl_Num = SEQ_ENCLK16_CLK_OUT
        this.Init_Ctrl[21].size = 1L
        this.Init_Ctrl[21].addr[0] = 137L
        this.Init_Ctrl[21].bit[0] = 4L
        this.Init_Ctrl[21].`val`[0] = 0L
        this.Init_Ctrl[22].Ctrl_Num = SEQ_SEL4_16B
        this.Init_Ctrl[22].size = 1L
        this.Init_Ctrl[22].addr[0] = 137L
        this.Init_Ctrl[22].bit[0] = 7L
        this.Init_Ctrl[22].`val`[0] = 0L
        this.Init_Ctrl[23].Ctrl_Num = XTAL_CAPSELECT
        this.Init_Ctrl[23].size = 1L
        this.Init_Ctrl[23].addr[0] = 91L
        this.Init_Ctrl[23].bit[0] = 5L
        this.Init_Ctrl[23].`val`[0] = 1L
        this.Init_Ctrl[24].Ctrl_Num = IF_SEL_DBL
        this.Init_Ctrl[24].size = 1L
        this.Init_Ctrl[24].addr[0] = 43L
        this.Init_Ctrl[24].bit[0] = 0L
        this.Init_Ctrl[24].`val`[0] = 1L
        this.Init_Ctrl[25].Ctrl_Num = RFSYN_R_DIV
        this.Init_Ctrl[25].size = 2L
        this.Init_Ctrl[25].addr[0] = 22L
        this.Init_Ctrl[25].bit[0] = 0L
        this.Init_Ctrl[25].`val`[0] = 1L
        this.Init_Ctrl[25].addr[1] = 22L
        this.Init_Ctrl[25].bit[1] = 1L
        this.Init_Ctrl[25].`val`[1] = 1L
        this.Init_Ctrl[26].Ctrl_Num = SEQ_EXTSYNTHCALIF
        this.Init_Ctrl[26].size = 1L
        this.Init_Ctrl[26].addr[0] = 134L
        this.Init_Ctrl[26].bit[0] = 2L
        this.Init_Ctrl[26].`val`[0] = 0L
        this.Init_Ctrl[27].Ctrl_Num = SEQ_EXTDCCAL
        this.Init_Ctrl[27].size = 1L
        this.Init_Ctrl[27].addr[0] = 137L
        this.Init_Ctrl[27].bit[0] = 3L
        this.Init_Ctrl[27].`val`[0] = 0L
        this.Init_Ctrl[28].Ctrl_Num = AGC_EN_RSSI
        this.Init_Ctrl[28].size = 1L
        this.Init_Ctrl[28].addr[0] = 77L
        this.Init_Ctrl[28].bit[0] = 7L
        this.Init_Ctrl[28].`val`[0] = 0L
        this.Init_Ctrl[29].Ctrl_Num = RFA_ENCLKRFAGC
        this.Init_Ctrl[29].size = 1L
        this.Init_Ctrl[29].addr[0] = 166L
        this.Init_Ctrl[29].bit[0] = 7L
        this.Init_Ctrl[29].`val`[0] = 1L
        this.Init_Ctrl[30].Ctrl_Num = RFA_RSSI_REFH
        this.Init_Ctrl[30].size = 3L
        this.Init_Ctrl[30].addr[0] = 166L
        this.Init_Ctrl[30].bit[0] = 0L
        this.Init_Ctrl[30].`val`[0] = 0L
        this.Init_Ctrl[30].addr[1] = 166L
        this.Init_Ctrl[30].bit[1] = 1L
        this.Init_Ctrl[30].`val`[1] = 1L
        this.Init_Ctrl[30].addr[2] = 166L
        this.Init_Ctrl[30].bit[2] = 2L
        this.Init_Ctrl[30].`val`[2] = 1L
        this.Init_Ctrl[31].Ctrl_Num = RFA_RSSI_REF
        this.Init_Ctrl[31].size = 3L
        this.Init_Ctrl[31].addr[0] = 166L
        this.Init_Ctrl[31].bit[0] = 3L
        this.Init_Ctrl[31].`val`[0] = 1L
        this.Init_Ctrl[31].addr[1] = 166L
        this.Init_Ctrl[31].bit[1] = 4L
        this.Init_Ctrl[31].`val`[1] = 0L
        this.Init_Ctrl[31].addr[2] = 166L
        this.Init_Ctrl[31].bit[2] = 5L
        this.Init_Ctrl[31].`val`[2] = 1L
        this.Init_Ctrl[32].Ctrl_Num = RFA_RSSI_REFL
        this.Init_Ctrl[32].size = 3L
        this.Init_Ctrl[32].addr[0] = 167L
        this.Init_Ctrl[32].bit[0] = 0L
        this.Init_Ctrl[32].`val`[0] = 1L
        this.Init_Ctrl[32].addr[1] = 167L
        this.Init_Ctrl[32].bit[1] = 1L
        this.Init_Ctrl[32].`val`[1] = 1L
        this.Init_Ctrl[32].addr[2] = 167L
        this.Init_Ctrl[32].bit[2] = 2L
        this.Init_Ctrl[32].`val`[2] = 0L
        this.Init_Ctrl[33].Ctrl_Num = RFA_FLR
        this.Init_Ctrl[33].size = 4L
        this.Init_Ctrl[33].addr[0] = 168L
        this.Init_Ctrl[33].bit[0] = 0L
        this.Init_Ctrl[33].`val`[0] = 0L
        this.Init_Ctrl[33].addr[1] = 168L
        this.Init_Ctrl[33].bit[1] = 1L
        this.Init_Ctrl[33].`val`[1] = 1L
        this.Init_Ctrl[33].addr[2] = 168L
        this.Init_Ctrl[33].bit[2] = 2L
        this.Init_Ctrl[33].`val`[2] = 0L
        this.Init_Ctrl[33].addr[3] = 168L
        this.Init_Ctrl[33].bit[3] = 3L
        this.Init_Ctrl[33].`val`[3] = 0L
        this.Init_Ctrl[34].Ctrl_Num = RFA_CEIL
        this.Init_Ctrl[34].size = 4L
        this.Init_Ctrl[34].addr[0] = 168L
        this.Init_Ctrl[34].bit[0] = 4L
        this.Init_Ctrl[34].`val`[0] = 1L
        this.Init_Ctrl[34].addr[1] = 168L
        this.Init_Ctrl[34].bit[1] = 5L
        this.Init_Ctrl[34].`val`[1] = 1L
        this.Init_Ctrl[34].addr[2] = 168L
        this.Init_Ctrl[34].bit[2] = 6L
        this.Init_Ctrl[34].`val`[2] = 1L
        this.Init_Ctrl[34].addr[3] = 168L
        this.Init_Ctrl[34].bit[3] = 7L
        this.Init_Ctrl[34].`val`[3] = 1L
        this.Init_Ctrl[35].Ctrl_Num = SEQ_EXTIQFSMPULSE
        this.Init_Ctrl[35].size = 1L
        this.Init_Ctrl[35].addr[0] = 135L
        this.Init_Ctrl[35].bit[0] = 0L
        this.Init_Ctrl[35].`val`[0] = 0L
        this.Init_Ctrl[36].Ctrl_Num = OVERRIDE_1
        this.Init_Ctrl[36].size = 1L
        this.Init_Ctrl[36].addr[0] = 56L
        this.Init_Ctrl[36].bit[0] = 3L
        this.Init_Ctrl[36].`val`[0] = 0L
        this.Init_Ctrl[37].Ctrl_Num = BB_INITSTATE_DLPF_TUNE
        this.Init_Ctrl[37].size = 7L
        this.Init_Ctrl[37].addr[0] = 59L
        this.Init_Ctrl[37].bit[0] = 1L
        this.Init_Ctrl[37].`val`[0] = 0L
        this.Init_Ctrl[37].addr[1] = 59L
        this.Init_Ctrl[37].bit[1] = 2L
        this.Init_Ctrl[37].`val`[1] = 0L
        this.Init_Ctrl[37].addr[2] = 59L
        this.Init_Ctrl[37].bit[2] = 3L
        this.Init_Ctrl[37].`val`[2] = 0L
        this.Init_Ctrl[37].addr[3] = 59L
        this.Init_Ctrl[37].bit[3] = 4L
        this.Init_Ctrl[37].`val`[3] = 0L
        this.Init_Ctrl[37].addr[4] = 59L
        this.Init_Ctrl[37].bit[4] = 5L
        this.Init_Ctrl[37].`val`[4] = 0L
        this.Init_Ctrl[37].addr[5] = 59L
        this.Init_Ctrl[37].bit[5] = 6L
        this.Init_Ctrl[37].`val`[5] = 0L
        this.Init_Ctrl[37].addr[6] = 59L
        this.Init_Ctrl[37].bit[6] = 7L
        this.Init_Ctrl[37].`val`[6] = 0L
        this.Init_Ctrl[38].Ctrl_Num = TG_R_DIV
        this.Init_Ctrl[38].size = 6L
        this.Init_Ctrl[38].addr[0] = 32L
        this.Init_Ctrl[38].bit[0] = 2L
        this.Init_Ctrl[38].`val`[0] = 0L
        this.Init_Ctrl[38].addr[1] = 32L
        this.Init_Ctrl[38].bit[1] = 3L
        this.Init_Ctrl[38].`val`[1] = 0L
        this.Init_Ctrl[38].addr[2] = 32L
        this.Init_Ctrl[38].bit[2] = 4L
        this.Init_Ctrl[38].`val`[2] = 0L
        this.Init_Ctrl[38].addr[3] = 32L
        this.Init_Ctrl[38].bit[3] = 5L
        this.Init_Ctrl[38].`val`[3] = 0L
        this.Init_Ctrl[38].addr[4] = 32L
        this.Init_Ctrl[38].bit[4] = 6L
        this.Init_Ctrl[38].`val`[4] = 1L
        this.Init_Ctrl[38].addr[5] = 32L
        this.Init_Ctrl[38].bit[5] = 7L
        this.Init_Ctrl[38].`val`[5] = 0L
        this.Init_Ctrl[39].Ctrl_Num = EN_CHP_LIN_B
        this.Init_Ctrl[39].size = 1L
        this.Init_Ctrl[39].addr[0] = 25L
        this.Init_Ctrl[39].bit[0] = 3L
        this.Init_Ctrl[39].`val`[0] = 1L
        return 0L
    }

    fun MXL5005_ControlInitCH(): Long {
        this.CH_Ctrl_Num = CHCTRL_NUM
        this.CH_Ctrl[0].Ctrl_Num = DN_POLY
        this.CH_Ctrl[0].size = 2L
        this.CH_Ctrl[0].addr[0] = 68L
        this.CH_Ctrl[0].bit[0] = 6L
        this.CH_Ctrl[0].`val`[0] = 1L
        this.CH_Ctrl[0].addr[1] = 68L
        this.CH_Ctrl[0].bit[1] = 7L
        this.CH_Ctrl[0].`val`[1] = 1L
        this.CH_Ctrl[1].Ctrl_Num = DN_RFGAIN
        this.CH_Ctrl[1].size = 2L
        this.CH_Ctrl[1].addr[0] = 70L
        this.CH_Ctrl[1].bit[0] = 6L
        this.CH_Ctrl[1].`val`[0] = 1L
        this.CH_Ctrl[1].addr[1] = 70L
        this.CH_Ctrl[1].bit[1] = 7L
        this.CH_Ctrl[1].`val`[1] = 0L
        this.CH_Ctrl[2].Ctrl_Num = DN_CAP_RFLPF
        this.CH_Ctrl[2].size = 9L
        this.CH_Ctrl[2].addr[0] = 69L
        this.CH_Ctrl[2].bit[0] = 5L
        this.CH_Ctrl[2].`val`[0] = 0L
        this.CH_Ctrl[2].addr[1] = 69L
        this.CH_Ctrl[2].bit[1] = 6L
        this.CH_Ctrl[2].`val`[1] = 0L
        this.CH_Ctrl[2].addr[2] = 69L
        this.CH_Ctrl[2].bit[2] = 7L
        this.CH_Ctrl[2].`val`[2] = 0L
        this.CH_Ctrl[2].addr[3] = 68L
        this.CH_Ctrl[2].bit[3] = 0L
        this.CH_Ctrl[2].`val`[3] = 0L
        this.CH_Ctrl[2].addr[4] = 68L
        this.CH_Ctrl[2].bit[4] = 1L
        this.CH_Ctrl[2].`val`[4] = 0L
        this.CH_Ctrl[2].addr[5] = 68L
        this.CH_Ctrl[2].bit[5] = 2L
        this.CH_Ctrl[2].`val`[5] = 0L
        this.CH_Ctrl[2].addr[6] = 68L
        this.CH_Ctrl[2].bit[6] = 3L
        this.CH_Ctrl[2].`val`[6] = 0L
        this.CH_Ctrl[2].addr[7] = 68L
        this.CH_Ctrl[2].bit[7] = 4L
        this.CH_Ctrl[2].`val`[7] = 0L
        this.CH_Ctrl[2].addr[8] = 68L
        this.CH_Ctrl[2].bit[8] = 5L
        this.CH_Ctrl[2].`val`[8] = 0L
        this.CH_Ctrl[3].Ctrl_Num = DN_EN_VHFUHFBAR
        this.CH_Ctrl[3].size = 1L
        this.CH_Ctrl[3].addr[0] = 70L
        this.CH_Ctrl[3].bit[0] = 5L
        this.CH_Ctrl[3].`val`[0] = 0L
        this.CH_Ctrl[4].Ctrl_Num = DN_GAIN_ADJUST
        this.CH_Ctrl[4].size = 3L
        this.CH_Ctrl[4].addr[0] = 73L
        this.CH_Ctrl[4].bit[0] = 4L
        this.CH_Ctrl[4].`val`[0] = 0L
        this.CH_Ctrl[4].addr[1] = 73L
        this.CH_Ctrl[4].bit[1] = 5L
        this.CH_Ctrl[4].`val`[1] = 1L
        this.CH_Ctrl[4].addr[2] = 73L
        this.CH_Ctrl[4].bit[2] = 6L
        this.CH_Ctrl[4].`val`[2] = 0L
        this.CH_Ctrl[5].Ctrl_Num = DN_IQTNBUF_AMP
        this.CH_Ctrl[5].size = 4L
        this.CH_Ctrl[5].addr[0] = 70L
        this.CH_Ctrl[5].bit[0] = 0L
        this.CH_Ctrl[5].`val`[0] = 0L
        this.CH_Ctrl[5].addr[1] = 70L
        this.CH_Ctrl[5].bit[1] = 1L
        this.CH_Ctrl[5].`val`[1] = 0L
        this.CH_Ctrl[5].addr[2] = 70L
        this.CH_Ctrl[5].bit[2] = 2L
        this.CH_Ctrl[5].`val`[2] = 0L
        this.CH_Ctrl[5].addr[3] = 70L
        this.CH_Ctrl[5].bit[3] = 3L
        this.CH_Ctrl[5].`val`[3] = 0L
        this.CH_Ctrl[6].Ctrl_Num = DN_IQTNGNBFBIAS_BST
        this.CH_Ctrl[6].size = 1L
        this.CH_Ctrl[6].addr[0] = 70L
        this.CH_Ctrl[6].bit[0] = 4L
        this.CH_Ctrl[6].`val`[0] = 1L
        this.CH_Ctrl[7].Ctrl_Num = RFSYN_EN_OUTMUX
        this.CH_Ctrl[7].size = 1L
        this.CH_Ctrl[7].addr[0] = 111L
        this.CH_Ctrl[7].bit[0] = 4L
        this.CH_Ctrl[7].`val`[0] = 0L
        this.CH_Ctrl[8].Ctrl_Num = RFSYN_SEL_VCO_OUT
        this.CH_Ctrl[8].size = 1L
        this.CH_Ctrl[8].addr[0] = 111L
        this.CH_Ctrl[8].bit[0] = 7L
        this.CH_Ctrl[8].`val`[0] = 1L
        this.CH_Ctrl[9].Ctrl_Num = RFSYN_SEL_VCO_HI
        this.CH_Ctrl[9].size = 1L
        this.CH_Ctrl[9].addr[0] = 111L
        this.CH_Ctrl[9].bit[0] = 6L
        this.CH_Ctrl[9].`val`[0] = 1L
        this.CH_Ctrl[10].Ctrl_Num = RFSYN_SEL_DIVM
        this.CH_Ctrl[10].size = 1L
        this.CH_Ctrl[10].addr[0] = 111L
        this.CH_Ctrl[10].bit[0] = 5L
        this.CH_Ctrl[10].`val`[0] = 0L
        this.CH_Ctrl[11].Ctrl_Num = RFSYN_RF_DIV_BIAS
        this.CH_Ctrl[11].size = 2L
        this.CH_Ctrl[11].addr[0] = 110L
        this.CH_Ctrl[11].bit[0] = 0L
        this.CH_Ctrl[11].`val`[0] = 1L
        this.CH_Ctrl[11].addr[1] = 110L
        this.CH_Ctrl[11].bit[1] = 1L
        this.CH_Ctrl[11].`val`[1] = 0L
        this.CH_Ctrl[12].Ctrl_Num = DN_SEL_FREQ
        this.CH_Ctrl[12].size = 3L
        this.CH_Ctrl[12].addr[0] = 69L
        this.CH_Ctrl[12].bit[0] = 2L
        this.CH_Ctrl[12].`val`[0] = 0L
        this.CH_Ctrl[12].addr[1] = 69L
        this.CH_Ctrl[12].bit[1] = 3L
        this.CH_Ctrl[12].`val`[1] = 0L
        this.CH_Ctrl[12].addr[2] = 69L
        this.CH_Ctrl[12].bit[2] = 4L
        this.CH_Ctrl[12].`val`[2] = 0L
        this.CH_Ctrl[13].Ctrl_Num = RFSYN_VCO_BIAS
        this.CH_Ctrl[13].size = 6L
        this.CH_Ctrl[13].addr[0] = 110L
        this.CH_Ctrl[13].bit[0] = 2L
        this.CH_Ctrl[13].`val`[0] = 0L
        this.CH_Ctrl[13].addr[1] = 110L
        this.CH_Ctrl[13].bit[1] = 3L
        this.CH_Ctrl[13].`val`[1] = 0L
        this.CH_Ctrl[13].addr[2] = 110L
        this.CH_Ctrl[13].bit[2] = 4L
        this.CH_Ctrl[13].`val`[2] = 0L
        this.CH_Ctrl[13].addr[3] = 110L
        this.CH_Ctrl[13].bit[3] = 5L
        this.CH_Ctrl[13].`val`[3] = 0L
        this.CH_Ctrl[13].addr[4] = 110L
        this.CH_Ctrl[13].bit[4] = 6L
        this.CH_Ctrl[13].`val`[4] = 0L
        this.CH_Ctrl[13].addr[5] = 110L
        this.CH_Ctrl[13].bit[5] = 7L
        this.CH_Ctrl[13].`val`[5] = 1L
        this.CH_Ctrl[14].Ctrl_Num = CHCAL_INT_MOD_RF
        this.CH_Ctrl[14].size = 7L
        this.CH_Ctrl[14].addr[0] = 14L
        this.CH_Ctrl[14].bit[0] = 0L
        this.CH_Ctrl[14].`val`[0] = 0L
        this.CH_Ctrl[14].addr[1] = 14L
        this.CH_Ctrl[14].bit[1] = 1L
        this.CH_Ctrl[14].`val`[1] = 0L
        this.CH_Ctrl[14].addr[2] = 14L
        this.CH_Ctrl[14].bit[2] = 2L
        this.CH_Ctrl[14].`val`[2] = 0L
        this.CH_Ctrl[14].addr[3] = 14L
        this.CH_Ctrl[14].bit[3] = 3L
        this.CH_Ctrl[14].`val`[3] = 0L
        this.CH_Ctrl[14].addr[4] = 14L
        this.CH_Ctrl[14].bit[4] = 4L
        this.CH_Ctrl[14].`val`[4] = 0L
        this.CH_Ctrl[14].addr[5] = 14L
        this.CH_Ctrl[14].bit[5] = 5L
        this.CH_Ctrl[14].`val`[5] = 0L
        this.CH_Ctrl[14].addr[6] = 14L
        this.CH_Ctrl[14].bit[6] = 6L
        this.CH_Ctrl[14].`val`[6] = 0L
        this.CH_Ctrl[15].Ctrl_Num = CHCAL_FRAC_MOD_RF
        this.CH_Ctrl[15].size = 18L
        this.CH_Ctrl[15].addr[0] = 17L
        this.CH_Ctrl[15].bit[0] = 6L
        this.CH_Ctrl[15].`val`[0] = 0L
        this.CH_Ctrl[15].addr[1] = 17L
        this.CH_Ctrl[15].bit[1] = 7L
        this.CH_Ctrl[15].`val`[1] = 0L
        this.CH_Ctrl[15].addr[2] = 16L
        this.CH_Ctrl[15].bit[2] = 0L
        this.CH_Ctrl[15].`val`[2] = 0L
        this.CH_Ctrl[15].addr[3] = 16L
        this.CH_Ctrl[15].bit[3] = 1L
        this.CH_Ctrl[15].`val`[3] = 0L
        this.CH_Ctrl[15].addr[4] = 16L
        this.CH_Ctrl[15].bit[4] = 2L
        this.CH_Ctrl[15].`val`[4] = 0L
        this.CH_Ctrl[15].addr[5] = 16L
        this.CH_Ctrl[15].bit[5] = 3L
        this.CH_Ctrl[15].`val`[5] = 0L
        this.CH_Ctrl[15].addr[6] = 16L
        this.CH_Ctrl[15].bit[6] = 4L
        this.CH_Ctrl[15].`val`[6] = 0L
        this.CH_Ctrl[15].addr[7] = 16L
        this.CH_Ctrl[15].bit[7] = 5L
        this.CH_Ctrl[15].`val`[7] = 0L
        this.CH_Ctrl[15].addr[8] = 16L
        this.CH_Ctrl[15].bit[8] = 6L
        this.CH_Ctrl[15].`val`[8] = 0L
        this.CH_Ctrl[15].addr[9] = 16L
        this.CH_Ctrl[15].bit[9] = 7L
        this.CH_Ctrl[15].`val`[9] = 0L
        this.CH_Ctrl[15].addr[10] = 15L
        this.CH_Ctrl[15].bit[10] = 0L
        this.CH_Ctrl[15].`val`[10] = 0L
        this.CH_Ctrl[15].addr[11] = 15L
        this.CH_Ctrl[15].bit[11] = 1L
        this.CH_Ctrl[15].`val`[11] = 0L
        this.CH_Ctrl[15].addr[12] = 15L
        this.CH_Ctrl[15].bit[12] = 2L
        this.CH_Ctrl[15].`val`[12] = 0L
        this.CH_Ctrl[15].addr[13] = 15L
        this.CH_Ctrl[15].bit[13] = 3L
        this.CH_Ctrl[15].`val`[13] = 0L
        this.CH_Ctrl[15].addr[14] = 15L
        this.CH_Ctrl[15].bit[14] = 4L
        this.CH_Ctrl[15].`val`[14] = 0L
        this.CH_Ctrl[15].addr[15] = 15L
        this.CH_Ctrl[15].bit[15] = 5L
        this.CH_Ctrl[15].`val`[15] = 0L
        this.CH_Ctrl[15].addr[16] = 15L
        this.CH_Ctrl[15].bit[16] = 6L
        this.CH_Ctrl[15].`val`[16] = 1L
        this.CH_Ctrl[15].addr[17] = 15L
        this.CH_Ctrl[15].bit[17] = 7L
        this.CH_Ctrl[15].`val`[17] = 1L
        this.CH_Ctrl[16].Ctrl_Num = RFSYN_LPF_R
        this.CH_Ctrl[16].size = 5L
        this.CH_Ctrl[16].addr[0] = 112L
        this.CH_Ctrl[16].bit[0] = 0L
        this.CH_Ctrl[16].`val`[0] = 0L
        this.CH_Ctrl[16].addr[1] = 112L
        this.CH_Ctrl[16].bit[1] = 1L
        this.CH_Ctrl[16].`val`[1] = 0L
        this.CH_Ctrl[16].addr[2] = 112L
        this.CH_Ctrl[16].bit[2] = 2L
        this.CH_Ctrl[16].`val`[2] = 0L
        this.CH_Ctrl[16].addr[3] = 112L
        this.CH_Ctrl[16].bit[3] = 3L
        this.CH_Ctrl[16].`val`[3] = 0L
        this.CH_Ctrl[16].addr[4] = 112L
        this.CH_Ctrl[16].bit[4] = 4L
        this.CH_Ctrl[16].`val`[4] = 1L
        this.CH_Ctrl[17].Ctrl_Num = CHCAL_EN_INT_RF
        this.CH_Ctrl[17].size = 1L
        this.CH_Ctrl[17].addr[0] = 14L
        this.CH_Ctrl[17].bit[0] = 7L
        this.CH_Ctrl[17].`val`[0] = 0L
        this.CH_Ctrl[18].Ctrl_Num = TG_LO_DIVVAL
        this.CH_Ctrl[18].size = 4L
        this.CH_Ctrl[18].addr[0] = 107L
        this.CH_Ctrl[18].bit[0] = 3L
        this.CH_Ctrl[18].`val`[0] = 0L
        this.CH_Ctrl[18].addr[1] = 107L
        this.CH_Ctrl[18].bit[1] = 4L
        this.CH_Ctrl[18].`val`[1] = 0L
        this.CH_Ctrl[18].addr[2] = 107L
        this.CH_Ctrl[18].bit[2] = 5L
        this.CH_Ctrl[18].`val`[2] = 0L
        this.CH_Ctrl[18].addr[3] = 107L
        this.CH_Ctrl[18].bit[3] = 6L
        this.CH_Ctrl[18].`val`[3] = 0L
        this.CH_Ctrl[19].Ctrl_Num = TG_LO_SELVAL
        this.CH_Ctrl[19].size = 3L
        this.CH_Ctrl[19].addr[0] = 107L
        this.CH_Ctrl[19].bit[0] = 7L
        this.CH_Ctrl[19].`val`[0] = 1L
        this.CH_Ctrl[19].addr[1] = 106L
        this.CH_Ctrl[19].bit[1] = 0L
        this.CH_Ctrl[19].`val`[1] = 1L
        this.CH_Ctrl[19].addr[2] = 106L
        this.CH_Ctrl[19].bit[2] = 1L
        this.CH_Ctrl[19].`val`[2] = 1L
        this.CH_Ctrl[20].Ctrl_Num = TG_DIV_VAL
        this.CH_Ctrl[20].size = 11L
        this.CH_Ctrl[20].addr[0] = 109L
        this.CH_Ctrl[20].bit[0] = 2L
        this.CH_Ctrl[20].`val`[0] = 0L
        this.CH_Ctrl[20].addr[1] = 109L
        this.CH_Ctrl[20].bit[1] = 3L
        this.CH_Ctrl[20].`val`[1] = 0L
        this.CH_Ctrl[20].addr[2] = 109L
        this.CH_Ctrl[20].bit[2] = 4L
        this.CH_Ctrl[20].`val`[2] = 0L
        this.CH_Ctrl[20].addr[3] = 109L
        this.CH_Ctrl[20].bit[3] = 5L
        this.CH_Ctrl[20].`val`[3] = 0L
        this.CH_Ctrl[20].addr[4] = 109L
        this.CH_Ctrl[20].bit[4] = 6L
        this.CH_Ctrl[20].`val`[4] = 0L
        this.CH_Ctrl[20].addr[5] = 109L
        this.CH_Ctrl[20].bit[5] = 7L
        this.CH_Ctrl[20].`val`[5] = 0L
        this.CH_Ctrl[20].addr[6] = 108L
        this.CH_Ctrl[20].bit[6] = 0L
        this.CH_Ctrl[20].`val`[6] = 0L
        this.CH_Ctrl[20].addr[7] = 108L
        this.CH_Ctrl[20].bit[7] = 1L
        this.CH_Ctrl[20].`val`[7] = 0L
        this.CH_Ctrl[20].addr[8] = 108L
        this.CH_Ctrl[20].bit[8] = 2L
        this.CH_Ctrl[20].`val`[8] = 1L
        this.CH_Ctrl[20].addr[9] = 108L
        this.CH_Ctrl[20].bit[9] = 3L
        this.CH_Ctrl[20].`val`[9] = 1L
        this.CH_Ctrl[20].addr[10] = 108L
        this.CH_Ctrl[20].bit[10] = 4L
        this.CH_Ctrl[20].`val`[10] = 1L
        this.CH_Ctrl[21].Ctrl_Num = TG_VCO_BIAS
        this.CH_Ctrl[21].size = 6L
        this.CH_Ctrl[21].addr[0] = 106L
        this.CH_Ctrl[21].bit[0] = 2L
        this.CH_Ctrl[21].`val`[0] = 0L
        this.CH_Ctrl[21].addr[1] = 106L
        this.CH_Ctrl[21].bit[1] = 3L
        this.CH_Ctrl[21].`val`[1] = 0L
        this.CH_Ctrl[21].addr[2] = 106L
        this.CH_Ctrl[21].bit[2] = 4L
        this.CH_Ctrl[21].`val`[2] = 0L
        this.CH_Ctrl[21].addr[3] = 106L
        this.CH_Ctrl[21].bit[3] = 5L
        this.CH_Ctrl[21].`val`[3] = 0L
        this.CH_Ctrl[21].addr[4] = 106L
        this.CH_Ctrl[21].bit[4] = 6L
        this.CH_Ctrl[21].`val`[4] = 0L
        this.CH_Ctrl[21].addr[5] = 106L
        this.CH_Ctrl[21].bit[5] = 7L
        this.CH_Ctrl[21].`val`[5] = 1L
        this.CH_Ctrl[22].Ctrl_Num = SEQ_EXTPOWERUP
        this.CH_Ctrl[22].size = 1L
        this.CH_Ctrl[22].addr[0] = 138L
        this.CH_Ctrl[22].bit[0] = 4L
        this.CH_Ctrl[22].`val`[0] = 1L
        this.CH_Ctrl[23].Ctrl_Num = OVERRIDE_2
        this.CH_Ctrl[23].size = 1L
        this.CH_Ctrl[23].addr[0] = 17L
        this.CH_Ctrl[23].bit[0] = 5L
        this.CH_Ctrl[23].`val`[0] = 0L
        this.CH_Ctrl[24].Ctrl_Num = OVERRIDE_3
        this.CH_Ctrl[24].size = 1L
        this.CH_Ctrl[24].addr[0] = 111L
        this.CH_Ctrl[24].bit[0] = 3L
        this.CH_Ctrl[24].`val`[0] = 0L
        this.CH_Ctrl[25].Ctrl_Num = OVERRIDE_4
        this.CH_Ctrl[25].size = 1L
        this.CH_Ctrl[25].addr[0] = 112L
        this.CH_Ctrl[25].bit[0] = 7L
        this.CH_Ctrl[25].`val`[0] = 0L
        this.CH_Ctrl[26].Ctrl_Num = SEQ_FSM_PULSE
        this.CH_Ctrl[26].size = 1L
        this.CH_Ctrl[26].addr[0] = 136L
        this.CH_Ctrl[26].bit[0] = 7L
        this.CH_Ctrl[26].`val`[0] = 0L
        this.CH_Ctrl[27].Ctrl_Num = GPIO_4B
        this.CH_Ctrl[27].size = 1L
        this.CH_Ctrl[27].addr[0] = 149L
        this.CH_Ctrl[27].bit[0] = 7L
        this.CH_Ctrl[27].`val`[0] = 0L
        this.CH_Ctrl[28].Ctrl_Num = GPIO_3B
        this.CH_Ctrl[28].size = 1L
        this.CH_Ctrl[28].addr[0] = 149L
        this.CH_Ctrl[28].bit[0] = 6L
        this.CH_Ctrl[28].`val`[0] = 0L
        this.CH_Ctrl[29].Ctrl_Num = GPIO_4
        this.CH_Ctrl[29].size = 1L
        this.CH_Ctrl[29].addr[0] = 149L
        this.CH_Ctrl[29].bit[0] = 5L
        this.CH_Ctrl[29].`val`[0] = 1L
        this.CH_Ctrl[30].Ctrl_Num = GPIO_3
        this.CH_Ctrl[30].size = 1L
        this.CH_Ctrl[30].addr[0] = 149L
        this.CH_Ctrl[30].bit[0] = 4L
        this.CH_Ctrl[30].`val`[0] = 1L
        this.CH_Ctrl[31].Ctrl_Num = GPIO_1B
        this.CH_Ctrl[31].size = 1L
        this.CH_Ctrl[31].addr[0] = 149L
        this.CH_Ctrl[31].bit[0] = 3L
        this.CH_Ctrl[31].`val`[0] = 0L
        this.CH_Ctrl[32].Ctrl_Num = DAC_A_ENABLE
        this.CH_Ctrl[32].size = 1L
        this.CH_Ctrl[32].addr[0] = 93L
        this.CH_Ctrl[32].bit[0] = 1L
        this.CH_Ctrl[32].`val`[0] = 0L
        this.CH_Ctrl[33].Ctrl_Num = DAC_B_ENABLE
        this.CH_Ctrl[33].size = 1L
        this.CH_Ctrl[33].addr[0] = 93L
        this.CH_Ctrl[33].bit[0] = 0L
        this.CH_Ctrl[33].`val`[0] = 0L
        this.CH_Ctrl[34].Ctrl_Num = DAC_DIN_A
        this.CH_Ctrl[34].size = 6L
        this.CH_Ctrl[34].addr[0] = 92L
        this.CH_Ctrl[34].bit[0] = 2L
        this.CH_Ctrl[34].`val`[0] = 0L
        this.CH_Ctrl[34].addr[1] = 92L
        this.CH_Ctrl[34].bit[1] = 3L
        this.CH_Ctrl[34].`val`[1] = 0L
        this.CH_Ctrl[34].addr[2] = 92L
        this.CH_Ctrl[34].bit[2] = 4L
        this.CH_Ctrl[34].`val`[2] = 0L
        this.CH_Ctrl[34].addr[3] = 92L
        this.CH_Ctrl[34].bit[3] = 5L
        this.CH_Ctrl[34].`val`[3] = 0L
        this.CH_Ctrl[34].addr[4] = 92L
        this.CH_Ctrl[34].bit[4] = 6L
        this.CH_Ctrl[34].`val`[4] = 0L
        this.CH_Ctrl[34].addr[5] = 92L
        this.CH_Ctrl[34].bit[5] = 7L
        this.CH_Ctrl[34].`val`[5] = 0L
        this.CH_Ctrl[35].Ctrl_Num = DAC_DIN_B
        this.CH_Ctrl[35].size = 6L
        this.CH_Ctrl[35].addr[0] = 93L
        this.CH_Ctrl[35].bit[0] = 2L
        this.CH_Ctrl[35].`val`[0] = 0L
        this.CH_Ctrl[35].addr[1] = 93L
        this.CH_Ctrl[35].bit[1] = 3L
        this.CH_Ctrl[35].`val`[1] = 0L
        this.CH_Ctrl[35].addr[2] = 93L
        this.CH_Ctrl[35].bit[2] = 4L
        this.CH_Ctrl[35].`val`[2] = 0L
        this.CH_Ctrl[35].addr[3] = 93L
        this.CH_Ctrl[35].bit[3] = 5L
        this.CH_Ctrl[35].`val`[3] = 0L
        this.CH_Ctrl[35].addr[4] = 93L
        this.CH_Ctrl[35].bit[4] = 6L
        this.CH_Ctrl[35].`val`[4] = 0L
        this.CH_Ctrl[35].addr[5] = 93L
        this.CH_Ctrl[35].bit[5] = 7L
        this.CH_Ctrl[35].`val`[5] = 0L
        return 0L
    }

    fun InitTunerControls() {
        MXL5005_RegisterInit()
        MXL5005_ControlInit()
        MXL5005_ControlInitCH()
    }

    fun MXL5005_TunerConfig(p_Mode: Long, p_IF_mode: Long, p_Bandwidth: Long, p_IF_out: Long, p_Fxtal: Long, p_AGC_Mode: Long, p_TOP: Long, p_IF_OUT_LOAD: Long, p_CLOCK_OUT: Long, p_DIV_OUT: Long, p_CAPSELECT: Long, p_EN_RSSI: Long, p_Mod_Type: Long, p_TF_Type: Long): Long {
        var Mode = p_Mode
        var IF_mode = p_IF_mode
        var Bandwidth = p_Bandwidth
        var IF_out = p_IF_out
        var Fxtal = p_Fxtal
        var AGC_Mode = p_AGC_Mode
        var TOP = p_TOP
        var IF_OUT_LOAD = p_IF_OUT_LOAD
        var CLOCK_OUT = p_CLOCK_OUT
        var DIV_OUT = p_DIV_OUT
        var CAPSELECT = p_CAPSELECT
        var EN_RSSI = p_EN_RSSI
        var Mod_Type = p_Mod_Type
        var TF_Type = p_TF_Type
        this.Mode = Mode
        this.IF_Mode = IF_mode
        this.Chan_Bandwidth = Bandwidth
        this.IF_OUT = IF_out
        this.Fxtal = Fxtal
        this.AGC_Mode = AGC_Mode
        this.TOP = TOP
        this.IF_OUT_LOAD = IF_OUT_LOAD
        this.CLOCK_OUT = CLOCK_OUT
        this.DIV_OUT = DIV_OUT
        this.CAPSELECT = CAPSELECT
        this.EN_RSSI = EN_RSSI
        this.Mod_Type = Mod_Type
        this.TF_Type = TF_Type
        InitTunerControls()
        MXL_SynthIFLO_Calc()
        return 0L
    }

    fun MXL_SynthIFLO_Calc() {
        if ((this.Mode == 1L)) {
            this.IF_LO = this.IF_OUT
        } else if ((this.IF_Mode == 0L)) {
            this.IF_LO = u32((this.IF_OUT + 400000L))
        } else {
            this.IF_LO = u32((this.IF_OUT + udiv(this.Chan_Bandwidth, 2L)))
        }
    }

    fun MXL_SynthRFTGLO_Calc() {
        if ((this.Mode == 1L)) {
            this.RF_LO = this.RF_IN
            this.TG_LO = u32((this.RF_IN - 750000L))
        } else if ((this.IF_Mode == 0L)) {
            this.RF_LO = u32((this.RF_IN - 400000L))
            this.TG_LO = u32((this.RF_IN - 1750000L))
        } else {
            this.RF_LO = u32((this.RF_IN - udiv(this.Chan_Bandwidth, 2L)))
            this.TG_LO = u32((u32((this.RF_IN - this.Chan_Bandwidth)) + 500000L))
        }
    }

    fun MXL_OverwriteICDefault(): Long {
        var status = 0L
        status = 0L
        status = u32((status + MXL_ControlWrite(OVERRIDE_1, 1L)))
        status = u32((status + MXL_ControlWrite(OVERRIDE_2, 1L)))
        status = u32((status + MXL_ControlWrite(OVERRIDE_3, 1L)))
        status = u32((status + MXL_ControlWrite(OVERRIDE_4, 1L)))
        return status
    }

    fun MXL_BlockInit(): Long {
        var status = 0L
        var _sw1 = 0L
        var _sw2 = 0L
        status = 0L
        status = u32((status + MXL_OverwriteICDefault()))
        status = u32((status + MXL_ControlWrite(DN_IQTN_AMP_CUT, (if ((this.Mode != 0L)) 1L else 0L))))
        status = u32((status + MXL_ControlWrite(BB_MODE, (if ((this.Mode != 0L)) 0L else 1L))))
        status = u32((status + MXL_ControlWrite(BB_BUF, (if ((this.Mode != 0L)) 3L else 2L))))
        status = u32((status + MXL_ControlWrite(BB_BUF_OA, (if ((this.Mode != 0L)) 1L else 0L))))
        status = u32((status + MXL_ControlWrite(BB_IQSWAP, (if ((this.Mode != 0L)) 0L else 1L))))
        status = u32((status + MXL_ControlWrite(BB_INITSTATE_DLPF_TUNE, 0L)))
        if ((this.Mode != 0L)) {
            _sw1 = this.Chan_Bandwidth
            if ((_sw1 == 8000000L)) {
                status = u32((status + MXL_ControlWrite(BB_DLPF_BANDSEL, 0L)))
            } else if ((_sw1 == 7000000L)) {
                status = u32((status + MXL_ControlWrite(BB_DLPF_BANDSEL, 2L)))
            } else if ((_sw1 == 6000000L)) {
                status = u32((status + MXL_ControlWrite(BB_DLPF_BANDSEL, 3L)))
            }
        } else {
            _sw2 = this.Chan_Bandwidth
            if ((_sw2 == 8000000L)) {
                status = u32((status + MXL_ControlWrite(BB_ALPF_BANDSELECT, (if ((this.IF_Mode != 0L)) 0L else 3L))))
            } else if ((_sw2 == 7000000L)) {
                status = u32((status + MXL_ControlWrite(BB_ALPF_BANDSELECT, (if ((this.IF_Mode != 0L)) 1L else 4L))))
            } else if ((_sw2 == 6000000L)) {
                status = u32((status + MXL_ControlWrite(BB_ALPF_BANDSELECT, (if ((this.IF_Mode != 0L)) 2L else 5L))))
            }
        }
        status = u32((status + MXL_ControlWrite(RFSYN_CHP_GAIN, (if ((this.Mode != 0L)) 5L else 8L))))
        status = u32((status + MXL_ControlWrite(RFSYN_EN_CHP_HIGAIN, (if ((this.Mode != 0L)) 1L else 1L))))
        status = u32((status + MXL_ControlWrite(EN_CHP_LIN_B, (if ((this.Mode != 0L)) 0L else 0L))))
        if ((this.AGC_Mode == 0L)) {
            status = u32((status + MXL_ControlWrite(AGC_IF, 15L)))
            status = u32((status + MXL_ControlWrite(AGC_RF, 15L)))
        } else {
            status = u32((status + MXL_ControlWrite(AGC_RF, (if ((this.Mode != 0L)) 15L else 12L))))
        }
        if ((this.TOP == 55L)) {
            status = u32((status + MXL_ControlWrite(AGC_IF, 0x0L)))
        }
        if ((this.TOP == 72L)) {
            status = u32((status + MXL_ControlWrite(AGC_IF, 0x1L)))
        }
        if ((this.TOP == 92L)) {
            status = u32((status + MXL_ControlWrite(AGC_IF, 0x2L)))
        }
        if ((this.TOP == 110L)) {
            status = u32((status + MXL_ControlWrite(AGC_IF, 0x3L)))
        }
        if ((this.TOP == 129L)) {
            status = u32((status + MXL_ControlWrite(AGC_IF, 0x4L)))
        }
        if ((this.TOP == 147L)) {
            status = u32((status + MXL_ControlWrite(AGC_IF, 0x5L)))
        }
        if ((this.TOP == 168L)) {
            status = u32((status + MXL_ControlWrite(AGC_IF, 0x6L)))
        }
        if ((this.TOP == 194L)) {
            status = u32((status + MXL_ControlWrite(AGC_IF, 0x7L)))
        }
        if ((this.TOP == 212L)) {
            status = u32((status + MXL_ControlWrite(AGC_IF, 0x9L)))
        }
        if ((this.TOP == 232L)) {
            status = u32((status + MXL_ControlWrite(AGC_IF, 0xAL)))
        }
        if ((this.TOP == 252L)) {
            status = u32((status + MXL_ControlWrite(AGC_IF, 0xBL)))
        }
        if ((this.TOP == 271L)) {
            status = u32((status + MXL_ControlWrite(AGC_IF, 0xCL)))
        }
        if ((this.TOP == 292L)) {
            status = u32((status + MXL_ControlWrite(AGC_IF, 0xDL)))
        }
        if ((this.TOP == 317L)) {
            status = u32((status + MXL_ControlWrite(AGC_IF, 0xEL)))
        }
        if ((this.TOP == 349L)) {
            status = u32((status + MXL_ControlWrite(AGC_IF, 0xFL)))
        }
        status = u32((status + MXL_IFSynthInit()))
        if ((this.IF_OUT_LOAD == 200L)) {
            status = u32((status + MXL_ControlWrite(DRV_RES_SEL, 6L)))
            status = u32((status + MXL_ControlWrite(I_DRIVER, 2L)))
        }
        if ((this.IF_OUT_LOAD == 300L)) {
            status = u32((status + MXL_ControlWrite(DRV_RES_SEL, 4L)))
            status = u32((status + MXL_ControlWrite(I_DRIVER, 1L)))
        }
        if ((this.Mode != 0L)) {
            if (((this.IF_OUT >= 4000000L) && (this.IF_OUT <= 6280000L))) {
                status = u32((status + MXL_ControlWrite(EN_AAF, 1L)))
                status = u32((status + MXL_ControlWrite(EN_3P, 1L)))
                status = u32((status + MXL_ControlWrite(EN_AUX_3P, 1L)))
                status = u32((status + MXL_ControlWrite(SEL_AAF_BAND, 0L)))
            }
            if (((this.IF_OUT == 36125000L) || (this.IF_OUT == 36150000L))) {
                status = u32((status + MXL_ControlWrite(EN_AAF, 1L)))
                status = u32((status + MXL_ControlWrite(EN_3P, 1L)))
                status = u32((status + MXL_ControlWrite(EN_AUX_3P, 1L)))
                status = u32((status + MXL_ControlWrite(SEL_AAF_BAND, 1L)))
            }
            if ((this.IF_OUT > 36150000L)) {
                status = u32((status + MXL_ControlWrite(EN_AAF, 0L)))
                status = u32((status + MXL_ControlWrite(EN_3P, 1L)))
                status = u32((status + MXL_ControlWrite(EN_AUX_3P, 1L)))
                status = u32((status + MXL_ControlWrite(SEL_AAF_BAND, 1L)))
            }
        } else {
            if (((this.IF_OUT >= 4000000L) && (this.IF_OUT <= 5000000L))) {
                status = u32((status + MXL_ControlWrite(EN_AAF, 1L)))
                status = u32((status + MXL_ControlWrite(EN_3P, 1L)))
                status = u32((status + MXL_ControlWrite(EN_AUX_3P, 1L)))
                status = u32((status + MXL_ControlWrite(SEL_AAF_BAND, 0L)))
            }
            if ((this.IF_OUT > 5000000L)) {
                status = u32((status + MXL_ControlWrite(EN_AAF, 0L)))
                status = u32((status + MXL_ControlWrite(EN_3P, 0L)))
                status = u32((status + MXL_ControlWrite(EN_AUX_3P, 0L)))
                status = u32((status + MXL_ControlWrite(SEL_AAF_BAND, 0L)))
            }
        }
        if ((this.CLOCK_OUT != 0L)) {
            status = u32((status + MXL_ControlWrite(SEQ_ENCLK16_CLK_OUT, 1L)))
        } else {
            status = u32((status + MXL_ControlWrite(SEQ_ENCLK16_CLK_OUT, 0L)))
        }
        if ((this.DIV_OUT == 1L)) {
            status = u32((status + MXL_ControlWrite(SEQ_SEL4_16B, 1L)))
        }
        if ((this.DIV_OUT == 0L)) {
            status = u32((status + MXL_ControlWrite(SEQ_SEL4_16B, 0L)))
        }
        if ((this.CAPSELECT != 0L)) {
            status = u32((status + MXL_ControlWrite(XTAL_CAPSELECT, 1L)))
        } else {
            status = u32((status + MXL_ControlWrite(XTAL_CAPSELECT, 0L)))
        }
        if (((this.Fxtal >= 12000000L) && (this.Fxtal <= 16000000L))) {
            status = u32((status + MXL_ControlWrite(IF_SEL_DBL, 1L)))
        }
        if (((this.Fxtal > 16000000L) && (this.Fxtal <= 32000000L))) {
            status = u32((status + MXL_ControlWrite(IF_SEL_DBL, 0L)))
        }
        if (((this.Fxtal >= 12000000L) && (this.Fxtal <= 22000000L))) {
            status = u32((status + MXL_ControlWrite(RFSYN_R_DIV, 3L)))
        }
        if (((this.Fxtal > 22000000L) && (this.Fxtal <= 32000000L))) {
            status = u32((status + MXL_ControlWrite(RFSYN_R_DIV, 0L)))
        }
        if (((this.Mode == 0L) && (this.IF_Mode == 1L))) {
            status = u32((status + MXL_ControlWrite(SEQ_EXTIQFSMPULSE, 0L)))
        } else {
            status = u32((status + MXL_ControlWrite(SEQ_EXTIQFSMPULSE, 1L)))
        }
        status = u32((status + MXL_ControlWrite(TG_R_DIV, MXL_Ceiling(this.Fxtal, 1000000L))))
        if ((this.EN_RSSI != 0L)) {
            status = u32((status + MXL_ControlWrite(SEQ_EXTSYNTHCALIF, 1L)))
            status = u32((status + MXL_ControlWrite(SEQ_EXTDCCAL, 1L)))
            status = u32((status + MXL_ControlWrite(AGC_EN_RSSI, 1L)))
            status = u32((status + MXL_ControlWrite(RFA_ENCLKRFAGC, 1L)))
            status = u32((status + MXL_ControlWrite(RFA_RSSI_REF, 2L)))
            status = u32((status + MXL_ControlWrite(RFA_RSSI_REFH, 3L)))
            status = u32((status + MXL_ControlWrite(RFA_RSSI_REFL, 1L)))
            status = u32((status + MXL_ControlWrite(RFA_FLR, 0L)))
            status = u32((status + MXL_ControlWrite(RFA_CEIL, 12L)))
        }
        if ((this.Mod_Type == MXL_DVBT)) {
            this.AGC_Mode = 1L
            status = u32((status + MXL_ControlWrite(SEQ_EXTSYNTHCALIF, 1L)))
            status = u32((status + MXL_ControlWrite(SEQ_EXTDCCAL, 1L)))
            status = u32((status + MXL_ControlWrite(AGC_EN_RSSI, 1L)))
            status = u32((status + MXL_ControlWrite(RFA_ENCLKRFAGC, 1L)))
            status = u32((status + MXL_ControlWrite(RFA_RSSI_REF, 3L)))
            status = u32((status + MXL_ControlWrite(RFA_RSSI_REFH, 5L)))
            status = u32((status + MXL_ControlWrite(RFA_RSSI_REFL, 1L)))
            status = u32((status + MXL_ControlWrite(RFA_FLR, 2L)))
            status = u32((status + MXL_ControlWrite(RFA_CEIL, 13L)))
            if ((this.IF_OUT <= 6280000L)) {
                status = u32((status + MXL_ControlWrite(BB_IQSWAP, 0L)))
            } else {
                status = u32((status + MXL_ControlWrite(BB_IQSWAP, 1L)))
            }
        }
        if ((this.Mod_Type == MXL_ATSC)) {
            this.AGC_Mode = 1L
            status = u32((status + MXL_ControlWrite(SEQ_EXTSYNTHCALIF, 1L)))
            status = u32((status + MXL_ControlWrite(SEQ_EXTDCCAL, 1L)))
            status = u32((status + MXL_ControlWrite(AGC_EN_RSSI, 1L)))
            status = u32((status + MXL_ControlWrite(RFA_ENCLKRFAGC, 1L)))
            status = u32((status + MXL_ControlWrite(RFA_RSSI_REF, 2L)))
            status = u32((status + MXL_ControlWrite(RFA_RSSI_REFH, 4L)))
            status = u32((status + MXL_ControlWrite(RFA_RSSI_REFL, 1L)))
            status = u32((status + MXL_ControlWrite(RFA_FLR, 2L)))
            status = u32((status + MXL_ControlWrite(RFA_CEIL, 13L)))
            status = u32((status + MXL_ControlWrite(BB_INITSTATE_DLPF_TUNE, 1L)))
            status = u32((status + MXL_ControlWrite(RFSYN_CHP_GAIN, 5L)))
            if ((this.IF_OUT <= 6280000L)) {
                status = u32((status + MXL_ControlWrite(BB_IQSWAP, 0L)))
            } else {
                status = u32((status + MXL_ControlWrite(BB_IQSWAP, 1L)))
            }
        }
        if ((this.Mod_Type == MXL_QAM)) {
            this.Mode = MXL_DIGITAL_MODE
            status = u32((status + MXL_ControlWrite(SEQ_EXTSYNTHCALIF, 1L)))
            status = u32((status + MXL_ControlWrite(SEQ_EXTDCCAL, 1L)))
            status = u32((status + MXL_ControlWrite(AGC_EN_RSSI, 0L)))
            status = u32((status + MXL_ControlWrite(RFA_ENCLKRFAGC, 1L)))
            status = u32((status + MXL_ControlWrite(RFA_RSSI_REFH, 5L)))
            status = u32((status + MXL_ControlWrite(RFA_RSSI_REF, 3L)))
            status = u32((status + MXL_ControlWrite(RFA_RSSI_REFL, 2L)))
            status = u32((status + MXL_ControlWrite(RFSYN_CHP_GAIN, 3L)))
            if ((this.IF_OUT <= 6280000L)) {
                status = u32((status + MXL_ControlWrite(BB_IQSWAP, 0L)))
            } else {
                status = u32((status + MXL_ControlWrite(BB_IQSWAP, 1L)))
            }
            status = u32((status + MXL_ControlWrite(RFSYN_CHP_GAIN, 2L)))
        }
        if ((this.Mod_Type == MXL_ANALOG_CABLE)) {
            this.AGC_Mode = 1L
            status = u32((status + MXL_ControlWrite(SEQ_EXTSYNTHCALIF, 1L)))
            status = u32((status + MXL_ControlWrite(SEQ_EXTDCCAL, 1L)))
            status = u32((status + MXL_ControlWrite(AGC_EN_RSSI, 0L)))
            status = u32((status + MXL_ControlWrite(RFA_ENCLKRFAGC, 1L)))
            status = u32((status + MXL_ControlWrite(AGC_IF, 1L)))
            status = u32((status + MXL_ControlWrite(AGC_RF, 15L)))
            status = u32((status + MXL_ControlWrite(BB_IQSWAP, 1L)))
        }
        if ((this.Mod_Type == MXL_ANALOG_OTA)) {
            status = u32((status + MXL_ControlWrite(SEQ_EXTSYNTHCALIF, 1L)))
            status = u32((status + MXL_ControlWrite(SEQ_EXTDCCAL, 1L)))
            status = u32((status + MXL_ControlWrite(AGC_EN_RSSI, 1L)))
            status = u32((status + MXL_ControlWrite(RFA_ENCLKRFAGC, 1L)))
            status = u32((status + MXL_ControlWrite(RFA_RSSI_REFH, 5L)))
            status = u32((status + MXL_ControlWrite(RFA_RSSI_REF, 3L)))
            status = u32((status + MXL_ControlWrite(RFA_RSSI_REFL, 2L)))
            status = u32((status + MXL_ControlWrite(RFSYN_CHP_GAIN, 3L)))
            status = u32((status + MXL_ControlWrite(BB_IQSWAP, 1L)))
        }
        if ((this.EN_RSSI == 0L)) {
            status = u32((status + MXL_ControlWrite(SEQ_EXTSYNTHCALIF, 1L)))
            status = u32((status + MXL_ControlWrite(SEQ_EXTDCCAL, 1L)))
            status = u32((status + MXL_ControlWrite(AGC_EN_RSSI, 0L)))
            status = u32((status + MXL_ControlWrite(RFA_ENCLKRFAGC, 1L)))
        }
        return status
    }

    fun MXL_IFSynthInit(): Long {
        var status = 0L
        var Fref = 0L
        var Kdbl = 0L
        var intModVal = 0L
        var fracModVal = 0L
        status = 0L
        Fref = 0L
        Kdbl = 0L
        intModVal = 0L
        fracModVal = 0L
        Kdbl = 2L
        if (((this.Fxtal >= 12000000L) && (this.Fxtal <= 16000000L))) {
            Kdbl = 2L
        }
        if (((this.Fxtal > 16000000L) && (this.Fxtal <= 32000000L))) {
            Kdbl = 1L
        }
        if (((this.Mode == 0L) && (this.IF_Mode == 1L))) {
            if ((this.IF_LO == 41000000L)) {
                status = u32((status + MXL_ControlWrite(IF_DIVVAL, 0x08L)))
                status = u32((status + MXL_ControlWrite(IF_VCO_BIAS, 0x0CL)))
                Fref = 328000000L
            }
            if ((this.IF_LO == 47000000L)) {
                status = u32((status + MXL_ControlWrite(IF_DIVVAL, 0x08L)))
                status = u32((status + MXL_ControlWrite(IF_VCO_BIAS, 0x08L)))
                Fref = 376000000L
            }
            if ((this.IF_LO == 54000000L)) {
                status = u32((status + MXL_ControlWrite(IF_DIVVAL, 0x10L)))
                status = u32((status + MXL_ControlWrite(IF_VCO_BIAS, 0x0CL)))
                Fref = 324000000L
            }
            if ((this.IF_LO == 60000000L)) {
                status = u32((status + MXL_ControlWrite(IF_DIVVAL, 0x10L)))
                status = u32((status + MXL_ControlWrite(IF_VCO_BIAS, 0x08L)))
                Fref = 360000000L
            }
            if ((this.IF_LO == 39250000L)) {
                status = u32((status + MXL_ControlWrite(IF_DIVVAL, 0x08L)))
                status = u32((status + MXL_ControlWrite(IF_VCO_BIAS, 0x0CL)))
                Fref = 314000000L
            }
            if ((this.IF_LO == 39650000L)) {
                status = u32((status + MXL_ControlWrite(IF_DIVVAL, 0x08L)))
                status = u32((status + MXL_ControlWrite(IF_VCO_BIAS, 0x0CL)))
                Fref = 317200000L
            }
            if ((this.IF_LO == 40150000L)) {
                status = u32((status + MXL_ControlWrite(IF_DIVVAL, 0x08L)))
                status = u32((status + MXL_ControlWrite(IF_VCO_BIAS, 0x0CL)))
                Fref = 321200000L
            }
            if ((this.IF_LO == 40650000L)) {
                status = u32((status + MXL_ControlWrite(IF_DIVVAL, 0x08L)))
                status = u32((status + MXL_ControlWrite(IF_VCO_BIAS, 0x0CL)))
                Fref = 325200000L
            }
        }
        if (((this.Mode != 0L) || ((this.Mode == 0L) && (this.IF_Mode == 0L)))) {
            if ((this.IF_LO == 57000000L)) {
                status = u32((status + MXL_ControlWrite(IF_DIVVAL, 0x10L)))
                status = u32((status + MXL_ControlWrite(IF_VCO_BIAS, 0x08L)))
                Fref = 342000000L
            }
            if ((this.IF_LO == 44000000L)) {
                status = u32((status + MXL_ControlWrite(IF_DIVVAL, 0x08L)))
                status = u32((status + MXL_ControlWrite(IF_VCO_BIAS, 0x08L)))
                Fref = 352000000L
            }
            if ((this.IF_LO == 43750000L)) {
                status = u32((status + MXL_ControlWrite(IF_DIVVAL, 0x08L)))
                status = u32((status + MXL_ControlWrite(IF_VCO_BIAS, 0x08L)))
                Fref = 350000000L
            }
            if ((this.IF_LO == 36650000L)) {
                status = u32((status + MXL_ControlWrite(IF_DIVVAL, 0x04L)))
                status = u32((status + MXL_ControlWrite(IF_VCO_BIAS, 0x08L)))
                Fref = 366500000L
            }
            if ((this.IF_LO == 36150000L)) {
                status = u32((status + MXL_ControlWrite(IF_DIVVAL, 0x04L)))
                status = u32((status + MXL_ControlWrite(IF_VCO_BIAS, 0x08L)))
                Fref = 361500000L
            }
            if ((this.IF_LO == 36000000L)) {
                status = u32((status + MXL_ControlWrite(IF_DIVVAL, 0x04L)))
                status = u32((status + MXL_ControlWrite(IF_VCO_BIAS, 0x08L)))
                Fref = 360000000L
            }
            if ((this.IF_LO == 35250000L)) {
                status = u32((status + MXL_ControlWrite(IF_DIVVAL, 0x04L)))
                status = u32((status + MXL_ControlWrite(IF_VCO_BIAS, 0x08L)))
                Fref = 352500000L
            }
            if ((this.IF_LO == 34750000L)) {
                status = u32((status + MXL_ControlWrite(IF_DIVVAL, 0x04L)))
                status = u32((status + MXL_ControlWrite(IF_VCO_BIAS, 0x08L)))
                Fref = 347500000L
            }
            if ((this.IF_LO == 6280000L)) {
                status = u32((status + MXL_ControlWrite(IF_DIVVAL, 0x07L)))
                status = u32((status + MXL_ControlWrite(IF_VCO_BIAS, 0x08L)))
                Fref = 376800000L
            }
            if ((this.IF_LO == 5000000L)) {
                status = u32((status + MXL_ControlWrite(IF_DIVVAL, 0x09L)))
                status = u32((status + MXL_ControlWrite(IF_VCO_BIAS, 0x08L)))
                Fref = 360000000L
            }
            if ((this.IF_LO == 4500000L)) {
                status = u32((status + MXL_ControlWrite(IF_DIVVAL, 0x06L)))
                status = u32((status + MXL_ControlWrite(IF_VCO_BIAS, 0x08L)))
                Fref = 360000000L
            }
            if ((this.IF_LO == 4570000L)) {
                status = u32((status + MXL_ControlWrite(IF_DIVVAL, 0x06L)))
                status = u32((status + MXL_ControlWrite(IF_VCO_BIAS, 0x08L)))
                Fref = 365600000L
            }
            if ((this.IF_LO == 4000000L)) {
                status = u32((status + MXL_ControlWrite(IF_DIVVAL, 0x05L)))
                status = u32((status + MXL_ControlWrite(IF_VCO_BIAS, 0x08L)))
                Fref = 360000000L
            }
            if ((this.IF_LO == 57400000L)) {
                status = u32((status + MXL_ControlWrite(IF_DIVVAL, 0x10L)))
                status = u32((status + MXL_ControlWrite(IF_VCO_BIAS, 0x08L)))
                Fref = 344400000L
            }
            if ((this.IF_LO == 44400000L)) {
                status = u32((status + MXL_ControlWrite(IF_DIVVAL, 0x08L)))
                status = u32((status + MXL_ControlWrite(IF_VCO_BIAS, 0x08L)))
                Fref = 355200000L
            }
            if ((this.IF_LO == 44150000L)) {
                status = u32((status + MXL_ControlWrite(IF_DIVVAL, 0x08L)))
                status = u32((status + MXL_ControlWrite(IF_VCO_BIAS, 0x08L)))
                Fref = 353200000L
            }
            if ((this.IF_LO == 37050000L)) {
                status = u32((status + MXL_ControlWrite(IF_DIVVAL, 0x04L)))
                status = u32((status + MXL_ControlWrite(IF_VCO_BIAS, 0x08L)))
                Fref = 370500000L
            }
            if ((this.IF_LO == 36550000L)) {
                status = u32((status + MXL_ControlWrite(IF_DIVVAL, 0x04L)))
                status = u32((status + MXL_ControlWrite(IF_VCO_BIAS, 0x08L)))
                Fref = 365500000L
            }
            if ((this.IF_LO == 36125000L)) {
                status = u32((status + MXL_ControlWrite(IF_DIVVAL, 0x04L)))
                status = u32((status + MXL_ControlWrite(IF_VCO_BIAS, 0x08L)))
                Fref = 361250000L
            }
            if ((this.IF_LO == 6000000L)) {
                status = u32((status + MXL_ControlWrite(IF_DIVVAL, 0x07L)))
                status = u32((status + MXL_ControlWrite(IF_VCO_BIAS, 0x08L)))
                Fref = 360000000L
            }
            if ((this.IF_LO == 5400000L)) {
                status = u32((status + MXL_ControlWrite(IF_DIVVAL, 0x07L)))
                status = u32((status + MXL_ControlWrite(IF_VCO_BIAS, 0x0CL)))
                Fref = 324000000L
            }
            if ((this.IF_LO == 5380000L)) {
                status = u32((status + MXL_ControlWrite(IF_DIVVAL, 0x07L)))
                status = u32((status + MXL_ControlWrite(IF_VCO_BIAS, 0x0CL)))
                Fref = 322800000L
            }
            if ((this.IF_LO == 5200000L)) {
                status = u32((status + MXL_ControlWrite(IF_DIVVAL, 0x09L)))
                status = u32((status + MXL_ControlWrite(IF_VCO_BIAS, 0x08L)))
                Fref = 374400000L
            }
            if ((this.IF_LO == 4900000L)) {
                status = u32((status + MXL_ControlWrite(IF_DIVVAL, 0x09L)))
                status = u32((status + MXL_ControlWrite(IF_VCO_BIAS, 0x08L)))
                Fref = 352800000L
            }
            if ((this.IF_LO == 4400000L)) {
                status = u32((status + MXL_ControlWrite(IF_DIVVAL, 0x06L)))
                status = u32((status + MXL_ControlWrite(IF_VCO_BIAS, 0x08L)))
                Fref = 352000000L
            }
            if ((this.IF_LO == 4063000L)) {
                status = u32((status + MXL_ControlWrite(IF_DIVVAL, 0x05L)))
                status = u32((status + MXL_ControlWrite(IF_VCO_BIAS, 0x08L)))
                Fref = 365670000L
            }
        }
        intModVal = udiv(Fref, udiv(u32((this.Fxtal * Kdbl)), 2L))
        status = u32((status + MXL_ControlWrite(CHCAL_INT_MOD_IF, intModVal)))
        fracModVal = u32((u32((2L shl (15L).toInt())) * u32((udiv(Fref, 1000L) - u32((udiv(u32((udiv(this.Fxtal, 1000L) * Kdbl)), 2L) * intModVal))))))
        fracModVal = udiv(fracModVal, udiv(udiv(u32((this.Fxtal * Kdbl)), 2L), 1000L))
        status = u32((status + MXL_ControlWrite(CHCAL_FRAC_MOD_IF, fracModVal)))
        return status
    }

    fun MXL_TuneRF(p_RF_Freq: Long): Long {
        var RF_Freq = p_RF_Freq
        var status = 0L
        var divider_val = 0L
        var E3 = 0L
        var E4 = 0L
        var E5 = 0L
        var E5A = 0L
        var Fmax = 0L
        var Fmin = 0L
        var FmaxBin = 0L
        var FminBin = 0L
        var Kdbl_RF = 0L
        var tg_divval = 0L
        var tg_lo = 0L
        var Fref_TG = 0L
        var Fvco = 0L
        status = 0L
        divider_val = 0L
        E3 = 0L
        E4 = 0L
        E5 = 0L
        E5A = 0L
        Fmax = 0L
        Fmin = 0L
        FmaxBin = 0L
        FminBin = 0L
        Kdbl_RF = 2L
        tg_divval = 0L
        tg_lo = 0L
        Fref_TG = 0L
        Fvco = 0L
        this.RF_IN = RF_Freq
        MXL_SynthRFTGLO_Calc()
        if (((this.Fxtal >= 12000000L) && (this.Fxtal <= 22000000L))) {
            Kdbl_RF = 2L
        }
        if (((this.Fxtal > 22000000L) && (this.Fxtal <= 32000000L))) {
            Kdbl_RF = 1L
        }
        if ((this.RF_LO < 40000000L)) {
            return (-1L)
        }
        if (((this.RF_LO >= 40000000L) && (this.RF_LO <= 75000000L))) {
            status = u32((status + MXL_ControlWrite(DN_POLY, 2L)))
            status = u32((status + MXL_ControlWrite(DN_RFGAIN, 3L)))
            status = u32((status + MXL_ControlWrite(DN_CAP_RFLPF, 423L)))
            status = u32((status + MXL_ControlWrite(DN_EN_VHFUHFBAR, 1L)))
            status = u32((status + MXL_ControlWrite(DN_GAIN_ADJUST, 1L)))
        }
        if (((this.RF_LO > 75000000L) && (this.RF_LO <= 100000000L))) {
            status = u32((status + MXL_ControlWrite(DN_POLY, 3L)))
            status = u32((status + MXL_ControlWrite(DN_RFGAIN, 3L)))
            status = u32((status + MXL_ControlWrite(DN_CAP_RFLPF, 222L)))
            status = u32((status + MXL_ControlWrite(DN_EN_VHFUHFBAR, 1L)))
            status = u32((status + MXL_ControlWrite(DN_GAIN_ADJUST, 1L)))
        }
        if (((this.RF_LO > 100000000L) && (this.RF_LO <= 150000000L))) {
            status = u32((status + MXL_ControlWrite(DN_POLY, 3L)))
            status = u32((status + MXL_ControlWrite(DN_RFGAIN, 3L)))
            status = u32((status + MXL_ControlWrite(DN_CAP_RFLPF, 147L)))
            status = u32((status + MXL_ControlWrite(DN_EN_VHFUHFBAR, 1L)))
            status = u32((status + MXL_ControlWrite(DN_GAIN_ADJUST, 2L)))
        }
        if (((this.RF_LO > 150000000L) && (this.RF_LO <= 200000000L))) {
            status = u32((status + MXL_ControlWrite(DN_POLY, 3L)))
            status = u32((status + MXL_ControlWrite(DN_RFGAIN, 3L)))
            status = u32((status + MXL_ControlWrite(DN_CAP_RFLPF, 9L)))
            status = u32((status + MXL_ControlWrite(DN_EN_VHFUHFBAR, 1L)))
            status = u32((status + MXL_ControlWrite(DN_GAIN_ADJUST, 2L)))
        }
        if (((this.RF_LO > 200000000L) && (this.RF_LO <= 300000000L))) {
            status = u32((status + MXL_ControlWrite(DN_POLY, 3L)))
            status = u32((status + MXL_ControlWrite(DN_RFGAIN, 3L)))
            status = u32((status + MXL_ControlWrite(DN_CAP_RFLPF, 0L)))
            status = u32((status + MXL_ControlWrite(DN_EN_VHFUHFBAR, 1L)))
            status = u32((status + MXL_ControlWrite(DN_GAIN_ADJUST, 3L)))
        }
        if (((this.RF_LO > 300000000L) && (this.RF_LO <= 650000000L))) {
            status = u32((status + MXL_ControlWrite(DN_POLY, 3L)))
            status = u32((status + MXL_ControlWrite(DN_RFGAIN, 1L)))
            status = u32((status + MXL_ControlWrite(DN_CAP_RFLPF, 0L)))
            status = u32((status + MXL_ControlWrite(DN_EN_VHFUHFBAR, 0L)))
            status = u32((status + MXL_ControlWrite(DN_GAIN_ADJUST, 3L)))
        }
        if (((this.RF_LO > 650000000L) && (this.RF_LO <= 900000000L))) {
            status = u32((status + MXL_ControlWrite(DN_POLY, 3L)))
            status = u32((status + MXL_ControlWrite(DN_RFGAIN, 2L)))
            status = u32((status + MXL_ControlWrite(DN_CAP_RFLPF, 0L)))
            status = u32((status + MXL_ControlWrite(DN_EN_VHFUHFBAR, 0L)))
            status = u32((status + MXL_ControlWrite(DN_GAIN_ADJUST, 3L)))
        }
        if ((this.RF_LO > 900000000L)) {
            return (-1L)
        }
        if (((this.RF_LO >= 40000000L) && (this.RF_LO <= 75000000L))) {
            status = u32((status + MXL_ControlWrite(DN_IQTNBUF_AMP, 1L)))
            status = u32((status + MXL_ControlWrite(DN_IQTNGNBFBIAS_BST, 0L)))
        }
        if (((this.RF_LO > 75000000L) && (this.RF_LO <= 100000000L))) {
            status = u32((status + MXL_ControlWrite(DN_IQTNBUF_AMP, 1L)))
            status = u32((status + MXL_ControlWrite(DN_IQTNGNBFBIAS_BST, 0L)))
        }
        if (((this.RF_LO > 100000000L) && (this.RF_LO <= 150000000L))) {
            status = u32((status + MXL_ControlWrite(DN_IQTNBUF_AMP, 1L)))
            status = u32((status + MXL_ControlWrite(DN_IQTNGNBFBIAS_BST, 0L)))
        }
        if (((this.RF_LO > 150000000L) && (this.RF_LO <= 200000000L))) {
            status = u32((status + MXL_ControlWrite(DN_IQTNBUF_AMP, 1L)))
            status = u32((status + MXL_ControlWrite(DN_IQTNGNBFBIAS_BST, 0L)))
        }
        if (((this.RF_LO > 200000000L) && (this.RF_LO <= 300000000L))) {
            status = u32((status + MXL_ControlWrite(DN_IQTNBUF_AMP, 1L)))
            status = u32((status + MXL_ControlWrite(DN_IQTNGNBFBIAS_BST, 0L)))
        }
        if (((this.RF_LO > 300000000L) && (this.RF_LO <= 400000000L))) {
            status = u32((status + MXL_ControlWrite(DN_IQTNBUF_AMP, 1L)))
            status = u32((status + MXL_ControlWrite(DN_IQTNGNBFBIAS_BST, 0L)))
        }
        if (((this.RF_LO > 400000000L) && (this.RF_LO <= 450000000L))) {
            status = u32((status + MXL_ControlWrite(DN_IQTNBUF_AMP, 1L)))
            status = u32((status + MXL_ControlWrite(DN_IQTNGNBFBIAS_BST, 0L)))
        }
        if (((this.RF_LO > 450000000L) && (this.RF_LO <= 500000000L))) {
            status = u32((status + MXL_ControlWrite(DN_IQTNBUF_AMP, 1L)))
            status = u32((status + MXL_ControlWrite(DN_IQTNGNBFBIAS_BST, 0L)))
        }
        if (((this.RF_LO > 500000000L) && (this.RF_LO <= 550000000L))) {
            status = u32((status + MXL_ControlWrite(DN_IQTNBUF_AMP, 1L)))
            status = u32((status + MXL_ControlWrite(DN_IQTNGNBFBIAS_BST, 0L)))
        }
        if (((this.RF_LO > 550000000L) && (this.RF_LO <= 600000000L))) {
            status = u32((status + MXL_ControlWrite(DN_IQTNBUF_AMP, 1L)))
            status = u32((status + MXL_ControlWrite(DN_IQTNGNBFBIAS_BST, 0L)))
        }
        if (((this.RF_LO > 600000000L) && (this.RF_LO <= 650000000L))) {
            status = u32((status + MXL_ControlWrite(DN_IQTNBUF_AMP, 1L)))
            status = u32((status + MXL_ControlWrite(DN_IQTNGNBFBIAS_BST, 0L)))
        }
        if (((this.RF_LO > 650000000L) && (this.RF_LO <= 700000000L))) {
            status = u32((status + MXL_ControlWrite(DN_IQTNBUF_AMP, 1L)))
            status = u32((status + MXL_ControlWrite(DN_IQTNGNBFBIAS_BST, 0L)))
        }
        if (((this.RF_LO > 700000000L) && (this.RF_LO <= 750000000L))) {
            status = u32((status + MXL_ControlWrite(DN_IQTNBUF_AMP, 1L)))
            status = u32((status + MXL_ControlWrite(DN_IQTNGNBFBIAS_BST, 0L)))
        }
        if (((this.RF_LO > 750000000L) && (this.RF_LO <= 800000000L))) {
            status = u32((status + MXL_ControlWrite(DN_IQTNBUF_AMP, 1L)))
            status = u32((status + MXL_ControlWrite(DN_IQTNGNBFBIAS_BST, 0L)))
        }
        if (((this.RF_LO > 800000000L) && (this.RF_LO <= 850000000L))) {
            status = u32((status + MXL_ControlWrite(DN_IQTNBUF_AMP, 10L)))
            status = u32((status + MXL_ControlWrite(DN_IQTNGNBFBIAS_BST, 1L)))
        }
        if (((this.RF_LO > 850000000L) && (this.RF_LO <= 900000000L))) {
            status = u32((status + MXL_ControlWrite(DN_IQTNBUF_AMP, 10L)))
            status = u32((status + MXL_ControlWrite(DN_IQTNGNBFBIAS_BST, 1L)))
        }
        FminBin = 28000000L
        FmaxBin = 42500000L
        if (((this.RF_LO >= 40000000L) && (this.RF_LO <= FmaxBin))) {
            status = u32((status + MXL_ControlWrite(RFSYN_EN_OUTMUX, 1L)))
            status = u32((status + MXL_ControlWrite(RFSYN_SEL_VCO_OUT, 0L)))
            status = u32((status + MXL_ControlWrite(RFSYN_SEL_VCO_HI, 0L)))
            status = u32((status + MXL_ControlWrite(RFSYN_SEL_DIVM, 0L)))
            status = u32((status + MXL_ControlWrite(RFSYN_RF_DIV_BIAS, 1L)))
            status = u32((status + MXL_ControlWrite(DN_SEL_FREQ, 1L)))
            divider_val = 64L
            Fmax = FmaxBin
            Fmin = FminBin
        }
        FminBin = 42500000L
        FmaxBin = 56000000L
        if (((this.RF_LO > FminBin) && (this.RF_LO <= FmaxBin))) {
            status = u32((status + MXL_ControlWrite(RFSYN_EN_OUTMUX, 1L)))
            status = u32((status + MXL_ControlWrite(RFSYN_SEL_VCO_OUT, 0L)))
            status = u32((status + MXL_ControlWrite(RFSYN_SEL_VCO_HI, 1L)))
            status = u32((status + MXL_ControlWrite(RFSYN_SEL_DIVM, 0L)))
            status = u32((status + MXL_ControlWrite(RFSYN_RF_DIV_BIAS, 1L)))
            status = u32((status + MXL_ControlWrite(DN_SEL_FREQ, 1L)))
            divider_val = 64L
            Fmax = FmaxBin
            Fmin = FminBin
        }
        FminBin = 56000000L
        FmaxBin = 85000000L
        if (((this.RF_LO > FminBin) && (this.RF_LO <= FmaxBin))) {
            status = u32((status + MXL_ControlWrite(RFSYN_EN_OUTMUX, 0L)))
            status = u32((status + MXL_ControlWrite(RFSYN_SEL_VCO_OUT, 1L)))
            status = u32((status + MXL_ControlWrite(RFSYN_SEL_VCO_HI, 0L)))
            status = u32((status + MXL_ControlWrite(RFSYN_SEL_DIVM, 0L)))
            status = u32((status + MXL_ControlWrite(RFSYN_RF_DIV_BIAS, 1L)))
            status = u32((status + MXL_ControlWrite(DN_SEL_FREQ, 1L)))
            divider_val = 32L
            Fmax = FmaxBin
            Fmin = FminBin
        }
        FminBin = 85000000L
        FmaxBin = 112000000L
        if (((this.RF_LO > FminBin) && (this.RF_LO <= FmaxBin))) {
            status = u32((status + MXL_ControlWrite(RFSYN_EN_OUTMUX, 0L)))
            status = u32((status + MXL_ControlWrite(RFSYN_SEL_VCO_OUT, 1L)))
            status = u32((status + MXL_ControlWrite(RFSYN_SEL_VCO_HI, 1L)))
            status = u32((status + MXL_ControlWrite(RFSYN_SEL_DIVM, 0L)))
            status = u32((status + MXL_ControlWrite(RFSYN_RF_DIV_BIAS, 1L)))
            status = u32((status + MXL_ControlWrite(DN_SEL_FREQ, 1L)))
            divider_val = 32L
            Fmax = FmaxBin
            Fmin = FminBin
        }
        FminBin = 112000000L
        FmaxBin = 170000000L
        if (((this.RF_LO > FminBin) && (this.RF_LO <= FmaxBin))) {
            status = u32((status + MXL_ControlWrite(RFSYN_EN_OUTMUX, 0L)))
            status = u32((status + MXL_ControlWrite(RFSYN_SEL_VCO_OUT, 1L)))
            status = u32((status + MXL_ControlWrite(RFSYN_SEL_VCO_HI, 0L)))
            status = u32((status + MXL_ControlWrite(RFSYN_SEL_DIVM, 0L)))
            status = u32((status + MXL_ControlWrite(RFSYN_RF_DIV_BIAS, 1L)))
            status = u32((status + MXL_ControlWrite(DN_SEL_FREQ, 2L)))
            divider_val = 16L
            Fmax = FmaxBin
            Fmin = FminBin
        }
        FminBin = 170000000L
        FmaxBin = 225000000L
        if (((this.RF_LO > FminBin) && (this.RF_LO <= FmaxBin))) {
            status = u32((status + MXL_ControlWrite(RFSYN_EN_OUTMUX, 0L)))
            status = u32((status + MXL_ControlWrite(RFSYN_SEL_VCO_OUT, 1L)))
            status = u32((status + MXL_ControlWrite(RFSYN_SEL_VCO_HI, 1L)))
            status = u32((status + MXL_ControlWrite(RFSYN_SEL_DIVM, 0L)))
            status = u32((status + MXL_ControlWrite(RFSYN_RF_DIV_BIAS, 1L)))
            status = u32((status + MXL_ControlWrite(DN_SEL_FREQ, 2L)))
            divider_val = 16L
            Fmax = FmaxBin
            Fmin = FminBin
        }
        FminBin = 225000000L
        FmaxBin = 300000000L
        if (((this.RF_LO > FminBin) && (this.RF_LO <= FmaxBin))) {
            status = u32((status + MXL_ControlWrite(RFSYN_EN_OUTMUX, 0L)))
            status = u32((status + MXL_ControlWrite(RFSYN_SEL_VCO_OUT, 1L)))
            status = u32((status + MXL_ControlWrite(RFSYN_SEL_VCO_HI, 0L)))
            status = u32((status + MXL_ControlWrite(RFSYN_SEL_DIVM, 0L)))
            status = u32((status + MXL_ControlWrite(RFSYN_RF_DIV_BIAS, 1L)))
            status = u32((status + MXL_ControlWrite(DN_SEL_FREQ, 4L)))
            divider_val = 8L
            Fmax = 340000000L
            Fmin = FminBin
        }
        FminBin = 300000000L
        FmaxBin = 340000000L
        if (((this.RF_LO > FminBin) && (this.RF_LO <= FmaxBin))) {
            status = u32((status + MXL_ControlWrite(RFSYN_EN_OUTMUX, 1L)))
            status = u32((status + MXL_ControlWrite(RFSYN_SEL_VCO_OUT, 0L)))
            status = u32((status + MXL_ControlWrite(RFSYN_SEL_VCO_HI, 0L)))
            status = u32((status + MXL_ControlWrite(RFSYN_SEL_DIVM, 0L)))
            status = u32((status + MXL_ControlWrite(RFSYN_RF_DIV_BIAS, 1L)))
            status = u32((status + MXL_ControlWrite(DN_SEL_FREQ, 0L)))
            divider_val = 8L
            Fmax = FmaxBin
            Fmin = 225000000L
        }
        FminBin = 340000000L
        FmaxBin = 450000000L
        if (((this.RF_LO > FminBin) && (this.RF_LO <= FmaxBin))) {
            status = u32((status + MXL_ControlWrite(RFSYN_EN_OUTMUX, 1L)))
            status = u32((status + MXL_ControlWrite(RFSYN_SEL_VCO_OUT, 0L)))
            status = u32((status + MXL_ControlWrite(RFSYN_SEL_VCO_HI, 1L)))
            status = u32((status + MXL_ControlWrite(RFSYN_SEL_DIVM, 0L)))
            status = u32((status + MXL_ControlWrite(RFSYN_RF_DIV_BIAS, 2L)))
            status = u32((status + MXL_ControlWrite(DN_SEL_FREQ, 0L)))
            divider_val = 8L
            Fmax = FmaxBin
            Fmin = FminBin
        }
        FminBin = 450000000L
        FmaxBin = 680000000L
        if (((this.RF_LO > FminBin) && (this.RF_LO <= FmaxBin))) {
            status = u32((status + MXL_ControlWrite(RFSYN_EN_OUTMUX, 0L)))
            status = u32((status + MXL_ControlWrite(RFSYN_SEL_VCO_OUT, 1L)))
            status = u32((status + MXL_ControlWrite(RFSYN_SEL_VCO_HI, 0L)))
            status = u32((status + MXL_ControlWrite(RFSYN_SEL_DIVM, 1L)))
            status = u32((status + MXL_ControlWrite(RFSYN_RF_DIV_BIAS, 1L)))
            status = u32((status + MXL_ControlWrite(DN_SEL_FREQ, 0L)))
            divider_val = 4L
            Fmax = FmaxBin
            Fmin = FminBin
        }
        FminBin = 680000000L
        FmaxBin = 900000000L
        if (((this.RF_LO > FminBin) && (this.RF_LO <= FmaxBin))) {
            status = u32((status + MXL_ControlWrite(RFSYN_EN_OUTMUX, 0L)))
            status = u32((status + MXL_ControlWrite(RFSYN_SEL_VCO_OUT, 1L)))
            status = u32((status + MXL_ControlWrite(RFSYN_SEL_VCO_HI, 1L)))
            status = u32((status + MXL_ControlWrite(RFSYN_SEL_DIVM, 1L)))
            status = u32((status + MXL_ControlWrite(RFSYN_RF_DIV_BIAS, 1L)))
            status = u32((status + MXL_ControlWrite(DN_SEL_FREQ, 0L)))
            divider_val = 4L
            Fmax = FmaxBin
            Fmin = FminBin
        }
        E3 = u32((udiv(u32((udiv(u32((Fmax - this.RF_LO)), 1000L) * 32L)), udiv(u32((Fmax - Fmin)), 1000L)) + 8L))
        status = u32((status + MXL_ControlWrite(RFSYN_VCO_BIAS, E3)))
        E4 = udiv(udiv(u32((this.RF_LO * divider_val)), 1000L), udiv(u32((u32((2L * this.Fxtal)) * Kdbl_RF)), 1000L))
        MXL_ControlWrite(CHCAL_INT_MOD_RF, E4)
        E5 = udiv(u32((u32((2L shl (17L).toInt())) * u32((u32((udiv(this.RF_LO, 10000L) * divider_val)) - udiv(u32((E4 * u32((u32((2L * this.Fxtal)) * Kdbl_RF)))), 10000L))))), udiv(u32((u32((2L * this.Fxtal)) * Kdbl_RF)), 10000L))
        status = u32((status + MXL_ControlWrite(CHCAL_FRAC_MOD_RF, E5)))
        E5A = u32((udiv(u32((udiv(u32((Fmax - this.RF_LO)), 1000L) * 4L)), udiv(u32((Fmax - Fmin)), 1000L)) + 1L))
        status = u32((status + MXL_ControlWrite(RFSYN_LPF_R, E5A)))
        status = u32((status + MXL_ControlWrite(CHCAL_EN_INT_RF, (if ((E5 == 0L)) 1L else 0L))))
        if ((this.TG_LO < 33000000L)) {
            return (-1L)
        }
        FminBin = 33000000L
        FmaxBin = 50000000L
        if (((this.TG_LO >= FminBin) && (this.TG_LO <= FmaxBin))) {
            status = u32((status + MXL_ControlWrite(TG_LO_DIVVAL, 0x6L)))
            status = u32((status + MXL_ControlWrite(TG_LO_SELVAL, 0x0L)))
            divider_val = 36L
            Fmax = FmaxBin
            Fmin = FminBin
        }
        FminBin = 50000000L
        FmaxBin = 67000000L
        if (((this.TG_LO > FminBin) && (this.TG_LO <= FmaxBin))) {
            status = u32((status + MXL_ControlWrite(TG_LO_DIVVAL, 0x1L)))
            status = u32((status + MXL_ControlWrite(TG_LO_SELVAL, 0x0L)))
            divider_val = 24L
            Fmax = FmaxBin
            Fmin = FminBin
        }
        FminBin = 67000000L
        FmaxBin = 100000000L
        if (((this.TG_LO > FminBin) && (this.TG_LO <= FmaxBin))) {
            status = u32((status + MXL_ControlWrite(TG_LO_DIVVAL, 0xCL)))
            status = u32((status + MXL_ControlWrite(TG_LO_SELVAL, 0x2L)))
            divider_val = 18L
            Fmax = FmaxBin
            Fmin = FminBin
        }
        FminBin = 100000000L
        FmaxBin = 150000000L
        if (((this.TG_LO > FminBin) && (this.TG_LO <= FmaxBin))) {
            status = u32((status + MXL_ControlWrite(TG_LO_DIVVAL, 0x8L)))
            status = u32((status + MXL_ControlWrite(TG_LO_SELVAL, 0x2L)))
            divider_val = 12L
            Fmax = FmaxBin
            Fmin = FminBin
        }
        FminBin = 150000000L
        FmaxBin = 200000000L
        if (((this.TG_LO > FminBin) && (this.TG_LO <= FmaxBin))) {
            status = u32((status + MXL_ControlWrite(TG_LO_DIVVAL, 0x0L)))
            status = u32((status + MXL_ControlWrite(TG_LO_SELVAL, 0x2L)))
            divider_val = 8L
            Fmax = FmaxBin
            Fmin = FminBin
        }
        FminBin = 200000000L
        FmaxBin = 300000000L
        if (((this.TG_LO > FminBin) && (this.TG_LO <= FmaxBin))) {
            status = u32((status + MXL_ControlWrite(TG_LO_DIVVAL, 0x8L)))
            status = u32((status + MXL_ControlWrite(TG_LO_SELVAL, 0x3L)))
            divider_val = 6L
            Fmax = FmaxBin
            Fmin = FminBin
        }
        FminBin = 300000000L
        FmaxBin = 400000000L
        if (((this.TG_LO > FminBin) && (this.TG_LO <= FmaxBin))) {
            status = u32((status + MXL_ControlWrite(TG_LO_DIVVAL, 0x0L)))
            status = u32((status + MXL_ControlWrite(TG_LO_SELVAL, 0x3L)))
            divider_val = 4L
            Fmax = FmaxBin
            Fmin = FminBin
        }
        FminBin = 400000000L
        FmaxBin = 600000000L
        if (((this.TG_LO > FminBin) && (this.TG_LO <= FmaxBin))) {
            status = u32((status + MXL_ControlWrite(TG_LO_DIVVAL, 0x8L)))
            status = u32((status + MXL_ControlWrite(TG_LO_SELVAL, 0x7L)))
            divider_val = 3L
            Fmax = FmaxBin
            Fmin = FminBin
        }
        FminBin = 600000000L
        FmaxBin = 900000000L
        if (((this.TG_LO > FminBin) && (this.TG_LO <= FmaxBin))) {
            status = u32((status + MXL_ControlWrite(TG_LO_DIVVAL, 0x0L)))
            status = u32((status + MXL_ControlWrite(TG_LO_SELVAL, 0x7L)))
            divider_val = 2L
        }
        tg_divval = udiv(u32((udiv(u32((this.TG_LO * divider_val)), 100000L) * u32((MXL_Ceiling(this.Fxtal, 1000000L) * 100L)))), udiv(this.Fxtal, 1000L))
        status = u32((status + MXL_ControlWrite(TG_DIV_VAL, tg_divval)))
        if ((this.TG_LO > 600000000L)) {
            status = u32((status + MXL_ControlWrite(TG_DIV_VAL, u32((tg_divval + 1L)))))
        }
        Fmax = 1800000000L
        Fmin = 1200000000L
        Fref_TG = udiv(udiv(this.Fxtal, 1000L), MXL_Ceiling(this.Fxtal, 1000000L))
        Fvco = u32((u32((udiv(this.TG_LO, 10000L) * divider_val)) * Fref_TG))
        tg_lo = u32((udiv(u32((udiv(u32((udiv(Fmax, 10L) - Fvco)), 100L) * 32L)), udiv(u32((Fmax - Fmin)), 1000L)) + 8L))
        status = u32((status + MXL_ControlWrite(TG_VCO_BIAS, tg_lo)))
        if ((this.Mod_Type == MXL_QAM)) {
            if ((this.config.qam_gain != 0L)) {
                status = u32((status + MXL_ControlWrite(RFSYN_CHP_GAIN, this.config.qam_gain)))
            } else if ((this.RF_IN < 680000000L)) {
                status = u32((status + MXL_ControlWrite(RFSYN_CHP_GAIN, 3L)))
            } else {
                status = u32((status + MXL_ControlWrite(RFSYN_CHP_GAIN, 2L)))
            }
        }
        if ((this.TF_Type == MXL_TF_OFF)) {
            status = u32((status + MXL_ControlWrite(DAC_A_ENABLE, 0L)))
            status = u32((status + MXL_ControlWrite(DAC_B_ENABLE, 0L)))
            status = u32((status + MXL_SetGPIO(3L, 1L)))
            status = u32((status + MXL_SetGPIO(1L, 1L)))
            status = u32((status + MXL_SetGPIO(4L, 1L)))
        }
        if ((this.TF_Type == MXL_TF_C)) {
            status = u32((status + MXL_ControlWrite(DAC_B_ENABLE, 1L)))
            status = u32((status + MXL_ControlWrite(DAC_DIN_A, 0L)))
            if (((this.RF_IN >= 43000000L) && (this.RF_IN < 150000000L))) {
                status = u32((status + MXL_ControlWrite(DAC_A_ENABLE, 0L)))
                status = u32((status + MXL_ControlWrite(DAC_DIN_B, 0L)))
                status = u32((status + MXL_SetGPIO(3L, 0L)))
                status = u32((status + MXL_SetGPIO(1L, 1L)))
                status = u32((status + MXL_SetGPIO(4L, 1L)))
            }
            if (((this.RF_IN >= 150000000L) && (this.RF_IN < 280000000L))) {
                status = u32((status + MXL_ControlWrite(DAC_A_ENABLE, 0L)))
                status = u32((status + MXL_ControlWrite(DAC_DIN_B, 0L)))
                status = u32((status + MXL_SetGPIO(3L, 1L)))
                status = u32((status + MXL_SetGPIO(1L, 0L)))
                status = u32((status + MXL_SetGPIO(4L, 1L)))
            }
            if (((this.RF_IN >= 280000000L) && (this.RF_IN < 360000000L))) {
                status = u32((status + MXL_ControlWrite(DAC_A_ENABLE, 0L)))
                status = u32((status + MXL_ControlWrite(DAC_DIN_B, 0L)))
                status = u32((status + MXL_SetGPIO(3L, 1L)))
                status = u32((status + MXL_SetGPIO(1L, 0L)))
                status = u32((status + MXL_SetGPIO(4L, 0L)))
            }
            if (((this.RF_IN >= 360000000L) && (this.RF_IN < 560000000L))) {
                status = u32((status + MXL_ControlWrite(DAC_A_ENABLE, 0L)))
                status = u32((status + MXL_ControlWrite(DAC_DIN_B, 0L)))
                status = u32((status + MXL_SetGPIO(3L, 1L)))
                status = u32((status + MXL_SetGPIO(1L, 1L)))
                status = u32((status + MXL_SetGPIO(4L, 0L)))
            }
            if (((this.RF_IN >= 560000000L) && (this.RF_IN < 580000000L))) {
                status = u32((status + MXL_ControlWrite(DAC_A_ENABLE, 1L)))
                status = u32((status + MXL_ControlWrite(DAC_DIN_B, 29L)))
                status = u32((status + MXL_SetGPIO(3L, 1L)))
                status = u32((status + MXL_SetGPIO(1L, 1L)))
                status = u32((status + MXL_SetGPIO(4L, 0L)))
            }
            if (((this.RF_IN >= 580000000L) && (this.RF_IN < 630000000L))) {
                status = u32((status + MXL_ControlWrite(DAC_A_ENABLE, 1L)))
                status = u32((status + MXL_ControlWrite(DAC_DIN_B, 0L)))
                status = u32((status + MXL_SetGPIO(3L, 1L)))
                status = u32((status + MXL_SetGPIO(1L, 1L)))
                status = u32((status + MXL_SetGPIO(4L, 0L)))
            }
            if (((this.RF_IN >= 630000000L) && (this.RF_IN < 700000000L))) {
                status = u32((status + MXL_ControlWrite(DAC_A_ENABLE, 1L)))
                status = u32((status + MXL_ControlWrite(DAC_DIN_B, 16L)))
                status = u32((status + MXL_SetGPIO(3L, 1L)))
                status = u32((status + MXL_SetGPIO(1L, 1L)))
                status = u32((status + MXL_SetGPIO(4L, 1L)))
            }
            if (((this.RF_IN >= 700000000L) && (this.RF_IN < 760000000L))) {
                status = u32((status + MXL_ControlWrite(DAC_A_ENABLE, 1L)))
                status = u32((status + MXL_ControlWrite(DAC_DIN_B, 7L)))
                status = u32((status + MXL_SetGPIO(3L, 1L)))
                status = u32((status + MXL_SetGPIO(1L, 1L)))
                status = u32((status + MXL_SetGPIO(4L, 1L)))
            }
            if (((this.RF_IN >= 760000000L) && (this.RF_IN <= 900000000L))) {
                status = u32((status + MXL_ControlWrite(DAC_A_ENABLE, 1L)))
                status = u32((status + MXL_ControlWrite(DAC_DIN_B, 0L)))
                status = u32((status + MXL_SetGPIO(3L, 1L)))
                status = u32((status + MXL_SetGPIO(1L, 1L)))
                status = u32((status + MXL_SetGPIO(4L, 1L)))
            }
        }
        if ((this.TF_Type == MXL_TF_C_H)) {
            status = u32((status + MXL_ControlWrite(DAC_DIN_A, 0L)))
            if (((this.RF_IN >= 43000000L) && (this.RF_IN < 150000000L))) {
                status = u32((status + MXL_ControlWrite(DAC_A_ENABLE, 0L)))
                status = u32((status + MXL_SetGPIO(4L, 0L)))
                status = u32((status + MXL_SetGPIO(3L, 1L)))
                status = u32((status + MXL_SetGPIO(1L, 1L)))
            }
            if (((this.RF_IN >= 150000000L) && (this.RF_IN < 280000000L))) {
                status = u32((status + MXL_ControlWrite(DAC_A_ENABLE, 0L)))
                status = u32((status + MXL_SetGPIO(4L, 1L)))
                status = u32((status + MXL_SetGPIO(3L, 0L)))
                status = u32((status + MXL_SetGPIO(1L, 1L)))
            }
            if (((this.RF_IN >= 280000000L) && (this.RF_IN < 360000000L))) {
                status = u32((status + MXL_ControlWrite(DAC_A_ENABLE, 0L)))
                status = u32((status + MXL_SetGPIO(4L, 1L)))
                status = u32((status + MXL_SetGPIO(3L, 0L)))
                status = u32((status + MXL_SetGPIO(1L, 0L)))
            }
            if (((this.RF_IN >= 360000000L) && (this.RF_IN < 560000000L))) {
                status = u32((status + MXL_ControlWrite(DAC_A_ENABLE, 0L)))
                status = u32((status + MXL_SetGPIO(4L, 1L)))
                status = u32((status + MXL_SetGPIO(3L, 1L)))
                status = u32((status + MXL_SetGPIO(1L, 0L)))
            }
            if (((this.RF_IN >= 560000000L) && (this.RF_IN < 580000000L))) {
                status = u32((status + MXL_ControlWrite(DAC_A_ENABLE, 1L)))
                status = u32((status + MXL_SetGPIO(4L, 1L)))
                status = u32((status + MXL_SetGPIO(3L, 1L)))
                status = u32((status + MXL_SetGPIO(1L, 0L)))
            }
            if (((this.RF_IN >= 580000000L) && (this.RF_IN < 630000000L))) {
                status = u32((status + MXL_ControlWrite(DAC_A_ENABLE, 1L)))
                status = u32((status + MXL_SetGPIO(4L, 1L)))
                status = u32((status + MXL_SetGPIO(3L, 1L)))
                status = u32((status + MXL_SetGPIO(1L, 0L)))
            }
            if (((this.RF_IN >= 630000000L) && (this.RF_IN < 700000000L))) {
                status = u32((status + MXL_ControlWrite(DAC_A_ENABLE, 1L)))
                status = u32((status + MXL_SetGPIO(4L, 1L)))
                status = u32((status + MXL_SetGPIO(3L, 1L)))
                status = u32((status + MXL_SetGPIO(1L, 1L)))
            }
            if (((this.RF_IN >= 700000000L) && (this.RF_IN < 760000000L))) {
                status = u32((status + MXL_ControlWrite(DAC_A_ENABLE, 1L)))
                status = u32((status + MXL_SetGPIO(4L, 1L)))
                status = u32((status + MXL_SetGPIO(3L, 1L)))
                status = u32((status + MXL_SetGPIO(1L, 1L)))
            }
            if (((this.RF_IN >= 760000000L) && (this.RF_IN <= 900000000L))) {
                status = u32((status + MXL_ControlWrite(DAC_A_ENABLE, 1L)))
                status = u32((status + MXL_SetGPIO(4L, 1L)))
                status = u32((status + MXL_SetGPIO(3L, 1L)))
                status = u32((status + MXL_SetGPIO(1L, 1L)))
            }
        }
        if ((this.TF_Type == MXL_TF_D)) {
            status = u32((status + MXL_ControlWrite(DAC_DIN_B, 0L)))
            if (((this.RF_IN >= 43000000L) && (this.RF_IN < 174000000L))) {
                status = u32((status + MXL_ControlWrite(DAC_B_ENABLE, 0L)))
                status = u32((status + MXL_SetGPIO(4L, 0L)))
                status = u32((status + MXL_SetGPIO(1L, 1L)))
                status = u32((status + MXL_SetGPIO(3L, 1L)))
            }
            if (((this.RF_IN >= 174000000L) && (this.RF_IN < 250000000L))) {
                status = u32((status + MXL_ControlWrite(DAC_B_ENABLE, 0L)))
                status = u32((status + MXL_SetGPIO(4L, 0L)))
                status = u32((status + MXL_SetGPIO(1L, 0L)))
                status = u32((status + MXL_SetGPIO(3L, 1L)))
            }
            if (((this.RF_IN >= 250000000L) && (this.RF_IN < 310000000L))) {
                status = u32((status + MXL_ControlWrite(DAC_B_ENABLE, 0L)))
                status = u32((status + MXL_SetGPIO(4L, 1L)))
                status = u32((status + MXL_SetGPIO(1L, 0L)))
                status = u32((status + MXL_SetGPIO(3L, 1L)))
            }
            if (((this.RF_IN >= 310000000L) && (this.RF_IN < 360000000L))) {
                status = u32((status + MXL_ControlWrite(DAC_B_ENABLE, 0L)))
                status = u32((status + MXL_SetGPIO(4L, 1L)))
                status = u32((status + MXL_SetGPIO(1L, 0L)))
                status = u32((status + MXL_SetGPIO(3L, 0L)))
            }
            if (((this.RF_IN >= 360000000L) && (this.RF_IN < 470000000L))) {
                status = u32((status + MXL_ControlWrite(DAC_B_ENABLE, 0L)))
                status = u32((status + MXL_SetGPIO(4L, 1L)))
                status = u32((status + MXL_SetGPIO(1L, 1L)))
                status = u32((status + MXL_SetGPIO(3L, 0L)))
            }
            if (((this.RF_IN >= 470000000L) && (this.RF_IN < 640000000L))) {
                status = u32((status + MXL_ControlWrite(DAC_B_ENABLE, 1L)))
                status = u32((status + MXL_SetGPIO(4L, 1L)))
                status = u32((status + MXL_SetGPIO(1L, 1L)))
                status = u32((status + MXL_SetGPIO(3L, 0L)))
            }
            if (((this.RF_IN >= 640000000L) && (this.RF_IN <= 900000000L))) {
                status = u32((status + MXL_ControlWrite(DAC_B_ENABLE, 1L)))
                status = u32((status + MXL_SetGPIO(4L, 1L)))
                status = u32((status + MXL_SetGPIO(1L, 1L)))
                status = u32((status + MXL_SetGPIO(3L, 1L)))
            }
        }
        if ((this.TF_Type == MXL_TF_D_L)) {
            status = u32((status + MXL_ControlWrite(DAC_DIN_A, 0L)))
            if (((this.RF_IN >= 471000000L) && (umod(u32((this.RF_IN - 471000000L)), 6000000L) != 0L))) {
                status = u32((status + MXL_SetGPIO(3L, 1L)))
                status = u32((status + MXL_SetGPIO(1L, 1L)))
                status = u32((status + MXL_SetGPIO(4L, 1L)))
                status = u32((status + MXL_ControlWrite(DAC_A_ENABLE, 0L)))
                status = u32((status + MXL_ControlWrite(AGC_IF, 10L)))
            } else {
                if (((this.RF_IN >= 43000000L) && (this.RF_IN < 140000000L))) {
                    status = u32((status + MXL_ControlWrite(DAC_A_ENABLE, 0L)))
                    status = u32((status + MXL_SetGPIO(4L, 1L)))
                    status = u32((status + MXL_SetGPIO(1L, 1L)))
                    status = u32((status + MXL_SetGPIO(3L, 0L)))
                }
                if (((this.RF_IN >= 140000000L) && (this.RF_IN < 240000000L))) {
                    status = u32((status + MXL_ControlWrite(DAC_A_ENABLE, 0L)))
                    status = u32((status + MXL_SetGPIO(4L, 1L)))
                    status = u32((status + MXL_SetGPIO(1L, 0L)))
                    status = u32((status + MXL_SetGPIO(3L, 0L)))
                }
                if (((this.RF_IN >= 240000000L) && (this.RF_IN < 340000000L))) {
                    status = u32((status + MXL_ControlWrite(DAC_A_ENABLE, 0L)))
                    status = u32((status + MXL_SetGPIO(4L, 0L)))
                    status = u32((status + MXL_SetGPIO(1L, 1L)))
                    status = u32((status + MXL_SetGPIO(3L, 0L)))
                }
                if (((this.RF_IN >= 340000000L) && (this.RF_IN < 430000000L))) {
                    status = u32((status + MXL_ControlWrite(DAC_A_ENABLE, 0L)))
                    status = u32((status + MXL_SetGPIO(4L, 0L)))
                    status = u32((status + MXL_SetGPIO(1L, 0L)))
                    status = u32((status + MXL_SetGPIO(3L, 1L)))
                }
                if (((this.RF_IN >= 430000000L) && (this.RF_IN < 470000000L))) {
                    status = u32((status + MXL_ControlWrite(DAC_A_ENABLE, 1L)))
                    status = u32((status + MXL_SetGPIO(4L, 1L)))
                    status = u32((status + MXL_SetGPIO(1L, 0L)))
                    status = u32((status + MXL_SetGPIO(3L, 1L)))
                }
                if (((this.RF_IN >= 470000000L) && (this.RF_IN < 570000000L))) {
                    status = u32((status + MXL_ControlWrite(DAC_A_ENABLE, 1L)))
                    status = u32((status + MXL_SetGPIO(4L, 0L)))
                    status = u32((status + MXL_SetGPIO(1L, 0L)))
                    status = u32((status + MXL_SetGPIO(3L, 1L)))
                }
                if (((this.RF_IN >= 570000000L) && (this.RF_IN < 620000000L))) {
                    status = u32((status + MXL_ControlWrite(DAC_A_ENABLE, 0L)))
                    status = u32((status + MXL_SetGPIO(4L, 0L)))
                    status = u32((status + MXL_SetGPIO(1L, 1L)))
                    status = u32((status + MXL_SetGPIO(3L, 1L)))
                }
                if (((this.RF_IN >= 620000000L) && (this.RF_IN < 760000000L))) {
                    status = u32((status + MXL_ControlWrite(DAC_A_ENABLE, 1L)))
                    status = u32((status + MXL_SetGPIO(4L, 0L)))
                    status = u32((status + MXL_SetGPIO(1L, 1L)))
                    status = u32((status + MXL_SetGPIO(3L, 1L)))
                }
                if (((this.RF_IN >= 760000000L) && (this.RF_IN <= 900000000L))) {
                    status = u32((status + MXL_ControlWrite(DAC_A_ENABLE, 1L)))
                    status = u32((status + MXL_SetGPIO(4L, 1L)))
                    status = u32((status + MXL_SetGPIO(1L, 1L)))
                    status = u32((status + MXL_SetGPIO(3L, 1L)))
                }
            }
        }
        if ((this.TF_Type == MXL_TF_E)) {
            status = u32((status + MXL_ControlWrite(DAC_DIN_B, 0L)))
            if (((this.RF_IN >= 43000000L) && (this.RF_IN < 174000000L))) {
                status = u32((status + MXL_ControlWrite(DAC_B_ENABLE, 0L)))
                status = u32((status + MXL_SetGPIO(4L, 0L)))
                status = u32((status + MXL_SetGPIO(1L, 1L)))
                status = u32((status + MXL_SetGPIO(3L, 1L)))
            }
            if (((this.RF_IN >= 174000000L) && (this.RF_IN < 250000000L))) {
                status = u32((status + MXL_ControlWrite(DAC_B_ENABLE, 0L)))
                status = u32((status + MXL_SetGPIO(4L, 0L)))
                status = u32((status + MXL_SetGPIO(1L, 0L)))
                status = u32((status + MXL_SetGPIO(3L, 1L)))
            }
            if (((this.RF_IN >= 250000000L) && (this.RF_IN < 310000000L))) {
                status = u32((status + MXL_ControlWrite(DAC_B_ENABLE, 0L)))
                status = u32((status + MXL_SetGPIO(4L, 1L)))
                status = u32((status + MXL_SetGPIO(1L, 0L)))
                status = u32((status + MXL_SetGPIO(3L, 1L)))
            }
            if (((this.RF_IN >= 310000000L) && (this.RF_IN < 360000000L))) {
                status = u32((status + MXL_ControlWrite(DAC_B_ENABLE, 0L)))
                status = u32((status + MXL_SetGPIO(4L, 1L)))
                status = u32((status + MXL_SetGPIO(1L, 0L)))
                status = u32((status + MXL_SetGPIO(3L, 0L)))
            }
            if (((this.RF_IN >= 360000000L) && (this.RF_IN < 470000000L))) {
                status = u32((status + MXL_ControlWrite(DAC_B_ENABLE, 0L)))
                status = u32((status + MXL_SetGPIO(4L, 1L)))
                status = u32((status + MXL_SetGPIO(1L, 1L)))
                status = u32((status + MXL_SetGPIO(3L, 0L)))
            }
            if (((this.RF_IN >= 470000000L) && (this.RF_IN < 640000000L))) {
                status = u32((status + MXL_ControlWrite(DAC_B_ENABLE, 1L)))
                status = u32((status + MXL_SetGPIO(4L, 1L)))
                status = u32((status + MXL_SetGPIO(1L, 1L)))
                status = u32((status + MXL_SetGPIO(3L, 0L)))
            }
            if (((this.RF_IN >= 640000000L) && (this.RF_IN <= 900000000L))) {
                status = u32((status + MXL_ControlWrite(DAC_B_ENABLE, 1L)))
                status = u32((status + MXL_SetGPIO(4L, 1L)))
                status = u32((status + MXL_SetGPIO(1L, 1L)))
                status = u32((status + MXL_SetGPIO(3L, 1L)))
            }
        }
        if ((this.TF_Type == MXL_TF_F)) {
            status = u32((status + MXL_ControlWrite(DAC_DIN_B, 0L)))
            if (((this.RF_IN >= 43000000L) && (this.RF_IN < 160000000L))) {
                status = u32((status + MXL_ControlWrite(DAC_B_ENABLE, 0L)))
                status = u32((status + MXL_SetGPIO(4L, 0L)))
                status = u32((status + MXL_SetGPIO(1L, 1L)))
                status = u32((status + MXL_SetGPIO(3L, 1L)))
            }
            if (((this.RF_IN >= 160000000L) && (this.RF_IN < 210000000L))) {
                status = u32((status + MXL_ControlWrite(DAC_B_ENABLE, 0L)))
                status = u32((status + MXL_SetGPIO(4L, 0L)))
                status = u32((status + MXL_SetGPIO(1L, 0L)))
                status = u32((status + MXL_SetGPIO(3L, 1L)))
            }
            if (((this.RF_IN >= 210000000L) && (this.RF_IN < 300000000L))) {
                status = u32((status + MXL_ControlWrite(DAC_B_ENABLE, 0L)))
                status = u32((status + MXL_SetGPIO(4L, 1L)))
                status = u32((status + MXL_SetGPIO(1L, 0L)))
                status = u32((status + MXL_SetGPIO(3L, 1L)))
            }
            if (((this.RF_IN >= 300000000L) && (this.RF_IN < 390000000L))) {
                status = u32((status + MXL_ControlWrite(DAC_B_ENABLE, 0L)))
                status = u32((status + MXL_SetGPIO(4L, 1L)))
                status = u32((status + MXL_SetGPIO(1L, 0L)))
                status = u32((status + MXL_SetGPIO(3L, 0L)))
            }
            if (((this.RF_IN >= 390000000L) && (this.RF_IN < 515000000L))) {
                status = u32((status + MXL_ControlWrite(DAC_B_ENABLE, 0L)))
                status = u32((status + MXL_SetGPIO(4L, 1L)))
                status = u32((status + MXL_SetGPIO(1L, 1L)))
                status = u32((status + MXL_SetGPIO(3L, 0L)))
            }
            if (((this.RF_IN >= 515000000L) && (this.RF_IN < 650000000L))) {
                status = u32((status + MXL_ControlWrite(DAC_B_ENABLE, 1L)))
                status = u32((status + MXL_SetGPIO(4L, 1L)))
                status = u32((status + MXL_SetGPIO(1L, 1L)))
                status = u32((status + MXL_SetGPIO(3L, 0L)))
            }
            if (((this.RF_IN >= 650000000L) && (this.RF_IN <= 900000000L))) {
                status = u32((status + MXL_ControlWrite(DAC_B_ENABLE, 1L)))
                status = u32((status + MXL_SetGPIO(4L, 1L)))
                status = u32((status + MXL_SetGPIO(1L, 1L)))
                status = u32((status + MXL_SetGPIO(3L, 1L)))
            }
        }
        if ((this.TF_Type == MXL_TF_E_2)) {
            status = u32((status + MXL_ControlWrite(DAC_DIN_B, 0L)))
            if (((this.RF_IN >= 43000000L) && (this.RF_IN < 174000000L))) {
                status = u32((status + MXL_ControlWrite(DAC_B_ENABLE, 0L)))
                status = u32((status + MXL_SetGPIO(4L, 0L)))
                status = u32((status + MXL_SetGPIO(1L, 1L)))
                status = u32((status + MXL_SetGPIO(3L, 1L)))
            }
            if (((this.RF_IN >= 174000000L) && (this.RF_IN < 250000000L))) {
                status = u32((status + MXL_ControlWrite(DAC_B_ENABLE, 0L)))
                status = u32((status + MXL_SetGPIO(4L, 0L)))
                status = u32((status + MXL_SetGPIO(1L, 0L)))
                status = u32((status + MXL_SetGPIO(3L, 1L)))
            }
            if (((this.RF_IN >= 250000000L) && (this.RF_IN < 350000000L))) {
                status = u32((status + MXL_ControlWrite(DAC_B_ENABLE, 0L)))
                status = u32((status + MXL_SetGPIO(4L, 1L)))
                status = u32((status + MXL_SetGPIO(1L, 0L)))
                status = u32((status + MXL_SetGPIO(3L, 1L)))
            }
            if (((this.RF_IN >= 350000000L) && (this.RF_IN < 400000000L))) {
                status = u32((status + MXL_ControlWrite(DAC_B_ENABLE, 0L)))
                status = u32((status + MXL_SetGPIO(4L, 1L)))
                status = u32((status + MXL_SetGPIO(1L, 0L)))
                status = u32((status + MXL_SetGPIO(3L, 0L)))
            }
            if (((this.RF_IN >= 400000000L) && (this.RF_IN < 570000000L))) {
                status = u32((status + MXL_ControlWrite(DAC_B_ENABLE, 0L)))
                status = u32((status + MXL_SetGPIO(4L, 1L)))
                status = u32((status + MXL_SetGPIO(1L, 1L)))
                status = u32((status + MXL_SetGPIO(3L, 0L)))
            }
            if (((this.RF_IN >= 570000000L) && (this.RF_IN < 770000000L))) {
                status = u32((status + MXL_ControlWrite(DAC_B_ENABLE, 1L)))
                status = u32((status + MXL_SetGPIO(4L, 1L)))
                status = u32((status + MXL_SetGPIO(1L, 1L)))
                status = u32((status + MXL_SetGPIO(3L, 0L)))
            }
            if (((this.RF_IN >= 770000000L) && (this.RF_IN <= 900000000L))) {
                status = u32((status + MXL_ControlWrite(DAC_B_ENABLE, 1L)))
                status = u32((status + MXL_SetGPIO(4L, 1L)))
                status = u32((status + MXL_SetGPIO(1L, 1L)))
                status = u32((status + MXL_SetGPIO(3L, 1L)))
            }
        }
        if ((this.TF_Type == MXL_TF_G)) {
            status = u32((status + MXL_ControlWrite(DAC_DIN_B, 0L)))
            if (((this.RF_IN >= 50000000L) && (this.RF_IN < 190000000L))) {
                status = u32((status + MXL_ControlWrite(DAC_B_ENABLE, 0L)))
                status = u32((status + MXL_SetGPIO(4L, 0L)))
                status = u32((status + MXL_SetGPIO(1L, 1L)))
                status = u32((status + MXL_SetGPIO(3L, 1L)))
            }
            if (((this.RF_IN >= 190000000L) && (this.RF_IN < 280000000L))) {
                status = u32((status + MXL_ControlWrite(DAC_B_ENABLE, 0L)))
                status = u32((status + MXL_SetGPIO(4L, 0L)))
                status = u32((status + MXL_SetGPIO(1L, 0L)))
                status = u32((status + MXL_SetGPIO(3L, 1L)))
            }
            if (((this.RF_IN >= 280000000L) && (this.RF_IN < 350000000L))) {
                status = u32((status + MXL_ControlWrite(DAC_B_ENABLE, 0L)))
                status = u32((status + MXL_SetGPIO(4L, 1L)))
                status = u32((status + MXL_SetGPIO(1L, 0L)))
                status = u32((status + MXL_SetGPIO(3L, 1L)))
            }
            if (((this.RF_IN >= 350000000L) && (this.RF_IN < 400000000L))) {
                status = u32((status + MXL_ControlWrite(DAC_B_ENABLE, 0L)))
                status = u32((status + MXL_SetGPIO(4L, 1L)))
                status = u32((status + MXL_SetGPIO(1L, 0L)))
                status = u32((status + MXL_SetGPIO(3L, 0L)))
            }
            if (((this.RF_IN >= 400000000L) && (this.RF_IN < 470000000L))) {
                status = u32((status + MXL_ControlWrite(DAC_B_ENABLE, 1L)))
                status = u32((status + MXL_SetGPIO(4L, 1L)))
                status = u32((status + MXL_SetGPIO(1L, 0L)))
                status = u32((status + MXL_SetGPIO(3L, 1L)))
            }
            if (((this.RF_IN >= 470000000L) && (this.RF_IN < 640000000L))) {
                status = u32((status + MXL_ControlWrite(DAC_B_ENABLE, 0L)))
                status = u32((status + MXL_SetGPIO(4L, 1L)))
                status = u32((status + MXL_SetGPIO(1L, 1L)))
                status = u32((status + MXL_SetGPIO(3L, 0L)))
            }
            if (((this.RF_IN >= 640000000L) && (this.RF_IN < 820000000L))) {
                status = u32((status + MXL_ControlWrite(DAC_B_ENABLE, 1L)))
                status = u32((status + MXL_SetGPIO(4L, 1L)))
                status = u32((status + MXL_SetGPIO(1L, 1L)))
                status = u32((status + MXL_SetGPIO(3L, 0L)))
            }
            if (((this.RF_IN >= 820000000L) && (this.RF_IN <= 900000000L))) {
                status = u32((status + MXL_ControlWrite(DAC_B_ENABLE, 1L)))
                status = u32((status + MXL_SetGPIO(4L, 1L)))
                status = u32((status + MXL_SetGPIO(1L, 1L)))
                status = u32((status + MXL_SetGPIO(3L, 1L)))
            }
        }
        if ((this.TF_Type == MXL_TF_E_NA)) {
            status = u32((status + MXL_ControlWrite(DAC_DIN_B, 0L)))
            if (((this.RF_IN >= 471000000L) && (umod(u32((this.RF_IN - 471000000L)), 6000000L) != 0L))) {
                status = u32((status + MXL_SetGPIO(3L, 1L)))
                status = u32((status + MXL_SetGPIO(1L, 1L)))
                status = u32((status + MXL_SetGPIO(4L, 1L)))
                status = u32((status + MXL_ControlWrite(DAC_B_ENABLE, 0L)))
                status = u32((status + MXL_ControlWrite(SEQ_EXTSYNTHCALIF, 1L)))
                status = u32((status + MXL_ControlWrite(SEQ_EXTDCCAL, 1L)))
                status = u32((status + MXL_ControlWrite(AGC_EN_RSSI, 1L)))
                status = u32((status + MXL_ControlWrite(RFA_ENCLKRFAGC, 1L)))
                status = u32((status + MXL_ControlWrite(RFA_RSSI_REFH, 5L)))
                status = u32((status + MXL_ControlWrite(RFA_RSSI_REF, 3L)))
                status = u32((status + MXL_ControlWrite(RFA_RSSI_REFL, 2L)))
                status = u32((status + MXL_ControlWrite(RFSYN_CHP_GAIN, 3L)))
            } else {
                status = u32((status + MXL_ControlWrite(AGC_EN_RSSI, 0L)))
                status = u32((status + MXL_ControlWrite(RFSYN_CHP_GAIN, 5L)))
                if (((this.RF_IN >= 43000000L) && (this.RF_IN < 174000000L))) {
                    status = u32((status + MXL_ControlWrite(DAC_B_ENABLE, 0L)))
                    status = u32((status + MXL_SetGPIO(4L, 0L)))
                    status = u32((status + MXL_SetGPIO(1L, 1L)))
                    status = u32((status + MXL_SetGPIO(3L, 1L)))
                }
                if (((this.RF_IN >= 174000000L) && (this.RF_IN < 250000000L))) {
                    status = u32((status + MXL_ControlWrite(DAC_B_ENABLE, 0L)))
                    status = u32((status + MXL_SetGPIO(4L, 0L)))
                    status = u32((status + MXL_SetGPIO(1L, 0L)))
                    status = u32((status + MXL_SetGPIO(3L, 1L)))
                }
                if (((this.RF_IN >= 250000000L) && (this.RF_IN < 350000000L))) {
                    status = u32((status + MXL_ControlWrite(DAC_B_ENABLE, 0L)))
                    status = u32((status + MXL_SetGPIO(4L, 1L)))
                    status = u32((status + MXL_SetGPIO(1L, 0L)))
                    status = u32((status + MXL_SetGPIO(3L, 1L)))
                }
                if (((this.RF_IN >= 350000000L) && (this.RF_IN < 400000000L))) {
                    status = u32((status + MXL_ControlWrite(DAC_B_ENABLE, 0L)))
                    status = u32((status + MXL_SetGPIO(4L, 1L)))
                    status = u32((status + MXL_SetGPIO(1L, 0L)))
                    status = u32((status + MXL_SetGPIO(3L, 0L)))
                }
                if (((this.RF_IN >= 400000000L) && (this.RF_IN < 570000000L))) {
                    status = u32((status + MXL_ControlWrite(DAC_B_ENABLE, 0L)))
                    status = u32((status + MXL_SetGPIO(4L, 1L)))
                    status = u32((status + MXL_SetGPIO(1L, 1L)))
                    status = u32((status + MXL_SetGPIO(3L, 0L)))
                }
                if (((this.RF_IN >= 570000000L) && (this.RF_IN < 770000000L))) {
                    status = u32((status + MXL_ControlWrite(DAC_B_ENABLE, 1L)))
                    status = u32((status + MXL_SetGPIO(4L, 1L)))
                    status = u32((status + MXL_SetGPIO(1L, 1L)))
                    status = u32((status + MXL_SetGPIO(3L, 0L)))
                }
                if (((this.RF_IN >= 770000000L) && (this.RF_IN <= 900000000L))) {
                    status = u32((status + MXL_ControlWrite(DAC_B_ENABLE, 1L)))
                    status = u32((status + MXL_SetGPIO(4L, 1L)))
                    status = u32((status + MXL_SetGPIO(1L, 1L)))
                    status = u32((status + MXL_SetGPIO(3L, 1L)))
                }
            }
        }
        return status
    }

    fun MXL_SetGPIO(p_GPIO_Num: Long, p_GPIO_Val: Long): Long {
        var GPIO_Num = p_GPIO_Num
        var GPIO_Val = p_GPIO_Val
        var status = 0L
        status = 0L
        if ((GPIO_Num == 1L)) {
            status = u32((status + MXL_ControlWrite(GPIO_1B, (if ((GPIO_Val != 0L)) 0L else 1L))))
        }
        if ((GPIO_Num == 3L)) {
            if ((GPIO_Val == 1L)) {
                status = u32((status + MXL_ControlWrite(GPIO_3, 0L)))
                status = u32((status + MXL_ControlWrite(GPIO_3B, 0L)))
            }
            if ((GPIO_Val == 0L)) {
                status = u32((status + MXL_ControlWrite(GPIO_3, 1L)))
                status = u32((status + MXL_ControlWrite(GPIO_3B, 1L)))
            }
            if ((GPIO_Val == 3L)) {
                status = u32((status + MXL_ControlWrite(GPIO_3, 0L)))
                status = u32((status + MXL_ControlWrite(GPIO_3B, 1L)))
            }
        }
        if ((GPIO_Num == 4L)) {
            if ((GPIO_Val == 1L)) {
                status = u32((status + MXL_ControlWrite(GPIO_4, 0L)))
                status = u32((status + MXL_ControlWrite(GPIO_4B, 0L)))
            }
            if ((GPIO_Val == 0L)) {
                status = u32((status + MXL_ControlWrite(GPIO_4, 1L)))
                status = u32((status + MXL_ControlWrite(GPIO_4B, 1L)))
            }
            if ((GPIO_Val == 3L)) {
                status = u32((status + MXL_ControlWrite(GPIO_4, 0L)))
                status = u32((status + MXL_ControlWrite(GPIO_4B, 1L)))
            }
        }
        return status
    }

    fun MXL_ControlWrite(p_ControlNum: Long, p_value: Long): Long {
        var ControlNum = p_ControlNum
        var value = p_value
        var status = 0L
        status = 0L
        status = u32((status + MXL_ControlWrite_Group(ControlNum, value, 1L)))
        status = u32((status + MXL_ControlWrite_Group(ControlNum, value, 2L)))
        return status
    }

    fun MXL_Ceiling(p_value: Long, p_resolution: Long): Long {
        var value = p_value
        var resolution = p_resolution
        return u32((udiv(value, resolution) + (if ((umod(value, resolution) > 0L)) 1L else 0L)))
    }
}
