// Personajes compañeros (originales) dibujados en SVG con sombreado suave.
// personaje(nombre, pose, tam) → <svg>. Poses: saludo, animado, celebracion, preocupado.
// Solo para las maquetas de docs/conceptos/ronda2; no es código de la app.

let _uid = 0;
const TINTA = "#2B3440";

function ojos(pose, lx, rx, y) {
  if (pose === "animado" || pose === "celebracion") {
    const arco = (x) => `<path d="M${x - 4.5} ${y + 1.5} Q${x} ${y - 5} ${x + 4.5} ${y + 1.5}" fill="none" stroke="${TINTA}" stroke-width="2.8" stroke-linecap="round"/>`;
    return arco(lx) + arco(rx);
  }
  const grande = pose === "preocupado" ? 1.12 : 1;
  const ojo = (x) => `<ellipse cx="${x}" cy="${y}" rx="${4.3 * grande}" ry="${5.6 * grande}" fill="${TINTA}"/>
    <circle cx="${x + 1.5}" cy="${y - 2}" r="${1.8 * grande}" fill="#fff"/><circle cx="${x - 1.4}" cy="${y + 2.2}" r=".9" fill="#fff" opacity=".8"/>`;
  let cejas = "";
  if (pose === "preocupado") {
    cejas = `<path d="M${lx - 5} ${y - 8} L${lx + 3} ${y - 11.5}" stroke="${TINTA}" stroke-width="2.2" stroke-linecap="round"/>
             <path d="M${rx - 3} ${y - 11.5} L${rx + 5} ${y - 8}" stroke="${TINTA}" stroke-width="2.2" stroke-linecap="round"/>`;
  }
  return ojo(lx) + ojo(rx) + cejas;
}

function boca(pose, x, y) {
  switch (pose) {
    case "saludo": return `<path d="M${x - 5} ${y} Q${x} ${y + 5.5} ${x + 5} ${y}" fill="none" stroke="${TINTA}" stroke-width="2.4" stroke-linecap="round"/>`;
    case "animado": return `<path d="M${x - 6} ${y - 1} Q${x} ${y + 9} ${x + 6} ${y - 1} Z" fill="#7A2E3A"/><path d="M${x - 3} ${y + 3.5} Q${x} ${y + 1.5} ${x + 3} ${y + 3.5} Q${x} ${y + 6.5} ${x - 3} ${y + 3.5}Z" fill="#FF8FA3"/>`;
    case "celebracion": return `<path d="M${x - 8} ${y - 2} Q${x} ${y + 12} ${x + 8} ${y - 2} Z" fill="#7A2E3A"/><path d="M${x - 4} ${y + 4.5} Q${x} ${y + 2} ${x + 4} ${y + 4.5} Q${x} ${y + 8.5} ${x - 4} ${y + 4.5}Z" fill="#FF8FA3"/>`;
    default: return `<path d="M${x - 5} ${y + 2} Q${x - 2.5} ${y - 1} ${x} ${y + 2} Q${x + 2.5} ${y + 5} ${x + 5} ${y + 2}" fill="none" stroke="${TINTA}" stroke-width="2.2" stroke-linecap="round"/>`;
  }
}

function mejillas(lx, rx, y, color = "#FF9DB5") {
  return `<ellipse cx="${lx}" cy="${y}" rx="5.5" ry="3.4" fill="${color}" opacity=".55"/><ellipse cx="${rx}" cy="${y}" rx="5.5" ry="3.4" fill="${color}" opacity=".55"/>`;
}

// Brazos como cápsulas; devuelve [detrás, delante] según la pose.
function brazos(pose, color, borde, cx, cy, ancho) {
  const b = (x1, y1, x2, y2) => `<path d="M${x1} ${y1} L${x2} ${y2}" stroke="${borde}" stroke-width="11" stroke-linecap="round"/>
    <path d="M${x1} ${y1} L${x2} ${y2}" stroke="${color}" stroke-width="8" stroke-linecap="round"/>`;
  const L = cx - ancho, R = cx + ancho;
  switch (pose) {
    case "saludo": return [b(R - 4, cy - 2, R + 12, cy - 22) +
      `<path d="M${R + 17} ${cy - 32} q4 3 3 8 M${R + 21} ${cy - 25} q3 2 2 6" fill="none" stroke="${borde}" stroke-width="2" stroke-linecap="round" opacity=".8"/>`,
      b(L + 4, cy + 4, L - 4, cy + 14)];
    case "animado": return [b(L + 4, cy, L - 10, cy - 12) + b(R - 4, cy, R + 10, cy - 12), ""];
    case "celebracion": return [b(L + 6, cy - 6, L - 2, cy - 28) + b(R - 6, cy - 6, R + 2, cy - 28), ""];
    default: return ["", b(L + 8, cy + 10, cx - 6, cy + 18) + b(R - 8, cy + 10, cx + 6, cy + 18)];
  }
}

function adornos(pose, tam = 120) {
  if (pose === "celebracion") {
    const cols = ["#FFC93C", "#FF7AA2", "#5CC8FF", "#7EDC9A", "#B79CFF"];
    const pts = [[14, 30], [104, 26], [8, 64], [112, 60], [26, 12], [94, 8], [60, 4]];
    return pts.map(([x, y], i) => i % 2
      ? `<path d="M${x} ${y - 5} L${x + 1.6} ${y - 1.6} L${x + 5} ${y} L${x + 1.6} ${y + 1.6} L${x} ${y + 5} L${x - 1.6} ${y + 1.6} L${x - 5} ${y} L${x - 1.6} ${y - 1.6}Z" fill="${cols[i % 5]}"/>`
      : `<rect x="${x - 2}" y="${y - 4}" width="4" height="8" rx="2" fill="${cols[i % 5]}" transform="rotate(${i * 37} ${x} ${y})"/>`).join("");
  }
  if (pose === "animado") {
    return `<path d="M100 30 L102 35 L107 37 L102 39 L100 44 L98 39 L93 37 L98 35Z" fill="#FFC93C"/>
            <path d="M18 40 L19.4 43.6 L23 45 L19.4 46.4 L18 50 L16.6 46.4 L13 45 L16.6 43.6Z" fill="#FFC93C" opacity=".85"/>`;
  }
  if (pose === "preocupado") {
    return `<path d="M98 40 Q103 48 98 52 Q93 48 98 40Z" fill="#8FD3FF" stroke="#5DB3E8" stroke-width="1"/>`;
  }
  return "";
}

const salto = (pose) => (pose === "animado" ? -6 : pose === "celebracion" ? -9 : 0);

function sombraSuelo(pose) {
  const s = salto(pose);
  return `<ellipse cx="60" cy="110" rx="${30 + s * 1.2}" ry="${4.5 + s * .15}" fill="#1B2A3A" opacity="${.16 + s * .006}"/>`;
}

// ---------------- Nubi: una nubecita ----------------
function nubi(pose, tono) {
  const id = "n" + (++_uid), gris = pose === "preocupado", calida = tono === "calida";
  // En la paleta cálida, Nubi es una nube de atardecer (crema y melocotón).
  const c1 = gris ? "#F1F5F9" : "#FFFFFF", c2 = gris ? "#D9E3EC" : calida ? "#FFF1E2" : "#E6F4FF", c3 = gris ? "#AFC0D0" : calida ? "#F2C29A" : "#A9D6F5";
  const borde = gris ? "#A7B8C8" : calida ? "#E3AE85" : "#9CCDEE", brazo = gris ? "#E3EBF2" : calida ? "#FFF3E6" : "#EAF6FF";
  const cuerpo = "M32 100 C18 100 13 84 24 77 C16 64 28 50 42 55 C42 37 66 30 75 44 C87 36 103 48 96 62 C108 67 106 92 90 99 Q60 104 32 100Z";
  const [atras, delante] = brazos(pose, brazo, borde, 60, 80, 36);
  const arcoiris = pose === "celebracion" ? ["#FF8FA3", "#FFC93C", "#7EDC9A", "#5CC8FF"].map((c, i) =>
    `<path d="M${14 + i * 6} 86 A${46 - i * 6} ${46 - i * 6} 0 0 1 ${106 - i * 6} 86" fill="none" stroke="${c}" stroke-width="6" stroke-linecap="round" opacity=".9"/>`).join("") : "";
  return `<defs>
      <radialGradient id="${id}g" cx="38%" cy="30%" r="75%"><stop offset="0" stop-color="${c1}"/><stop offset=".55" stop-color="${c2}"/><stop offset="1" stop-color="${c3}"/></radialGradient>
    </defs>
    ${sombraSuelo(pose)}
    <g transform="translate(0 ${salto(pose)})">
      ${arcoiris}${atras}
      <ellipse cx="47" cy="101" rx="7.5" ry="4.5" fill="${borde}"/><ellipse cx="73" cy="101" rx="7.5" ry="4.5" fill="${borde}"/>
      <path d="${cuerpo}" fill="url(#${id}g)" stroke="${borde}" stroke-width="1.2"/>
      <ellipse cx="50" cy="52" rx="11" ry="5" fill="#fff" opacity=".9" transform="rotate(-22 50 52)"/>
      <ellipse cx="80" cy="50" rx="4" ry="2.2" fill="#fff" opacity=".85" transform="rotate(-30 80 50)"/>
      ${mejillas(43, 79, 82)}${ojos(pose, 51, 71, 73)}${boca(pose, 61, 83)}
      ${delante}
    </g>${adornos(pose)}${gris ? `<path d="M50 112 Q53 118 50 121 Q47 118 50 112Z" fill="#8FD3FF"/>` : ""}`;
}

// ---------------- Canto: un guijarro de río con un mechón de musgo ----------------
function canto(pose) {
  const id = "c" + (++_uid);
  const cuerpo = "M60 46 C88 46 98 66 97 82 C96 98 80 104 60 104 C40 104 24 98 23 82 C22 66 32 46 60 46Z";
  const [atras, delante] = brazos(pose, "#8FC9BD", "#5E9E92", 60, 82, 35);
  const motas = [[40, 90], [83, 72], [76, 95], [35, 70], [88, 86]].map(([x, y]) => `<circle cx="${x}" cy="${y}" r="1.6" fill="#3F7E73" opacity=".28"/>`).join("");
  const flor = `<g transform="translate(66 40)">${[0, 72, 144, 216, 288].map(a => `<ellipse cx="0" cy="-4.2" rx="2.6" ry="4" fill="#fff" transform="rotate(${a})"/>`).join("")}<circle r="2.4" fill="#FFC93C"/></g>`;
  return `<defs>
      <radialGradient id="${id}g" cx="36%" cy="28%" r="80%"><stop offset="0" stop-color="#D8F2EC"/><stop offset=".5" stop-color="#9FD6CA"/><stop offset="1" stop-color="#5FA698"/></radialGradient>
      <radialGradient id="${id}m" cx="40%" cy="30%" r="70%"><stop offset="0" stop-color="#A8E28F"/><stop offset="1" stop-color="#4E9A4A"/></radialGradient>
    </defs>
    ${sombraSuelo(pose)}
    <g transform="translate(0 ${salto(pose)})">
      ${atras}
      <ellipse cx="47" cy="103" rx="7.5" ry="4.2" fill="#5E9E92"/><ellipse cx="73" cy="103" rx="7.5" ry="4.2" fill="#5E9E92"/>
      <path d="${cuerpo}" fill="url(#${id}g)" stroke="#5E9E92" stroke-width="1.2"/>
      ${motas}
      <path d="M44 50 C46 40 56 37 62 41 C68 36 78 40 77 49 C70 47 52 47 44 50Z" fill="url(#${id}m)"/>
      ${flor}
      <ellipse cx="44" cy="60" rx="9" ry="4.5" fill="#fff" opacity=".7" transform="rotate(-25 44 60)"/>
      ${mejillas(41, 79, 85)}${ojos(pose, 50, 70, 76)}${boca(pose, 60, 86)}
      ${delante}
    </g>${adornos(pose)}`;
}

// ---------------- Lumi: una luciérnaga cuya luz crece con la racha ----------------
function lumi(pose) {
  const id = "l" + (++_uid);
  const brillo = { saludo: .75, animado: .95, celebracion: 1, preocupado: .28 }[pose];
  const [atras, delante] = brazos(pose, "#B9AEF7", "#8577DA", 60, 80, 31);
  const antena = (x1, x2) => `<path d="M${x1} 48 Q${x1 + (x2 - x1) * .3} 30 ${x2} 26" fill="none" stroke="#6E60C8" stroke-width="2.6" stroke-linecap="round"/>
    <circle cx="${x2}" cy="26" r="7" fill="#FFE27A" opacity="${brillo * .45}" filter="url(#${id}b)"/><circle cx="${x2}" cy="26" r="4" fill="#FFD84D"/>`;
  return `<defs>
      <radialGradient id="${id}g" cx="38%" cy="28%" r="78%"><stop offset="0" stop-color="#EDEAFF"/><stop offset=".5" stop-color="#BDB2F6"/><stop offset="1" stop-color="#7F70D8"/></radialGradient>
      <radialGradient id="${id}v" cx="50%" cy="40%" r="60%"><stop offset="0" stop-color="#FFFBE0"/><stop offset=".6" stop-color="#FFE27A"/><stop offset="1" stop-color="#FFC93C"/></radialGradient>
      <filter id="${id}b" x="-80%" y="-80%" width="260%" height="260%"><feGaussianBlur stdDeviation="5"/></filter>
    </defs>
    ${sombraSuelo(pose)}
    <g transform="translate(0 ${salto(pose)})">
      ${atras}
      <ellipse cx="36" cy="56" rx="15" ry="9" fill="#fff" opacity=".7" stroke="#C9C1FA" transform="rotate(-30 36 56)"/>
      <ellipse cx="84" cy="56" rx="15" ry="9" fill="#fff" opacity=".7" stroke="#C9C1FA" transform="rotate(30 84 56)"/>
      ${antena(52, 44)}${antena(68, 76)}
      <ellipse cx="49" cy="103" rx="7" ry="4.2" fill="#8577DA"/><ellipse cx="71" cy="103" rx="7" ry="4.2" fill="#8577DA"/>
      <ellipse cx="60" cy="96" rx="26" ry="12" fill="#FFE27A" opacity="${brillo * .8}" filter="url(#${id}b)"/>
      <circle cx="60" cy="74" r="31" fill="url(#${id}g)" stroke="#8577DA" stroke-width="1.2"/>
      <path d="M38 88 Q60 108 82 88 Q76 102 60 104 Q44 102 38 88Z" fill="url(#${id}v)" opacity="${.35 + brillo * .65}"/>
      <ellipse cx="47" cy="56" rx="9" ry="4.5" fill="#fff" opacity=".85" transform="rotate(-28 47 56)"/>
      ${mejillas(41, 79, 80)}${ojos(pose, 50, 70, 70)}${boca(pose, 60, 80)}
      ${delante}
    </g>${adornos(pose)}`;
}

const PERSONAJES = { nubi, canto, lumi };
function personaje(nombre, pose, tam, estilo = "", tono = "fresca") {
  return `<svg width="${tam}" height="${tam}" viewBox="0 0 120 124" style="overflow:visible;${estilo}">${PERSONAJES[nombre](pose, tono)}</svg>`;
}
