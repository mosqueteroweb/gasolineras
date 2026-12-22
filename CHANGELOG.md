# Historial de cambios

## 2.5.0 — 22 de diciembre de 2026

**Autor público: Mosqueteroweb.** Gass descarga solo las provincias que hay dentro del radio de búsqueda, y no la lista de toda España: con 10 km, unos 0,4 MB de media en lugar de 12,3. El Ministerio pasa a saber qué provincias se consultan, nunca las coordenadas; está en la [política de privacidad](PRIVACY.md). Cada provincia se guarda por separado, así que sin conexión se ven las ya consultadas. «Elegir municipio» funciona sin descargar nada. Si no llegan los precios de una provincia, se muestran las demás y se avisa. Versión Android 2.5.0 / código 50. [Validación](revisiones/2.5.0/VALIDACION.md).

## 2.4.4 — 22 de diciembre de 2026

**Autor público: Mosqueteroweb.** Los filtros, el radio y los cambios de posición se aplican al momento a los precios ya cargados, sin esperar a que termine la descarga. Al abrir, los precios guardados se muestran siempre mientras llegan los nuevos. El verde queda reservado para la más barata, los avisos son más cortos y la leyenda del mapa coincide con sus marcadores. La publicación comprueba el certificado de firma. La 2.4.3 no llegó a publicarse: su paso de firma no reconocía el formato nuevo de la herramienta. Versión Android 2.4.4 / código 49. [Validación](revisiones/2.4.4/VALIDACION.md).

## 2.4.2 — 20 de diciembre de 2026

**Autor público: Mosqueteroweb.** Si falla el servicio de precios del Ministerio, Gass toma las gasolineras de su última lista completa y les pone encima los precios de hoy que dé el Geoportal, aunque responda a medias. Los precios de otro día llevan su fecha y no se llevan el trofeo de «más barata» si hay alguno de hoy. La lista completa se guarda en el móvil. Versión Android 2.4.2 / código 47. [Validación](revisiones/2.4.2/VALIDACION.md).

## 2.4.1 — 19 de diciembre de 2026

**Autor público: Mosqueteroweb.** Gass detecta cuando a la lista del Ministerio le faltan gasolineras en tu zona, aunque el total nacional parezca normal, y entonces usa el Geoportal. En la pantalla grande de un plegable en vertical, el mapa va arriba y la lista debajo, a todo el ancho; en horizontal, la lista se ensancha si usas letra grande. Versión Android 2.4.1 / código 46. [Validación](revisiones/2.4.1/VALIDACION.md).

## 2.4.0 — 19 de diciembre de 2026

**Autor público: Mosqueteroweb.** Cuando el servicio de precios del Ministerio falla, viene vacío o da la lista a medias, Gass toma los precios de su web, el Geoportal: solo las provincias de alrededor y los carburantes que usas. Los guarda en el móvil para cuando no haya cobertura, lo avisa arriba de la lista y vuelve al servicio de siempre cuando se recupera. Versión Android 2.4.0 / código 45. [Validación](revisiones/2.4.0/VALIDACION.md).

## 2.3.2 — 19 de diciembre de 2026

No se publicó por separado: sus cambios están en la 2.4.0.

**Autor público: Mosqueteroweb.** «Actualizar precios» ya no se queda en silencio con los precios antiguos. El Ministerio responde a veces con la lista vacía: Gass lo dice arriba de la lista y lo sigue intentando solo mientras está en pantalla. Además, moverse o cambiar un filtro durante la descarga ya no la reinicia. Versión Android 2.3.2 / código 44. [Validación](revisiones/2.3.2/VALIDACION.md).

## 2.3.1 — 9 de diciembre de 2026

**Autor público: Mosqueteroweb.** Gass deja claro que es de gasolineras de España: el subtítulo de Ajustes lo indica y, si el punto de referencia está a más de 50 km de cualquier gasolinera española, la barra de estado, la lista vacía y el mapa avisan de que solo cubre España y dicen a qué distancia está la más cercana. Versión Android 2.3.1 / código 43. [Validación](revisiones/2.3.1/VALIDACION.md).

## 2.3.0 — 9 de diciembre de 2026

**Autor público: Mosqueteroweb.** Gass, también en inglés. Arranca en el idioma del móvil (inglés si está en inglés, español en los demás casos) y se cambia desde el menú ⋮ con «🇬🇧 English» / «🇪🇸 Español»; en Android 13+ también desde el idioma por app del sistema. Precios y distancias usan el separador decimal de cada idioma. Versión Android 2.3.0 / código 42. [Validación](revisiones/2.3.0/VALIDACION.md).

## 2.2.21 — 5 de diciembre de 2026

**Autor público: Mosqueteroweb.** El aviso flotante del mapa («No hay gasolineras en este encuadre») ahora incluye un botón `✕` para cerrarlo sin tener que centrar el mapa en tu ubicación; permanece oculto mientras te desplazas por zonas vacías y solo reaparece si cambias filtros, radio, búsqueda o tras volver a ver gasolineras. Versión Android 2.2.21 / código 41. [Validación](revisiones/2.2.21/VALIDACION.md).

## 2.2.20 — 5 de diciembre de 2026

**Autor público: Mosqueteroweb.** Actualizada la dirección del servicio oficial de precios de carburantes del Ministerio al nuevo dominio `energia.serviciosmin.gob.es` (el dominio anterior `sedeaplicaciones.minetur.gob.es` devolvía error 503 y dejaba la lista sin refrescar), manteniendo respaldo automático. Versión Android 2.2.20 / código 40. [Validación](revisiones/2.2.20/VALIDACION.md).

## 2.2.19 — 4 de diciembre de 2026

**Autor público: Mosqueteroweb.** «Ir» y «Cómo llegar con GPS» llevan a la gasolinera nueva aunque Google Maps ya estuviera guiando a otra; antes Maps ignoraba el segundo destino. Versión Android 2.2.19 / código 39. [Validación](revisiones/2.2.19/VALIDACION.md).

## 2.2.18 — 3 de noviembre de 2026

**Autor público: Mosqueteroweb.** En pantallas anchas (interior de un plegable, tablets, horizontal) la lista y el mapa se ven a la vez, uno al lado del otro. Al plegar o desplegar el móvil ya no vuelve a buscar la ubicación ni a recargar la lista si acabas de usarla. Hallazgos G2 y G3 de la auditoría de UX en Galaxy Z Fold8. Versión Android 2.2.18 / código 38. [Validación](revisiones/2.2.18/VALIDACION.md).

## 2.2.17 — 3 de noviembre de 2026

**Autor público: Mosqueteroweb.** «Ir» y «Cómo llegar con GPS» abren la navegación paso a paso de Google Maps hacia la gasolinera y sustituyen la ruta que ya estuviera activa; antes solo mostraban el sitio y, con una ruta en marcha, Maps la mantenía. Con otro navegador predeterminado (Waze, OsmAnd…) se sigue usando ese. Versión Android 2.2.17 / código 37. [Validación](revisiones/2.2.17/VALIDACION.md).

## 2.2.16 — 3 de noviembre de 2026

**Autor público: Mosqueteroweb.** «Atrás» desde el mapa vuelve a la lista en lugar de cerrar la app (salvo si el mapa es la vista inicial). Hallazgo de la auditoría de UX en Galaxy Z Fold8. Versión Android 2.2.16 / código 36. [Validación](revisiones/2.2.16/VALIDACION.md).

## 2.2.15 — 26 de octubre de 2026

**Autor público: Mosqueteroweb.** Auditoría de usabilidad y accesibilidad. Contraste de los precios por encima de 4,5:1 en claro y oscuro; precios, distintivos e iniciales que no se rompen con texto al 200 %; lectura natural de precios con TalkBack («1,769 euros por litro»); avatares silenciados; botones de radio, ordenación y tarjeta con anuncios claros. Versión Android 2.2.15 / código 35. [Auditoría](revisiones/2.2.15/AUDITORIA_ACCESIBILIDAD.md) y [validación](revisiones/2.2.15/VALIDACION.md).

## 2.2.14 — 25 de octubre de 2026

**Autor público: Mosqueteroweb.** Auditoría de UX. Nombres de carburante unificados, carburante de ordenación visible, marcas completas, direcciones en minúsculas legibles, provincia solo cuando aporta, origen de la distancia correcto, colores propios para modo oscuro, «10 km» con espacio e iconos en todo el menú. Versión Android 2.2.14 / código 34. [Auditoría](revisiones/2.2.14/AUDITORIA_UX.md) y [validación](revisiones/2.2.14/VALIDACION.md).

## 2.2.13 — 25 de octubre de 2026

**Autor público: Mosqueteroweb.** Auditoría de seguridad. Plugins de Gradle resueltos solo desde Google Maven y Maven Central (el Plugin Portal hizo fallar la publicación de 2.2.12). Retirado el permiso `ACCESS_WIFI_STATE`, que la app no usa. Los enlaces externos ya no cierran la app si no hay navegador. Eliminado código sin uso. Versión Android 2.2.13 / código 33. [Auditoría](revisiones/2.2.13/AUDITORIA_SEGURIDAD.md) y [validación](revisiones/2.2.13/VALIDACION.md).

## 2.2.12 — 25 de octubre de 2026

**Autor público: Mosqueteroweb.** APK de 44 a 22 MB al incluir solo el código nativo ARM del mapa. SDK objetivo 36, Gradle 8.14.6, Android Gradle Plugin 8.13.2 y AndroidX Core 1.18.0, Lifecycle 2.10.0, Activity 1.13.0 y Play Services Location 21.4.0, con sumas e inventario de licencias regenerados. Datos excluidos de las transferencias entre dispositivos en Android 12+. Recursos sin uso eliminados y avisos de lint corregidos. Documentación simplificada: README nuevo y documentos históricos movidos a `revisiones/historico/`. Versión Android 2.2.12 / código 32. [Cambios y comprobaciones](revisiones/2.2.12/VALIDACION.md).

## 2.2.11 — 23 de octubre de 2026

**Autor público: Mosqueteroweb.** Restaurado el botón «💶 Más barata / 📍 Más cercana» junto al contador de resultados. Retirados el texto de ordenación por combustible y las opciones «Comparar precio de». Se mantienen los filtros de carburantes y las mejoras del mapa de 2.2.10. Versión Android 2.2.11 / código 31. [Cambios y comprobaciones](revisiones/2.2.11/VALIDACION.md).

## 2.2.10 — 23 de octubre de 2026

**Autor público: Mosqueteroweb.** Mapa simplificado: retirados el contador flotante de gasolineras y el botón duplicado de leyenda; esta permanece en los tres puntos. La búsqueda de zona se representa mediante una lupa con diana debajo de GLP, con área táctil de 48 dp y etiqueta accesible. Conserva la búsqueda por el centro del mapa. Versión Android 2.2.10 / código 30. [Cambios y validación](revisiones/2.2.10/VALIDACION.md).

Las publicaciones exigen compilar desde cero en Linux y verificar las dependencias antes de crear su etiqueta. Cada subida de código de la app incluye ahora la publicación de su versión y APK, salvo indicación expresa del usuario.

## 2.2.9 — 23 de octubre de 2026

**Autor público: Mosqueteroweb.** MapLibre Native 13.7.1 con OpenStreetMap, menú Autoría con licencias sin conexión, mapa detenido con el ciclo de vida, cancelación de GPS/consultas al salir y eliminación de sondeos y animaciones permanentes. Publicada con APK firmado y SHA-256; [publicación verificada](revisiones/2.2.9/PUBLICACION.md). Véanse [cambios](revisiones/2.2.9/CAMBIOS.md), [pruebas](revisiones/2.2.9/VALIDACION.md) y [consumo](revisiones/2.2.9/BATERIA.md).

## 2.2.8 — 23 de octubre de 2026

**Autor: Mosqueteroweb.** Correcciones de unidades, comparación por combustible, ubicación manual y exploración del mapa, accesibilidad, privacidad y compilación verificable. Incluye 2.2.7. Detalle en [cambios](revisiones/2.2.8/CAMBIOS.md). Publicada con APK firmado y suma SHA-256; véase [publicación verificada](revisiones/2.2.8/PUBLICACION.md).

## 2.2.7 — 23 de octubre de 2026

**Autor: Mosqueteroweb.**

- Botones de ajustes con altura mínima común de 64 dp.
- Todas las opciones comparten una altura calculada para dos líneas según el tamaño de letra.
- Radio, ordenación y tema con etiquetas centradas en dos líneas; «3 km» y «Claro» dejan de verse más pequeños que sus vecinos.
- Botón de guardar sin altura fija para admitir texto ampliado.
- Información de precios y actualización del Ministerio debajo de la lista, con fechas, avisos y reintento; ubicación conservada arriba.
- Versión Android 2.2.7 / código 27.

## 2.2.6 — 23 de octubre de 2026

**Autor: Mosqueteroweb.**

- El mapa deja de mostrar el bloque fijo de última ubicación y precios del Ministerio.
- Nuevo icono de información inferior, junto al centrado de ubicación, que abre el mismo contenido y conserva los avisos y sus acciones.
- Cierre con X, pulsación del icono, Atrás o a los 5 segundos desde la apertura. Las actualizaciones no prolongan el temporizador.
- Leyenda e información se muestran por separado; al salir del mapa se cierra el panel.
- Documentación y autoría pública corregidas a Mosqueteroweb.
- Versión Android 2.2.6 / código 26.

## 2.2.5 — 22 de octubre de 2026

**Autor: Mosqueteroweb.**

- Actualización de ubicación durante el uso y al reanudar la app, limitada al primer plano.
- Persistencia de la última posición válida; eliminación del salto a Madrid ante fallos de GPS y aviso explícito de referencia inicial.
- Caché persistente y escritura atómica de precios; arranque offline con datos guardados y fechas visibles.
- Conservación de tarjetas ante errores de actualización y mensajes comprensibles con reintento.
- Mantenimiento descrito como actualización de precios y eliminación del aviso anticipado de éxito.
- Recuperación de permisos denegados y acceso a ajustes de Ubicación.
- Carburantes personalizados y radio coherentes entre mapa y lista.
- Mensajes de favoritas según filtros/zona y recálculo de mínimos al modificarlas.
- Cierre de leyenda, búsqueda y menú mediante Atrás.
- Control de consultas concurrentes, cancelación y rechazo de resultados atrasados.
- 11 pruebas unitarias nuevas y 6 regresiones instrumentadas; conservación de evidencias de la revisión funcional y la validación local.
- Documentación completa de archivos modificados y límites de la validación.
- Automatización de release con pruebas unitarias, lint, comprobación de firma, checksum y notas detalladas.
- Versión pública 2.2.5 / código 25, posterior a la candidata interna 2.2.5-local / código 24.

Véanse [notas de release](RELEASE_NOTES.md), [cambios por archivo](revisiones/historico/CAMBIOS-2.2.5-a-2.2.11.md) y [publicación](revisiones/2.2.5/PUBLICACION.md).

## 2.2.4 y versiones anteriores

La evaluación del APK 2.2.4 está documentada en [la revisión funcional](revisiones/2.2.4-2026-10-22/INFORME.md).
