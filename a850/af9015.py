"""Couche protocole AF9015 (bridge USB de l'AVerMedia A850).

Reprise de drivers/media/usb/dvb-usb-v2/af9015.c (Linux). Volontairement
simple et sans dépendance autre que pyusb, pour être portée telle quelle en
Kotlin (android.hardware.usb.UsbDeviceConnection.bulkTransfer).

Format d'une requête (EP 0x02, bulk OUT) :
    [0] cmd  [1] seq  [2] i2c_addr<<1 | dir  [3] addr_hi  [4] addr_lo
    [5] mbox [6] addr_len  [7] data_len  [8..] data (écriture)
Réponse (EP 0x81, bulk IN) :
    [0] seq  [1] status (0 = OK)  [2..] data (lecture)
"""
from __future__ import annotations

import os
import time

import usb.core
import usb.util

try:
    import libusb_package
    _BACKEND = libusb_package.get_libusb1_backend()
except ImportError:  # pragma: no cover
    _BACKEND = None

VID, PID = 0x07CA, 0x850A

EP_CMD_OUT = 0x02
EP_CMD_IN = 0x81
EP_TS_IN = 0x84          # flux TS de l'adaptateur 1 (0x85 = 2e adaptateur, inutilisé sur A850)

BUF_LEN = 63
REQ_HDR_LEN = 8
ACK_HDR_LEN = 2

# Commandes
GET_CONFIG = 0x10
DOWNLOAD_FIRMWARE = 0x11
BOOT = 0x13
READ_MEMORY = 0x20
WRITE_MEMORY = 0x21
READ_WRITE_I2C = 0x22
COPY_FIRMWARE = 0x23
WRITE_VIRTUAL_MEMORY = 0x26
GET_IR_CODE = 0x27
RECONNECT_USB = 0x5A
# pseudo-commandes (comme dans le pilote Linux)
READ_I2C = 0x100
WRITE_I2C = 0x101

# Adresses I2C (7 bits)
I2C_EEPROM = 0x50
I2C_DEMOD = 0x1C         # AF9013 intégré
I2C_TUNER = 0x63         # MxL5003S habituellement


class AF9015Error(RuntimeError):
    pass


class AF9015:
    def __init__(self, dev: usb.core.Device | None = None, timeout_ms: int = 2000):
        if dev is None:
            dev = usb.core.find(idVendor=VID, idProduct=PID, backend=_BACKEND)
            if dev is None:
                raise AF9015Error("A850 introuvable (07ca:850a). Pilote WinUSB installé ?")
        self.dev = dev
        self.timeout = timeout_ms
        # A850_TRACE=fichier : journal brut des commandes (tools/decode_usbmon.py le lit)
        tf = os.environ.get("A850_TRACE")
        self._trace = open(tf, "a", buffering=1) if tf else None
        self.seq = 0
        # Linux : le pilote noyau dvb_usb_af9015 prend la clé -> on le détache
        # (ou blacklister le module, cf. README).
        try:
            if dev.is_kernel_driver_active(0):
                dev.detach_kernel_driver(0)
        except (NotImplementedError, usb.core.USBError):
            pass  # Windows/WinUSB : sans objet
        # NE PAS rappeler set_configuration() si la clé est déjà configurée :
        # libusb fait alors un « reset léger » qui remet à DATA0 les data toggles
        # bulk côté hôte, mais le firmware 8051 garde les siens. Selon la parité
        # des paquets échangés par le processus précédent, la 1re commande est
        # alors perdue (timeout). Même chose avec clear_halt() : à éviter.
        try:
            cfg = dev.get_active_configuration()
        except usb.core.USBError:
            cfg = None
        if cfg is None:
            dev.set_configuration()
        self.resync()

    def resync(self, tries: int = 4) -> None:
        """Réaligne les data toggles hôte/clé : une commande perdue suffit à les recaler.

        GET_CONFIG n'a aucun effet de bord, on le répète jusqu'à obtenir une réponse.
        """
        saved = self.timeout
        self.timeout = 300
        try:
            for _ in range(tries):
                try:
                    self.get_config()
                    return
                except usb.core.USBTimeoutError:
                    continue
        finally:
            self.timeout = saved
        raise AF9015Error("la clé ne répond plus : débrancher / rebrancher")

    # ------------------------------------------------------------------ bas niveau
    def ctrl_msg(self, cmd: int, i2c_addr: int = 0, addr: int = 0, mbox: int = 0,
                 addr_len: int = 0, data: bytes | None = None, data_len: int = 0) -> bytes:
        """Envoie une requête ; retourne les données lues (vide pour une écriture)."""
        write = True
        wire_cmd = cmd
        dir_bit = 0
        if cmd in (GET_CONFIG, READ_MEMORY, RECONNECT_USB):
            write = False
        elif cmd == READ_I2C:
            write = False
            dir_bit = 1
            wire_cmd = READ_WRITE_I2C
        elif cmd == WRITE_I2C:
            wire_cmd = READ_WRITE_I2C
        elif cmd == WRITE_MEMORY:
            if (addr & 0xFF00) in (0xFF00, 0xAE00):
                wire_cmd = WRITE_VIRTUAL_MEMORY
        elif cmd in (WRITE_VIRTUAL_MEMORY, COPY_FIRMWARE, DOWNLOAD_FIRMWARE, BOOT):
            pass
        else:
            raise AF9015Error(f"commande inconnue 0x{cmd:02x}")

        if write:
            data = bytes(data or b"")
            data_len = len(data)
            if data_len > BUF_LEN - REQ_HDR_LEN:
                raise AF9015Error("trop de données pour une requête")
        elif data_len > BUF_LEN - ACK_HDR_LEN:
            raise AF9015Error("lecture trop longue pour une requête")

        seq = self.seq
        self.seq = (self.seq + 1) & 0xFF
        hdr = bytes([
            wire_cmd, seq, ((i2c_addr << 1) | dir_bit) & 0xFF,
            (addr >> 8) & 0xFF, addr & 0xFF, mbox & 0xFF, addr_len & 0xFF, data_len & 0xFF,
        ])
        pkt = hdr + (data if write else b"")
        self.dev.write(EP_CMD_OUT, pkt, self.timeout)

        if cmd in (DOWNLOAD_FIRMWARE, RECONNECT_USB):
            if self._trace:
                self._trace.write(f"{time.monotonic():.6f} OUT {pkt.hex()}\n")
            return b""  # pas d'acquittement

        rlen = ACK_HDR_LEN + (0 if write else data_len)
        resp = bytes(self.dev.read(EP_CMD_IN, 64, self.timeout))
        while resp and resp[0] != seq:   # réponse périmée d'une commande précédente
            resp = bytes(self.dev.read(EP_CMD_IN, 64, self.timeout))
        if self._trace:
            self._trace.write(f"{time.monotonic():.6f} OUT {pkt.hex()} IN {resp.hex()}\n")
        if len(resp) < rlen:
            raise AF9015Error(f"réponse courte ({len(resp)} < {rlen}) : {resp.hex()}")
        if resp[1] != 0:
            raise AF9015Error(f"cmd 0x{wire_cmd:02x} addr 0x{addr:04x} : statut 0x{resp[1]:02x}")
        return resp[ACK_HDR_LEN:rlen]

    # ------------------------------------------------------------------ helpers
    def get_config(self) -> int:
        """0x02 = firmware chargé (warm), sinon cold."""
        return self.ctrl_msg(GET_CONFIG, data_len=1)[0]

    def is_warm(self) -> bool:
        return self.get_config() == 0x02

    def read_regs(self, reg: int, n: int = 1) -> bytes:
        """Registres AF9015/AF9013 intégré (espace mémoire du bridge)."""
        return self.ctrl_msg(READ_MEMORY, I2C_DEMOD, reg, data_len=n)

    def read_reg(self, reg: int) -> int:
        return self.read_regs(reg, 1)[0]

    def write_regs(self, reg: int, data: bytes) -> None:
        self.ctrl_msg(WRITE_MEMORY, I2C_DEMOD, reg, data=data)

    def write_reg(self, reg: int, val: int) -> None:
        self.write_regs(reg, bytes([val]))

    def i2c_read(self, i2c_addr: int, reg: int, n: int = 1, addr_len: int = 1) -> bytes:
        return self.ctrl_msg(READ_I2C, i2c_addr, reg, addr_len=addr_len, data_len=n)

    def i2c_write(self, i2c_addr: int, reg: int, data: bytes, addr_len: int = 1) -> None:
        self.ctrl_msg(WRITE_I2C, i2c_addr, reg, addr_len=addr_len, data=data)

    def read_eeprom(self, size: int = 256) -> bytes:
        return bytes(self.i2c_read(I2C_EEPROM, a)[0] for a in range(size))

    def download_firmware(self, fw: bytes) -> None:
        """Charge le firmware en RAM (0x5100...) puis BOOT. Volatile : à refaire à chaque branchement."""
        maxlen = BUF_LEN - REQ_HDR_LEN
        for off in range(0, len(fw), maxlen):
            self.ctrl_msg(DOWNLOAD_FIRMWARE, addr=0x5100 + off, data=fw[off:off + maxlen])
        self.ctrl_msg(BOOT)

    def close(self) -> None:
        usb.util.dispose_resources(self.dev)
