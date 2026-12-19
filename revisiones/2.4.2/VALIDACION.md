# Gass 2.4.2 — validación

Fecha: 20 de diciembre de 2026. Autor público: Mosqueteroweb. Versión Android: 2.4.2 / código 47.

Origen: a las 00:17 el servicio de precios del Ministerio daba la lista vacía y el Geoportal respondía 503, también desde otra red. La 2.4.1 mostraba entonces la lista guardada, aunque fuera la incompleta del día 19, sin las gasolineras al sur de Valdemoro.

## Cambios

- Si el Geoportal responde a todo, se usa como hasta ahora.
- Si no, las gasolineras salen de la última lista completa: la guardada, si no tiene huecos en la zona y tiene menos de tres días, o el histórico del Ministerio (`EstacionesTerrestresHist`), buscando hasta cuatro días atrás y con 9.000 estaciones como mínimo. Se guarda en el móvil en lugar de la incompleta.
- Los precios del Geoportal que sean más recientes se ponen encima, por provincia y carburante. Se añaden las estaciones nuevas y se quita el carburante que una estación ya no vende.
- Los precios de otro día llevan su fecha en la tarjeta, en la ficha y en el lector de pantalla. Pasada la medianoche, los de las últimas tres horas aún cuentan como actuales.
- Un precio de otro día no se marca como el más barato si en el radio hay alguno de hoy de ese carburante. El orden de la lista sigue siendo por precio.
- Con precios de otro día en pantalla se reintenta cada cinco minutos. La lista de localidades ya no consulta el Geoportal si hay una lista nacional completa.

## Comprobación

- Reproducción en emulador Android 16 con la 2.4.1, la lista incompleta guardada y los dos servicios caídos de verdad: 34 estaciones a 25 km, ninguna al sur.
- La versión nueva, en el mismo estado: el histórico del 19-12 vino vacío y el del 18-12, completo (11.573 estaciones). Salen 64 estaciones a 25 km, con su fecha.
- Pruebas unitarias (cuatro nuevas), lint sin errores y 23 pruebas instrumentadas.

## Límites

- La mezcla con un Geoportal que responde a medias se ha comprobado con pruebas unitarias. Durante la validación en el emulador no respondía a nada.
- El histórico es una consulta nacional de unos 12 MB, como la de siempre, y no incluye la ubicación.
- Si no hay conexión y la única lista guardada es incompleta, Gass solo puede avisar de ello.
