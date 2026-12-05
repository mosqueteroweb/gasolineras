# Gass 2.2.20 — precios del Ministerio actualizados

**Autor: Mosqueteroweb. Versión Android: 2.2.20 / 40.**

- **Precios al día de nuevo**: actualizado el servicio oficial del Ministerio al nuevo dominio (`energia.serviciosmin.gob.es`), que sustituye al antiguo (`sedeaplicaciones.minetur.gob.es`, caído con error 503).
- **Respaldo automático**: si el dominio principal falla temporalmente, la app intenta recuperar los precios desde la dirección alternativa sin perder los datos guardados.

**Validación:** [VALIDACION.md](https://github.com/mosqueteroweb/gasolineras/blob/v2.2.20/revisiones/2.2.20/VALIDACION.md).

**Comprobación local:** pruebas unitarias, pruebas del publicador, lint sin errores y compilación de release verificada, más contraste en directo contra el servicio oficial. Se instala encima de la 2.2.19 conservando datos.
