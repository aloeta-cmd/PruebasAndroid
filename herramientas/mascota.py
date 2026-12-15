#!/usr/bin/env python3
"""Convierte los renders del pingüino (Blender) en los WebP ligeros que usa la app.

    python3 herramientas/mascota.py <carpeta de la mascota>

La carpeta debe tener poses/, icono/ y anim/ (PNG con transparencia). Qué hace:
  * Recorta TODAS las poses y animaciones con el mismo cuadro, para que el personaje no «salte»
    de sitio al cambiar de una a otra, y las reduce (poses a 640 px, animaciones a 440 px).
  * De cada animación de 48 fotogramas (24 por segundo) se queda con uno de cada dos.
  * Compone el icono adaptativo: primer plano (busto al 78 %) y capa monocroma (Android 13).

No necesita instalar nada: macOS no trae conversor a WebP, así que usa Google Chrome sin ventana
(su <canvas> sabe exportar WebP) y un servidor local que solo vive mientras dura la conversión.
"""
import base64
import http.server
import json
import pathlib
import subprocess
import sys
import tempfile
import threading

CHROME = "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"
PUERTO = 48731
RAIZ = pathlib.Path(__file__).resolve().parent.parent
UI = RAIZ / "core/ui/src/main/res/drawable-nodpi"
KT = RAIZ / "core/ui/src/main/java/io/github/aloetacmd/pruebasandroid/core/ui/Fotogramas.kt"
APP = RAIZ / "app/src/main/res/drawable-nodpi"

# Cuadro común (en fracción del lienzo): x, y, lado. Quita el aire de los lados.
CUADRO = [0.03, 0.01, 0.97]

PAGINA = """<!doctype html><script>
const CUADRO = %s, TAREAS = %s;
const cargar = u => new Promise((ok, mal) => { const i = new Image(); i.onload = () => ok(i); i.onerror = mal; i.src = u; });
const enviar = (destino, c, q) => fetch('/guardar', {method: 'POST', body: JSON.stringify(
  {destino, datos: c.toDataURL('image/webp', q).split(',')[1]})});
// Reducir de golpe pierde nitidez: se baja a la mitad varias veces.
function reducir(img, sx, sy, s, lado) {
  let c = new OffscreenCanvas(Math.round(s), Math.round(s));
  c.getContext('2d').drawImage(img, sx, sy, s, s, 0, 0, c.width, c.width);
  while (c.width / 2 >= lado) {
    const m = new OffscreenCanvas(c.width >> 1, c.width >> 1), g = m.getContext('2d');
    g.imageSmoothingQuality = 'high'; g.drawImage(c, 0, 0, m.width, m.width); c = m;
  }
  const f = document.createElement('canvas'); f.width = f.height = lado;
  const g = f.getContext('2d'); g.imageSmoothingQuality = 'high'; g.drawImage(c, 0, 0, lado, lado);
  return f;
}
// La sombra del suelo llega al borde del render y se vería cortada: se desvanece hacia los lados.
// Solo en la parte de abajo y en píxeles translúcidos, para no tocar al personaje.
function difuminarSombra(c) {
  const n = c.width, g = c.getContext('2d'), d = g.getImageData(0, 0, n, n), p = d.data;
  for (let y = Math.round(n * 0.58); y < n; y++) for (let x = 0; x < n; x++) {
    const i = (y * n + x) * 4 + 3;
    if (p[i] === 0 || p[i] > 215) continue;
    const t = Math.min(1, Math.max(0, (Math.abs(x / n - 0.52) - 0.20) / 0.25));
    p[i] *= 1 - t * t * (3 - 2 * t);
  }
  g.putImageData(d, 0, 0);
  return c;
}
(async () => {
  try {
    for (const t of TAREAS) {
      const img = await cargar('/leer/' + t.origen), n = img.naturalWidth;
      if (t.tipo === 'cuadro') {
        await enviar(t.destino, difuminarSombra(reducir(img, CUADRO[0] * n, CUADRO[1] * n, CUADRO[2] * n, t.lado)), t.calidad);
      } else { // icono: el busto al 78 %% del lienzo de 108 dp, centrado
        const lado = 432, s = Math.round(lado * 0.78), peq = reducir(img, 0, 0, n, s);
        const c = document.createElement('canvas'); c.width = c.height = lado;
        const g = c.getContext('2d'); g.drawImage(peq, (lado - s) / 2, (lado - s) / 2 + 8); // un poco más abajo: la máscara tapa el corte
        if (t.tipo === 'mono') { // solo cuenta la transparencia: lo oscuro se ve, la cara blanca es hueco
          const d = g.getImageData(0, 0, lado, lado), p = d.data;
          for (let i = 0; i < p.length; i += 4) {
            const luz = (0.2126 * p[i] + 0.7152 * p[i + 1] + 0.0722 * p[i + 2]) / 255;
            const bufanda = p[i + 1] - p[i] > 12; // verdoso: entera, sin el dibujo del punto
            const u = bufanda ? 1 : Math.min(1, Math.max(0, (0.66 - luz) / 0.12));
            const a = p[i + 3] > 128 ? p[i + 3] : 0;
            p[i] = p[i + 1] = p[i + 2] = 0; p[i + 3] = a * u;
          }
          g.putImageData(d, 0, 0);
        }
        await enviar(t.destino, c, t.calidad);
      }
    }
    await fetch('/fin', {method: 'POST', body: 'ok'});
  } catch (e) { await fetch('/fin', {method: 'POST', body: 'ERROR ' + e}); }
})();
</script>"""


def escribir_fotogramas():
    """Genera Fotogramas.kt. Las imágenes repetidas (el gesto se hace dos veces) se guardan una sola vez."""
    lineas = ["package io.github.aloetacmd.pruebasandroid.core.ui", "",
              "// Generado por herramientas/mascota.py: no lo edites a mano."]
    for anim in ("saludo", "celebracion"):
        vistos, ids = {}, []
        for f in sorted(UI.glob(f"anim_{anim}_*.webp")):
            datos = f.read_bytes()
            if datos in vistos:
                f.unlink()
            ids.append(vistos.setdefault(datos, f.stem))
        lineas += ["", f"internal val Fotogramas{anim.capitalize()} = intArrayOf("]
        lineas += ["    " + ", ".join(f"R.drawable.{i}" for i in ids[n:n + 4]) + "," for n in range(0, len(ids), 4)]
        lineas.append(")")
    KT.write_text("\n".join(lineas) + "\n")


def main():
    origen = pathlib.Path(sys.argv[1]).resolve()
    tareas = []
    for f in sorted((origen / "poses").glob("*.png")):
        if f.stem != "hoja_poses":
            tareas.append(dict(tipo="cuadro", origen=f"poses/{f.name}", destino=str(UI / f"mascota_{f.stem}.webp"), lado=640, calidad=0.86))
    for anim in ("saludo", "celebracion"):
        for n, f in enumerate(sorted((origen / "anim" / anim).glob("*.png"))[::2]):
            tareas.append(dict(tipo="cuadro", origen=f"anim/{anim}/{f.name}", destino=str(UI / f"anim_{anim}_{n:02d}.webp"), lado=440, calidad=0.76))
    tareas.append(dict(tipo="icono", origen="icono/busto_alfa_1024.png", destino=str(APP / "ic_launcher_pinguino.webp"), calidad=0.92))
    tareas.append(dict(tipo="mono", origen="icono/busto_alfa_1024.png", destino=str(APP / "ic_launcher_mono.webp"), calidad=0.92))
    permitidos = {t["destino"] for t in tareas}
    fin, resultado = threading.Event(), []

    class Servidor(http.server.BaseHTTPRequestHandler):
        def log_message(self, *a):
            pass

        def responder(self, datos=b"", tipo="text/plain"):
            self.send_response(200)
            self.send_header("Content-Type", tipo)
            self.send_header("Content-Length", str(len(datos)))
            self.end_headers()
            self.wfile.write(datos)

        def do_GET(self):
            if self.path == "/":
                self.responder((PAGINA % (json.dumps(CUADRO), json.dumps(tareas))).encode(), "text/html")
            elif self.path[6:] in {t["origen"] for t in tareas}:
                self.responder((origen / self.path[6:]).read_bytes(), "image/png")
            else:
                self.send_error(404)

        def do_POST(self):
            cuerpo = self.rfile.read(int(self.headers["Content-Length"]))
            if self.path == "/guardar":
                d = json.loads(cuerpo)
                if d["destino"] in permitidos:
                    pathlib.Path(d["destino"]).parent.mkdir(parents=True, exist_ok=True)
                    pathlib.Path(d["destino"]).write_bytes(base64.b64decode(d["datos"]))
                self.responder()
            else:
                resultado.append(cuerpo.decode())
                self.responder()
                fin.set()

    srv = http.server.ThreadingHTTPServer(("127.0.0.1", PUERTO), Servidor)
    threading.Thread(target=srv.serve_forever, daemon=True).start()
    with tempfile.TemporaryDirectory() as perfil:
        chrome = subprocess.Popen(
            ["nice", "-n", "10", CHROME, "--headless=new", f"--user-data-dir={perfil}", "--no-first-run", f"http://127.0.0.1:{PUERTO}/"],
            stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
        terminado = fin.wait(180)
        chrome.terminate()
        chrome.wait()
    srv.shutdown()
    if not terminado or resultado != ["ok"]:
        sys.exit(f"Falló: {resultado or 'sin respuesta en 3 minutos'}")
    escribir_fotogramas()
    total = sum(pathlib.Path(p).stat().st_size for p in permitidos if pathlib.Path(p).exists())
    print(f"{len(tareas)} imágenes, {total / 1024:.0f} KB en total")


main()
