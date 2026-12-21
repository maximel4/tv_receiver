"""Extrait les tables de drivers/media/dvb-frontends/af9013_priv.h -> a850/af9013_tables.py."""
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SRC = ROOT / "a850" / "reference" / "linux" / "af9013_priv.h"
OUT = ROOT / "a850" / "af9013_tables.py"

text = re.sub(r"/\*.*?\*/", " ", SRC.read_text(encoding="utf-8"), flags=re.S)
out = ['"""FICHIER GÉNÉRÉ par tools/gen_af9013_tables.py depuis Linux af9013_priv.h (GPL-2.0)."""', ""]

# coeff_lut : { clock, bw, { 24 octets } }
body = re.search(r"coeff_lut\[\]\s*=\s*\{(.*?)\n\};", text, re.S).group(1)
entries = re.findall(r"\{\s*(\d+),\s*(\d+),\s*\{([^}]*)\}\s*\}", body)
out.append("# (clk_hz, bandwidth_hz) -> 24 octets écrits à 0xae00")
out.append("COEFF_LUT = {")
for clk, bw, vals in entries:
    b = [int(v, 16) for v in re.findall(r"0x[0-9a-fA-F]+", vals)]
    assert len(b) == 24, (clk, bw, len(b))
    out.append(f"    ({clk}, {bw}): bytes({b}),")
out.append("}")
out.append("")

for name in re.findall(r"af9013_reg_mask_val\s+(\w+)\[\]", text):
    body = re.search(name + r"\[\]\s*=\s*\{(.*?)\n\};", text, re.S).group(1)
    rows = re.findall(r"\{\s*(0x[0-9a-fA-F]+)\s*,\s*(0x[0-9a-fA-F]+)\s*,\s*(0x[0-9a-fA-F]+)\s*\}", body)
    out.append(f"# (reg, mask, val) — {len(rows)} entrées")
    out.append(f"{name.upper()} = [")
    out += [f"    ({r}, {m}, {v})," for r, m, v in rows]
    out.append("]")
    out.append("")

OUT.write_text("\n".join(out), encoding="utf-8")
print(OUT, len(entries), "coeffs")
