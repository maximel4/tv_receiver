"""Interface web locale de l'A850 : mode Installateur + mode TV, flux pour VLC.

  python server.py [--port 8850] [--no-browser]
  -> http://127.0.0.1:8850/

Flux d'une chaîne : http://127.0.0.1:8850/stream/<sid>.ts (TS filtré, une chaîne)
Playlist de toutes les chaînes (zapping dans VLC) : http://127.0.0.1:8850/playlist.m3u
"""
from __future__ import annotations

import argparse
import json
import subprocess
import sys
import threading
import time
import webbrowser
from http import HTTPStatus
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from urllib.parse import urlparse

from mpegts import ServiceFilter
from receiver import Receiver
from tnt import SITES, find_exe

UI = Path(__file__).with_name("ui")

PLAYERS = {   # nom -> commande (URL ajoutée à la fin)
    "vlc": ["vlc", "--one-instance", "--no-playlist-enqueue", "--network-caching=1500"],
    "mpv": ["mpv", "--force-window=immediate", "--cache=yes"],
    "ffplay": ["ffplay", "-loglevel", "error"],
    # flags 0x613 = défaut sans sous-titres DVB (bloquent playbin), désentrelacement gardé
    "gst-play-1.0": ["gst-play-1.0", "--flags", "0x613"],
}


def available_players() -> dict[str, str]:
    """nom -> exécutable trouvé (PATH, ou Program Files sous Windows)."""
    found = {}
    for n, cmd in PLAYERS.items():
        exe = find_exe(cmd[0])
        if exe:
            found[n] = exe
    return found


class App:
    def __init__(self, port: int):
        self.port = port
        self.rx = Receiver(log=lambda *a: print(time.strftime("%H:%M:%S"), *a, flush=True))
        self.player: subprocess.Popen | None = None
        self.player_name: str | None = None
        self.plock = threading.Lock()

    def url(self, sid: int) -> str:
        return f"http://127.0.0.1:{self.port}/stream/{sid}.ts"

    def play(self, sid: int, name: str | None) -> str:
        players = available_players()
        if not players:
            raise RuntimeError("aucun lecteur installé (VLC : videolan.org, ou sudo apt install vlc)")
        name = name if name in players else next(iter(players))
        with self.plock:
            # VLC (--one-instance) remplace la lecture dans la fenêtre existante ;
            # les autres lecteurs : on ferme le précédent.
            if self.player and self.player.poll() is None and not (name == "vlc" == self.player_name):
                self.player.terminate()
            self.player = subprocess.Popen([players[name]] + PLAYERS[name][1:] + [self.url(sid)],
                                           stdin=subprocess.DEVNULL, stdout=subprocess.DEVNULL,
                                           stderr=subprocess.DEVNULL, start_new_session=True)
            self.player_name = name
        return name

    def stop_player(self) -> None:
        with self.plock:
            if self.player and self.player.poll() is None:
                self.player.terminate()
            self.player = None
        self.rx.stop_stream()

    def channels(self) -> list[dict]:
        out = []
        for c in self.rx.channels:
            cur, nxt = self.rx.now_next(c["sid"])
            out.append(dict(c, now=cur, next=nxt, url=self.url(c["sid"])))
        return out

    def playlist(self) -> str:
        lines = ["#EXTM3U"]
        for c in self.rx.channels:
            if c.get("radio"):
                continue
            n = c.get("lcn") or ""
            lines.append(f'#EXTINF:-1 tvg-chno="{n}" tvg-name="{c["name"]}",{n} {c["name"]}'.replace(",  ", ", "))
            lines.append(self.url(c["sid"]))
        return "\n".join(lines) + "\n"


def make_handler(app: App):
    class H(BaseHTTPRequestHandler):
        protocol_version = "HTTP/1.1"

        def log_message(self, fmt, *args):  # silencieux (sauf erreurs)
            pass

        # --------------------------------------------------------------- utilitaires
        def _send(self, code: int, body: bytes, ctype: str) -> None:
            self.send_response(code)
            self.send_header("Content-Type", ctype)
            self.send_header("Content-Length", str(len(body)))
            self.send_header("Cache-Control", "no-store")
            self.end_headers()
            self.wfile.write(body)

        def _json(self, obj, code: int = 200) -> None:
            self._send(code, json.dumps(obj, ensure_ascii=False).encode(), "application/json; charset=utf-8")

        def _body(self) -> dict:
            n = int(self.headers.get("Content-Length") or 0)
            return json.loads(self.rfile.read(n) or b"{}") if n else {}

        # --------------------------------------------------------------- GET
        def do_GET(self):
            path = urlparse(self.path).path
            if path in ("/", "/index.html"):
                return self._send(200, (UI / "index.html").read_bytes(), "text/html; charset=utf-8")
            if path == "/api/state":
                st = app.rx.state()
                st["players"] = list(available_players())
                st["player"] = app.player_name if app.player and app.player.poll() is None else None
                return self._json(st)
            if path == "/api/channels":
                return self._json(app.channels())
            if path.startswith("/api/epg/"):
                return self._json(app.rx.epg_for(int(path.rsplit("/", 1)[1])))
            if path == "/playlist.m3u":
                body = app.playlist().encode()
                self.send_response(200)
                self.send_header("Content-Type", "audio/x-mpegurl; charset=utf-8")
                self.send_header("Content-Disposition", 'attachment; filename="tnt.m3u"')
                self.send_header("Content-Length", str(len(body)))
                self.end_headers()
                self.wfile.write(body)
                return
            if path.startswith("/stream/") and path.endswith(".ts"):
                return self._stream(int(path[8:-3]))
            self._send(404, b"introuvable", "text/plain; charset=utf-8")

        def _stream(self, sid: int) -> None:
            try:
                sub = app.rx.subscribe(sid)
            except KeyError:
                return self._send(404, b"chaine inconnue (lancer une recherche)", "text/plain")
            self.send_response(200)
            self.send_header("Content-Type", "video/mp2t")
            self.send_header("Cache-Control", "no-store")
            self.send_header("Connection", "close")
            self.end_headers()
            self.close_connection = True
            filt = ServiceFilter(sid)
            try:
                while True:
                    try:
                        chunk = sub.q.get(timeout=15)
                    except Exception:  # noqa: BLE001  (rien depuis 15 s : réglage raté ou verrou perdu)
                        break
                    if chunk is None:
                        break
                    data = filt.feed(chunk)
                    if data:
                        self.wfile.write(data)
            except (BrokenPipeError, ConnectionResetError, OSError):
                pass
            finally:
                app.rx.unsubscribe(sub)

        # --------------------------------------------------------------- POST
        def do_POST(self):
            path = urlparse(self.path).path
            try:
                b = self._body()
                if path == "/api/monitor":
                    app.rx.set_monitor(b.get("channels"), b.get("dwell"), b.get("on"))
                    return self._json({"ok": True})
                if path == "/api/scan":
                    if b.get("site"):
                        chs = sorted(SITES[b["site"]]["mux"])
                    else:
                        chs = list(range(int(b.get("from", 21)), int(b.get("to", 48)) + 1))
                    app.rx.request_scan(chs)
                    return self._json({"ok": True, "channels": chs})
                if path == "/api/play":
                    name = app.play(int(b["sid"]), b.get("player"))
                    return self._json({"ok": True, "player": name})
                if path == "/api/stop":
                    app.stop_player()
                    return self._json({"ok": True})
            except Exception as e:  # noqa: BLE001
                return self._json({"ok": False, "error": str(e)}, 400)
            self._json({"ok": False, "error": "introuvable"}, 404)

    return H


def main() -> int:
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--port", type=int, default=8850)
    ap.add_argument("--host", default="127.0.0.1", help="0.0.0.0 pour ouvrir au réseau local")
    ap.add_argument("--no-browser", action="store_true")
    a = ap.parse_args()
    app = App(a.port)
    app.rx.start()
    srv = ThreadingHTTPServer((a.host, a.port), make_handler(app))
    srv.daemon_threads = True
    url = f"http://127.0.0.1:{a.port}/"
    print(f"Interface : {url}   (Ctrl+C pour quitter)", flush=True)
    if not a.no_browser:
        threading.Timer(1.0, lambda: webbrowser.open(url)).start()
    try:
        srv.serve_forever()
    except KeyboardInterrupt:
        pass
    finally:
        app.rx.running = False
        app.stop_player()
        time.sleep(0.5)
        if app.rx.dev:
            app.rx.dev.close()
    return 0


if __name__ == "__main__":
    sys.exit(main())
