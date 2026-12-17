# lapis as a stone: the colour layer is split into chunky facets (wrapped Voronoi). Each facet gets one flat
# shade step from its tilt (lit from the top left), its top-left border is lit and bottom-right border shadowed,
# so it reads as chipped rock like the pack's stone, while keeping the lapis colours and gold flecks.
import sys, random; sys.path.insert(0,'/tmp/lapis')
import numpy as np
from PIL import Image
from lapis import lapis, NAVY,ROYAL,ULTRA,MATRIX,PALE,CALC
N=32
RB=[(9,13,80),NAVY,ROYAL,ULTRA,(110,128,220)]
RC=[MATRIX,PALE,CALC,(198,218,242)]
y,x=np.mgrid[0:N,0:N]+0.5
def stone(seed, cells=10, fseed=None):
    col=np.array(lapis(seed)); r=random.Random(fseed if fseed is not None else seed+700)
    pts=[(r.uniform(0,N),r.uniform(0,N)) for _ in range(cells)]
    d=np.stack([np.hypot((x-px+N/2)%N-N/2,((y-py+N/2)%N-N/2)*1.1) for px,py in pts]); idx=d.argmin(0)
    shade=np.array([r.choice([-1,0,0,1]) for _ in pts])[idx]      # flat shade per facet
    # border detection: neighbour belongs to another facet
    up=np.roll(idx,1,0)!=idx; left=np.roll(idx,1,1)!=idx
    down=np.roll(idx,-1,0)!=idx; right=np.roll(idx,-1,1)!=idx
    step=shade.copy()
    step[up|left]=shade[up|left]+1                                    # lit top-left edges
    step[down|right]=-2                                               # dark crack/shadow on bottom-right edges
    out=col.copy()
    for ramp,off in ((RB,1),(RC,0)):
        for i in range(len(ramp)):
            m=np.all(col==ramp[i],axis=2)
            if not m.any(): continue
            for s in (-2,-1,1):
                j=max(0,min(len(ramp)-1,i+s)); out[m&(step==s)]=ramp[j]
    return Image.fromarray(out.astype(np.uint8))
