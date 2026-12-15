# v1.1 · Diseño de autor: análisis y tres conceptos

Propuesta para validar. Nada de esto está programado todavía.

| Concepto | Idea | A favor | En contra |
|---|---|---|---|
| **A. Vinilo** (recomendado) | Objetos 3D, una tarjeta grande y fichas pequeñas | Es el que mejor combina con el pingüino 3D y admite muchos hábitos | Necesita encargar los objetos en Blender |
| **B. La ruta** | El día es una subida a la cumbre | El más original | Con más de 7 hábitos hay que desplazarse, y los nombres largos caben mal |
| **C. Cuaderno** | Renglones y sellos de tinta | El más ligero y legible, sin renders | El pingüino 3D convive peor con los sellos planos |

Imágenes: `antes-despues-a.png`, `antes-despues-b.png` y `antes-despues-c.png`. El «antes» es una captura real de la v1.0.0; el «después» es una maqueta HTML (`fuente/`). Los objetos de A son dibujos provisionales.

## Qué se ve en las apps de referencia

Son pantallas de iOS, porque Mobbin no tiene Android. Las capturas son fijas: el movimiento y la vibración que proponemos son idea nuestra, no algo observado.

- **Streaks.** Un solo color de fondo y [siluetas negras dentro de círculos blancos](https://mobbin.com/screens/e5bb95d0-00fa-4ca1-bfb7-a5fa4495d517?utm_source=claude&utm_medium=ai-assistant&utm_source_platform=mcp), todas con el mismo peso. Los textos van en mayúsculas condensadas. El hábito de 8 vasos muestra [un anillo partido en 8](https://mobbin.com/screens/fc8693db-2c69-4ab1-b466-79734f34b0e9?utm_source=claude&utm_medium=ai-assistant&utm_source_platform=mcp). *Tomamos:* un set con un solo criterio de dibujo y la meta contada por piezas.
- **(Not Boring) Vibes.** (Not Boring) Habits no apareció en Mobbin; esta app es del mismo estudio. Usa [iconos con volumen y sombra propia](https://mobbin.com/screens/f3e32080-80df-4178-9789-f57f4f8cebf9?utm_source=claude&utm_medium=ai-assistant&utm_source_platform=mcp), un título muy pesado y texto monoespaciado pequeño. Hasta [los ajustes](https://mobbin.com/screens/1b61b634-747e-45b6-9601-4ba6ab75d8dd?utm_source=claude&utm_medium=ai-assistant&utm_source_platform=mcp) llevan iconos con volumen, y la vibración se puede apagar. *Tomamos:* el contraste fuerte de tamaños.
- **Finch.** El personaje vive en [una escena que ocupa el tercio superior](https://mobbin.com/screens/e7f40efd-01a8-4f03-828e-31db0c35dbc2?utm_source=claude&utm_medium=ai-assistant&utm_source_platform=mcp), no en un hueco blanco, y la navegación usa dibujos propios. [Al completar una meta](https://mobbin.com/flows/2d8a4c8a-20d1-4239-b528-c4fbd26742a7?tab=screens&utm_source=claude&utm_medium=ai-assistant&utm_source_platform=mcp) aparecen el personaje, una barra llena y confeti. *Tomamos:* darle un lugar al pingüino.
- **Structured.** [La línea de tiempo](https://mobbin.com/screens/09f881ee-da6b-484f-b474-e52e15e35089?utm_source=claude&utm_medium=ai-assistant&utm_source_platform=mcp) no tiene tarjetas: la altura de cada cápsula indica la duración y la tarea actual se va llenando de color. Los huecos llevan frases propias («Pause concluded. Onwards!»). *Tomamos:* la estructura que cuenta algo y la voz en los detalles.
- **Opal.** [El temporizador](https://mobbin.com/screens/f4a87447-8dde-4111-ad25-2f264eff24ab?utm_source=claude&utm_medium=ai-assistant&utm_source_platform=mcp) es un objeto: un reloj digital con marco y cristal. El resto de la pantalla queda casi en negro. *Tomamos:* un único protagonista por pantalla.

## Iconos que harían falta para A

Vista de tres cuartos, luz arriba a la izquierda, el mismo material que el pingüino, alfa y sin sombra en el suelo. Para la tarjeta grande hacen falta 512 px; de ahí se reducen a 128 px.

**Hábitos, los 24 que hoy se pueden elegir:**

1. Primero los 6 de la maqueta: gota, libro, zapatilla, piedras apiladas (meditar), muela, luna (sin pantallas).
2. Después: ensalada, almohada (dormir), pesa, bota de montaña (caminar), guitarra, pluma, escoba, pastilla, brote, cigarro tachado, banderín (genérico), manzana, crema, paleta de pintura, cerebro, manos juntas, libreta, sol.

**Comunes:** llama de la racha y trofeo.

Las insignias de Logros se harían en una segunda tanda, con el estilo ya aprobado. La navegación usa Material Symbols Rounded (campamento y montañas), sin render.

Un hábito guardado con un emoji fuera de esta lista seguirá mostrando su emoji, para no cambiarle los datos a nadie.

## Voz del pingüino

Habla de rutas, brújula y cumbres, en frases cortas y sin exclamaciones de relleno. Ejemplos: «Media montaña antes del desayuno», «La brújula dice agua. Yo le haría caso», «Campamento montado. Mañana, más arriba».

## Licencias

Fredoka y Baloo 2: OFL (textos en `fuente/tipos/`). Material Symbols: Apache 2.0.

Para regenerar una imagen: `cd fuente && ./render.sh hoy.html a "$PWD/../hoy-a.png" 412 915 2`.
