# stripped sides with oak-level detail: wobbly grain lines with lit edges, breaks, knots, plus each wood's own features
import random, sys, math
from PIL import Image
kind,seed,src,out=sys.argv[1],int(sys.argv[2]),sys.argv[3],sys.argv[4]
random.seed(seed); N=32
lum=lambda c:0.299*c[0]+0.587*c[1]+0.114*c[2]
im=Image.open(src).convert('RGB'); P=sorted({im.getpixel((x,y)) for x in range(32) for y in range(32)},key=lum); n=len(P)
ph=[random.uniform(0,6.3) for _ in range(3)]
g=[[2.6+0.7*math.sin(2*math.pi*(x+0.6*y)/N*2+ph[0])*math.sin(2*math.pi*(y-0.4*x)/N+ph[1])+0.3*math.sin(2*math.pi*(2*x+3*y)/N+ph[2]) for y in range(N)] for x in range(N)]   # 2D blotches, no vertical stripes
D=dict(dark_oak=dict(gap=(2.0,3.4),amp=(0.6,1.8),f=[1,2,2],dark=0.55,knots=(1,2),brk=(0,2)),
       spruce=dict(gap=(2.2,3.0),amp=(0.2,0.7),f=[1],dark=0.5,knots=(1,1),brk=(0,1)),
       birch=dict(gap=(2.4,3.6),amp=(0.1,0.5),f=[1],dark=0.4,knots=(0,1),brk=(1,2)))[kind]
x=random.uniform(0,3)
while x<N:
    amp=random.uniform(*D['amp']); f=random.choice(D['f']); p=random.uniform(0,6.3); dark=random.random()<D['dark']
    brks=[(random.randrange(N),random.randint(4,10)) for _ in range(random.randint(*D['brk']))]
    for y in range(N):
        if any((y-s)%N<l for s,l in brks): continue
        xx=int(round(x+amp*math.sin(2*math.pi*f*y/N+p)))%N
        g[xx][y]=0.6 if dark else 1.4
        if dark: g[(xx+1)%N][y]=max(g[(xx+1)%N][y],4.3)          # lit edge beside a dark grain line
    x+=random.uniform(*D['gap'])
def knot(cx,cy,rx,ry):
    for dy in range(-4,5):
        for dx in range(-3,4):
            d=(dx/rx)**2+(dy/ry)**2
            if d<1: g[(cx+dx)%N][(cy+dy)%N]=0.2 if d<0.2 else (1.0 if d<0.55 else 1.9)
            elif d<1.6: g[(cx+dx)%N][(cy+dy)%N]+=0.8 if dx<0 else -0.5   # grain bends round it, lit on the left
for _ in range(random.randint(*D['knots'])):
    knot(random.randrange(N),random.randrange(N),2.3 if kind=='dark_oak' else 1.7,3.4 if kind=='dark_oak' else 2.0)
if kind=='dark_oak':
    for _ in range(6):                                             # pits and short checks
        x,y=random.randrange(N),random.randrange(N); g[x][y]=0.2; g[x][(y+1)%N]=0.8
elif kind=='spruce':
    for _ in range(2):                                             # resin streaks
        x=random.randrange(N); y=random.randrange(N); L=random.randint(7,12)
        for k in range(L): g[x][(y+k)%N]=min(g[x][(y+k)%N],1.2+1.6*abs(2*k/L-1))
img=Image.new('RGBA',(N,N)); o=img.load()
for x in range(N):
    for y in range(N): o[x,y]=P[int(round(max(0,min(n-1,g[x][y]))))]+(255,)
img.save(out)
