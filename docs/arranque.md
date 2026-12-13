# Lección 10: arranque en frío y Baseline Profiles

## ¿Qué es el "arranque en frío"?

Abrir la app cuando **no estaba en memoria** (recién instalada, tras reiniciar o después de que Android
la cerrara). Android tiene que crear el proceso, cargar el código, crear la pantalla y dibujarla.
Es el arranque más lento y el que más nota la gente.

Se mide con el tiempo hasta la **primera pantalla dibujada** (*time to initial display*).

## ¿Por qué el primer arranque es más lento de lo que podría?

El código Kotlin se convierte en **bytecode DEX** dentro del APK. El teléfono puede ejecutarlo de tres formas:

1. **Interpretado**: lee instrucción por instrucción (lento).
2. **JIT** (*just in time*): compila a código máquina mientras se usa. Ayuda, pero la primera vez
   todavía no hay nada compilado.
3. **AOT** (*ahead of time*): compilado a código máquina **antes** de abrir la app (rápido desde el
   primer momento).

Compilarlo todo con AOT ocuparía mucho espacio y haría lenta la instalación. Por eso Android compila
solo lo que se usa de verdad, pero tarda **días** en aprender qué es eso.

## El Baseline Profile

Un **Baseline Profile** es una lista, generada por nosotros, de las clases y métodos que se usan al
arrancar y en el recorrido típico. Va **dentro del APK/AAB**. Al instalar la app:

- **Google Play** lo usa para compilar esa parte con AOT durante la instalación.
- Fuera de Play (nuestro APK de GitHub Releases), lo aplica la librería **`profileinstaller`**
  poco después de la primera ejecución.

Así la app es rápida **desde el primer día**, no tras días de uso.

## Cómo está montado aquí

- **Módulo `:baselineprofile`** (plugin `com.android.test`): instala la app en un emulador o teléfono
  y la controla desde fuera con UI Automator.
  - `GeneradorPerfil`: abre la app, toca "💧" y vuelve atrás, mientras Android anota el código usado.
    Se lanza con `./gradlew :app:generateBaselineProfile` y deja el resultado en
    `app/src/release/generated/baselineProfiles/` (unas 20 000 reglas, texto legible).
  - `ArranqueBenchmark`: mide el arranque en frío 20 veces en cada modo con **Macrobenchmark**.
    Se lanza con `./gradlew :baselineprofile:connectedBenchmarkReleaseAndroidTest`.
- **App**: plugin `androidx.baselineprofile` (mete el perfil en el build release) y la dependencia
  `profileinstaller`.

El perfil se genera **en local** y se sube al repo. Regenerarlo en Actions necesitaría un emulador en
cada release, y eso son minutos que no compensan para una app tan pequeña. Conviene regenerarlo
cuando cambie mucho la pantalla principal.

## Resultados (emulador Android 17 en la Mac, release firmado)

Mediana del tiempo hasta la primera pantalla, con 20 arranques en frío por modo:

| Modo | Mediana | Rango típico (p25–p75) |
|---|---|---|
| Sin perfil (como un APK recién instalado) | **585 ms** | 557–620 ms |
| Con Baseline Profile | **496 ms** (−15 %) | 471–537 ms |
| Todo compilado (referencia, el máximo) | 484 ms | 432–572 ms |

El perfil consigue casi toda la mejora posible (496 frente a 484 ms) compilando solo una parte del código.

**Ojo con las mediciones** (también es parte de la lección):

- Una primera tanda de 10 arranques salió **al revés** (con perfil 436 ms, sin perfil 405 ms): la
  variación entre arranques (336–491 ms) era mayor que la diferencia. Con pocas repeticiones, el ruido gana.
- Los tiempos absolutos cambian de una tanda a otra (405 frente a 585 ms sin perfil) según lo ocupada
  que esté la Mac. Por eso solo se comparan modos **dentro de la misma tanda**.
- Macrobenchmark se niega a medir en emulador por defecto. Aquí se permite con
  `androidx.benchmark.suppressErrors=EMULATOR`, pero en un **teléfono real** los números son más
  fiables y la mejora suele ser mayor, porque los móviles son más lentos que la Mac.
- Una medición rápida sin Macrobenchmark: `adb shell am start -W -S -n paquete/.MainActivity` y mirar `TotalTime`.
