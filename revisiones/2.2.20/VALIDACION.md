# Gass 2.2.20 — validación

Fecha: 5 de diciembre de 2026. Autor público: Mosqueteroweb. Versión Android: 2.2.20 / código 40.

Origen: aviso del usuario. La lista de gasolineras llevaba varios días sin actualizarse con precios nuevos.

Causa: el servicio REST en `sedeaplicaciones.minetur.gob.es/ServiciosRESTCarburantes/` devolvía `HTTP 503 Service Unavailable` (`Microsoft-HTTPAPI/2.0`) en todos sus endpoints, por lo que `FuelRepositoryImpl` conservaba los últimos datos guardados en caché sin poder refrescarlos. El servicio oficial del Ministerio opera ahora en `energia.serviciosmin.gob.es/ServiciosRestCarburantes/`.

Cambio en `ApiClient`: se actualiza la URL base principal a `https://energia.serviciosmin.gob.es/ServiciosRestCarburantes/` y se añade `FallbackFuelApiService` para intentar la dirección alternativa si el origen principal falla o devuelve una lista vacía, propagando cancelaciones de corrutinas sin reintentos innecesarios.

## Comprobación

- Contraste en directo contra `https://energia.serviciosmin.gob.es/ServiciosRestCarburantes/PreciosCarburantes/EstacionesTerrestres/`: `HTTP 200`, certificado TLS válido (`*.serviciosmin.gob.es`), 11.570 estaciones con fecha `05/12/2026 18:20:28` y compatibilidad completa con todos los campos de `FuelApiResponse` y `FuelStationDto`.
- Pruebas unitarias (`FallbackFuelApiServiceTest` y resto de la suite), pruebas del publicador (`scripts/tests`), `lintDebug` y compilación `assembleRelease` ejecutadas localmente sin errores.
