#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Genera el diagrama de clases UML del TFI en formato PlantUML.

Reutiliza el parser de ``tools/generar-docs-api.py`` para leer las 30 clases de
``src/`` y escribe ``docs/uml/clases.puml``.  Si se indica ``--render RUTA_JAR``
tambien invoca PlantUML para producir ``docs/uml/clases.svg``.

Uso:
    python3 tools/generar-uml.py
    python3 tools/generar-uml.py --render /ruta/plantuml.jar
    python3 tools/generar-uml.py --con-accesores

Cada clase, interfaz, enumeracion y excepcion se dibuja como una caja UML
independiente, agrupada por paquete.
"""

from __future__ import annotations

import argparse
import importlib.util
import re
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SRC = ROOT / "src"
OUT_DIR = ROOT / "docs" / "uml"
PUML = OUT_DIR / "clases.puml"
SVG = OUT_DIR / "clases.svg"
API_GENERATOR = ROOT / "tools" / "generar-docs-api.py"

PACKAGE_ORDER = [
    "diseno",
    "diseno.entidades",
    "diseno.interfaces",
    "diseno.enums",
    "diseno.excepciones",
    "negocio",
    "negocio.vehiculos",
    "negocio.servicios",
    "negocio.consola",
]


def cargar_parser():
    spec = importlib.util.spec_from_file_location("generador_api", API_GENERATOR)
    if spec is None or spec.loader is None:
        raise SystemExit(f"No se pudo cargar {API_GENERATOR}")
    modulo = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(modulo)
    return modulo


def visibilidad(mods: list[str]) -> str:
    if "private" in mods:
        return "-"
    if "protected" in mods:
        return "#"
    if "public" in mods:
        return "+"
    return "~"


def formatear_parametros(params) -> str:
    partes = []
    for tipo, nombre in params:
        if nombre:
            partes.append(f"{nombre} : {tipo}")
        else:
            partes.append(tipo)
    return ", ".join(partes)


def firma_metodo(m) -> str:
    prefijo = visibilidad(m.mods)
    estatico = "{static} " if "static" in m.mods else ""
    abstracto = " {abstract}" if "abstract" in m.mods else ""
    retorno = f" : {m.ret}" if m.ret else ""
    return f"{prefijo} {estatico}{m.name}({formatear_parametros(m.params)}){retorno}{abstracto}"


def firma_campo(m) -> str:
    prefijo = visibilidad(m.mods)
    estatico = "{static} " if "static" in m.mods else ""
    return f"{prefijo} {estatico}{m.name} : {m.ret}"


def es_accesor(nombre: str) -> bool:
    return bool(re.match(r"^(get|set|is)[A-Z]", nombre))


def declaracion(t, con_accesores: bool) -> list[str]:
    lineas: list[str] = []
    tipo_params = t.type_params or ""
    etiqueta = f"{t.name}{tipo_params}"

    if t.kind == "interface" and tipo_params:
        cabecera = f'interface "{etiqueta}" as {t.name}'
    elif t.kind == "interface":
        cabecera = f"interface {t.name}"
    elif t.kind == "enum":
        cabecera = f'class "{t.name}" as {t.name} <<enumeration>>'
    elif "abstract" in t.mods:
        cabecera = f"abstract class {t.name}"
    else:
        cabecera = f"class {t.name}"

    lineas.append(f"  {cabecera} {{")

    if t.kind == "enum":
        for c in t.constants:
            lineas.append(f"    {c.name}")
        if t.constants:
            lineas.append("    --")

    if t.fields:
        for f in t.fields:
            lineas.append(f"    {firma_campo(f)}")
        lineas.append("    --")

    metodos = [m for m in t.methods if con_accesores or t.kind == "enum" or not es_accesor(m.name)]
    for m in metodos:
        lineas.append(f"    {firma_metodo(m)}")

    lineas.append("  }")
    return lineas


def nombre_destino_campo(ftype: str, por_nombre: dict) -> list[str]:
    externo = re.match(r"^\s*([A-Z]\w*)", ftype or "")
    if externo and externo.group(1) in por_nombre:
        return [externo.group(1)]
    return [ident for ident in re.findall(r"\b([A-Z]\w*)\b", ftype or "") if ident in por_nombre]


def generar_puml(types, graph, con_accesores: bool) -> str:
    por_nombre = {t.name: t for t in types}
    por_paquete: dict[str, list] = {}
    for t in types:
        por_paquete.setdefault(t.package, []).append(t)

    def orden(t):
        prioridad = {"interface": 0, "enum": 1, "class": 2}
        return (prioridad.get(t.kind, 3), "abstract" not in t.mods, t.name)

    lineas: list[str] = [
        "@startuml",
        "' Diagrama de clases generado por tools/generar-uml.py",
        "skinparam backgroundColor #FFFFFF",
        "skinparam shadowing false",
        "skinparam classAttributeIconSize 0",
        "skinparam classFontSize 11",
        "skinparam nodesep 28",
        "skinparam ranksep 55",
        "skinparam packageStyle rectangle",
        "skinparam ArrowColor #475569",
        "skinparam classBorderColor #94A3B8",
        "hide circle",
        "hide empty members",
        "",
    ]

    paquetes = [p for p in PACKAGE_ORDER if p in por_paquete]
    paquetes += sorted(p for p in por_paquete if p not in PACKAGE_ORDER)

    for paquete in paquetes:
        lineas.append(f'package "{paquete}" {{')
        for t in sorted(por_paquete[paquete], key=orden):
            lineas.extend(declaracion(t, con_accesores))
        lineas.append("}")
        lineas.append("")

    lineas.append("' ---- Relaciones ----")

    for hijo, padre in graph.edges["hereda"]:
        lineas.append(f"{padre} <|-- {hijo}")
    lineas.append("Exception <|-- ConcesionariaException")

    for clase, interfaz in graph.edges["implementa"]:
        lineas.append(f"{interfaz} <|.. {clase}")

    asociaciones: dict[tuple[str, str], list[str]] = {}
    for t in types:
        for f in t.fields:
            for destino in nombre_destino_campo(f.ret, por_nombre):
                if destino == t.name:
                    continue
                etiqueta = f.name
                if re.match(r"^(List|Set|Collection|Map|ArrayList|HashSet)\b", f.ret or ""):
                    etiqueta += " 0..*"
                asociaciones.setdefault((t.name, destino), []).append(etiqueta)

    for (origen, destino), etiquetas in sorted(asociaciones.items()):
        lineas.append(f'{origen} o-- {destino} : {", ".join(dict.fromkeys(etiquetas))}')

    ya_relacionados = set(asociaciones)
    ya_relacionados |= {(h, p) for h, p in graph.edges["hereda"]}
    ya_relacionados |= {(c, i) for c, i in graph.edges["implementa"]}

    # Dependencias de creacion relevantes: los persistidores reconstruyen las
    # subclases de Vehiculo y Main ensambla las piezas del sistema. Se omiten
    # las dependencias hacia excepciones para no saturar el diagrama.
    for origen, destino in graph.edges["crea"]:
        if (origen, destino) in ya_relacionados:
            continue
        if destino.endswith("Exception"):
            continue
        if origen == "Main" or origen.startswith("Archivo"):
            lineas.append(f"{origen} ..> {destino} : «crea»")

    lineas += [
        "",
        "class Exception <<java.lang>>",
        "",
        "legend right",
        "  Diagrama de clases UML del TFI.",
        "  Se muestran atributos, constantes y operaciones de cada tipo.",
        "  La referencia completa con constructores y accesores está en docs/api.",
        "endlegend",
        "@enduml",
        "",
    ]
    return "\n".join(lineas)


def main() -> int:
    parser = argparse.ArgumentParser(description="Genera el diagrama de clases UML (PlantUML).")
    parser.add_argument("--render", metavar="RUTA_JAR", help="Ruta al plantuml.jar para generar el SVG.")
    parser.add_argument("--con-accesores", action="store_true",
                        help="Incluye getters y setters (por defecto se omiten para no saturar).")
    args = parser.parse_args()

    modulo = cargar_parser()
    fuentes = sorted(SRC.rglob("*.java"))
    if not fuentes:
        raise SystemExit(f"No se encontraron fuentes Java en {SRC}")

    types = [modulo.parse_java(p) for p in fuentes]
    graph = modulo.Graph(types)

    OUT_DIR.mkdir(parents=True, exist_ok=True)
    PUML.write_text(generar_puml(types, graph, args.con_accesores), encoding="utf-8")
    print(f"Generado {PUML.relative_to(ROOT)} ({len(types)} tipos)")

    if args.render:
        jar = Path(args.render)
        if not jar.exists():
            raise SystemExit(f"No existe el JAR de PlantUML: {jar}")
        cmd = [
            "java", "-Dfile.encoding=UTF-8", "-DPLANTUML_LIMIT_SIZE=16384",
            "-jar", str(jar), "-tsvg", "-charset", "UTF-8", str(PUML),
        ]
        subprocess.run(cmd, check=True)
        print(f"Generado {SVG.relative_to(ROOT)}")

    return 0


if __name__ == "__main__":
    sys.exit(main())
