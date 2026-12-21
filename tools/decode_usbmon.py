#!/usr/bin/env python3
"""Décode les commandes AF9015 d'une capture usbmon (texte) ou d'une trace A850_TRACE.

  python tools/decode_usbmon.py a850/reference/linux_usbmon.txt > linux.txt
  A850_TRACE=/tmp/py.trace python a850/tv.py scan --site mans
  python tools/decode_usbmon.py /tmp/py.trace > python.txt

Une ligne par commande : temps (ms depuis le début), écart avec la précédente,
opération, cible (démod 0x1c / tuner 0x63 / bridge), registre, données.
Options : --no-rc masque la scrutation télécommande (lecture 0x98d9),
          --summary agrège les opérations par réglage.
"""
from __future__ import annotations

import argparse
import re
import sys

CMDS = {0x10: "GET_CONFIG", 0x11: "FW_DL", 0x13: "BOOT", 0x20: "RD", 0x21: "WR",
        0x22: "I2C", 0x23: "COPY_FW", 0x26: "WRV", 0x27: "IR", 0x5A: "RECONNECT"}
NAMES = {0x1C: "demod", 0x63: "tuner", 0x50: "eeprom", 0x00: "bridge"}


def parse_usbmon(lines):
    """Rend (t_s, out_bytes, in_bytes|None) en appariant OUT (EP2) et réponse (EP1) par seq."""
    pending = []
    for ln in lines:
        f = ln.split()
        if len(f) < 4:
            continue
        t = int(f[1]) / 1e6
        kind, addr = f[2], f[3]
        if "=" not in f:
            continue
        data = bytes.fromhex("".join(f[f.index("=") + 1:]))
        if kind == "S" and addr.startswith("Bo"):
            pending.append([t, data, None])
        elif kind == "C" and addr.startswith("Bi") and data:
            for p in pending:
                if p[2] is None and p[1][1] == data[0]:
                    p[2] = data
                    break
    for t, o, i in pending:
        yield t, o, i


def parse_trace(lines):
    for ln in lines:
        m = re.match(r"([\d.]+) OUT ([0-9a-f]+)(?: IN ([0-9a-f]*))?", ln)
        if m:
            yield float(m[1]), bytes.fromhex(m[2]), bytes.fromhex(m[3]) if m[3] is not None else None


def describe(o: bytes, i: bytes | None) -> str:
    cmd, i2c, dirb = o[0], o[2] >> 1, o[2] & 1
    reg = o[3] << 8 | o[4]
    mbox, alen, dlen = o[5], o[6], o[7]
    name = CMDS.get(cmd, f"0x{cmd:02x}")
    tgt = NAMES.get(i2c, f"i2c{i2c:#04x}")
    payload = o[8:]
    if cmd == 0x22:   # I2C brut : l'adresse I2C porte les 1..3 premiers octets du message
        hdr = {0: [], 1: [reg & 0xFF], 2: [reg >> 8, reg & 0xFF]}.get(alen, [reg >> 8, reg & 0xFF, mbox])
        msg = bytes(hdr) + payload
        op = "I2C_RD" if dirb else "I2C_WR"
        res = f" -> {i[2:].hex()}" if dirb and i else ""
        return f"{op:6} {tgt:6} [{msg.hex(' ')}]{res}"
    if cmd in (0x20, 0x21, 0x26):
        if cmd == 0x20:
            val = i[2:2 + dlen].hex(" ") if i else "?"
            arrow = "->"
        else:
            val, arrow = payload.hex(" "), "<-"
        st = "" if (i is None or len(i) < 2 or i[1] == 0) else f" !statut {i[1]:#04x}"
        return f"{name:6} {tgt:6} {reg:#06x} m{mbox:02x} {arrow} {val}{st}"
    return f"{name:6} {o.hex(' ')}"


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("file")
    ap.add_argument("--no-rc", action="store_true")
    a = ap.parse_args()
    lines = open(a.file).read().splitlines()
    it = parse_trace(lines) if lines and re.match(r"[\d.]+ OUT", lines[0]) else parse_usbmon(lines)
    t0 = tprev = None
    for t, o, i in it:
        if a.no_rc and o[0] == 0x20 and (o[3] << 8 | o[4]) == 0x98D9:
            continue
        t0 = t if t0 is None else t0
        dt = 0 if tprev is None else (t - tprev) * 1000
        tprev = t
        print(f"{(t - t0) * 1000:10.1f} +{dt:7.1f}  {describe(o, i)}")


if __name__ == "__main__":
    sys.exit(main())
