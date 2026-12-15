#!/usr/bin/env python3
"""Genera los iconos de la barra inferior (ic_campamento*, ic_cumbres*) a partir de Material Symbols.

Uso:  python3 herramientas/iconos_barra.py
Los objetos en 3D (objeto_*.webp) los prepara herramientas/mascota.py.
"""
import pathlib
import re

RAIZ = pathlib.Path(__file__).resolve().parent.parent
SIMBOLOS = RAIZ / "herramientas/simbolos"
SALIDA = RAIZ / "core/ui/src/main/res/drawable"

NAVEGACION = {"ic_campamento": "camping0", "ic_campamento_lleno": "camping", "ic_cumbres": "landscape0", "ic_cumbres_lleno": "landscape"}

AVISO = "<!-- Generado por herramientas/iconos_barra.py. No editar a mano. -->\n"


def simbolo(nombre):
    """El trazado de un Material Symbol (su cuadrícula va de 0 a 960 en x y de -960 a 0 en y)."""
    return re.search(r'<path d="([^"]+)"', (SIMBOLOS / f"{nombre}.svg").read_text()).group(1)


def icono(silueta):
    return (AVISO + '<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="24dp" android:height="24dp" android:viewportWidth="960" android:viewportHeight="960">\n'
            f'    <group android:translateY="960"><path android:fillColor="#FFFFFF" android:pathData="{simbolo(silueta)}" /></group>\n</vector>\n')


for nombre, silueta in NAVEGACION.items():
    (SALIDA / f"{nombre}.xml").write_text(icono(silueta))
