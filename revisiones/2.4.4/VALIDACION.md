# Gass 2.4.4 — validación

Fecha: 22 de diciembre de 2026. Autor público: Mosqueteroweb. Versión Android: 2.4.4 / código 49.

La 2.4.3 (código 48) tenía el mismo contenido y no se publicó: su comprobación del certificado no reconocía el texto de la versión de `apksigner` que usa GitHub y detuvo la firma. Las pruebas de la aplicación se hicieron con ese código; aquí solo cambian la versión y esa comprobación.

## Cambios

- Si una consulta tarda más de 150 ms, la pantalla aplica el filtro, el radio o la posición a los precios que ya están en memoria y la descarga sigue aparte. Los precios que solo vienen del Geoportal no se usan para otras provincias ni otros carburantes.
- Los precios guardados se ofrecen hasta que se intenta la primera descarga. Antes, si una segunda consulta sustituía a la primera al abrir, no se mostraban hasta terminar la descarga.
- El GLP usa los mismos colores que los demás carburantes: el fondo verde solo señala la más barata.
- Avisos más cortos en español e inglés, con «Reintentar» como icono.
- La leyenda del mapa ya no incluye un marcador de GLP que el mapa no dibuja, y la más cercana usa su símbolo real.
- El flujo de publicación exige que el APK lleve el certificado de siempre y ningún otro.

## Comprobación

- Emulador Android 16 con la descarga frenada: al quitar dos carburantes, la 2.4.2 tardó unos 25 segundos en cambiar la lista; esta versión la cambia al momento.
- Arranque con precios guardados y descarga frenada: se muestran en 3 a 9 segundos.
- El Ministerio volvía a dar la lista completa: 11.569 estaciones y ninguna zona con hueco según la regla de la aplicación.
- El paso del certificado acepta el APK oficial 2.4.2 y rechaza uno de depuración, y reconoce los dos formatos de `apksigner`.
- 71 pruebas unitarias (tres nuevas), 24 instrumentadas (una nueva), lint sin errores y 17 pruebas del publicador.

## Límites

- La lista nacional sigue ocupando unos 12 MB. Con la descarga frenada, 2 de 6 no terminaron y la aplicación mantuvo los precios guardados.
