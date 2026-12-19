#!/usr/bin/env python3
"""Avance de chaque texture d'objet et de bloc quand la police la dessine en 16 px de haut.

Le jeu mesure un glyphe jusqu'à sa dernière colonne non transparente : une fusée est bien
plus étroite que 16 px. Lit le client 26.3 du cache de Modrinth, écrit
plugin/src/main/resources/largeurs-objet.txt (une ligne par texture : item/nom ou block/nom, avance).
"""
import zipfile
from io import BytesIO
from pathlib import Path
from PIL import Image

ici = Path(__file__).resolve().parent.parent
jar = Path.home() / ".local/share/ModrinthApp/meta/versions/26.3-0.19.5/26.3-0.19.5.jar"
sortie = ici / "plugin/src/main/resources/largeurs-objet.txt"

lignes = []
with zipfile.ZipFile(jar) as z:
    for nom in sorted(z.namelist()):
        for dossier in ("item", "block"):
            prefixe = f"assets/minecraft/textures/{dossier}/"
            if nom.startswith(prefixe) and nom.endswith(".png") and "/" not in nom[len(prefixe):]:
                alpha = Image.open(BytesIO(z.read(nom))).convert("RGBA").getchannel("A")
                boite = alpha.getbbox()
                larg = boite[2] if boite else 0
                lignes.append(f"{dossier}/{nom[len(prefixe):-4]} {int(.5 + larg * 16 / alpha.height) + 1}\n")
sortie.write_text("".join(lignes))
print(len(lignes), "textures ->", sortie)
