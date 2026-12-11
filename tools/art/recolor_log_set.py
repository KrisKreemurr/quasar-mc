# recolour the finished oak log set to another wood using that wood's vanilla palettes (luminance-range mapping)
import sys, os
from PIL import Image
from collections import Counter
T='/home/claude/quasar-mc/quasium/src/main/resources/assets/minecraft/textures/block/'
U='/mnt/user-data/uploads/'
lum=lambda c:0.299*c[0]+0.587*c[1]+0.114*c[2]
def pal(img,region=None):
    im=Image.open(img).convert('RGB'); w,h=im.size
    pts=[(x,y) for x in range(w) for y in range(h) if region is None or region(x,y,w,h)]
    return sorted({im.getpixel(p) for p in pts},key=lum)
inner=lambda x,y,w,h:0<x<w-1 and 0<y<h-1
def mapper(src,dst,dark=1.0,keep=0.0):
    sl=[lum(c) for c in src]; dl=[lum(c) for c in dst]; s0,s1=min(sl),max(sl); d0,d1=min(dl),max(dl)
    # keep at least `keep` of our own contrast, so grain and rings stay readable on flat vanilla palettes
    mid=(d0+d1)/2; half=max((d1-d0)/2,keep*(s1-s0)/2); d0,d1=mid-half,mid+half
    def f(c):
        L=d0+(lum(c)-s0)/(s1-s0 or 1)*(d1-d0)
        for i in range(len(dst)-1):
            if dl[i]<=L<=dl[i+1]:
                t=(L-dl[i])/(dl[i+1]-dl[i] or 1); a,b=dst[i],dst[i+1]
                return tuple(int(round((a[k]+(b[k]-a[k])*t)*dark)) for k in range(3))
        e=dst[0] if L<dl[0] else dst[-1]; k=L/lum(e)
        return tuple(max(0,min(255,int(round(v*k*dark)))) for v in e)
    return f
wood,files=sys.argv[1],dict(a.split('=') for a in sys.argv[2:])
BARK=pal(T+'oak_log.png'); WOOD=pal(T+'stripped_oak_log.png')
TOPW=sorted({c for c in pal(T+'oak_log_top.png') if c not in BARK},key=lum)
STW=sorted(set(pal(T+'stripped_oak_log_top.png')),key=lum)
fb=mapper(BARK,pal(U+files['log']))
ft=mapper(TOPW,pal(U+files['top'],inner),keep=0.55)
fs=mapper(WOOD,pal(U+files['strip']),keep=0.55)
fst=mapper(STW,pal(U+files['top'],inner),keep=0.55)
os.makedirs(wood,exist_ok=True)
def apply(src,dst,fn):
    im=Image.open(T+src).convert('RGBA'); o=im.load()
    for y in range(im.height):
        for x in range(im.width):
            r,g,b,a=o[x,y]; o[x,y]=fn((r,g,b))+(a,)
    im.save(f'{wood}/{dst}')
for k in ('','2','3','4'):
    apply(f'oak_log{k}.png',f'{wood}_log{k}.png',fb)
    apply(f'stripped_oak_log{k}.png',f'stripped_{wood}_log{k}.png',fs)
apply('oak_log_top.png',f'{wood}_log_top.png',lambda c: fb(c) if c in BARK else ft(c))
apply('stripped_oak_log_top.png',f'stripped_{wood}_log_top.png',fst)
