#!/usr/bin/env python3
"""Résumé texte de ce que a850/mpegts.py extrait d'une capture TS, pour vérifier le port Kotlin.

  python3 tools/golden_mpegts.py capture.ts > capture.ts.golden

MpegTsTest.kt (propriété -Dtnt.captures=<dossier>) refait le même résumé et compare.
Les captures ne sont pas versionnées (contenu diffusé) : le test est sauté sans elles.
"""
import hashlib
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "a850"))
import mpegts  # noqa: E402

CHUNK = 188 * 348


def esc(s: str) -> str:
    return s.replace("\\", "\\\\").replace("\n", "\\n")


def summary(path: str) -> list[str]:
    data = Path(path).read_bytes()
    mux = mpegts.Mux()
    for o in range(0, len(data), CHUNK):
        mux.feed(data[o:o + CHUNK])
    out = [f"tsid {mux.tsid} complete {mux.complete()}"]
    for sv in mux.services():
        out.append(f"svc {sv.sid} {esc(sv.name)}|{esc(sv.provider)} type={sv.type} pmt={sv.pmt_pid} "
                   f"pcr={sv.pcr_pid} lcn={sv.lcn} tv={sv.is_tv} pids={sorted(sv.pids)}")
        for st in sv.streams:
            out.append(f"  st {st.pid} {st.type} {esc(st.describe())}")
    out.append("lcn " + " ".join(f"{k}={v}" for k, v in sorted(mux.lcn.items())))
    for sid in sorted(mux.events):
        for eid in sorted(mux.events[sid]):
            e = mux.events[sid][eid]
            start = int(e.start.timestamp()) if e.start else None
            out.append(f"ev {sid} {eid} {start} {e.duration} {e.genre} {e.running} "
                       f"{esc(e.title)}|{esc(e.text)}")
    for sid in sorted(mux.pf):
        n, x = mux.now_next(sid)
        out.append(f"pf {sid} {n.event_id if n else None} {x.event_id if x else None}")
    for sv in mux.services()[:2]:
        f, h = mpegts.ServiceFilter(sv.sid), hashlib.sha256()
        for o in range(0, len(data), CHUNK):
            h.update(f.feed(data[o:o + CHUNK]))
        out.append(f"filter {sv.sid} {h.hexdigest()} allowed={sorted(f.allowed)}")
    return out


if __name__ == "__main__":
    print("\n".join(summary(sys.argv[1])))
