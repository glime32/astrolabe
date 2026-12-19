from pixel import *
from random import Random

ASSETS=RACINE/'assets'
def sauver(nom,t):
    ASSETS.mkdir(exist_ok=True)
    t.im.save(ASSETS/(nom+'.png'),compress_level=3)

def sapin(t,x,y,h,c,jour=None):
    t.r(x,y-h,1,h,c)
    for i in range(3,h-1):
        a=int(i*.205*(.69+(i%max(3,h//6))/(max(3,h//6)-1)*.52))
        t.r(x-a,y-h+i,1+2*a,1,c)
        if jour and i%3: t.p(x-a,y-h+i,jour)

def pic(t,x,y,taille,face,dos,neige,g):
    for j in range(taille):
        a=int(j*.87+sin(j*.32)*1.6)+g.randrange(2)
        b=int(j*.97+sin(j*.49)*1.6)+g.randrange(2)
        s=int(.36*j+sin(j*.6)*1.9)
        t.r(x-a,y+j,a+b+1,1,dos)
        t.r(x-a,y+j,max(1,a-s),1,face)
        if j<taille*.51:
            t.r(x-a,y+j,max(1,int((taille*.49-j)*.37)),1,neige)
            if j<taille*.19: t.r(x-s,y+j,int(j*.54)+2,1,face)
        if j>taille*.18 and j<taille*.66:
            t.r(x+int(j*.4),y+j,g.randrange(1,4),1,face)
            if j%3!=0:t.r(x-a+int(j*.25),y+j,2,1,dos)

def tour(t,x,y,w,h,haut,fanion=False):
    a=x-w//2
    b=y-h
    face,ombre,encre,tuile='#43677a','#28465f','#142841','#275272'
    t.r(a,b,w,h,ombre)
    t.r(a,b,w//2,h,face)
    t.r(a,b,1,h,'#8e8990')
    t.r(a+w-2,b,2,h,encre)
    for j in range(b+4,y-2,7):
        t.r(a+2,j,1,3,OR3 if (j+x)%3 else encre)
        t.r(a+w-4,j,1,2,OR2 if j%2 else encre)
        if w>9: t.r(a+4,j,1,3,OR4)
    for j in [b+1,b+3,b+h//2]:
        t.r(a-1,j,w+2,1,encre)
        t.r(a-1,j-1,w//2+2,1,'#75818a')
    if haut:
        for i in range(haut+1):
            m=int((w//2+2)*(i/haut)**1.5)
            t.r(x-m,b-haut+i,2*m+1,1,encre)
            t.r(x-m,b-haut+i,m,1,tuile)
            if i>=haut//3: t.p(x-m,b-haut+i,'#739294')
        t.r(x,b-haut-4,1,6,encre)
        t.p(x,b-haut-4,OR4)
        if fanion:
            t.motif(x+1,b-haut-3,['aaa..bbbb','bbaaaabb.','bbbbb....','...bb....'],dict(a='#ffb557',b='#ce5f44'))
    else:
        t.r(a-1,b,w+2,2,encre)
        for i in range(a-1,a+w+1,3):t.r(i,b-2,2,2,ombre)

def maison(t,x,y,w,h,tuile):
    t.r(x,y-h,w,h,'#263448')
    t.r(x,y-h,w//2,h,'#73514a')
    t.r(x+1,y-h,1,h,'#c38b63')
    t.r(x+w-4,y-h-5,2,6,'#293048')
    for i in range(2,w-1,4):
        t.r(x+i,y-h+2,2,3,OR2)
        t.r(x+i,y-h+2,1,2,OR5)
    t.poly(tuile,x-2,y-h+1,x+3,y-h-4,x+w-4,y-h-4,x+w+1,y-h+1)
    t.l('#e39c63',x-2,y-h,x+2,y-h-4,x+w-4,y-h-4)
    t.r(x-1,y-h+1,w+2,1,'#182a3e')

def bourg(t,g,maisons):
    # La route franchit le lac, vers la citadelle ou vers les maisons.
    for a in range(401,521,18):
        t.r(a,258,4,22,'#0c2235')
        for d in (1,-1):
            for i,h in enumerate((12,8,6,5,4,4,3,3,3)):
                t.r(a+2+i*d,258,1,h,'#0c2235')
        t.r(a,260,1,17,'#4e585c')
        t.r(a,253,1,5,OR0)
        t.r(a,253,1,2,OR4)
    t.r(400,257,130,1,'#af875e')
    t.r(400,259,130,1,'#345464')
    if not maisons:
        tour(t,525,251,8,24,8)
        tour(t,506,249,8,23,11,True)
        tour(t,516,249,12,27,13,True)
        tour(t,533,252,9,23,14)
        tour(t,524,252,8,20,0)
        tour(t,510,252,9,17,9)
        tour(t,499,252,7,17,8)
    else:
        for x,h in ((490,18),(498,20),(535,29),(542,18),(550,22)):
            sapin(t,x,246,h,'#173643','#38605d')
        maison(t,502,248,26,13,'#883f34')
        t.poly('#b65132',509,234,520,221,531,234)
        t.l('#ffb15e',507,235,520,220,532,235)
        t.poly('#422e30',510,236,520,224,530,236)
        t.r(518,230,4,5,OR4)
        t.r(519,230,1,5,OR1)
        t.r(516,239,6,8,OR0)
        t.r(517,240,4,7,OR2)
        t.r(513,238,1,10,OR0)
        t.r(526,238,1,10,OR0)
        t.r(504,219,3,13,'#522f34')
        t.r(503,218,5,2,'#9b6152')
        for a,b,w in [(504,215,3),(505,212,5),(509,209,6),(512,207,9),(520,206,6)]:t.r(a,b,w,2,'#7c9496')
    for x in range(478,569):
        dy=round(246+abs(x-519)*.27+sin(x*.48)+g.random()*2)
        t.r(x,dy,1,277-dy,'#122c40')
        t.r(x,dy,1,g.randrange(3,14),'#254e58')
        t.r(x,dy,1,g.randrange(1,4),'#396960')
        if x%3==0:t.r(x,dy+6,1,g.randrange(3,11),'#1c374a')
    for x in [485,497,535,548]:
        maison(t,x,255+g.randint(-2,3),g.randint(9,14),7,g.choice(('#984c37','#343a4b')))
    for x in [477,481,490,493,524,537,547,553,565]:
        sapin(t,x,257+g.randint(0,5),g.randint(9,21),'#102938','#305051')
    for x in range(471,558):
        dy=round(262+abs(x-514)*.20+sin(x*.24)+g.random()*2)
        t.r(x,dy,1,278-dy,'#0c2232')
        t.r(x,dy,1,g.randint(1,4),'#163a40')

def paysage(maisons):
    g=Random(97)
    t=Toile(640,360,NUIT)
    tons=['#080f1c','#0a1324','#0c192c','#102039','#122844','#16314e','#193c5c','#204960','#28586c','#376779','#538293','#8b9b9e','#c5a491','#e5ac7c','#edb675','#ffc478']
    niveaux=[0,39,76,108,140,165,184,199,210,220,229,236,242,248,252,255]
    trame=((0,8,2,10),(12,4,14,6),(3,11,1,9),(15,7,13,5))
    for y in range(278):
        i=max(j for j,k in enumerate(niveaux) if k<=y)
        if i==len(niveaux)-1:
            t.r(0,y,640,1,tons[i])
            continue
        f=16*(y-niveaux[i])/(niveaux[i+1]-niveaux[i])
        for x in range(640):
            t.p(x,y,tons[i+1] if f>trame[y%4][x%4]+.5 else tons[i])
    for i in range(1,len(tons)):
        # anciens traits du ciel : tirages gardés pour que montagnes et étoiles restent à leur place
        for n in range(55):
            g.randrange(640),g.randint(-2,1),g.randint(3,25),g.choice(tons[i-1:i+1])
    for k in range(450):
        x,y=g.randrange(10,630),g.randrange(9,204)
        col=g.choice(('#264560','#32506b','#233a50','#345d73','#446885','#93acaf'))
        t.p(x,y,col)
    for x,y in [(91,83),(193,58),(224,92),(43,136),(460,38),(591,97),(536,60),(122,109),(444,79),(281,27),(148,24)]:
        t.r(x-1,y,3,1,OR2)
        t.r(x,y-1,1,3,OR3)
        t.p(x,y,OR5)
    for i in range(57):
        x,y=g.randrange(615),g.randint(184,250)
        col=tons[max(j for j,k in enumerate(niveaux) if k<y)+1]
        for j in range(g.randrange(3,8)):
            t.r(x+g.randrange(20),y-j,g.randrange(3,44-j*4),1,col)
        t.r(x-10,y+2,34,1,col)
    for x in range(-10,660,32):
        h=g.randint(29,63)
        pic(t,x,281-h,h,'#4e7486','#385b70','#919ba1',g)
    for x in [28,93,158,270,352,432,562,616]:
        h=g.randint(35,60)
        pic(t,x,281-h,h,'#315269','#24445b','#628091',g)
    for x in range(640):
        y=round(259+6*sin(x*.05)+6*cos(x*.08)+3*sin(x*.19)+g.random()*2)
        t.r(x,y,1,282-y,'#193b50')
        if x%3==0:sapin(t,x,y+2,g.randint(4,11),'#193b50')
    bourg(t,g,maisons)
    t.r(0,278,640,60,'#19384c')
    for j in range(10):
        t.r(0,278+j*2,640,2,['#2d5363','#2a4d5e','#26475d','#224154','#213d50','#203b4e','#1c374c','#1a3549','#173245','#152b40'][j])
    for i in range(660):
        x,y=g.randint(0,635),g.randint(278,313)
        col=g.choice(['#2c5061','#325c6e','#14283c','#1a3043'])
        t.r(x,y,g.randint(2,15),1,col)
    for x in (454,472,494,505,530,544):
        for i in range(8):
            t.r(x+g.randint(-3,2),278+g.randint(0,18),g.randint(1,4),1,g.choice(('#b08761','#8f7761','#576764',OR3)))
    for i in range(2):
        col=['#0f2335',NUIT][i]
        for x in range(640):
            y=int(266+20*i+38*sin(pi*x/640)+9*sin(x*.038+i)+7*cos(x*.07)-19*cos(x*.021+.8))
            if x>420:y=int(279+15*i+30*sin((x-420)*.018)+6*cos(x*.06+i))
            t.r(x,y,1,360-y,col)
            if g.random()<.30:
                h=g.randint(5,22)
                if x<101 or 158<x<231 or 400<x<439 or x>551:h+=g.randint(5,34)
                sapin(t,x,y+3,h,col)
    return t


def cartouche(t,x,y,w,h,base):
    t.prisme(x-2,y-1,w+4,h+5,6,NOIR)
    t.prisme(x-1,y-1,w+2,h+3,5,OR0)
    t.prisme(x,y,w,h,4,OR2)
    t.prisme(x+1,y+1,w-2,h-2,3,'#382c29')
    t.prisme(x+2,y+2,w-4,h-4,2,base)
    t.r(x+5,y,w-10,1,OR3)
    t.r(x+9,y,min(19,w-17),1,OR5)
    t.r(x+3,y+4,1,h-8,'#2b4157')
    t.r(x+4,y+3,w-8,1,'#2b4157')
    for a,s in ((x,1),(x+w-1,-1)):
        for b,z in ((y,1),(y+h-1,-1)):
            t.motif(a-(1 if a==477 else 2)*s,b-2*z,[
                '.....ab......','....bHGGGGba.','...bGwGa.....','..bGaa.......','.bGa.........','aHwG.........','bGG..........',
                '.Ga..........','.G...........','.G...........','.b...........','.a...........'],
                dict(a=OR1,b=OR2,H=OR5,G=OR3,w=OR4),s,z)

def signet(t,x,y,w):
    for d in (-1,1):
        t.l(OR1,x+6*d,y,x+w*d,y)
        t.l(OR3,x+4*d,y,x+12*d,y)
        t.l(OR2,x+8*d,y-2,x+4*d,y-2,x+d,y+1)
        t.carreau(x+16*d,y,1,OR2)
        t.p(x+16*d,y,OR4)
    t.sertir(x,y,4)

def panneaux(t,maisons):
    cartouche(t,156,156,170,90,ENCRE)
    for r,y in enumerate([164,182,200,222]):
        for a in range(9):
            x=160+a*18
            t.r(x-1,y-1,18,18,'#07101c')
            t.r(x,y,16,16,'#101d2e' if r<3 else '#14283a')
            t.r(x,y+16,16,1,'#324355' if r<3 else '#6e5940')
            t.r(x+16,y,1,16,'#253549' if r<3 else '#4c4a3e')
            t.p(x,y,'#1b2b3c')
    t.r(160,218,162,1,'#4e4438')
    for x in [163,240,318]:t.carreau(x,218,1,OR2)
    cartouche(t,156,58,170,94,'#111f31')
    for i in range(5):
        y=60+18*i
        t.r(159,y,164,18,'#122235' if i%2==0 else '#101e30')
        t.r(179,y+17,143,1,'#273549')
        t.prisme(159,y,18,18,2,'#344251')
        t.prisme(160,y+1,16,16,1,'#091524')
        t.r(160,y+1,16,1,'#060f1b')
    for i,(l,r) in enumerate([(158,233),(234,305)]):
        ok=i==int(maisons)
        haut=40 if ok else 42
        t.prisme(l-1,haut-1,r-l+3,60-haut,4,NOIR)
        t.prisme(l,haut,r-l+1,61-haut,4,OR3 if ok else '#61503a')
        t.prisme(l+1,haut+1,r-l-1,59-haut,3,EAU0 if ok else ENCRE)
        t.r(l+2,haut+2,r-l-3,1,EAU2 if ok else CUIR)
        t.r(l+1,55,r-l-1,3,EAU0 if ok else ENCRE)
        if ok:
            t.r(l+1,57,r-l-1,1,OR4)
            t.r(l+6,40,r-l-11,1,OR5)
            t.carreau(r-8,49,2,OR2)
            t.carreau(r-8,49,1,OR5)
        else:
            t.r(l,57,r-l+1,1,NOIR)
        p=OR4 if ok else '#76899e'
        if i:
            t.motif(l+4,46,['....a....','...aaa...','..aa.aa..','.aa...aa.','aa.....aa','.a.....a.','.a.aaa.a.','.a.a.a.a.','.aaa.aaa.'],dict(a=p))
        else:
            x=l+9
            t.motif(x-4,46,['...aaa...','.aa.a.aa.','.a.a.a.a.','a..a.a..a','aaaaaaaaa','a..a.a..a','.a.a.a.a.','.aa.a.aa.','...aaa...'],dict(a=p))
    cartouche(t,332,40,146,113,'#112032')
    t.r(337,45,136,26,'#172a3d')
    rose=Toile(65,26)
    for r in [14,19,21,30]:
        rose.rond('#233e50',56,26,r)
    for i in range(64):
        a=i*360/64
        rose.l('#284453',*point(56,26,a,18),*point(56,26,a,14 if i%4==0 else 17))
        if i%8==0:rose.l('#203849',56,26,*point(56,26,a,32))
    t.placer(rose,407,45)
    for dy in (72,128):
        t.r(340,dy,130,1,'#775036')
        for x,s in ((340,1),(469,-1)):
            t.carreau(x,dy,1,OR3)
            t.l(OR2,x,dy,x+9*s,dy)
    signet(t,405,40,45)
    t.r(343,154,124,1,OR0)
    t.r(377,154,56,1,OR2)
    t.poly(OR2,397,153,412,153,405,159)
    t.poly(NUIT,398,153,411,153,405,158)
    t.sertir(405,153,3)

def cadran(t,maisons):
    x,y=75.5,134.5
    for i,r in enumerate([73,72,71,70,69,68,67,66]):
        b=[NOIR,OR1,OR4,OR1,NUIT,OR2,OR0,'#0c1929'][i]
        t.d.ellipse([76-r,135-r,75+r,134+r],fill=b)
    for j in range(64):
        a=j*360/64
        t.l(OR3 if j%4 else OR5,*point(x,y,a,68),*point(x,y,a,69 if j%4 else 70))
    for j in range(8):
        a=j*45
        u,v=point(x,y,a,70)
        if j==2 and not maisons:continue
        if j in (0,4):
            t.poly(OR0,*point(x,y,a-5,70),*point(x,y,a,78),*point(x,y,a+5,70))
            t.l(OR4,*point(x,y,a-5,70),*point(x,y,a,77),*point(x,y,a+5,70))
        t.sertir(u,v,4 if not j%2 else 3)
    for r,col in ((36,OR1),(35,OR3),(34,NUIT),(32,'#264253'),(30,'#102839'),(24,'#0c1929')):
        t.d.ellipse([76-r,135-r,75+r,134+r],fill=col)
    for j in range(32):
        a=j*360/32
        t.l(OR2 if j%4==0 else '#526065',*point(x,y,a,30),*point(x,y,a,28 if j%4 else 27))
        if j%4==0:
            t.carreau(*point(x,y,a,32),1,OR3)
    if maisons:
        for i in range(16):
            p=point(x,y,22.5*i,22)
            q=point(x,y,22.5*i,24)
            t.l('#407377' if i%4 else OR2,*p,*q)
    if not maisons:
        t.l(OR3,146,134,155,134)
        t.l(OR1,146,135,155,135)
    for y0,s in ((63,-1),(206,1)):
        for d in (-1,1):
            t.motif(76 if d==1 else 75,y0,['.....bbb...','....aaggg..','...agb..gg.','..agbg...g.','.agb..gb.g.','.gb....gg..','ggb........','bb.........'],dict(a=OR1,g=OR3,b=OR2),d,s)
        t.poly(OR1,70,y0+s*4,75,y0+s*15,81,y0+s*4)
        t.poly(OR4,71,y0+s*4,75,y0+s*13,80,y0+s*4)
        t.poly(OR2,76,y0+s*4,75,y0+s*13,80,y0+s*4)
        t.sertir(76,y0+s*5,4)

def grimoire(t):
    for d,x in [(-1,240),(1,241)]:
        def trait(c,*a):
            t.l(c,*[x+d*p if i%2==0 else p for i,p in enumerate(a)])
        trait(OR1,17,22,101,22)
        trait(OR3,19,22,54,22)
        trait(OR2,8,33,23,33,29,27,42,27,46,23)
        trait(OR3,21,26,26,26,30,22)
        trait(OR1,34,19,63,19,66,22,78,22)
        for k,r in [(52,2),(79,2),(105,1)]:
            t.carreau(x+d*k,22,r,OR3)
            t.p(x+d*k,22,OR5)
        t.poly(OR2,x,19,x+18*d,13,x+18*d,30,x,34)
        t.poly(OR0,x,19,x+17*d,14,x+17*d,29,x,32)
        t.poly(OR4,x,19,x+14*d,12,x+14*d,27,x,31)
        t.poly(OR3,x,19,x+13*d,15,x+13*d,26,x,30)
        trait(OR5,0,18,5,14,10,12,14,12,14,26)
        trait(OR1,4,22,8,19,11,18)
        trait(OR2,5,25,9,22,11,22)
        trait(OR5,3,28,8,26,12,25)
    t.carreau(240,15,7,NUIT)
    t.sertir(240,15,6)
    t.carreau(240,15,2,EAU3)
    t.p(240,14,EAU4)
    t.l(OR4,240,5,240,10)
    t.l(OR1,240,22,240,32)
    t.l(OR5,241,22,241,32)

def fonds():
    for maisons in (False,True):
        fond=paysage(maisons)
        t=Toile(480,270)
        panneaux(t,maisons)
        cadran(t,maisons)
        grimoire(t)
        fond.placer(t,80,45)
        sauver('fond_maisons' if maisons else 'fond_mondes',fond)

if __name__=='__main__': fonds()

