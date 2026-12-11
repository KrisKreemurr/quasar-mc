"""Polish a granite tile: soften grain edges (blend each pixel with its neighbours, then snap back to the
granite palette), keep mica crisp, add the medium bevel in granite colours. usage: pol_gra.py <src> <out>"""
import sys
from PIL import Image
src,out=sys.argv[1],sys.argv[2]
P=[(59,43,34),(106,83,70),(152,87,62),(207,132,104),(172,139,121),(199,140,120),(240,183,157),(180,109,83),(140,111,96)]
N=32
im=Image.open(src).convert('RGBA'); px=im.load()
C=[[px[x,y][:3] for x in range(N)] for y in range(N)]
def near(c): return min(P,key=lambda p:sum((a-b)**2 for a,b in zip(p,c)))
outc=[[None]*N for _ in range(N)]
for y in range(N):
    for x in range(N):
        c=C[y][x]
        if c==P[0]: outc[y][x]=c; continue                 # mica stays crisp black
        acc=[0,0,0]; wsum=0
        for dy in (-1,0,1):
            for dx in (-1,0,1):
                n=C[(y+dy)%N][(x+dx)%N]
                if n==P[0]: continue                       # don't smear mica into its neighbours
                w=4 if dx==0 and dy==0 else 1
                for i in range(3): acc[i]+=n[i]*w
                wsum+=w
        avg=[a/wsum for a in acc]
        mix=[0.55*c[i]+0.45*avg[i] for i in range(3)]    # polished: smoother, but grains still show
        outc[y][x]=near(mix)
# medium bevel, lit from the top left
for y in range(N):
    for x in range(N):
        t,l,b,r=y,x,N-1-y,N-1-x
        if b==0 or r==0: outc[y][x]=P[1]
        elif t==0 or l==0: outc[y][x]=P[6]
        elif b==1 or r==1: outc[y][x]=P[2] if outc[y][x] not in (P[0],P[1]) else outc[y][x]
        elif t==1 or l==1: outc[y][x]=P[5] if outc[y][x] in (P[2],P[7],P[1],P[8],P[4]) else (P[6] if outc[y][x] in (P[3],P[5]) else outc[y][x])
o=Image.new('RGBA',(N,N))
for y in range(N):
    for x in range(N): o.putpixel((x,y),outc[y][x]+(255,))
o.save(out)
