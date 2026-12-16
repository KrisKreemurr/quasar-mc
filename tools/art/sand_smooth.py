# final sand: main = anisotropic seamless noise quantized to the user's colour counts;
# variants add extra noise that is zero within 3 px of the edges and reuse main's thresholds, so all 4 share borders.
import math, random, sys, statistics
from PIL import Image
ang=-1.95; sharp=10; N=32; T=2*math.pi/N
COL=[(163,137,104),(185,161,129),(203,182,152),(225,207,178),(237,220,192)]; CNT=[90,250,330,280,74]; PEB=(128,98,66)
ux,uy=math.cos(ang),math.sin(ang)
def field(seed):
    r=random.Random(seed); ws=[]
    for i in range(-7,8):
        for j in range(-7,8):
            k=math.hypot(i,j)
            if k<1.5 or k>4.5: continue
            c=abs(i*ux+j*uy)/k; a=(c**sharp)/k**0.9+0.06/k
            ws.append((i,j,r.uniform(0,6.3),a*r.uniform(.5,1.5)))
    return [[sum(a*math.sin(T*(i*x+j*y)+p) for i,j,p,a in ws) for y in range(N)] for x in range(N)]
def thresholds(v):
    s=sorted(v[x][y] for x in range(N) for y in range(N)); th=[]; k=0
    for c in CNT[:-1]: k+=c; th.append(s[k-1])
    return th
def quant(v,th,seed):
    r=random.Random(seed*31+7); img=Image.new('RGBA',(N,N)); o=img.load(); lv=[[0]*N for _ in range(N)]
    for x in range(N):
        for y in range(N):
            ci=sum(v[x][y]>t for t in th); lv[x][y]=ci; o[x,y]=COL[ci]+(255,)
    for _ in range(r.randint(2,4)):
        x,y=r.randrange(3,N-3),r.randrange(3,N-3)
        if lv[x][y]==0: o[x,y]=PEB+(255,)
    return img,lv
def score(lv):
    rows=[statistics.mean(lv[x][y] for x in range(N)) for y in range(N)]
    cols=[statistics.mean(lv[x][y] for y in range(N)) for x in range(N)]
    sm=lambda a:[(a[i-1]+a[i]+a[(i+1)%N])/3 for i in range(N)]
    return statistics.pstdev(sm(rows))+statistics.pstdev(sm(cols))
import sys
PFX=sys.argv[1] if len(sys.argv)>1 else 'main'
best=sorted(((score(quant(field(s),thresholds(field(s)),s)[1]),s) for s in range(1,41)))[:3]
print(best)
for rank,(sc,s) in enumerate(best):
    v=field(s); th=thresholds(v); main,_=quant(v,th,s); main.save(f'{PFX}_{rank}.png')
    for k in (2,3,4):
        e=field(1000+s*10+k)
        def win(t): return max(0,min(1,(min(t,N-1-t)-2.5)/4))   # 0 at the 3 px border, 1 deeper in
        vv=[[v[x][y]+0.9*e[x][y]*win(x)*win(y) for y in range(N)] for x in range(N)]
        quant(vv,th,s*10+k)[0].save(f'{PFX}_{rank}_v{k}.png')
