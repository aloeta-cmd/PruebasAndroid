# PruebasAndroid

Proyecto de **aprendizaje**: ver cómo se compilan, versionan y distribuyen apps Android con **GitHub Actions**. Lo importante es que el usuario **entienda el proceso**, paso a paso, en español sencillo.

## La app
Una app Android sencilla pero real (Kotlin + Jetpack Compose, Gradle con Kotlin DSL y version catalog), con una pantalla que muestre su versión (versionName, versionCode, commit). Puede ser algo útil y pequeño (por ejemplo, un contador o lista de notas).

## Lecciones
1. Proyecto Android mínimo que compila en local (si falta JDK/SDK, explicar opciones; los builds de CI no los necesitan en la Mac).
2. Workflow de CI: en cada push/PR → compilar, lint y tests unitarios; APK debug subido como **artefacto** descargable desde la pestaña Actions.
3. Versionado: versionName desde el tag (`v1.2.3`) y versionCode automático (por ejemplo, número de ejecución o derivado del tag).
4. Firma de release: crear keystore **fuera del repo**, guardarlo en **GitHub Secrets** (base64 + contraseñas) con `gh secret set`; el workflow firma el APK/AAB. Explicar por qué nunca se sube el keystore y que el usuario debe respaldarlo (perderlo = no poder actualizar la app).
5. Releases: al crear un tag `v*` → compilar release firmada y publicar **GitHub Release** con el APK adjunto y notas automáticas; instalarla en el celular desde el enlace.
6. Fallo a propósito (test roto), ver el error y arreglarlo; caché de Gradle para acelerar.
7. Opcional: AAB para Google Play y explicación de cómo se subiría a Play Console (track interno) con una acción o fastlane, sin hacerlo de verdad sin permiso.
8. Opcional: Dependabot para actualizar dependencias.

## Reglas
- Repo **público** `aloeta-cmd/PruebasAndroid` (era privado; el usuario lo hizo público el 14-dic para descargar el APK sin iniciar sesión). Escaneo de secretos con push protection activo: nunca subir llaves ni contraseñas. No tocar otros repos.
- `gh` en /opt/homebrew/bin con la cuenta aloeta-cmd. Si una acción necesita el scope `workflow` del token y falla, avisar (el push por SSH sí funciona).
- Al ser público, los minutos de Actions son ilimitados; aun así, usar caché y no lanzar builds innecesarios.
- Nada de secretos en el repo. No esquivar bloqueos de permisos: detenerse y avisar.
- El usuario habla español.

## Coordinación
La sesión "Principal" (en ~/Documents) coordina. Al terminar cada lección, mandar a "Principal" un resumen corto en español con enlaces.
