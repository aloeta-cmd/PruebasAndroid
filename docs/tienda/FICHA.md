# Ficha de Google Play · Hábitos

Todo lo que se copiaría en Play Console. Nada de esto se ha subido: es la preparación.

> Desde la v0.9 a Play se sube el **sabor `play`** (el AAB de cada Release): no trae el actualizador ni los permisos
> `INTERNET` y `REQUEST_INSTALL_PACKAGES`, así que lo que dice esta ficha sobre Internet sigue siendo cierto.

## Datos básicos
| Campo | Valor |
|---|---|
| Nombre (30 máx.) | **Hábitos** (es) · **Habits** (en) |
| Paquete | `io.github.aloetacmd.pruebasandroid` |
| Categoría | Salud y bienestar (*Health & Fitness*) |
| Etiquetas | Hábitos, Productividad, Rutinas |
| Precio | Gratis, sin anuncios ni compras |
| Correo de contacto | *(el del desarrollador; obligatorio)* |
| Política de privacidad | URL pública de [PRIVACIDAD.md](../PRIVACIDAD.md) *(ver la lista de comprobación del índice)* |

## Descripción breve (80 máx.)
- **es** (74): `Crea hábitos, márcalos con un toque y mira crecer tus rachas. Sin cuentas.`
- **en** (80, justo el límite): `Build habits, check them off in one tap and watch your streaks grow. No sign-up.`

## Descripción completa

### Español
```
Pequeños pasos, grandes cambios.

Hábitos es la forma más sencilla de construir rutinas que duran. Elige unos pocos hábitos, márcalos cada día con un toque y mira cómo crecen tus rachas.

✅ MARCA EN UN TOQUE
Hábitos de una vez al día o con meta (por ejemplo, 8 vasos de agua). El icono cambia de forma cuando lo cumples, y lo notas también con una vibración.

🔥 RACHAS Y ESTADÍSTICAS
Racha actual, mejor racha, días cumplidos y constancia de los últimos 30 días. Un historial de 16 semanas para ver tu progreso de un vistazo y corregir días pasados.

🏆 LOGROS
12 logros que se desbloquean solos: tu primera semana, 21 días seguidos, días perfectos y más.

🔔 RECORDATORIOS
Un aviso diario a la hora que elijas. Puedes marcar el hábito desde la propia notificación.

📱 WIDGET
Marca tus hábitos desde la pantalla de inicio sin abrir la app. A tamaño pequeño, un contador del día.

🔒 PRIVADA DE VERDAD
Sin cuentas, sin anuncios, sin analítica. La app ni siquiera tiene permiso de Internet: tus datos no salen de tu teléfono. Haz una copia de seguridad cuando quieras en un archivo que eliges tú.

🌙 Modo oscuro · 🌍 Español e inglés
```

### English
```
Small steps, big changes.

Habits is the simplest way to build routines that last. Pick a few habits, check them off each day with one tap, and watch your streaks grow.

✅ ONE-TAP CHECK-INS
Once-a-day habits or daily goals (like 8 glasses of water). The icon changes shape when you're done, and you'll feel it with a vibration too.

🔥 STREAKS & STATS
Current streak, best streak, days completed and 30-day consistency. A 16-week history to see your progress at a glance and fix past days.

🏆 ACHIEVEMENTS
12 achievements that unlock on their own: your first week, 21 days in a row, perfect days and more.

🔔 REMINDERS
A daily nudge at the time you choose. Check off the habit right from the notification.

📱 WIDGET
Check off habits from your home screen without opening the app. At its smallest size, it shows today's counter.

🔒 TRULY PRIVATE
No accounts, no ads, no analytics. The app doesn't even have Internet permission: your data never leaves your phone. Back up whenever you want to a file you choose.

🌙 Dark mode · 🌍 English and Spanish
```

## Gráficos (en esta carpeta)
| Recurso | Archivos | Requisito de Play |
|---|---|---|
| Icono de la app | se genera del icono adaptativo (512×512) | 512×512 PNG, 32 bits |
| Imagen destacada | `es_destacada.png`, `en_destacada.png` | 1024×500, sin transparencia ✓ |
| Capturas de teléfono | `es_1…5_*.png`, `en_1…5_*.png` (1080×1920) | 2 a 8 por idioma, lado largo ≤ 2× el corto ✓ |

Se **generan solas** con datos de ejemplo, en los dos idiomas y con barra de estado limpia (9:41, batería llena):
```bash
./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=io.github.aloetacmd.pruebasandroid.tienda.RecursosTienda \
  -Pandroid.testInstrumentationRunnerArguments.tienda=true \
  -Pandroid.injected.androidTest.leaveApksInstalledAfterRun=true
adb pull /sdcard/Android/data/io.github.aloetacmd.pruebasandroid/files/tienda docs/
```
Si cambia el diseño, se vuelven a generar en 2 minutos, en vez de hacer 12 capturas a mano.

## Formulario "Seguridad de los datos" (*Data safety*)
| Pregunta | Respuesta | Por qué |
|---|---|---|
| ¿La app recoge o comparte alguno de los tipos de datos obligatorios? | **No** | Sin permiso de Internet, nada sale del teléfono. |
| ¿Los datos están cifrados en tránsito? | No aplica | No hay tránsito. |
| ¿Se pueden solicitar borrados? | No aplica (no se recogen) | Se borran en la app o con "Borrar datos". |

Ojo: Play considera "recoger" solo lo que **sale** del dispositivo. Guardar en el teléfono no cuenta.
La copia automática de Android la gestiona el sistema, no la app.

## Clasificación de contenido (cuestionario IARC)
Categoría "Utilidad, productividad, comunicación u otra". A todo **No**: violencia, sexo, lenguaje, drogas,
apuestas, interacción entre usuarios, compartir ubicación, compras digitales. Resultado esperado: **PEGI 3 / Para todos**.

## Público objetivo
Mayores de 13 años (no está diseñada para niños; así se evita el programa "Familias" y sus requisitos extra).

## Anuncios / acceso
- ¿Contiene anuncios? **No**.
- ¿Partes restringidas o con inicio de sesión? **No** (los revisores no necesitan credenciales).
- Permisos sensibles que requieren declaración: **ninguno**. `POST_NOTIFICATIONS` y `RECEIVE_BOOT_COMPLETED` no la necesitan,
  y no se usa `SCHEDULE_EXACT_ALARM` (los recordatorios son "inexactos" a propósito).
