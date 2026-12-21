"""Traduit la partie « MaxLinear » de drivers/media/tuners/mxl5005s.c en Python.

Usage : python tools/c2py_mxl5005s.py  ->  a850/mxl5005s_gen.py

Le C est analysé avec pycparser puis réémis en Python en conservant la
sémantique C qui compte ici :
  * arithmétique 32 bits non signée (+, -, *, << masqués sur 32 bits,
    / et % en division entière non signée) — le calcul des diviseurs du
    synthétiseur déborde réellement 32 bits, comme dans le pilote Linux ;
  * switch/case (sans fallthrough avec code), for, if/else, ternaire, casts.
Les fonctions à paramètres pointeurs sont écrites à la main dans a850/mxl5005s.py.
"""
from __future__ import annotations

import re
import sys
from pathlib import Path

from pycparser import c_ast, c_parser

ROOT = Path(__file__).resolve().parents[1]
SRC = ROOT / "a850" / "reference" / "linux" / "mxl5005s.c"
OUT = ROOT / "a850" / "mxl5005s_gen.py"

DEFINED = set()          # macros #ifdef considérées comme définies (aucune)
HAND_WRITTEN = {
    "MXL_ControlWrite_Group", "MXL_RegRead", "MXL_ControlRead", "MXL_RegWriteBit",
    "MXL_GetInitRegister", "MXL_GetCHRegister", "MXL_GetCHRegister_ZeroIF",
    "MXL_GetMasterControl", "mxl5005s_SetRfFreqHz",
    "MXL_VCORange_Test", "MXL_Hystersis_Test",
}


# --------------------------------------------------------------------------- préprocesseur
def preprocess(text: str) -> tuple[str, dict[str, str]]:
    start = text.index("#define TUNER_REGS_NUM")
    end = text.index("static int mxl5005s_reset")
    text = text[start:end]
    text = re.sub(r"/\*.*?\*/", " ", text, flags=re.S)
    text = re.sub(r"//[^\n]*", " ", text)

    defines: dict[str, str] = {}
    out, stack = [], []          # stack de booléens « actif »
    for line in text.splitlines():
        s = line.strip()
        active = all(stack)
        if s.startswith("#ifdef") or s.startswith("#ifndef"):
            name = s.split()[1]
            cond = name in DEFINED
            stack.append(cond if s.startswith("#ifdef") else not cond)
            out.append("")
            continue
        if s.startswith("#else"):
            stack[-1] = not stack[-1]
            out.append("")
            continue
        if s.startswith("#endif"):
            stack.pop()
            out.append("")
            continue
        if s.startswith("#define"):
            if active:
                parts = s.split(None, 2)
                if len(parts) == 3:
                    defines[parts[1]] = parts[2].strip()
            out.append("")
            continue
        if s.startswith("#"):
            raise SystemExit(f"directive non gérée : {s}")
        out.append(line if active else "")
    body = "\n".join(out)
    body = body.replace("min_t(u16,", "min_t(")
    prelude = ("typedef unsigned char u8; typedef unsigned short u16; "
               "typedef unsigned int u32; typedef int s32;\n")
    return prelude + body, defines


# --------------------------------------------------------------------------- générateur
U32_OPS = {"+", "-", "*", "<<"}


class Gen:
    def __init__(self) -> None:
        self.sw = 0

    # ---- expressions
    def e(self, n) -> str:  # noqa: C901
        m = getattr(self, "e_" + type(n).__name__, None)
        if m is None:
            raise NotImplementedError(f"expr {type(n).__name__} : {n}")
        return m(n)

    def e_Constant(self, n):
        if n.type == "string":
            return n.value
        v = re.sub(r"[uUlL]+$", "", n.value)
        if n.type == "char":
            return str(ord(v.strip("'")))
        return v

    def e_ID(self, n):
        return "self" if n.name == "state" else n.name

    def e_StructRef(self, n):
        return f"{self.e(n.name)}.{n.field.name}"

    def e_ArrayRef(self, n):
        return f"{self.e(n.name)}[{self.e(n.subscript)}]"

    def e_FuncCall(self, n):
        name = n.name.name
        args = list(n.args.exprs) if n.args else []
        if name == "ARRAY_SIZE":
            return f"len({self.e(args[0])})"
        if name == "min_t":
            return f"min({self.e(args[0])}, {self.e(args[1])})"
        if name == "msleep":
            return f"self.sleep_ms({self.e(args[0])})"
        if name == "dprintk":
            return "None"
        if args and isinstance(args[0], c_ast.ID) and args[0].name == "fe":
            args = args[1:]
            return f"self.{name}({', '.join(self.e(a) for a in args)})"
        return f"self.{name}({', '.join(self.e(a) for a in args)})"

    def e_BinaryOp(self, n):
        a, b, op = self.e(n.left), self.e(n.right), n.op
        if op in U32_OPS:
            return f"_u32({a} {op} {b})"
        if op == "/":
            return f"_udiv({a}, {b})"
        if op == "%":
            return f"_umod({a}, {b})"
        if op == "&&":
            return f"({a} and {b})"
        if op == "||":
            return f"({a} or {b})"
        return f"({a} {op} {b})"

    def e_UnaryOp(self, n):
        x = self.e(n.expr)
        if n.op == "-":
            return f"(-{x})"
        if n.op == "!":
            return f"(not {x})"
        if n.op == "~":
            return f"_u32(~{x})"
        if n.op == "sizeof":
            raise NotImplementedError("sizeof")
        raise NotImplementedError(f"unaire {n.op}")

    def e_TernaryOp(self, n):
        return f"({self.e(n.iftrue)} if {self.e(n.cond)} else {self.e(n.iffalse)})"

    def e_Cast(self, n):
        t = n.to_type.type
        name = " ".join(t.type.names) if isinstance(t, c_ast.TypeDecl) else ""
        x = self.e(n.expr)
        return {"u8": f"(({x}) & 0xFF)", "u16": f"(({x}) & 0xFFFF)",
                "u32": f"_u32({x})"}.get(name, x)

    def e_InitList(self, n):
        return "[" + ", ".join(self.e(x) for x in n.exprs) + "]"

    # ---- instructions
    def s(self, n, ind: int, in_switch=False) -> list[str]:  # noqa: C901
        p = "    " * ind
        if n is None or isinstance(n, c_ast.EmptyStatement):
            return [p + "pass"]
        if isinstance(n, c_ast.Compound):
            lines = []
            for x in n.block_items or []:
                lines += self.s(x, ind, in_switch)
            return lines or [p + "pass"]
        if isinstance(n, c_ast.Decl):
            if isinstance(n.type, c_ast.ArrayDecl):
                if n.init is not None:
                    return [p + f"{n.name} = {self.e(n.init)}"]
                return [p + f"{n.name} = [0] * ({self.e(n.type.dim)})"]
            if isinstance(n.type, c_ast.PtrDecl):
                init = self.e(n.init) if n.init else "None"
                if init.endswith(".tuner_priv"):
                    return []
                return [p + f"{n.name} = {init}"]
            return [p + f"{n.name} = {self.e(n.init) if n.init else '0'}"]
        if isinstance(n, c_ast.DeclList):
            return sum((self.s(d, ind) for d in n.decls), [])
        if isinstance(n, c_ast.Assignment):
            lhs, rhs = self.e(n.lvalue), self.e(n.rvalue)
            if n.op == "=":
                return [p + f"{lhs} = {rhs}"]
            op = n.op[:-1]
            if op in U32_OPS:
                return [p + f"{lhs} = _u32({lhs} {op} {rhs})"]
            if op == "/":
                return [p + f"{lhs} = _udiv({lhs}, {rhs})"]
            return [p + f"{lhs} {n.op} {rhs}"]
        if isinstance(n, c_ast.UnaryOp) and n.op in ("p++", "++", "p--", "--"):
            x = self.e(n.expr)
            return [p + f"{x} = _u32({x} {'+' if '+' in n.op else '-'} 1)"]
        if isinstance(n, c_ast.FuncCall):
            call = self.e(n)
            return [p + ("pass" if call == "None" else call)]
        if isinstance(n, c_ast.Return):
            return [p + ("return" if n.expr is None else f"return {self.e(n.expr)}")]
        if isinstance(n, c_ast.If):
            lines = [p + f"if {self.e(n.cond)}:"] + self.s(n.iftrue, ind + 1, in_switch)
            if n.iffalse is not None:
                if isinstance(n.iffalse, c_ast.If):
                    sub = self.s(n.iffalse, ind, in_switch)
                    sub[0] = p + "el" + sub[0].lstrip()
                    lines += sub
                else:
                    lines += [p + "else:"] + self.s(n.iffalse, ind + 1, in_switch)
            return lines
        if isinstance(n, c_ast.For):
            lines = self.s(n.init, ind) if n.init else []
            cond = self.e(n.cond) if n.cond else "True"
            body = self.s(n.stmt, ind + 1)
            if any(re.search(r"\bcontinue\b", ln) for ln in body):
                raise NotImplementedError("continue dans un for")
            nxt = self.s(n.next, ind + 1) if n.next else []
            return lines + [p + f"while {cond}:"] + body + nxt
        if isinstance(n, c_ast.Break):
            if in_switch:
                raise NotImplementedError("break inattendu dans switch")
            return [p + "break"]
        if isinstance(n, c_ast.Switch):
            return self.switch(n, ind)
        raise NotImplementedError(f"stmt {type(n).__name__} : {n}")

    def switch(self, n, ind):
        p = "    " * ind
        self.sw += 1
        var = f"_sw{self.sw}"
        items = n.stmt.block_items or []
        groups, labels = [], []
        for it in items:
            if isinstance(it, (c_ast.Case, c_ast.Default)):
                labels.append(it)
                if it.stmts:
                    groups.append((labels, it.stmts))
                    labels = []
            else:
                raise NotImplementedError("instruction hors case dans switch")
        if labels:
            groups.append((labels, []))
        lines = [p + f"{var} = {self.e(n.cond)}"]
        first = True
        for labs, stmts in groups:
            stmts = list(stmts)
            if stmts and isinstance(stmts[-1], c_ast.Break):
                stmts.pop()
            elif stmts and not isinstance(stmts[-1], c_ast.Return) and (labs, stmts) != groups[-1]:
                raise NotImplementedError("fallthrough avec code")
            if any(isinstance(l, c_ast.Default) for l in labs):
                head = "else:"
            else:
                cond = " or ".join(f"{var} == {self.e(l.expr)}" for l in labs)
                head = ("if " if first else "elif ") + cond + ":"
            body = []
            for st in stmts:
                body += self.s(st, ind + 1, in_switch=True)
            lines += [p + head] + (body or ["    " * (ind + 1) + "pass"])
            first = False
        return lines

    def func(self, f: c_ast.FuncDef) -> list[str]:
        params = []
        if f.decl.type.args:
            for prm in f.decl.type.args.params:
                if prm.name and prm.name != "fe":
                    params.append(prm.name)
        lines = [f"    def {f.decl.name}({', '.join(['self'] + params)}):"]
        lines += self.s(f.body, 2)
        return lines


def main() -> int:
    text, defines = preprocess(SRC.read_text(encoding="utf-8"))
    ast = c_parser.CParser().parse(text, filename=str(SRC))
    g = Gen()

    consts, funcs = [], []
    hdr = SRC.with_name("mxl5005s.h").read_text(encoding="utf-8")
    for m in re.finditer(r"^#define\s+(\w+)\s+(\S+)", hdr, re.M):
        defines.setdefault(m.group(1), m.group(2))
    for k, v in defines.items():
        if re.fullmatch(r"\(?-?(0x[0-9a-fA-F]+|\d+)[uUlL]*\)?", v):
            consts.append(f"{k} = {re.sub(r'[uUlL]+', '', v)}")
    for ext in ast.ext:
        if isinstance(ext, c_ast.Decl) and isinstance(ext.type, c_ast.Enum):
            val = -1
            for en in ext.type.values.enumerators:
                val = int(g.e(en.value), 0) if en.value is not None else val + 1
                consts.append(f"{en.name} = {val}")
        elif isinstance(ext, c_ast.FuncDef) and ext.decl.name not in HAND_WRITTEN:
            funcs += g.func(ext) + [""]

    header = f'''"""FICHIER GÉNÉRÉ par tools/c2py_mxl5005s.py — ne pas éditer.

Source : Linux drivers/media/tuners/mxl5005s.c (GPL-2.0, code de référence
MaxLinear / Realtek). Partie calcul uniquement : aucune E/S ici.
"""
# ruff: noqa


def _u32(x):
    return x & 0xFFFFFFFF


def _udiv(a, b):
    return _u32(a) // _u32(b)


def _umod(a, b):
    return _u32(a) % _u32(b)

'''
    body = header + "\n".join(consts) + "\n\n\nclass MXL5005SBase:\n" + "\n".join(funcs)
    OUT.write_text(body, encoding="utf-8")
    print(f"{OUT} : {len(consts)} constantes, {sum(1 for l in funcs if l.startswith('    def '))} fonctions")
    return 0


if __name__ == "__main__":
    sys.exit(main())
