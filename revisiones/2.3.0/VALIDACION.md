# Gass 2.3.0 — validación

Fecha: 9 de diciembre de 2026. Autor público: Mosqueteroweb. Versión Android: 2.3.0 / código 42.

Origen: petición del usuario. Gass en inglés, con un cambio de idioma con bandera en el menú ⋮ (la barra superior no tiene sitio para otro icono).

## Cambios

- Todos los textos de pantalla pasan a recursos: `values/strings.xml` (español, por defecto) y `values-en/strings.xml` (inglés). Nombres de carburante, mensajes de la lógica y avisos dejan de estar escritos en el código; los mensajes del estado se guardan como referencias (`@StringRes`), así que también cambian de idioma.
- La primera vez Gass usa el idioma del móvil: inglés si está en inglés, español en cualquier otro caso.
- Menú ⋮ → «🇬🇧 English» / «🇪🇸 Español» (cada idioma escrito en sí mismo). En Android 13+ usa el idioma por aplicación del sistema (`LocaleManager`, `localeConfig`), que también aparece en Ajustes del sistema → Gass → Idioma. En Android 8-12 la elección se guarda en Gass y se aplica al contexto de la actividad.
- Precios y distancias usan el separador decimal del idioma (1,589 €/L y 7,6 km en español; 1.589 €/L y 7.6 km en inglés).
- Sin dependencias nuevas. Un futuro paquete AAB no separa idiomas (`bundle.language.enableSplit = false`).
- Siguen igual, por ser datos o nombres propios: direcciones, horarios y marcas del Ministerio, «Gass» y la atribución de OpenStreetMap.

## Comprobación

- Pruebas unitarias correctas y lint sin errores.
- 22 pruebas instrumentadas correctas en un emulador Android 16, con Gass en español.
- APK release en un emulador Android 16 en inglés, con datos reales del Ministerio:
  - Primera apertura en inglés: lista, tarjetas, lectura para lector de pantalla, ficha, Ajustes, mapa y leyenda.
  - «🇪🇸 Español» cambia todo a español y la elección sigue al cerrar y abrir; «🇬🇧 English» vuelve al inglés.
- No probado en Android 8-12 (no hay imagen de emulador de esas versiones en el Mac).
