#!/usr/bin/env python3
"""Renueva los recuentos de ProvinceGrid.kt y la lista de municipios con los datos abiertos del Ministerio.

Uso: python3 scripts/update-provinces.py [lista-nacional.json]
Sin argumento descarga la lista nacional (unos 12 MB).
"""
import collections
import datetime
import json
import math
import pathlib
import re
import sys
import urllib.request

ROOT = pathlib.Path(__file__).resolve().parent.parent
GRID = ROOT / "app/src/main/java/com/gasolineras/app/data/api/ProvinceGrid.kt"
TOWNS = ROOT / "app/src/main/res/raw/towns.txt"
URL = "https://energia.serviciosmin.gob.es/ServiciosRestCarburantes/PreciosCarburantes/EstacionesTerrestres/"


def number(text):
    return float(text.replace(",", ".")) if text else math.nan


def distance(a, b):
    """Kilómetros aproximados: suficiente para comparar puntos cercanos."""
    return math.hypot((a[0] - b[0]) * 111.2, (a[1] - b[1]) * 111.2 * math.cos(math.radians(a[0])))


def load():
    if len(sys.argv) > 1:
        return json.loads(pathlib.Path(sys.argv[1]).read_text(encoding="utf-8"))
    with urllib.request.urlopen(urllib.request.Request(URL, headers={"Accept": "application/json"}), timeout=180) as answer:
        return json.load(answer)


def main():
    data = load()
    stations, wrong = [], []
    for item in data["ListaEESSPrecio"]:
        if item["Tipo Venta"].strip().upper() != "P":
            continue
        point = (number(item["Latitud"]), number(item["Longitud (WGS84)"]))
        # Alguna estación viene con coordenadas 0,0: inventaría una zona que no existe.
        valid = 27.0 < point[0] < 44.5 and -18.5 < point[1] < 4.8
        (stations if valid else wrong).append((item, point))
    provinces = {item["IDProvincia"] for item, _ in stations}
    # Con una lista a medias se darían por buenos los huecos.
    if len(stations) < 11_000 or len(provinces) != 52:
        sys.exit(f"Lista incompleta: {len(stations)} estaciones, {len(provinces)} provincias. No se cambia nada.")
    by_province = collections.defaultdict(list)
    for item, point in stations:
        by_province[item["IDProvincia"]].append((point, item))
    for province, items in by_province.items():
        for point, item in items:
            if sorted(distance(point, other) for other, _ in items)[1] > 60:
                sys.exit(f"Posición dudosa en la provincia {province}: {item['IDEESS']} {point}. Revísala antes.")

    cells = collections.defaultdict(collections.Counter)
    for item, (latitude, longitude) in stations:
        cell = math.floor(latitude * 10), math.floor(longitude * 10)
        cells[cell][item["IDProvincia"]] += bool(item["Precio Gasoleo A"].strip())
    rows = collections.defaultdict(list)
    for (row, column), counts in sorted(cells.items()):
        rows[row].append(f"{column}=" + "/".join(f"{province}*{counts[province]}" for province in sorted(counts)))
    text = "\n".join(f"{row}:" + " ".join(columns) for row, columns in sorted(rows.items()))
    if len(text) > 60_000:
        sys.exit("La tabla no cabe en una constante de Kotlin (65.535 bytes).")

    towns = collections.defaultdict(list)
    for item, point in stations:
        towns[item["Provincia"].strip(), item["Municipio"].strip()].append(point)
    lines = []
    for (province, town), points in sorted(towns.items()):
        # La gasolinera más céntrica, y no una cualquiera de las afueras.
        middle = tuple(sorted(axis)[len(points) // 2] for axis in zip(*points))
        latitude, longitude = min(points, key=lambda point: distance(middle, point))
        lines.append(f"{town}|{province}|{latitude:.5f}|{longitude:.5f}")

    source = GRID.read_text(encoding="utf-8")
    today = datetime.date.today().strftime("%d-%m-%Y")
    source, dates = re.subn(r"national list \(\d\d-\d\d-\d{4}\)", f"national list ({today})", source)
    source, tables = re.subn(r'(ROWS = """\n).*?(\n""")', lambda match: match[1] + text + match[2], source, flags=re.S)
    if (dates, tables) != (1, 1):
        sys.exit("ProvinceGrid.kt ha cambiado de forma: no se escribe nada.")
    GRID.write_text(source, encoding="utf-8")
    TOWNS.parent.mkdir(parents=True, exist_ok=True)
    TOWNS.write_text("\n".join(lines) + "\n", encoding="utf-8")
    print(f"{len(stations)} estaciones, {len(cells)} zonas ({len(text)} bytes), {len(lines)} municipios; "
          f"sin posición válida: {[item['IDEESS'] for item, _ in wrong]}")


if __name__ == "__main__":
    main()
