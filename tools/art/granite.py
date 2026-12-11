import math, random, sys
from PIL import Image
seed=int(sys.argv[1]); out=sys.argv[2]
random.seed(seed); N=32
# pinked palette: 0 mica black, 1 dark grey-brown, 2 deep feldspar, 3 feldspar, 4 quartz grey, 5 light feldspar, 6 highlight
P=[(59,43,34),(106,83,70),(152,87,62),(207,132,104),(172,139,121),(199,140,120),(240,183,157),(180,109,83),(140,111,96)]  # 7 = new mid pink, 8 = new mid grey
def wrap(d): return (d+N/2)%N-N/2
# grain seeds on a torus, with a size weight; mineral by share
seeds=[]
for _ in range(62):
    r=random.random()
    kind='feld' if r<0.5 else ('quartz' if r<0.74 else 'mica')
    w={'feld':random.uniform(1.0,1.6),'quartz':random.uniform(0.8,1.2),'mica':random.uniform(0.35,0.6)}[kind]
    seeds.append((random.uniform(0,N),random.uniform(0,N),kind,w,random.random(),random.uniform(0,math.pi)))
img=[[0]*N for _ in range(N)]
own=[[0]*N for _ in range(N)]
for y in range(N):
    for x in range(N):
        best=None;second=None
        for i,(sx,sy,k,w,t,a) in enumerate(seeds):
            # slightly stretched cells along each grain's own axis -> blocky crystals, not round blobs
            dx,dy=wrap(x+.5-sx),wrap(y+.5-sy)
            u=dx*math.cos(a)+dy*math.sin(a); v=-dx*math.sin(a)+dy*math.cos(a)
            d=math.sqrt((u*0.8)**2+(v*1.25)**2)/w
            if best is None or d<best[0]: second=best; best=(d,i)
            elif second is None or d<second[0]: second=(d,i)
        d,i=best; edge=second[0]-d
        sx,sy,k,w,t,a=seeds[i]
        dx,dy=wrap(x+.5-sx),wrap(y+.5-sy)
        lit=-(dx*-0.6+dy*-0.8)/max(1,w*4)                       # light from the top left within each grain
        own[y][x]=i
        if k=='mica':
            idx=0
        elif k=='quartz':
            idx=6 if lit>0.42 else (8 if lit<-0.35 else 4)      # glint / body / new mid grey on the shaded side
        else:
            base=[2,3,3,5,5][int(t*5)]                          # each feldspar grain has its own tone
            idx=base
            if lit>0.42: idx={2:3,3:5,5:6}[base]               # lit corner one step lighter
            elif lit<-0.5: idx={2:2,3:7,5:3}[base]             # shaded corner one step darker (main pink -> new mid pink)
            elif lit<-0.2 and base==3: idx=7
        img[y][x]=idx
kind_of=[sd[2] for sd in seeds]
edge=[[False]*N for _ in range(N)]
for y in range(N):
    for x in range(N):
        i=own[y][x]
        if kind_of[i]=='mica': continue
        if own[y][(x+1)%N]!=i or own[(y+1)%N][x]!=i: edge[y][x]=True
for y in range(N):
    for x in range(N):
        if edge[y][x]: img[y][x]=1 if kind_of[own[y][x]]=='quartz' else (2 if img[y][x] in (3,5,6,7) else 1)
# despeckle: a pixel unlike all four neighbours takes the most common neighbour
from collections import Counter
cp=[r[:] for r in img]
for y in range(N):
    for x in range(N):
        nb=[cp[(y-1)%N][x],cp[(y+1)%N][x],cp[y][(x-1)%N],cp[y][(x+1)%N]]
        if cp[y][x] not in nb: img[y][x]=Counter(nb).most_common(1)[0][0]
# black mica pepper: many small flakes on top, evenly spread, some with a dark-grey edge
pts=[];tries=0
while len(pts)<26 and tries<4000:
    tries+=1
    p=(random.randrange(N),random.randrange(N))
    if all(min(abs(p[0]-a),N-abs(p[0]-a))+min(abs(p[1]-b),N-abs(p[1]-b))>=4 for a,b in pts): pts.append(p)
for (cx,cy) in pts:
    size=random.choice((1,2,2,3,3,4,5))
    cells={(cx,cy)}
    while len(cells)<size:
        x,y=random.choice(list(cells)); dx,dy=random.choice(((1,0),(0,1),(-1,0),(0,-1),(1,1)))
        cells.add(((x+dx)%N,(y+dy)%N))
    for (x,y) in cells: img[y][x]=0
im=Image.new('RGBA',(N,N))
for y in range(N):
    for x in range(N): im.putpixel((x,y),P[img[y][x]]+(255,))
im.save(out)
