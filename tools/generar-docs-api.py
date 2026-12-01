#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Genera la referencia de API estilo Javadoc de la Concesionaria Multimarcas.

Lee los fuentes Java de src/ y produce un sitio estatico en docs/api/ con:
  - una pagina de resumen (index.html),
  - una pagina por clase/interfaz/enumeracion,
  - relaciones entre tipos (herencia, implementacion, composicion, uso, creacion),
  - arbol de jerarquia e indice general.

Uso:
    python3 tools/generar-docs-api.py
    python3 tools/generar-docs-api.py --dump     # solo muestra el modelo detectado
    python3 tools/generar-docs-api.py --check    # solo valida los enlaces del sitio

No requiere dependencias externas.
"""

from __future__ import annotations

import html
import posixpath
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SRC = ROOT / "src"
OUT = ROOT / "docs" / "api"

MODIFIERS = {
    "public", "protected", "private", "static", "final", "abstract",
    "synchronized", "native", "transient", "volatile", "strictfp", "default",
}

ALLOWED_TAGS = r"(?:p|ul|ol|li|b|i|em|strong|code|pre|br|tt|dl|dt|dd)"

PACKAGE_LABEL = {
    "diseno": "Reglas y moldes base",
    "diseno.entidades": "Entidades del dominio",
    "diseno.interfaces": "Contratos e interfaces",
    "diseno.enums": "Enumeraciones permitidas",
    "diseno.excepciones": "Excepciones del dominio",
    "negocio": "Operacion diaria",
    "negocio.vehiculos": "Vehiculos concretos",
    "negocio.servicios": "Servicios y persistencia",
    "negocio.consola": "Interfaz por consola",
}


# --------------------------------------------------------------------------
# Utilidades de texto
# --------------------------------------------------------------------------
def skip_string(s: str, i: int) -> int:
    """Devuelve el indice posterior al literal de cadena que empieza en i."""
    i += 1
    n = len(s)
    while i < n:
        c = s[i]
        if c == "\\":
            i += 2
            continue
        if c == '"':
            return i + 1
        i += 1
    return n


def skip_char_literal(s: str, i: int) -> int:
    i += 1
    n = len(s)
    while i < n:
        c = s[i]
        if c == "\\":
            i += 2
            continue
        if c == "'":
            return i + 1
        i += 1
    return n


def match_brace(s: str, i: int) -> int:
    """s[i] == '{'. Devuelve el indice del '}' balanceado."""
    depth = 0
    n = len(s)
    while i < n:
        c = s[i]
        if c == '"':
            i = skip_string(s, i)
            continue
        if c == "'":
            i = skip_char_literal(s, i)
            continue
        if s.startswith("//", i):
            j = s.find("\n", i)
            i = n if j == -1 else j + 1
            continue
        if s.startswith("/*", i):
            j = s.find("*/", i + 2)
            i = n if j == -1 else j + 2
            continue
        if c == "{":
            depth += 1
        elif c == "}":
            depth -= 1
            if depth == 0:
                return i
        i += 1
    return n - 1


def split_top(text: str, sep: str = ",") -> list[str]:
    """Divide por sep respetando parentesis y genericos."""
    out, buf = [], []
    depth = 0
    i, n = 0, len(text)
    while i < n:
        c = text[i]
        if c in "(<[":
            depth += 1
        elif c in ")>]":
            depth -= 1
        if c == sep and depth == 0:
            out.append("".join(buf))
            buf = []
        else:
            buf.append(c)
        i += 1
    if buf:
        out.append("".join(buf))
    return [x.strip() for x in out if x.strip()]


def first_sentence(text: str, limit: int = 240) -> str:
    plain = re.sub(r"\{@\w+\s*([^}]*)\}", r"\1", text)
    plain = re.sub(r"<[^>]+>", " ", plain)
    plain = re.sub(r"\s+", " ", plain).strip()
    m = re.search(r"(?<=[.:])\s", plain)
    if m:
        plain = plain[: m.start() + 1]
    if len(plain) > limit:
        plain = plain[: limit - 1].rstrip() + "…"
    return plain


# --------------------------------------------------------------------------
# Javadoc
# --------------------------------------------------------------------------
def parse_javadoc(raw: str | None) -> tuple[str, dict[str, list[str]]]:
    """Devuelve (descripcion, tags) de un bloque /** ... */."""
    if not raw:
        return "", {}
    body = raw[3:-2] if raw.endswith("*/") else raw[3:]
    lines = []
    for line in body.splitlines():
        line = line.rstrip()
        line = re.sub(r"^\s*\* ?", "", line)
        lines.append(line)
    desc_lines: list[str] = []
    tags: dict[str, list[str]] = {}
    current: str | None = None
    for line in lines:
        m = re.match(r"^\s*@(\w+)\s*(.*)$", line)
        if m:
            current = m.group(1)
            tags.setdefault(current, []).append(m.group(2).strip())
        elif current is None:
            desc_lines.append(line)
        else:
            if tags[current]:
                tags[current][-1] += " " + line.strip()
            else:
                tags[current].append(line.strip())
    desc = "\n".join(desc_lines).strip()
    desc = re.sub(r"\n{3,}", "\n\n", desc)
    return desc, {k: [re.sub(r"\s+", " ", v).strip() for v in vals] for k, vals in tags.items()}


def dedent_code(text: str) -> str:
    lines = [l.strip() for l in text.strip().splitlines()]
    return " ".join(l for l in lines if l)


# --------------------------------------------------------------------------
# Modelo
# --------------------------------------------------------------------------
class Member:
    def __init__(self, kind, name, raw, body="", mods=None, ret="", params=None, throws=None, value=""):
        self.kind = kind
        self.name = name
        self.raw = raw
        self.body = body
        self.mods = mods or []
        self.ret = ret
        self.params = params or []
        self.throws = throws or []
        self.value = value
        self.desc = ""
        self.tags: dict[str, list[str]] = {}
        self.anchor = ""

    @property
    def params_label(self) -> str:
        return ", ".join(t for t, _ in self.params)


class TypeDoc:
    def __init__(self, **kw):
        self.name = kw["name"]
        self.package = kw["package"]
        self.kind = kw["kind"]
        self.mods = kw["mods"]
        self.extends = kw["extends"]
        self.implements = kw["implements"]
        self.type_params = kw["type_params"]
        self.desc = kw["desc"]
        self.tags = kw["tags"]
        self.fields: list[Member] = []
        self.constructors: list[Member] = []
        self.methods: list[Member] = []
        self.constants: list[Member] = []
        self.page = f"{self.package.replace('.', '/')}/{self.name}.html"

    # etiqueta legible -----------------------------------------------------
    @property
    def label(self) -> str:
        if self.name.endswith("Exception") and self.kind == "class":
            return "Excepción"
        if self.kind == "interface":
            return "Interfaz"
        if self.kind == "enum":
            return "Enumeración"
        if "abstract" in self.mods:
            return "Clase abstracta"
        return "Clase"

    @property
    def is_project_interface(self) -> bool:
        return self.kind == "interface"

    @property
    def full_name(self) -> str:
        return f"{self.package}.{self.name}"

    @property
    def all_members(self) -> list[Member]:
        return self.constants + self.fields + self.constructors + self.methods


# --------------------------------------------------------------------------
# Parseo de fuentes
# --------------------------------------------------------------------------
def parse_members(body: str, type_name: str, is_enum: bool) -> list[Member]:
    members: list[Member] = []
    i, n = 0, len(body)
    pending = None
    while i < n:
        if body[i].isspace() or body[i] == ";":
            i += 1
            continue
        if body.startswith("/**", i):
            j = body.find("*/", i + 3)
            if j == -1:
                break
            pending = body[i: j + 2]
            i = j + 2
            continue
        if body.startswith("//", i):
            j = body.find("\n", i)
            i = n if j == -1 else j + 1
            continue
        if body.startswith("/*", i):
            j = body.find("*/", i + 2)
            i = n if j == -1 else j + 2
            continue

        start = i
        paren = 0
        term = None
        while i < n:
            c = body[i]
            if c == '"':
                i = skip_string(body, i)
                continue
            if c == "'":
                i = skip_char_literal(body, i)
                continue
            if c == "(":
                paren += 1
            elif c == ")":
                paren -= 1
            elif paren == 0:
                if c == ";":
                    term = ";"
                    break
                if c == "{":
                    term = "{"
                    break
                if is_enum and c == ",":
                    term = ","
                    break
            i += 1
        if term is None:
            break
        head = body[start:i].strip()
        mbody = ""
        if term == "{":
            close = match_brace(body, i)
            mbody = body[i: close + 1]
            i = close + 1
        else:
            i += 1

        doc_raw, pending = pending, None
        if not head:
            continue
        m = classify(head, mbody, type_name, is_enum)
        if m is None:
            continue
        m.desc, m.tags = parse_javadoc(doc_raw)
        members.append(m)
    return members


def classify(head: str, mbody: str, type_name: str, is_enum: bool) -> Member | None:
    if is_enum and re.match(r"^[A-Z][A-Z0-9_]*\s*(\(|$)", head):
        name = re.match(r"^([A-Z][A-Z0-9_]*)", head).group(1)
        return Member("enum_constant", name, head, mbody)

    first_paren = head.find("(")
    if first_paren != -1 and "=" not in head[:first_paren]:
        m = re.match(
            r"^(?P<pre>.*?)\((?P<params>.*)\)\s*(?:throws\s+(?P<throws>[^{]+?))?$",
            head,
            re.S,
        )
        if not m:
            return None
        pre = re.sub(r"\s+", " ", m.group("pre")).strip()
        pre = re.sub(r"^(?:@[\w.]+(?:\([^)]*\))?\s*)+", "", pre)
        words = pre.split()
        mods = []
        while words and words[0] in MODIFIERS:
            mods.append(words.pop(0))
        rest = " ".join(words).strip()
        nm = re.search(r"(\w+)$", rest)
        if not nm:
            return None
        name = nm.group(1)
        ret = rest[: nm.start()].strip()
        kind = "constructor" if name == type_name else "method"
        throws = [re.sub(r"\s+", " ", x) for x in split_top(m.group("throws") or "")]
        params = []
        for p in split_top(m.group("params")):
            p = re.sub(r"\s+", " ", p).strip()
            parts = p.split(" ")
            if len(parts) >= 2:
                params.append((" ".join(parts[:-1]), parts[-1]))
            elif parts:
                params.append((parts[0], ""))
        return Member(kind, name, head, mbody, mods=mods, ret=ret, params=params, throws=throws)

    left = head.split("=", 1)[0] if "=" in head else head
    left = re.sub(r"^(?:@[\w.]+(?:\([^)]*\))?\s*)+", "", left.strip())
    words = re.sub(r"\s+", " ", left).strip().split()
    mods = []
    while words and words[0] in MODIFIERS:
        mods.append(words.pop(0))
    if not words or len(words) < 2:
        return None
    name = words[-1]
    ftype = " ".join(words[:-1])
    value = head.split("=", 1)[1].strip() if "=" in head else ""
    return Member("field", name, head, mbody, mods=mods, ret=ftype, value=value)


def parse_java(path: Path) -> TypeDoc:
    text = path.read_text(encoding="utf-8")
    pkg_m = re.search(r"^\s*package\s+([\w.]+)\s*;", text, re.M)
    package = pkg_m.group(1) if pkg_m else ""
    base = pkg_m.end() if pkg_m else 0

    tm = re.search(r"(?<![\w.])(class|interface|enum)\s+(\w+)", text[base:])
    if not tm:
        raise SystemExit(f"No se encontro declaracion de tipo en {path}")
    kind, name = tm.group(1), tm.group(2)
    kw_start = base + tm.start()
    line_start = text.rfind("\n", 0, kw_start) + 1
    brace = text.find("{", base + tm.end())
    head = text[line_start:brace].strip()

    type_params = ""
    tp = re.search(r"\b" + name + r"\s*(<[^{]*>)", head)
    if tp:
        type_params = tp.group(1)

    extends: list[str] = []
    implements: list[str] = []
    left = head
    if " implements " in left:
        left, impl = left.split(" implements ", 1)
        implements = split_top(impl)
    if " extends " in left:
        left, ext = left.split(" extends ", 1)
        extends = split_top(ext)

    mods = [w for w in left.split() if w in MODIFIERS]

    close = match_brace(text, brace)
    body = text[brace + 1: close]

    class_doc = None
    prev = text.rfind("*/", 0, line_start)
    if prev != -1 and not text[prev + 2: line_start].strip():
        start_doc = text.rfind("/**", 0, prev)
        if start_doc != -1:
            class_doc = text[start_doc: prev + 2]

    desc, tags = parse_javadoc(class_doc)
    t = TypeDoc(
        name=name, package=package, kind=kind, mods=mods,
        extends=extends, implements=implements, type_params=type_params,
        desc=desc, tags=tags,
    )

    is_enum = kind == "enum"
    for m in parse_members(body, name, is_enum):
        if m.kind == "enum_constant":
            t.constants.append(m)
        elif m.kind == "field":
            if m.name == "serialVersionUID":
                continue
            t.fields.append(m)
        elif m.kind == "constructor":
            t.constructors.append(m)
        else:
            t.methods.append(m)

    # anclas con desambiguacion
    seen: dict[str, int] = {}
    for m in t.constants + t.fields + t.constructors + t.methods:
        if m.kind == "enum_constant":
            stem = "constante-" + slug(m.name)
        elif m.kind == "field":
            stem = "campo-" + slug(m.name)
        elif m.kind == "constructor":
            stem = "constructor-" + slug(m.name)
        else:
            stem = "metodo-" + slug(m.name)
        count = seen.get(stem, 0)
        seen[stem] = count + 1
        m.anchor = stem if count == 0 else f"{stem}-{count + 1}"
    return t


def slug(name: str) -> str:
    return re.sub(r"[^a-z0-9]+", "-", name.lower()).strip("-")


# --------------------------------------------------------------------------
# Relaciones
# --------------------------------------------------------------------------
class Graph:
    def __init__(self, types: list[TypeDoc]):
        self.types = types
        self.by_name = {t.name: t for t in types}
        self.edges = {k: [] for k in ("hereda", "implementa", "tiene", "usa", "crea", "lanza")}
        self.build()

    def refs(self, text: str) -> list[str]:
        found = []
        for ident in re.findall(r"\b([A-Z]\w*)\b", text or ""):
            t = self.by_name.get(ident)
            if t and t.name not in found:
                found.append(t.name)
        return found

    def add(self, kind: str, src: str, dst: str) -> None:
        if src == dst or dst not in self.by_name:
            return
        pair = (src, dst)
        if pair not in self.edges[kind]:
            self.edges[kind].append(pair)

    def build(self) -> None:
        for t in self.types:
            for parent in t.extends:
                base = parent.split("<")[0].strip()
                self.add("hereda", t.name, base)
            for iface in t.implements:
                base = iface.split("<")[0].strip()
                self.add("implementa", t.name, base)
            for f in t.fields:
                for r in self.refs(f.ret):
                    self.add("tiene", t.name, r)
            for m in t.methods + t.constructors:
                for r in self.refs(m.ret):
                    self.add("usa", t.name, r)
                for ptype, _ in m.params:
                    for r in self.refs(ptype):
                        self.add("usa", t.name, r)
                for thr in m.throws:
                    for r in self.refs(thr):
                        self.add("usa", t.name, r)
                        self.add("lanza", t.name, r)
                for r in re.findall(r"\bnew\s+([A-Z]\w*)\s*(?:<[^>]*>)?\s*\(", m.body or ""):
                    if r in self.by_name:
                        self.add("crea", t.name, r)
                        if r.endswith("Exception"):
                            self.add("lanza", t.name, r)
            # excepciones instanciadas dentro de cuerpos de metodos ya cubiertas arriba

    # consultas -------------------------------------------------------------
    def outgoing(self, kind: str, name: str) -> list[TypeDoc]:
        return [self.by_name[d] for s, d in self.edges[kind] if s == name]

    def incoming(self, kind: str, name: str) -> list[TypeDoc]:
        return [self.by_name[s] for s, d in self.edges[kind] if d == name]

    def children(self, name: str) -> list[TypeDoc]:
        return self.incoming("hereda", name)

    def implementations(self, name: str) -> list[TypeDoc]:
        return self.incoming("implementa", name)


# --------------------------------------------------------------------------
# Render de Javadoc inline
# --------------------------------------------------------------------------
class DocRenderer:
    def __init__(self, graph: Graph):
        self.graph = graph

    def link(self, target: str, label: str | None, current: TypeDoc, page: str) -> str:
        target = target.strip()
        label_html = html.escape(label) if label else None
        if target.startswith("#"):
            member = target[1:]
            name = member.split("(")[0]
            anchor = self._anchor(current, name)
            if anchor:
                return f'<a href="#{anchor}">{label_html or html.escape(name)}</a>'
            return f"<code>{html.escape(name)}</code>"
        if "#" in target:
            cls, member = target.split("#", 1)
            name = member.split("(")[0]
            t = self.graph.by_name.get(cls)
            if t:
                anchor = self._anchor(t, name)
                href = posixpath.relpath(t.page, posixpath.dirname(page) or ".")
                if anchor:
                    return f'<a href="{href}#{anchor}">{label_html or html.escape(name)}</a>'
                return f'<a href="{href}">{label_html or html.escape(t.name)}</a>'
            return f"<code>{html.escape(label or cls)}</code>"
        t = self.graph.by_name.get(target)
        if t:
            href = posixpath.relpath(t.page, posixpath.dirname(page) or ".")
            return f'<a href="{href}">{label_html or html.escape(t.name)}</a>'
        return f"<code>{html.escape(label or target)}</code>"

    @staticmethod
    def _anchor(t: TypeDoc, name: str) -> str | None:
        for m in t.all_members:
            if m.name == name:
                return m.anchor
        return None

    def inline(self, text: str, current: TypeDoc, page: str) -> str:
        if not text:
            return ""
        store: list[str] = []

        def ph(value: str) -> str:
            store.append(value)
            return f"\x01{len(store) - 1}\x01"

        def link_repl(m):
            target = m.group(1)
            label = (m.group(2) or "").strip() or None
            return ph(self.link(target, label, current, page))

        text = re.sub(r"\{@link\s+([^}\s]+)(?:\s+([^}]+))?\}", link_repl, text)
        text = re.sub(r"\{@linkplain\s+([^}\s]+)(?:\s+([^}]+))?\}", link_repl, text)
        text = re.sub(
            r"\{@code\s+([^}]+)\}",
            lambda m: ph(f"<code>{html.escape(dedent_code(m.group(1)))}</code>"),
            text,
        )
        text = re.sub(
            r"\{@(?:literal|value)\s+([^}]+)\}",
            lambda m: ph(html.escape(dedent_code(m.group(1)))),
            text,
        )
        text = re.sub(r"</?" + ALLOWED_TAGS + r"[^>]*>", lambda m: ph(m.group(0)), text)
        text = html.escape(text)
        text = re.sub(r"\x01(\d+)\x01", lambda m: store[int(m.group(1))], text)
        return text

    @staticmethod
    def paragraphs(text: str) -> str:
        """Envuelve en <p> solo los tramos de texto que no son ya bloques HTML."""
        out: list[str] = []
        for block in re.split(r"\n\s*\n", text):
            block = block.strip()
            if not block:
                continue
            m = re.search(r"<(?:p|ul|ol|dl|pre|table|blockquote)\b", block, re.I)
            if block.startswith("<") or not m:
                out.append(block if block.startswith("<") else f"<p>{block}</p>")
            else:
                head = block[: m.start()].strip()
                if head:
                    out.append(f"<p>{head}</p>")
                out.append(block[m.start():])
        return "\n".join(out)

    def render(self, text: str, current: TypeDoc, page: str) -> str:
        if not text:
            return ""
        return self.paragraphs(self.inline(text, current, page))


# --------------------------------------------------------------------------
# CSS
# --------------------------------------------------------------------------
CSS = r"""
:root{
  --bg:#f7f9fc;--surface:#fff;--surface-2:#eef2f9;--text:#1a2233;--muted:#5c667f;
  --border:#dbe2ee;--accent:#3b5bfd;--accent-soft:#e7ecff;
  --diseno:#7c4dff;--diseno-soft:#f2ecff;--negocio:#0e9f6e;--negocio-soft:#e4f7ef;
  --code-bg:#f3f5fa;--header:#1c2740;--header-2:#2b3c63;
  --mono:ui-monospace,"SF Mono",Menlo,Consolas,monospace;
  --radius:12px;--shadow:0 6px 24px rgba(26,34,51,.07);
}
@media (prefers-color-scheme:dark){
  :root{
    --bg:#0f121b;--surface:#171b27;--surface-2:#1f2433;--text:#e7eaf5;--muted:#9aa3bf;
    --border:#2c3246;--accent:#7b93ff;--accent-soft:#232c52;
    --diseno:#b49aff;--diseno-soft:#2a2245;--negocio:#3ad29f;--negocio-soft:#153229;
    --code-bg:#131722;--header:#0b0f18;--header-2:#1d2942;--shadow:0 6px 24px rgba(0,0,0,.4);
  }
}
*{box-sizing:border-box}
body{margin:0;background:var(--bg);color:var(--text);
  font:16px/1.6 -apple-system,BlinkMacSystemFont,"Segoe UI",Roboto,Helvetica,Arial,sans-serif}
a{color:var(--accent);text-decoration:none}
a:hover{text-decoration:underline}
code{font-family:var(--mono);font-size:.9em;background:var(--code-bg);
  border:1px solid var(--border);border-radius:5px;padding:0 4px}
pre{font-family:var(--mono);background:var(--code-bg);border:1px solid var(--border);
  border-radius:var(--radius);padding:14px 16px;overflow-x:auto;font-size:.9rem}

/* cabecera */
header.barra{background:linear-gradient(135deg,var(--header),var(--header-2));color:#fff;
  padding:14px 22px 0;position:sticky;top:0;z-index:20;box-shadow:0 2px 10px rgba(0,0,0,.16)}
header.barra .marca{display:flex;align-items:baseline;gap:12px;flex-wrap:wrap}
header.barra .marca strong{font-size:1.05rem;letter-spacing:.2px}
header.barra .marca span{color:#b9c4e0;font-size:.82rem}
header.barra nav{margin-top:10px;display:flex;gap:2px;flex-wrap:wrap}
header.barra nav a{color:#dbe3f7;padding:8px 12px;border-radius:8px 8px 0 0;font-size:.88rem}
header.barra nav a:hover{background:rgba(255,255,255,.1);text-decoration:none}
header.barra nav a.activo{background:var(--bg);color:var(--text);font-weight:600}

/* layout */
.layout{max-width:1280px;margin:0 auto;padding:26px 22px 60px;
  display:grid;grid-template-columns:264px minmax(0,1fr);gap:30px}
.sidebar{position:sticky;top:104px;align-self:start;max-height:calc(100vh - 120px);
  overflow:auto;font-size:.88rem}
.sidebar h2{font-size:.72rem;text-transform:uppercase;letter-spacing:.09em;
  color:var(--muted);margin:18px 0 8px}
.sidebar h2:first-child{margin-top:0}
.sidebar ul{list-style:none;margin:0 0 4px;padding:0}
.sidebar li{margin:1px 0}
.sidebar a{display:block;padding:4px 8px;border-radius:7px;color:var(--text)}
.sidebar a:hover{background:var(--surface-2);text-decoration:none}
.sidebar a.activo{background:var(--accent-soft);color:var(--accent);font-weight:600}
.sidebar .pkg{font-weight:600;font-size:.8rem;padding:6px 8px 2px;color:var(--muted);
  display:flex;align-items:center;gap:6px}
.sidebar .dot{width:7px;height:7px;border-radius:50%;display:inline-block}
.sidebar .dot.diseno{background:var(--diseno)}
.sidebar .dot.negocio{background:var(--negocio)}
.sidebar .extra{margin-top:14px;border-top:1px solid var(--border);padding-top:10px}

/* contenido */
main{min-width:0}
h1{font-size:1.85rem;margin:6px 0 4px;line-height:1.2}
h2{font-size:1.22rem;margin:34px 0 10px;padding-bottom:6px;border-bottom:1px solid var(--border)}
h2:first-child{margin-top:0}
h3{font-size:1.02rem;margin:22px 0 8px}
p{margin:8px 0}
.miga{font-size:.82rem;color:var(--muted);margin-bottom:4px}
.miga a{color:var(--muted)}
.meta{display:flex;gap:8px;flex-wrap:wrap;align-items:center;margin:6px 0 18px}
.badge{font-size:.72rem;font-weight:600;letter-spacing:.04em;text-transform:uppercase;
  padding:3px 9px;border-radius:999px;border:1px solid transparent}
.badge.diseno{background:var(--diseno-soft);color:var(--diseno);border-color:var(--diseno)}
.badge.negocio{background:var(--negocio-soft);color:var(--negocio);border-color:var(--negocio)}
.badge.tipo{background:var(--surface-2);color:var(--muted);border-color:var(--border)}
.badge.dep{background:#fff4e3;color:#a05a00;border-color:#e8bb7d}
@media (prefers-color-scheme:dark){.badge.dep{background:#2c2317;color:#f0b162;border-color:#5c4a2a}}

.firma{font-family:var(--mono);font-size:.9rem;background:var(--code-bg);
  border:1px solid var(--border);border-radius:var(--radius);padding:14px 16px;
  overflow-x:auto;white-space:pre;margin:10px 0 16px}
.firma .kw{color:var(--accent)}
.firma .nombre{font-weight:700}

.tarjeta{background:var(--surface);border:1px solid var(--border);border-radius:var(--radius);
  padding:18px 20px;box-shadow:var(--shadow);margin:16px 0}
.grid-2{display:grid;grid-template-columns:repeat(auto-fit,minmax(280px,1fr));gap:16px}

table.tabla{width:100%;border-collapse:collapse;font-size:.93rem;
  background:var(--surface);border:1px solid var(--border);border-radius:var(--radius);overflow:hidden}
table.tabla th{background:var(--surface-2);text-align:left;font-size:.74rem;
  text-transform:uppercase;letter-spacing:.07em;color:var(--muted);padding:9px 12px}
table.tabla td{padding:9px 12px;border-top:1px solid var(--border);vertical-align:top}
table.tabla td:first-child{font-family:var(--mono);font-size:.86rem;white-space:nowrap}
table.tabla tr:hover td{background:var(--surface-2)}
table.tabla.compacta td:first-child{white-space:normal}

.detalle{border-top:1px solid var(--border);padding-top:16px;margin-top:18px}
.detalle:first-of-type{border-top:0;margin-top:6px;padding-top:0}
.firma-mini{font-family:var(--mono);font-size:.88rem;margin:0 0 6px;word-break:break-word}
.firma-mini .kw{color:var(--accent)}
dl.datos{margin:8px 0 0;font-size:.92rem}
dl.datos dt{font-weight:600;color:var(--muted);font-size:.78rem;text-transform:uppercase;
  letter-spacing:.05em;margin-top:8px}
dl.datos dd{margin:2px 0 0 0}
dl.datos dd code{background:transparent;border:0;padding:0;color:var(--accent)}

.relaciones ul{margin:6px 0 0;padding-left:20px}
.relaciones li{margin:3px 0}
.chips{display:flex;flex-wrap:wrap;gap:6px;margin-top:6px}
.chip{font-size:.82rem;padding:3px 10px;border-radius:999px;background:var(--surface-2);
  border:1px solid var(--border)}
.chip.diseno{background:var(--diseno-soft);border-color:var(--diseno);color:var(--diseno)}
.chip.negocio{background:var(--negocio-soft);border-color:var(--negocio);color:var(--negocio)}

/* diagramas */
.diagrama{margin:18px 0;padding:18px;background:var(--surface);border:1px solid var(--border);
  border-radius:var(--radius)}
.diagrama .titulo{font-size:.78rem;text-transform:uppercase;letter-spacing:.08em;
  color:var(--muted);margin-bottom:14px;font-weight:600}
.flujo{display:flex;flex-direction:column;align-items:center;gap:0}
.flujo .paso{display:flex;flex-direction:column;align-items:center}
.flujo .caja{font-family:var(--mono);font-size:.86rem;padding:8px 16px;border-radius:10px;
  background:var(--surface-2);border:1px solid var(--border);text-align:center}
.flujo .caja.diseno{background:var(--diseno-soft);border-color:var(--diseno)}
.flujo .caja.negocio{background:var(--negocio-soft);border-color:var(--negocio)}
.flujo .flecha{color:var(--muted);font-size:.78rem;padding:6px 0;display:flex;
  flex-direction:column;align-items:center;line-height:1.2}
.flujo .flecha::after{content:"↓";font-size:1.1rem}
.fila{display:flex;gap:12px;flex-wrap:wrap;justify-content:center}
.arbol{list-style:none;margin:0;padding-left:0}
.arbol ul{list-style:none;margin:0;padding-left:26px;position:relative}
.arbol ul::before{content:"";position:absolute;left:10px;top:0;bottom:14px;
  border-left:2px solid var(--border)}
.arbol li{position:relative;padding:4px 0 4px 18px}
.arbol ul>li::before{content:"";position:absolute;left:-16px;top:20px;width:22px;
  border-top:2px solid var(--border)}
.arbol .caja{display:inline-block;font-family:var(--mono);font-size:.85rem;
  padding:4px 12px;border-radius:8px;background:var(--surface-2);border:1px solid var(--border)}
.leyenda{display:flex;gap:16px;flex-wrap:wrap;font-size:.8rem;color:var(--muted);margin-top:14px}
.leyenda span{display:flex;align-items:center;gap:6px}

.pie{margin-top:44px;padding-top:16px;border-top:1px solid var(--border);
  font-size:.8rem;color:var(--muted)}

.aviso{border-left:4px solid var(--accent);background:var(--accent-soft);
  padding:12px 16px;border-radius:0 10px 10px 0;font-size:.92rem;margin:16px 0}

@media (max-width:900px){
  .layout{grid-template-columns:1fr;padding:18px 14px 48px}
  .sidebar{position:static;max-height:none;border-bottom:1px solid var(--border);padding-bottom:12px}
  header.barra{position:static}
  h1{font-size:1.5rem}
}
"""


# --------------------------------------------------------------------------
# Render de paginas
# --------------------------------------------------------------------------
def rel_href(from_page: str, to_page: str) -> str:
    return posixpath.relpath(to_page, posixpath.dirname(from_page) or ".")


class Site:
    def __init__(self, types: list[TypeDoc], graph: Graph):
        self.types = types
        self.graph = graph
        self.doc = DocRenderer(graph)
        self.by_pkg: dict[str, list[TypeDoc]] = {}
        for t in types:
            self.by_pkg.setdefault(t.package, []).append(t)
        for lst in self.by_pkg.values():
            lst.sort(key=lambda x: x.name)
        self.pages: dict[str, str] = {}

    # ---------------------------------------------------------------- chrome
    def header(self, page: str, active: str) -> str:
        def a(target, label, key):
            cls = ' class="activo"' if key == active else ""
            return f'<a href="{rel_href(page, target)}"{cls}>{label}</a>'

        return f"""<header class="barra">
  <div class="marca">
    <strong>Concesionaria Multimarcas</strong>
    <span>Referencia de la API · TFI Java</span>
  </div>
  <nav>
    {a('index.html','Resumen','resumen')}
    {a('index.html#tipos-por-paquete','Paquetes','paquetes')}
    {a('relaciones.html','Relaciones','relaciones')}
    {a('arbol-jerarquia.html','Árbol de jerarquía','arbol')}
    {a('indice-general.html','Índice general','indice')}
  </nav>
</header>"""

    def sidebar(self, page: str, active_type: str | None = None) -> str:
        parts = ['<aside class="sidebar">', "<h2>Paquetes</h2>", "<ul>"]
        act = ' class="activo"' if active_type is None and page == "index.html" else ""
        parts.append(
            f'<li><a href="{rel_href(page, "index.html")}"{act}>Resumen general</a></li>'
        )
        for pkg in sorted(self.by_pkg):
            dot = "diseno" if pkg.startswith("diseno") else "negocio"
            parts.append(
                f'<li class="pkg"><span class="dot {dot}"></span>{pkg}'
                f'<span style="font-weight:400"> ({len(self.by_pkg[pkg])})</span></li>'
            )
            parts.append("<li><ul>")
            for t in self.by_pkg[pkg]:
                cls = ' class="activo"' if t.name == active_type else ""
                parts.append(
                    f'<li><a href="{rel_href(page, t.page)}"{cls}>{t.name}</a></li>'
                )
            parts.append("</ul></li>")
        parts.append("</ul>")
        parts.append('<div class="extra"><h2>Referencia</h2><ul>')
        for target, label in (
            ("relaciones.html", "Mapa de relaciones"),
            ("arbol-jerarquia.html", "Árbol de jerarquía"),
            ("indice-general.html", "Índice general"),
        ):
            parts.append(f'<li><a href="{rel_href(page, target)}">{label}</a></li>')
        parts.append("</ul></div>")
        parts.append('<div class="extra"><h2>Otros documentos</h2><ul>')
        parts.append(f'<li><a href="{rel_href(page, "../../explicacion/index.html")}">Explicación interactiva</a></li>')
        parts.append(f'<li><a href="{rel_href(page, "../../README.md")}">README técnico</a></li>')
        parts.append(f'<li><a href="{rel_href(page, "../../ayuda.md")}">Guía de uso</a></li>')
        parts.append("</ul></div>")
        parts.append("</aside>")
        return "\n".join(parts)

    def page(self, path: str, title: str, active: str, body: str,
             active_type: str | None = None) -> None:
        html_doc = f"""<!doctype html>
<html lang="es">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>{html.escape(title)}</title>
<link rel="stylesheet" href="{rel_href(path, 'estilos.css')}">
</head>
<body>
{self.header(path, active)}
<div class="layout">
{self.sidebar(path, active_type)}
<main>
{body}
<div class="pie">
  Documentación generada a partir de los fuentes en <code>src/</code> ·
  <code>python3 tools/generar-docs-api.py</code> · Concesionaria Multimarcas TFI
</div>
</main>
</div>
</body>
</html>
"""
        self.pages[path] = html_doc

    # ------------------------------------------------------------- helpers
    def type_link(self, page: str, t: TypeDoc, label: str | None = None) -> str:
        return f'<a href="{rel_href(page, t.page)}">{html.escape(label or t.name)}</a>'

    def type_chip(self, page: str, t: TypeDoc) -> str:
        pkg = "diseno" if t.package.startswith("diseno") else "negocio"
        return f'<a class="chip {pkg}" href="{rel_href(page, t.page)}">{t.name}</a>'

    def external_type(self, name: str, page: str) -> str:
        base = name.split("<")[0].strip()
        t = self.graph.by_name.get(base)
        if t:
            return self.type_link(page, t, html.escape(name))
        return f"<code>{html.escape(name)}</code>"

    def signature_html(self, m: Member, is_constructor: bool = False) -> str:
        out = []
        for mod in m.mods:
            out.append(f'<span class="kw">{html.escape(mod)}</span>')
        if m.ret and not is_constructor:
            out.append(html.escape(m.ret))
        params = ", ".join(
            html.escape((pt + " " + pn).strip()) for pt, pn in m.params
        )
        out.append(f'<span class="nombre">{html.escape(m.name)}</span>({params})')
        if m.throws:
            out.append(f'<span class="kw">throws</span> {html.escape(", ".join(m.throws))}')
        return " ".join(out)

    def field_decl_html(self, m: Member) -> str:
        out = [f'<span class="kw">{html.escape(x)}</span>' for x in m.mods]
        if m.ret:
            out.append(html.escape(m.ret))
        out.append(f'<span class="nombre">{html.escape(m.name)}</span>')
        return " ".join(out)

    def plain_signature(self, m: Member) -> str:
        mods = " ".join(m.mods)
        ret = m.ret + " " if m.ret else ""
        params = ", ".join((pt + " " + pn).strip() for pt, pn in m.params)
        thr = f" throws {', '.join(m.throws)}" if m.throws else ""
        return (mods + " " + ret + m.name + "(" + params + ")" + thr).strip()

    def render_doc(self, m: Member, t: TypeDoc, page: str) -> str:
        return self.doc.render(m.desc, t, page)

    def datos_block(self, m: Member, t: TypeDoc, page: str) -> str:
        dl = []
        params_doc = m.tags.get("param", [])
        for text in params_doc:
            pname, _, pdesc = text.partition(" ")
            dl.append(
                f"<dt>Parámetro</dt><dd><code>{html.escape(pname)}</code> — "
                f"{self.doc.inline(pdesc, t, page)}</dd>"
            )
        for text in m.tags.get("return", []):
            dl.append(f"<dt>Devuelve</dt><dd>{self.doc.inline(text, t, page)}</dd>")
        for text in m.tags.get("throws", []):
            ename, _, edesc = text.partition(" ")
            dl.append(
                f"<dt>Lanza</dt><dd><code>{html.escape(ename)}</code> — "
                f"{self.doc.inline(edesc, t, page)}</dd>"
            )
        for text in m.tags.get("see", []):
            dl.append(f"<dt>Ver también</dt><dd>{self.doc.inline(text, t, page)}</dd>")
        if not dl:
            return ""
        return '<dl class="datos">' + "".join(dl) + "</dl>"

    # ---------------------------------------------------------------- index
    def build_index(self) -> None:
        page = "index.html"
        total_methods = sum(len(t.methods) for t in self.types)
        total_fields = sum(len(t.fields) + len(t.constants) for t in self.types)

        rows = []
        for pkg in sorted(self.by_pkg):
            rows.append(
                f'<h2 id="pkg-{pkg}">Paquete <code>{pkg}</code> '
                f'<span style="font-weight:400;font-size:.9rem;color:var(--muted)">'
                f'— {PACKAGE_LABEL.get(pkg, "")}</span></h2>'
            )
            rows.append('<table class="tabla compacta"><thead><tr>'
                        "<th>Nombre</th><th>Tipo</th><th>Descripción</th>"
                        "</tr></thead><tbody>")
            for t in self.by_pkg[pkg]:
                desc = first_sentence(t.desc) or "—"
                rows.append(
                    "<tr>"
                    f"<td><a href=\"{t.page}\"><strong>{t.name}</strong></a></td>"
                    f"<td>{t.label}</td>"
                    f"<td>{html.escape(desc)}</td>"
                    "</tr>"
                )
            rows.append("</tbody></table>")

        # diagramas
        def caja(nombre: str) -> str:
            t = self.graph.by_name.get(nombre)
            if not t:
                return f'<span class="caja">{html.escape(nombre)}</span>'
            etiqueta = nombre
            if "abstract" in t.mods:
                etiqueta += " · abstract"
            elif t.kind == "interface":
                etiqueta += " · interfaz"
            top = "diseno" if t.package.startswith("diseno") else "negocio"
            return f'<a class="caja {top}" href="{t.page}">{html.escape(etiqueta)}</a>'

        def subarbol(nombre: str, seen: set[str]) -> str:
            t = self.graph.by_name.get(nombre)
            if not t or nombre in seen:
                return ""
            seen = seen | {nombre}
            hijos = [c for c in self.graph.children(nombre) if c.name not in seen]
            if not hijos:
                return caja(nombre)
            inner = "".join(f"<li>{subarbol(c.name, seen)}</li>" for c in hijos)
            return caja(nombre) + f"<ul>{inner}</ul>"

        jerarquia_vehiculos = subarbol("Vehiculo", set())
        jerarquia_excepciones = subarbol("ConcesionariaException", set())

        diagramas = f"""
<div class="grid-2">
  <div class="diagrama">
    <div class="titulo">Jerarquía de vehículos</div>
    <ul class="arbol">
      <li>{caja("IDescriptibleDirectivo")}
        <ul>
          <li>{jerarquia_vehiculos}</li>
        </ul>
      </li>
    </ul>
    <div class="leyenda"><span>─── herencia / implementación</span></div>
  </div>

  <div class="diagrama">
    <div class="titulo">Cadena de arranque y composición</div>
    <div class="flujo">
      <div class="paso">{caja("Main")}</div>
      <div class="flecha">crea</div>
      <div class="paso">
        <div class="fila">
          {caja("MenuConsola")}
          {caja("ValidadorDataEntry")}
        </div>
      </div>
      <div class="flecha">tiene</div>
      <div class="paso">{caja("GestorConcesionaria")}</div>
      <div class="flecha">tiene (IPersistibleArchivo)</div>
      <div class="paso">
        <div class="fila">
          {caja("ArchivoVehiculosPersistidor")}
          {caja("ArchivoClientesPersistidor")}
          {caja("ArchivoVentasPersistidor")}
        </div>
      </div>
      <div class="flecha">lee / escribe</div>
      <div class="paso"><span class="caja">datos/vehiculos.csv · clientes.csv · ventas.csv</span></div>
    </div>
  </div>
</div>

<div class="diagrama">
  <div class="titulo">Excepciones del dominio</div>
  <ul class="arbol">
    <li>{jerarquia_excepciones}</li>
  </ul>
</div>
"""

        body = f"""
<div class="miga">Referencia de la API</div>
<h1>Concesionaria Multimarcas · Referencia de la API</h1>
<div class="meta">
  <span class="badge tipo">{len(self.types)} tipos</span>
  <span class="badge tipo">{total_methods} métodos</span>
  <span class="badge tipo">{total_fields} campos y constantes</span>
  <span class="badge tipo">{len(self.by_pkg)} paquetes</span>
</div>

<p>Aplicación de consola en Java para administrar una concesionaria multimarcas
(vehículos, clientes y ventas) con persistencia en archivos de texto.
Esta página documenta <strong>todas las clases, interfaces y enumeraciones</strong> del proyecto,
sus métodos y las relaciones que las conectan.</p>

<div class="aviso">
<strong>Cómo leer esta referencia.</strong> Empezá por los paquetes de abajo, abrí la clase que te
interese y usá la sección <em>Relaciones</em> de cada página para saltar a las clases conectadas.
La página <a href="relaciones.html">Relaciones</a> muestra el mapa completo y la
<a href="arbol-jerarquia.html">jerarquía</a> muestra el árbol de herencia.
</div>

<h2>Arquitectura en dos capas y siete subpaquetes</h2>
<p>El proyecto aplica el esquema <strong>Diseño vs. Negocio</strong>: <code>diseno</code> contiene las
reglas y los moldes (entidades, interfaces, enums y excepciones), y <code>negocio</code> contiene la
operación concreta (vehículos, servicios/persistencia y consola). Los subpaquetes solo ordenan los
archivos; la separación de fondo sigue siendo entre diseño y negocio.</p>
{diagramas}

<h2 id="tipos-por-paquete">Tipos por paquete</h2>
{''.join(rows)}
"""
        self.page(page, "Referencia de la API · Concesionaria Multimarcas", "resumen", body)

    # ------------------------------------------------------------ paquetes
    def build_packages(self) -> None:
        for pkg, types in self.by_pkg.items():
            page = f"{pkg.replace('.', '/')}/paquete.html"
            top = "diseno" if pkg.startswith("diseno") else "negocio"
            rows = "".join(
                "<tr>"
                f'<td><a href="{t.name}.html"><strong>{t.name}</strong></a></td>'
                f"<td>{t.label}</td>"
                f"<td>{html.escape(first_sentence(t.desc) or '—')}</td>"
                "</tr>"
                for t in types
            )
            body = f"""
<div class="miga"><a href="{rel_href(page, 'index.html')}">Resumen</a> › Paquete</div>
<h1>Paquete <code>{pkg}</code></h1>
<div class="meta">
  <span class="badge {top}">{pkg}</span>
  <span class="badge tipo">{len(types)} tipos</span>
</div>
<p>{PACKAGE_LABEL.get(pkg, '')}.</p>
<table class="tabla compacta"><thead><tr>
<th>Nombre</th><th>Tipo</th><th>Descripción</th>
</tr></thead><tbody>{rows}</tbody></table>
"""
            self.page(page, f"Paquete {pkg}", pkg, body)

    # -------------------------------------------------------------- clase
    def build_type(self, t: TypeDoc) -> None:
        page = t.page
        d = self.doc

        decl = []
        if t.mods:
            decl.append(" ".join(t.mods))
        decl.append(t.kind)
        decl.append(t.name + t.type_params)
        if t.extends:
            decl.append("extends " + ", ".join(t.extends))
        if t.implements:
            decl.append("implements " + ", ".join(t.implements))
        declaracion = " ".join(decl)

        # jerarquia
        def nodo(name: str, tp: TypeDoc | None, inner: str = "") -> str:
            label = self.type_link(page, tp, tp.full_name) if tp else f"<code>{html.escape(name)}</code>"
            return f"<li>{label}" + (f"<ul>{inner}</ul>" if inner else "") + "</li>"

        hijos = "".join(nodo(c.name, c) for c in self.graph.children(t.name))
        nodo_self = nodo(t.name, t, hijos)

        if t.kind == "interface":
            jerarquia = f'<ul class="arbol">{nodo_self}</ul>'
        else:
            cadena: list[tuple[str, TypeDoc | None]] = []
            parent = t.extends[0].split("<")[0].strip() if t.extends else None
            guard = 0
            while parent and guard < 12:
                pt = self.graph.by_name.get(parent)
                cadena.append((parent, pt))
                parent = pt.extends[0].split("<")[0].strip() if pt and pt.extends else None
                guard += 1
            inner = nodo_self
            for name, pt in cadena:  # sube desde el padre directo hacia la raiz
                inner = nodo(name, pt, inner)
            raiz = "java.lang.Enum" if t.kind == "enum" else "java.lang.Object"
            jerarquia = f'<ul class="arbol">{nodo(raiz, None, inner)}</ul>'

        # relaciones
        rel = []
        if t.extends:
            rel.append(("Hereda de", ", ".join(self.external_type(x, page) for x in t.extends)))
        if t.implements:
            rel.append(("Implementa", ", ".join(self.external_type(x, page) for x in t.implements)))
        sub = self.graph.children(t.name)
        if sub:
            rel.append(("Es extendida por", ", ".join(self.type_link(page, c) for c in sub)))
        impls = self.graph.implementations(t.name)
        if impls:
            rel.append(("Es implementada por", ", ".join(self.type_link(page, c) for c in impls)))
        has = self.graph.outgoing("tiene", t.name)
        if has:
            rel.append(("Tiene (composición / asociación)",
                        ", ".join(self.type_chip(page, c) for c in has)))
        held_by = self.graph.incoming("tiene", t.name)
        if held_by:
            rel.append(("Aparece en campos de", ", ".join(self.type_chip(page, c) for c in held_by)))
        used_by = self.graph.incoming("usa", t.name)
        if used_by:
            rel.append(("Es usada por", ", ".join(self.type_chip(page, c) for c in used_by)))
        creates = self.graph.outgoing("crea", t.name)
        if creates:
            rel.append(("Crea instancias de", ", ".join(self.type_chip(page, c) for c in creates)))
        throws = self.graph.outgoing("lanza", t.name)
        if throws:
            rel.append(("Lanza", ", ".join(self.type_chip(page, c) for c in throws)))

        rel_html = "".join(
            f'<div style="margin:8px 0"><strong>{k}:</strong> {v}</div>' for k, v in rel
        ) or "<p>Sin relaciones registradas.</p>"

        # metadatos javadoc
        meta_extra = ""
        if t.tags.get("author") or t.tags.get("version"):
            parts = []
            if t.tags.get("author"):
                parts.append("Autor: " + ", ".join(t.tags["author"]))
            if t.tags.get("version"):
                parts.append("Versión: " + ", ".join(t.tags["version"]))
            meta_extra = f'<p style="font-size:.82rem;color:var(--muted)">{" · ".join(parts)}</p>'

        # constantes de enumeracion
        consts = ""
        if t.constants:
            rows = "".join(
                "<tr>"
                f'<td><a href="#{c.anchor}"><strong>{c.name}</strong></a></td>'
                f"<td>{html.escape(c.raw)}</td>"
                f"<td>{html.escape(first_sentence(c.desc) or '—')}</td>"
                "</tr>"
                for c in t.constants
            )
            consts = f"""
<h2>Resumen de constantes</h2>
<table class="tabla"><thead><tr><th>Constante</th><th>Valor</th><th>Descripción</th></tr></thead>
<tbody>{rows}</tbody></table>"""

        # resumen de campos
        campos = ""
        if t.fields:
            rows = "".join(
                "<tr>"
                f'<td>{html.escape(" ".join(f.mods) + " " + f.ret)}</td>'
                f'<td><a href="#{f.anchor}"><strong>{f.name}</strong></a></td>'
                f"<td>{html.escape(first_sentence(f.desc) or '—')}</td>"
                "</tr>"
                for f in t.fields
            )
            campos = f"""
<h2>Resumen de campos</h2>
<table class="tabla"><thead><tr><th>Tipo</th><th>Campo</th><th>Descripción</th></tr></thead>
<tbody>{rows}</tbody></table>"""

        # constructores
        constructores = ""
        if t.constructors:
            rows = "".join(
                "<tr>"
                f'<td><a href="#{c.anchor}"><strong>{c.name}</strong></a>'
                f"({html.escape(', '.join(pt + ' ' + pn for pt, pn in c.params))})</td>"
                f"<td>{html.escape(first_sentence(c.desc) or '—')}</td>"
                "</tr>"
                for c in t.constructors
            )
            constructores = f"""
<h2>Resumen de constructores</h2>
<table class="tabla"><thead><tr><th>Constructor</th><th>Descripción</th></tr></thead>
<tbody>{rows}</tbody></table>"""

        # metodos
        metodos = ""
        if t.methods:
            rows = "".join(
                "<tr>"
                f"<td>{html.escape(m.ret or '—')}</td>"
                f'<td><a href="#{m.anchor}"><strong>{m.name}</strong></a>'
                f"({html.escape(', '.join(pt + ' ' + pn for pt, pn in m.params))})</td>"
                f"<td>{html.escape(first_sentence(m.desc) or '—')}</td>"
                "</tr>"
                for m in t.methods
            )
            metodos = f"""
<h2>Resumen de métodos</h2>
<table class="tabla"><thead><tr>
<th>Tipo de retorno</th><th>Método</th><th>Descripción</th>
</tr></thead><tbody>{rows}</tbody></table>"""

        # detalle
        detalles = []
        for label, lista, is_ctor in (
            ("constantes", t.constants, False),
            ("campos", t.fields, False),
            ("constructores", t.constructors, True),
            ("métodos", t.methods, False),
        ):
            if not lista:
                continue
            detalles.append(f"<h2>Detalle de {label}</h2>")
            for m in lista:
                extra = ""
                if m.kind == "enum_constant":
                    extra = f'<div class="firma-mini"><strong>{html.escape(m.name)}</strong>{html.escape(m.raw[len(m.name):])}</div>'
                elif m.kind == "field":
                    extra = f'<div class="firma-mini">{self.field_decl_html(m)}'
                    if m.value:
                        extra += f' <span class="kw">=</span> {html.escape(m.value)}'
                    extra += "</div>"
                else:
                    extra = f'<div class="firma-mini">{self.signature_html(m, is_ctor)}</div>'
                desc = d.render(m.desc, t, page)
                detalles.append(
                    f'<div class="detalle" id="{m.anchor}">{extra}{desc}'
                    f"{self.datos_block(m, t, page)}</div>"
                )

        body = f"""
<div class="miga"><a href="{rel_href(page, 'index.html')}">Resumen</a> ›
<a href="paquete.html">{t.package}</a> › {t.name}</div>
<h1>{t.name}</h1>
<div class="meta">
  <span class="badge {'diseno' if t.package.startswith('diseno') else 'negocio'}">{t.package}</span>
  <span class="badge tipo">{t.label}</span>
</div>
<div class="firma">{html.escape(declaracion)}</div>
{d.render(t.desc, t, page) or "<p>Sin descripción.</p>"}
{meta_extra}

<h2>Jerarquía de clases</h2>
<div class="diagrama">{jerarquia}</div>

<h2>Relaciones</h2>
<div class="relaciones">{rel_html}</div>
{consts}
{campos}
{constructores}
{metodos}
{''.join(detalles)}
"""
        self.page(page, f"{t.label} {t.name}", t.package, body, active_type=t.name)

    # --------------------------------------------------------- relaciones
    def build_relaciones(self) -> None:
        page = "relaciones.html"
        nombres = {
            "hereda": "Herencia (extends)",
            "implementa": "Implementación de interfaces",
            "tiene": "Composición / asociación (campos)",
            "usa": "Dependencia (parámetros, retornos y excepciones)",
            "crea": "Creación de instancias (new)",
            "lanza": "Excepciones lanzadas",
        }
        bloques = []
        for kind, titulo in nombres.items():
            rows = []
            for src, dst in sorted(self.graph.edges[kind]):
                st = self.graph.by_name[src]
                dt = self.graph.by_name[dst]
                detalle = ""
                if kind == "hereda":
                    detalle = f"<code>class {st.name} extends {dst}</code>"
                elif kind == "implementa":
                    detalle = f"<code>class {st.name} implements {dst}</code>"
                elif kind == "tiene":
                    campos = [f.name for f in st.fields if any(r == dst for r in self.graph.refs(f.ret))]
                    if campos:
                        detalle = "campo " + ", ".join(f"<code>{c}</code>" for c in campos)
                elif kind in ("usa", "lanza"):
                    usos = []
                    for m in st.methods + st.constructors:
                        hit = (any(r == dst for r in self.graph.refs(m.ret))
                               or any(r == dst for pt, _ in m.params for r in self.graph.refs(pt))
                               or any(r == dst for thr in m.throws for r in self.graph.refs(thr)))
                        if hit:
                            usos.append(m.name)
                    if usos:
                        detalle = ", ".join(f"<code>{u}</code>" for u in usos[:6])
                elif kind == "crea":
                    metodos = [m.name for m in st.methods if re.search(
                        r"\bnew\s+" + re.escape(dst) + r"\b", m.body or "")]
                    if metodos:
                        detalle = ", ".join(f"<code>{x}</code>" for x in metodos)
                rows.append(
                    "<tr>"
                    f"<td>{self.type_link(page, st)}</td>"
                    f"<td>{self.type_link(page, dt)}</td>"
                    f"<td>{detalle or '—'}</td>"
                    "</tr>"
                )
            if not rows:
                rows = ['<tr><td colspan="3">Sin relaciones de este tipo.</td></tr>']
            bloques.append(f"""
<h2 id="{kind}">{titulo} <span style="font-size:.85rem;color:var(--muted);font-weight:400">
({len(self.graph.edges[kind])})</span></h2>
<table class="tabla compacta"><thead><tr>
<th>Origen</th><th>Destino</th><th>Evidencia</th>
</tr></thead><tbody>{''.join(rows)}</tbody></table>""")

        def link(nombre: str, sufijo: str = "") -> str:
            t = self.graph.by_name.get(nombre)
            etiqueta = html.escape(nombre + sufijo)
            if not t:
                return f'<span class="caja">{etiqueta}</span>'
            return f'<a class="caja" href="{rel_href(page, t.page)}">{etiqueta}</a>'

        body = f"""
<div class="miga"><a href="index.html">Resumen</a> › Relaciones</div>
<h1>Mapa de relaciones</h1>
<p>Relaciones detectadas automáticamente a partir del código fuente: herencia, implementación de
interfaces, campos, firmas de métodos e instanciaciones con <code>new</code>.</p>

<div class="diagrama">
  <div class="titulo">Resumen visual</div>
  <ul class="arbol">
    <li>{link('IGestionConcesionaria')}
      <ul><li>{link('GestorConcesionaria', ' · implementa')}</li></ul>
    </li>
  </ul>
  <ul class="arbol">
    <li>{link('IPersistibleArchivo', '<Vehiculo>')}
      <ul>
        <li>{link('ArchivoVehiculosPersistidor', ' · implementa')}</li>
        <li>{link('ArchivoClientesPersistidor', ' · implementa')}</li>
        <li>{link('ArchivoVentasPersistidor', ' · implementa')}</li>
      </ul>
    </li>
  </ul>
  <ul class="arbol">
    <li>{link('Vehiculo')}
      <ul>
        <li>{link('Automovil')}</li>
        <li>{link('Camioneta')}</li>
        <li>{link('Motocicleta')}</li>
      </ul>
    </li>
  </ul>
  <div class="leyenda">
    <span>Los enums <code>Marca</code>, <code>Color</code>, <code>CondicionVehiculo</code>,
    <code>TipoCarroceria</code> y <code>TipoMotocicleta</code> son usados por
    <code>Vehiculo</code> y por el gestor.</span>
  </div>
</div>
{''.join(bloques)}
"""
        self.page(page, "Mapa de relaciones", "relaciones", body)

    # -------------------------------------------------------------- arbol
    def build_arbol(self) -> None:
        page = "arbol-jerarquia.html"

        def subtree(t: TypeDoc, seen: set[str]) -> str:
            if t.name in seen:
                return ""
            seen = seen | {t.name}
            kids = self.graph.children(t.name)
            link = self.type_link(page, t, t.full_name)
            if t.kind == "interface":
                link += " <span class='chip'>interfaz</span>"
            inner = "".join(f"<li>{subtree(k, seen)}</li>" for k in kids)
            return link + (f"<ul>{inner}</ul>" if inner else "")

        def padre(t: TypeDoc) -> str | None:
            if not t.extends:
                return None
            return t.extends[0].split("<")[0].strip()

        roots = [t for t in self.types
                 if padre(t) is None or padre(t) not in self.graph.by_name]
        roots.sort(key=lambda x: x.full_name)
        arbol = "".join(f"<li>{subtree(r, set())}</li>" for r in roots)

        ifaces = [t for t in self.types if t.kind == "interface"]
        filas = []
        for i in ifaces:
            impls = self.graph.implementations(i.name)
            filas.append(
                "<tr>"
                f"<td>{self.type_link(page, i)}</td>"
                f"<td>{', '.join(self.type_link(page, x) for x in impls) or '—'}</td>"
                "</tr>"
            )

        body = f"""
<div class="miga"><a href="index.html">Resumen</a> › Árbol de jerarquía</div>
<h1>Árbol de jerarquía</h1>
<p>Todos los tipos del proyecto agrupados por su cadena de herencia. Las interfaces aparecen como
raíces y se listan aparte con sus implementaciones.</p>
<div class="diagrama"><ul class="arbol">{arbol}</ul></div>

<h2>Interfaces e implementaciones</h2>
<table class="tabla compacta"><thead><tr>
<th>Interfaz</th><th>Implementada por</th>
</tr></thead><tbody>{''.join(filas)}</tbody></table>
"""
        self.page(page, "Árbol de jerarquía", "arbol", body)

    # -------------------------------------------------------------- indice
    def build_indice(self) -> None:
        page = "indice-general.html"
        tipos = sorted(self.types, key=lambda t: t.name.lower())

        def tabla(items, label_col: str, other_col: str = "Pertenece a") -> str:
            rows = "".join(
                f"<tr><td>{item}</td><td>{cls}</td></tr>" for item, cls in items
            )
            return (
                f'<table class="tabla compacta"><thead><tr>'
                f"<th>{label_col}</th><th>{other_col}</th></tr></thead>"
                f"<tbody>{rows}</tbody></table>"
            )

        clases = tabla(
            [(self.type_link(page, t, t.name), t.label) for t in tipos],
            "Nombre", "Tipo",
        )
        constructores = tabla(
            [
                (
                    f'<a href="{rel_href(page, t.page)}#{c.anchor}">{t.name}'
                    f"({html.escape(', '.join(pt + ' ' + pn for pt, pn in c.params))})</a>",
                    self.type_link(page, t),
                )
                for t in tipos for c in t.constructors
            ],
            "Constructor",
        )
        metodos = tabla(
            sorted(
                [
                    (
                        f'<a href="{rel_href(page, t.page)}#{m.anchor}">{m.name}'
                        f"({html.escape(', '.join(pt + ' ' + pn for pt, pn in m.params))})</a>",
                        self.type_link(page, t),
                    )
                    for t in tipos for m in t.methods
                ],
                key=lambda x: x[0].lower(),
            ),
            "Método",
        )
        campos = tabla(
            sorted(
                [
                    (
                        f'<a href="{rel_href(page, t.page)}#{m.anchor}">{m.name}</a>',
                        self.type_link(page, t),
                    )
                    for t in tipos for m in t.fields + t.constants
                ],
                key=lambda x: x[0].lower(),
            ),
            "Campo / constante",
        )

        body = f"""
<div class="miga"><a href="index.html">Resumen</a> › Índice general</div>
<h1>Índice general</h1>
<p>Todos los miembros del proyecto en orden alfabético, con enlace directo a su definición.</p>

<h2>Tipos</h2>{clases}
<h2>Constructores</h2>{constructores}
<h2>Métodos</h2>{metodos}
<h2>Campos y constantes</h2>{campos}
"""
        self.page(page, "Índice general", "indice", body)

    # ---------------------------------------------------------------- build
    def build(self) -> None:
        self.build_index()
        self.build_packages()
        for t in self.types:
            self.build_type(t)
        self.build_relaciones()
        self.build_arbol()
        self.build_indice()


# --------------------------------------------------------------------------
# Validacion
# --------------------------------------------------------------------------
def check_site(types: list[TypeDoc]) -> list[str]:
    problems: list[str] = []
    ids_cache: dict[Path, set[str]] = {}

    for t in types:
        f = OUT / t.page
        if not f.exists():
            problems.append(f"Falta la pagina {t.page}")
            continue
        text = f.read_text(encoding="utf-8")
        if t.name not in text:
            problems.append(f"La pagina {t.page} no menciona la clase")
        for m in t.all_members:
            if f'id="{m.anchor}"' not in text:
                problems.append(f"{t.page}: falta el ancla de {m.name}")

    for f in sorted(OUT.rglob("*.html")):
        text = f.read_text(encoding="utf-8")
        for href in re.findall(r'href="([^"]+)"', text):
            if href.startswith(("http://", "https://", "mailto:")):
                continue
            path_part, _, anchor = href.partition("#")
            if not path_part:
                target = f
            else:
                target = (f.parent / path_part).resolve()
            if not target.exists():
                problems.append(f"{f.relative_to(OUT)}: enlace roto -> {href}")
                continue
            if anchor:
                if target not in ids_cache:
                    ids_cache[target] = set(
                        re.findall(r'id="([^"]+)"', target.read_text(encoding="utf-8"))
                    )
                if anchor not in ids_cache[target]:
                    problems.append(f"{f.relative_to(OUT)}: ancla inexistente -> {href}")
    return problems


# --------------------------------------------------------------------------
# Main
# --------------------------------------------------------------------------
def main() -> int:
    files = sorted(SRC.rglob("*.java"))
    types = [parse_java(p) for p in files]
    types.sort(key=lambda t: (t.package, t.name))
    graph = Graph(types)

    if "--dump" in sys.argv:
        for t in types:
            print(f"{t.package}.{t.name} [{t.label}] extends={t.extends} impl={t.implements}")
            for m in t.constants:
                print(f"    const {m.name}")
            for f in t.fields:
                print(f"    field {f.ret} {f.name}")
            for c in t.constructors:
                print(f"    ctor  {self_sig(c)}")
            for m in t.methods:
                print(f"    meth  {self_sig(m)}")
        print(f"\nTipos: {len(types)} | métodos: {sum(len(t.methods) for t in types)} | "
              f"constructores: {sum(len(t.constructors) for t in types)} | "
              f"campos: {sum(len(t.fields) for t in types)}")
        return 0

    site = Site(types, graph)
    site.build()

    if "--check" in sys.argv:
        pendientes = []
        for path, content in site.pages.items():
            dest = OUT / path
            if not dest.exists() or dest.read_text(encoding="utf-8") != content:
                pendientes.append(str(dest.relative_to(ROOT)))
        css = OUT / "estilos.css"
        if not css.exists() or css.read_text(encoding="utf-8") != CSS:
            pendientes.append(str(css.relative_to(ROOT)))
        problems = check_site(types)
        estado = "al dia" if not pendientes else f"{len(pendientes)} archivo(s) desactualizado(s)"
        print(f"Verificacion (sin escribir): {estado}")
        for d in pendientes[:20]:
            print("  -", d)
        print(f"Tipos documentados: {len(types)} | enlaces verificados: "
              + ("OK" if not problems else f"PROBLEMAS: {len(problems)}"))
        for p in problems[:40]:
            print("  -", p)
        return 1 if pendientes or problems else 0

    OUT.mkdir(parents=True, exist_ok=True)
    for path, content in site.pages.items():
        dest = OUT / path
        dest.parent.mkdir(parents=True, exist_ok=True)
        dest.write_text(content, encoding="utf-8")
    (OUT / "estilos.css").write_text(CSS, encoding="utf-8")

    problems = check_site(types)
    print(f"Paginas generadas: {len(site.pages)} + estilos.css en {OUT.relative_to(ROOT)}")
    print(f"Tipos documentados: {len(types)} | enlaces verificados: OK" if not problems
          else f"Tipos documentados: {len(types)} | PROBLEMAS: {len(problems)}")
    for p in problems[:40]:
        print("  -", p)
    return 1 if problems else 0


def self_sig(m: Member) -> str:
    mods = " ".join(m.mods)
    ret = m.ret + " " if m.ret else ""
    params = ", ".join((pt + " " + pn).strip() for pt, pn in m.params)
    return f"{mods} {ret}{m.name}({params})".strip()


if __name__ == "__main__":
    raise SystemExit(main())
