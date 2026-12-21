"""Charge le firmware AF9015 si la clé est à froid, puis affiche la version."""
import sys
import time
from pathlib import Path

from af9015 import AF9015

import os

# Firmware chargé à froid. A850_FW=4.95.0.0 ou 5.24.0.0 pour choisir une version
# (sous-dossiers de firmware/, source : palosaari.fi) ; sinon firmware/dvb-usb-af9015.fw.
_FW_DIR = Path(__file__).with_name("firmware")
FW = (_FW_DIR / os.environ["A850_FW"] / "dvb-usb-af9015.fw") if os.environ.get("A850_FW") \
    else _FW_DIR / "dvb-usb-af9015.fw"


def ensure_warm() -> AF9015:
    af = AF9015()
    if af.is_warm():
        print("Déjà à chaud.")
        return af
    fw = FW.read_bytes()
    print(f"À froid -> chargement de {FW.name} ({len(fw)} o, somme {sum(fw) & 0xFFFF:#06x})")
    t0 = time.perf_counter()
    af.download_firmware(fw)
    print(f"Envoyé + BOOT en {time.perf_counter() - t0:.2f} s")
    # Le firmware démarre ; la clé peut se ré-énumérer.
    for _ in range(30):
        time.sleep(0.2)
        try:
            af.close()
            af = AF9015()
            if af.is_warm():
                return af
        except Exception:  # noqa: BLE001
            pass
    raise RuntimeError("La clé n'est pas passée à chaud")


if __name__ == "__main__":
    af = ensure_warm()
    print(f"GET_CONFIG = {af.get_config():#04x} (0x02 = chaud)")
    v = af.read_regs(0x5103, 4)
    print(f"Version firmware (0x5103) : {'.'.join(map(str, v))}")
    sys.exit(0)
