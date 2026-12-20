# soul soil, medium + large mixed the way real mud cracks: big primary plates with deep cracks, and inside some
# of them thinner secondary cracks splitting them into medium pieces. Variants keep the plates touching the border
# (seamless between variants) and re-crack the middle. Small, dim bone chips.
import random, math
import numpy as np
from PIL import Image
N=32
P=[(40,31,26),(53,41,34),(61,46,37),(73,55,44),(91,69,56),(106,82,68)]
BONE=(170,160,136); BONE_SH=(118,108,90)
y,x=np.mgrid[0:N,0:N]+0.5
def vor(pts,sy=1.15):
    d=np.stack([np.hypot((x-a+N/2)%N-N/2,((y-b+N/2)%N-N/2)*sy) for a,b in pts]); ds=np.sort(d,0)
    return d.argmin(0), ds[1]-ds[0]
def soil(seed, var=0, big=7, small=16, bones=2):
    r=random.Random(seed); g=np.random.default_rng(seed*10+var)
    prim=[(r.uniform(0,N),r.uniform(0,N)) for _ in range(big)]
    sec=[(r.uniform(0,N),r.uniform(0,N)) for _ in range(small)]
    if var:
        rv=random.Random(seed*100+var)
        prim=[p if min(p[0],N-p[0],p[1],N-p[1])<9 else (rv.uniform(9,N-9),rv.uniform(9,N-9)) for p in prim]
        sec=[(rv.uniform(0,N),rv.uniform(0,N)) for _ in range(small)]
    pi,pg=vor(prim); si,sg=vor(sec,1.0)
    split=np.array([r.random()<0.6 for _ in prim])[pi]                    # ~60 % of big plates are split
    inner=np.clip(np.minimum(np.minimum(x,N-x),np.minimum(y,N-y))-2.5,0,1)>0   # secondary cracks stay off the border
    piece=np.where(split,pi*100+si,pi*100)
    shade=np.array([r.choice([2.6,3.0,3.3,3.6]) for _ in range(big)])[pi]+np.array([r.uniform(-0.4,0.4) for _ in range(small)])[si]*split
    lv=shade+0.4*g.standard_normal((N,N))
    up=np.roll(piece,1,0)!=piece; left=np.roll(piece,1,1)!=piece
    lv[up|left]+=0.9                                                        # lit top-left edges of every piece
    sc=split&inner&(sg<0.45)
    lv[sc]=1.2                                                              # thin secondary cracks
    lv[pg<0.75]=0.2                                                         # deep primary cracks
    lv=np.clip(np.round(lv),0,len(P)-1).astype(int)
    img=np.array(P,np.uint8)[lv]
    rb=random.Random(seed*31+var)
    for _ in range(rb.choice([0,1,2,2,3,4])):                             # 0-4 small dim bone chips, anywhere on the crust
        cx,cy=rb.randrange(2,N-3),rb.randrange(2,N-3)
        if lv[cy,cx]<2: continue
        img[cy,cx]=BONE
        if rb.random()<0.6: img[cy,cx+1]=BONE
        img[cy+1,cx]=BONE_SH
    return Image.fromarray(img).convert('RGBA')
