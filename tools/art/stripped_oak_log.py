# stripped oak log side: smooth wood with long vertical grain, the user's log-top wood colours
import math, random, sys
from PIL import Image
seed=int(sys.argv[1]); out=sys.argv[2]; random.seed(seed); N=32
W=[(116,90,54),(126,98,55),(150,116,65),(159,132,77),(175,143,85),(184,148,95)]
img=Image.new('RGBA',(N,N)); o=img.load()
# a few grain lines: each is a column that wanders by 1px, period 32 vertically so it tiles
lines=[]
x=random.uniform(0,4)
while x<N:
    lines.append(dict(x=x,amp=random.uniform(0.4,1.4),ph=random.uniform(0,6.3),f=random.choice([1,2]),dark=random.random()<0.45,
                      breaks=[(random.randrange(N),random.randint(4,10)) for _ in range(random.randint(0,2))]))
    x+=random.uniform(2.4,4.2)
band=[random.choice([3,3,4,2]) for _ in range(N)]                    # per-column base tone (soft vertical bands)
for i in range(1,N): 
    if random.random()<0.6: band[i]=band[i-1]
for y in range(N):
    for x in range(N):   # soft 2D blotches instead of column bands (no vertical stripes)
        v=math.sin(2*math.pi*(x+0.6*y)/N*2+1.3)*math.sin(2*math.pi*(y-0.4*x)/N+0.7)+0.35*math.sin(2*math.pi*(2*x+3*y)/N)
        o[x,y]=W[4 if v>0.55 else (2 if v<-0.6 else 3)]+(255,)
for L in lines:
    for y in range(N):
        if any((y-s)%N<l for s,l in L['breaks']): continue
        xx=int(round(L['x']+L['amp']*math.sin(2*math.pi*L['f']*y/N+L['ph'])))%N
        o[xx,y]=W[0 if L['dark'] else 1]+(255,)
        if not L['dark'] and band[(xx+1)%N]>=3: o[(xx+1)%N,y]=W[5]+(255,)   # light edge beside the grain line
# a couple of small knots
for _ in range(random.randint(0,1)):
    cx,cy=random.randrange(6,26),random.randrange(N)
    for dy in range(-3,4):
        for dx in range(-2,3):
            d=(dx/2.2)**2+(dy/3.2)**2
            if d<1: o[(cx+dx)%N,(cy+dy)%N]=W[0 if d<0.25 else (1 if d<0.6 else 2)]+(255,)
img.save(out)
