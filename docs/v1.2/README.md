# v1.2 · BTC en vivo

![Widget, notificación y pantalla, en claro y oscuro](resumen.png)

Cómo está hecho: [ARQUITECTURA.md](../ARQUITECTURA.md#btc-en-vivo-desde-v12-solo-github).

## Cuánto gasta

Medido el 15 de diciembre de 2026 en el emulador (Android API 37, versión optimizada, firmada con la llave de desarrollo),
con la pantalla encendida en la de inicio y el widget 4×2 a la vista. Un tramo de 10 minutos en cada modo.

| En 10 minutos | En vivo | Apagado |
|---|---|---|
| CPU de la app | 5,6 s (0,9 % de un núcleo) | menos de 0,01 s |
| CPU de la app + launcher | 12,5 s | 0,02 s |
| Datos recibidos y enviados por wifi | 2,4 MB | 0 |
| Estimación de Android para la app | 0,00264 mAh | 0,000007 mAh |

- **No te fíes de los mAh**: el emulador no tiene batería ni radio reales. Sirven para comparar los dos modos, no
  para saber cuánto durará tu teléfono. Eso hay que mirarlo en uno de verdad: *Ajustes → Batería*.
- **Los datos sí importan**: al mismo ritmo serían unos 14 MB por cada hora de pantalla encendida. Coinbase manda cada
  operación, aunque el widget solo cambie cada 3 segundos.
- Con la pantalla apagada o el ahorro de batería no queda ninguna conexión abierta (comprobado en `/proc/net/tcp`).

Para repetirlo:

```bash
adb shell dumpsys batterystats --reset
adb shell dumpsys battery unplug        # que Android crea que no está enchufado
# … 10 minutos con la pantalla encendida …
adb shell dumpsys batterystats --charged io.github.aloetacmd.pruebasandroid
adb shell dumpsys battery reset
```

**Desde la v1.2.1**, con BTC/USDT de Binance: 144 KB en 9 min 18 s, unos 0,9 MB por hora de pantalla, y 3,9 s de CPU (versión de depuración).

## Qué se probó a mano
Pantalla apagada y encendida, sin red (reconecta a los 2 s), ahorro de batería, alerta de precio, apagar desde el widget,
quitar el widget, actualizar la app y reiniciar el teléfono.

**Sin probar**: un teléfono real, Android 8 a 16, y el cambio a Kraken contra los servidores de verdad
(sí está probado con un servidor de mentira).
