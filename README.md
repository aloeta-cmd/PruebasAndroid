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

## Versiones y releases

- El CI (`.github/workflows/ci.yml`) compila cada push a `main` y cada PR. Deja el APK debug como artefacto en la pestaña **Actions**.
- Para publicar una versión: `git tag v1.2.3 && git push origin v1.2.3`. El workflow `release.yml` compila el APK firmado y crea la **Release** con el APK adjunto.
- `versionName` = el tag sin la "v"; `versionCode` = major·10000 + minor·100 + patch.

## Firma

El keystore de release **no está en el repo**. Vive en `~/Keystores/PruebasAndroid/` (en la Mac del autor) y en los GitHub Secrets
`KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`. Hay que respaldarlo: si se pierde, ya no se pueden publicar actualizaciones de la app.
