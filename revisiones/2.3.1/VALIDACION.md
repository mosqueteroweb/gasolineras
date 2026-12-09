# Gass 2.3.1 — validación

Fecha: 9 de diciembre de 2026. Autor público: Mosqueteroweb. Versión Android: 2.3.1 / código 43.

Origen: petición del usuario. Ahora que Gass también está en inglés, dejar claro que solo cubre España. Se estudió añadir otros países (Francia, Portugal, Italia…) y se aplaza hasta que haya peticiones.

## Cambios

- Ajustes: el subtítulo empieza por «Gasolineras de España» («Petrol stations in Spain» en inglés).
- Aviso fuera de España: si la gasolinera española más cercana (de todas, sin aplicar filtros) está a más de 50 km del punto de referencia, la barra de estado dice «Gass solo tiene gasolineras de España. La más cercana está a X km.». La lista vacía y el aviso flotante del mapa explican que solo hay gasolineras de España (península, Baleares, Canarias, Ceuta y Melilla).
- La distancia a la más cercana se calcula en el repositorio con los datos ya descargados: no hay consultas nuevas ni cambia la privacidad.

## Comprobación

- Pruebas unitarias (incluida una nueva: la distancia a la más cercana ignora los filtros), lint sin errores y 22 pruebas instrumentadas en un emulador Android 16.
- APK release en emulador Android 16 con datos reales del Ministerio:
  - Desde París: aviso en la barra (681,5 km), en la lista vacía y en el mapa, en inglés y en español, una sola vez en pantalla.
  - Desde Madrid: 39 gasolineras y ningún aviso.
  - Ajustes muestra el nuevo subtítulo.
