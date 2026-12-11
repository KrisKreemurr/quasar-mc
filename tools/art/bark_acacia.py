# acacia bark: the oak bark at half size ("smaller oak chips"). Each quadrant of the 32x32 is one of the
# 4 oak bark variants shrunk to 16x16, keeping cracks (darkest pixel of each 2x2 wins), then recoloured grey-brown.
import sys
from PIL import Image
T='/home/claude/quasar-mc/quasium/src/main/resources/assets/minecraft/textures/block/'
lum=lambda c:0.299*c[0]+0.587*c[1]+0.114*c[2]
order=sys.argv[1].split(','); out=sys.argv[2]
ACACIA=[(58,54,48),(78,73,65),(98,91,82),(116,108,97),(132,123,111),(149,140,127)]   # vanilla-like acacia bark greys
OAK=sorted({c for k in ('','2','3','4') for c in Image.open(f'{T}oak_log{k}.png').convert('RGB').getdata()},key=lum)
rank={c:i for i,c in enumerate(OAK)}; m=len(OAK)-1
img=Image.new('RGBA',(32,32)); o=img.load()
for q,k in enumerate(order):
    src=Image.open(f'{T}oak_log{k}.png').convert('RGB'); s=src.load(); qx,qy=(q%2)*16,(q//2)*16
    for y in range(16):
        for x in range(16):
            px=[s[2*x+i,2*y+j] for i in (0,1) for j in (0,1)]
            r=min(rank[p] for p in px) if min(rank[p] for p in px)<=1 else sorted(rank[p] for p in px)[1]
            o[qx+x,qy+y]=ACACIA[round(r*(len(ACACIA)-1)/m)]+(255,)
img.save(out)
