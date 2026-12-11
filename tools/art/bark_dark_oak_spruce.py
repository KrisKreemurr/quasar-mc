# fresh bark designs, not based on the oak cracks. Tiles both ways.
#  dark_oak: broad flat ridges with wobbly edges, deep furrows, irregular stepped cross-cracks
#  spruce:   many small rounded shingles overlapping downward on a dark base
import random, sys, math
from PIL import Image
kind,seed,src,out=sys.argv[1],int(sys.argv[2]),sys.argv[3],sys.argv[4]
random.seed(seed); N=32
lum=lambda c:0.299*c[0]+0.587*c[1]+0.114*c[2]
im=Image.open(src).convert('RGB'); P=sorted({im.getpixel((x,y)) for x in range(32) for y in range(32)},key=lum)
g=[[0]*N for _ in range(N)]
def put(x,y,i): g[x%N][y%N]=max(0,min(5,i))
def walk(amp):   # periodic wobble, period 32, integer steps
    w=[0]*N; v=0
    for y in range(1,N):
        if random.random()<0.3: v+=random.choice([-1,1])
        v=max(-amp,min(amp,v)); w[y]=v
    for y in range(N-4,N): w[y]=round(w[y]*(N-y)/5)  # ease back to 0 so it wraps
    return w
if kind=='dark_oak':
    for x in range(N):
        for y in range(N): g[x][y]=0
    x0=random.randrange(N); edges=[]
    while True:
        w=random.randint(4,7)
        if x0-edges[0][0]+w>N-2 if edges else False: break
        edges.append((x0,w,walk(1),walk(1))); x0+=w+2
    for x0,w,wl,wr in edges:
        cuts=[]; y=random.randrange(N)
        for _ in range(random.randint(2,3)): cuts.append(y); y+=random.randint(8,14)
        for y in range(N):
            l=x0+wl[y]; r=x0+w+wr[y]
            for x in range(l,r):
                base=3
                i=base
                if x==l: i=4                                      # lit left edge
                elif x==r-1: i=2                                  # shaded right edge
                put(x,y,i)
            put(l-1,y,1)                                          # furrow wall
        for c in cuts:                                            # stepped cross-crack, may stop part way
            yy=c; L=x0+wl[c%N]; R=x0+w+wr[c%N]
            stop=R if random.random()<0.7 else L+random.randint(2,max(2,w-2))
            for x in range(L,stop):
                if random.random()<0.25: yy+=random.choice([-1,1])
                put(x,yy,0); put(x,yy+1,4); put(x,yy-1,2)
        for _ in range(3):                                         # a few speckles on the ridge
            y=random.randrange(N); x=x0+random.randint(1,w-2)+wl[y]; put(x,y,random.choice([2,4]))
else:
    for x in range(N):
        for y in range(N): g[x][y]=random.choice([0,1,1])
    sh=[(random.uniform(0,N),random.uniform(0,N),random.uniform(2.2,3.2),random.uniform(1.8,2.6),random.choice([2,3,3,4])) for _ in range(70)]
    sh.sort(key=lambda s:-s[1])                                    # lower ones first, upper ones overlap them
    for cx,cy,rx,ry,b in sh:
        for dy in range(-4,5):
            for dx in range(-4,5):
                u=(dx)/rx; v=(dy)/ry
                inside=(abs(u)**2.5+ (max(0,v))**2 + (min(0,v)/1.6)**2)<1 if v>0 else (abs(u)**2.5+(v/1.6)**2)<1
                if not inside: continue
                x,y=int(cx+dx),int(cy+dy)
                rim=(abs(u)**2.5+v*v)>0.45 and v>0.25
                i=1 if rim else (b+1 if (u<-0.2 and v<0.2) else b)
                put(x,y,i)
img=Image.new('RGBA',(N,N)); o=img.load()
for x in range(N):
    for y in range(N): o[x,y]=P[g[x][y]]+(255,)
img.save(out)
