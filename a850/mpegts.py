"""MPEG-TS minimal : tables PSI/SI (PAT, PMT, SDT) et filtre d'un service.

Volontairement en Python pur et sans dépendance (à porter tel quel en Kotlin).

    mux = Mux()
    mux.feed(bloc)                    # blocs de paquets de 188 o, alignés
    mux.complete()                    # PAT + toutes les PMT + SDT reçues
    mux.services()                    # [Service(sid, nom, fournisseur, type, pids...)]

    f = ServiceFilter(sid=257)
    sortie = f.feed(bloc)             # seulement les PID du service + PAT réécrite
"""
from __future__ import annotations

from dataclasses import dataclass, field

TS = 188
PID_PAT, PID_NIT, PID_SDT, PID_EIT = 0x0000, 0x0010, 0x0011, 0x0012

STREAM_TYPES = {
    0x01: "MPEG-1 vidéo", 0x02: "MPEG-2 vidéo", 0x03: "MPEG-1 audio", 0x04: "MPEG-2 audio",
    0x06: "privé", 0x0F: "AAC", 0x11: "AAC-LATM", 0x1B: "H.264", 0x24: "HEVC",
}
SERVICE_TYPES = {0x01: "TV", 0x02: "radio", 0x0C: "données", 0x16: "TV SD (H.264)",
                 0x19: "TV HD", 0x1F: "TV HEVC"}
TV_TYPES = {0x01, 0x11, 0x16, 0x19, 0x1F}


# ---------------------------------------------------------------------- CRC-32/MPEG-2
def _crc_table():
    t = []
    for i in range(256):
        c = i << 24
        for _ in range(8):
            c = ((c << 1) ^ 0x04C11DB7) if c & 0x80000000 else (c << 1)
        t.append(c & 0xFFFFFFFF)
    return t


_CRC = _crc_table()


def crc32_mpeg(data: bytes) -> int:
    c = 0xFFFFFFFF
    for b in data:
        c = ((c << 8) & 0xFFFFFFFF) ^ _CRC[(c >> 24) ^ b]
    return c


# ---------------------------------------------------------------------- paquets
def packets(buf: bytes):
    """(pid, pusi, cc, charge utile) pour chaque paquet synchronisé et sans erreur."""
    for o in range(0, len(buf) - TS + 1, TS):
        if buf[o] != 0x47 or buf[o + 1] & 0x80:        # désynchro ou TEI
            continue
        pid = (buf[o + 1] & 0x1F) << 8 | buf[o + 2]
        afc = (buf[o + 3] >> 4) & 3
        if not afc & 1:
            continue
        p = o + 4 + (1 + buf[o + 4] if afc & 2 else 0)
        if p >= o + TS:
            continue
        yield pid, bool(buf[o + 1] & 0x40), buf[o + 3] & 0x0F, buf[p:o + TS]


class SectionAssembler:
    """Réassemble les sections PSI/SI d'un ensemble de PID (CRC vérifié)."""

    def __init__(self):
        self._buf: dict[int, bytearray | None] = {}

    def feed(self, pid: int, pusi: bool, payload: bytes) -> list[bytes]:
        out: list[bytes] = []
        if pusi:
            ptr = payload[0]
            cur = self._buf.get(pid)
            if cur is not None:
                cur += payload[1:1 + ptr]
                out += self._drain(pid)
            self._buf[pid] = bytearray(payload[1 + ptr:])
        else:
            cur = self._buf.get(pid)
            if cur is None:
                return out
            cur += payload
        out += self._drain(pid)
        return out

    def _drain(self, pid: int) -> list[bytes]:
        b, out = self._buf[pid], []
        while b is not None and len(b) >= 3:
            if b[0] == 0xFF:            # bourrage : fin des sections de ce paquet
                self._buf[pid] = None
                break
            n = ((b[1] & 0x0F) << 8 | b[2]) + 3
            if len(b) < n:
                break
            sec = bytes(b[:n])
            del b[:n]
            if not (sec[1] & 0x80) or crc32_mpeg(sec) == 0:   # syntaxe courte : pas de CRC
                out.append(sec)
        return out


def _descriptors(b: bytes):
    i = 0
    while i + 2 <= len(b):
        yield b[i], b[i + 2:i + 2 + b[i + 1]]
        i += 2 + b[i + 1]


_ISO8859 = {0x01: 5, 0x02: 6, 0x03: 7, 0x04: 8, 0x05: 9, 0x06: 10, 0x07: 11, 0x09: 13,
            0x0A: 14, 0x0B: 15}
# ISO 6937 (jeu par défaut DVB) : diacritique AVANT la lettre -> forme composée
_6937 = {0xC1: "\u0300", 0xC2: "\u0301", 0xC3: "\u0302", 0xC4: "\u0303", 0xC5: "\u0304",
         0xC6: "\u0306", 0xC7: "\u0307", 0xC8: "\u0308", 0xCA: "\u030A", 0xCB: "\u0327",
         0xCD: "\u030B", 0xCE: "\u0328", 0xCF: "\u030C"}


def _dvb_text(b: bytes) -> str:
    """Chaîne DVB (EN 300 468 annexe A) -> str."""
    import unicodedata
    if not b:
        return ""
    enc = None
    if b[0] in _ISO8859:
        enc, b = f"iso8859-{_ISO8859[b[0]]}", b[1:]
    elif b[0] == 0x10 and len(b) >= 3:
        enc, b = f"iso8859-{b[2]}", b[3:]
    elif b[0] == 0x15:
        enc, b = "utf-8", b[1:]
    elif b[0] < 0x20:
        b = b[1:]
    b = bytes(c for c in b if c not in (0x86, 0x87))          # emphase on/off
    if enc:
        txt = b.decode(enc, "replace")
    else:
        out, i = [], 0
        while i < len(b):
            c = b[i]
            if c in _6937 and i + 1 < len(b):
                out.append(chr(b[i + 1]) + _6937[c]); i += 2; continue
            out.append(chr(c)); i += 1
        txt = unicodedata.normalize("NFC", "".join(out))
    return txt.replace("\x8a", "\n").strip()


def _mjd_utc(b: bytes):
    """5 octets MJD + BCD hhmmss -> datetime UTC (None si non défini)."""
    import datetime as dt
    if b == b"\xff" * 5:
        return None
    mjd = b[0] << 8 | b[1]
    h, m, sec = (_bcd(x) for x in b[2:5])
    return (dt.datetime(1858, 11, 17, tzinfo=dt.timezone.utc)
            + dt.timedelta(days=mjd, hours=h, minutes=m, seconds=sec))


def _bcd(x: int) -> int:
    return (x >> 4) * 10 + (x & 0x0F)


# ---------------------------------------------------------------------- tables
@dataclass
class Stream:
    type: int
    pid: int
    lang: str = ""
    kind: str = ""          # "vidéo", "audio", "sous-titres", "télétexte", ""

    def describe(self) -> str:
        t = STREAM_TYPES.get(self.type, f"0x{self.type:02x}")
        k = self.kind if self.type == 0x06 and self.kind else t
        return f"{k}{' ' + self.lang if self.lang else ''}"


GENRES = {1: "Film / fiction", 2: "Information", 3: "Divertissement", 4: "Sport",
          5: "Jeunesse", 6: "Musique", 7: "Arts / culture", 8: "Société / politique",
          9: "Éducation / science", 10: "Loisirs", 11: "Spécial"}


@dataclass
class Event:
    event_id: int
    start: object            # datetime UTC
    duration: int            # s
    title: str = ""
    text: str = ""
    genre: int | None = None
    running: int = 0         # 4 = en cours

    @property
    def end(self):
        import datetime as dt
        return self.start + dt.timedelta(seconds=self.duration) if self.start else None

    def to_json(self) -> dict:
        return {"id": self.event_id, "start": self.start.timestamp() if self.start else None,
                "duration": self.duration, "title": self.title, "text": self.text,
                "genre": GENRES.get(self.genre) if self.genre else None}


@dataclass
class Service:
    sid: int
    name: str = "?"
    provider: str = ""
    type: int = 0
    pmt_pid: int | None = None
    pcr_pid: int | None = None
    streams: list[Stream] = field(default_factory=list)
    lcn: int | None = None   # numéro logique (NIT, 1 = TF1, 2 = France 2...)

    @property
    def is_tv(self) -> bool:
        return self.type in TV_TYPES

    @property
    def pids(self) -> set[int]:
        s = {st.pid for st in self.streams}
        if self.pmt_pid is not None:
            s.add(self.pmt_pid)
        if self.pcr_pid is not None and self.pcr_pid != 0x1FFF:
            s.add(self.pcr_pid)
        return s


class Mux:
    """Tables d'un multiplex, alimentées par blocs de paquets."""

    def __init__(self):
        self.asm = SectionAssembler()
        self.tsid: int | None = None
        self.pat: dict[int, int] = {}          # sid -> PID de la PMT
        self.svc: dict[int, Service] = {}
        self.sdt_seen = False
        self.pmt_version: dict[int, int] = {}
        self.lcn: dict[int, int] = {}                       # sid -> numéro (tous multiplex)
        self.events: dict[int, dict[int, Event]] = {}       # sid -> event_id -> Event
        self.pf: dict[int, list[int | None]] = {}           # sid -> [id en cours, id suivant]
        self.eit = True

    def feed(self, buf: bytes) -> None:
        pmt_pids = {p: s for s, p in self.pat.items()}
        for pid, pusi, _cc, pl in packets(buf):
            if pid in (PID_PAT, PID_SDT, PID_NIT) or pid in pmt_pids or (self.eit and pid == PID_EIT):
                for sec in self.asm.feed(pid, pusi, pl):
                    self._section(pid, sec)
                    pmt_pids = {p: s for s, p in self.pat.items()}

    def _svc(self, sid: int) -> Service:
        return self.svc.setdefault(sid, Service(sid))

    def _section(self, pid: int, s: bytes) -> None:
        tid = s[0]
        if pid == PID_PAT and tid == 0x00:
            self.tsid = s[3] << 8 | s[4]
            for i in range(8, len(s) - 4, 4):
                sid, ppid = s[i] << 8 | s[i + 1], (s[i + 2] & 0x1F) << 8 | s[i + 3]
                if sid:
                    self.pat[sid] = ppid
                    self._svc(sid).pmt_pid = ppid
        elif tid == 0x02:
            sid = s[3] << 8 | s[4]
            if self.pat.get(sid) != pid:
                return
            sv = self._svc(sid)
            self.pmt_version[sid] = (s[5] >> 1) & 0x1F
            sv.pcr_pid = (s[8] & 0x1F) << 8 | s[9]
            pil = (s[10] & 0x0F) << 8 | s[11]
            i, sv.streams = 12 + pil, []
            while i + 5 <= len(s) - 4:
                st = Stream(s[i], (s[i + 1] & 0x1F) << 8 | s[i + 2])
                il = (s[i + 3] & 0x0F) << 8 | s[i + 4]
                for tag, d in _descriptors(s[i + 5:i + 5 + il]):
                    if tag == 0x0A and len(d) >= 3:
                        st.lang = d[:3].decode("latin-1")
                    elif tag in (0x6A, 0x7A, 0x7C):
                        st.kind = {0x6A: "AC-3", 0x7A: "E-AC-3", 0x7C: "AAC"}[tag]
                    elif tag == 0x59:
                        st.kind, st.lang = "sous-titres", d[:3].decode("latin-1") if len(d) >= 3 else ""
                    elif tag == 0x56:
                        st.kind = "télétexte"
                sv.streams.append(st)
                i += 5 + il
        elif pid == PID_SDT and tid == 0x42:                 # SDT du multiplex courant
            i = 11
            while i + 5 <= len(s) - 4:
                sid = s[i] << 8 | s[i + 1]
                dl = (s[i + 3] & 0x0F) << 8 | s[i + 4]
                for tag, d in _descriptors(s[i + 5:i + 5 + dl]):
                    if tag == 0x48 and len(d) >= 3:
                        sv = self._svc(sid)
                        sv.type = d[0]
                        pl = d[1]
                        sv.provider = _dvb_text(d[2:2 + pl])
                        nl = d[2 + pl]
                        sv.name = _dvb_text(d[3 + pl:3 + pl + nl])
                i += 5 + dl
            self.sdt_seen = True
        elif pid == PID_NIT and tid in (0x40, 0x41):
            ndl = (s[8] & 0x0F) << 8 | s[9]
            i = 10 + ndl
            tsl = (s[i] & 0x0F) << 8 | s[i + 1]
            i, end = i + 2, min(i + 2 + tsl, len(s) - 4)
            while i + 6 <= end:
                tdl = (s[i + 4] & 0x0F) << 8 | s[i + 5]
                for tag, d in _descriptors(s[i + 6:i + 6 + tdl]):
                    if tag == 0x83:                          # logical_channel (EICTA)
                        for k in range(0, len(d) - 3, 4):
                            sid, v = d[k] << 8 | d[k + 1], d[k + 2] << 8 | d[k + 3]
                            if v & 0x8000:                   # visible
                                self.lcn[sid] = v & 0x03FF
                i += 6 + tdl
            for sid, n in self.lcn.items():
                if sid in self.svc:
                    self.svc[sid].lcn = n
        elif pid == PID_EIT and 0x4E <= tid <= 0x6F:
            sid, secno = s[3] << 8 | s[4], s[6]
            i = 14
            while i + 12 <= len(s) - 4:
                eid = s[i] << 8 | s[i + 1]
                start = _mjd_utc(s[i + 2:i + 7])
                dur = _bcd(s[i + 7]) * 3600 + _bcd(s[i + 8]) * 60 + _bcd(s[i + 9])
                running = s[i + 10] >> 5
                dl = (s[i + 10] & 0x0F) << 8 | s[i + 11]
                ev = self.events.setdefault(sid, {}).get(eid) or Event(eid, start, dur)
                ev.start, ev.duration, ev.running = start, dur, running
                for tag, d in _descriptors(s[i + 12:i + 12 + dl]):
                    if tag == 0x4D and len(d) >= 5:          # short_event
                        nl = d[3]
                        ev.title = _dvb_text(d[4:4 + nl])
                        tl = d[4 + nl] if 4 + nl < len(d) else 0
                        ev.text = _dvb_text(d[5 + nl:5 + nl + tl])
                    elif tag == 0x54 and d:                  # content (genre)
                        ev.genre = d[0] >> 4
                self.events[sid][eid] = ev
                if tid in (0x4E, 0x4F) and secno in (0, 1):
                    self.pf.setdefault(sid, [None, None])[secno] = eid
                i += 12 + dl
            if tid in (0x4E, 0x4F) and secno in (0, 1) and i == 14:   # section vide
                self.pf.setdefault(sid, [None, None])[secno] = None

    def complete(self) -> bool:
        return bool(self.pat) and self.sdt_seen and all(
            self.svc.get(sid) and self.svc[sid].pcr_pid is not None for sid in self.pat)

    def now_next(self, sid: int) -> tuple[Event | None, Event | None]:
        ev, pf = self.events.get(sid, {}), self.pf.get(sid, [None, None])
        return ev.get(pf[0]) if pf[0] is not None else None, ev.get(pf[1]) if pf[1] is not None else None

    def services(self) -> list[Service]:
        return [self.svc[s] for s in sorted(self.pat) if s in self.svc]


# ---------------------------------------------------------------------- filtre
class ServiceFilter:
    """Ne garde qu'un service : ses PID (PMT, PCR, composantes) + une PAT réécrite.

    Avant la réception de sa PMT, rien d'autre que la PAT ne sort. Les PID sont
    remis à jour si la PMT change (nouvelle version)."""

    def __init__(self, sid: int):
        self.sid = sid
        self.mux = Mux()
        self._pat_cc = 0
        self._pat_pkt: bytes | None = None
        self.allowed: set[int] = set()

    def _make_pat(self, tsid: int, pmt_pid: int) -> bytes:
        body = bytes([0x00, 0xB0, 13, tsid >> 8, tsid & 0xFF, 0xC1, 0, 0,
                      self.sid >> 8, self.sid & 0xFF, 0xE0 | pmt_pid >> 8, pmt_pid & 0xFF])
        sec = body + crc32_mpeg(body).to_bytes(4, "big")
        return bytes([0x47, 0x40, 0x00, 0x10]) + b"\x00" + sec + b"\xff" * (TS - 5 - len(sec))

    def feed(self, buf: bytes) -> bytes:
        self.mux.feed(buf)
        sv = self.mux.svc.get(self.sid)
        if sv and sv.pmt_pid is not None and self.mux.tsid is not None:
            if self._pat_pkt is None:
                self._pat_pkt = self._make_pat(self.mux.tsid, sv.pmt_pid)
            self.allowed = sv.pids if sv.streams else {sv.pmt_pid}
        out = bytearray()
        for o in range(0, len(buf) - TS + 1, TS):
            if buf[o] != 0x47:
                continue
            pid = (buf[o + 1] & 0x1F) << 8 | buf[o + 2]
            if pid == PID_PAT:
                if self._pat_pkt is not None:
                    p = bytearray(self._pat_pkt)
                    p[3] = 0x10 | self._pat_cc
                    self._pat_cc = (self._pat_cc + 1) & 0x0F
                    out += p
            elif pid in self.allowed:
                out += buf[o:o + TS]
        return bytes(out)
