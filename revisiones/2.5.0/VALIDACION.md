# Gass 2.5.0 — validación

Fecha: 22 de diciembre de 2026. Autor público: Mosqueteroweb. Versión Android: 2.5.0 / código 50.

## Cambios

- Los precios se piden por provincia (`FiltroProvincia`), también los de días pasados. Solo las provincias con gasolineras dentro del radio; si no hay ninguna, la más cercana, para saber a qué distancia está.
- Cada provincia se guarda en su propio archivo. La lista nacional de las versiones anteriores se reparte la primera vez y se borra.
- El respaldo del Geoportal y el del último día completo se aplican a cada provincia por separado. Si una no llega por ninguna vía, se muestran las demás con un aviso.
- Si no hay ningún precio para la zona, la lista y el mapa se vacían en lugar de conservar las gasolineras del lugar anterior.
- Los 3.267 municipios con gasolinera van incluidos en la app: elegir uno ya no necesita la lista nacional.
- `scripts/update-provinces.py` renueva esa lista y los recuentos por zona, que ahora son por provincia y del 22-12-2026.
- `FuelRepository.kt` se ha dividido: servicio del Ministerio, Geoportal, consulta y coordinación.

## Comprobación

- 10.210 consultas simuladas por toda España (radios de 3, 10, 25 y 100 km) con los datos de hoy: las mismas gasolineras que con la lista nacional en todas, y ningún aviso falso de lista incompleta.
- Descarga por consulta en esos puntos: media de 0,34 MB con 3 km, 0,40 con 10, 0,55 con 25 y 1,39 con 100; máximo, 2,8 MB. La lista nacional ocupa 12,3 MB.
- Emulador Android 16 plegable: actualización desde el código de la 2.4.4 conservando los precios sin conexión, instalación limpia, zona entre dos provincias, radio de 100 km (siete provincias), municipio sin conexión, provincia sin precios guardados y sin conexión, posición fuera de España, y caída y vuelta del servicio del Ministerio.
- APK de release: arranque, precios y selector de municipio correctos.
- 78 pruebas unitarias, 25 instrumentadas, lint sin errores y 17 pruebas del publicador.

## Límites

- Sin conexión solo hay precios de las provincias ya consultadas o conservadas de la versión anterior.
- La dirección anterior del Ministerio, que sirve de respaldo, respondía 503 en el momento de la prueba.
- La lista de municipios y los recuentos no se renuevan solos.
