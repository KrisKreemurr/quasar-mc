# soul sand as a pile of heads: rounded lumps (lit top-left, shadowed lower-right) packed together and overlapping,
# each with two eye hollows and a gaping mouth, some tilted or half-buried. Drawn on a wrapped 32x32 -> seamless.
import random, math
import numpy as np
from PIL import Image
N=32
P=[(38,29,24),(53,41,34),(66,49,39),(73,55,44),(91,69,56),(106,82,68),(121,97,82)]   # soul sand colours (+ deepest)
def heads(seed, count=7, rmin=4.2, rmax=6.2, pack=0.85, var=0):
    r=random.Random(seed)
    lv=np.full((N,N),1.0)                                       # dark sand between the heads
    y,x=np.mgrid[0:N,0:N]+0.5
    hs=[]
    for _ in range(count*20):                                   # loose packing, no head buried completely
        cx,cy,rad=r.uniform(0,N),r.uniform(0,N),r.uniform(rmin,rmax)
        if all(math.hypot((cx-a+N/2)%N-N/2,(cy-b+N/2)%N-N/2)>pack*(rad+c) for a,b,c in hs): hs.append((cx,cy,rad))
        if len(hs)>=count: break
    if var:                                                     # variants: keep heads touching the border, redo the middle
        rv=random.Random(seed*100+var)
        edge=[h for h in hs if min(h[0],N-h[0],h[1],N-h[1])<h[2]+2]
        hs=list(edge)
        for _ in range(count*40):
            cx,cy,rad=rv.uniform(8,24),rv.uniform(8,24),rv.uniform(rmin,rmax)
            if min(cx,N-cx,cy,N-cy)<rad+2: continue
            if all(math.hypot(cx-a,cy-b)>pack*(rad+c) for a,b,c in hs): hs.append((cx,cy,rad))
            if len(hs)>=count: break
    hs.sort(key=lambda h:h[1])                                  # lower heads drawn last = in front
    for cx,cy,rad in hs:
        ang=r.uniform(-0.5,0.5); ca,sa=math.cos(ang),math.sin(ang)
        dx=(x-cx+N/2)%N-N/2; dy=(y-cy+N/2)%N-N/2
        u=ca*dx+sa*dy; v=-sa*dx+ca*dy                           # head-local coords (tilted)
        d=np.hypot(u/rad,v/(rad*1.15))
        inside=d<1
        shade=3.6+1.8*(-(dx+dy)/(rad*1.6))*(1-d)+1.2*(1-d)      # rounded, lit from the top left
        shade-=1.4*np.clip(d-0.75,0,1)*4                        # darker rim
        lv=np.where(inside,shade,lv)
        e=0.38*rad; ey=-0.18*rad; er=0.22*rad
        for sx in (-1,1):                                       # eye hollows (droopy ovals)
            de=np.hypot((u-sx*e)/er,(v-ey)/(er*1.5))
            lv=np.where(inside&(de<1),0.2+0.8*de,lv)
        dm=np.hypot(u/(0.26*rad),(v-0.42*rad)/(0.34*rad))       # gaping mouth
        lv=np.where(inside&(dm<1),0.1+0.9*dm,lv)
    lv+=np.random.default_rng(seed*7+var).normal(0,0.35,(N,N))        # grain
    lv=np.clip(np.round(lv),0,len(P)-1).astype(int)
    return Image.fromarray(np.array(P,np.uint8)[lv]).convert('RGBA')
