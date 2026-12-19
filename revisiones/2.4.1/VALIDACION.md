# Gass 2.4.1 — validación

Fecha: 19 de diciembre de 2026. Autor público: Mosqueteroweb. Versión Android: 2.4.1 / código 46.

Origen: en un plegable abierto, la lista salía tan estrecha que los textos se partían letra a letra, y alrededor de Valdemoro (Madrid) no aparecía ninguna gasolinera hacia el sur, sin ningún aviso.

## Causa de las gasolineras que faltaban

La lista incompleta que dio el servicio del Ministerio el 19-12-2026 a las 19:34 tiene ese mismo hueco: a 25 km de Valdemoro, 34 estaciones con GLP, gasolina 95 y gasóleo A, ninguna al sur. El Geoportal da 64, ocho de ellas al sur. La 2.4.0 solo comprobaba el total nacional, por lo que una lista larga con huecos en una zona, o guardada por una versión anterior, podía pasar sin aviso.

## Cambios

- Gass compara la lista con las estaciones que se conocen en cada casilla de una décima de grado dentro del radio (recuento del Geoportal del 19-12-2026). Hay hueco si falta más del 15 % del conjunto, o más de la mitad en una casilla con ocho o más. Entonces usa el Geoportal y, si no responde, avisa de que la lista está incompleta. También se aplica a la lista guardada.
- Pantalla grande más alta que ancha: mapa arriba y lista debajo, a todo el ancho.
- Pantalla grande apaisada: la lista ocupa entre el 42 % y el 54 % según el ancho y el tamaño de letra.
- El botón de ordenar pasa a otra línea si no cabe; los nombres de los carburantes se ajustan en vez de cortarse.

## Comprobación

- Emulador Android 16 con el servicio del Ministerio dando la lista vacía: 64 estaciones a 25 km de Valdemoro, las mismas que la consulta directa al Geoportal, incluidas Illescas, Seseña, Ciempozuelos y Aranjuez.
- Capturas a 1510×2000 y 2000×1510 con letra al 170 %, y en móvil a 1080×2400 (letra al 100 % y al 170 %) y apaisado.
- 64 pruebas unitarias (tres nuevas), lint sin errores y 23 pruebas instrumentadas.

## Límites

- La detección del hueco con una lista larga se ha comprobado con pruebas unitarias, no con una respuesta real del servicio, que durante la comprobación venía vacía.
- El recuento por zonas es fijo. Si con los años cierran muchas estaciones de una zona, habrá que renovarlo.
