// Set propio de 6 hábitos: mismas siluetas en dos acabados (vinilo provisional y sello de tinta).
const SILUETA = {
  agua:   ['M32 5C32 5 12 27 12 40a20 20 0 0 0 40 0C52 27 32 5 32 5Z'],
  leer:   ['M32 19C25 12 14 11 5 13V49C15 47 25 48 32 54Z','M32 19C39 12 50 11 59 13V49C49 47 39 48 32 54Z'],
  calma:  ['M8 49a24 9 0 1 0 48 0a24 9 0 1 0 -48 0Z','M15 33a17 8 0 1 0 34 0a17 8 0 1 0 -34 0Z','M22 18a10 7 0 1 0 20 0a10 7 0 1 0 -20 0Z'],
  correr: ['M7 20C8 15 14 15 16 19C19 25 25 24 28 18C29 16 32 16 33 18C37 26 43 30 50 31C57 32 60 36 60 43H6C4 35 5 27 7 20Z','M5 45H60C61 51 58 54 53 54H12C7 54 4 51 5 45Z'],
  diente: ['M32 15C26 8 11 8 10 23C9 34 16 37 17 47C18 59 26 59 27 49C28 43 29 41 32 41C35 41 36 43 37 49C38 59 46 59 47 47C48 37 55 34 54 23C53 8 38 8 32 15Z'],
  luna:   ['M38 7A26 26 0 1 0 57 43A22 22 0 0 1 38 7Z'],
};
const COLOR = { agua:['#8FDBFF','#2AA7E0','#1272A8'], leer:['#FFB59B','#F0714A','#B9431F'], calma:['#CDBEFF','#8668DC','#5A3FAE'],
  correr:['#7FE9DA','#18A594','#0B6A60'], diente:['#FFFFFF','#CFE6F3','#88AFC6'], luna:['#9FB4FF','#4C63C9','#2C3E94'] };
let nId = 0;
function vinilo(n, t=64) {
  const [c,m,o]=COLOR[n], id='v'+(nId++);
  const capas = SILUETA[n].map((d,i)=>`<path d="${d}" fill="url(#${id}g)"/><path d="${d}" fill="url(#${id}b)"/>`).join('');
  return `<svg width="${t}" height="${t}" viewBox="0 0 64 68" style="overflow:visible"><defs>
   <radialGradient id="${id}g" cx=".34" cy=".2" r=".95"><stop offset="0" stop-color="${c}"/><stop offset=".55" stop-color="${m}"/><stop offset="1" stop-color="${o}"/></radialGradient>
   <radialGradient id="${id}b" cx=".3" cy=".2" r=".32"><stop offset="0" stop-color="#fff" stop-opacity=".75"/><stop offset="1" stop-color="#fff" stop-opacity="0"/></radialGradient>
   <filter id="${id}s" x="-30%" y="-30%" width="160%" height="170%"><feDropShadow dx="0" dy="3" stdDeviation="2.4" flood-color="#0B2B45" flood-opacity=".3"/></filter></defs>
   <g filter="url(#${id}s)" stroke="${m}" stroke-width="2.5" stroke-linejoin="round">${capas}</g></svg>`;
}
const relleno = (n,t=32,c='currentColor',hueco='#fff') => `<svg width="${t}" height="${t}" viewBox="0 0 64 64" fill="${c}" stroke="${hueco}" stroke-width="2.5" stroke-linejoin="round">${SILUETA[n].map(d=>`<path d="${d}"/>`).join('')}</svg>`;
// Sello: borde dentado + silueta, girado y con tinta irregular.
function sello(n, t, color, giro, hecho) {
  const dientes = Array.from({length:72},(_,i)=>{const a=i*Math.PI/36,r=i%2?45:48.5;return `${50+r*Math.cos(a)},${50+r*Math.sin(a)}`}).join(' ');
  if(!hecho) return `<svg width="${t}" height="${t}" viewBox="0 0 100 100"><circle cx="50" cy="50" r="45" fill="none" stroke="#9DB6C9" stroke-width="2" stroke-dasharray="5 6"/><g transform="translate(24 24) scale(.82)" fill="none" stroke="#6B8BA3" stroke-width="3.2" stroke-linejoin="round">${SILUETA[n].map(d=>`<path d="${d}"/>`).join('')}</g></svg>`;
  return `<svg width="${t}" height="${t}" viewBox="0 0 100 100" style="transform:rotate(${giro}deg);overflow:visible"><g filter="url(#tinta)"><polygon points="${dientes}" fill="${color}"/><circle cx="50" cy="50" r="39" fill="none" stroke="#fff" stroke-width="1.8"/><g transform="translate(24 24) scale(.82)" fill="#fff" stroke="${color}" stroke-width="2.6" stroke-linejoin="round">${SILUETA[n].map(d=>`<path d="${d}"/>`).join('')}</g></g></svg>`;
}
