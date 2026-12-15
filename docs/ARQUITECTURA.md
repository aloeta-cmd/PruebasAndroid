# Arquitectura de Hábitos (desde v0.6.0)

## El mapa

```
                    ┌─────────────────────────────────────────────┐
                    │                    :app                     │  MainActivity, navegación, widgets,
                    │        (lo junta todo y lo arranca)         │  recordatorios, Contenedor (DI)
                    └──┬──────────┬─────────────┬──────────┬──────┘
                       │          │             │          │
        ┌──────────────▼──┐ ┌─────▼──────────┐ ┌▼────────┐ ┌▼────────────┐
        │:feature:habitos │ │:feature:       │ │:feature:│ │:feature:    │   Pantallas. Una feature
        │lista, editor, VM│ │ estadisticas   │ │ logros  │ │ bienvenida  │   NUNCA depende de otra.
        └──┬───────┬──────┘ └─────┬──────────┘ └┬────────┘ └┬────────────┘
           │       │              │             │           │
    ┌──────▼─────┐ │   ┌──────────▼─────────────▼───────────▼┐
    │ :core:data │ └──►│              :core:ui               │   Tema, tipografía, formas,
    │ Room, repo,│     │ tema, IconoHabito, movimiento, textos│  vibraciones, textos (en + es)
    │ ajustes    │     └─────────────────────────────────────┘
    └──────┬─────┘
           │
    ┌──────▼───────────────────────────────────────┐
    │ :core:model  (Kotlin puro, sin Android)       │  Habito, rachas, calendario, copias,
    │ reglas + validación de contenido              │  catálogos de sugerencias y de logros
    └───────────────────────────────────────────────┘
```

**La regla de oro:** las flechas solo van hacia abajo. `:core:model` no sabe que existe Android.
`:core:data` no sabe que existen pantallas, widgets ni notificaciones. Las features no se conocen
entre sí. Solo `:app` lo ve todo y lo conecta.

| Módulo | Qué hay | Tests |
|---|---|---|
| `:core:model` | `Habito` (sumar, rachas, constancia), `Calendario`, `Avisos` (cuándo suena un recordatorio), `Copias` (formato de la copia de seguridad), `Catalogos` y `Logros` (lectura y validación del contenido JSON) | JUnit en la JVM, en segundos |
| `:core:data` | Base de datos **Room** (tablas `habitos` y `registros`), `RepositorioHabitos` (interfaz) y `RepositorioRoom`, migración desde DataStore, `Preferencias` (bienvenida vista, logros anunciados) | Robolectric + Room en memoria, sin emulador |
| `:core:ui` | `TemaHabitos` (colores, Nunito, formas, movimiento), `IconoHabito`, transiciones compartidas, `Vibraciones`, estados de carga, **todos los textos** (`values/` en inglés, `values-es/`) | Lint |
| `:feature:habitos` | Lista, tarjeta, editor, `HabitosViewModel`, contenido en `assets/catalogo/` | Tests de UI (en `:app`) |
| `:feature:estadisticas` | Pantalla de detalle: estadísticas, historial de 16 semanas, corregir días. **Sin estado**: recibe el hábito y devuelve eventos | Tests de UI |
| `:feature:logros` | Pantalla de logros y lectura de `assets/catalogo/logros.json`. Recibe los logros ya evaluados | Tests de UI |
| `:feature:bienvenida` | Las 3 páginas de la primera vez. Solo devuelve "terminado" | Tests de UI |
| `:app` | `MainActivity`, navegación (`navegacion/AppHabitos.kt`), widget Glance, alarmas y notificaciones, `Contenedor` | Tests de UI (`androidTest`) |
| `:baselineprofile` | Generador del Baseline Profile y benchmark de arranque | Macrobenchmark |

### ¿Por qué tantos módulos para una app pequeña?

- **Compilación más rápida**: si solo cambias la pantalla de estadísticas, Gradle no recompila la
  base de datos. Con la caché de CI, los módulos que no cambian ni se tocan.
- **Fronteras que el compilador vigila**: una pantalla no puede usar Room "sin querer", porque
  `:feature:estadisticas` ni siquiera tiene Room en su classpath.
- **Tests baratos**: la lógica de verdad está en `:core:model`, que se prueba sin Android.
- **Crecer sin miedo**: una feature nueva es un módulo nuevo; no hay que tocar las otras.

## Datos: Room

Hasta la v0.5 los hábitos eran **un único JSON** dentro de DataStore: cada "+1" reescribía todo el
historial. Desde la v0.6 hay dos tablas:

- `habitos` (id, nombre, emoji, color, meta, recordatorio, orden)
- `registros` (habitoId, dia, veces). Clave: hábito + día. Se borran en cascada con su hábito.

Un "+1" ahora es un solo `UPSERT` de una fila. El esquema de cada versión se guarda en
`core/data/schemas/` y se sube al repo.

**Migración de los datos antiguos** (`MigracionDesdeDataStore`): antes de la primera lectura copia
el JSON a Room dentro de una transacción y **después** borra el JSON. Si la app se cerrara a mitad, se
repetiría desde cero la próxima vez. Está probada con tests (`RepositorioRoomTest`: datos completos,
una sola vez, Room gana si ya tenía datos, JSON dañado) y en el emulador instalando la v0.5.0
publicada, creando datos y actualizando encima a la v0.6.0.

**Si el esquema cambia** (por ejemplo, una columna `archivado`):
1. Añade el campo a `HabitoEntidad` y sube `version = 2` en `BaseDatosHabitos`.
2. Añade `autoMigrations = [AutoMigration(from = 1, to = 2)]`, o una `Migration` escrita a mano si
   hay que transformar datos.
3. Compila: Room genera `schemas/.../2.json`. Escribe un test con `MigrationTestHelper`
   (`room-testing` ya está en las dependencias).

## Inyección de dependencias: manual (`Contenedor.kt`)

`HabitosApp` (la clase `Application`) crea un `Contenedor` con la base de datos y el repositorio.
Las pantallas reciben el ViewModel con una *factory* que le pasa el repositorio. El widget y los
receptores lo cogen con `context.contenedor`.

**¿Por qué no Hilt?** Hilt hace lo mismo con anotaciones y es lo habitual en apps grandes. Aquí hay
dos dependencias. Hilt añadiría un plugin, un procesador de anotaciones (más minutos de CI en cada
build) y bastante "magia" para alguien que está aprendiendo. Con 30 líneas legibles se ve exactamente
qué se crea y cuándo. Si la app crece (varios repositorios, servicios de red...), migrar es mecánico:
cada `val x by lazy { ... }` del contenedor pasa a ser un `@Provides` en un módulo de Hilt.

**Efectos secundarios sin acoplar módulos**: `:core:data` avisa de cada cambio a un
`ObservadorCambios`, con la lista de antes y la de después. `:app` conecta ahí las alarmas y el
widget. Así la base de datos no sabe que existen widgets, y los tests pueden poner un observador
que solo apunta lo que pasa.

## Contenido como datos

El contenido que no es lógica vive en **archivos JSON con un esquema validado**, no en el código:

- `feature/habitos/src/main/assets/catalogo/sugerencias.json`: los hábitos sugeridos con la lista vacía.
- `feature/logros/src/main/assets/catalogo/logros.json`: los logros (desde la v0.7).

Cada archivo tiene `"esquema": 1`. `Catalogos.leer()` (en `:core:model`) lo valida y devuelve **todos**
los errores a la vez: ids repetidos o mal formados, falta el nombre en inglés, nombres vacíos o de más
de 40 letras, color fuera de la paleta, meta fuera de 1..99, hora que no es `HH:mm`, campos mal escritos.

Se carga **de forma diferida**: el JSON solo se lee la primera vez que algo lo muestra (el ViewModel
usa `SharingStarted.Lazily`), no al arrancar la app.

### Cómo añadir una sugerencia nueva (sin tocar código)

1. Añade una entrada a `sugerencias.json`:
   ```json
   { "id": "estirar", "nombre": { "en": "Stretch", "es": "Estirar" }, "emoji": "🤸", "color": 3, "meta": 1, "recordatorio": "07:30" }
   ```
2. `./gradlew :core:model:test`. `CatalogoTest` valida el archivo real: si algo está mal, dice qué y dónde.
3. Listo. El CI hace la misma comprobación en cada PR.

### Cómo añadir un logro nuevo (sin tocar código)

```json
{ "id": "racha_100", "emoji": "💎", "tipo": "racha", "objetivo": 100,
  "nombre": { "en": "Diamond", "es": "Diamante" },
  "descripcion": { "en": "Keep a 100-day streak", "es": "Mantén una racha de 100 días" } }
```

Los `tipo` disponibles son `racha`, `dias_cumplidos`, `habitos`, `dias_perfectos` y `veces`. El motor que los mide
está en `Logros.valor()` (`:core:model`). `LogrosTest` valida el archivo real: ids, idiomas, longitudes, y que no
haya dos logros del mismo tipo con el mismo objetivo. Un **tipo** nuevo (por ejemplo "madrugador") sí requiere
código: un valor más en `TipoLogro`, su cálculo en `Logros.valor()` y un test.

### Cómo añadir un idioma (por ejemplo, francés)

1. Copia `core/ui/src/main/res/values-es/strings.xml` a `values-fr/strings.xml` y traduce. Lint avisa
   si falta algún texto (`MissingTranslation`).
2. Añade `"fr": "..."` a los nombres de `sugerencias.json` y de `logros.json`. Si falta alguno, se usa el inglés.
3. Nada más. `generateLocaleConfig` añade el francés al selector de idioma por app de Android 13+.

### Cómo añadir una pantalla nueva (una feature)

1. Crea `feature/nombre/` copiando `feature/estadisticas/build.gradle.kts` (cambia el `namespace`).
2. Inclúyela en `settings.gradle.kts` y añádela como dependencia de `:app`.
3. Que dependa solo de `:core:*`. Si necesita datos, recibe el repositorio o un ViewModel desde `:app`.
4. Conéctala en `navegacion/AppHabitos.kt`.

## Diseño (desde v0.7)

Toda la identidad visual vive en `:core:ui`, así que cambiarla es tocar un solo módulo:

| Pieza | Dónde | Decisión |
|---|---|---|
| Colores | `Tema.kt` (`EsquemaClaro` / `EsquemaOscuro`) | Paleta «Fresca» (v1.0): blanco, cielo y aguamarina; naranja solo para la racha. Fijos, no Material You: una marca se reconoce. |
| Tipografía | `res/font/nunito.ttf` (variable, OFL) | Redondeada y legible en números. Títulos en ExtraBold y texto en Regular. |
| Formas | `MaterialShapes` de M3 Expressive | Icono de hábito: galleta → sol al cumplirlo. Logros: "explosión" si está conseguido y trébol si no. |
| Movimiento | `MotionScheme.expressive()` + muelles propios | Todo rebota un poco. Las transiciones compartidas conectan lista y detalle. |
| Tacto | `Vibraciones` | Cada acción tiene siempre la misma vibración. |
| Carga | `CargandoConRetraso` | Solo aparece si tarda más de 0,4 s: sin parpadeos. |

**Accesibilidad**: los iconos decorativos se ocultan a TalkBack (`clearAndSetSemantics`). Las tarjetas de logro se
leen de una vez ("nombre, descripción, progreso"). Los botones de solo icono llevan descripción, los puntos de la
bienvenida dicen "Página 2 de 3", y los textos usan `sp`, así que respetan el tamaño de letra del sistema.

**Rendimiento**: las animaciones que dependen del dedo (la bienvenida) leen la posición solo al **dibujar**
(`graphicsLayer`/`drawBehind`), no al componer. Lint lo vigila (`FrequentlyChangingValue`). El Baseline Profile
se regeneró para incluir la bienvenida y las formas nuevas.

### Los objetos y la ruta (desde v1.1)

| Pieza | Dónde | Qué hace |
|---|---|---|
| Los objetos | `core/ui/Objetos.kt` + `drawable-nodpi/objeto_*` | Traduce el emoji guardado en cada hábito a su dibujo. En la base de datos y en las copias sigue el emoji: no hubo que migrar nada. |
| Las imágenes | `herramientas/mascota.py` | Reduce los objetos 3D (512 → 256 px) y los guarda como `drawable-nodpi/objeto_<nombre>.webp`. Los iconos de la barra inferior salen de `herramientas/iconos_barra.py`. |
| La ruta | `core/model/Ruta.kt` | Funciones puras: cuál es la siguiente parada, de qué habla el pingüino y qué frase toca. Se prueban en `RutaTest`. |
| La voz | `core/ui/res/values*/strings_voz.xml` | Las frases, por situación. Añadir una es añadir un `<item>` en cada idioma. |
| La pantalla | `feature/habitos`: `CabeceraRuta.kt`, `Fichas.kt`, `PantallaLista.kt` | Cabecera, fichas en tres tamaños y la cuadrícula. |

### El pingüino (desde v1.0)

| Pieza | Dónde | Qué hace |
|---|---|---|
| El «cerebro» | `core/model/Mascota.kt` | Función pura: hábitos + día + hora → ánimo. La usan la app y los widgets; se prueba en `MascotaTest`. |
| El dibujo | `core/ui/Pinguino.kt` y `Clips.kt` | `guionDe` dice qué animaciones van con cada ánimo y en qué orden (gesto → reposo). Son WebP animados (`res/raw/clip_*`) que Android descodifica mientras se ven; sin animaciones o en Android 8, la pose fija. |
| El mensaje | `CabeceraRuta.kt` (`Voz`) | Traduce la situación a una frase, en español e inglés. |
| Las imágenes | `herramientas/mascota.py` | Convierte los renders de Blender a WebP recorta, copia las animaciones y hace el icono. |
| El volumen | `core/ui/Volumen.kt` | Tarjetas y botones con canto: la misma forma, 3 dp más abajo y más oscura. |

¿Por qué separar el cerebro del dibujo? Porque la regla «son las 17:00 y falta leer» se puede comprobar en
milisegundos, sin emulador ni imágenes.

## Widgets (desde v0.9)

Viven en `app/.../widget/`. Cada widget es una clase `GlanceAppWidget` + su receptor, y comparte piezas de `Comun.kt`:

| Pieza | Para qué |
|---|---|
| `ColoresMarca` | Los colores de `:core:ui` (`EsquemaClaro`/`EsquemaOscuro`). **Para re-temar los widgets basta con cambiar el tema**. |
| `Acento` | Color de cada widget con versión día y noche. Si eliges un color o un hábito, es ese; si no, el de la marca. |
| `dibujarAnillo` / `dibujarMapa` | Glance no dibuja arcos ni rejillas: se pintan como bitmap **blanco** y se tiñen con `acento.tinte`, así el launcher cambia el color al pasar a modo oscuro. |
| `ConfigEstado.kt` | Guarda qué hábito y qué color eligió cada widget en su propio estado de Glance. |
| `ConfigurarWidget` | La pantalla que sale al añadir un widget (y desde «Ajustes» del widget). |
| `VistasPrevias.kt` | En Android 15+ publica las vistas previas del selector, generadas con `providePreview` y datos de ejemplo. |

Los cálculos (racha global, niveles del mapa de calor...) están en `:core:model` (`Tablero.kt`), con tests.

**Tamaños**: cada widget usa `SizeMode.Responsive` con varios tamaños de referencia; Glance compone una versión
por tamaño y el launcher elige la que cabe. Ojo: `LocalSize` es el tamaño de **referencia**, no el real. Por eso las
imágenes usan `ContentScale.Fit` para llenar el hueco.

**Límites de Glance que hemos encontrado**: una `Row`/`Column` admite como máximo 10 hijos, y no hay `Canvas`.

**Actualización**: al cambiar un hábito, `Contenedor` llama a `actualizarWidgets()`, que redibuja todos los
widgets de la lista `catalogoWidgets()`. Un widget nuevo hay que añadirlo ahí, en el manifiesto y en `res/xml/`.

## Sabores y actualizador (desde v0.9)

```
app/src/main/     → código común (la interfaz `Actualizador` y sus diálogos)
app/src/github/   → ActualizadorGitHub, ClienteGitHub, Instalador, btc/ + permisos INTERNET, REQUEST_INSTALL_PACKAGES…
app/src/play/     → crearActualizador() = null y un Sabor.kt vacío  (sin red, sin permisos)
```

La app solo conoce la interfaz; cada sabor decide si hay implementación. Así la versión de Play no lleva
ni una línea del actualizador ni sus permisos (se puede comprobar en el manifiesto final de cada sabor).

Flujo: `comprobarAlAbrir()` (si toca: 12 h y no es versión `-dev`) → `Comprobador` pide
`/releases/latest` → `Actualizaciones.evaluar()` compara semver y mira si la omitiste → diálogo →
descarga a `cache/actualizacion/` (primero `.parcial`, luego se renombra) → `Instalador.mismaFirma()`
compara los certificados SHA-256 del APK con los de la app instalada → `PackageInstaller`.

## BTC en vivo (desde v1.2, solo GitHub)

```
Binance / Coinbase / Kraken ──WebSocket──▶ ConexionBtc ──▶ MotorBtc ──cada 3 s como mucho──▶ WidgetBtc y notificación
                                                    ├──cada precio──▶ PantallaBtc (si está abierta)
                                                    └──cada minuto──▶ DataStore «btc»
```

| Pieza | Para qué |
|---|---|
| `Btc.kt` (`:core:model`) | Las reglas sin Android, con pruebas: leer mensajes, ritmo, espera entre reintentos, cruce de nivel y cuándo conectar. |
| `ParBtc` | BTC/USDT (por defecto) o BTC/USD. Cada uno guarda su precio, su gráfica y su alerta. |
| `ConexionBtc` | Para USDT, Binance → Coinbase → Kraken; para USD, Coinbase → Kraken. Reintenta con esperas crecientes, o en cuanto vuelve la red. |
| `ServicioBtc` | Mantiene la conexión con la app cerrada. Se desconecta con la pantalla apagada o el ahorro de batería. |
| `ConsultaPeriodicaBtc` | El respaldo con WorkManager: una consulta cada 15 minutos mientras haya widget o alertas. |
| `PantallaBtc` | El gráfico, el interruptor, la alerta y también la configuración al añadir el widget. |
| `Sabor.kt` | Lo que cada versión añade a la app común. El de Play está vacío. |

**Por qué `specialUse` y no `dataSync`**: desde Android 15, un servicio `dataSync` se corta a las 6 horas al día y no
puede arrancar al encender el teléfono. Si algún día va a Google Play, habrá que justificar `specialUse` en la consola.

## Precios y alertas (desde v1.3, solo GitHub)

```
Binance → Coinbase → Kraken ──HTTP──▶ FuenteCripto ──▶ RepositorioBolsa ──▶ PantallaPrecios, WidgetPrecios y avisos
                                      (QuoteSource)            └──▶ DataStore «precios»
```

| Pieza | Para qué |
|---|---|
| `Bolsa.kt` (`:core:model`) | Las reglas sin Android: la lista, las alertas y `QuoteSource`, lo que debe cumplir cualquier fuente. |
| `Mercado.kt` | Cuándo abre cada mercado: Nueva York con festivos, o siempre abierto (cripto). |
| `FuenteCripto` | Pregunta por orden. Distingue «no tiene esa moneda» de «no responde», para no decir que no existe si hubo un fallo. |
| `ConsultaPeriodicaPrecios` | WorkManager: cada 15 minutos mientras haya widget o alertas. |
| `AlmacenClaves` | Guarda claves cifradas con Android Keystore, fuera de las copias. Nunca hay claves en el APK ni en el repo. |

Para las acciones solo falta escribir otra `QuoteSource` que use la clave de cada persona.

## Lo siguiente que haría si la app creciera

- **Convention plugins** (`build-logic/`): ahora cada módulo repite `compileSdk`, `minSdk` y Java 17.
  Con 5 módulos se lee bien; con 15 conviene centralizarlo.
- **Navigation Compose** con rutas tipadas en vez del `AnimatedContent` de `AppHabitos.kt`.
- **Hilt**, si aparecen más dependencias (red, sincronización...).
- **Módulos dinámicos** (*Play Feature Delivery*) para descargar partes grandes solo cuando se usan.
  Hoy la app pesa ~2,7 MB y no lo necesita.
