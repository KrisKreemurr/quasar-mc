# lapis lazuli block 32x32 from the photo palette: mottled royal/ultramarine blue, a grey-blue matrix,
# wispy calcite streaks, and gold pyrite flecks. All noise is FFT-filtered on a 32x32 torus -> seamless.
import numpy as np
from PIL import Image
N=32
NAVY,ROYAL,ULTRA,MATRIX,PALE,CALC=(13,18,105),(32,45,170),(68,88,207),(84,91,129),(130,145,185),(167,194,230)
GOLD,GOLD_SH=(214,178,74),(156,122,48)
fy=np.fft.fftfreq(N)[:,None]; fx=np.fft.fftfreq(N)[None,:]; F=np.hypot(fx,fy); F[0,0]=1
def noise(seed,beta,lo=1.6/32):
    r=np.random.default_rng(seed); w=np.fft.fft2(r.standard_normal((N,N))); a=F**(-beta); a[F<lo]=0; a[0,0]=0
    n=np.real(np.fft.ifft2(w*a)); return (n-n.mean())/n.std()
def lapis(seed, calcite=0.10, flecks=14):
    r=np.random.default_rng(seed+99)
    blue=noise(seed,1.7)+0.25*noise(seed+1,0.8)                # mottled blue body
    img=np.zeros((N,N,3),np.uint8)
    lv=np.digitize(blue,np.quantile(blue,[0.18,0.62,0.92]))   # navy / royal / ultra / ultra-light
    for k,c in enumerate([NAVY,ROYAL,ULTRA,ULTRA]): img[lv==k]=c
    m=noise(seed+2,1.6); img[(m>1.35)&(lv<=1)]=MATRIX         # a few grey-blue matrix patches
    c=noise(seed+3,1.7,2.0/32); wisp=noise(seed+4,0.9)
    cal=c+0.45*wisp; t=np.quantile(cal,1-calcite)              # calcite clouds/streaks, top ~10 %
    img[cal>t]=PALE; img[cal>t+0.45]=CALC
    for _ in range(flecks):                                    # pyrite flecks, mostly in the blue
        y,x=r.integers(0,N,2)
        if tuple(img[y,x]) in (CALC,): continue
        img[y,x]=GOLD
        if r.random()<0.35: img[(y+1)%N,(x+1)%N]=GOLD_SH      # some 2-px flecks with a shadow
        if r.random()<0.2:  img[y,(x+1)%N]=GOLD
    return Image.fromarray(img)
