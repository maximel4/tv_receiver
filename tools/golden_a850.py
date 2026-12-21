#!/usr/bin/env python3
"""Traces de référence du pilote Python, pour vérifier le port Kotlin octet par octet.

  python3 tools/golden_a850.py   ->  android/app/src/test/resources/golden/*.txt

Le pilote Python (validé sur la clé) tourne contre une FAUSSE clé déterministe : chaque
lecture renvoie des octets calculés à partir de la requête (même formule que FakeA850 dans
les tests Kotlin). Les paquets envoyés sont enregistrés ; le test JVM (GoldenTest.kt) rejoue
la même séquence avec le pilote Kotlin et exige les mêmes paquets.
"""
from __future__ import annotations

import sys
import tempfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT / "a850"))
OUT = ROOT / "android" / "app" / "src" / "test" / "resources" / "golden"


def fake_byte(addr: int, k: int, i2c_byte: int, mbox: int) -> int:
    """Octet k d'une lecture : déterministe, partagé avec FakeA850.kt."""
    return (addr * 7 + k * 13 + (i2c_byte >> 1) * 3 + mbox) & 0xFF


class FakeDev:
    """Remplace usb.core.Device pour AF9015 (write EP 0x02 / read EP 0x81)."""

    def __init__(self, log):
        self.log, self.pending = log, None

    def is_kernel_driver_active(self, _):
        return False

    def get_active_configuration(self):
        return object()

    def write(self, ep, data, timeout):
        pkt = bytes(data)
        cmd, seq, i2c, addr, mbox, alen, dlen = pkt[0], pkt[1], pkt[2], pkt[3] << 8 | pkt[4], pkt[5], pkt[6], pkt[7]
        if cmd == 0x11:                                    # DOWNLOAD_FIRMWARE : pas de réponse
            self.log.append(f"OUT {pkt.hex()}")
            return len(pkt)
        data_out = b""
        if cmd == 0x10:
            data_out = b"\x02"                             # GET_CONFIG : chaud
        elif cmd == 0x20 or (cmd == 0x22 and i2c & 1):     # lectures
            data_out = bytes(fake_byte(addr, k, i2c, mbox) for k in range(dlen))
        resp = bytes([seq, 0]) + data_out
        self.log.append(f"OUT {pkt.hex()} IN {resp.hex()}")
        self.pending = resp
        return len(pkt)

    def read(self, ep, size, timeout):
        r, self.pending = self.pending, None
        return r


def a850_sequence() -> list[str]:
    import a850 as a850mod
    from af9015 import AF9015
    log: list[str] = []
    a850mod.A850._STAMP = Path(tempfile.mkdtemp()) / "stamp"    # pas d'attente héritée d'un autre lancement

    def warm():
        af = AF9015(FakeDev(log))
        af.is_warm()
        return af

    a850mod.ensure_warm = warm
    d = a850mod.A850(log=lambda *a: None)
    steps = [
        ("open", d.open),
        ("tune 514000000 8000000", lambda: d.tune(514_000_000, 8_000_000)),
        ("status", d.status),
        ("stream on", lambda: d.stream(True)),
        ("stream off", lambda: d.stream(False)),
        ("tune 522000000 8000000", lambda: d.tune(522_000_000, 8_000_000)),
        ("status", d.status),
        ("tune 858000000 7000000", lambda: d.tune(858_000_000, 7_000_000)),
        ("status", d.status),
    ]
    for name, fn in steps:
        log.append(f"# {name}")
        fn()
    return log


def tuner_writes() -> list[str]:
    import mxl5005s
    log: list[str] = []
    mxl5005s.time.sleep = lambda s: None                  # pas d'attente réelle
    t = mxl5005s.MXL5005S(lambda addr, data: log.append(f"{addr:02x} {bytes(data).hex()}"))
    log.append("# init")
    t.init()
    for bw in (8_000_000, 7_000_000, 6_000_000):
        for ch in range(21, 70):
            f = (306 + 8 * ch) * 1_000_000
            log.append(f"# set_params {f} {bw}")
            t.set_params(f, bw)
            log.append(f"# if {t.get_if_frequency()}")
    return log


def main() -> int:
    import time
    real_sleep = time.sleep
    OUT.mkdir(parents=True, exist_ok=True)
    for name, fn in (("tuner_writes.txt", tuner_writes), ("a850_sequence.txt", a850_sequence)):
        lines = fn()
        (OUT / name).write_text("\n".join(lines) + "\n", encoding="utf-8")
        print(f"{name} : {len(lines)} lignes")
    time.sleep = real_sleep
    return 0


if __name__ == "__main__":
    sys.exit(main())
