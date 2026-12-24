# NÁCAR — Sistema de identidad visual

## Dirección aprobada

**Sistema dual: oscuro mineral + claro arquitectónico.** La interfaz debe sentirse parte del universo de NÁCAR sin adoptar los colores de un dominio ni de una expansión concreta.

## Principios

- La identidad de la interfaz es transversal a todos los sets.
- Los marcos, líneas, simetrías y remates geométricos de las cartas existentes inspiran los contenedores y separadores de la aplicación.
- No rediseñar ni alterar las plantillas maestras de cartas aprobadas.
- Los colores de cada expansión y dominio pertenecen a sus cartas y contenidos; no definen el tema global.
- La ornamentación de la interfaz debe ser más discreta que la de las cartas.

## Paleta base

| Token | Color | Uso |
|---|---|---|
| Grafito | #202326 | Fondo oscuro principal |
| Pizarra | #34393D | Superficies oscuras y paneles |
| Marfil | #D8D5CC | Superficies claras |
| Acero | #77838A | Líneas, estados secundarios y acentos fríos |
| Champán | #B49A72 | Acento cálido moderado |
| Texto claro | #E5E2DA | Texto sobre fondos oscuros |
| Texto secundario | #B4B8B8 | Metadatos y ayudas |

## Uso dual

- Inicio y navegación pueden usar fondos grafito/pizarra con paneles marfil puntuales.
- Colección debe priorizar lectura y contraste; las cartas conservan sus colores originales.
- Sobres pueden usar superficies oscuras y acentos específicos de la expansión activa, sin cambiar la identidad global.
- Constructor y ajustes pueden utilizar paneles claros para facilitar tareas densas.
- El tablero debe priorizar legibilidad y zonas claras, con fondos oscuros de apoyo.

## Lenguaje formal

Geometría simétrica, líneas finas, curvas controladas, marcos con remates y detalles inspirados en fragmentos dimensionales. Evitar neón dominante, estética medieval genérica y ornamentación excesiva.

## Alcance de esta primera implementación

Se establece la paleta neutral en los temas y pantallas actuales como primera migración. Esto no representa todavía el rediseño completo de navegación, composición, cartas, sobres ni tablero. Las ilustraciones y plantillas de cartas permanecen intactas.


## Apertura de sobres
- El sobre se presenta como un objeto físico, no como un botón plano.
- La interacción se divide en corte del sello, apertura del envoltorio y revelación individual de las seis cartas.
- La carta de mayor rareza incluida en el sobre ocupa siempre la sexta posición.
- La identidad del sobre permanece neutral respecto a los colores de los sets.


## Versionado de distribución
- Cada APK publicada incrementa versionCode y versionName.
- El manifiesto de la GitHub Release debe coincidir exactamente con la versión compilada en el APK.
- No considerar una publicación completa si el APK y los metadatos de la Release no coinciden.
