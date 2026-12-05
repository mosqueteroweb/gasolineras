# Gass 2.2.21 — validación

Fecha: 5 de diciembre de 2026. Autor público: Mosqueteroweb. Versión Android: 2.2.21 / código 41.

Origen: aviso del usuario. En el mapa, cuando aparece «No hay gasolineras en este encuadre», no había forma de cerrarlo sin pulsar «Centrar en mi ubicación».

Causa: el aviso flotante en `HomeScreen` dependía únicamente de `mapVisibleCount == 0 && !state.isLoading`, sin botón de cierre ni estado descartable.

Cambio en `HomeScreen`: se añade un botón `✕` («Cerrar aviso», área táctil de 48 dp, sin solapamiento con el texto) y el estado `MapEmptyBannerState` (conservado con `rememberSaveable`). Al cerrarlo, las sucesivas actualizaciones de cámara en zonas con `0` gasolineras (`onVisibleCountChanged(0)`, `onMapCenterChanged`, actualizaciones pasivas de GPS) mantienen el aviso cerrado sin bucles ni reapariciones. Solo se reactiva si el usuario vuelve a ver gasolineras (`visibleCount > 0`), cambia filtros, radio, búsqueda o error, o pulsa explícitamente «Buscar en esta zona» o «Centrar en mi posición».

## Comprobación

- Pruebas unitarias (`MapEmptyBannerStateTest` verificando 50 movimientos consecutivos en zona vacía sin reaparición, además de la suite completa), pruebas del publicador (`scripts/tests`), `lintDebug` y compilación `assembleRelease` ejecutadas localmente sin errores.
