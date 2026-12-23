# NÁCAR Engine

Kotlin puro, sin dependencias Android ni UI. Está diseñado para conectarse después a una aplicación Android con Jetpack Compose sin mover reglas de negocio a las pantallas.

## Ejecutar pruebas

```bash
bash run-tests.sh
```

## Paquete

`com.nacar.engine`

- `Model.kt`: cartas, estadísticas, reglas configurables, eventos y fuente aleatoria.
- `Runtime.kt`: instancias de carta, estado de jugador y proyecciones públicas seguras.
- `DefaultCards.kt`: catálogo de prototipo con las cartas cuya información está suficientemente definida.
- `GameEngine.kt`: comandos y resolución de partida.
- `src/test`: pruebas ejecutables del motor.

El cliente debe solicitar `viewFor(playerId)` y no debe recibir directamente el mazo ni la mano del rival. Las reglas pendientes permanecen marcadas en `docs/FASE_1_MOTOR.md`.
