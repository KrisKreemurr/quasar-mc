# gritty concrete: a grey "grit map" (levels -3..+2) shared by all 16 colours, then tinted per colour.
# Grit = clumpy fine aggregate (wrapped 2-scale noise) + small air pores (dark, light lip bottom-right) + a few light specks.
import random, sys
import numpy as np
from PIL import Image
N=32
def grit(seed, pores=12):
    r=np.random.default_rng(seed)
    a=r.random((N,N))                                   # per-pixel grain
    b=r.random((N//4,N//4)); b=np.kron(b,np.ones((4,4)))  # clumps (blurred below)
    for _ in range(2): b=(b+np.roll(b,1,0)+np.roll(b,-1,0)+np.roll(b,1,1)+np.roll(b,-1,1))/5
    v=0.65*a+0.55*(b-b.mean())/b.std()*0.18+0.0
    q=np.digitize(v,np.quantile(v,[0.10,0.40,0.80,0.95]))-2   # levels -2..2: 10/30/40/15/5 %
    rr=random.Random(seed)
    for _ in range(pores):
        x,y=rr.randrange(N),rr.randrange(N); q[y,x]=-3
        if rr.random()<0.35: q[(y+rr.choice([0,1]))%N,(x+1)%N]=-3       # some 2 px pores
        q[(y+1)%N,(x+1)%N]=max(q[(y+1)%N,(x+1)%N],1)                    # lit lower-right lip
    return q
F={-3:0.70,-2:0.86,-1:0.94,0:1.0,1:1.06,2:1.13}
def tint(q,c,amount):
    c=np.array(c,float); L=0.299*c[0]+0.587*c[1]+0.114*c[2]; out=np.zeros((N,N,4),np.uint8)
    for lv,f in F.items():
        d=(f-1)*amount*max(L,75)
        col=c+d*(0.55*c/max(L,1)+0.45)
        out[q==lv,:3]=np.clip(col,0,255); out[q==lv,3]=255
    return Image.fromarray(out,'RGBA')
