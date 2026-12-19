# Gass 2.3.2 — validación

Fecha: 19 de diciembre de 2026. Autor público: Mosqueteroweb. Versión Android: 2.3.2 / código 44.

Origen: aviso del usuario. «Actualizar precios» dejaba el precio antiguo y hubo que pulsarlo dos veces.

## Causas

- El servicio del Ministerio responde a veces «200 OK» con la lista de gasolineras vacía. Medido el 19-12-2026 desde antes de las 18:31, durante más de 35 minutos seguidos, también en las consultas por provincia y por producto. La dirección antigua de respaldo devuelve 503. Gass conservaba los precios guardados, pero el aviso quedaba al final de la lista, fuera de la vista.
- Un cambio de posición de más de 100 m, o de filtro, durante la actualización cancelaba la descarga (12 MB) y la empezaba de cero.

## Cambios

- Aviso propio para la lista vacía, y los avisos de precios pasan a la parte de arriba de la lista.
- Con la lista vacía, Gass lo reintenta solo cada 30 segundos (cada 2 minutos a partir de los 20) mientras está en pantalla, y también al volver a abrirla. La respuesta vacía ocupa 256 bytes.
- La descarga en curso se comparte: moverse o cambiar un filtro ya no la reinicia.

## Comprobación

- Pruebas unitarias (nuevas: lista vacía distinguida de la falta de conexión, y descarga compartida al moverse), lint sin errores y 23 pruebas instrumentadas en un emulador Android 16 (nueva: reintento hasta que vuelven los precios).
