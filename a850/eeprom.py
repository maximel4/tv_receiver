"""Décodage de l'EEPROM AF9015 (offsets de drivers/media/usb/dvb-usb-v2/af9015.h)."""
import sys

TUNERS = {
    3: "MXL5003D", 13: "MXL5005D", 30: "MXL5005R", 129: "ENV77H11D5", 130: "MT2060",
    133: "MC44S803", 134: "QT1010", 140: "UNKNOWN", 147: "MT2060_2", 156: "TDA18271",
    162: "QT1010A", 177: "MXL5007T", 179: "TDA18218",
}
XTAL = {0: 28_800_000, 1: 20_480_000, 2: 28_000_000, 3: 25_000_000}

IR_MODE, TS_MODE, DEMOD2_I2C = 0x18, 0x31, 0x32
SAW_BW1, XTAL_TYPE1, SPEC_INV1, IF1L, IF1H = 0x35, 0x36, 0x37, 0x38, 0x39
TUNER_ID1 = 0x3C
OFFSET = 0x10  # bloc du 2e démodulateur


def decode(ee: bytes) -> dict:
    out = {
        "vid": ee[0x09] << 8 | ee[0x08],
        "pid": ee[0x0B] << 8 | ee[0x0A],
        "ir_mode": ee[IR_MODE],
        "dual_mode (TS_MODE)": ee[TS_MODE],
        "demod2_i2c": hex(ee[DEMOD2_I2C] >> 1),
    }
    for i in range(2 if ee[TS_MODE] else 1):
        o = i * OFFSET
        tid = ee[TUNER_ID1 + o]
        out[f"demod{i+1}"] = {
            "saw_bw_mhz": ee[SAW_BW1 + o],
            "xtal": XTAL.get(ee[XTAL_TYPE1 + o], f"? ({ee[XTAL_TYPE1 + o]})"),
            "spec_inv": ee[SPEC_INV1 + o],
            "if_khz": ee[IF1H + o] << 8 | ee[IF1L + o],
            "tuner": f"{tid} = {TUNERS.get(tid, '?')}",
        }
    return out


if __name__ == "__main__":
    data = open(sys.argv[1] if len(sys.argv) > 1 else "eeprom.bin", "rb").read()
    for k, v in decode(data).items():
        print(f"{k:22} {v}")
    print("\nNB : le pilote Linux force pour l'A850 : dual_mode = 0, IF = 4570 kHz (EEPROM erronée).")
