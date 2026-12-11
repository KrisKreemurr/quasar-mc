# birch bark: chalky white with soft grey shading, thin horizontal lenticel dashes,
# dark branch-scar "eyes" and a few black peeling patches. Tiles both ways.
import random, sys, math
from PIL import Image
seed,out=int(sys.argv[1]),sys.argv[2]; random.seed(seed); N=32
P=[(38,36,34),(62,59,55),(120,117,110),(170,166,156),(205,201,190),(226,223,213),(240,238,230)]   # black .. white
g=[[5]*N for _ in range(N)]
def put(x,y,i): g[x%N][y%N]=i
# soft vertical shading bands (birch looks slightly lumpy, not flat white)
ph=random.uniform(0,6.3)
for x in range(N):
    for y in range(N):   # soft 2D blotches instead of vertical bands
        s=math.sin(2*math.pi*(x+y*0.5)/N*2+ph)*math.sin(2*math.pi*(y-x*0.3)/N*2+ph*1.3)+0.4*math.sin(2*math.pi*(3*x+2*y)/N+ph*2.1)
        g[x][y]=6 if s>0.55 else (4 if s<-0.75 else 5)
# grey mottling
for _ in range(40):
    x,y=random.randrange(N),random.randrange(N)
    for k in range(random.randint(1,3)): put(x+k,y,4)
# lenticels: thin horizontal dashes, dark line with a light lip under it
for _ in range(22):
    x,y=random.randrange(N),random.randrange(N); L=random.randint(2,6)
    for k in range(L):
        put(x+k,y,1 if 0<k<L-1 else 2); 
        if g[(x+k)%N][(y+1)%N]>=4: put(x+k,y+1,6)
# branch-scar eyes: dark chevron/diamond shapes
for _ in range(random.randint(1,2)):
    cx,cy=random.randrange(N),random.randrange(N); w=random.randint(4,7)
    for dx in range(-w,w+1):
        dy=abs(dx)//2
        put(cx+dx,cy-2+dy,0); put(cx+dx,cy-1+dy,1)
        if abs(dx)<w-1: put(cx+dx,cy+dy,2)
# black peeling patches: irregular blobs with a ragged light curl on top
for _ in range(random.randint(2,3)):
    cx,cy=random.randrange(N),random.randrange(N); rx,ry=random.uniform(3.5,6.5),random.uniform(2.0,3.4)
    for dy in range(-5,6):
        for dx in range(-8,9):
            d=(dx/rx)**2+(dy/ry)**2+random.uniform(-0.25,0.25)
            if d<1: put(cx+dx,cy+dy,0 if d<0.5 else 1)
    for dx in range(-int(rx),int(rx)+1):
        if random.random()<0.7: put(cx+dx,cy-int(ry)-1,3)   # curled bark edge, light grey
img=Image.new('RGBA',(N,N)); o=img.load()
for x in range(N):
    for y in range(N): o[x,y]=P[g[x][y]]+(255,)
img.save(out)
