"""Sondage de l'A850 : descripteurs USB, état firmware, dump EEPROM."""
import sys
import usb.util

from af9015 import AF9015, AF9015Error


def hexdump(data: bytes, base: int = 0) -> str:
    lines = []
    for off in range(0, len(data), 16):
        chunk = data[off:off + 16]
        hx = " ".join(f"{b:02x}" for b in chunk)
        asc = "".join(chr(b) if 32 <= b < 127 else "." for b in chunk)
        lines.append(f"{base + off:04x}: {hx:<47}  {asc}")
    return "\n".join(lines)


def main() -> int:
    af = AF9015()
    d = af.dev
    print(f"Périphérique {d.idVendor:04x}:{d.idProduct:04x}  bcdDevice={d.bcdDevice:04x}  USB {d.bcdUSB:04x}")
    for s, name in ((d.iManufacturer, "Fabricant"), (d.iProduct, "Produit"), (d.iSerialNumber, "Série")):
        try:
            print(f"  {name}: {usb.util.get_string(d, s) if s else '-'}")
        except Exception as e:  # noqa: BLE001
            print(f"  {name}: <{e}>")
    for cfg in d:
        print(f"  Configuration {cfg.bConfigurationValue}, {cfg.bNumInterfaces} interface(s), {cfg.bMaxPower * 2} mA")
        for intf in cfg:
            print(f"    Interface {intf.bInterfaceNumber} alt {intf.bAlternateSetting} classe 0x{intf.bInterfaceClass:02x}")
            for ep in intf:
                t = ("CTRL", "ISO", "BULK", "INT")[usb.util.endpoint_type(ep.bmAttributes)]
                direction = "IN " if usb.util.endpoint_direction(ep.bEndpointAddress) else "OUT"
                print(f"      EP 0x{ep.bEndpointAddress:02x} {direction} {t:4} maxpacket={ep.wMaxPacketSize}")

    try:
        cfg = af.get_config()
        print(f"\nGET_CONFIG = 0x{cfg:02x} -> {'WARM (firmware chargé)' if cfg == 0x02 else 'COLD (firmware à charger)'}")
    except (AF9015Error, Exception) as e:  # noqa: BLE001
        print(f"\nGET_CONFIG a échoué : {e}")
        return 1

    try:
        ee = af.read_eeprom(256)
        print("\nEEPROM (I2C 0x50) :")
        print(hexdump(ee))
        with open("eeprom.bin", "wb") as f:
            f.write(ee)
        print("-> sauvegardé dans eeprom.bin")
    except Exception as e:  # noqa: BLE001
        print(f"\nLecture EEPROM impossible : {e}")
    af.close()
    return 0


if __name__ == "__main__":
    sys.exit(main())
