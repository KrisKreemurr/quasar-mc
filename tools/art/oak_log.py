"""Oak log side. mode 'main': the user's cracks; mode 'var': new crack routes between the user's top/bottom
crack positions, edge strips shared with main. Plates shaded lit-from-left (version A), darker palette."""
import sys, math, random, colorsys
from PIL import Image
mode=sys.argv[1]; seed=int(sys.argv[2]); out=sys.argv[3]
random.seed(seed); N=32
P0=[(56,43,24),(76,61,38),(95,74,43),(116,90,54),(145,113,66),(152,120,73)]
def adj(c):  # slightly darker and less saturated
    h,s,v=colorsys.rgb_to_hsv(*[x/255 for x in c]); return tuple(round(x*255) for x in colorsys.hsv_to_rgb(h,s*0.88,v*0.92))
P=[adj(c) for c in P0]
src=Image.open('/mnt/user-data/uploads/96d2fdeb-image.png').convert('RGBA'); sp=src.load()
I=[[P0.index(sp[x,y][:3]) for x in range(N)] for y in range(N)]
ucrack=[[I[y][x]==0 for x in range(N)] for y in range(N)]
B=3   # shared edge strip width
if mode=='main':
    crack=ucrack
else:
    crack=[[False]*N for _ in range(N)]
    for y in range(N):
        for x in list(range(B))+list(range(N-B,N)): crack[y][x]=ucrack[y][x]
    for y in (0,1,N-2,N-1):
        for x in range(N): crack[y][x]=ucrack[y][x]
    tops=[x for x in range(B,N-B) if ucrack[1][x]]; bots=[x for x in range(B,N-B) if ucrack[N-2][x]]
    tops=sorted(set(tops)); bots=sorted(set(bots))
    # random walks like the user's cracks: long straight runs, occasional 1 px steps, never crossing
    rows=list(range(2,N-2)); paths=[[None]*N for _ in tops]
    for i,(a0,b0) in enumerate(zip(tops,bots)): paths[i][2]=a0
    for y in rows[1:]:
        for i,(a0,b0) in enumerate(zip(tops,bots)):
            x=paths[i][y-1]; left=N-2-y; need=b0-x
            p=0.16
            if abs(need)>=left: step=(1 if need>0 else -1) if need else 0        # must head for the bottom position
            elif random.random()<p: step=random.choice((-1,1)) if random.random()<0.5 or need==0 else (1 if need>0 else -1)
            else: step=0
            nx=x+step
            lo=paths[i-1][y]+3 if i>0 else B; hi=(paths[i+1][y-1]-3) if i+1<len(tops) else N-B-1
            if nx<lo or nx>hi: nx=x if lo<=x<=hi else max(lo,min(hi,x))
            paths[i][y]=nx
    for i,(a0,b0) in enumerate(zip(tops,bots)):
        for y in rows:
            x=paths[i][y]; crack[y][x]=True
            px_=paths[i][y-1] if y>2 else x
            if abs(x-px_)>=1 and y>2: crack[y-1][x]=True     # step like the user's: an L-shaped join
    paths=[[paths[i][y] if paths[i][y] is not None else 0 for y in range(N)] for i in range(len(tops))]
    paths=[p[2:N-2] for p in paths]
    # knots: small lens-shaped loops beside a crack, like the user's "eyes"
    for _ in range(random.choice((0,1,1))):
        xs=random.choice(paths); y0=random.randint(6,N-12); L=random.randint(4,7); side=random.choice((-1,1))
        for k in range(L):
            t=math.sin(math.pi*k/(L-1)); y=y0+k
            cx=int(round(xs[y-2]+side*(1+2*t)))
            if B<=cx<N-B: crack[y][cx]=True
    # short dead-end branches
    for _ in range(random.randint(1,3)):
        xs=random.choice(paths); y=random.randint(5,N-10); x=int(round(xs[y-2])); d=random.choice((-1,1))
        for k in range(random.randint(3,6)):
            y+=1; x+=d if random.random()<0.55 else 0
            if B<=x<N-B and y<N-2: crack[y][x]=True
# shading (version A without the user's blotches for new plates)
def vn(c):
    g=[[random.random() for _ in range(c)] for _ in range(c)]; s=N/c; sm=lambda t:t*t*(3-2*t)
    def f(x,y):
        gx,gy=x/s,y/s; x0,y0=int(gx),int(gy); tx,ty=sm(gx-x0),sm(gy-y0)
        a=g[y0%c][x0%c]; b=g[y0%c][(x0+1)%c]; cc=g[(y0+1)%c][x0%c]; d=g[(y0+1)%c][(x0+1)%c]
        return (a*(1-tx)+b*tx)*(1-ty)+(cc*(1-tx)+d*tx)*ty
    return f
n1=vn(2); n2=vn(4); n3=vn(8)
keep=0.5 if mode=='main' else 0.0
val={}
for y in range(N):
    for x in range(N):
        if crack[y][x]: continue
        dl=next(d for d in range(1,N) if crack[y][(x-d)%N]); dr=next(d for d in range(1,N) if crack[y][(x+d)%N])
        w=dl+dr-1; t=(dl-0.5)/w
        v=0.6*(1-abs(t-0.38)/0.62)
        v+=-0.35*max(0,(t-0.7))/0.3
        v+=0.25*(1 if dl==1 and w>=3 else 0)
        v+=0.18*(n1(x,y*0.5)-0.5)+0.12*(n2(x,y)-0.5)
        ub=I[y][x] if I[y][x]>0 else (I[y][(x+1)%N] if I[y][(x+1)%N]>0 else 3)
        v+=0.5*(ub-3)/2                                  # the user's own blotchy plate texture, on main and variants
        if crack[(y-1)%N][x] and not crack[(y+1)%N][x]: v-=0.15
        val[(x,y)]=v
cnt=[sum(1 for y in range(N) for x in range(N) if I[y][x]==k and not ucrack[y][x]) for k in range(6)]
tot=len(val); scale=tot/sum(cnt[1:])
cnt=[round(c*scale) for c in cnt]; cnt[3]+=tot-sum(cnt[1:])
order=sorted(val,key=lambda p:val[p])
o=Image.new('RGBA',(N,N)); op=o.load(); i=0
for y in range(N):
    for x in range(N):
        if crack[y][x]: op[x,y]=P[0]+(255,)
for k in range(1,6):
    for p in order[i:i+cnt[k]]: op[p]=P[k]+(255,)
    i+=cnt[k]
if mode!='main':   # shared edge strips and top/bottom rows from main
    m=Image.open('/tmp/log2/oak_main.png').convert('RGBA'); mp=m.load()
    for y in range(N):
        for x in range(N):
            if x<B or x>=N-B or y<2 or y>=N-2: op[x,y]=mp[x,y]
o.save(out)
