# Cambios

Formato basado en [Keep a Changelog](https://keepachangelog.com/es-ES/1.1.0/). Las versiones siguen
[SemVer](https://semver.org/lang/es/): `MAYOR.MENOR.PARCHE`. El `versionCode` es `MAYOR·10000 + MENOR·100 + PARCHE`.

## [1.3.0] - sin publicar · Precios y alertas
Solo en la versión de GitHub; la de Google Play sigue sin acceso a Internet.
### Añadido
- **Precios y alertas**: tu lista de criptomonedas en USDT (o en dólares, si escribes `ETH/USD`), sin cuenta ni clave.
  Los precios vienen de Binance, Coinbase o Kraken. Cada moneda sale una vez: si la añades en el otro par, cambia sin perder sus alertas.
- **Dos alertas por moneda**: al llegar a un precio y al subir o bajar un porcentaje en 24 horas. Se revisan cada
  15 minutos aproximadamente; Android puede retrasarlas.
- **Widget «Mis precios»** con las primeras monedas de tu lista.
- Pantalla **Bolsa** para dejar guardada una clave gratuita de Finnhub o DataBursatil, cifrada en el teléfono. Los precios de acciones
  todavía no están: llegarán en otra versión.

## [1.2.1] - 2026-12-15 · BTC/USDT e icono nuevo
### Cambiado
- **BTC en vivo muestra BTC/USDT** por defecto, con dos decimales. En su pantalla puedes cambiar a BTC/USD; cada par
  conserva su alerta y su gráfica. El precio en USDT viene de Binance y, si falla o no da servicio en tu país, de Coinbase o Kraken.
- Con BTC/USDT gasta bastantes menos datos: Binance resume el precio una vez por segundo en vez de enviar cada operación.
- **Icono nuevo**: el pingüino con su bandera sobre fondo lima, también para los iconos temáticos.
### Corregido
- Las alertas de BTC sin widget y con el modo en vivo apagado no se revisaban nunca.
- Si durante 30 segundos nadie compraba, el widget podía decir «Sin conexión» sin ser cierto.

## [1.2.0] - sin publicar · BTC en vivo
Solo en la versión de GitHub; la de Google Play sigue sin acceso a Internet.
### Añadido
- **Widget «BTC en vivo»** (4×2 y 2×1): precio, cambio en 24 h, línea del día y si está en vivo o sin conexión.
  Con la pantalla encendida se actualiza cada pocos segundos; apagada o con ahorro de batería, se desconecta.
- Notificación fija y silenciosa con el precio, y botón para detenerlo. También se enciende y apaga desde el widget.
- Pantalla con el gráfico de 24 horas (arrastra el dedo para ver cada momento) y una **alerta** al cruzar un precio.
### Corregido
- Widgets y notificaciones salían en el idioma del teléfono si se elegía otro solo para la app (Android 13+).
- Vistas previas de los widgets: si Android corta por su límite, la próxima vez se sigue donde quedó.

## [1.1.0] - sin publicar · Diseño de autor
El día se cuenta como una subida: cada hábito es una parada y completarlos todos es llegar a la cumbre.
### Añadido
- **Set propio de 34 objetos en 3D** en lugar de emojis: hábitos, racha, insignias y widgets.
- **El pingüino está vivo**: entra de un salto al abrir la app, respira y parpadea, se anima con cada hábito marcado,
  celebra el día completo, se preocupa, duerme… (10 animaciones; antes solo se movía al saludar y celebrar). Con las
  animaciones del sistema quitadas, o en Android 8, se ve quieto. En los widgets siempre son poses fijas.
- **Siguiente parada**: el hábito que toca ahora, en grande. Desde las 17:00 pasa delante la racha en peligro más larga.
- **Mini-ruta** en la cabecera: el pingüino avanza una parada con cada hábito hecho, hasta la bandera.
- El pingüino tiene **voz propia**: 11 situaciones según la hora y el progreso, con tres frases cada una.
- Logros: **el perfil de tu semana**, una gráfica de montañas (con nieve los días completos).
- Prueba de la cabecera en sus estados difíciles (racha en peligro, nombre largo, letra grande), con captura de cada uno.
- Al cumplir un hábito, su objeto cae como un sello, con rebote y vibración.
### Cambiado
- Hoy: cabecera con la cifra del día y tres tamaños de ficha (la que toca, las pendientes y «Ya recorrido»).
- Títulos y cifras en Fredoka (OFL); Nunito queda para leer.
- Barra inferior con iconos de línea que se rellenan al elegirlos, y con su nombre.
- Sin hábitos, la pantalla es el «campamento base» con ejemplos para empezar.
- Las notificaciones muestran el nombre del hábito sin emoji.
- El APK pasa de 4,3 a 6,8 MB, casi todo por las animaciones.
### Corregido
- En móviles estrechos, la cabecera de Hoy crecía según lo que dijera el pingüino.
- Las vistas previas del selector de widgets (Android 15+) salían con un tamaño equivocado y textos cortados.

Las copias de seguridad no cambian: cada hábito sigue guardando su emoji, y uno que no esté en el set se ve tal cual.

## [1.0.0] - 2026-12-14 · El pingüino explorador
La app estrena compañero, colores y pantallas.
### Añadido
- **Pingüino explorador**, modelado en 3D, que reacciona a tu día: saluda, se anima al marcar, celebra el día completo,
  se preocupa desde las 17:00 si una racha peligra, se pone triste si se rompió y duerme si llevas 4 días o más sin
  marcar nada. Saludar y celebrar están animados (quieto si quitaste las animaciones en Android).
- El pingüino vive también en los widgets de **racha** (abraza la llama) y de **progreso** (dentro del anillo).
- Icono nuevo con el pingüino, y versión monocroma para los iconos temáticos de Android 13.
- Barra inferior: Hoy, crear y Logros.
- Detalle: **calendario del mes** con las rachas unidas en bandas; se toca un día para corregirlo.
### Cambiado
- Paleta «Fresca»: blanco, cielo, aguamarina y un pastel por hábito. De noche, azul marino.
- **Hoy** más simple: mensaje del día, una barra y tarjetas grandes con volumen. Los últimos 7 días pasan al detalle.
- En un hábito con contador, mantener pulsado el botón resta uno (antes había un botón «−»).
- **Logros**: la racha en grande y las insignias con su avance.
- Los hábitos conservan su color elegido, pero en el tono nuevo.

## [0.9.0] - 2026-12-14 · Widgets y actualizador
Cinco widgets para la pantalla de inicio y una app que se actualiza sola desde GitHub.
### Añadido
- **Catálogo de 5 widgets** (Glance), cada uno con su configuración al añadirlo (qué hábito y qué color) y
  editable después desde el menú del widget («Ajustes»):
  - **Hábito** (1×1 y 2×1): anillo de progreso con el emoji; tocarlo suma 1. En 2×1 añade nombre y cuenta.
  - **Racha** (2×2 y 4×2): 🔥, el número grande, el récord y los últimos 7 días con su inicial.
  - **Mapa de calor** (4×2 y 3×2): las últimas semanas estilo GitHub; caben más semanas cuanto más ancho.
  - **Lista de hoy** (3×3 y 2×2): marca tus hábitos sin abrir la app.
  - **Progreso del día** (2×2 y 4×2): anillo «4/6» y, si hay sitio, los emojis de lo que falta. 🎉 al completarlo.
- Las vistas previas del selector de widgets son reales: en Android 15+ las genera la propia app con datos de
  ejemplo; en versiones anteriores son capturas (`res/drawable-nodpi/vista_widget_*.png`).
- **Actualizador** (solo en la versión de GitHub): al abrir, como mucho cada 12 h, consulta la última Release.
  Si hay una nueva, muestra sus notas con «Actualizar» y «Más tarde» (que omite esa versión). Descarga el APK con
  progreso, **comprueba que lo firmó la misma llave** y abre el instalador del sistema (pide el permiso de
  «instalar apps desconocidas» la primera vez). En ⋮ › Ajustes y acerca de: interruptor y «Buscar actualizaciones».
  Sin conexión no molesta.
- **Dos sabores** de la app: `github` (con actualizador y permiso de internet) y `play` (sin ninguno de los dos).
- README: cómo seguir la app con **Obtainium**.
### Cambiado
- Marcar un hábito, desde la app o desde cualquier widget, redibuja **todos** los widgets.
- Los dibujos de los widgets (anillos y mapa) se pintan como máscara blanca y se tiñen con un color día/noche:
  así cambian solos al pasar a **modo oscuro**, sin redibujar.
- Las tareas de Gradle llevan el sabor: `assembleGithubDebug`, `lintGithubDebug`, `bundlePlayRelease`...
  Los workflows están actualizados (la Release adjunta el APK `github` y el AAB `play`).
### Arreglado (encontrado al probar en el emulador)
- La racha solo mostraba 5 de los 7 puntos: en Glance una `Row` admite como máximo **10 hijos** (7 puntos + 6 separadores = 13).
- El anillo del widget 1×1 se quedaba pequeño: faltaba un tamaño intermedio (72 dp) en `SizeMode.Responsive`.
- El mapa de calor no llenaba el widget: ahora la imagen se ajusta al hueco real (`ContentScale.Fit`).
### Tests
- 11 tests de versiones (semver, lectura de la Release, cuándo comprobar) y 8 de los cálculos de los widgets en `:core:model`.
- 7 tests del actualizador contra un servidor falso (**MockWebServer**): cabeceras sin token, descarga con progreso,
  404, 403, conexión cortada a mitad... Ninguno publica Releases de verdad.
- 3 tests de la configuración de los widgets.
- Probado a mano en el emulador: cada widget a 2 tamaños, en claro y oscuro, y la actualización completa
  0.7.9 → 0.8.0 con la Release real. Capturas en [docs/widgets](docs/widgets/).

## [0.8.0] - 2026-12-13 · Lista para la tienda
Nada cambia en la app: esta versión prepara todo lo necesario para publicarla en Google Play (sin subirla).
### Añadido
- `docs/PRIVACIDAD.md`: política de privacidad en español e inglés. La app no recoge datos y no tiene permiso de Internet.
- `docs/tienda/FICHA.md`: nombre, descripciones (es/en), respuestas de "Seguridad de los datos" y de la clasificación de contenido.
- `docs/tienda/*.png`: imagen destacada 1024×500 y 5 capturas 1080×1920 con titular por idioma.
  Las genera el test `RecursosTienda`, que solo se ejecuta a mano, con datos de ejemplo y la barra de estado en modo demo.
- Lista de comprobación para Play en `docs/INDICE.md` (incluye la verificación de páginas de 16 KB).

## [0.7.0] - 2026-12-13 · Premium
Una identidad propia y una app que se siente viva.
### Añadido
- **Bienvenida** de 3 páginas la primera vez: la forma de fondo se transforma al deslizar (galleta → sol → flor).
- **Logros**: 12 logros (rachas, días perfectos, totales...) en una pantalla nueva. Al desbloquear uno sale un
  aviso con "Ver". Se definen en `feature/logros/src/main/assets/catalogo/logros.json`, validado con tests.
- Módulos `:feature:logros` y `:feature:bienvenida`.
- **Vibraciones con significado**: toque suave en cada +1, firme al cumplir la meta, distinto al desmarcar.
- Widget **adaptable**: a 2×1 muestra un contador grande; a partir de 3×2, la lista con barras de progreso.
### Cambiado
- **Identidad propia** en lugar de los colores del fondo de pantalla: verde bosque y coral, fondos cálidos,
  fuente **Nunito** incluida en la app y esquinas más generosas. El widget usa los mismos colores.
- **Material 3 Expressive**: movimiento con muelles, barras de progreso onduladas e indicador de carga que cambia de forma.
- **Icono de hábito**: el emoji va dentro de una forma expresiva que se transforma en un sol y da un salto al cumplirlo.
- **Transición compartida**: el icono y el nombre "vuelan" de la tarjeta a la cabecera del detalle.
- La tarjeta se tiñe del color del hábito al cumplirlo. Con todo hecho, el resumen pasa a coral con un 🎉 animado.
- La carga muestra un indicador solo si tarda más de 0,4 s, para evitar parpadeos.
- Baseline Profile regenerado: ahora incluye la bienvenida y las formas nuevas.
### Tests
- 56 tests unitarios: 6 nuevos de logros y 2 de preferencias.
- 6 tests de interfaz: 2 nuevos, de la bienvenida y de los logros. Si un test falla, deja en el log lo que había en pantalla.

## [0.6.0] - 2026-12-13 · Escalable
Por dentro cambia casi todo; por fuera, nada. Al actualizar, tus hábitos se conservan.
### Cambiado
- El proyecto se divide en módulos: `:core:model`, `:core:data`, `:core:ui`, `:feature:habitos`,
  `:feature:estadisticas` y `:app`. Ver [docs/ARQUITECTURA.md](docs/ARQUITECTURA.md).
- Los datos pasan de un JSON en DataStore a una base de datos **Room** (tablas `habitos` y `registros`).
  Un "+1" ya no reescribe todo el historial.
- Inyección de dependencias manual (`Contenedor`): el ViewModel, el widget y los recordatorios reciben el repositorio.
- Las sugerencias de la lista vacía salen de `assets/catalogo/sugerencias.json`, validado contra un esquema
  y cargado solo cuando hace falta. Hay 3 sugerencias nuevas.
### Añadido
- Migración automática y probada de los datos de la v0.5 a Room.
- 12 tests del repositorio y de la migración (Robolectric + Room en memoria) y 4 del catálogo. Hay 48 tests unitarios en total.
- Este archivo y `docs/ARQUITECTURA.md`.

## [0.5.0] - 2026-12-13 · Arranque
### Añadido
- Baseline Profile: el arranque en frío baja de 585 a 496 ms (−15 %). Ver [docs/arranque.md](docs/arranque.md).
- Módulo `:baselineprofile` con el generador y el benchmark.

## [0.4.0] - 2026-12-13 · Recordatorios
### Añadido
- Recordatorio diario por hábito, con un botón "+1" en la notificación. Se reprograma al reiniciar el móvil.
- Copia de seguridad: exportar e importar los hábitos como JSON.
- La app en inglés y español, con selector de idioma por app (Android 13+).
- Tests de interfaz en un emulador dentro de GitHub Actions (solo en PRs).

## [0.3.0] - 2026-12-13 · Estadísticas
### Añadido
- Pantalla de detalle: racha, mejor racha, constancia e historial de 16 semanas, con la opción de corregir días pasados.
- Widget de pantalla de inicio (Glance).
### Corregido
- Dos fallos que solo aparecían en la versión release por culpa de R8 (el widget y WorkManager).

## [0.2.0] - 2026-12-13 · Hábitos
### Cambiado
- El contador pasa a ser una app de hábitos: varios hábitos con emoji, color, meta diaria y rachas.
- Material 3 con color dinámico, modo oscuro e icono propio.

## [0.1.0] - 2026-12-13 · Primera versión
### Añadido
- Un contador con Compose que muestra su versión (versionName, versionCode y commit).
- CI en cada push, APK firmado y Release automática al subir un tag.

[0.8.0]: https://github.com/aloeta-cmd/PruebasAndroid/compare/v0.7.0...v0.8.0
[0.7.0]: https://github.com/aloeta-cmd/PruebasAndroid/compare/v0.6.0...v0.7.0
[0.6.0]: https://github.com/aloeta-cmd/PruebasAndroid/compare/v0.5.0...v0.6.0
[0.5.0]: https://github.com/aloeta-cmd/PruebasAndroid/compare/v0.4.0...v0.5.0
[0.4.0]: https://github.com/aloeta-cmd/PruebasAndroid/compare/v0.3.0...v0.4.0
[0.3.0]: https://github.com/aloeta-cmd/PruebasAndroid/compare/v0.2.0...v0.3.0
[0.2.0]: https://github.com/aloeta-cmd/PruebasAndroid/compare/v0.1.0...v0.2.0
[0.1.0]: https://github.com/aloeta-cmd/PruebasAndroid/releases/tag/v0.1.0
