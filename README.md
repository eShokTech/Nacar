# NÁCAR TCG

NÁCAR es un juego de cartas coleccionables de fantasía y alteración de la realidad. Este repositorio contiene el proyecto completo: reglas, catálogo de cartas, motor de juego y cliente Android.

## Estado actual

**Versión 0.1.29: primera expansión de interfaz del cliente Android.**

- Hub principal con navegación a Inicio, Colección y Constructor de mazos.
- Catálogo navegable con búsqueda, filtros por tipo y ficha detallada de cada carta.
- Constructor de mazos editable que alimenta la partida local.
- Preparación de partida con selección de nombres y Portadores.

- Aplicación Android nativa con Kotlin y Jetpack Compose.
- Centro de actualizaciones integrado: consulta la Release oficial, compara versiones, descarga el APK y abre el instalador de Android sin borrar los datos.
- Motor de reglas Kotlin puro, independiente de la interfaz.
- Partida local para dos jugadores en un mismo dispositivo.
- Líderes, mano, mazo, campo, objetos, combate, daño, curación y condición de victoria.
- Efectos jugables de las cartas cuya regla ya está definida.
- La Bolsa de Dimensiones permite guardar una carta boca abajo y recuperarla durante cualquier turno, solo por su propietario.
- La app consulta proyecciones privadas del motor: no recibe la mano del oponente ni la identidad de una carta guardada boca abajo.

Las estadísticas y reglas indicadas como provisionales son parámetros de prueba, no un balance final aprobado.

## Descargar el APK

Cada push a `main` y cada ejecución manual de **NÁCAR Android** compila el juego, publica el artefacto `nacar-android-debug-apk` en GitHub Actions y actualiza la [versión prototipo descargable](https://github.com/eShokTech/Nacar/releases/download/android-prototype/app-debug.apk).

1. Abre la pestaña **Actions** de este repositorio.
2. Entra a la ejecución más reciente con estado verde.
3. Descarga el artefacto **nacar-android-debug-apk**.
4. Extrae el ZIP e instala `app-debug.apk` en un dispositivo Android.

## Estructura

- `app/`: cliente Android y pantallas Compose.
- `engine/`: reglas, estado de partida, cartas, comandos y pruebas.
- `cartas/`: documentación individual de personajes.
- `docs/`: decisiones de reglas y alcance de la fase.
- `assets/brand/`: identidad visual oficial de NÁCAR.

## Tecnología

- Kotlin 2.2.10
- Android Gradle Plugin 9.4.1
- Gradle 9.6.0
- Jetpack Compose con BOM 2026.09.00
- Android compile SDK 37, target SDK 36, mínimo Android 8.0 (API 26)
- Java 17 bytecode; CI con JDK 21

## Validación local

Con un Gradle compatible y Android SDK instalado:

```bash
gradle :engine:engineSpec
gradle :app:assembleDebug
```

El APK se genera en:

```
app/build/outputs/apk/debug/app-debug.apk
```

## Alcance no incluido todavía

La primera versión no incorpora multijugador por internet, matchmaking, cuentas, editor de mazos, sincronización en nube, sistema general de energía ni tablero de zonas. Las habilidades que dependen de reglas aún no definidas se identifican como pendientes en la documentación del motor y no se ejecutan de forma inventada.

El siguiente ciclo se enfocará en probar partidas reales, balancear los números y seguir incorporando las cartas aprobadas.

## Actualizaciones dentro del juego

El cliente ya incluye el Centro de Actualizaciones. Para habilitar descargas compatibles con instalaciones existentes, configura la firma estable descrita en [Firma y actualizaciones](docs/FIRMA_Y_ACTUALIZACIONES.md). Sin esa firma, Actions seguirá produciendo APK debug de pruebas, pero no publicará un APK de actualización dentro del juego.
