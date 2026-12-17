# put a pattern into a vanilla texture's exact colours, in vanilla's proportions (thresholds from the main tile,
# applied to all 4 tiles so the variants keep matching edges)
from PIL import Image
from collections import Counter
lum=lambda c:0.299*c[0]+0.587*c[1]+0.114*c[2]
def apply(pattern_files, vanilla_file):
    van=Image.open(vanilla_file).convert('RGB'); cnt=Counter(van.getdata()); tot=sum(cnt.values())
    V=sorted(cnt,key=lum); share=[cnt[c]/tot for c in V]
    main=Image.open(pattern_files[0]).convert('RGB'); L=sorted(lum(c) for c in main.getdata()); n=len(L)
    th=[]; acc=0
    for s in share[:-1]: acc+=s; th.append(L[min(n-1,max(0,int(acc*n)-1))])
    out=[]
    for f in pattern_files:
        im=Image.open(f).convert('RGBA'); o=im.load()
        for y in range(im.height):
            for x in range(im.width): o[x,y]=V[sum(lum(o[x,y][:3])>t for t in th)]+(255,)
        out.append(im)
    return out
