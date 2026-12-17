# bamboo planks + mosaic rebuilt from the user's designs and palette:
# round-pole shading (lit top, shaded underside, dark seam), fibre streaks, raised nodes, grey nails instead of cyan.
import random
from PIL import Image
N=32
C=[(127,110,53),(135,111,42),(156,133,57),(172,149,69),(188,165,75),(203,181,84),(217,194,98),(232,209,117)]  # user's palette, dark->light
NAIL=(196,196,190); NAIL_SH=(120,110,80)
PROFILE=[7,6,6,5,5,4,2,0]        # one 8 px pole, top to bottom: highlight, body, shade, dark seam
def pole_h(img,y0,x0,x1,r,nodes=()):
    o=img.load()
    for x in range(x0,x1):
        for k,lv in enumerate(PROFILE):
            o[x%N,(y0+k)%N]=C[lv]+(255,)
    for _ in range(int((x1-x0)/4)):                       # fibre streaks along the pole
        yy=y0+r.choice([2,3,4]); xs=r.randrange(x0,x1); L=r.randint(2,5); d=r.choice([-1,1])
        for x in range(xs,min(xs+L,x1)):
            lv=PROFILE[yy-y0]+d; o[x%N,yy%N]=C[max(0,min(7,lv))]+(255,)
    for n in nodes:                                        # raised node ring: dark | light light | dark
        for k,lv in enumerate(PROFILE):
            if k in (6,7): continue
            o[(n-1)%N,(y0+k)%N]=C[max(0,lv-2)]+(255,)
            o[n%N,(y0+k)%N]=C[min(7,lv+1)]+(255,)
            o[(n+1)%N,(y0+k)%N]=C[lv]+(255,)
            o[(n+2)%N,(y0+k)%N]=C[max(0,lv-2)]+(255,)
        o[n%N,(y0+6)%N]=C[3]+(255,); o[(n+1)%N,(y0+6)%N]=C[3]+(255,)   # node bulges into the shade
def pole_v(img,x0,y0,y1,r):
    tmp=Image.new('RGBA',(N,N)); pole_h(tmp,0,y0,y1,r)
    t=tmp.load(); o=img.load()
    for yy in range(y0,y1):
        for k in range(8): o[(x0+k)%N,yy%N]=t[yy%N,k]
def nail(img,x,y):
    o=img.load(); o[x%N,y%N]=NAIL+(255,); o[(x+1)%N,(y+1)%N]=NAIL_SH+(255,)
def planks(seed):
    r=random.Random(seed); img=Image.new('RGBA',(N,N))
    for row in range(4):
        n=r.randrange(5,25); pole_h(img,row*8,0,N,r,(n,))
        nail(img,n-4,row*8+1); nail(img,n+5,row*8+1)
    return img
def mosaic(seed):
    r=random.Random(seed); img=Image.new('RGBA',(N,N))
    for ty in range(2):
        for tx in range(2):
            x0,y0=tx*16,ty*16
            if (tx+ty)%2==0:
                for b in range(2): pole_v(img,x0+b*8,y0,y0+16,r)
            else:
                for b in range(2): pole_h(img,y0+b*8,x0,x0+16,r)
            for (nx,ny) in ((x0+1,y0+1),(x0+13,y0+1),(x0+1,y0+12),(x0+13,y0+12)): nail(img,nx,ny)
    return img
