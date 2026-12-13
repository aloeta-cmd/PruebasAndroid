# PruebasAndroid

**Hábitos**: app Android para llevar la cuenta de tus hábitos diarios. Es también un proyecto para aprender a compilar, versionar y distribuir apps con GitHub Actions.

📚 **[Índice del curso](docs/INDICE.md)**: las 10 lecciones explicadas, enlaces a cada ejecución y Release, glosario, minutos gastados y cómo publicar en Google Play.

- Varios hábitos, cada uno con su meta diaria (p. ej. 💧 8 vasos de agua, 📚 leer 1 vez).
- Racha 🔥 de días seguidos y los últimos 7 días de un vistazo.
- Pantalla de detalle con estadísticas e historial de 16 semanas. Tocando un día se puede corregir.
- Widget de pantalla de inicio (Glance) para marcar hábitos sin abrir la app.
- Recordatorio diario por hábito, a la hora que elijas, con botón "Hecho" en la notificación.
- Exportar e importar una copia de seguridad en JSON (menú ⋮).
- En español e inglés, según el idioma del teléfono (o el elegido para la app en Ajustes, Android 13+).
- Material 3 con color dinámico (Android 12+), modo oscuro e icono adaptativo.
- Datos guardados en el teléfono (DataStore). No usa internet. Solo pide permiso de notificaciones,
  y únicamente al activar un recordatorio.

Cómo funcionan los recordatorios (AlarmManager vs WorkManager), las copias y los idiomas: [docs/recordatorios.md](docs/recordatorios.md).

Hecha con Kotlin, Jetpack Compose y Gradle (Kotlin DSL + version catalog). Desde la v0.6 está dividida en módulos (`core/*`, `feature/*`, `app`) con Room: ver [docs/ARQUITECTURA.md](docs/ARQUITECTURA.md) y el [CHANGELOG](CHANGELOG.md). Para Google Play: [ficha e imágenes](docs/tienda/FICHA.md) y [política de privacidad](docs/PRIVACIDAD.md).

**Descargar:** última versión en [Releases](../../releases/latest).

## Compilar en local (Mac)

No hace falta instalar Java: se usa el que trae Android Studio.

```sh
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
./gradlew assembleDebug       # APK en app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest   # tests unitarios
./gradlew lintDebug           # informe en app/build/reports/lint-results-debug.html
```

`local.properties` (no se sube al repo) indica dónde está el SDK: `sdk.dir=/Users/<tú>/Library/Android/sdk`.
Android Studio lo crea solo al abrir el proyecto.

## Versiones y releases

- El CI (`.github/workflows/ci.yml`) compila cada push a `main` y cada PR. Deja el APK debug como artefacto en la pestaña **Actions**.
- Para publicar una versión: `git tag v1.2.3 && git push origin v1.2.3`. El workflow `release.yml` compila el APK firmado y crea la **Release** con el APK adjunto.
- Los **tests de interfaz** (`app/src/androidTest`) corren en un emulador dentro de Actions con `ui-tests.yml`,
  solo en Pull Requests y a mano (un emulador gasta muchos minutos). En local: `./gradlew connectedDebugAndroidTest`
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
