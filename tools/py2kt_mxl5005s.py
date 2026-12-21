#!/usr/bin/env python3
"""Traduit a850/mxl5005s_gen.py (calcul des registres du tuner) en Kotlin pour l'appli Android.

  python3 tools/py2kt_mxl5005s.py   ->  android/app/src/main/java/fr/a850/tnt/tuner/Mxl5005sGen.kt

Part du Python généré (déjà validé sur la clé) plutôt que du C, et en garde la sémantique
exacte : toutes les valeurs sont des Long (les int Python ne débordent pas ; les opérations
qui débordent en C sont déjà masquées par _u32/_udiv/_umod, reproduits à l'identique).
Seul le sous-ensemble présent dans le fichier est géré : toute autre construction arrête
la traduction (NotImplementedError) plutôt que de produire du code approximatif.
"""
from __future__ import annotations

import ast
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SRC = ROOT / "a850" / "mxl5005s_gen.py"
OUT = ROOT / "android" / "app" / "src" / "main" / "java" / "fr" / "a850" / "tnt" / "tuner" / "Mxl5005sGen.kt"

HELPERS = {"_u32": "u32", "_udiv": "udiv", "_umod": "umod"}
KOTLIN_KEYWORDS = {"val", "var", "fun", "in", "is", "object", "when", "typealias", "as"}


def kt(name: str) -> str:
    return f"`{name}`" if name in KOTLIN_KEYWORDS else name

# État (struct mxl5005s_state), cf. a850/mxl5005s.py : champs scalaires et tableaux
SCALARS = ["Mode", "IF_Mode", "Chan_Bandwidth", "IF_OUT", "IF_OUT_LOAD", "RF_IN", "Fxtal",
           "AGC_Mode", "TOP", "CLOCK_OUT", "DIV_OUT", "CAPSELECT", "EN_RSSI", "Mod_Type",
           "TF_Type", "RF_LO", "IF_LO", "TG_LO", "Init_Ctrl_Num", "CH_Ctrl_Num",
           "MXL_Ctrl_Num", "TunerRegs_Num", "current_mode"]
ARRAYS = {"Init_Ctrl": ("TunerControl", "INITCTRL_NUM"), "CH_Ctrl": ("TunerControl", "CHCTRL_NUM"),
          "MXL_Ctrl": ("TunerControl", "MXLCTRL_NUM"), "TunerRegs": ("TunerReg", "TUNER_REGS_NUM")}
# Fonctions écrites à la main (Mxl5005s.kt) appelées par le code généré : signature Kotlin
ABSTRACT = {"MXL_ControlWrite_Group": 3, "MXL_RegWriteBit": 3, "MXL_GetMasterControl": 1}


class Fn:
    def __init__(self, f: ast.FunctionDef, returns: set[str]):
        self.f = f
        self.params = [a.arg for a in f.args.args][1:]
        self.locals: list[str] = []
        self.returns = returns            # noms des fonctions qui renvoient une valeur


class T:
    def __init__(self, consts: set[str], valued: set[str], defined: set[str]):
        self.consts, self.valued, self.defined = consts, valued, defined
        self.called: set[str] = set()

    # --------------------------------------------------------------- expressions -> (code, kind)
    def e(self, n) -> tuple[str, str]:  # noqa: C901
        if isinstance(n, ast.Constant):
            if isinstance(n.value, bool) or not isinstance(n.value, int):
                raise NotImplementedError(f"constante {n.value!r}")
            src = ast.get_source_segment(self.src, n) or str(n.value)
            return (src if src.lower().startswith("0x") else str(n.value)) + "L", "L"
        if isinstance(n, ast.Name):
            if n.id in KOTLIN_KEYWORDS:
                raise NotImplementedError(f"variable nommée {n.id}")
            return n.id, "L"
        if isinstance(n, ast.Attribute):
            if isinstance(n.value, ast.Name) and n.value.id == "self":
                return f"this.{n.attr}", "L"
            return f"{self.L(n.value)}.{kt(n.attr)}", "L"
        if isinstance(n, ast.Subscript):
            idx = n.slice
            if isinstance(idx, ast.Constant) and isinstance(idx.value, int):
                i = str(idx.value)
            else:
                i = f"({self.L(idx)}).toInt()"
            return f"{self.L(n.value)}[{i}]", "L"
        if isinstance(n, ast.Call):
            if isinstance(n.func, ast.Name) and n.func.id in HELPERS:
                return f"{HELPERS[n.func.id]}({', '.join(self.L(a) for a in n.args)})", "L"
            if isinstance(n.func, ast.Attribute) and isinstance(n.func.value, ast.Name) \
                    and n.func.value.id == "self":
                name = n.func.attr
                self.called.add(name)
                if name not in self.defined and name not in ABSTRACT:
                    raise NotImplementedError(f"appel de {name} (ni généré ni déclaré)")
                return f"{name}({', '.join(self.L(a) for a in n.args)})", \
                    ("L" if name in self.valued or name in ABSTRACT else "U")
            raise NotImplementedError(f"appel {ast.dump(n.func)}")
        if isinstance(n, ast.BinOp):
            a, b = self.L(n.left), self.L(n.right)
            op = type(n.op)
            if op is ast.Add:
                return f"({a} + {b})", "L"
            if op is ast.Sub:
                return f"({a} - {b})", "L"
            if op is ast.Mult:
                return f"({a} * {b})", "L"
            if op is ast.LShift:
                return f"({a} shl ({b}).toInt())", "L"
            raise NotImplementedError(f"opérateur {op.__name__}")
        if isinstance(n, ast.UnaryOp):
            if isinstance(n.op, ast.USub):
                return f"(-{self.L(n.operand)})", "L"
            if isinstance(n.op, ast.Not):
                return f"(!{self.B(n.operand)})", "B"
            raise NotImplementedError(f"unaire {type(n.op).__name__}")
        if isinstance(n, ast.Compare):
            if len(n.ops) != 1:
                raise NotImplementedError("comparaison chaînée")
            ops = {ast.Eq: "==", ast.NotEq: "!=", ast.Lt: "<", ast.LtE: "<=", ast.Gt: ">", ast.GtE: ">="}
            return f"({self.L(n.left)} {ops[type(n.ops[0])]} {self.L(n.comparators[0])})", "B"
        if isinstance(n, ast.BoolOp):
            j = " && " if isinstance(n.op, ast.And) else " || "
            return "(" + j.join(self.B(v) for v in n.values) + ")", "B"
        if isinstance(n, ast.IfExp):
            return f"(if ({self.B(n.test)}) {self.L(n.body)} else {self.L(n.orelse)})", "L"
        raise NotImplementedError(f"expression {type(n).__name__}")

    def L(self, n) -> str:
        code, k = self.e(n)
        if k == "L":
            return code
        if k == "B":
            return f"(if ({code}) 1L else 0L)"
        raise NotImplementedError(f"valeur d'une fonction sans retour : {code}")

    def B(self, n) -> str:
        if isinstance(n, ast.BoolOp):          # opérandes testées en booléen uniquement
            return self.e(n)[0]
        code, k = self.e(n)
        return code if k == "B" else f"({code} != 0L)"

    # --------------------------------------------------------------- instructions
    def s(self, n, ind: int, fn: Fn) -> list[str]:
        p = "    " * ind
        if isinstance(n, ast.Assign):
            if len(n.targets) != 1:
                raise NotImplementedError("affectation multiple")
            tgt = n.targets[0]
            if isinstance(tgt, ast.Name):
                if tgt.id not in fn.locals and tgt.id not in fn.params:
                    fn.locals.append(tgt.id)
                return [p + f"{tgt.id} = {self.L(n.value)}"]
            return [p + f"{self.L(tgt)} = {self.L(n.value)}"]
        if isinstance(n, ast.If):
            out = [p + f"if ({self.B(n.test)}) {{"]
            for x in n.body:
                out += self.s(x, ind + 1, fn)
            if n.orelse:
                if len(n.orelse) == 1 and isinstance(n.orelse[0], ast.If):
                    sub = self.s(n.orelse[0], ind, fn)
                    out.append(p + "} else " + sub[0].lstrip())
                    out += sub[1:]
                    return out
                out.append(p + "} else {")
                for x in n.orelse:
                    out += self.s(x, ind + 1, fn)
            out.append(p + "}")
            return out
        if isinstance(n, ast.Return):
            if n.value is None:
                return [p + "return"]
            return [p + f"return {self.L(n.value)}"]
        if isinstance(n, ast.Expr) and isinstance(n.value, ast.Call):
            return [p + self.e(n.value)[0]]
        if isinstance(n, ast.Pass):
            return []
        raise NotImplementedError(f"instruction {type(n).__name__} ligne {n.lineno}")

    def func(self, fn: Fn) -> list[str]:
        body = []
        for st in fn.f.body:
            body += self.s(st, 2, fn)
        valued = fn.f.name in self.valued
        params = ", ".join(f"p_{a}: Long" for a in fn.params)
        out = [f"    fun {fn.f.name}({params}){': Long' if valued else ''} {{"]
        out += [f"        var {a} = p_{a}" for a in fn.params]
        out += [f"        var {v} = 0L" for v in fn.locals]
        out += body
        if valued and not (body and body[-1].strip().startswith("return")):
            raise NotImplementedError(f"{fn.f.name} : pas de return final")
        out.append("    }")
        return out


def main() -> int:
    src = SRC.read_text(encoding="utf-8")
    tree = ast.parse(src)
    consts: list[str] = []
    cls = None
    for n in tree.body:
        if isinstance(n, ast.Assign) and isinstance(n.targets[0], ast.Name) and isinstance(n.value, ast.Constant):
            v = n.value.value
            if not isinstance(v, int) or isinstance(v, bool):
                raise NotImplementedError(f"constante {n.targets[0].id}")
            seg = ast.get_source_segment(src, n.value)
            consts.append(f"const val {n.targets[0].id} = {seg if seg.lower().startswith('0x') else v}L")
        elif isinstance(n, ast.ClassDef):
            cls = n
        elif isinstance(n, (ast.FunctionDef, ast.ImportFrom, ast.Import)) or \
                (isinstance(n, ast.Expr) and isinstance(n.value, ast.Constant)):
            continue          # _u32/_udiv/_umod : réécrits dans Mxl5005sMath.kt
        else:
            raise NotImplementedError(f"niveau module : {ast.dump(n)[:80]}")
    funcs = [f for f in cls.body if isinstance(f, ast.FunctionDef)]
    valued = {f.name for f in funcs if any(isinstance(r, ast.Return) and r.value is not None
                                           for r in ast.walk(f))}
    t = T({c.split()[2] for c in consts}, valued, {f.name for f in funcs})
    t.src = src
    body: list[str] = []
    for f in funcs:
        body += t.func(Fn(f, valued)) + [""]

    fields = [f"    var {s} = 0L" for s in SCALARS]
    # state->config->qam_gain (chemin QAM seulement, jamais pris en DVB-T) : non renseigné
    # dans la config A850 de Linux (af9015_mxl5003_config) -> 0
    fields += ["    class GenConfig { var qam_gain = 0L }", "    val config = GenConfig()"]
    fields += [f"    val {a} = Array({n}.toInt()) {{ {c}() }}" for a, (c, n) in ARRAYS.items()]
    abstract = [f"    abstract fun {name}({', '.join(f'a{i}: Long' for i in range(k))}): Long"
                for name, k in ABSTRACT.items() if name in t.called]
    unused = sorted(set(ABSTRACT) - t.called)
    out = f"""// FICHIER GÉNÉRÉ par tools/py2kt_mxl5005s.py depuis a850/mxl5005s_gen.py — ne pas éditer.
// Source d'origine : Linux drivers/media/tuners/mxl5005s.c (GPL-2.0). Calcul seul, aucune E/S.
@file:Suppress("FunctionName", "LocalVariableName", "PropertyName", "VariableNaming",
    "ConstPropertyName", "UNUSED_VARIABLE", "UNUSED_VALUE", "ASSIGNED_BUT_NEVER_ACCESSED_VARIABLE",
    "CanBeVal", "RedundantExplicitType", "unused")

package fr.a850.tnt.tuner

{chr(10).join(consts)}

abstract class Mxl5005sGen {{
{chr(10).join(fields)}

{chr(10).join(abstract)}

{chr(10).join(body)}}}
"""
    OUT.parent.mkdir(parents=True, exist_ok=True)
    OUT.write_text(out, encoding="utf-8")
    print(f"{OUT.relative_to(ROOT)} : {len(consts)} constantes, {len(funcs)} fonctions, "
          f"appels manuels {sorted(t.called - t.defined)}" + (f", non utilisés {unused}" if unused else ""))
    return 0


if __name__ == "__main__":
    sys.exit(main())
