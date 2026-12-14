# Conceptos · ronda 2: simple, con compañero

En esta ronda se mezcla lo que te gustó de la primera:

- **Hoy** toma la sencillez de *Brote*:
  - pocas tarjetas y grandes;
  - botones y checks con volumen 3D suave;
  - mucho aire.
- **Detalle** y **Logros** son los de *Jardín cálido*.
- Se añade un **personaje compañero** que reacciona a lo que haces.

Cada pantalla aparece en **2 paletas**: una fresca y luminosa (nueva) y la cálida de Jardín como referencia.
Todavía no se implementa nada: esto es para elegir.

![Comparación](comparacion.png)

## Qué cambió respecto a la ronda 1

| | Ronda 1 | Ronda 2 |
|---|---|---|
| Hoy | 5 tarjetas, tira de 7 días y tarjeta verde con el resumen | 4 tarjetas grandes con botones 3D. Nubi saluda y propone por dónde empezar; solo queda una barra de progreso. |
| Detalle | Jardín: calendario con bandas, mapa de 20 semanas y 3 cifras | Igual, con volumen suave en las tarjetas y en el día de hoy |
| Logros | Racha con llama y confeti, insignias orgánicas | Igual, pero quien celebra es Nubi, con un arcoíris |
| Personaje | — | 3 propuestas, con 4 poses cada una |
| Color | Crema, verde y coral | **Fresca** (nueva) y **cálida** como referencia |

## El compañero

| | Personalidad | Por qué |
|---|---|---|
| **Nubi** (recomendada) | Una nubecita esponjosa y optimista. Saluda por la mañana y se anima al marcar. Celebra con arcoíris al completar el día; si la racha peligra se pone gris y suelta una gotita. | Su silueta de nube se reconoce incluso a 24 dp. El arcoíris y la nube gris cuentan el estado sin palabras. Encaja con la paleta fresca y, en la cálida, se vuelve una nube de atardecer. |
| **Lumi** | Una luciérnaga curiosa. Su barriga brilla más cuanto más larga es la racha y casi se apaga si está en peligro. | La luz como metáfora de la racha es muy clara. Es la mejor alternativa si se prefiere un tono más mágico. |
| **Canto** | Un guijarro de río tranquilo, con musgo y una florecita. Su lema: «gota a gota se pule la piedra». | Habla de constancia. Es el más sereno de los tres. |

Los tres son originales. Se dibujaron con degradados radiales, brillos y sombras suaves para dar volumen.

En [`personajes.png`](personajes.png) están las 4 poses de cada uno:
- saluda;
- se anima;
- celebra;
- se preocupa.

Al lado de las poses aparece cada personaje en tamaño de widget.

## Pantallas

| | Fresca | Cálida |
|---|---|---|
| Hoy | ![](hoy-fresca.png) | ![](hoy-calida.png) |
| Detalle | ![](detalle-fresca.png) | ![](detalle-calida.png) |
| Logros | ![](logros-fresca.png) | ![](logros-calida.png) |

## Widget con el personaje

![Widget de racha](widget.png)

- **Racha 2×2** en fresca, cálida y oscuro. La versión oscura muestra la racha en peligro: Nubi preocupada y el texto «¡Aún estás a tiempo!».
- **1×1** con Nubi y el número de la racha. Sirve para comprobar que la silueta se reconoce en pequeño.

## Paletas

**Fresca**

| Uso | Color |
|---|---|
| Fondo | `#F5FAFE` |
| Superficie | `#FFFFFF` |
| Tinta | `#16324A` |
| Primario (cielo) | `#2AA7E0` |
| Acento (aguamarina) | `#22B8A8` |
| Racha | `#C2512A` |

Pasteles por hábito (fondo / fuerte):

| Hábito | Fondo | Fuerte |
|---|---|---|
| Cielo | `#D7EEFF` | `#3D9BE9` |
| Menta | `#D4F5E9` | `#2DBE8C` |
| Lila | `#E7E0FF` | `#8C6BE0` |
| Melocotón | `#FFE2D8` | `#F08A6B` |
| Mantequilla | `#FFF1C7` | `#E8B52A` |

**Cálida** (Jardín, como referencia)

| Uso | Color |
|---|---|
| Fondo | `#FBF8F3` |
| Verde bosque | `#1F6B57` |
| Coral | `#B4492F` |

Los pasteles por hábito son los de la ronda 1.

## Referencias en Mobbin (iOS)

- [Me+: widgets con mascota que celebra y lista de hábitos](https://mobbin.com/screens/0cdeb663-a2b8-421b-8f91-9923ec5776e5)
- [BitePal: racha grande con calendario y personaje-llama](https://mobbin.com/screens/c6961180-60fb-450b-88af-27755cdfd567)
- [Duolingo: calendario de racha con bandas](https://mobbin.com/screens/801382ea-9bcc-4fd6-b461-a14b36161486)
- [Atoms: detalle de hábito con mapa de calor](https://mobbin.com/screens/cb5c8c7c-6b3c-4f70-ae75-114159010ed3)

## Cómo se generaron

Las maquetas son HTML en [`fuente/`](fuente/) y usan la fuente Nunito de la app. Los personajes están en `personajes.js`, como SVG. Se convierten en PNG con Chrome sin ventana:

```sh
docs/conceptos/ronda2/fuente/render.sh pantallas.html hoy-fresca ../hoy-fresca.png
docs/conceptos/ronda2/fuente/render.sh personajes.html x ../personajes.png 1600 950 1.5
docs/conceptos/ronda2/fuente/render.sh comparacion.html x ../comparacion.png 1800 2500 1
```
