#!/usr/bin/env python3
"""Exporte a850/af9013_tables.py (tables du démod, issues de Linux) en Kotlin pour l'appli Android.

  python3 tools/py2kt_af9013_tables.py  ->  android/.../driver/Af9013Tables.kt
Seules les tables utilisées par l'A850 sont exportées (quartz 28 MHz, tuner MxL5005).
"""
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT / "a850"))
import af9013_tables as t  # noqa: E402

OUT = ROOT / "android/app/src/main/java/fr/a850/tnt/driver/Af9013Tables.kt"


def triples(name, tab):
    body = ",\n".join(f"        intArrayOf(0x{r:04x}, 0x{m:02x}, 0x{v:02x})" for r, m, v in tab)
    return f"    /** (registre, masque, valeur) — {len(tab)} entrées */\n    val {name} = arrayOf(\n{body},\n    )\n"


def main():
    lut = "\n".join(
        f"        {bw}L to byteArrayOf({', '.join(str(b if b < 128 else b - 256) for b in v)}),"
        for (clk, bw), v in t.COEFF_LUT.items() if clk == 28_000_000)
    out = f"""// FICHIER GÉNÉRÉ par tools/py2kt_af9013_tables.py depuis a850/af9013_tables.py — ne pas éditer.
// Source d'origine : Linux drivers/media/dvb-frontends/af9013_priv.h (GPL-2.0).
package fr.a850.tnt.driver

object Af9013Tables {{
    /** Quartz 28 MHz : bande passante (Hz) -> 24 octets écrits à 0xAE00 */
    val COEFF_LUT_28MHZ: Map<Long, ByteArray> = mapOf(
{lut}
    )

{triples("DEMOD_INIT_TAB", t.DEMOD_INIT_TAB)}
{triples("TUNER_INIT_TAB_MXL5005", t.TUNER_INIT_TAB_MXL5005)}}}
"""
    OUT.parent.mkdir(parents=True, exist_ok=True)
    OUT.write_text(out, encoding="utf-8")
    print(f"{OUT.relative_to(ROOT)} : {len(t.DEMOD_INIT_TAB)} + {len(t.TUNER_INIT_TAB_MXL5005)} entrées")


if __name__ == "__main__":
    main()
