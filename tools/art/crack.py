"""Redraw a hairline crack on a polished tile: any angle, curving, from an edge or a corner, with branches.
usage: crack2.py <clean tile png> <out png> <seed> <length> <dark idx> <lip idx> <palette: diorite|andesite>"""
import math, random, sys
from PIL import Image
src,out,seed,length,DARK,LIP,palname=sys.argv[1],sys.argv[2],int(sys.argv[3]),int(sys.argv[4]),int(sys.argv[5]),int(sys.argv[6]),sys.argv[7]
PALS={'diorite':[(36,36,36),(55,55,55),(87,86,83),(130,129,122),(167,163,152),(194,188,175),(226,218,201)],
      'andesite':[(0,0,0),(27,29,18),(53,54,51),(76,78,77),(99,101,100),(134,135,128),(190,190,181)]}
PAL=PALS[palname]
random.seed(seed); N=32; LO,HI=3,N-4
im=Image.open(src).convert('RGBA'); px=im.load()
def walk(x,y,ang,steps,curve):
    pts=[]; fx,fy=x+0.5,y+0.5
    for i in range(steps):
        ang+=curve+random.gauss(0,0.18)            # slow drift + small jitter -> wandering crack
        fx+=math.cos(ang); fy+=math.sin(ang)
        cx,cy=int(fx),int(fy)
        if not (LO<=cx<=HI and LO<=cy<=HI): break
        if not pts or pts[-1]!=(cx,cy): pts.append((cx,cy))
    return pts,ang
# start: an edge point or a corner, aimed inward at any angle within +-60 deg of straight in
start=random.choice(('edge','edge','corner'))
if start=='corner':
    cx,cy=random.choice(((LO,LO),(HI,LO),(LO,HI),(HI,HI)))
    base=math.atan2(15.5-cy,15.5-cx)
else:
    side=random.choice('tlbr')
    cx,cy={'t':(random.randint(7,24),LO),'b':(random.randint(7,24),HI),'l':(LO,random.randint(7,24)),'r':(HI,random.randint(7,24))}[side]
    base={'t':math.pi/2,'b':-math.pi/2,'l':0.0,'r':math.pi}[side]
ang=base+random.uniform(-1.05,1.05)
curve=random.uniform(-0.07,0.07)
main,_=walk(cx,cy,ang,length,curve)
paths=[main]
# 1-2 branches off the main crack at different angles
for _ in range(random.choice((1,1,2))):
    if len(main)<6: break
    i=random.randint(len(main)//3, len(main)-3)
    bx,by=main[i]
    b,_=walk(bx,by,ang+random.choice((-1,1))*random.uniform(0.5,1.1),random.randint(3,max(4,length//2)),random.uniform(-0.1,0.1))
    paths.append(b)
crack=set()
for k,p in enumerate(paths):
    for j,(x,y) in enumerate(p):
        crack.add((x,y))
        px[x,y]=PAL[DARK]+(255,) if (k==0 and j<len(p)*0.7) else PAL[min(DARK+1,6)]+(255,)
# lit lip on the lower-right side of the groove (light from the top left)
for (x,y) in crack:
    lx,ly=x+1,y+1
    if (lx,ly) not in crack and LO<=lx<=HI and LO<=ly<=HI and random.random()<0.85:
        px[lx,ly]=PAL[LIP]+(255,)
im.save(out)
