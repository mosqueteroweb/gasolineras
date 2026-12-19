# Gass 2.4.0 — validación

Fecha: 19 de diciembre de 2026. Autor público: Mosqueteroweb. Versión Android: 2.4.0 / código 45.

Origen: el 19-12-2026 el servicio de datos del Ministerio dio la lista vacía durante cerca de una hora y volvió, a las 19:30, con 6.023 estaciones de unas 11.500. El Geoportal, la web del propio Ministerio, sí tenía los precios.

## Cambios

- Respaldo: si el servicio falla, viene vacío o trae menos de 9.000 estaciones, Gass consulta el Geoportal por provincia (las que tienen estaciones dentro del radio) y por carburante (los visibles y los seleccionados). Reutiliza cada respuesta cinco minutos.
- Los precios del Geoportal se guardan en el móvil (`geoportal-v1.json`), solo de las provincias y carburantes consultados. Se usan sin conexión, se borran al recuperarse el servicio y también con «borrar precios».
- Una lista incompleta no sustituye a otra más larga ni se guarda en disco. Si el Geoportal tampoco responde, Gass avisa de que la lista está incompleta.
- Con el respaldo en pantalla, o con la lista incompleta, el servicio de siempre se reintenta cada diez minutos.

- Privacidad: el Geoportal recibe las provincias del radio de búsqueda y los carburantes, no las coordenadas. Actualizados `PRIVACY.md`, el README y el texto de Ajustes.

## Comprobación

- Coincidencia de datos: las 863 estaciones de Madrid con gasóleo A del Geoportal tienen el mismo identificador, rótulo y posición que en el servicio. Los 5.936 precios de gasóleo A que daba el servicio a las 19:34 eran iguales a los del Geoportal.
- Emulador Android 16, con el servicio dando la lista incompleta: 40 estaciones a 10 km de Sol, las mismas y con los mismos primeros precios que la consulta directa al Geoportal. El servicio solo daba 25 y señalaba como diésel más barato 1,554 € en vez de 1,509 €.
- Cambio de posición a Illescas (Toledo) y actualización sin conexión, que conserva los precios en pantalla.
- Compilación final, con el servicio otra vez vacío: consulta con conexión, modo avión, cierre y nueva apertura. Salen las mismas 40 estaciones con los mismos primeros precios. El archivo ocupa 0,6 MB.
- Pruebas unitarias (siete nuevas), lint sin errores y 23 pruebas instrumentadas.

## Límites

- Las consultas del Geoportal no están documentadas y pueden cambiar sin aviso. En ese caso Gass se comporta como la 2.3.2.
- Sin conexión y en una provincia que no se había consultado en el Geoportal, se ven los últimos precios guardados del servicio.
- Con el respaldo, la ficha solo muestra los carburantes visibles y los seleccionados.
