# Política de privacidad · Hábitos

*Última actualización: 13 de diciembre de 2026 · [English below](#privacy-policy--habits)*

**Resumen: Hábitos no recoge, no envía y no vende ningún dato. Todo se queda en tu teléfono.**

## Qué datos maneja la app
- Los hábitos que creas: nombre, emoji, color, meta diaria y hora del recordatorio.
- El registro de cada día (cuántas veces lo hiciste).
- Ajustes pequeños: si ya viste la bienvenida y qué logros ya se te anunciaron.

Todo se guarda **solo en tu teléfono**, en el almacenamiento privado de la app. Otras apps no pueden leerlo.

## Qué NO hace
- **No tiene acceso a Internet.** La app no declara el permiso `INTERNET`, así que Android no la deja conectarse
  a ningún servidor.
- No tiene cuentas, ni publicidad, ni analítica, ni seguimiento, ni SDK de terceros que recojan datos.
- No comparte datos con nadie.

## Copias de seguridad
- **Exportar/Importar** (menú ⋮): crea un archivo JSON **donde tú elijas**: tu teléfono, Google Drive, etc.
  La app solo puede leer o escribir el archivo que elijas en el selector de Android.
- **Copia automática de Android**: si la tienes activada en tu teléfono, Android puede incluir los datos de la app
  en tu copia de seguridad de Google, cifrada y asociada a tu cuenta. La app no interviene: la gestiona el sistema.
  Puedes desactivarla en *Ajustes → Sistema → Copia de seguridad*.

## Permisos
| Permiso | Para qué |
|---|---|
| Notificaciones (`POST_NOTIFICATIONS`) | Mostrar el recordatorio diario que tú configuras. Se pide solo al activar un recordatorio. |
| Al iniciar (`RECEIVE_BOOT_COMPLETED`) | Volver a programar los recordatorios después de reiniciar el teléfono. |
| `WAKE_LOCK`, `FOREGROUND_SERVICE`, `ACCESS_NETWORK_STATE` | Los añade la librería WorkManager de Google, que usa el widget para actualizarse. La app no los usa para nada más. Sin el permiso de Internet, no puede usar la red. |

## Borrar tus datos
Borra los hábitos dentro de la app, o elimina todo en *Ajustes → Apps → Hábitos → Almacenamiento → Borrar datos*.
Desinstalar la app también lo borra todo, salvo los archivos de copia que hayas exportado tú.

## Niños
La app no está dirigida a menores de 13 años y no recoge datos de nadie.

## Cambios y contacto
Si esta política cambia, se actualizará esta página y la fecha de arriba. Para preguntas, escribe al correo de
contacto que aparece en la ficha de la app en Google Play.

---

# Privacy policy · Habits

*Last updated: December 13, 2026*

**In short: Habits does not collect, send or sell any data. Everything stays on your phone.**

## What data the app handles
- The habits you create: name, emoji, color, daily goal and reminder time.
- Your daily log (how many times you did each one).
- Small settings: whether you have seen the welcome screens and which achievements were already announced.

All of it is stored **only on your phone**, in the app's private storage. Other apps cannot read it.

## What it does NOT do
- **It has no Internet access.** The app does not declare the `INTERNET` permission, so Android does not allow it
  to connect to any server.
- No accounts, ads, analytics, tracking or third-party SDKs that collect data.
- It does not share data with anyone.

## Backups
- **Export/Import** (⋮ menu) creates a JSON file **wherever you choose** (your phone, Google Drive, etc.). The app
  can only read or write the file you pick in Android's file picker.
- **Android Auto Backup**: if enabled on your phone, Android may include the app's data in your Google backup,
  encrypted and tied to your account. This is handled by the system. You can turn it off in
  *Settings → System → Backup*.

## Permissions
| Permission | Why |
|---|---|
| Notifications (`POST_NOTIFICATIONS`) | To show the daily reminder you set up. Only requested when you turn a reminder on. |
| Run at startup (`RECEIVE_BOOT_COMPLETED`) | To reschedule reminders after the phone restarts. |
| `WAKE_LOCK`, `FOREGROUND_SERVICE`, `ACCESS_NETWORK_STATE` | Added by Google's WorkManager library, which the widget uses to refresh. Not used for anything else. Without the Internet permission, the app cannot use the network. |

## Deleting your data
Delete habits in the app, or clear everything in *Settings → Apps → Habits → Storage → Clear data*. Uninstalling
the app removes everything too, except backup files you exported yourself.

## Children
The app is not directed at children under 13 and does not collect data from anyone.

## Changes and contact
If this policy changes, this page and the date above will be updated. For questions, use the contact email shown
on the app's Google Play listing.
