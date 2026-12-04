# Gass 2.2.19 — validación

Fecha: 4 de diciembre de 2026. Autor público: Mosqueteroweb. Versión Android: 2.2.19 / código 39.

Origen: aviso del usuario. Tras ir a una gasolinera y volver a Gass, «Ir» en otra abría Google Maps sin la ruta nueva.

Causa: Google Maps ignora un destino nuevo mientras ya está guiando, normalmente desde su ventana flotante. La 2.2.17 daba por hecho que `google.navigation:` sustituía la ruta activa, pero no se había comprobado en pantalla.

Cambio en `NavigationHelper`: se abre Google Maps cerrando su tarea anterior (y con ella la ruta vieja) y un segundo después se repite el mismo destino, porque el primer envío puede perderse al cerrarse la ruta. Con otro navegador predeterminado no cambia nada.

## Comprobación

- Pruebas unitarias correctas y lint sin errores.
- Emulador arm64 (Android 16) con Google Maps 25.11 y dos gasolineras de prueba, porque el servicio del Ministerio respondía 503. Se comprobó el destino que mostraba Maps después de pulsar «Ir»:
  - Antes del cambio, con la misma orden y la ventana flotante: 6 de 6 veces seguía la ruta anterior.
  - Con el cambio y la ventana flotante: destino correcto en 5 de 5, además de encadenar tres rutas y pulsar dos veces seguidas.
  - Con Maps cerrado y volviendo con «atrás» hasta Gass: destino correcto.
- Pendiente de confirmar en el teléfono, con una versión de Google Maps más reciente.
