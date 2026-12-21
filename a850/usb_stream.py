"""Lecture asynchrone du flux TS (EP 0x84) : plusieurs requêtes bulk toujours en vol.

La clé envoie un bloc de 87 paquets TS (16 356 o, terminé par un paquet court)
toutes les ~5 ms et sa FIFO est petite : avec des lectures synchrones, le temps
de resoumettre la requête suffit à perdre des blocs entiers (~1 %, constaté le
21/12/2026 : ~230 discontinuités vidéo en 10 s, H.264 indécodable). Comme le
pilote Linux (plusieurs URB) — et UsbRequest.queue() sur Android — on garde N
transferts soumis en permanence et on les resoumet dès leur retour.

Utilise directement libusb-1.0 via le backend de pyusb (ctypes), sans dépendance.
"""
from __future__ import annotations

import ctypes as C
import queue
import threading

import usb.backend.libusb1 as L

LIBUSB_TRANSFER_TYPE_BULK = 2
LIBUSB_TRANSFER_COMPLETED = 0
LIBUSB_TRANSFER_TIMED_OUT = 2
LIBUSB_TRANSFER_CANCELLED = 3


class _Timeval(C.Structure):
    _fields_ = [("tv_sec", C.c_long), ("tv_usec", C.c_long)]


class AsyncBulkReader:
    """Itérable de blocs `bytes`, dans l'ordre d'arrivée, sans trou côté hôte."""

    def __init__(self, dev, ep: int, n_transfers: int = 16, size: int = 87 * 188):
        # handle libusb ouvert par pyusb (et interface 0 réclamée) : on s'en sert tel quel
        dev._ctx.managed_open()
        dev._ctx.managed_claim_interface(dev, 0)
        self._lib = L._lib
        self._ctx = dev._ctx.backend.ctx
        self._handle = dev._ctx.handle.handle
        self._ep = ep
        self._size = size
        self._q: queue.Queue[bytes | None] = queue.Queue(maxsize=4096)
        self.lost = 0          # blocs jetés faute de consommateur (file pleine)
        self.errors = 0
        self.statuses: dict[int, int] = {}   # statut libusb -> nombre (diagnostic)
        self._running = False
        self._pending = 0
        lib = self._lib
        lib.libusb_cancel_transfer.argtypes = [C.POINTER(L._libusb_transfer)]
        lib.libusb_handle_events_timeout.argtypes = [C.c_void_p, C.POINTER(_Timeval)]
        self._cb = L._libusb_transfer_cb_fn_p(self._on_done)
        self._bufs = [(C.c_ubyte * size)() for _ in range(n_transfers)]
        self._xfers = []
        for buf in self._bufs:
            t = lib.libusb_alloc_transfer(0)
            x = t.contents
            x.dev_handle = self._handle
            x.endpoint = ep
            x.type = LIBUSB_TRANSFER_TYPE_BULK
            x.timeout = 0
            x.length = size
            x.buffer = C.cast(buf, C.c_void_p)
            x.callback = self._cb
            x.num_iso_packets = 0
            self._xfers.append(t)
        self._thread: threading.Thread | None = None

    # ------------------------------------------------------------------ libusb
    def _on_done(self, t) -> None:
        x = t.contents
        self._pending -= 1
        if x.status == LIBUSB_TRANSFER_COMPLETED:
            if x.actual_length:
                data = C.string_at(x.buffer, x.actual_length)
                try:
                    self._q.put_nowait(data)
                except queue.Full:
                    self.lost += 1
        elif x.status != LIBUSB_TRANSFER_CANCELLED:
            self.errors += 1
            self.statuses[x.status] = self.statuses.get(x.status, 0) + 1
        if self._running:
            if self._lib.libusb_submit_transfer(t) == 0:
                self._pending += 1
            else:
                self.errors += 1

    def _loop(self) -> None:
        tv = _Timeval(0, 100_000)
        while self._running or self._pending:
            self._lib.libusb_handle_events_timeout(self._ctx, C.byref(tv))
        self._q.put(None)

    # ------------------------------------------------------------------ API
    def start(self) -> "AsyncBulkReader":
        self._running = True
        for t in self._xfers:
            rc = self._lib.libusb_submit_transfer(t)
            if rc != 0:
                raise OSError(f"libusb_submit_transfer : {rc}")
            self._pending += 1
        self._thread = threading.Thread(target=self._loop, name="ts-usb", daemon=True)
        self._thread.start()
        return self

    def stop(self) -> None:
        if not self._running:
            return
        self._running = False
        for t in self._xfers:
            self._lib.libusb_cancel_transfer(t)
        if self._thread:
            self._thread.join(timeout=2)
        if self._pending == 0:          # sinon un transfert est encore chez libusb : on le laisse
            for t in self._xfers:
                self._lib.libusb_free_transfer(t)
        self._xfers = []

    def get(self, timeout: float = 1.0) -> bytes | None:
        """Prochain bloc ; b"" si rien pendant `timeout` ; None une fois arrêté."""
        try:
            return self._q.get(timeout=timeout)
        except queue.Empty:
            return b""

    def __enter__(self):
        return self.start()

    def __exit__(self, *exc):
        self.stop()
