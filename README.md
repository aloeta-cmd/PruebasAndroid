# PruebasAndroid

App de contador (Kotlin + Jetpack Compose) para aprender a compilar, versionar y distribuir apps Android con GitHub Actions.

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
