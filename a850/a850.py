"""Assemblage A850 = bridge AF9015 + démodulateur AF9013 + tuner MxL5003S.

Reproduit la séquence du pilote Linux :
  firmware -> af9015_init -> af9013 probe -> fe init (démod puis tuner)
  -> set_frontend (tuner.set_params puis démod) -> streaming_ctrl.
"""
from __future__ import annotations

import contextlib
import tempfile
import time
from pathlib import Path

from af9013 import AF9013
from af9015 import AF9015, EP_TS_IN, READ_MEMORY, WRITE_MEMORY
from load_fw import ensure_warm
from mxl5005s import MXL5005S


class A850:
    def __init__(self, log=print, verbose: bool = False):
        self.log = log
        self.debug = log if verbose else (lambda *a: None)
        self.b: AF9015 = ensure_warm()
        self.demod = AF9013(self.b, clk=28_000_000, if_frequency=4_570_000, spec_inv=False, log=log)
        self.tuner = MXL5005S(self.demod.tuner_i2c_write, log=self.debug)
        self.streaming = False
        self._last_tune = -1e9
        self._lock_at: float | None = None      # 1er verrouillage vu depuis le dernier réglage

    # registres du bridge (regmap af9015 : i2c_addr 0, sans mbox)
    def breg(self, reg: int) -> int:
        return self.b.ctrl_msg(READ_MEMORY, 0, reg, data_len=1)[0]

    def bwrite(self, reg: int, data: bytes) -> None:
        self.b.ctrl_msg(WRITE_MEMORY, 0, reg, data=data)

    def bupdate(self, reg: int, mask: int, val: int) -> None:
        o = self.breg(reg)
        n = (o & ~mask) | (val & mask)
        if n != o:
            self.bwrite(reg, bytes([n]))

    def open(self) -> None:
        t0 = time.perf_counter()
        self.bwrite(0x98E9, b"\xff")                 # af9015_init (RC canary)
        # NB : ne jamais LIRE le MxL5005 en I2C « nu » : il bloque alors le bus
        # jusqu'à une coupure d'alimentation. Linux ne fait que des écritures.
        ver = self.demod.probe()
        self.log(f"Firmware AF9015 {ver}")
        self.demod.init()
        self._guard_retune()                         # tuner.init() = écritures I2C tuner
        self.tuner.init()
        self.log("Tuner MxL5005 initialisé")
        self.log(f"Init démod + tuner en {time.perf_counter() - t0:.2f} s")

    # Délai minimal entre deux réglages. Les écritures I2C du tuner arrivant juste après
    # le reset FSM / le verrouillage du réglage précédent figent le démod (plus aucun
    # verrouillage jusqu'au débranchement) : « AF9015 firmware does not like if it gets
    # interrupted by I2C adapter request on some critical phases » (af9015.c). Constaté
    # le 21/12/2026 : retune ~5 ms après le verrou -> mort en 1 à 15 réglages ; Linux
    # (dvbv5-scan, >= 3 s par canal) : 60/60.
    MIN_RETUNE_S = 2.0

    # Horodatage partagé entre processus (horloge monotone système) : un `tv.py tune`
    # lancé juste après un `scan` respecte aussi le délai.
    _STAMP = Path(tempfile.gettempdir()) / "a850_last_tune"

    def _guard_retune(self) -> None:
        last = self._last_tune
        try:
            last = max(last, float(self._STAMP.read_text()))
        except (OSError, ValueError):
            pass
        wait = last + self.MIN_RETUNE_S - time.monotonic()
        if wait > 0:
            self.debug(f"attente {wait:.1f} s avant réglage")
            time.sleep(wait)

    def _mark_tune(self) -> None:
        self._last_tune = time.monotonic()
        try:
            self._STAMP.write_text(f"{self._last_tune}")
        except OSError:
            pass

    # Même cause, vue le 21/12/2026 (interface, balayage) : un canal qui verrouille
    # TARD (juste à l'expiration de l'attente) puis un réglage immédiat sur le canal
    # suivant -> démod figé, même reset 0xAEFF non acquitté. La garde ci-dessus compte
    # depuis le réglage, pas depuis le verrouillage : on vérifie donc le verrou avant de
    # reprogrammer le tuner, et on laisse MIN_AFTER_LOCK_S après tout verrou constaté.
    MIN_AFTER_LOCK_S = 2.0

    def _guard_late_lock(self) -> None:
        if self._last_tune < 0:
            return
        if self._lock_at is None:
            for i in range(3):                       # verrou arrivé depuis la dernière lecture ?
                if self.demod.rreg(0xD507) & 0x40:
                    self._lock_at = time.monotonic()
                    break
                if i < 2:
                    time.sleep(0.15)
        if self._lock_at is not None:
            wait = self._lock_at + self.MIN_AFTER_LOCK_S - time.monotonic()
            if wait > 0:
                self.debug(f"verrou récent : attente {wait:.1f} s avant réglage")
                time.sleep(wait)

    def tune(self, freq_hz: int, bandwidth_hz: int = 8_000_000) -> None:
        self._guard_retune()
        self._guard_late_lock()
        t0 = time.perf_counter()
        self.tuner.set_params(freq_hz, bandwidth_hz)
        self.demod.set_frontend(bandwidth_hz, self.tuner.get_if_frequency())
        self._mark_tune()
        self._lock_at = None
        self.debug(f"Réglé sur {freq_hz / 1e6:.3f} MHz / {bandwidth_hz // 1_000_000} MHz "
                 f"en {time.perf_counter() - t0:.2f} s")

    def stream(self, on: bool) -> None:
        """af9015_streaming_ctrl pour l'adaptateur 0 (EP 0x84), USB 2.0."""
        if on and not self.streaming:
            utmp1 = 87 * 188 // 4
            self.bwrite(0xDD88, bytes([utmp1 & 0xFF, utmp1 >> 8]))
            self.bwrite(0xDD0C, bytes([512 // 4]))
            self.bupdate(0xD50B, 0x01, 0x00)
            self.bupdate(0xD520, 0x10, 0x00)
            self.bupdate(0xDD13, 0x20, 0x00)
            self.bupdate(0xDD11, 0x20, 0x20)
            self.bupdate(0xD507, 0x04, 0x00)
        elif not on and self.streaming:
            self.bupdate(0xD507, 0x04, 0x04)
            self.bupdate(0xDD11, 0x20, 0x00)
            self.bupdate(0xDD13, 0x20, 0x20)
        self.streaming = on

    @contextlib.contextmanager
    def ts_stream(self, n_transfers: int = 16):
        """Flux TS sans perte : active le flux puis lit en asynchrone (usb_stream).

        Ordre imposé : stream(True) AVANT de soumettre les transferts (sinon l'EP en
        reset les rejette en boucle), arrêt du lecteur AVANT stream(False).
            with dev.ts_stream() as r:
                while ...: bloc = r.get()   # bytes ; b"" si rien depuis 1 s
        """
        from usb_stream import AsyncBulkReader
        self.stream(True)
        reader = AsyncBulkReader(self.b.dev, EP_TS_IN, n_transfers=n_transfers)
        try:
            yield reader.start()
        finally:
            reader.stop()
            self.stream(False)

    def read_ts(self, size: int = 87 * 188, timeout_ms: int = 1000) -> bytes:
        """Lecture synchrone : perd ~1 % des blocs à plein débit, préférer ts_stream()."""
        return bytes(self.b.dev.read(EP_TS_IN, size, timeout_ms))

    def status(self):
        st = self.demod.read_status()
        if st.has_lock and self._lock_at is None:
            self._lock_at = time.monotonic()
        return st

    def close(self) -> None:
        # Pas de demod.sleep() ici (Linux le fait) : inutile en espace utilisateur, cf. af9013.py.
        try:
            self.stream(False)
        finally:
            self.b.close()
