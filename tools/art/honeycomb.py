"""Keep the user's honeycomb walls/cells; re-render each cell's inside: glossy honey, capped wax, or low honey."""
import random, sys, math
from PIL import Image
from collections import deque
seed=int(sys.argv[1]); out=sys.argv[2]; capped=float(sys.argv[3]); low=float(sys.argv[4])
random.seed(seed); N=32
P=[(206,95,4),(220,118,9),(229,142,14),(242,165,29),(247,200,71),(250,217,114)]
src=Image.open('/mnt/user-data/uploads/f639a32b-image.png').convert('RGBA'); sp=src.load()
WALL={P[4],P[5]}
SEP={P[3],P[4],P[5]}
iswall=[[sp[x,y][:3] in WALL for x in range(N)] for y in range(N)]
issep=[[sp[x,y][:3] in SEP for x in range(N)] for y in range(N)]
cell=[[-1]*N for _ in range(N)]; cells=[]
for y in range(N):
    for x in range(N):
        if issep[y][x] or cell[y][x]>=0: continue
        q=deque([(x,y)]); cell[y][x]=len(cells); pts=[]
        while q:
            cx,cy=q.popleft(); pts.append((cx,cy))
            for dx,dy in ((1,0),(-1,0),(0,1),(0,-1)):
                nx,ny=(cx+dx)%N,(cy+dy)%N
                if not issep[ny][nx] and cell[ny][nx]<0: cell[ny][nx]=len(cells); q.append((nx,ny))
        cells.append(pts)
# the user's inner highlight pixels (colour 3, not wall) join the neighbouring cell
changed=True
while changed:
    changed=False
    for y in range(N):
        for x in range(N):
            if cell[y][x]>=0 or iswall[y][x]: continue
            for dx,dy in ((1,0),(-1,0),(0,1),(0,-1)):
                c=cell[(y+dy)%N][(x+dx)%N]
                if c>=0: cell[y][x]=c; cells[c].append((x,y)); changed=True; break
# distance from each interior pixel to the nearest wall, and the direction of that wall
dist={}
for y in range(N):
    for x in range(N):
        if iswall[y][x]: continue
        best=99
        for r in range(1,6):
            for dx in range(-r,r+1):
                for dy in range(-r,r+1):
                    if max(abs(dx),abs(dy))==r and iswall[(y+dy)%N][(x+dx)%N]: best=min(best,math.hypot(dx,dy))
            if best<99: break
        dist[(x,y)]=best
out_img=src.copy(); op=out_img.load()
EMPTY=float(sys.argv[6]) if len(sys.argv)>6 else 0.0
ALL=sys.argv[7] if len(sys.argv)>7 else ''
def pick(r):
    if ALL: return ALL
    if r<capped: return 'cap'
    if r<capped+low: return 'low'
    if r<capped+low+EMPTY: return 'empty'
    return 'honey'
def crosses(pts):
    xs=[p[0] for p in pts]; ys=[p[1] for p in pts]
    return (0 in xs and N-1 in xs) or (0 in ys and N-1 in ys)
base=random.Random(int(sys.argv[5]) if len(sys.argv)>5 else 1)
kinds=[]
for pts in cells:
    rb=base.random(); rv=random.random()
    kinds.append('honey' if crosses(pts) else pick(rv))   # border cells stay the user's honey: no strips at block edges
for ci,pts in enumerate(cells):
    # unwrap the cell's points around its first point to get a centre
    x0,y0=pts[0]
    un=[(x0+((x-x0+N//2)%N-N//2), y0+((y-y0+N//2)%N-N//2)) for x,y in pts]
    mx=sum(p[0] for p in un)/len(un); my=sum(p[1] for p in un)/len(un)
    k=kinds[ci]
    for (x,y),(ux,uy) in zip(pts,un):
        dx,dy=ux-mx,uy-my; d=dist[(x,y)]
        orig=P.index(sp[x,y][:3])
        lr=(dx+dy)>0.5                                 # on the lower-right side of the cell
        if k=='honey':
            c=orig                                     # the user's own honey shading
        elif k=='low':
            c=max(0,orig-1)                            # same shading, one step deeper
        elif k=='cap':
            # smooth domed wax lid in rings, like the user's honey: rim, body, lit top
            if d<1.5: c=2 if lr else 3
            elif d<2.5: c=3
            else: c=4 if not lr else 3
        else:  # empty: hollow cell, dark depth, inner face of the lower-right wall catches the light
            if d<1.5: c=3 if lr else 0
            elif d<2.5: c=1 if lr else 0
            else: c=1
        op[x,y]=P[c]+(255,)
out_img.save(out)
print(len(cells),'cells')
