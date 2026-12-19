#!/usr/bin/env python3
"""Avance (en pixels de GUI) de chaque caractère de la police par défaut de Minecraft.

Lit ascii.png et accented.png extraits du client, écrit plugin/src/main/resources/largeurs.txt
(une ligne par caractère : code hexadécimal, avance).
"""
import json
import struct
import sys
import zlib
from pathlib import Path

ici = Path(__file__).resolve().parent.parent
mc = ici / "references/minecraft/x/assets/minecraft"
sortie = ici / "plugin/src/main/resources/largeurs.txt"


def lire_png(chemin):
    data = chemin.read_bytes()
    pos, idat, plte, trns = 8, b"", None, None
    while pos < len(data):
        n, typ = struct.unpack(">I4s", data[pos:pos + 8])
        corps = data[pos + 8:pos + 8 + n]
        if typ == b"IHDR":
            w, h, prof, coul = struct.unpack(">IIBB", corps[:10])
        elif typ == b"PLTE":
            plte = corps
        elif typ == b"tRNS":
            trns = corps
        elif typ == b"IDAT":
            idat += corps
        pos += n + 12
    if coul != 3:
        sys.exit(f"{chemin.name} : seul le PNG à palette est lu (type {coul})")
    brut = zlib.decompress(idat)
    par_ligne = (w * prof + 7) // 8
    lignes, prec, i = [], bytearray(par_ligne), 0
    for _ in range(h):
        filtre, ligne = brut[i], bytearray(brut[i + 1:i + 1 + par_ligne])
        i += 1 + par_ligne
        for k in range(par_ligne):
            a = ligne[k - 1] if k else 0
            b = prec[k]
            c = prec[k - 1] if k else 0
            if filtre == 1:
                ligne[k] = (ligne[k] + a) & 255
            elif filtre == 2:
                ligne[k] = (ligne[k] + b) & 255
            elif filtre == 3:
                ligne[k] = (ligne[k] + (a + b) // 2) & 255
            elif filtre == 4:
                p = a + b - c
                pa, pb, pc = abs(p - a), abs(p - b), abs(p - c)
                ligne[k] = (ligne[k] + (a if pa <= pb and pa <= pc else b if pb <= pc else c)) & 255
        prec = ligne
        indices = []
        for x in range(w):
            bit = x * prof
            octet = ligne[bit // 8]
            indices.append((octet >> (8 - prof - bit % 8)) & ((1 << prof) - 1))
        lignes.append(indices)
    alpha = lambda idx: trns[idx] if trns and idx < len(trns) else 255
    return w, h, [[alpha(v) > 0 for v in l] for l in lignes]


def avances(fichier, chars, cw, ch, hauteur):
    w, h, px = lire_png(mc / "textures/font" / fichier)
    res = {}
    for r, ligne in enumerate(chars):
        for k, car in enumerate(ligne):
            if car == "\0" or car in res:
                continue
            larg = 0
            for x in range(cw - 1, -1, -1):
                if any(px[r * ch + y][k * cw + x] for y in range(ch)):
                    larg = x + 1
                    break
            res[car] = round(larg * hauteur / ch) + 1
    return res


defaut = json.loads((mc / "font/include/default.json").read_text())
fournis = {p["file"].split("/")[-1]: p for p in defaut["providers"]}
table = avances("accented.png", fournis["accented.png"]["chars"], 9, 12, 12)
table.update(avances("ascii.png", fournis["ascii.png"]["chars"], 8, 8, 8))
table[" "] = 4
sortie.parent.mkdir(parents=True, exist_ok=True)
sortie.write_text("".join(f"{ord(c):x} {a}\n" for c, a in sorted(table.items(), key=lambda e: ord(e[0]))))
print(len(table), "caractères ->", sortie)
