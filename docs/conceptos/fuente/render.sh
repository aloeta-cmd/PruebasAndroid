#!/bin/zsh
# Renderiza una maqueta a PNG con Chrome headless (una instancia a la vez, sin servidor).
# Uso: ./render.sh a-jardin.html hoy ../a-hoy.png
set -e
cd "$(dirname "$0")"
CHROME="/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"
PERFIL="${TMPDIR:-/tmp}/chrome-maquetas-$$"
nice -n 10 "$CHROME" --headless=new --disable-gpu --hide-scrollbars --no-first-run --allow-file-access-from-files \
  --user-data-dir="$PERFIL" --force-device-scale-factor=2.5 --window-size=412,915 \
  --virtual-time-budget=1500 --screenshot="$3" "file://$PWD/$1#$2" >/dev/null 2>&1
rm -rf "$PERFIL"
