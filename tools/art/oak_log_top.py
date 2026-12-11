import math, random, sys
from PIL import Image
seed=int(sys.argv[1]); out=sys.argv[2]; R=float(sys.argv[3]); checks=int(sys.argv[4]); P=float(sys.argv[5]); STRIP=len(sys.argv)>6
random.seed(seed); N=32; c=15.5
side=Image.open('/tmp/log2/oak_main.png').convert('RGBA'); spx=side.load()
BARK=sorted({spx[x,y][:3] for x in range(N) for y in range(N)},key=sum)    # darker log palette, dark -> light
WOOD=[(126,98,55),(150,116,65),(159,132,77),(175,143,85),(184,148,95),(194,157,98)]   # the user's top colours
ph=[random.uniform(0,2*math.pi) for _ in range(3)]
img=Image.new('RGBA',(N,N)); o=img.load()
rb=random.Random(1)
BRK=[dict(len=rb.uniform(6,12),gap=rb.choice([1.2,1.6]),off=rb.uniform(0,20),tones=[rb.choice([1,2,3,2,4,1]) for _ in range(6)]) for _ in range(8)]
check_ang=[random.uniform(0,2*math.pi) for _ in range(checks)]
for y in range(N):
    for x in range(N):
        dx,dy=x+.5-c,y+.5-c; a=math.atan2(dy,dx); r=(abs(dx)**P+abs(dy)**P)**(1/P)   # rounded square, like the user's
        wob=0.45*math.sin(3*a+ph[0])+0.3*math.sin(5*a+ph[1])          # slightly irregular, like a real trunk
        rr=r-wob
        if rr>R:                                                      # bark: the side texture, so colours and cracks match
            # map the corner pixels onto the side texture (radial position -> column), so the bark looks like the side
            # bark that wraps around the log: long bands following the outline, broken into long dashes
            t=rr-R
            if STRIP:                                                 # stripped: no bark, outer sapwood rings to the edge
                ring=(rr+0.6*math.sin(2*a+ph[2]))/3.1; f=ring%1.0
                idx=(4 if int(ring)%2==0 else 3) if f<0.7 else 2
                if t<0.9: idx=1
                o[x,y]=WOOD[idx]+(255,); continue
            if t<0.9: o[x,y]=BARK[0]+(255,); continue                  # dark line where bark meets wood
            band=int((t-0.9)/1.25)
            arc=(a+math.pi)*(R+t)                                     # distance along the outline
            L=BRK[band%len(BRK)]
            seg=int((arc+L['off'])//L['len'])
            gap=((arc+L['off'])%L['len'])<L['gap']
            tone=L['tones'][seg%len(L['tones'])]
            if gap: tone=0                                            # fissure between bark plates
            o[x,y]=BARK[min(tone,len(BARK)-1)]+(255,)
            continue
        if rr>R-1.0:                                                  # cambium: thin light ring just inside the bark
            o[x,y]=WOOD[4 if not STRIP else 5]+(255,); continue
        # growth rings: wide light earlywood bands, thin darker latewood lines
        ring=(rr+0.6*math.sin(2*a+ph[2]))/3.1                       # fewer, bolder rings
        f=ring%1.0; band=int(ring)
        base=3 if band%2==0 else 2                                    # alternating earlywood tones
        idx=base if f<0.7 else 1                                       # crisp latewood line
        if rr<1.6: idx=0                                              # pith
        elif rr<3.0 and f>=0.62: idx=1
        # lighting: the face is lit from the top left a touch
        if (dx+dy)<-8 and idx>=3: idx=4
        if (dx+dy)>12 and idx==3: idx=2
        # radial checks: thin drying cracks from the middle outwards
        for ca in check_ang:
            da=abs((a-ca+math.pi)%(2*math.pi)-math.pi)
            if 3.0<rr<R-2.5 and da*rr<0.55: idx=0
        o[x,y]=WOOD[idx]+(255,)
img.save(out)
