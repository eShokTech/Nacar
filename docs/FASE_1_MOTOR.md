# NÁCAR TCG · Fase 1: motor de juego

**Versión:** 0.1.0-prototype  
**Estado:** motor base implementado y probado localmente. Las cifras y reglas marcadas como provisionales son parámetros de prototipo, no reglas oficiales definitivas.

## Alcance de esta fase

La Fase 1 entrega un motor Kotlin puro, separado de Android, Compose y cualquier interfaz. Recibe comandos de juego, valida acciones, actualiza el estado y genera eventos. La interfaz futura no debe modificar las cartas ni aplicar daño por su cuenta: debe invocar este motor y representar el resultado.

Incluye:

- Partida de dos jugadores, líder, mazo, mano, campo, objetos y descarte.
- Turnos, robo, despliegue, equipamiento, ataque, daño, curación y victoria.
- Estadísticas ATQ, DEF, HAB y ENE en el modelo de cartas.
- Efectos de Rok, Sektir, Tuiq, Bord, Kret, Trat, Glar IV, Lobo Salvaje, Jabalí Salvaje, Águila Real, Hondero, Acólito y Rakkor.
- Bolsa de Dimensiones y Atrapasueños.
- Registro de eventos para historial, repeticiones y depuración.
- Proyecciones de estado que ocultan la mano rival y la carta guardada boca abajo; incluyen ATQ/DEF actuales y disponibilidad de ataque para la interfaz.
- Fuente aleatoria inyectable para que las tiradas, barajados y selección aleatoria se puedan reproducir en pruebas.
- Pruebas automáticas sin dependencias externas.

## Reglas base provisionales de la primera partida

Estas reglas permiten ejecutar partidas de prueba sin inventar un tablero de zonas. Se pueden ajustar sin reescribir el motor.

1. **Dos jugadores.** Cada jugador elige un Portador como líder. El líder comienza en el campo y su vida es la condición de victoria.
2. **Victoria.** Cuando el líder de un jugador llega a 0 de vida, gana el rival. Las demás unidades que llegan a 0 se descartan. Si Glar IV es el líder inicial, `PlayerSetup` debe incluir su elección de entrada.
3. **Mano y robo.** La mano inicial es de 5 cartas. Al comenzar cada turno, el jugador activo roba 1 carta si aún tiene cartas en su mazo.
4. **Turno.** El prototipo usa una fase principal y el cierre del turno. Al comenzar el turno se procesan efectos de inicio, se roba y se habilitan las unidades propias.
5. **Despliegue.** Por defecto se puede jugar 1 unidad y 1 objeto por turno. No se paga un coste de ENE todavía: el significado de ENE como recurso/coste no está definido.
6. **Ataque.** Cada unidad puede atacar una vez por turno propio. Una unidad recién desplegada no ataca hasta el siguiente turno de su propietario.
7. **Objetivos.** Se puede atacar cualquier unidad rival, incluido su líder. No hay bloqueo obligatorio, filas ni zonas.
8. **Daño de combate (provisional).** El daño se calcula como `máx(0, ATQ efectivo - piso(DEF del objetivo / 2))`. Cada 2 puntos de DEF reducen 1 punto de daño. Los efectos que añaden daño se aplican después de esa reducción.
9. **Defensa.** La DEF funciona como reducción de daño en esta primera prueba. HAB y ENE se conservan en el modelo y en las cartas, pero no se gastan ni se consumen como recursos generales todavía.
10. **Curación.** La vida nunca puede superar la vida máxima impresa de la carta.
11. **Objetos.** Los objetos se juegan al campo. Los que requieren portador se equipan a una unidad aliada. Si el portador es eliminado, sus objetos equipados se descartan.
12. **Sin zonas.** No hay movimiento, adyacencias, filas ni control de territorio en esta fase. El campo es una lista plana de unidades por jugador.

### Por qué el daño está parametrizado

La fórmula de daño es una hipótesis de prototipo, no una regla aprobada previamente. Está centralizada en `GameRules` para poder sustituirla tras las primeras partidas. Por ejemplo, `defensePointsPerDamageReduction` permite cambiar cuánto DEF reduce cada punto de daño.

## Efectos implementados

| Carta | Resolución en el motor |
|---|---|
| Rok | Lanza un d6 al atacar. Un resultado impar añade 2 de daño. |
| Sektir | Una vez por turno propio crea una Ilusión de un aliado en juego. Copia definición, estadísticas y habilidad; conserva la vida actual del original; no copia objetos equipados. La Ilusión puede resolver una acción y luego se desvanece, o desaparecer al final del turno. Una Ilusión no puede crear otra Ilusión. |
| Tuiq | Cada punto de daño recibido aumenta su ATQ en 1, hasta +4. El bono dura hasta el final de su siguiente turno propio si el daño se recibió en turno rival. Después de atacar, no ataca durante su siguiente turno propio. |
| Bord | Si la DEF actual del objetivo es menor que el ATQ actual de Bord, ese ataque añade 2 de daño. |
| Kret | Antes de resolver su ataque, reduce en 2 la DEF del objetivo hasta el inicio del siguiente turno propio de Kret. |
| Trat | Al recibir daño, coloca en el atacante contadores iguales a la mitad del daño realmente recibido. Al inicio del siguiente turno propio de Trat, cada objetivo marcado recibe 1 de daño por contador; si al menos un objetivo recibe daño, Trat pierde 1 de vida. |
| Glar IV | Al entrar, elige robar 2, hacer que el rival descarte hasta 2, o reducir en 2 la DEF de una unidad rival durante ese turno. |
| Lobo Salvaje y Jabalí Salvaje | Tras infligir daño con un ataque, una unidad aliada elegida al azar recibe la mitad del daño realmente infligido. La selección incluye al líder y puede incluir a la propia criatura. |
| Águila Real | Los ataques cuerpo a cuerpo no le hacen daño. Al comienzo de cada tercer turno propio, permite mirar la carta superior y dejarla o barajar el mazo restante. |
| Hondero | Cada dos turnos propios puede elegir una segunda unidad rival; el mismo ataque se resuelve también contra ella, aplicando su DEF. |
| Acólito | Se activa al entrar si ya controlas al menos 2 unidades con etiqueta `SIMPLE_UNIT`. Después de cada turno rival, cura 1 de vida a todas las unidades de ambos jugadores. |
| Rakkor | Si derrota a una unidad con su ataque, puede realizar un segundo ataque ese turno. Después del segundo ataque recibe 2 de daño. |
| Bolsa de Dimensiones | Una activación guarda una carta de la mano o una unidad del campo boca abajo y roba 1. Una unidad guardada conserva su vida actual y descarta sus objetos equipados. Puede recuperarse en cualquier turno, incluso durante el turno rival; vuelve a la mano y la Bolsa se descarta. No se puede guardar al líder, un objeto o una Ilusión. |
| Atrapasueños | El portador equipado es inmune a Ilusión. |

## Cartas con reglas pendientes

No se simulan todavía efectos que dependen de reglas no definidas o de textos incompletos:

- **Luk:** Huella del Caminante depende de moverse entre zonas e intercambiar posiciones. No se introducen zonas hasta que se diseñe el tablero.
- **Gólem de Roca:** proteger a un héroe desde una posición posterior requiere definir formación/posicionamiento.
- **Cronoreloj:** el texto de la transformación de personalidad y la elección exacta que sustituye habilidades aún necesita definición inequívoca. Se puede registrar/equipar, pero no activa un efecto incompleto.
- **Cubo Espejo:** falta cerrar su texto de efecto.
- **Gopa:** la cantidad exacta de vida que sacrifica y cura no se ha definido.
- **Colibrí:** falta cerrar su habilidad y sus estadísticas completas.
- **Otras criaturas de control de realidad:** se integrarán cuando nombre y efecto estén aprobados.

Estas cartas no se tratan como implementadas por el solo hecho de aparecer en el catálogo. Se marcan explícitamente para evitar que la app invente reglas.

## Límites conocidos del prototipo

- No hay animaciones, arte de cartas, editor de mazos, multijugador, matchmaking, guardado en nube ni interfaz móvil en Fase 1.
- No hay coste de invocación ni sistema general de energía.
- No hay límite de tamaño de mano, límite de campo, límite de copias ni regla de agotamiento de mazo.
- Los efectos pendientes mencionados arriba no se pueden activar.
- La Bolsa conserva la vida actual de una unidad guardada; reinicia modificadores temporales y descarta sus objetos equipados antes de devolverla a la mano.
- Los eventos y proyecciones están preparados para una interfaz, pero todavía no existe cliente visual.

## Ejecutar las pruebas

Desde la carpeta `engine`:

```bash
bash run-tests.sh
```

El script compila el motor y el ejecutor de pruebas con `kotlinc`, sin descargar dependencias ni requerir Android Studio o Gradle. La batería actual contiene 22 pruebas automáticas.
