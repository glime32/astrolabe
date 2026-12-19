"""Bannière du README : le paysage, la roue prise sur une vraie image du jeu, le nom à gauche.

    banniere.py IMAGE_4K NOM SORTIE.png
IMAGE_4K : une image du film en 3840 × 2160, interface à l'échelle 8 (tools/essai-en-jeu.sh 8).
"""
import sys
from pathlib import Path
from PIL import Image, ImageDraw

PROJET = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(PROJET / 'design-final/tools'))
from fonds import paysage
from pixel import ligne_mc

image, nom, sortie = sys.argv[1], sys.argv[2], sys.argv[3]
HAUT, H, ECHELLE = 25, 200, 3

jeu = Image.open(image).convert('RGBA').resize((480, 270), Image.Resampling.NEAREST)
fond = paysage(False).im.crop((80, 45 + HAUT, 560, 45 + HAUT + H))

masque = Image.new('L', (480, 270), 255)
d = ImageDraw.Draw(masque)
for zone in ((10, 54, 152, 166), (150, 58, 193, 77), (150, 178, 193, 197), (205, 199, 275, 221)):
    d.rectangle(zone, 0)
fond.paste(jeu.crop((0, HAUT, 480, HAUT + H)), (0, 0), masque.crop((0, HAUT, 480, HAUT + H)))


def ecrire(texte, x, y, couleur, taille):
    ombre = tuple(c // 4 for c in couleur[:3]) + (255,)
    fond.alpha_composite(ligne_mc(texte, ombre, taille=taille), (x + taille, y + taille))
    fond.alpha_composite(ligne_mc(texte, couleur, taille=taille), (x, y))


ecrire(nom, 18, 62, (255, 223, 136, 255), 3)
ecrire('A dial menu to travel', 20, 104, (226, 232, 240, 255), 1)
ecrire('between worlds and homes', 20, 115, (226, 232, 240, 255), 1)
ecrire('Paper 26.3  ·  Java 25  ·  MIT', 20, 131, (138, 154, 176, 255), 1)
fond.resize((480 * ECHELLE, H * ECHELLE), Image.Resampling.NEAREST).save(sortie, optimize=True)
