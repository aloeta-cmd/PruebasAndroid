# Arquitectura de Hábitos (desde v0.6.0)

## El mapa

```
                         ┌──────────────────────────────┐
                         │             :app             │  MainActivity, navegación, widget,
                         │  (lo junta todo y lo arranca)│  recordatorios, Contenedor (DI)
                         └───────┬───────────────┬──────┘
                                 │               │
                 ┌───────────────▼───┐     ┌─────▼────────────────┐
                 │ :feature:habitos  │     │ :feature:estadisticas│   Pantallas. Una feature
                 │ lista, editor, VM │     │ detalle e historial  │   NUNCA depende de otra.
                 └───┬─────────┬─────┘     └─────┬───────┬────────┘
                     │         │                 │       │
              ┌──────▼──────┐  │   ┌─────────────▼─┐     │
              │ :core:data  │  └──►│   :core:ui    │◄────┘           Tema, paleta, textos
              │ Room, repo  │      │ tema, strings │                 (inglés + español)
              └──────┬──────┘      └───────────────┘
                     │
              ┌──────▼──────────────────────────────┐
              │ :core:model  (Kotlin puro, sin Android)│  Habito, rachas, calendario,
              │ reglas + validación de contenido      │  copias, catálogo de contenido
              └───────────────────────────────────────┘
```

**La regla de oro:** las flechas solo van hacia abajo. `:core:model` no sabe que existe Android.
`:core:data` no sabe que existen pantallas, widgets ni notificaciones. Las features no se conocen
entre sí. Solo `:app` lo ve todo y lo conecta.

| Módulo | Qué hay | Tests |
|---|---|---|
| `:core:model` | `Habito` (sumar, rachas, constancia), `Calendario`, `Avisos` (cuándo suena un recordatorio), `Copias` (formato de la copia de seguridad), `Catalogos` (lectura y validación del contenido JSON) | JUnit en la JVM, en segundos |
| `:core:data` | Base de datos **Room** (tablas `habitos` y `registros`), `RepositorioHabitos` (interfaz) y `RepositorioRoom`, migración desde DataStore | Robolectric + Room en memoria, sin emulador |
| `:core:ui` | `TemaHabitos`, paleta, emojis, idioma y formato de hora, permiso de notificaciones, **todos los textos** (`values/` en inglés, `values-es/`) | Lint |
| `:feature:habitos` | Lista, tarjeta, editor, `HabitosViewModel`, contenido en `assets/catalogo/` | Tests de UI (en `:app`) |
| `:feature:estadisticas` | Pantalla de detalle: estadísticas, historial de 16 semanas, corregir días. **Sin estado**: recibe el hábito y devuelve eventos | Tests de UI |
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

### Cómo añadir un idioma (por ejemplo, francés)

1. Copia `core/ui/src/main/res/values-es/strings.xml` a `values-fr/strings.xml` y traduce. Lint avisa
   si falta algún texto (`MissingTranslation`).
2. Añade `"fr": "..."` a los nombres de `sugerencias.json`. Si falta alguno, se usa el inglés.
3. Nada más. `generateLocaleConfig` añade el francés al selector de idioma por app de Android 13+.

### Cómo añadir una pantalla nueva (una feature)

1. Crea `feature/nombre/` copiando `feature/estadisticas/build.gradle.kts` (cambia el `namespace`).
2. Inclúyela en `settings.gradle.kts` y añádela como dependencia de `:app`.
3. Que dependa solo de `:core:*`. Si necesita datos, recibe el repositorio o un ViewModel desde `:app`.
4. Conéctala en `navegacion/AppHabitos.kt`.

## Lo siguiente que haría si la app creciera

- **Convention plugins** (`build-logic/`): ahora cada módulo repite `compileSdk`, `minSdk` y Java 17.
  Con 5 módulos se lee bien; con 15 conviene centralizarlo.
- **Navigation Compose** con rutas tipadas en vez del `AnimatedContent` de `AppHabitos.kt`.
- **Hilt**, si aparecen más dependencias (red, sincronización...).
- **Módulos dinámicos** (*Play Feature Delivery*) para descargar partes grandes solo cuando se usan.
  Hoy la app pesa ~2,7 MB y no lo necesita.
