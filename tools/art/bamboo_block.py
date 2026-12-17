# raw bamboo block, recreated in the user's style: same stalk layout and colours as theirs,
# mottled and uneven (clumpy blotches, rough nodes, broken seams) instead of smooth gradients.
import random, math
import numpy as np
from PIL import Image
N=32
up='/mnt/user-data/uploads/'
lum=lambda a:0.299*a[...,0]+0.587*a[...,1]+0.114*a[...,2]
def pal(f):
    a=np.array(Image.open(up+f).convert('RGB')).reshape(-1,3); c=np.unique(a,axis=0); return c[np.argsort(lum(c.astype(float)))]
GS=pal('3ae72ce6-image.png'); GT=pal('fd84484c-image.png')
YS=np.array([(127,110,53),(135,111,42),(156,133,57),(172,149,69),(188,165,75),(203,181,84),(217,194,98),(232,209,117)])
PROF=[6.0,5.6,5.3,5.0,4.2,2.6,1.6,0.4]       # like the user's columns: light left, shade right, dark seam at x%8==7
def blotch(r,shape,scale):
    a=r.random(shape)
    k=np.ones((1,1))
    b=a.copy()
    for _ in range(scale): b=(b+np.roll(b,1,0)+np.roll(b,-1,0)+np.roll(b,1,1)+np.roll(b,-1,1))/5
    return (b-b.mean())/b.std()
def side(C,seed):
    r=np.random.default_rng(seed); rr=random.Random(seed)
    lv=np.zeros((N,N))
    for x in range(N): lv[:,x]=PROF[x%8]
    lv+=0.75*blotch(r,(N,N),2)     # clumpy mottling
    for s in range(4):
        x0=s*8
        for n in rr.sample(range(N),rr.choice([1,1,2])):                 # rough nodes
            if n%N<2: continue
            lv[n,x0:x0+7]+=2.2; lv[(n+1)%N,x0:x0+7]+=1.4; lv[(n-1)%N,x0:x0+7]-=1.2; lv[(n+2)%N,x0:x0+7]-=1.0
            lv[n,(x0+7)%N]+=3.5; lv[(n+1)%N,(x0+7)%N]+=2.5; lv[n,(x0-1)%N]+=2.0                     # node flange pokes over the seam
        for _ in range(3):                                               # breaks in the seam
            y=rr.randrange(N); lv[y,(x0+7)%N]+=1.2
    lv=np.clip(np.round(lv),0,len(C)-1).astype(int)
    return Image.fromarray(C[lv].astype(np.uint8)).convert('RGBA')
def top(C,seed=3):
    r=np.random.default_rng(seed)
    y,x=np.mgrid[0:N,0:N]+0.5
    cx=(x//8)*8+4.0; cy=(y//8)*8+4.0; dx,dy=x-cx,y-cy
    d=(np.abs(dx)**3+np.abs(dy)**3)**(1/3)                               # rounded squares like the user's
    lv=np.where(d>3.6,4.6,np.where(d>2.3,5.8-(dx+dy)*0.3,0.8+(dx+dy)*0.12))
    lv[(d>3.6)&((x%8<0.9)|(y%8<0.9))]=3.0
    lv+=0.6*blotch(r,(N,N),2)
    lv=np.clip(np.round(lv),0,len(C)-1).astype(int)
    return Image.fromarray(C[lv].astype(np.uint8)).convert('RGBA')
