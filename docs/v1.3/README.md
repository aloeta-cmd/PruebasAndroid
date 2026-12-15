# v1.3 · Precios y alertas

![Lista, alertas, widget claro y oscuro, y aviso](resumen.png)

Cómo está hecho: [ARQUITECTURA.md](../ARQUITECTURA.md#precios-y-alertas-desde-v13-solo-github).

## Qué se probó a mano
En el emulador (Android API 37), con precios reales, el 15 de diciembre de 2026:
- Añadir monedas en USDT; BTC en dólares y pasarlo a USDT (no se duplica); poner alertas y ver el widget en claro y oscuro.
- **Una alerta con la app cerrada**: proceso detenido a las 7:29 y aviso a las 7:44, en la consulta periódica de Android.
- Guardar y borrar una clave falsa en «Bolsa»: en el disco no aparece en claro.

**Sin probar**: un teléfono real (algunos fabricantes retrasan más las consultas) y el cambio de Binance a otra fuente contra
los servidores de verdad; con un servidor de mentira sí está probado.
