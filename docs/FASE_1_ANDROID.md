# Fase 1 · Motor y partida Android

## Qué se puede jugar

La versión inicial es una partida local para dos personas en el mismo teléfono. Cada jugador elige un Portador como líder. Ambos comienzan con una mano de cinco cartas; el primer jugador comienza su turno y roba una carta.

El motor valida las acciones, aplica los efectos y entrega una vista segura a la aplicación. La interfaz no modifica directamente la vida, el daño ni la mano de los jugadores.

## Reglas de prototipo

- Dos jugadores y un Portador líder por jugador.
- La vida del líder determina la derrota. Cuando llega a cero, gana el rival.
- Mano inicial de cinco cartas y robo de una carta al comienzo de cada turno.
- En el prototipo se puede desplegar una unidad y jugar un objeto por turno.
- Una unidad recién desplegada no ataca hasta el siguiente turno de su propietario.
- Cada unidad puede realizar un ataque por turno propio, salvo efectos que concedan otro ataque.
- Se puede elegir como objetivo cualquier unidad rival, incluido su líder.
- La Defensa reduce el daño: cada dos puntos de DEF reducen un punto de daño. La fórmula está centralizada en `GameRules` y sigue siendo provisional.
- La curación no supera la vida máxima impresa.
- Al eliminarse el portador, sus objetos equipados se descartan.
- El campo actual es una lista simple de unidades. Todavía no hay filas, zonas ni adyacencias.

No se consume ENE como recurso general y todavía no hay un coste universal de invocación. No se deben inferir esas reglas a partir del número ENE impreso.

## Efectos jugables

El catálogo inicial contiene las cartas de Portador y las unidades/objetos que tienen reglas suficientemente concretas:

- Rok: prueba de probabilidad con dado.
- Sektir: crea una Ilusión temporal de una unidad aliada.
- Tuiq: aumenta el ataque al recibir daño y queda agotado tras atacar.
- Bord: castiga a objetivos con defensa menor a su ataque.
- Kret: reduce temporalmente la defensa del objetivo.
- Trat: acumula contadores de Plaga y los detona al inicio de su turno.
- Glar IV: elige uno de tres efectos al entrar en juego.
- Lobo Salvaje y Jabalí Salvaje: redirigen la mitad del daño causado a una unidad aliada aleatoria.
- Águila Real: los ataques cuerpo a cuerpo no le hacen daño y cada tres turnos propios permite mirar la carta superior y decidir si se baraja el mazo.
- Hondero: cada dos turnos propios puede añadir un segundo objetivo al ataque.
- Acólito: se activa si ya hay dos unidades simples aliadas y cura a todas las unidades después de cada turno rival.
- Rakkor: puede realizar un segundo ataque si derrota a una unidad y después recibe dos de daño.
- Bolsa de Dimensiones: guarda una carta de la mano o una unidad del campo boca abajo, roba una carta y permite recuperar la guardada durante cualquier turno. Solo su propietario puede recuperarla; la Bolsa se descarta al hacerlo.
- Atrapasueños: el portador equipado es inmune a Ilusión.

## Reglas que permanecen pendientes

No se activan efectos incompletos. En particular:

- Luk: su Huella depende de movimiento entre zonas y de intercambiar posiciones.
- Gólem de Roca: requiere definir formación y posición posterior.
- Cronoreloj: la sustitución de habilidad y el cambio de personalidad requieren cerrar con precisión la selección y resolución.
- Cubo Espejo: falta cerrar el texto definitivo.
- Gopa: falta especificar exactamente el sacrificio y la curación.
- Colibrí: faltan habilidad y estadísticas definitivas.

Esas cartas pueden aparecer en el catálogo de diseño cuando su texto esté aprobado, pero la aplicación no inventa su funcionamiento.

## Estructura técnica

- `engine/`: estado, catálogo, reglas, comandos y pruebas deterministas en Kotlin puro.
- `app/`: actividad Android y pantalla de partida en Jetpack Compose.
- `docs/CARTAS_PERSONAJES.md`: primer elenco de Portadores.
- `assets/brand/`: logotipo de NÁCAR.

## Pruebas y APK

GitHub Actions ejecuta ` :engine:engineSpec `, compila el APK debug y corre Android Lint en cada push a `main`.

El APK se publica como artefacto `nacar-android-debug-apk` de la ejecución en **Actions**.
