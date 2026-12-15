# Política de privacidad · Hábitos

*Última actualización: 15 de diciembre de 2026 · [English below](#privacy-policy--habits)*

**Resumen: Hábitos no recoge, no envía y no vende ningún dato. Todo se queda en tu teléfono.**

Hay dos versiones de la app: la de **Google Play** y la que se descarga de **GitHub Releases**. Son iguales, salvo
que la de GitHub trae un actualizador (ver [«Versión de GitHub: actualizaciones»](#versión-de-github-actualizaciones))
y precios opcionales de criptomonedas (ver [«BTC en vivo»](#versión-de-github-btc-en-vivo) y
[«Precios y alertas»](#versión-de-github-precios-y-alertas)).

## Qué datos maneja la app
- Los hábitos que creas: nombre, emoji, color, meta diaria y hora del recordatorio.
- El registro de cada día (cuántas veces lo hiciste).
- Ajustes pequeños: si ya viste la bienvenida y qué logros ya se te anunciaron.

Todo se guarda **solo en tu teléfono**, en el almacenamiento privado de la app. Otras apps no pueden leerlo.

## Qué NO hace
- **La versión de Google Play no tiene acceso a Internet.** No declara el permiso `INTERNET`, así que Android no la
  deja conectarse a ningún servidor. La de GitHub solo se conecta a GitHub para buscar actualizaciones y, si usas «BTC en vivo» o «Precios y alertas», a Binance,
  Coinbase o Kraken para leer el precio (abajo).
- No tiene cuentas, ni publicidad, ni analítica, ni seguimiento, ni SDK de terceros que recojan datos.
- No comparte datos con nadie.

## Copias de seguridad
- **Exportar/Importar** (menú ⋮): crea un archivo JSON **donde tú elijas**: tu teléfono, Google Drive, etc.
  La app solo puede leer o escribir el archivo que elijas en el selector de Android.
- **Copia automática de Android**: si la tienes activada en tu teléfono, Android puede incluir los datos de la app
  en tu copia de seguridad de Google, cifrada y asociada a tu cuenta. La app no interviene: la gestiona el sistema.
  Puedes desactivarla en *Ajustes → Sistema → Copia de seguridad*.

## Versión de GitHub: actualizaciones
La versión descargada de GitHub, al abrirse (como mucho una vez cada 12 horas), pregunta a la API pública de GitHub
(`api.github.com`) cuál es la última versión publicada. Si hay una nueva y aceptas, descarga el APK desde GitHub.
- **No envía ningún dato tuyo**: ni hábitos, ni identificadores. Es la misma consulta que hace un navegador al abrir
  la página de Releases. Como cualquier conexión, GitHub ve tu dirección IP; consulta la
  [declaración de privacidad de GitHub](https://docs.github.com/site-policy/privacy-policies/github-general-privacy-statement).
- Antes de instalar, comprueba que el APK está **firmado con la misma llave** que la app instalada; si no, lo descarta.
- Android siempre pide tu confirmación para instalar.
- Puedes desactivar la búsqueda automática en *⋮ → Ajustes y acerca de*.

## Versión de GitHub: BTC en vivo
Solo si añades el widget «BTC en vivo» o abres su pantalla, la app lee el precio público de Bitcoin en
**Binance** (`binance.com`), **Coinbase** (`exchange.coinbase.com`) o **Kraken** (`kraken.com`), según el par que elijas
y cuál responda.
- **No envía ningún dato tuyo** ni usa cuentas o claves: solo pide el precio. Como en cualquier conexión, esas empresas
  ven tu dirección IP; consulta sus políticas de privacidad.
- En modo en vivo, se conecta solo con la pantalla encendida y sin ahorro de batería. Además, mientras tengas el
  widget o una alerta, consulta el precio cada 15 minutos o más.
- El último precio y tu alerta se guardan solo en tu teléfono. Sin widget y sin alertas, las consultas se detienen.

## Versión de GitHub: Precios y alertas
Solo si añades monedas a tu lista, la app pide sus precios públicos a **Binance**, **Coinbase** o **Kraken**.
- Esas empresas ven tu dirección IP y **qué monedas consultas**, pero no tus alertas ni tus hábitos. No se usan cuentas.
- Con la pantalla abierta consulta cada 15 segundos; cerrada, cada 15 minutos o más mientras tengas el widget o alguna alerta.
- Tu lista y tus alertas se guardan en tu teléfono.
- **Claves de «Bolsa»**: si pegas una, se guarda cifrada con una llave del sistema (Android Keystore) y queda fuera de las
  copias de seguridad. En esta versión la app no la usa ni la envía a ningún sitio. Puedes borrarla en la misma pantalla.

## Permisos
| Permiso | Para qué |
|---|---|
| Notificaciones (`POST_NOTIFICATIONS`) | Mostrar el recordatorio diario que tú configuras. Se pide solo al activar un recordatorio y, en la versión de GitHub, al activar «BTC en vivo» o una alerta de precio. |
| Al iniciar (`RECEIVE_BOOT_COMPLETED`) | Volver a programar los recordatorios después de reiniciar el teléfono y, en la versión de GitHub, reanudar «BTC en vivo» si lo tenías activado. |
| `WAKE_LOCK`, `FOREGROUND_SERVICE`, `ACCESS_NETWORK_STATE` | Los añade la librería WorkManager de Google, que usa el widget para actualizarse. La versión de GitHub usa además los dos últimos para «BTC en vivo». |
| Internet (`INTERNET`) · **solo versión de GitHub** | Preguntar a GitHub si hay una versión nueva y descargarla, y leer los precios de «BTC en vivo» y «Precios y alertas». |
| Servicio en primer plano especial (`FOREGROUND_SERVICE_SPECIAL_USE`) · **solo versión de GitHub** | Mantener el precio en vivo con la app cerrada, siempre con una notificación visible. |
| Instalar apps (`REQUEST_INSTALL_PACKAGES`) · **solo versión de GitHub** | Pedir a Android que instale la actualización descargada. Android te pide activarlo en Ajustes y confirmar cada instalación. |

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

*Last updated: December 15, 2026*

**In short: Habits does not collect, send or sell any data. Everything stays on your phone.**

## What data the app handles
- The habits you create: name, emoji, color, daily goal and reminder time.
- Your daily log (how many times you did each one).
- Small settings: whether you have seen the welcome screens and which achievements were already announced.

All of it is stored **only on your phone**, in the app's private storage. Other apps cannot read it.

## What it does NOT do
- **The Google Play version has no Internet access.** It does not declare the `INTERNET` permission, so Android
  does not allow it to connect to any server. The GitHub version only connects to GitHub to check for updates and, if you use
  "Live BTC" or "Prices and alerts", to Binance, Coinbase or Kraken to read the price (below).
- No accounts, ads, analytics, tracking or third-party SDKs that collect data.
- It does not share data with anyone.

## Backups
- **Export/Import** (⋮ menu) creates a JSON file **wherever you choose** (your phone, Google Drive, etc.). The app
  can only read or write the file you pick in Android's file picker.
- **Android Auto Backup**: if enabled on your phone, Android may include the app's data in your Google backup,
  encrypted and tied to your account. This is handled by the system. You can turn it off in
  *Settings → System → Backup*.

## GitHub version: updates
There are two versions of the app: the **Google Play** one and the one downloaded from **GitHub Releases**. They are the
same, except that the GitHub one includes an updater and optional cryptocurrency prices. When opened (at most once every 12 hours), it asks GitHub's
public API (`api.github.com`) for the latest published version. If there is a newer one and you accept, it downloads
the APK from GitHub.
- **It sends none of your data**: no habits, no identifiers. It is the same request a browser makes when opening the
  Releases page. As with any connection, GitHub sees your IP address; see
  [GitHub's privacy statement](https://docs.github.com/site-policy/privacy-policies/github-general-privacy-statement).
- Before installing, it checks the APK is **signed with the same key** as the installed app; otherwise it is discarded.
- Android always asks you to confirm the installation.
- You can turn automatic checks off in *⋮ → Settings and about*.

## GitHub version: Live BTC
Only if you add the "Live BTC" widget or open its screen, the app reads the public Bitcoin price from **Binance**
(`binance.com`), **Coinbase** (`exchange.coinbase.com`) or **Kraken** (`kraken.com`), depending on the pair you choose and
which one answers.
- **It sends none of your data** and uses no accounts or keys: it only asks for the price. As with any connection, those
  companies see your IP address; see their privacy policies.
- In live mode it connects only while the screen is on and battery saver is off. Also, while you have the widget or an alert, it
  checks the price every 15 minutes or more.
- The last price and your alert are stored only on your phone. With no widget and no alerts, the checks stop.

## GitHub version: Prices and alerts
Only if you add coins to your list, the app asks **Binance**, **Coinbase** or **Kraken** for their public prices.
- Those companies see your IP address and **which coins you look up**, but not your alerts or your habits. No accounts are used.
- With the screen open it checks every 15 seconds; closed, every 15 minutes or more while you have the widget or an alert.
- Your list and alerts are stored on your phone.
- **"Stocks" keys**: if you paste one, it is stored encrypted with a system key (Android Keystore) and left out of backups.
  In this version the app does not use it or send it anywhere. You can delete it on the same screen.

## Permissions
| Permission | Why |
|---|---|
| Notifications (`POST_NOTIFICATIONS`) | To show the daily reminder you set up. Only requested when you turn a reminder on and, in the GitHub version, when you turn on "Live BTC" or a price alert. |
| Run at startup (`RECEIVE_BOOT_COMPLETED`) | To reschedule reminders after the phone restarts and, in the GitHub version, to resume "Live BTC" if it was on. |
| `WAKE_LOCK`, `FOREGROUND_SERVICE`, `ACCESS_NETWORK_STATE` | Added by Google's WorkManager library, which the widget uses to refresh. The GitHub version also uses the last two for "Live BTC". |
| Internet (`INTERNET`) · **GitHub version only** | To ask GitHub whether there is a new version and download it, and to read the prices in "Live BTC" and "Prices and alerts". |
| Special foreground service (`FOREGROUND_SERVICE_SPECIAL_USE`) · **GitHub version only** | To keep the price live while the app is closed, always with a visible notification. |
| Install apps (`REQUEST_INSTALL_PACKAGES`) · **GitHub version only** | To ask Android to install the downloaded update. Android asks you to allow it in Settings and to confirm every install. |

## Deleting your data
Delete habits in the app, or clear everything in *Settings → Apps → Habits → Storage → Clear data*. Uninstalling
the app removes everything too, except backup files you exported yourself.

## Children
The app is not directed at children under 13 and does not collect data from anyone.

## Changes and contact
If this policy changes, this page and the date above will be updated. For questions, use the contact email shown
on the app's Google Play listing.
