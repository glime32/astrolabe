"""Textures du menu en roue : fonds (paysage d'Astra), cadran en 24 positions, reflet."""
import sys
from pathlib import Path
from math import radians, cos, sin, hypot, atan2

PROJET = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(PROJET / 'design-final/tools'))
from fonds import *

GUI = PROJET / 'plugin/src/main/resources/pack/gui'
CX, CY, RHO = 240, 122, 92
FX, FY, FW, FH = 14, 58, 134, 104
ANGLES = 24
FACE = '#0b1625'
TRAME = ((0, 8, 2, 10), (12, 4, 14, 6), (3, 11, 1, 9), (15, 7, 13, 5))


def sauve(nom, im):
    im.save(GUI / f'{nom}.png', optimize=True)


def voile(p):
    """Ombre en paliers derrière la liste, pour lire les noms par-dessus les montagnes."""
    for y in range(CY - 110, CY + 110):
        for x in range(CX, CX + RHO + 150):
            r = hypot(x - CX, y - CY)
            t = abs(atan2(y - CY, x - CX))
            if r < 70 or t > radians(58):
                continue
            ft = 1 - (t / radians(58)) ** 2
            fr = min(1, (r - 70) / 8, (RHO + 150 - r) / 60)
            v = 170 * ft * fr / 34
            a = (int(v) + (16 * (v % 1) > TRAME[y % 4][x % 4] + .5)) * 34
            if a:
                p.p(x, y, (6, 12, 22, a))


def fond(homes):
    t = paysage(homes)
    p = Toile(480, 270)
    p.prisme(FX - 1, FY - 1, FW + 2, FH + 2, 4, (5, 10, 19, 235))
    p.prisme(FX, FY, FW, FH, 3, (19, 30, 44, 255))
    p.prisme(FX + 1, FY + 1, FW - 2, FH - 2, 2, (12, 22, 36, 255))
    p.r(FX + 6, FY, 26, 1, OR3)
    p.r(FX + 8, FY + 36, FW - 16, 1, '#5d4330')
    p.r(FX + 8, FY + 36, 10, 1, OR2)
    voile(p)
    for y in (59, 179):
        p.prisme(152, y + 1, 39, 14, 3, (8, 15, 27, 215))
    x0, x1 = CX + RHO - 22, CX + RHO + 118
    for x in range(x0, x1):
        a = 230 if x < x1 - 40 else int(230 * (x1 - x) / 40)
        p.r(x, CY - 9, 1, 18, (14, 40, 49, a))
        b = 255 if x < x1 - 50 else int(255 * (x1 - x) / 50)
        p.p(x, CY - 10, (188, 124, 61, b))
        p.p(x, CY + 9, (77, 48, 37, b))
    p.poly(OR4, CX + 67, CY - 4, CX + 72, CY, CX + 67, CY + 4)
    p.poly(OR2, CX + 67, CY, CX + 72, CY, CX + 67, CY + 4)
    actif = 192 if homes else 72
    p.r(155, actif, 33, 1, OR3)
    p.r(165, actif, 13, 1, OR5)
    p.carreau(171, actif, 1, OR4)
    t.placer(p, 80, 45)
    sauve('fond_homes' if homes else 'fond_mondes', t.im)


def cadran(k):
    t = Toile(136, 136)
    c = 68
    for r, col in ((66, NOIR), (65, OR0), (64, OR2), (63, OR4), (62, OR2), (61, OR1), (60, FACE)):
        t.d.ellipse([c - r, c - r, c + r, c + r], fill=col)
    for j in range(60):
        a = j * 6 + k
        if j % 2 == 0:
            t.l(OR3, *point(c, c, a + 90, 58), *point(c, c, a + 90, 52))
            t.p(*point(c, c, a + 90, 49), OR1)
        else:
            t.l('#46566a', *point(c, c, a + 90, 58), *point(c, c, a + 90, 55))
    t.d.ellipse([c - 46, c - 46, c + 46, c + 46], outline=OR1)
    t.d.ellipse([c - 45, c - 45, c + 45, c + 45], outline='#162638')
    for j in range(15):
        a = j * 24 + k
        t.l('#1d3044', *point(c, c, a + 90, 27), *point(c, c, a + 90, 43))
        t.carreau(*point(c, c, a + 90, 36), 1, '#2b4357')
    for r, col in ((25, OR0), (24, OR2), (23, '#2a1f17'), (22, '#08111c')):
        t.d.ellipse([c - r, c - r, c + r, c + r], fill=col)
    for j in range(4):
        t.sertir(*point(c, c, j * 90 + 45, 62), 2)
    sauve(f'cadran_{k}', t.im)


def eclat(i, n=8):
    """L'éclat doré qui fait le tour du centre quand un objet arrive."""
    t = Toile(68, 68)
    c, v = 34, i / (n - 1)
    r = 17 + 13 * v
    a = int(235 * (1 - v) + 20)
    t.d.ellipse([c - r, c - r, c + r, c + r], outline=(255, 223, 136, a // 2))
    for j in range(8):
        x, y = point(c, c, j * 45 + 25 * i, r)
        taille = 3 if v < .5 else 2 if v < .8 else 1
        for d in range(-taille, taille + 1):
            t.p(x + d, y, (255, 241, 177, a))
            t.p(x, y + d, (255, 241, 177, a))
        t.p(x, y, (255, 255, 240, min(255, a + 20)))
    sauve(f'eclat_{i}', t.im)


def reflet():
    t = Toile(9, 16)
    for y in range(16):
        x = (15 - y) // 3
        t.r(x, y, 4, 1, (170, 240, 230, 70))
        t.p(x + 1, y, (220, 255, 245, 110))
    sauve('reflet', t.im)


fond(False)
fond(True)
for k in range(ANGLES):
    cadran(k)
for i in range(8):
    eclat(i)
reflet()
print(GUI)
