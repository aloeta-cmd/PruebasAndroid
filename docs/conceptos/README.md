# Conceptos de rediseño (v1.0)

Dos direcciones visuales para la siguiente versión de la app. **Todavía no se implementa ninguna:** primero eliges tú.

Las dos conservan lo que ya te gustó de la v0.8:
- la tipografía Nunito;
- los íconos con forma «galleta / sol» de Material Expressive;
- los logros y la racha;
- el verde + coral como colores de marca.

![Comparación](comparacion.png)

## A · Jardín cálido (evolución de la v0.8)

Claro y amable, con mucho aire. El color crema y el verde bosque siguen siendo la base, y cada hábito tiene su propio pastel.

| Hoy | Detalle | Logros |
|---|---|---|
| ![](a-hoy.png) | ![](a-detalle.png) | ![](a-logros.png) |

- **Hoy:**
  - tira de 7 días, cada uno con un anillo de cumplimiento;
  - tarjeta verde con «4 de 6» y la racha;
  - un botón grande para marcar cada hábito;
  - segmentos para los hábitos que se cuentan (vasos de agua).
- **Detalle:**
  - calendario del mes, con los días seguidos unidos en una banda;
  - mapa de calor de 20 semanas, estilo GitHub;
  - racha, récord y % de los últimos 30 días.
- **Logros:**
  - la racha en grande, con llama y confeti;
  - 7 puntos para la semana;
  - insignias con formas orgánicas;
  - las insignias bloqueadas muestran un anillo con su avance.

Referencias en Mobbin (iOS):
- [Duolingo: calendario de racha con bandas](https://mobbin.com/screens/801382ea-9bcc-4fd6-b461-a14b36161486)
- [BitePal: racha grande con llama y calendario](https://mobbin.com/screens/c6961180-60fb-450b-88af-27755cdfd567)
- [Atoms: detalle de hábito con mapa de calor](https://mobbin.com/screens/cb5c8c7c-6b3c-4f70-ae75-114159010ed3)

## B · Anillos nocturnos

Oscuro primero, con colores vivos por hábito y más datos en cada pantalla. Se inspira en las apps de salud y deporte.

| Hoy | Detalle | Logros |
|---|---|---|
| ![](b-hoy.png) | ![](b-detalle.png) | ![](b-logros.png) |

- **Hoy:**
  - anillos concéntricos del día, uno por hábito, con su leyenda;
  - tira de días con puntos de color;
  - hábitos agrupados en mañana y noche;
  - mini-barras de los últimos 7 días en cada fila.
- **Detalle:**
  - un anillo enorme con la racha;
  - cuatro cifras: récord, 30 días, total y mejor día;
  - barras por semana;
  - el año completo;
  - las mejores rachas.
- **Logros:**
  - la racha con degradado de fuego y una barra hasta el siguiente logro;
  - niveles bronce, plata y oro;
  - insignias hexagonales con brillo.

Referencias en Mobbin (iOS):
- [Bevel: panel oscuro con anillos de progreso](https://mobbin.com/screens/3fe55859-fa16-4472-bd7a-46cf38791850)
- [WHOOP: logros hexagonales en oscuro](https://mobbin.com/screens/ee83cea3-9161-406c-961b-76910c776c88)
- [Strava: widgets de racha y anillo semanal](https://mobbin.com/screens/1c996718-ab94-4247-85b3-80885bab44c9)

## Qué aprendí de las apps premium

| Aspecto | Patrón que se repite |
|---|---|
| Color | Un color de marca y un color propio por hábito. Lo «hecho» se rellena y lo pendiente es solo contorno. |
| Iconografía | Emoji o glifo dentro de una forma con identidad (galleta, hexágono, escudo). Las insignias bloqueadas van en gris con su progreso visible. |
| Celebraciones | El número de la racha en tamaño gigante, una llama, confeti o brillo al desbloquear, y una barra hasta la siguiente meta. |
| Historial | Calendario con días unidos en racha, mapa de calor anual y barras por semana. |
| Densidad | Las apps de bienestar dejan mucho aire (A); las de deporte o salud muestran muchos datos (B). |
| Movimiento | Anillos que se cierran con resorte, cambio de forma al marcar y vibración corta. |

## Cómo se generaron

Las maquetas son HTML en [`fuente/`](fuente/), con la fuente Nunito de la app. Se convierten en PNG con Chrome sin ventana:

```sh
docs/conceptos/fuente/render.sh a-jardin.html hoy ../a-hoy.png
```

No son código de la app. Solo sirven para decidir la dirección antes de programarla.
