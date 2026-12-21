"""Outil en ligne de commande A850.

  python tv.py init                          # firmware + init démod/tuner, sans réglage
  python tv.py scan [--from 21 --to 48]      # balayage des canaux UHF
  python tv.py scan --site mans              # seulement les multiplex de l'émetteur
  python tv.py tune c26 [--seconds 0]        # mesure continue sur un canal (0 = sans fin)
  python tv.py point [--site mans]           # pointage : tourne sur les multiplex en boucle
  python tv.py record c26 -o r1.ts [--seconds 30]   # enregistre le flux TS brut du multiplex
  python tv.py record c26 -o - | mpv -              # lecture directe (stdout)
  python tv.py channels [--site mans]        # liste des chaînes -> channels.json
  python tv.py watch "France 2"              # regarde une chaîne (lecteur auto)
  python tv.py watch "France 2" -o f2.ts     # enregistre une seule chaîne

Fréquence : en MHz (586) ou en canal (c35). Ctrl+C pour arrêter.
"""
from __future__ import annotations

import argparse
import json
import shutil
import subprocess
import sys
import time
from pathlib import Path

from a850 import A850

# Émetteurs connus : canal -> multiplex
SITES = {
    "mans": ("Le Mans-Mayet", {26: "R1", 27: "R2", 35: "R7", 36: "R6", 46: "R4"}),
}


def ch2mhz(ch: int) -> float:
    """Canal UHF bande IV/V (Europe, 8 MHz) -> fréquence centrale."""
    return 306 + 8 * ch


def parse_freq(s: str) -> int:
    s = s.lower()
    if s.startswith("c"):
        return int(ch2mhz(int(s[1:])) * 1e6)
    return int(float(s) * 1e6)


def bar(value: float | None, lo: float, hi: float, width: int = 20) -> str:
    if value is None:
        return "·" * width
    n = round((min(max(value, lo), hi) - lo) / (hi - lo) * width)
    return "█" * n + "·" * (width - n)


def fmt(st) -> str:
    lock = "LOCK" if st.has_lock else ("TPS " if st.has_signal else "--- ")
    p = f"{st.strength_dbm:6.1f} dBm" if st.strength_dbm is not None else "    ?    "
    agc = f"AGC {st.agc[0]:3d}/{st.agc[1]:3d}" if st.agc else ""
    cnr = f"C/N {st.cnr_db:4.1f} dB" if st.cnr_db is not None else "C/N   -    "
    ber = f"BER {st.ber:.1e}" if st.ber is not None else "BER    -   "
    ucb = f"UCB {st.ucb:4d} Σ{st.ucb_total}" if st.ucb is not None else ""
    return f"{lock} {p} {bar(st.strength_dbm, -95, -40, 12)}  {agc}  {cnr} {bar(st.cnr_db, 0, 30, 10)}  {ber}  {ucb}"


def measure(dev: A850, ch: int, wait_lock: float, a_cnr_wait: float = 5.0) -> object:
    """Règle le canal, attend le verrouillage (max wait_lock s) et renvoie la mesure."""
    dev.tune(int(ch2mhz(ch) * 1e6), 8_000_000)
    t_end = time.time() + wait_lock
    st = dev.status()
    while time.time() < t_end and not st.has_lock:
        time.sleep(0.2)
        st = dev.status()
    if st.has_signal:
        # le démod fait sa 1re mesure C/N ~4 s après le réglage : on l'attend
        t_end = time.time() + a_cnr_wait
        while time.time() < t_end and (st.cnr_db is None or (st.has_lock and st.ber is None)):
            time.sleep(0.25)
            st = dev.status()
    return st


def channels(a) -> tuple[list[int], dict[int, str]]:
    if getattr(a, "site", None):
        name, mux = SITES[a.site]
        print(f"Émetteur {name} : " + ", ".join(f"C{c} ({m})" for c, m in mux.items()))
        return sorted(mux), mux
    return list(range(a.ch_from, a.ch_to + 1)), {}


def cmd_scan(dev: A850, a) -> None:
    chs, mux = channels(a)
    found = []
    for ch in chs:
        st = measure(dev, ch, a.dwell)
        print(f"C{ch:2d} {ch2mhz(ch):5.0f} MHz {mux.get(ch, ''):3} {fmt(st)}", flush=True)
        if st.has_signal:
            found.append((ch, st))
    print("\nMultiplex détectés :")
    for ch, st in found:
        t = st.tps or {}
        print(f"  C{ch} ({ch2mhz(ch):.0f} MHz) {mux.get(ch, '')} {t.get('modulation')} {t.get('mode')} "
              f"GI {t.get('garde')} FEC {t.get('fec_hp')}  {'verrouillé' if st.has_lock else 'TPS seul'}")
    if not found:
        print("  aucun")


def cmd_tune(dev: A850, a) -> None:
    dev.tune(parse_freq(a.freq), a.bw * 1_000_000)
    t_end = time.time() + a.seconds if a.seconds > 0 else float("inf")
    shown_tps = False
    while time.time() < t_end:
        st = dev.status()
        if st.has_lock and not shown_tps and st.tps:
            print("TPS :", ", ".join(f"{k} {v}" for k, v in st.tps.items()))
            shown_tps = True
        print(time.strftime("%H:%M:%S"), fmt(st), flush=True)
        time.sleep(a.interval)


def cmd_point(dev: A850, a) -> None:
    """Boucle sur les multiplex de l'émetteur ; affiche un tableau par tour + le meilleur."""
    chs, mux = channels(a)
    tour = 0
    while True:
        tour += 1
        print(f"\n— tour {tour} — {time.strftime('%H:%M:%S')}")
        locked = 0
        for ch in chs:
            st = measure(dev, ch, a.dwell)
            locked += st.has_lock
            print(f"C{ch:2d} {mux.get(ch, ''):3} {fmt(st)}", flush=True)
        print(f"=> {locked}/{len(chs)} multiplex verrouillés")


def log(*x) -> None:
    print(*x, file=sys.stderr, flush=True)


def wait_lock(dev: A850, freq_hz: int, bw_hz: int = 8_000_000, timeout: float = 4.0) -> bool:
    dev.tune(freq_hz, bw_hz)
    t_end = time.time() + timeout
    while time.time() < t_end:
        if dev.status().has_lock:
            return True
        time.sleep(0.2)
    return False


def ts_chunks(reader, stop: float):
    """Blocs TS alignés (le 1er bloc après stream(True) contient des paquets périmés)."""
    pending, synced = b"", False
    while time.time() < stop:
        chunk = reader.get()
        if chunk is None:
            return
        if not chunk:
            log("flux TS : rien reçu depuis 1 s")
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


# --------------------------------------------------------------------------- chaînes
CHANNELS_FILE = Path(__file__).with_name("channels.json")


def cmd_channels(dev: A850, a) -> None:
    """Liste les chaînes de chaque multiplex verrouillé et les mémorise (channels.json)."""
    from mpegts import Mux, SERVICE_TYPES
    chs, mux_names = channels(a)
    found = []
    for ch in chs:
        if not wait_lock(dev, int(ch2mhz(ch) * 1e6), timeout=a.dwell):
            print(f"C{ch:2d} : pas de verrouillage")
            continue
        m = Mux()
        with dev.ts_stream() as r:
            for chunk in ts_chunks(r, time.time() + 8):
                m.feed(chunk)
                if m.complete():
                    break
        print(f"C{ch:2d} ({ch2mhz(ch):.0f} MHz) {mux_names.get(ch, '')}"
              f"{'' if m.complete() else '  (tables incomplètes)'}")
        for sv in m.services():
            print(f"   {sv.sid:6d}  {sv.name:28} {SERVICE_TYPES.get(sv.type, hex(sv.type)):10} "
                  + ", ".join(st.describe() for st in sv.streams))
            found.append({"name": sv.name, "sid": sv.sid, "channel": ch, "type": sv.type,
                          "provider": sv.provider, "mux": mux_names.get(ch, "")})
    if found:
        CHANNELS_FILE.write_text(json.dumps(found, ensure_ascii=False, indent=1))
        print(f"\n{len(found)} services mémorisés dans {CHANNELS_FILE.name}")


def find_channel(name: str) -> dict:
    if not CHANNELS_FILE.exists():
        raise SystemExit("channels.json absent : lancer d'abord « tv.py channels »")
    lst = json.loads(CHANNELS_FILE.read_text())
    key = name.casefold()
    exact = [c for c in lst if c["name"].casefold() == key]
    part = exact or [c for c in lst if key in c["name"].casefold()]
    if len(part) != 1:
        noms = ", ".join(c["name"] for c in (part or lst))
        raise SystemExit(f"« {name} » : {'ambigu' if part else 'inconnu'}. Chaînes : {noms}")
    return part[0]


PLAYERS = [  # lecteur, commande (lit le TS sur l'entrée standard)
    ("mpv", ["mpv", "--really-quiet", "--cache=yes", "--force-seekable=no", "-"]),
    ("vlc", ["vlc", "--quiet", "-"]),
    ("ffplay", ["ffplay", "-loglevel", "error", "-"]),
    # flags 0x613 = défaut sans sous-titres (la piste DVB-sub bloque playbin), désentrelacement gardé (1080i)
    ("gst-play-1.0", ["gst-play-1.0", "--quiet", "--flags", "0x613", "fd://0"]),
]


def open_player(choice: str | None):
    for name, cmd in PLAYERS:
        if (choice in (None, "auto") or choice == name) and shutil.which(cmd[0]):
            log(f"lecteur : {name}")
            return subprocess.Popen(cmd, stdin=subprocess.PIPE)
    raise SystemExit("aucun lecteur trouvé (mpv, vlc, ffplay ou gst-play-1.0) ; "
                     "sinon : tv.py watch ... -o - | <lecteur> -")


def cmd_watch(dev: A850, a) -> None:
    """Une chaîne : flux filtré (ses PID seulement) vers un lecteur, un fichier ou stdout."""
    from mpegts import ServiceFilter
    if a.target.lower().startswith("c") and a.target[1:].isdigit():
        if a.service is None:
            raise SystemExit("avec un canal, préciser --service SID (voir « tv.py channels »)")
        ch, sid, name = int(a.target[1:]), a.service, f"service {a.service}"
    else:
        c = find_channel(a.target)
        ch, sid, name = c["channel"], c["sid"], c["name"]
    log(f"{name} : C{ch} ({ch2mhz(ch):.0f} MHz), service {sid}")
    if not wait_lock(dev, int(ch2mhz(ch) * 1e6)):
        raise SystemExit("pas de verrouillage")
    player = out = None
    if a.output == "-":
        out = sys.__stdout__.buffer
    elif a.output:
        out = open(a.output, "wb")
    else:
        player = open_player(a.player)
        out = player.stdin
    filt = ServiceFilter(sid)
    total, t0, t_last = 0, time.time(), 0.0
    stop = t0 + a.seconds if a.seconds > 0 else float("inf")
    try:
        with dev.ts_stream() as r:
            for chunk in ts_chunks(r, stop):
                data = filt.feed(chunk)
                if data:
                    out.write(data)
                    total += len(data)
                if player and player.poll() is not None:
                    break
                now = time.time()
                if now - t_last >= 5:
                    t_last = now
                    log(f"{total / 1e6:7.1f} Mo  {total * 8 / (now - t0) / 1e6:5.2f} Mbit/s  "
                        f"pertes USB {r.lost}  erreurs {r.errors}")
    except BrokenPipeError:
        pass
    finally:
        try:
            out.flush()
            if out is not sys.__stdout__.buffer:
                out.close()
        except (BrokenPipeError, OSError):
            pass
        if player:
            try:
                player.wait(timeout=5)
            except subprocess.TimeoutExpired:
                player.terminate()
        log(f"{total / 1e6:.1f} Mo transmis")


def cmd_record(dev: A850, a) -> None:
    """Flux TS complet du multiplex (tous les services) vers un fichier ou stdout."""
    if not wait_lock(dev, parse_freq(a.freq), a.bw * 1_000_000):
        raise SystemExit("pas de verrouillage : rien à enregistrer")
    out = sys.__stdout__.buffer if a.output == "-" else open(a.output, "wb")
    total, t0, t_last = 0, time.time(), 0.0
    stop = t0 + a.seconds if a.seconds > 0 else float("inf")
    try:
        with dev.ts_stream() as r:
            for chunk in ts_chunks(r, stop):
                out.write(chunk)
                total += len(chunk)
                now = time.time()
                if now - t_last >= 2:
                    t_last = now
                    log(f"{total / 1e6:8.1f} Mo  {total * 8 / (now - t0) / 1e6:5.2f} Mbit/s"
                        f"  pertes USB {r.lost}  erreurs {r.errors}")
    except BrokenPipeError:
        pass  # le lecteur a été fermé
    finally:
        try:
            out.flush()
        except BrokenPipeError:
            pass
        if out is not sys.__stdout__.buffer:
            out.close()
        log(f"{total / 1e6:.1f} Mo écrits")


def main() -> int:
    p = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    sub = p.add_subparsers(dest="cmd", required=True)
    sub.add_parser("init")
    for name in ("scan", "point", "channels"):
        s = sub.add_parser(name)
        s.add_argument("--site", choices=SITES, default="mans" if name in ("point", "channels") else None)
        s.add_argument("--from", dest="ch_from", type=int, default=21)
        s.add_argument("--to", dest="ch_to", type=int, default=48)
        s.add_argument("--dwell", type=float, default=1.5 if name != "channels" else 4.0,
                       help="attente max du verrouillage (s)")
    t = sub.add_parser("tune")
    t.add_argument("freq", help="MHz (ex. 586) ou canal (ex. c35)")
    t.add_argument("--bw", type=int, default=8)
    t.add_argument("--seconds", type=float, default=0, help="durée (0 = sans fin)")
    t.add_argument("--interval", type=float, default=1.0, help="affichage (mesures rafraîchies toutes les 2 s)")
    r = sub.add_parser("record")
    r.add_argument("freq", help="MHz (ex. 514) ou canal (ex. c26)")
    r.add_argument("-o", "--output", required=True, help="fichier .ts, ou - pour stdout")
    r.add_argument("--bw", type=int, default=8)
    r.add_argument("--seconds", type=float, default=0, help="durée (0 = sans fin)")
    w = sub.add_parser("watch")
    w.add_argument("target", help="nom de chaîne (« France 2 ») ou canal (c26) avec --service")
    w.add_argument("--service", type=int, help="numéro de service (sid)")
    w.add_argument("-o", "--output", help="fichier .ts, ou - pour stdout (sinon : lecteur)")
    w.add_argument("--player", help="mpv, vlc, ffplay, gst-play-1.0 (défaut : le premier trouvé)")
    w.add_argument("--seconds", type=float, default=0, help="durée (0 = sans fin)")
    a = p.parse_args()
    if getattr(a, "output", None) == "-":
        sys.stdout = sys.stderr   # les messages ne doivent pas polluer le flux TS

    dev = A850()
    try:
        dev.open()
        {"scan": cmd_scan, "tune": cmd_tune, "point": cmd_point, "record": cmd_record,
         "channels": cmd_channels, "watch": cmd_watch}.get(a.cmd, lambda *_: None)(dev, a)
    except KeyboardInterrupt:
        print("\narrêt", file=sys.stderr)
    finally:
        dev.close()
    return 0


if __name__ == "__main__":
    sys.exit(main())
