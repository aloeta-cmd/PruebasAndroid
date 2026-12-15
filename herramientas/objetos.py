#!/usr/bin/env python3
"""Genera los objetos de «vinilo» PROVISIONALES: core/ui/src/main/res/drawable/objeto_*.xml

Uso:  python3 herramientas/objetos.py
Cuando llegue el objeto definitivo (Blender), se guarda como drawable-nodpi/objeto_<nombre>.webp y se
quita su línea de OBJETOS. El código de la app no cambia: solo conoce el nombre del recurso.
También genera los iconos de la barra inferior (ic_campamento*, ic_cumbres*), que son de un solo color.
"""
import pathlib
import re

RAIZ = pathlib.Path(__file__).resolve().parent.parent
SIMBOLOS = RAIZ / "herramientas/simbolos"
SALIDA = RAIZ / "core/ui/src/main/res/drawable"

# Siluetas propias, en una cuadrícula de 64×64.
PROPIAS = {
    "gota": ["M32 5C32 5 12 27 12 40a20 20 0 0 0 40 0C52 27 32 5 32 5Z"],
    "libro": ["M32 19C25 12 14 11 5 13V49C15 47 25 48 32 54Z", "M32 19C39 12 50 11 59 13V49C49 47 39 48 32 54Z"],
    "piedras": ["M8 49a24 9 0 1 0 48 0a24 9 0 1 0 -48 0Z", "M15 33a17 8 0 1 0 34 0a17 8 0 1 0 -34 0Z", "M22 18a10 7 0 1 0 20 0a10 7 0 1 0 -20 0Z"],
    "zapatilla": ["M7 20C8 15 14 15 16 19C19 25 25 24 28 18C29 16 32 16 33 18C37 26 43 30 50 31C57 32 60 36 60 43H6C4 35 5 27 7 20Z",
                  "M5 45H60C61 51 58 54 53 54H12C7 54 4 51 5 45Z"],
    "muela": ["M32 15C26 8 11 8 10 23C9 34 16 37 17 47C18 59 26 59 27 49C28 43 29 41 32 41C35 41 36 43 37 49C38 59 46 59 47 47C48 37 55 34 54 23C53 8 38 8 32 15Z"],
    "luna": ["M38 7A26 26 0 1 0 57 43A22 22 0 0 1 38 7Z"],
}

AZUL, CORAL, VERDEAGUA = ("8FDBFF", "2AA7E0", "1272A8"), ("FFB59B", "F0714A", "B9431F"), ("7FE9DA", "18A594", "0B6A60")
LILA, INDIGO, ROSA = ("CDBEFF", "8668DC", "5A3FAE"), ("9FB4FF", "4C63C9", "2C3E94"), ("FFC0D6", "E76A9B", "A12A5C")
ORO, VERDE, ROJO = ("FFE38F", "F2B01E", "A96A00"), ("A5EBAF", "35AE5C", "14713A"), ("FFA9A0", "E5483C", "9E211A")
HIELO, LLAMA = ("FFFFFF", "CFE6F3", "7FA9C2"), ("FFD27A", "FF7A3D", "C23A12")

# nombre del objeto: (silueta, colores claro/medio/oscuro)
OBJETOS = {
    # Hábitos
    "gota": ("gota", AZUL), "libro": ("libro", CORAL), "zapatilla": ("zapatilla", VERDEAGUA), "piedras": ("piedras", LILA),
    "muela": ("muela", HIELO), "luna": ("luna", INDIGO), "ensalada": ("rice_bowl", VERDE), "cama": ("bed", INDIGO),
    "pesa": ("fitness_center", ROJO), "caminata": ("hiking", VERDE), "musica": ("music_note", ROSA), "pluma": ("stylus", AZUL),
    "escoba": ("mop", ORO), "pastilla": ("pill", ROJO), "brote": ("potted_plant", VERDE), "sin_humo": ("smoke_free", CORAL),
    "banderin": ("flag", VERDEAGUA), "manzana": ("nutrition", ROJO), "crema": ("sanitizer", AZUL), "paleta": ("palette", CORAL),
    "cerebro": ("neurology", ROSA), "manos": ("folded_hands", ORO), "libreta": ("book_2", LILA), "sol": ("sunny", ORO),
    # Comunes e insignias
    "llama": ("local_fire_department", LLAMA), "trofeo": ("trophy", ORO), "montana": ("landscape", AZUL), "corona": ("crown", ORO),
    "estrella": ("star", ORO), "estrellas": ("stars", LILA), "diana": ("target", ROJO), "puzle": ("extension", VERDE), "huellas": ("footprint", VERDEAGUA),
}

NAVEGACION = {"ic_campamento": "camping0", "ic_campamento_lleno": "camping", "ic_cumbres": "landscape0", "ic_cumbres_lleno": "landscape"}

AVISO = "<!-- Generado por herramientas/objetos.py. No editar a mano. -->\n"


def simbolo(nombre):
    """El trazado de un Material Symbol (su cuadrícula va de 0 a 960 en x y de -960 a 0 en y)."""
    return re.search(r'<path d="([^"]+)"', (SIMBOLOS / f"{nombre}.svg").read_text()).group(1)


def objeto(silueta, colores):
    claro, medio, oscuro = colores
    if silueta in PROPIAS:
        trazos, lado, arriba, canto = PROPIAS[silueta], 64, 0, 2.6
    else:
        trazos, lado, arriba, canto = [simbolo(silueta)], 960, -960, 36
    x = lambda f: round(lado * f, 1)
    y = lambda f: round(arriba + lado * f, 1)
    degradado = f"""<aapt:attr name="android:fillColor"><gradient android:type="linear" android:startX="{x(.25)}" android:startY="{y(.08)}" android:endX="{x(.7)}" android:endY="{y(.95)}">
                <item android:offset="0" android:color="#{claro}" /><item android:offset="0.5" android:color="#{medio}" /><item android:offset="1" android:color="#{lerp(medio, oscuro, .45)}" />
            </gradient></aapt:attr>"""
    brillo = f"""<aapt:attr name="android:fillColor"><gradient android:type="radial" android:centerX="{x(.34)}" android:centerY="{y(.24)}" android:gradientRadius="{x(.34)}">
                <item android:offset="0" android:color="#99FFFFFF" /><item android:offset="1" android:color="#00FFFFFF" />
            </gradient></aapt:attr>"""
    margen = x(.04)
    capas = [f'        <group android:translateY="{canto}">'] + [f'            <path android:fillColor="#{oscuro}" android:pathData="{t}" />' for t in trazos] + ["        </group>"]
    for t in trazos:
        capas += [f'        <path android:pathData="{t}">{degradado}</path>', f'        <path android:pathData="{t}">{brillo}</path>']
    return (AVISO + '<vector xmlns:android="http://schemas.android.com/apk/res/android" xmlns:aapt="http://schemas.android.com/aapt"\n'
            f'    android:width="64dp" android:height="64dp" android:viewportWidth="{lado}" android:viewportHeight="{lado}">\n'
            f'    <group android:translateY="{-arriba - margen / 2}">\n' + "\n".join(capas) + "\n    </group>\n</vector>\n")


def lerp(a, b, f):
    return "".join(f"{round(int(a[i:i+2], 16) * (1 - f) + int(b[i:i+2], 16) * f):02X}" for i in (0, 2, 4))


def icono(silueta):
    return (AVISO + '<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="24dp" android:height="24dp" android:viewportWidth="960" android:viewportHeight="960">\n'
            f'    <group android:translateY="960"><path android:fillColor="#FFFFFF" android:pathData="{simbolo(silueta)}" /></group>\n</vector>\n')


SALIDA.mkdir(parents=True, exist_ok=True)
for viejo in SALIDA.glob("objeto_*.xml"):
    viejo.unlink()
for nombre, (silueta, colores) in OBJETOS.items():
    (SALIDA / f"objeto_{nombre}.xml").write_text(objeto(silueta, colores))
for nombre, silueta in NAVEGACION.items():
    (SALIDA / f"{nombre}.xml").write_text(icono(silueta))
print(f"{len(OBJETOS)} objetos y {len(NAVEGACION)} iconos en {SALIDA.relative_to(RAIZ)}")
