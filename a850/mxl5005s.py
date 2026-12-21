"""Tuner MaxLinear MxL5003S/MxL5005S — partie écrite à la main.

Le calcul des registres vient de mxl5005s_gen.py (traduction automatique du
pilote Linux). Ici : état, fonctions à paramètres pointeurs, et glue Linux
(mxl5005s_reset / reconfigure / set_params / SetRfFreqHz).

L'E/S passe par une fonction `i2c_write(addr7, data: bytes)` fournie par
l'appelant (porte I2C du démodulateur ouverte par lui).
"""
from __future__ import annotations

import time
from dataclasses import dataclass, field

from mxl5005s_gen import (
    CHCTRL_NUM, INITCTRL_NUM, MASTER_CONTROL_ADDR, MXLCTRL_NUM, MXL5005S_LATCH_BYTE,
    MXL5005SBase, MC_LOAD_START, MC_SYNTH_RESET, IF_DIVVAL, SEQ_FSM_PULSE, SEQ_EXTPOWERUP,
    MXL_DVBT, MXL_QAM, MXL5005S_BANDWIDTH_6MHZ, TUNER_REGS_NUM,
)


@dataclass
class TunerControl:
    Ctrl_Num: int = 0
    size: int = 0
    addr: list = field(default_factory=lambda: [0] * 25)
    bit: list = field(default_factory=lambda: [0] * 25)
    val: list = field(default_factory=lambda: [0] * 25)


@dataclass
class TunerReg:
    Reg_Num: int = 0
    Reg_Val: int = 0


@dataclass
class MXL5005SConfig:
    """Équivalent de af9015_mxl5005_config (af9015.c) pour l'A850."""
    i2c_address: int = 0x63
    if_freq: int = 4_570_000
    xtal_freq: int = 16_000_000
    agc_mode: int = 1          # MXL_SINGLE_AGC
    tracking_filter: int = 1   # MXL_TF_OFF
    rssi_enable: int = 1
    cap_select: int = 1
    div_out: int = 1           # MXL_DIV_OUT_4
    clock_out: int = 0
    output_load: int = 200
    top: int = 252             # MXL5005S_TOP_25P2
    mod_mode: int = 1          # MXL_DIGITAL_MODE
    if_mode: int = 0           # MXL_ZERO_IF
    AgcMasterByte: int = 0x00


MASTER = {1: 0xF3, 2: 0x41, 3: 0xB1, 4: 0xF1}   # MXL_GetMasterControl

INIT_REGS = [11, 12, 13, 22, 32, 43, 44, 53, 56, 59, 73, 76, 77, 91, 134, 135, 137, 147,
             156, 166, 167, 168, 25]
CH_REGS = [14, 15, 16, 17, 22, 43, 68, 69, 70, 73, 92, 93, 106, 107, 108, 109, 110, 111,
           112, 136, 138, 149, 77, 166, 167, 168]        # variante non-_MXL_PRODUCTION
CH_REGS_ZEROIF = [43, 136]


class MXL5005S(MXL5005SBase):
    def __init__(self, i2c_write, config: MXL5005SConfig | None = None, log=None):
        self.i2c_write = i2c_write
        self.config = config or MXL5005SConfig()
        self.log = log or (lambda *a: None)
        # état (struct mxl5005s_state)
        for name in ("Mode", "IF_Mode", "Chan_Bandwidth", "IF_OUT", "IF_OUT_LOAD", "RF_IN",
                     "Fxtal", "AGC_Mode", "TOP", "CLOCK_OUT", "DIV_OUT", "CAPSELECT", "EN_RSSI",
                     "Mod_Type", "TF_Type", "RF_LO", "IF_LO", "TG_LO", "Init_Ctrl_Num",
                     "CH_Ctrl_Num", "MXL_Ctrl_Num", "TunerRegs_Num", "current_mode"):
            setattr(self, name, 0)
        self.Init_Ctrl = [TunerControl() for _ in range(INITCTRL_NUM)]
        self.CH_Ctrl = [TunerControl() for _ in range(CHCTRL_NUM)]
        self.MXL_Ctrl = [TunerControl() for _ in range(MXLCTRL_NUM)]
        self.TunerRegs = [TunerReg() for _ in range(TUNER_REGS_NUM)]

    @staticmethod
    def sleep_ms(ms: int) -> None:
        time.sleep(ms / 1000)

    # ------------------------------------------------ fonctions MaxLinear à pointeurs
    def MXL_ControlWrite_Group(self, controlNum, value, controlGroup):
        tables = {1: (self.Init_Ctrl, self.Init_Ctrl_Num), 2: (self.CH_Ctrl, self.CH_Ctrl_Num)}
        if controlGroup not in tables:
            return 0
        ctrls, num = tables[controlGroup]
        for c in ctrls[:num]:
            if c.Ctrl_Num == controlNum:
                size = min(c.size, 25)
                if value < (1 << size):
                    for j in range(size):
                        b = (value >> j) & 1
                        c.val[j] = b
                        self.MXL_RegWriteBit(c.addr[j] & 0xFF, c.bit[j] & 0xFF, b)
                else:
                    return 0xFFFF  # -1 en u16
        return 0

    def MXL_RegWriteBit(self, address, bit, bitVal):
        for r in self.TunerRegs[:self.TunerRegs_Num]:
            if r.Reg_Num == address:
                if bitVal:
                    r.Reg_Val |= (1 << bit)
                else:
                    r.Reg_Val &= ~(1 << bit) & 0xFF
                break

    def MXL_RegRead(self, RegNum) -> int | None:
        for r in self.TunerRegs[:104]:
            if r.Reg_Num == RegNum:
                return r.Reg_Val & 0xFF
        return None

    def MXL_ControlRead(self, controlNum) -> int | None:
        for ctrls, num in ((self.Init_Ctrl, self.Init_Ctrl_Num), (self.CH_Ctrl, self.CH_Ctrl_Num)):
            for c in ctrls[:num]:
                if c.Ctrl_Num == controlNum:
                    return sum(c.val[k] << k for k in range(c.size))
        return None

    def _table(self, regs):
        return [(r, self.MXL_RegRead(r)) for r in regs]

    def MXL_GetInitRegister(self):
        self.MXL_BlockInit()
        return self._table(INIT_REGS)

    def MXL_GetCHRegister(self):
        return self._table(CH_REGS)

    def MXL_GetCHRegister_ZeroIF(self):
        return self._table(CH_REGS_ZEROIF)

    # ------------------------------------------------ E/S (glue Linux)
    def writereg(self, reg, val, latch):
        data = bytes([reg & 0xFF, val & 0xFF] + ([MXL5005S_LATCH_BYTE] if latch else []))
        self.i2c_write(self.config.i2c_address, data)

    def writeregs(self, table):
        for reg, val in table[:-1]:
            self.writereg(reg, val, 0)
        reg, val = table[-1]
        self.writereg(reg, val, 1)

    def reset(self):
        # Linux : en cas d'échec, simple avertissement « mxl5005s I2C reset failed »
        # (le tuner ne semble pas acquitter ce reset) ; on continue de la même façon.
        try:
            self.i2c_write(self.config.i2c_address, bytes([0xFF, 0x00]))
        except Exception as e:  # noqa: BLE001
            self.log(f"mxl5005s: reset I2C non acquitté ({e}) — ignoré comme sous Linux")

    def AssignTunerMode(self, mod_type, bandwidth):
        c = self.config
        self.InitTunerControls()
        self.MXL5005_TunerConfig(c.mod_mode, c.if_mode, bandwidth, c.if_freq, c.xtal_freq,
                                 c.agc_mode, c.top, c.output_load, c.clock_out, c.div_out,
                                 c.cap_select, c.rssi_enable, mod_type, c.tracking_filter)

    def reconfigure(self, mod_type, bandwidth):
        self.log(f"mxl5005s: reconfigure type={mod_type} bw={bandwidth}")
        self.reset()
        self.writeregs([(MASTER_CONTROL_ADDR, MASTER[MC_SYNTH_RESET] | self.config.AgcMasterByte)])
        self.AssignTunerMode(mod_type, bandwidth)
        self.writeregs(self.MXL_GetInitRegister())

    def init(self):
        self.current_mode = MXL_QAM
        self.reconfigure(MXL_QAM, MXL5005S_BANDWIDTH_6MHZ)

    def set_params(self, frequency_hz: int, bandwidth_hz: int = 8_000_000):
        if bandwidth_hz not in (6_000_000, 7_000_000, 8_000_000):
            raise ValueError("bande passante DVB-T : 6, 7 ou 8 MHz")
        if MXL_DVBT != self.current_mode or bandwidth_hz != self.Chan_Bandwidth:
            self.current_mode = MXL_DVBT
            self.reconfigure(MXL_DVBT, bandwidth_hz)
        self.SetRfFreqHz(frequency_hz)

    def SetRfFreqHz(self, freq):
        agc = self.config.AgcMasterByte
        # étape 0
        self.writeregs([(MASTER_CONTROL_ADDR, MASTER[MC_SYNTH_RESET] | agc)])
        # étape 1
        self.MXL_TuneRF(freq)
        if_divval = self.MXL_ControlRead(IF_DIVVAL)
        self.MXL_ControlWrite(SEQ_FSM_PULSE, 0)
        self.MXL_ControlWrite(SEQ_EXTPOWERUP, 1)
        self.MXL_ControlWrite(IF_DIVVAL, 8)
        self.writeregs(self.MXL_GetCHRegister() + [(MASTER_CONTROL_ADDR, MASTER[MC_LOAD_START] | agc)])
        time.sleep(0.150)
        # étape 2
        self.MXL_ControlWrite(SEQ_FSM_PULSE, 1)
        self.MXL_ControlWrite(IF_DIVVAL, if_divval)
        self.writeregs(self.MXL_GetCHRegister_ZeroIF() + [(MASTER_CONTROL_ADDR, MASTER[MC_LOAD_START] | agc)])
        time.sleep(0.100)

    def get_if_frequency(self) -> int:
        return self.IF_OUT
