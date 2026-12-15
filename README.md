# PruebasAndroid

**Hábitos**: app Android para llevar la cuenta de tus hábitos diarios. Es también un proyecto para aprender a compilar, versionar y distribuir apps con GitHub Actions.

📚 **[Índice del curso](docs/INDICE.md)**: las 10 lecciones explicadas, enlaces a cada ejecución y Release, glosario, minutos gastados y cómo publicar en Google Play.

- 🐧 Un **pingüino explorador** te acompaña: saluda, se anima, celebra… y se preocupa si una racha peligra.
  ![Hoy, detalle, logros y widgets](docs/v1.1/resumen.png)
- Varios hábitos, cada uno con su meta diaria (p. ej. 💧 8 vasos de agua, 📚 leer 1 vez).
- Racha 🔥 de días seguidos, récord y 12 insignias.
- Pantalla de detalle con estadísticas e calendario del mes y mapa de 20 semanas. Tocando un día se puede corregir.
- Cinco widgets (Glance): un hábito con su anillo (1×1/2×1), racha 🔥 (2×2), mapa de calor estilo GitHub (4×2),
  lista de hoy (3×3) y progreso del día (2×2). Al añadirlos eliges hábito y color; capturas en [docs/widgets](docs/widgets/).
- Widget **BTC en vivo** (versión de GitHub, 4×2 y 2×1): precio de BTC/USDT (o BTC/USD) cada pocos segundos con la pantalla encendida,
  gráfico de 24 h y alerta de precio. Capturas y consumo en [docs/v1.2](docs/v1.2/README.md).
- **Precios y alertas** (versión de GitHub): tu lista de criptomonedas con alertas por precio o porcentaje y widget. Capturas en [docs/v1.3](docs/v1.3/README.md).
- Recordatorio diario por hábito, a la hora que elijas, con botón "Hecho" en la notificación.
- Exportar e importar una copia de seguridad en JSON (menú ⚙).
- En español e inglés, según el idioma del teléfono (o el elegido para la app en Ajustes, Android 13+).
- Material 3 con identidad propia, modo oscuro e icono adaptativo.
- Datos guardados en el teléfono (Room). Solo pide permiso de notificaciones, y únicamente al activar un recordatorio o «BTC en vivo».
- **Se actualiza sola** (versión de GitHub): al abrir, como mucho cada 12 h, pregunta a GitHub si hay una Release nueva,
  muestra las novedades y, si aceptas, descarga el APK, comprueba que está firmado con la misma llave y abre el instalador.
  Se desactiva en ⚙ › Ajustes y acerca de. Solo esto, «BTC en vivo» y «Precios y alertas» usan internet; la versión de Google Play no trae ninguno de los tres.

Cómo funcionan los recordatorios (AlarmManager vs WorkManager), las copias y los idiomas: [docs/recordatorios.md](docs/recordatorios.md).

Hecha con Kotlin, Jetpack Compose y Gradle (Kotlin DSL + version catalog). Desde la v0.6 está dividida en módulos (`core/*`, `feature/*`, `app`) con Room: ver [docs/ARQUITECTURA.md](docs/ARQUITECTURA.md) y el [CHANGELOG](CHANGELOG.md). Para Google Play: [ficha e imágenes](docs/tienda/FICHA.md) y [política de privacidad](docs/PRIVACIDAD.md).

**Descargar:** última versión en [Releases](../../releases/latest).

**Con Obtainium** (app libre que instala y actualiza apps directamente desde GitHub): añade la URL
`https://github.com/aloeta-cmd/PruebasAndroid` y te avisará de cada Release nueva. Es una alternativa al actualizador
integrado; puedes desactivar este en ⚙ › Ajustes y acerca de para no recibir dos avisos.

## Compilar en local (Mac)

No hace falta instalar Java: se usa el que trae Android Studio.

```sh
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
./gradlew assembleGithubDebug                     # APK en app/build/outputs/apk/github/debug/
./gradlew testDebugUnitTest testGithubDebugUnitTest :core:model:test   # tests unitarios
./gradlew lintGithubDebug                         # informe en app/build/reports/lint-results-githubDebug.html
```

Desde la v0.9 la app tiene dos **sabores** (*product flavors*): `github` (la de las Releases, con actualizador) y
`play` (la de Google Play, sin actualizador ni permisos de internet o instalación). Por eso las tareas llevan el nombre
del sabor. El APK de cada Release es el sabor `github` y el AAB es el sabor `play`.

`local.properties` (no se sube al repo) indica dónde está el SDK: `sdk.dir=/Users/<tú>/Library/Android/sdk`.
Android Studio lo crea solo al abrir el proyecto.

## Versiones y releases

- El CI (`.github/workflows/ci.yml`) compila cada push a `main` y cada PR. Deja el APK debug como artefacto en la pestaña **Actions**.
- Para publicar una versión: `git tag v1.2.3 && git push origin v1.2.3`. El workflow `release.yml` compila el APK firmado y crea la **Release** con el APK adjunto.
- Los **tests de interfaz** (`app/src/androidTest`) corren en un emulador dentro de Actions con `ui-tests.yml`,
  solo en Pull Requests y a mano (un emulador gasta muchos minutos). En local: `./gradlew connectedGithubDebugAndroidTest`
  con un emulador abierto.
- **Arranque rápido** (lección 10): la app lleva un *Baseline Profile* generado con el módulo `:baselineprofile`.
  Explicación y mediciones en [docs/arranque.md](docs/arranque.md).
- `versionName` = el tag sin la "v"; `versionCode` = major·10000 + minor·100 + patch.

## Build release y R8

El release usa **R8** (`isMinifyEnabled`), que deja el APK en ~2 MB. R8 borra lo que no ve usado, y eso puede romper
código que se llama por reflexión. Por eso hay que **probar el APK release, no solo el debug**. Con esta app pasó dos veces:

- Glance traía WorkManager 2.7.1, que en release cerraba la app al abrirla. Se fuerza una versión actual en `libs.versions.toml`.
- El botón del widget no hacía nada: R8 borraba el constructor de `SumarDesdeWidget`. Se conserva con `app/proguard-rules.pro`.

## Firma

El keystore de release **no está en el repo**. Vive en `~/Keystores/PruebasAndroid/` (en la Mac del autor) y en los GitHub Secrets
`KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`. Hay que respaldarlo: si se pierde, ya no se pueden publicar actualizaciones de la app.
