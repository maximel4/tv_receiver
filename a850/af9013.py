"""Démodulateur DVB-T AF9013 intégré à l'AF9015 (mode TS USB).

Port de drivers/media/dvb-frontends/af9013.c (Linux), limité à ce que fait
l'A850 : init, réglage (set_frontend), statut et mesures.
"""
from __future__ import annotations

import math
import time
import dataclasses
from dataclasses import dataclass

from af9013_tables import COEFF_LUT, DEMOD_INIT_TAB, TUNER_INIT_TAB_MXL5005
from af9015 import AF9015, I2C_DEMOD, READ_MEMORY, WRITE_MEMORY

GPIO_ON, GPIO_EN, GPIO_O = 1, 2, 4
GPIO_LO = GPIO_ON | GPIO_EN
GPIO_HI = GPIO_ON | GPIO_EN | GPIO_O
GPIO_TUNER_ON = GPIO_ON | GPIO_EN

TS_MODE_USB = 0

MODULATIONS = {0: "QPSK", 1: "16-QAM", 2: "64-QAM"}
MODES = {0: "2K", 1: "8K"}
GUARDS = {0: "1/32", 1: "1/16", 2: "1/8", 3: "1/4"}
CODE_RATES = {0: "1/2", 1: "2/3", 2: "3/4", 3: "5/6", 4: "7/8"}
HIERARCHY = {0: "aucune", 1: "α=1", 2: "α=2", 3: "α=4"}


@dataclass
class Stats:
    has_signal: bool = False      # TPS verrouillé (porteuse/viterbi)
    has_lock: bool = False        # MPEG2 verrouillé (flux exploitable)
    strength_dbm: float | None = None
    agc: tuple[int, int] | None = None   # (rf, if) brut
    cnr_db: float | None = None
    ber: float | None = None              # bits erronés / bits mesurés (après Viterbi)
    bit_errors: int | None = None
    bit_count: int | None = None
    ucb: int | None = None                # blocs RS non corrigés (paquets TS perdus) sur la fenêtre
    ucb_total: int = 0
    tps: dict | None = None
    tps_locked: bool = False              # TPS relus après le verrouillage complet


class AF9013:
    def __init__(self, bridge: AF9015, clk: int = 28_000_000, if_frequency: int = 4_570_000,
                 spec_inv: bool = False, log=None):
        self.b = bridge
        self.clk = clk
        self.if_frequency = if_frequency
        self.spec_inv = spec_inv
        self.ts_mode = TS_MODE_USB
        self.ts_output_pin = 0
        self.api_version = bytes([0x0, 0x1, 0x9, 0x0])
        self.gpio = [GPIO_HI, 0, 0, GPIO_TUNER_ON]
        self.log = log or (lambda *a: None)
        self.bandwidth_hz = 0
        self.first_tune = True
        self.strength_en = 0
        self.agc_limits = None
        self.ucb_total = 0
        self._cache = Stats()     # dernières valeurs lues (cf. read_status)
        self._last_read: dict[str, float] = {}
        self._tune_time = -1e9

    # ------------------------------------------------------------------ regmap
    # Comme Linux : i2c 0x1c + octet de commande (mbox), adresse sur 3 octets.
    def rregs(self, reg: int, n: int) -> bytes:
        if (reg & 0xFF00) != 0xAE00:
            cmd = ((n - 1) << 2) | 0b10
            return self.b.ctrl_msg(READ_MEMORY, I2C_DEMOD, reg, mbox=cmd, addr_len=3, data_len=n)
        return bytes(self.b.ctrl_msg(READ_MEMORY, I2C_DEMOD, reg + i, mbox=0b10, addr_len=3,
                                     data_len=1)[0] for i in range(n))

    def rreg(self, reg: int) -> int:
        return self.rregs(reg, 1)[0]

    def wregs(self, reg: int, data: bytes) -> None:
        if (reg & 0xFF00) != 0xAE00:
            for off in range(0, len(data), 18):   # message I2C <= 21 octets
                chunk = data[off:off + 18]
                cmd = ((len(chunk) - 1) << 2) | 0b11
                self.b.ctrl_msg(WRITE_MEMORY, I2C_DEMOD, reg + off, mbox=cmd, addr_len=3, data=chunk)
        else:
            for i, v in enumerate(data):
                self.b.ctrl_msg(WRITE_MEMORY, I2C_DEMOD, reg + i, mbox=0b11, addr_len=3, data=bytes([v]))

    def wreg(self, reg: int, val: int) -> None:
        self.wregs(reg, bytes([val & 0xFF]))

    def update_bits(self, reg: int, mask: int, val: int) -> None:
        orig = self.rreg(reg)
        new = (orig & ~mask) | (val & mask)
        if new != orig:
            self.wreg(reg, new)

    # ------------------------------------------------------------------ porte I2C vers le tuner
    def gate(self, on: bool) -> None:
        self.update_bits(0xD417, 0x08, 0x08 if on else 0x00)

    def tuner_i2c_write(self, addr7: int, data: bytes) -> None:
        """Écriture I2C brute via le bridge (cf. af9015_i2c_xfer), porte ouverte le temps du message."""
        from af9015 import WRITE_I2C
        n = len(data)
        if n == 1:
            reg, mbox, alen, payload = data[0], 0, 1, b""
        elif n == 2:
            reg, mbox, alen, payload = data[0] << 8 | data[1], 0, 2, b""
        else:
            reg, mbox, alen, payload = data[0] << 8 | data[1], data[2], 3, data[3:]
        self.gate(True)
        try:
            self.b.ctrl_msg(WRITE_I2C, addr7, reg, mbox=mbox, addr_len=alen, data=payload)
        finally:
            self.gate(False)

    # ------------------------------------------------------------------ probe / init
    def set_gpio(self, gpio: int, val: int) -> None:
        addr = 0xD735 if gpio in (0, 1) else 0xD736
        pos = 0 if gpio in (0, 2) else 4
        self.update_bits(addr, 0x0F << pos, val << pos)

    def probe(self) -> str:
        ver = ".".join(map(str, self.rregs(0x5103, 4)))
        for i, v in enumerate(self.gpio):
            self.set_gpio(i, v)
        return ver

    def sleep(self) -> None:
        """af9013_sleep : reset du cœur OFDM puis ADC coupé.

        Non utilisé. D'abord soupçonné de figer le démod, il était innocent (le pilote
        Linux l'appelle à chaque fermeture) : la vraie cause était le réglage trop
        proche d'un verrouillage (cf. A850.MIN_RETUNE_S). Sur un démod déjà figé, ce
        reset n'est pas acquitté et ne le relance pas. Gardé pour référence.
        """
        self.update_bits(0xD730, 0x01, 0x00)      # LED off
        self.update_bits(0xD417, 0x10, 0x10)      # enable reset
        self.wreg(0xAEFF, 0x01)                   # lance le reset
        t_end = time.time() + 1.0
        while not (self.rreg(0xD417) >> 1) & 1:   # attend la fin du reset
            if time.time() > t_end:
                self.log("AF9013 : reset non acquitté")
                break
            time.sleep(0.005)
        self.update_bits(0xD73A, 0x08, 0x08)      # ADC off

    def init(self) -> None:
        self.update_bits(0xD73A, 0x08, 0x00)      # ADC on
        self.update_bits(0xD417, 0x02, 0x00)      # clear reset
        self.update_bits(0xD417, 0x10, 0x00)      # disable reset
        self.wregs(0x9BF2, self.api_version)
        adc = {28_800_000: 0, 20_480_000: 1, 28_000_000: 2, 25_000_000: 3}[self.clk]
        self.update_bits(0x9BD2, 0x0F, adc)
        u = self.clk * 0x80000 // 1_000_000
        self.wregs(0xD180, bytes([u & 0xFF, (u >> 8) & 0xFF, (u >> 16) & 0xFF]))
        for reg, mask, val in DEMOD_INIT_TAB:
            self.update_bits(reg, mask, val)
        for reg, mask, val in TUNER_INIT_TAB_MXL5005:
            self.update_bits(reg, mask, val)
        pin = 1 << 3 if self.ts_output_pin == 7 else 0
        self.update_bits(0xD500, 0x0E, pin | self.ts_mode << 1)
        self.update_bits(0xD730, 0x01, 0x01)      # LED de verrouillage
        self.first_tune = True

    # ------------------------------------------------------------------ réglage
    def set_frontend(self, bandwidth_hz: int, if_frequency: int | None = None) -> None:
        """Partie démodulateur de af9013_set_frontend (le tuner est réglé avant par l'appelant).
        Paramètres de transmission en mode auto."""
        if bandwidth_hz != self.bandwidth_hz:
            self.wregs(0xAE00, COEFF_LUT[(self.clk, bandwidth_hz)])
        if bandwidth_hz != self.bandwidth_hz or self.first_tune:
            f_if = if_frequency or self.if_frequency
            sampling = f_if
            while sampling > self.clk // 2:
                sampling -= self.clk
            if sampling < 0:
                sampling, inv = -sampling, self.spec_inv
            else:
                inv = not self.spec_inv
            cw = (sampling * 0x800000 + self.clk // 2) // self.clk
            if inv:
                cw = 0x800000 - cw
            buf = [cw & 0xFF, (cw >> 8) & 0xFF, (cw >> 16) & 0x7F]
            cw2 = 0x800000 - cw
            buf += [cw2 & 0xFF, (cw2 >> 8) & 0xFF, (cw2 >> 16) & 0x7F]
            self.wregs(0xD140, bytes(buf[:3]))
            self.wregs(0x9BE7, bytes(buf))
        self.update_bits(0xD330, 0x08, 0x08)      # efface verrou TPS
        self.update_bits(0xD507, 0x40, 0x00)      # efface verrou MPEG2
        self.update_bits(0x9BFE, 0x01, 0x00)
        self.update_bits(0x9BC2, 0x01, 0x00)
        bw_bits = {6_000_000: 0, 7_000_000: 1, 8_000_000: 2}[bandwidth_hz]
        # tout en AUTO sauf la bande ; HP sélectionné
        self.wregs(0xD3C0, bytes([0x00, (1 << 4) | (bw_bits << 2), 0x00]))
        self.wreg(0xAEFD, 0x00)                   # mode auto
        self.wreg(0xFFFF, 0x00)                   # reset FSM
        self.bandwidth_hz = bandwidth_hz
        self.first_tune = False
        self.ucb_total = 0
        self._cache = Stats()
        self._last_read = {}
        self._tune_time = time.monotonic()

    # ------------------------------------------------------------------ mesures
    def read_tps(self) -> dict:
        b = self.rregs(0xD3C0, 3)
        return {
            "mode": MODES.get(b[0] & 3, "?"),
            "garde": GUARDS[(b[0] >> 2) & 3],
            "hiérarchie": HIERARCHY.get((b[0] >> 4) & 7, "?"),
            "modulation": MODULATIONS.get((b[1] >> 6) & 3, "?"),
            "bande": {0: "6 MHz", 1: "7 MHz", 2: "8 MHz"}.get((b[1] >> 2) & 3, "?"),
            "fec_hp": CODE_RATES.get(b[2] & 7, "?"),
            "fec_lp": CODE_RATES.get((b[2] >> 3) & 7, "?"),
        }

    # Cadences d'accès, reprises de af9013_read_status (Linux). Le démod intégré est
    # relié au bridge par un bus I2C interne que le firmware 8051 utilise aussi : trop
    # de trafic finit par le planter (plus aucun verrouillage jusqu'au débranchement,
    # constaté le 21/12/2026 avec ~15 lectures toutes les 0,2-0,5 s).
    STATUS_FAST_S = 4.0    # après un réglage : statut lu à chaque appel pendant 4 s
    STATUS_PERIOD_S = 2.0  # ensuite : statut, puissance, C/N, BER au plus toutes les 2 s

    def _due(self, key: str, period: float) -> bool:
        now = time.monotonic()
        if now - self._last_read.get(key, -1e9) >= period:
            self._last_read[key] = now
            return True
        return False

    def read_status(self) -> Stats:
        """Statut + mesures, avec cache : appelable à n'importe quelle cadence."""
        fast = time.monotonic() - self._tune_time < self.STATUS_FAST_S
        c = self._cache
        if fast or self._due("status", self.STATUS_PERIOD_S):
            if (self.rreg(0xD507) >> 6) & 1:
                c.has_signal = c.has_lock = True
            else:
                c.has_lock = False
                c.has_signal = bool((self.rreg(0xD330) >> 3) & 1)

        if self._due("strength", self.STATUS_PERIOD_S):
            # puissance estimée à partir de l'AGC et des bornes -50/-80 dBm du firmware
            if self.strength_en == 0:
                if self.rreg(0x9BEE) & 1:
                    self.agc_limits = tuple(self.rreg(r) for r in (0x9BBD, 0x9BD0, 0x9BE2, 0x9BE4))
                    self.strength_en = 1
                else:
                    self.strength_en = 2
            agc = self.rregs(0xD07C, 2)
            c.agc = (agc[0], agc[1])
            if self.strength_en == 1:
                rf50, rf80, if50, if80 = self.agc_limits
                g, g50, g80 = agc[0] + agc[1], rf50 + if50, rf80 + if80
                if g50 != g80:
                    c.strength_dbm = 30 * (g - g80) / (g50 - g80) - 80

        if not c.has_signal:
            c.cnr_db = c.tps = None
        else:
            # 0xD2E1 bit 3 = mesure C/N prête. LECTURE SEULE comme Linux (y écrire a
            # planté le démod). 1re mesure ~4 s après un réglage ; avant : valeur 0 ignorée.
            if self._due("cnr", self.STATUS_PERIOD_S) and (self.rreg(0xD2E1) >> 3) & 1:
                b = self.rregs(0xD2E3, 3)
                v = b[2] << 16 | b[1] << 8 | b[0]
                if v:
                    mod = (self.rreg(0xD3C1) >> 6) & 3
                    c.cnr_db = _cnr(v, mod)
            if c.tps is None or (c.has_lock and not c.tps_locked):
                c.tps = self.read_tps()        # une fois (relu une fois au verrouillage)
                c.tps_locked = c.has_lock

        c.ucb = None
        if not c.has_lock:
            c.ber = c.bit_errors = c.bit_count = None
        elif self._due("ber", self.STATUS_PERIOD_S) and (self.rreg(0xD391) >> 4) & 1:
            b = self.rregs(0xD385, 7)
            pkts = b[1] << 8 | b[0]
            c.bit_errors = b[4] << 16 | b[3] << 8 | b[2]
            c.bit_count = pkts * 204 * 8
            c.ucb = b[6] << 8 | b[5]
            if c.bit_count:
                c.ber = c.bit_errors / c.bit_count
            if pkts != 10000:
                self.wregs(0xD385, bytes([10000 & 0xFF, 10000 >> 8]))
            self.update_bits(0xD391, 0x20, 0x20)   # relance la fenêtre de mesure
            self.ucb_total += c.ucb
        c.ucb_total = self.ucb_total
        return dataclasses.replace(c)


def _cnr(v: int, mod: int) -> float | None:
    """Formules de af9013_read_status (CNR en dB)."""
    if mod == 0:
        v = min(max(v, 653799), 1689999)
        return 13 * math.log10(v / (1690000 - v)) + 2.6
    if mod == 1:
        v = min(max(v, 371105), 827999)
        return 6 * math.log10((v - 370000) / (828000 - v)) + 15.7
    if mod == 2:
        v = min(max(v, 193246), 424999)
        return 8 * math.log10((v - 193000) / (425000 - v)) + 23.8
    return None


def wait(seconds: float) -> None:
    time.sleep(seconds)
