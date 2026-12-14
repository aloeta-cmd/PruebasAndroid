#!/bin/zsh
# Renderiza una maqueta a PNG con Chrome headless (una instancia a la vez, sin servidor).
# Uso: ./render.sh archivo.html ancla salida.png [ancho alto escala]
set -e
cd "$(dirname "$0")"
CHROME="/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"
PERFIL="${TMPDIR:-/tmp}/chrome-ronda2-$$"
W=${4:-412}; H=${5:-915}; S=${6:-2.5}
nice -n 10 "$CHROME" --headless=new --disable-gpu --hide-scrollbars --no-first-run --allow-file-access-from-files \
  --user-data-dir="$PERFIL" --force-device-scale-factor=$S --window-size=$W,$H \
  --virtual-time-budget=1500 --screenshot="$3" "file://$PWD/$1#$2" >/dev/null 2>&1
rm -rf "$PERFIL"
