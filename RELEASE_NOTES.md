# Gass 2.4.0 — precios aunque falle el Ministerio

**Autor: Mosqueteroweb. Versión Android: 2.4.0 / 45.**

- **Plan B**: si el servicio de precios del Ministerio falla, Gass los toma de su web oficial, el Geoportal, y te lo dice arriba de la lista.
- **También sin cobertura**: los precios del Geoportal se guardan en el móvil y siguen ahí al volver a abrir Gass.
- **Listas a medias**: Gass detecta cuando faltan gasolineras, para no señalar como más barata una que no lo es.
- **Se reintenta solo**: vuelve al servicio de siempre cuando se recupera, sin que tengas que pulsar otra vez.
- **En marcha también**: moverte mientras se descargan los precios ya no reinicia la descarga.

**Validación:** [VALIDACION.md](https://github.com/mosqueteroweb/gasolineras/blob/v2.4.0/revisiones/2.4.0/VALIDACION.md).

**Comprobación local:** pruebas unitarias e instrumentadas correctas y lint sin errores. Se instala encima de la 2.3.1 conservando datos.
