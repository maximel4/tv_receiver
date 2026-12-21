"""Données et utilitaires communs à tv.py (ligne de commande) et server.py (interface).

Émetteurs, canaux UHF, C/N requis, fichier des chaînes, alignement du flux TS,
recherche des lecteurs vidéo (Linux et Windows).
"""
from __future__ import annotations

import json
import os
import shutil
import time
from pathlib import Path

HERE = Path(__file__).parent
CHANNELS_FILE = HERE / "channels.json"
EPG_FILE = HERE / "epg.json"

# Émetteurs connus : canal -> multiplex
SITES = {
    "mans": {"name": "Le Mans-Mayet", "mux": {26: "R1", 27: "R2", 35: "R7", 36: "R6", 46: "R4"}},
}

# C/N minimal (dB) pour une réception quasi sans erreur, canal de Rice
# (ETSI EN 300 744, tableau A.1) : (modulation, FEC) -> dB
CN_REQUIRED = {
    ("QPSK", "1/2"): 3.6, ("QPSK", "2/3"): 5.7, ("QPSK", "3/4"): 6.8, ("QPSK", "5/6"): 8.0, ("QPSK", "7/8"): 8.7,
    ("16-QAM", "1/2"): 9.6, ("16-QAM", "2/3"): 11.6, ("16-QAM", "3/4"): 13.0, ("16-QAM", "5/6"): 14.4,
    ("16-QAM", "7/8"): 15.0, ("64-QAM", "1/2"): 14.7, ("64-QAM", "2/3"): 17.1, ("64-QAM", "3/4"): 18.6,
    ("64-QAM", "5/6"): 20.0, ("64-QAM", "7/8"): 21.0,
}

# Types de service gardés dans la liste des chaînes (TV SD/HD, radio)
KEEP_TYPES = (0x01, 0x02, 0x11, 0x16, 0x19, 0x1F)


def ch2mhz(ch: int) -> int:
    """Canal UHF bande IV/V (Europe, 8 MHz) -> fréquence centrale en MHz."""
    return 306 + 8 * ch


def ch2hz(ch: int) -> int:
    return ch2mhz(ch) * 1_000_000


# --------------------------------------------------------------------------- chaînes
def service_entry(sv, ch: int) -> dict:
    """Entrée de channels.json pour un mpegts.Service."""
    return {"name": sv.name, "sid": sv.sid, "channel": ch, "type": sv.type,
            "provider": sv.provider, "lcn": sv.lcn, "radio": sv.type == 0x02,
            "streams": [st.describe() for st in sv.streams]}


def load_channels() -> list[dict]:
    try:
        return json.loads(CHANNELS_FILE.read_text(encoding="utf-8"))
    except (OSError, ValueError):
        return []


def merge_channels(old: list[dict], found: dict[int, list[dict]], lcn: dict[int, int]) -> list[dict]:
    """Remplace les chaînes des multiplex trouvés, garde les autres, applique les numéros (NIT)."""
    out = [c for c in old if c["channel"] not in found] + [c for v in found.values() for c in v]
    for c in out:
        if c["sid"] in lcn:
            c["lcn"] = lcn[c["sid"]]
    return sorted(out, key=lambda c: (c.get("lcn") or 999, c["name"]))


def save_channels(channels: list[dict]) -> None:
    CHANNELS_FILE.write_text(json.dumps(channels, ensure_ascii=False, indent=1), encoding="utf-8")


# --------------------------------------------------------------------------- flux TS
def aligned(reader, stop: float = float("inf"), on_idle=None):
    """Blocs TS alignés sur 0x47, lus dans un AsyncBulkReader jusqu'à `stop` (time.time()).

    Le 1er bloc après stream(True) contient des paquets périmés de la FIFO : on cherche
    trois octets de synchro espacés de 188 dans tout le tampon.
    """
    pending, synced = b"", False
    while time.time() < stop:
        chunk = reader.get(timeout=0.5)
        if chunk is None:
            return
        if not chunk:
            if on_idle:
                on_idle()
            continue
        if not synced:
            pending += chunk
            i = next((k for k in range(len(pending) - 376)
                      if pending[k] == pending[k + 188] == pending[k + 376] == 0x47), None)
            if i is None:
                pending = pending[-376:]
                continue
            chunk, synced = pending[i:], True
            chunk = chunk[:len(chunk) // 188 * 188]
        yield chunk


# --------------------------------------------------------------------------- lecteurs
_WIN_DIRS = {   # emplacements habituels sous Windows (hors PATH)
    "vlc": [r"VideoLAN\VLC\vlc.exe"],
    "mpv": [r"mpv\mpv.exe"],
}


def find_exe(name: str) -> str | None:
    p = shutil.which(name)
    if p or os.name != "nt":
        return p
    for base in (os.environ.get("ProgramFiles"), os.environ.get("ProgramFiles(x86)"),
                 os.environ.get("LOCALAPPDATA") and os.path.join(os.environ["LOCALAPPDATA"], "Programs")):
        for rel in _WIN_DIRS.get(name, []):
            if base and os.path.isfile(os.path.join(base, rel)):
                return os.path.join(base, rel)
    return None
