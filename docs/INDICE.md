# Índice del curso: compilar, versionar y distribuir una app Android con GitHub Actions

Este repo empezó siendo un contador y acabó como **Hábitos**, una app real con recordatorios, widget,
dos idiomas y releases firmadas. Cada lección añadió una pieza del proceso. Aquí está todo en orden,
con el enlace a lo que pasó de verdad en GitHub.

> Los enlaces de Actions/Releases solo los ve quien tenga acceso al repo (es privado).

Base de los enlaces: `https://github.com/aloeta-cmd/PruebasAndroid`

---

## Las lecciones

### 1. Proyecto mínimo que compila en local
Una app Kotlin + Jetpack Compose con Gradle (Kotlin DSL) y un **version catalog**
(`gradle/libs.versions.toml`, todas las versiones de librerías en un solo sitio). En la Mac se compila
con el Java que trae Android Studio. GitHub Actions no necesita nada instalado en la Mac.
- `./gradlew assembleDebug` → `app/build/outputs/apk/debug/app-debug.apk` (desde la v0.9: `assembleGithubDebug` → `apk/github/debug/`)

### 2. CI: compilar en cada push y dejar el APK descargable
`.github/workflows/ci.yml`: en cada push a `main` y en cada PR compila, pasa el **lint** y los
**tests unitarios**, y sube el APK debug como **artefacto** (un ZIP descargable desde la pestaña Actions).
Usa caché de Gradle y cancela builds viejos para ahorrar minutos.
- Primera ejecución en verde: [CI #49073311521](https://github.com/aloeta-cmd/PruebasAndroid/actions/runs/49073311521)

### 3. Versionado automático desde el tag
`versionName` = el tag sin la "v" (`v1.2.3` → `1.2.3`).
`versionCode` = major·10000 + minor·100 + patch (`1.2.3` → `10203`): siempre crece, que es lo que exige Android.
Los builds de CI se llaman `0.0.0-dev.<número de ejecución>`.

### 4. Firma de release
Se creó un **keystore** fuera del repo (`~/Keystores/PruebasAndroid/`) y se guardó en **GitHub Secrets**
(en base64, junto con sus contraseñas) con `gh secret set`. El workflow lo decodifica en un archivo
temporal, firma el APK y lo borra al terminar.
**Nunca se sube al repo**: quien lo tenga puede publicar "actualizaciones" de tu app.

### 5. Releases al subir un tag
`.github/workflows/release.yml`: al hacer `git push origin v1.2.3` compila la release firmada, verifica
la firma y publica una **GitHub Release** con el APK y notas automáticas.
- El primer intento falló (AGP 9 ya no crea `testReleaseUnitTest`): [Release fallida](https://github.com/aloeta-cmd/PruebasAndroid/actions/runs/49074873479), arreglada en [Release v0.1.0](https://github.com/aloeta-cmd/PruebasAndroid/actions/runs/49074982578)
- [Release v0.1.0](https://github.com/aloeta-cmd/PruebasAndroid/releases/tag/v0.1.0)

### 6. Romper algo a propósito y arreglarlo
Se metió un bug: el contador bajaba de cero. El CI se puso **en rojo**, señaló el test y la línea
exacta, y no se publicó nada. Tras el arreglo volvió a verde en 1 min 17 s gracias a la caché
(la primera vez sin caché fueron 4 min).
- En rojo: [CI #49076972615](https://github.com/aloeta-cmd/PruebasAndroid/actions/runs/49076972615) · En verde: [CI #49077206066](https://github.com/aloeta-cmd/PruebasAndroid/actions/runs/49077206066)

### 7. AAB para Google Play
Cada Release incluye también el `.aab` firmado, el formato que pide Google Play. Cómo se subiría a Play
está en [google-play.md](google-play.md) y resumido al final de este índice. No se subió nada.
- [Release v0.2.0](https://github.com/aloeta-cmd/PruebasAndroid/releases/tag/v0.2.0) (con la app ya convertida en "Hábitos")

### 8. Dependabot
`.github/dependabot.yml` revisa cada semana si hay versiones nuevas de las librerías de Gradle y de las
acciones de GitHub, y abre PRs agrupados (como mucho 3 a la vez).
- Primeras comprobaciones: [gradle](https://github.com/aloeta-cmd/PruebasAndroid/actions/runs/49073312236) · [github-actions](https://github.com/aloeta-cmd/PruebasAndroid/actions/runs/49073312153)

### Entre medias: la app crece
- [v0.2.0](https://github.com/aloeta-cmd/PruebasAndroid/releases/tag/v0.2.0):
  - El contador pasa a ser una app de hábitos: varios hábitos, metas, rachas.
  - Material 3 con color dinámico, modo oscuro e icono propio.
- [v0.3.0](https://github.com/aloeta-cmd/PruebasAndroid/releases/tag/v0.3.0):
  - Historial y estadísticas.
  - Widget de pantalla de inicio con Glance.
  - Lección extra sobre R8, con dos fallos que solo salían en release (ver el README).
- [v0.4.0](https://github.com/aloeta-cmd/PruebasAndroid/releases/tag/v0.4.0):
  - Recordatorios, copia de seguridad en JSON y la app en inglés y español.
  - Explicación en [recordatorios.md](recordatorios.md).

### 9. Tests de interfaz en un emulador dentro de Actions
Tests en `app/src/androidTest` que abren la app y la usan como una persona (tocar, escribir, comprobar
la pantalla). `.github/workflows/ui-tests.yml` arranca un emulador con `reactivecircus/android-emulator-runner`,
**solo en PRs y a mano**, porque un emulador gasta muchos minutos.
- Los dos primeros intentos fallaron. El emulador pedía 7,4 GB libres y no los había, y cada intento esperó 10-15 min antes de rendirse:
  [intento 1](https://github.com/aloeta-cmd/PruebasAndroid/actions/runs/49082089952) · [intento 2](https://github.com/aloeta-cmd/PruebasAndroid/actions/runs/49083502827)
- El arreglo: liberar espacio y poner un límite de 5 min al arranque. Así quedó en verde: [intento 3](https://github.com/aloeta-cmd/PruebasAndroid/actions/runs/49084420107)
- Un run típico tarda ~7 min: compilar 2,2 + crear el emulador 2,9 + los 4 tests 0,85. Con la caché del emulador guardada desde `main` bajaría a ~4 min.
  Ojo: la caché que guarda un PR no la pueden usar otros PRs, solo la de `main`.
- Lección aparte: un test fallaba "a veces" porque comprobaba la pantalla antes de que se guardara el
  dato. Se arregló **esperando** a que aparezca el texto (`waitUntil`), no con pausas fijas.
- PR: [#1](https://github.com/aloeta-cmd/PruebasAndroid/pull/1)

### 10. Arranque en frío y Baseline Profile
Un **Baseline Profile** es la lista del código que se usa al arrancar. Va dentro del APK y hace que el
teléfono compile esa parte de antemano, así la app es rápida desde el primer día.
Medido con Macrobenchmark en el emulador (mediana de 20 arranques en frío):

| Modo | Mediana |
|---|---|
| Sin perfil | 585 ms |
| Con Baseline Profile | **496 ms (−15 %)** |
| Todo compilado (el máximo) | 484 ms |

Explicación completa, incluida una primera medición que salió "al revés" por el ruido, en [arranque.md](arranque.md).
- PR: [#2](https://github.com/aloeta-cmd/PruebasAndroid/pull/2) · [Release v0.5.0](https://github.com/aloeta-cmd/PruebasAndroid/releases/tag/v0.5.0)

## Mejoras "profesional, premium y escalable"

### v0.6.0 · Escalable
La app se divide en **módulos** (`:core:model`, `:core:data`, `:core:ui`, `:feature:habitos`,
`:feature:estadisticas`, `:app`). Los datos pasan a **Room** con una migración probada desde la v0.5.
La inyección de dependencias es manual, y las sugerencias salen de un **JSON validado**.
- Cómo está organizado y cómo añadir contenido, idiomas o pantallas: [ARQUITECTURA.md](ARQUITECTURA.md)
- Qué cambió en cada versión: [CHANGELOG.md](../CHANGELOG.md)

### v0.7.0 · Premium
Identidad propia (verde bosque + coral, fuente Nunito) y **Material 3 Expressive**:
- formas que se transforman al cumplir un hábito;
- transición compartida de la tarjeta al detalle;
- vibraciones con significado;
- bienvenida de 3 páginas;
- **logros** definidos en JSON;
- widget adaptable a 2×1.

El diseño está explicado en [ARQUITECTURA.md](ARQUITECTURA.md#diseño-desde-v07).

### v0.8.0 · Lista para la tienda
La política de privacidad, la ficha completa en dos idiomas y las imágenes **generadas con un test**.
Está la lista de comprobación para Play, con lo que falta y quién lo hace (ver abajo). No se ha subido nada a Play.

### v0.9.0 · Widgets y actualizador
[Release](https://github.com/aloeta-cmd/PruebasAndroid/releases/tag/v0.9.0) · [capturas](widgets/README.md)
- **5 widgets** configurables (hábito, racha, mapa de calor, lista, progreso), probados a 2 tamaños y en modo oscuro.
- **Sabores** (*product flavors*): el mismo código produce dos apps. `github` trae el actualizador; `play` no
  (Google Play no permite que una app se instale actualizaciones por su cuenta).
- **Actualizador**: pregunta a la API pública de GitHub por la última Release, compara versiones (semver),
  descarga el APK y verifica la firma antes de instalar. Por eso es tan importante no perder la llave (lección 4):
  sin la misma firma, Android no deja actualizar.

---

### v1.0.0 · El pingüino explorador
Rediseño completo con mascota propia en 3D, paleta «Fresca» y pantallas nuevas. Lo que se aprende aquí:
- **Separar decidir de dibujar**: el ánimo del pingüino es una función pura con sus tests ([Mascota.kt](../core/model/src/main/kotlin/io/github/aloetacmd/pruebasandroid/core/model/Mascota.kt)).
- **Preparar recursos con un script** repetible, en vez de a mano: si cambian los renders, un comando los actualiza.
- **Un PR en borrador** pasa el CI igual que uno normal, pero avisa de que todavía no se debe fusionar.

Capturas en [docs/v1.0](v1.0/) · [Release v1.0.0](https://github.com/aloeta-cmd/PruebasAndroid/releases/tag/v1.0.0)

### v1.1.0 · Diseño de autor
Iconos propios, jerarquía y una historia: el día como subida a una montaña. Lo que se aprende aquí:
- **Cambiar el dibujo sin tocar los datos**: el hábito guarda su emoji y la app lo traduce a un objeto ([Objetos.kt](../core/ui/src/main/java/io/github/aloetacmd/pruebasandroid/core/ui/Objetos.kt)). Las copias antiguas siguen valiendo.
- **Variar sin azar**: la frase del pingüino sale de una cuenta con el día y el progreso ([Ruta.kt](../core/model/src/main/kotlin/io/github/aloetacmd/pruebasandroid/core/model/Ruta.kt)), así que se puede probar.
- **Provisional pero reemplazable**: se diseñó con iconos provisionales y los 3D definitivos solo sustituyeron a sus archivos.
- **Encadenar animaciones**: todas empiezan y acaban en el mismo fotograma, así que basta con esperar al final de una para poner la siguiente ([Clips.kt](../core/ui/src/main/java/io/github/aloetacmd/pruebasandroid/core/ui/Clips.kt)).
- **Lo que funciona en tu pantalla puede fallar en otra**: GitHub prueba en un móvil de 320 dp y ahí la cabecera crecía. Para repetirlo en casa: `adb shell wm size 320x640` y `adb shell wm density 160` (y `reset` al terminar).
- **Vigilar el peso**: el APK pasó de 4,3 a 6,8 MB por las animaciones.

Capturas en [docs/v1.1](v1.1/) · Conceptos en [docs/conceptos/v1.1](conceptos/v1.1/README.md)

### v1.3.0 · Precios y alertas
[Capturas](v1.3/README.md)
- **Una interfaz, varias fuentes**: la lista, las alertas y el widget no saben de dónde viene el precio. Se probaron con
  cripto, que no pide cuenta; para las acciones bastará con añadir otra fuente.
- **Una clave nunca va en el APK**: cualquiera puede abrirlo y leerla. Cada persona pega la suya y se guarda cifrada en su teléfono.
- **«No existe» no es «no responde»**: solo se dice que una moneda no existe si todos los sitios contestaron.

### v1.2.1 · BTC/USDT
[Release](https://github.com/aloeta-cmd/PruebasAndroid/releases/tag/v1.2.1) · [capturas](v1.2.1/resumen.png)
- **Un hotfix sale de `main`**, no de la rama en la que estés trabajando: así se publica el arreglo sin arrastrar lo que está a medias.
- **Elegir bien la fuente ahorra más que optimizar**: Binance resume el precio una vez por segundo y el consumo bajó de unos
  14 MB a 0,9 MB por hora de pantalla.

### v1.2.0 · BTC en vivo
Datos en tiempo real sin gastar batería de más. Lo que se aprende aquí:
- **WebSocket**: en vez de preguntar una y otra vez, se abre una conexión y el servidor avisa de cada cambio ([ConexionBtc.kt](../app/src/github/java/io/github/aloetacmd/pruebasandroid/btc/ConexionBtc.kt)).
- **Servicio en primer plano**: para trabajar con la app cerrada, Android exige una notificación visible ([ServicioBtc.kt](../app/src/github/java/io/github/aloetacmd/pruebasandroid/btc/ServicioBtc.kt)).
- **Recibir no es pintar**: llegan muchos precios por segundo, pero el widget cambia como mucho cada 3 segundos.
- **Probar la red sin red**: un servidor de mentira (MockWebServer) corta la conexión a propósito ([ConexionBtcTest.kt](../app/src/testGithub/java/io/github/aloetacmd/pruebasandroid/btc/ConexionBtcTest.kt)).
- **Medir antes de opinar**: el consumo real, en [docs/v1.2](v1.2/README.md).

## Minutos de GitHub Actions gastados

Los repos privados del plan gratis tienen **2000 min/mes**. Cifras aproximadas (cada trabajo se redondea al minuto hacia arriba):

| Bloque | Ejecuciones | Minutos |
|---|---|---|
| Lecciones 2 y 8 (primer CI + Dependabot) | 3 | 8 |
| Lecciones 3-5 (incluye la Release fallida) | 4 | 9 |
| Lecciones 6-7 (rojo a propósito y arreglo) | 2 | 4 |
| v0.2.0 (CI + Release) | 2 | 9 |
| v0.3.0 (CI + Release) | 2 | 11 |
| v0.4.0 + lección 9 (PR, 3 intentos de tests de UI, Release) | 8 | 66 |
| v0.5.0 + lección 10 (PR + Release) | 4 | ~22 |
| **Total** | **25** | **~129 de 2000** |

Lo que más gastó: los **dos intentos fallidos del emulador (27 min)**. Lección: poner siempre
`timeout` cortos, para que algo roto falle rápido en vez de esperar.

Trucos usados para ahorrar:
- Caché de Gradle.
- `concurrency` para cancelar builds viejos.
- `paths-ignore: '**.md'`: cambiar solo documentación, como este archivo, no lanza el CI.
- Los tests de UI solo en PRs que tocan código.

---

## Glosario

- **APK**: el archivo instalable de Android. Es lo que adjuntamos en las Releases para instalar desde el móvil.
- **AAB** (*Android App Bundle*): el formato que se sube a Google Play. Play genera a partir de él un
  APK a medida de cada teléfono, más pequeño. No se puede instalar directamente.
- **Gradle / AGP**: Gradle es la herramienta que compila. AGP (*Android Gradle Plugin*) le enseña a compilar apps Android.
- **Version catalog** (`libs.versions.toml`): todas las versiones de librerías y plugins en un solo archivo.
- **versionName / versionCode**: el nombre que ve la gente (`0.5.0`) y el número interno (`500`). Android
  solo acepta una actualización si el `versionCode` es **mayor** que el instalado.
- **Debug / Release**: debug es para probar (sin optimizar, firmado con una clave de desarrollo).
  Release es la versión final: optimizada y firmada con tu keystore.
- **Keystore**: el archivo con tu clave de firma. Demuestra que las actualizaciones son tuyas. **Si se
  pierde, no puedes actualizar la app nunca más** (tendrías que publicar otra app). Si te lo roban,
  otro podría suplantarte.
- **GitHub Secrets**: valores cifrados (el keystore, las contraseñas) que los workflows pueden usar sin que aparezcan en el código ni en los logs.
- **Workflow / run / artefacto**: un workflow es un `.yml` en `.github/workflows/`. Cada vez que se
  ejecuta es un run. Un artefacto es un archivo que el run deja para descargar.
- **Tag / Release**: un tag marca un commit (`v0.5.0`). Una Release es la página de GitHub con las notas y los archivos de esa versión.
- **Lint**: revisión automática del código en busca de errores típicos (traducciones que faltan, accesibilidad, APIs viejas...).
- **Test unitario / test instrumentado**: el unitario prueba lógica pura en la Mac (rápido). El
  instrumentado corre en un emulador o teléfono y usa la app de verdad.
- **Emulador / AVD**: un teléfono Android simulado. Un AVD es la configuración de uno.
- **R8**: optimizador de la build release. Quita el código que no se usa y acorta los nombres (el APK
  bajó de 9,6 a ~2,5 MB). Puede romper lo que se usa "por reflexión", por eso hay que probar el APK release.
- **Reglas ProGuard** (`proguard-rules.pro`): instrucciones para que R8 no borre algo que sí se usa.
- **Jetpack Compose**: la forma moderna de hacer pantallas en Android, con funciones Kotlin.
- **Material 3 / color dinámico**: el sistema de diseño de Google. En Android 12+ toma los colores del fondo de pantalla.
- **DataStore**: donde la app guarda sus datos en el teléfono.
- **Glance**: "Compose para widgets". Con él está hecho el widget de la pantalla de inicio.
- **AlarmManager / WorkManager**: AlarmManager programa algo "a tal hora" (los recordatorios).
  WorkManager programa trabajo "cuando se pueda", aunque sea más tarde (sincronizar, subir datos).
- **POST_NOTIFICATIONS**: el permiso para mostrar notificaciones. Desde Android 13 hay que pedirlo al usuario.
- **SAF** (*Storage Access Framework*): el selector de archivos del sistema. La app solo obtiene acceso
  al archivo que eliges, sin pedir permisos de almacenamiento.
- **Recursos de strings / plurals**: los textos de la app en archivos XML por idioma (`values`,
  `values-es`). Los plurals eligen "1 día" o "3 días".
- **Baseline Profile**: la lista del código que se usa al arrancar. Hace que se compile de antemano y la app arranque más rápido desde el primer día.
- **Macrobenchmark**: la herramienta que mide el rendimiento real de la app (arranque, scroll...) desde fuera.
- **Arranque en frío**: abrir la app cuando no estaba en memoria. Es el más lento.
- **Dependabot**: el bot de GitHub que abre PRs para actualizar dependencias.
- **PR** (*Pull Request*): proponer cambios desde una rama para revisarlos (y que pasen los tests) antes de unirlos a `main`.

---

## Lista de comprobación para Google Play (v0.8.0)

Todo lo que se puede preparar **sin** subir nada está hecho. Lo que queda requiere tu cuenta o tu decisión.
El detalle está en [google-play.md](google-play.md), y los textos e imágenes en [tienda/FICHA.md](tienda/FICHA.md).

**La app**
- ✅ Se compila como **AAB** firmado en cada Release (`release.yml`).
- ✅ `targetSdk 37`, por encima del mínimo que exige Play.
- ✅ `versionCode` siempre creciente (major·10000 + minor·100 + patch).
- ✅ Páginas de **16 KB**: las 2 librerías nativas (de AndroidX) están alineadas a 16384, comprobado en el AAB de la v0.7.0.
- ✅ Sin permisos sensibles: ni alarmas exactas, ni ubicación, ni Internet.
- ✅ Accesibilidad: descripciones para TalkBack, textos en `sp` y contraste de la paleta propia.
- ✅ Inglés y español, con selector de idioma por app.

**La ficha**
- ✅ Nombre, descripción breve (≤ 80) y completa, en es/en → [FICHA.md](tienda/FICHA.md).
- ✅ Imagen destacada 1024×500 y 5 capturas 1080×1920 por idioma → [tienda/](tienda/), generadas con un test.
- ✅ Respuestas del formulario **Seguridad de los datos** (no se recoge nada) y de la clasificación de contenido (PEGI 3).
- ✅ **Política de privacidad** escrita → [PRIVACIDAD.md](PRIVACIDAD.md).

**Lo que falta (solo tú puedes hacerlo)**
- ⬜ **Cuenta de desarrollador** de Play Console: 25 USD una vez, y verificación de identidad.
- ⬜ **URL pública de la política de privacidad.** Este repo es privado, así que su enlace no sirve. Opciones gratis:
  - un *gist* público con el texto;
  - GitHub Pages en un repo público aparte;
  - Google Sites.
- ⬜ **Correo de contacto** público para la ficha.
- ⬜ **Prueba cerrada**: las cuentas personales nuevas necesitan **12 testers durante 14 días** antes de producción.
- ⬜ (Opcional) **Subida automática** desde Actions con una *service account*, como explica [google-play.md](google-play.md).
- ⬜ **Respaldar el keystore** (abajo). Con Play App Signing deja de ser irrecuperable, pero hasta entonces lo es.

---

## ⚠️ Lo más importante: respalda el keystore

Copia la carpeta **`~/Keystores/PruebasAndroid/`** (el `.jks` y `password.txt`) a un sitio seguro y fuera de
este ordenador: un gestor de contraseñas, un disco externo o una nube cifrada.
Si se pierde, ninguna versión futura podrá instalarse encima de las que ya tengas instaladas.
