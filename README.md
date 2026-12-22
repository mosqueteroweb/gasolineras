# ⛽ Gass — gasolineras y precios en España (con especial atención al GLP)

[![Descargar APK](https://img.shields.io/badge/📲_Descargar_APK-gasolineras.apk-brightgreen?style=for-the-badge)](https://github.com/mosqueteroweb/gasolineras/releases/latest/download/gasolineras.apk) [![Uptodown](https://img.shields.io/badge/Uptodown-Descargar-2BA6E1?style=for-the-badge)](https://gass.en.uptodown.com/android) [![F-Droid](https://img.shields.io/badge/F--Droid-repo_Mosqueteroweb-1976D2?style=for-the-badge&logo=fdroid&logoColor=white)](https://github.com/mosqueteroweb/fdroid)

Aplicación Android nativa para encontrar las gasolineras cercanas y sus últimos precios oficiales. Usa los datos públicos del **Ministerio para la Transición Ecológica (MITECO)**: sin cuentas, sin publicidad, sin analítica y sin claves de pago.

> 🇪🇸 **Solo gasolineras de España** (península, Baleares, Canarias, Ceuta y Melilla): son las que publica el Ministerio. Fuera de España, Gass avisa de a qué distancia está la más cercana.

**Autor: Mosqueteroweb.** Licencia [GPLv3](LICENSE).

<p align="center">
  <img src="docs/capturas/1.png" width="200" alt="Lista de gasolineras">
  <img src="docs/capturas/2.png" width="200" alt="Mapa de gasolineras">
</p>

## Qué hace

- **Precios oficiales** de todos los carburantes que publica el Ministerio: diésel, gasolina 95/98, GLP, GNC, GNL, biodiésel, AdBlue, HVO, hidrógeno…
- **GLP destacado**: distintivo verde 🟢 con su precio en cada estación con Autogas, aunque no se haya elegido GLP entre los carburantes. Al seleccionar GLP se muestran solo las estaciones que lo venden.
- **Lista o mapa** con un toque. El mapa usa OpenStreetMap con MapLibre Native, sin claves de Google.
- **Más barata o más cercana**: ordenación alternable y distintivo 🏆 para el precio mínimo de la zona.
- **Filtros**: hasta 3 carburantes a la vez, radio de 3, 10, 25 o 100 km, búsqueda por marca, calle o municipio, y favoritas.
- **Búsqueda por zona**: explora el mapa y busca alrededor del punto elegido.
- **Gasta pocos datos**: descarga solo las provincias que hay dentro de tu radio, normalmente menos de 1 MB.
- **Funciona sin conexión** en las provincias que ya has consultado, indicando la fecha oficial y la de guardado.
- **Cómo llegar**: abre la gasolinera en la app de mapas o navegación del móvil.
- **Español e inglés**: arranca en el idioma del móvil y se cambia con la bandera del menú ⋮.
- **Privacidad**: la ubicación solo se usa en primer plano y tus coordenadas no salen del dispositivo para consultar precios. El Ministerio recibe las provincias que hay dentro de tu radio; si falla su servicio, su web (Geoportal) recibe también tus carburantes ([política](PRIVACY.md)). Los datos de la app no se incluyen en copias de seguridad ni en transferencias a otro móvil.

## Instalación

También está en [Uptodown](https://gass.en.uptodown.com/android) y en el repositorio F-Droid de Mosqueteroweb, `https://mosqueteroweb.github.io/fdroid/repo` ([cómo](https://github.com/mosqueteroweb/fdroid)), donde las actualizaciones llegan solas. Para instalar el APK a mano:

1. Descarga [`gasolineras.apk`](https://github.com/mosqueteroweb/gasolineras/releases/latest/download/gasolineras.apk) desde la última release.
2. Ábrelo en un móvil o tablet con Android 8.0 o superior y autoriza la instalación si el sistema lo pide.

Cada release incluye `gasolineras.apk.sha256` para comprobar el archivo. Todas las versiones se firman con el mismo certificado, así que se actualizan sobre la anterior sin perder favoritas ni ajustes.

## Compilar

Requiere JDK 17 y el SDK de Android con la plataforma 36.

```sh
./gradlew testDebugUnitTest lintDebug assembleRelease
./gradlew connectedDebugAndroidTest   # con un emulador o móvil conectado
```

El APK queda en `app/build/outputs/apk/release/gasolineras.apk`. La firma de release necesita las claves locales (`KEYSTORE_PATH`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD` en `local.properties` o como variables de entorno); sin ellas se genera un APK sin firmar.

Las dependencias se verifican con sumas SHA-256 (`gradle/verification-metadata.xml`). Las licencias de las bibliotecas incluidas se muestran en la app, en el menú «Autoría».

## Tecnología

Kotlin 2.2 · Jetpack Compose (Material 3) · MVVM con StateFlow y corrutinas · Retrofit, OkHttp y Gson · Google Play Services Location · MapLibre Native 13.7 con OpenStreetMap.

## Documentación

- [CHANGELOG.md](CHANGELOG.md): historial de versiones.
- [PUBLICACION.md](PUBLICACION.md): cómo se valida, firma y publica cada versión.
- `scripts/update-provinces.py`: renueva los recuentos de gasolineras por zona y la lista de municipios.
- [revisiones/](revisiones/): validación detallada de cada versión y documentos históricos.
