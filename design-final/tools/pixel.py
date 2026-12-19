from PIL import Image, ImageDraw, ImageFilter
from pathlib import Path
from math import sin, cos, pi, radians, atan2, hypot, floor
import json
from functools import lru_cache

RACINE = Path(__file__).resolve().parents[1]
CLIENT = RACINE.parent/'references/minecraft/x/assets/minecraft'
NUIT, NOIR, OMBRE = '#080f1c','#050a13','#11172a'
ENCRE, FOND, CUIR, ACIER = '#101e32','#13263b','#1c3248','#324860'
CRAIE, NEIGE, BLEU, SOURD = '#fff2cd','#f4f3e7','#c1d5df','#8da9be'
OR0,OR1,OR2,OR3,OR4,OR5 = '#4d3025','#84512e','#bc7c3d','#ebb95d','#ffdf88','#fff1b1'
EAU0,EAU1,EAU2,EAU3,EAU4 = '#123b45','#175963','#208789','#4fc9b5','#aaf4cf'
ROSE, RUBIS = '#f6997b','#9c4141'
AUCUN = (0,0,0,0)

class Toile:
    def __init__(self,w,h,c=AUCUN):
        self.im = Image.new("RGBA",(w,h),c)
        self.w,self.h = w,h
        self.d = ImageDraw.Draw(self.im)
    def p(self,x,y,c):
        self.d.point((x,y),c)
    def r(self,x,y,w,h,c):
        if w>0 and h>0:
            self.d.rectangle((x,y,x+w-1,y+h-1),c)
    def l(self,c,*xy,k=1):
        self.d.line(xy,c,k)
    def poly(self,c,*xy):
        self.d.polygon(xy,c)
    def rond(self,c,x,y,r,plein=False):
        self.d.ellipse((x-r,y-r,x+r,y+r),fill=c if plein else None,outline=c)
    def prisme(self,x,y,w,h,d,c):
        r,b=x+w-1,y+h-1
        self.poly(c,x+d,y,r-d,y,r,y+d,r,b-d,r-d,b,x+d,b,x,b-d,x,y+d)
    def carreau(self,x,y,r,c):
        self.poly(c,x,y-r,x+r,y,x,y+r,x-r,y)
    def placer(self,objet,x=0,y=0):
        self.im.alpha_composite(objet.im if isinstance(objet,Toile) else objet,(x,y))
    def motif(self,x,y,lignes,palette,sx=1,sy=1):
        for j,s in enumerate(lignes):
            for i,ch in enumerate(s):
                if ch in palette:
                    self.p(x+i*sx,y+j*sy,palette[ch])
    def sertir(self,x,y,r=3):
        for i,col in enumerate((OR0,OR3,EAU0,EAU2,EAU3)):
            if r>=i: self.carreau(x,y,r-i,col)
        if r>=2: self.p(x,y-1,EAU4)
    def contour(self,c=NOIR):
        masque = self.im.getchannel('A').filter(ImageFilter.MaxFilter(3))
        dos = Image.new("RGBA",self.im.size,c)
        dos.putalpha(masque)
        dos.alpha_composite(self.im)
        self.im = dos
        self.d = ImageDraw.Draw(self.im)
        return self

def point(x,y,deg,r):
    a=radians(deg)
    return (round(x+r*sin(a)),round(y-r*cos(a)))

def demi(v):
    return int(floor(v+0.5))

@lru_cache(maxsize=1)
def caracteres():
    bloc = json.loads((CLIENT/'font/include/default.json').read_text())
    police = {}
    for planche in bloc['providers']:
        fichier = CLIENT/'textures'/planche['file'].split(':')[-1]
        alpha = Image.open(fichier).convert('RGBA').getchannel('A')
        dx = alpha.width//len(planche['chars'][0])
        dy = alpha.height//len(planche['chars'])
        for j,ligne in enumerate(planche['chars']):
            for i,car in enumerate(ligne):
                if car in police or car == '\x00': continue
                m=alpha.crop((i*dx,j*dy,(i+1)*dx,(j+1)*dy))
                if m.getbbox():
                    police[car]=(m,m.getbbox()[2]+1,7-planche['ascent'])
    return police

def largeur(chaine,gras=False):
    return sum(4 if c==' ' else caracteres()[c][1]+int(gras) for c in chaine)-1

@lru_cache(maxsize=1024)
def ligne_mc(chaine,couleur,gras=False,taille=1):
    w=largeur(chaine,gras)
    im=Image.new('RGBA',(w,13))
    x=0
    for c in chaine:
        if c==' ':
            x+=4
        else:
            forme,avance,dy=caracteres()[c]
            for i in range(1+int(gras)):
                im.paste(couleur,(x+i,3+dy,x+i+forme.width,3+dy+forme.height),forme)
            x+=avance+int(gras)
    return im if taille==1 else im.resize((im.width*taille,im.height*taille),Image.Resampling.NEAREST)

IMAGES={}
META={}
def texture(nom,objet,x,y,role,etat='fixe',groupe=None):
    im=objet.im if isinstance(objet,Toile) else objet
    assert im.mode=='RGBA' and im.getbbox(),nom
    assert nom not in IMAGES,nom
    IMAGES[nom]=im
    META[nom]={'x':x,'y':y,'l':im.width,'h':im.height,'rôle':role,'état':etat,'famille':groupe or nom}
    return nom

class Plan:
    def __init__(self):
        self.ops=[]
    def calque(self,id,x=None,y=None):
        d=META[id]
        self.ops.append([id,d['x'] if x is None else x,d['y'] if y is None else y])
    def texte(self,s,x,y,col=NEIGE,ancre='g',maxi=None,gras=False,taille=1,ombre=True):
        w=largeur(s,gras)*taille
        if maxi: assert w<=maxi,(s,w,maxi)
        if ancre=='c': x-=w//2
        if ancre=='d': x-=w-1
        self.ops.append(['%',x,y,s,col,int(gras),taille,int(ombre)])
    def image(self,echelle=1,zone=(480,270)):
        w,h=zone
        img=Image.new('RGBA',zone,NUIT)
        for op in self.ops:
            id,x,y=op[:3]
            x+=(w-480)//2
            y+=(h-270)//2
            if id=='%':
                s,col,b,k,o=op[3:]
                if o:
                    img.alpha_composite(ligne_mc(s,NOIR,b,k),(x+k,y-2*k))
                img.alpha_composite(ligne_mc(s,col,b,k),(x,y-3*k))
            else:
                img.alpha_composite(IMAGES[id],(x,y))
        if echelle>1:
            img=img.resize((w*echelle,h*echelle),Image.Resampling.NEAREST)
        return img.convert("RGB")

