"""Gestion de la clé pour l'interface : un seul fil la pilote (un seul tuner).

Trois activités, par ordre de priorité :
  1. flux   : un multiplex verrouillé, son TS diffusé à des abonnés (un par lecteur),
              statut relu toutes les 2 s, guide des programmes mis à jour au passage ;
  2. scan   : recherche des chaînes (tables PAT/PMT/SDT/NIT + guide) canal par canal ;
  3. surveillance : rotation sur les canaux choisis, mesures et historique.
Le flux préempte la surveillance, qui reprend quand le dernier lecteur se déconnecte.
"""
from __future__ import annotations

import collections
import json
import queue
import threading
import time
from pathlib import Path

from a850 import A850
from af9015 import EP_TS_IN
from mpegts import Mux
from usb_stream import AsyncBulkReader

HERE = Path(__file__).parent
CHANNELS_FILE = HERE / "channels.json"
EPG_FILE = HERE / "epg.json"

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


def ch2hz(ch: int) -> int:
    return (306 + 8 * ch) * 1_000_000


class DemodHung(Exception):
    """Plus aucune porteuse sur des canaux qui verrouillaient : seul un débranchement relance."""


class Subscriber:
    def __init__(self, sid: int, ch: int):
        self.sid, self.ch = sid, ch
        self.q: queue.Queue[bytes | None] = queue.Queue(maxsize=600)   # ~3 s de flux
        self.dropped = 0

    def push(self, b: bytes | None) -> None:
        try:
            self.q.put_nowait(b)
        except queue.Full:
            self.dropped += 1


class Receiver:
    def __init__(self, log=print):
        self.log = log
        self.lock = threading.RLock()
        self.dev: A850 | None = None
        self.error: str | None = None
        self.running = True
        # surveillance
        self.monitor_on = False
        self.monitor_channels: list[int] = sorted(SITES["mans"]["mux"])
        self.monitor_dwell = 6.0
        self.measures: dict[int, dict] = {}
        self.history: dict[int, collections.deque] = {}
        self.measuring: int | None = None
        # flux
        self.subs: set[Subscriber] = set()
        self.want_ch: int | None = None
        self.stream_ch: int | None = None
        self.stream_error: str | None = None
        self._reader: AsyncBulkReader | None = None
        self._bcast: threading.Thread | None = None
        self._no_sub_since: float | None = None
        self.stream_mux: Mux | None = None
        self.stream_rate = 0.0
        # scan
        self.scan_req: list[int] | None = None
        self.scan = {"running": False, "done": 0, "total": 0, "current": None, "log": []}
        # chaînes et guide
        self.channels: list[dict] = self._load(CHANNELS_FILE, [])
        self.epg: dict[str, dict] = self._load(EPG_FILE, {})   # sid -> {events:{id:ev}, pf:[id,id]}
        self.tuned_ch: int | None = None
        # détection du démod figé (cf. A850.MIN_AFTER_LOCK_S) et attente du rebranchement
        self.last_lock: dict[int, float] = {}
        self._dead = 0
        self._hung_addr: tuple | None = None
        self.thread = threading.Thread(target=self._run, name="receiver", daemon=True)

    # ================================================================== persistance
    @staticmethod
    def _load(p: Path, default):
        try:
            return json.loads(p.read_text())
        except (OSError, ValueError):
            return default

    def _save(self) -> None:
        CHANNELS_FILE.write_text(json.dumps(self.channels, ensure_ascii=False, indent=1))
        EPG_FILE.write_text(json.dumps(self.epg, ensure_ascii=False))

    def _merge_epg(self, mux: Mux) -> None:
        now = time.time()
        with self.lock:
            # la NIT de chaque multiplex donne les numéros de TOUTES les chaînes du réseau
            changed = False
            for c in self.channels:
                n = mux.lcn.get(c["sid"])
                if n is not None and c.get("lcn") != n:
                    c["lcn"], changed = n, True
            if changed:
                self.channels.sort(key=lambda c: (c.get("lcn") or 999, c["name"]))
            for sid, evs in mux.events.items():
                e = self.epg.setdefault(str(sid), {"events": {}, "pf": [None, None]})
                for ev in evs.values():
                    if ev.start and ev.start.timestamp() + ev.duration > now - 3600:
                        e["events"][str(ev.event_id)] = ev.to_json()
                if sid in mux.pf:
                    e["pf"] = mux.pf[sid]
                # ménage : événements finis depuis plus d'une heure
                e["events"] = {k: v for k, v in e["events"].items()
                               if v["start"] and v["start"] + v["duration"] > now - 3600}

    # ================================================================== API (fils HTTP)
    def start(self) -> None:
        self.thread.start()

    def set_monitor(self, channels: list[int] | None = None, dwell: float | None = None,
                    on: bool | None = None) -> None:
        with self.lock:
            if channels is not None:
                self.monitor_channels = sorted({int(c) for c in channels if 21 <= int(c) <= 69})
            if dwell is not None:
                self.monitor_dwell = max(3.0, min(30.0, float(dwell)))
            if on is not None:
                self.monitor_on = bool(on)

    def request_scan(self, channels: list[int]) -> None:
        with self.lock:
            self.scan_req = sorted(set(channels))

    def channel_for(self, sid: int) -> dict | None:
        return next((c for c in self.channels if c["sid"] == sid), None)

    def subscribe(self, sid: int) -> Subscriber:
        c = self.channel_for(sid)
        if c is None:
            raise KeyError(sid)
        s = Subscriber(sid, c["channel"])
        with self.lock:
            self.subs.add(s)
            self.want_ch = c["channel"]
            self._no_sub_since = None
            self.stream_error = None
        return s

    def unsubscribe(self, s: Subscriber) -> None:
        with self.lock:
            self.subs.discard(s)
            if not self.subs:
                self._no_sub_since = time.time()

    def stop_stream(self) -> None:
        with self.lock:
            for s in list(self.subs):
                s.push(None)
            self.subs.clear()
            self._no_sub_since = time.time() - 60

    def epg_for(self, sid: int) -> list[dict]:
        e = self.epg.get(str(sid), {})
        return sorted(e.get("events", {}).values(), key=lambda v: v["start"] or 0)

    def now_next(self, sid: int) -> tuple[dict | None, dict | None]:
        e = self.epg.get(str(sid))
        if not e:
            return None, None
        now = time.time()
        evs = sorted(e["events"].values(), key=lambda v: v["start"] or 0)
        cur = next((v for v in evs if v["start"] and v["start"] <= now < v["start"] + v["duration"]), None)
        nxt = next((v for v in evs if v["start"] and v["start"] > now), None)
        return cur, nxt

    def state(self) -> dict:
        with self.lock:
            return {
                "device": {"ok": self.dev is not None and self.error is None, "error": self.error,
                           "tuned": self.tuned_ch},
                "activity": ("flux" if self.stream_ch is not None else "scan" if self.scan["running"]
                             else "surveillance" if self.monitor_on and self.monitor_channels else "repos"),
                "monitor": {"on": self.monitor_on, "channels": self.monitor_channels,
                            "dwell": self.monitor_dwell, "measuring": self.measuring,
                            "measures": {str(k): v for k, v in self.measures.items()},
                            "history": {str(k): list(v) for k, v in self.history.items()}},
                "stream": {"ch": self.stream_ch, "want": self.want_ch, "error": self.stream_error,
                           "viewers": len(self.subs), "rate": self.stream_rate,
                           "sids": sorted({s.sid for s in self.subs})},
                "scan": dict(self.scan, log=self.scan["log"][-30:]),
                "sites": SITES,
            }

    # ================================================================== mesures
    def _measure(self, ch: int) -> dict:
        st = self.dev.status()
        tps = st.tps or {}
        req = CN_REQUIRED.get((tps.get("modulation"), tps.get("fec_hp")))
        m = {"ch": ch, "mhz": ch2hz(ch) / 1e6, "t": time.time(), "lock": st.has_lock,
             "signal": st.has_signal, "dbm": st.strength_dbm, "agc": st.agc, "cnr": st.cnr_db,
             "cn_required": req, "margin": (st.cnr_db - req) if (st.cnr_db is not None and req) else None,
             "ber": st.ber, "ucb_total": st.ucb_total, "tps": tps or None}
        with self.lock:
            prev = self.measures.get(ch, {})
            for k in ("cnr", "ber", "margin", "cn_required", "tps"):     # garde la dernière valeur connue
                if m[k] is None and m["signal"] and prev.get("t", 0) > m["t"] - 30:
                    m[k] = prev.get(k)
            self.measures[ch] = m
        return m

    def _record(self, m: dict) -> None:
        with self.lock:
            h = self.history.setdefault(m["ch"], collections.deque(maxlen=240))
            h.append([round(m["t"], 1), m["dbm"], m["cnr"], m["lock"], m["ber"]])

    def _tune(self, ch: int, timeout: float = 3.5, preemptible: bool = True) -> bool:
        self.log(f"réglage C{ch} (t={time.monotonic():.3f})")
        self.dev.tune(ch2hz(ch))
        self.tuned_ch = ch
        t_end = time.time() + timeout
        signal, dbm = False, None
        while time.time() < t_end:
            st = self.dev.status()
            signal |= st.has_signal
            dbm = st.strength_dbm if st.strength_dbm is not None else dbm
            if st.has_lock:
                self.last_lock[ch] = time.time()
                self._dead = 0
                return True
            if preemptible and self._preempted():
                return False
            time.sleep(0.2)
        # Aucune porteuse sur un canal qui verrouillait il y a peu : démod figé ?
        # (niveau correct exigé : une antenne débranchée n'est pas un démod figé)
        known = time.time() - self.last_lock.get(ch, 0) < 1800 or \
            any(c["channel"] == ch for c in self.channels)
        if not signal and known and dbm is not None and dbm > -75:
            self._dead += 1
            self.log(f"C{ch} : plus de porteuse ({self._dead}/3)")
            if self._dead >= 3:
                raise DemodHung()
        elif signal:
            self._dead = 0
        return False

    def _preempted(self) -> bool:
        return self.want_ch is not None and self.stream_ch != self.want_ch

    # ================================================================== fil principal
    def _open(self) -> bool:
        import usb.core
        d = usb.core.find(idVendor=0x07CA, idProduct=0x850A)
        if d is None:
            self.error = ("Clé A850 absente : la (re)brancher" if self._hung_addr is None else
                          "Démodulateur figé : clé débranchée, la rebrancher")
            if self._hung_addr is not None:
                self._hung_addr = ("débranchée",)
            return False
        addr = (d.bus, d.address)
        if self._hung_addr is not None and self._hung_addr == addr:
            return False                     # toujours la même énumération : pas rebranchée
        try:
            self.dev = A850(log=self.log)
            self.dev.open()
        except Exception as e:  # noqa: BLE001
            self.dev = None
            self.error = f"ouverture de la clé : {e}"
            self.log(self.error)
            return False
        self.error, self._hung_addr, self._dead, self.tuned_ch = None, None, 0, None
        self.log(f"clé ouverte (bus {addr[0]}, adresse {addr[1]})")
        return True

    def _drop_device(self, msg: str) -> None:
        self.log(msg)
        self.error = msg
        with self.lock:
            for s in list(self.subs):
                s.push(None)
            self.subs.clear()
            self.want_ch = None
        if self._reader:
            try:
                self._reader.stop()
            except Exception:  # noqa: BLE001
                pass
            self._reader = None
        self.stream_ch, self.measuring, self.stream_rate = None, None, 0.0
        if self.scan["running"]:
            self.scan["log"].append("interrompu : " + msg)
        try:
            self._hung_addr = (self.dev.b.dev.bus, self.dev.b.dev.address)
        except Exception:  # noqa: BLE001
            self._hung_addr = ("?",)
        self.dev = None

    def _run(self) -> None:
        import usb.core
        rr = 0
        while self.running:
            if self.dev is None:
                if not self._open():
                    time.sleep(2)
                    continue
            try:
                if self.want_ch is not None or self.stream_ch is not None:
                    self._stream_tick()
                elif self.scan_req is not None:
                    self._do_scan()
                elif self.monitor_on and self.monitor_channels:
                    chs = list(self.monitor_channels)
                    ch = chs[rr % len(chs)]
                    rr += 1
                    self._monitor_one(ch, single=len(chs) == 1)
                else:
                    self.measuring = None
                    time.sleep(0.2)
            except DemodHung:
                self._drop_device("Démodulateur figé (plus aucune porteuse) : "
                                  "débrancher puis rebrancher la clé")
            except usb.core.USBError as e:
                self._drop_device(f"Erreur USB ({e}) : débrancher puis rebrancher la clé")
            except Exception as e:  # noqa: BLE001
                self.log(f"erreur : {e!r}")
                time.sleep(1)

    # ------------------------------------------------------------------ surveillance
    def _monitor_one(self, ch: int, single: bool) -> None:
        self.measuring = ch
        prev = self.measures.get(ch)
        stale = prev is not None and not prev["signal"] and \
            time.time() - max((h[0] for h in self.history.get(ch, []) if h[3]), default=0) > 10
        if not (single and self.tuned_ch == ch) or stale:
            self._tune(ch)
        t_end = time.time() + (2.0 if single else self.monitor_dwell)
        m = None
        while time.time() < t_end and not self._preempted() and self.scan_req is None:
            m = self._measure(ch)
            if not m["signal"] and not single and time.time() > t_end - self.monitor_dwell + 3.5:
                break                                    # rien ici : inutile d'attendre
            time.sleep(0.5)
        if m:
            self._record(m)

    # ------------------------------------------------------------------ scan
    def _do_scan(self) -> None:
        with self.lock:
            chs, self.scan_req = self.scan_req, None
            self.scan.update(running=True, done=0, total=len(chs), current=None, log=[])
        found: dict[int, list[dict]] = {}
        try:
            for ch in chs:
                if self.want_ch is not None:
                    self.scan["log"].append("interrompu (lecture demandée)")
                    break
                self.scan["current"] = ch
                ok = self._tune(ch, timeout=5.0)
                m = self._measure(ch)
                self._record(m)
                if not ok:
                    self.scan["log"].append(f"C{ch} : rien" + (" (porteuse seule)" if m["signal"] else ""))
                else:
                    mux = self._grab_tables(ch, seconds=10)
                    svcs = []
                    for sv in mux.services():
                        if sv.type in (0x01, 0x02, 0x11, 0x16, 0x19, 0x1F):
                            svcs.append({"name": sv.name, "sid": sv.sid, "channel": ch, "type": sv.type,
                                         "provider": sv.provider, "lcn": sv.lcn,
                                         "radio": sv.type == 0x02,
                                         "streams": [st.describe() for st in sv.streams]})
                    found[ch] = svcs
                    self._merge_epg(mux)
                    self.scan["log"].append(f"C{ch} : {len(svcs)} chaînes — "
                                            + ", ".join(s["name"] for s in svcs))
                self.scan["done"] += 1
            if found:
                with self.lock:
                    keep = [c for c in self.channels if c["channel"] not in found]
                    self.channels = sorted(keep + [s for v in found.values() for s in v],
                                           key=lambda c: (c.get("lcn") or 999, c["name"]))
                    self._save()
        finally:
            self.scan.update(running=False, current=None)

    def _grab_tables(self, ch: int, seconds: float) -> Mux:
        mux = Mux()
        self.dev.stream(True)
        r = AsyncBulkReader(self.dev.b.dev, EP_TS_IN).start()
        try:
            t_end = time.time() + seconds
            for chunk in _aligned(r, t_end):
                mux.feed(chunk)
                if mux.complete() and all(s.sid in mux.pf for s in mux.services()) \
                        and len(mux.lcn) and time.time() > t_end - seconds + 2:
                    break
        finally:
            r.stop()
            self.dev.stream(False)
        return mux

    # ------------------------------------------------------------------ flux
    def _stream_tick(self) -> None:
        with self.lock:
            want = self.want_ch
            idle = not self.subs and self._no_sub_since is not None \
                and time.time() - self._no_sub_since > 4
        if idle or want is None:
            self._stream_close()
            with self.lock:
                if not self.subs:
                    self.want_ch = None
            return
        if self.stream_ch != want:
            self._stream_close(keep=want)
            self.measuring = want
            if not self._tune(want, timeout=6.0, preemptible=False):
                with self.lock:
                    self.stream_error = f"C{want} : pas de verrouillage"
                    for s in list(self.subs):
                        s.push(None)
                    self.subs.clear()
                    self.want_ch = None
                return
            self.stream_mux = Mux()
            self.dev.stream(True)
            self._reader = AsyncBulkReader(self.dev.b.dev, EP_TS_IN).start()
            self.stream_ch = want
            self._bcast = threading.Thread(target=self._broadcast, args=(self._reader, want),
                                           name="ts-bcast", daemon=True)
            self._bcast.start()
            self.log(f"flux C{want}")
        m = self._measure(self.stream_ch)
        self._record(m)
        time.sleep(1.0)

    def _stream_close(self, keep: int | None = None) -> None:
        if self.stream_ch is None:
            return
        r, self._reader = self._reader, None
        if r:
            r.stop()
        self.dev.stream(False)
        if self._bcast:
            self._bcast.join(timeout=2)
        if self.stream_mux:
            self._merge_epg(self.stream_mux)
            self._save()
        with self.lock:
            # seuls les abonnés du multiplex qu'on quitte ; un abonné arrivé pendant la
            # fermeture pour un autre multiplex est servi au tour suivant
            for s in list(self.subs):
                if s.ch == self.stream_ch and s.ch != keep:
                    s.push(None)
                    self.subs.discard(s)
        self.log(f"fin du flux C{self.stream_ch}")
        self.stream_ch = None
        self.stream_rate = 0.0

    def _broadcast(self, reader: AsyncBulkReader, ch: int) -> None:
        last_epg = t0 = time.time()
        total = 0
        for chunk in _aligned(reader, float("inf")):
            if self.stream_ch not in (None, ch) or self._reader is not reader:
                break
            mux = self.stream_mux
            if mux is not None:
                mux.feed(chunk)
            total += len(chunk)
            with self.lock:
                subs = [s for s in self.subs if s.ch == ch]
            for s in subs:
                s.push(chunk)
            now = time.time()
            if now - last_epg > 10 and mux is not None:
                self._merge_epg(mux)
                self.stream_rate = total * 8 / (now - t0) / 1e6
                last_epg = now


def _aligned(reader: AsyncBulkReader, stop: float):
    """Blocs TS alignés sur 0x47 (le 1er bloc contient des paquets périmés)."""
    pending, synced = b"", False
    while time.time() < stop:
        chunk = reader.get(timeout=0.5)
        if chunk is None:
            return
        if not chunk:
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
