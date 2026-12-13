# Cambios

Formato basado en [Keep a Changelog](https://keepachangelog.com/es-ES/1.1.0/). Las versiones siguen
[SemVer](https://semver.org/lang/es/): `MAYOR.MENOR.PARCHE`. El `versionCode` es `MAYOR·10000 + MENOR·100 + PARCHE`.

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
