// Ayudantes para dibujar las maquetas: formas "Material Expressive", anillos y mapas de calor.
// Solo sirven para generar los PNG de docs/conceptos; no forman parte de la app.

// Forma polar suave: r(θ) = R·(1 + a·cos(n·θ)). n=9,a=.07 → "galleta"; n=8,a=.05 → "sol".
function formaPolar(cx, cy, R, n, a, giro = 0) {
  const pasos = 180; let d = "";
  for (let i = 0; i <= pasos; i++) {
    const t = (i / pasos) * Math.PI * 2;
    const r = R * (1 + a * Math.cos(n * (t + giro)));
    const x = cx + r * Math.cos(t), y = cy + r * Math.sin(t);
    d += (i ? "L" : "M") + x.toFixed(2) + " " + y.toFixed(2);
  }
  return d + "Z";
}
const FORMAS = {
  galleta: (s) => formaPolar(s / 2, s / 2, s * 0.44, 9, 0.07),
  sol: (s) => formaPolar(s / 2, s / 2, s * 0.45, 8, 0.05),
  trebol: (s) => formaPolar(s / 2, s / 2, s * 0.40, 4, 0.16, Math.PI / 4),
  flor: (s) => formaPolar(s / 2, s / 2, s * 0.42, 6, 0.10),
  pildora: (s) => formaPolar(s / 2, s / 2, s * 0.46, 2, 0.04),
};

function forma(nombre, tam, relleno, contenido = "", extra = "") {
  return `<svg width="${tam}" height="${tam}" viewBox="0 0 ${tam} ${tam}" ${extra}>
    <path d="${FORMAS[nombre](tam)}" fill="${relleno}"/>
    ${contenido ? `<text x="50%" y="54%" text-anchor="middle" dominant-baseline="middle" font-size="${tam * 0.46}">${contenido}</text>` : ""}
  </svg>`;
}

// Anillo de progreso (0..1) con punta redondeada.
function anillo(tam, grosor, progreso, color, fondo, contenido = "", opciones = {}) {
  const r = (tam - grosor) / 2, c = 2 * Math.PI * r;
  const p = Math.max(0, Math.min(1, progreso));
  return `<svg width="${tam}" height="${tam}" viewBox="0 0 ${tam} ${tam}" style="${opciones.estilo || ""}">
    <circle cx="${tam / 2}" cy="${tam / 2}" r="${r}" fill="${opciones.relleno || "none"}" stroke="${fondo}" stroke-width="${grosor}"/>
    ${p > 0 ? `<circle cx="${tam / 2}" cy="${tam / 2}" r="${r}" fill="none" stroke="${color}" stroke-width="${grosor}"
      stroke-linecap="round" stroke-dasharray="${(c * p).toFixed(2)} ${c.toFixed(2)}" transform="rotate(-90 ${tam / 2} ${tam / 2})"/>` : ""}
    ${contenido}
  </svg>`;
}

// Generador pseudoaleatorio estable para que las maquetas sean reproducibles.
function semilla(s) { return () => (s = (s * 16807) % 2147483647) / 2147483647; }
