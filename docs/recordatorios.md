# Recordatorios, copias e idiomas (v0.4.0)

## Recordatorios: ¿AlarmManager o WorkManager?

Las dos sirven para "hacer algo más tarde, aunque la app esté cerrada", pero resuelven problemas distintos:

| | **AlarmManager** | **WorkManager** |
|---|---|---|
| Pensado para | "Despiértame **a tal hora**" | "Haz esto **cuando se pueda**, aunque sea más tarde" |
| Hora | La que pides (o un poco después, si es inexacta) | No garantizada: Android lo junta con otros trabajos para ahorrar batería |
| Si se reinicia el teléfono | Se pierde: hay que volver a programarla | Sobrevive solo (lo guarda en su base de datos) |
| Condiciones | Ninguna | "Solo con Wi-Fi", "solo cargando", reintentos... |
| Ejemplos | Alarma, recordatorio, cita | Sincronizar, subir fotos, copia en la nube |

Un recordatorio a las 20:00 es justo el caso de **AlarmManager**. Con WorkManager, una tarea
"cada 24 h" acabaría sonando a las 20:13, luego a las 20:40... y además el mínimo de una tarea
periódica es de 15 minutos con un margen que decide Android.

### Exacta o inexacta

- `setExact...`: suena al segundo, pero desde Android 12 necesita el permiso especial
  `SCHEDULE_EXACT_ALARM` (Android 14 lo **niega por defecto**; solo lo dan a apps de alarma o calendario).
- `setAndAllowWhileIdle` (**la que usamos**): "inexacta". Android puede retrasarla unos minutos para
  agruparla con otras y gastar menos batería. En el emulador se vio con `adb shell dumpsys alarm`:
  `origWhen=01:25:00 window=+3m53s`. Para recordar "bebe agua" sobra.

### Las piezas

- `recordatorios/Alarmas.kt`: programa y cancela. Un `PendingIntent` por hábito (con su id), así cada
  alarma se puede cancelar por separado.
- `ReceptorRecordatorio`: cuando suena, si el hábito **aún no está cumplido hoy** muestra la
  notificación, y programa la de mañana.
- `ReceptorAccion`: el botón "Hecho" / "+1" de la notificación suma sin abrir la app.
- `ReceptorArranque`: tras **reiniciar** el teléfono (`BOOT_COMPLETED`), actualizar la app o cambiar
  la hora/zona horaria, vuelve a programarlo todo (porque las alarmas se borran).
- `datos/Avisos.kt`: el cálculo de "¿cuándo toca el siguiente?" está separado y tiene tests unitarios
  (por ejemplo, el 31 de diciembre a las 22:00 el siguiente es el 1 de enero).

### El permiso de notificaciones

Desde **Android 13** hay que pedir `POST_NOTIFICATIONS` en tiempo de ejecución (antes bastaba con
declararlo). La app lo pide **cuando activas un recordatorio**, no al abrirla: así el usuario entiende
para qué es. Si lo niega, el editor lo avisa y ofrece "Abrir ajustes" (Android solo muestra el diálogo
un par de veces; después hay que ir a Ajustes).

## Copia de seguridad: Storage Access Framework (SAF)

"Exportar copia" e "Importar copia" (menú ⋮) usan el **selector de archivos del sistema**:

- `CreateDocument("application/json")` → el usuario elige carpeta y nombre (Descargas, Drive...).
- `OpenDocument()` → el usuario elige el archivo a importar.

Android nos da permiso **solo para ese archivo**. Por eso la app no pide ningún permiso de
almacenamiento (`READ/WRITE_EXTERNAL_STORAGE` ya ni existen en Android moderno).

El archivo es JSON legible, con cabecera para reconocerlo:

```json
{
    "formato": "habitos-copia",
    "version": 1,
    "exportada": "2026-12-13T20:30:15",
    "habitos": [ { "id": 1, "nombre": "Beber agua", "meta": 8, "registros": { "2026-12-13": 3 } } ]
}
```

Al importar se comprueba el formato y la versión (si viene de una versión más nueva de la app, avisa
en vez de perder datos) y se pide confirmación antes de reemplazar.

## Idiomas

- Todos los textos están en `res/values/strings.xml` (**inglés**, el idioma por defecto) y
  `res/values-es/strings.xml` (español). Android elige solo según el idioma del teléfono.
- Los textos con números usan `plurals` ("1 day" / "3 days", "1 día" / "3 días").
- Fechas y días de la semana salen del idioma actual (`L M X J V S D` / `M T W T F S S`).
- **Idioma por app** (Android 13+): `generateLocaleConfig = true` en Gradle permite elegir el idioma
  solo para esta app en *Ajustes → Apps → Hábitos → Idioma*, sin cambiar el del teléfono.
- Lint vigila que no falte ninguna traducción (`MissingTranslation`).
