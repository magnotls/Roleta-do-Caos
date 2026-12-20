# Lê os modelos e texturas do jogo e resume a paleta de cada bloco (só números, nenhuma imagem).
import zipfile,glob,json,io,os,collections,sys
from PIL import Image
js=[p for p in glob.glob(os.path.expanduser("~/.gradle/**/*.jar"),recursive=True)+glob.glob(".gradle/**/*.jar",recursive=True) if "inecraft" in p]
z=None
for p in js:
    try:
        t=zipfile.ZipFile(p)
        if "assets/minecraft/blockstates/stone.json" in t.namelist(): z=t; print("JAR",p); break
    except Exception: pass
nomes=set(z.namelist()); A="assets/minecraft/"
rd=lambda p:json.loads(z.read(p))
def limpa(s): return s.split(":")[-1]
def modelo(n):
    tex={}; pais=[]; el=None
    while n and not n.startswith("builtin"):
        p=A+"models/"+limpa(n)+".json"
        if p not in nomes: break
        m=rd(p); pais.append(limpa(n))
        for k,v in m.get("textures",{}).items(): tex.setdefault(k,v)
        if el is None: el=m.get("elements")
        n=m.get("parent")
    def res(v):
        for _ in range(9):
            if isinstance(v,dict): v=v.get("sprite") or v.get("texture") or v.get("id")
            if isinstance(v,str) and v.startswith("#"): v=tex.get(v[1:])
            else: break
        return limpa(v) if isinstance(v,str) else None
    faces=collections.defaultdict(set); tint=False
    for e in el or []:
        for f,d in e.get("faces",{}).items():
            r=res(d.get("texture"))
            if r: faces["cima" if f=="up" else "baixo" if f=="down" else "lado"].add(r)
            if f=="up" and "tintindex" in d: tint=True
    if not faces:
        for k,v in tex.items():
            r=res(v)
            if r: faces["tudo"].add(r)
    return {k:sorted(v) for k,v in faces.items()},tint
def primeiro(bs):
    if "variants" in bs:
        v=next(iter(bs["variants"].values())); v=v[0] if isinstance(v,list) else v; return [v["model"]]
    r=[]
    for m in bs.get("multipart",[]):
        a=m["apply"]; a=a[0] if isinstance(a,list) else a; r.append(a["model"])
    return r[:3]
blocos={}; usadas=set()
for n in sorted(nomes):
    if n.startswith(A+"blockstates/") and n.endswith(".json"):
        b=n.split("/")[-1][:-5]; fs=collections.defaultdict(set); ti=False
        for m in primeiro(rd(n)):
            f,t=modelo(m); ti|=t
            for k,v in f.items(): fs[k]|=set(v)
        blocos[b]={"t":int(ti),**{k:sorted(v) for k,v in fs.items()}}
        for v in fs.values(): usadas|=v
pal={}
for t in sorted(usadas):
    p=A+"textures/"+t+".png"
    if p not in nomes: continue
    im=Image.open(io.BytesIO(z.read(p))).convert("RGBA"); w=im.width; im=im.crop((0,0,w,min(w,im.height)))
    c=collections.Counter(); tot=0
    for r,g,b,a in im.getdata():
        if a>60: c[(r>>3<<3,g>>3<<3,b>>3<<3)]+=1; tot+=1
    pal[t]=[f"{r:02x}{g:02x}{b:02x}:{round(100*n/tot)}" for (r,g,b),n in c.most_common(14)] if tot else []
for b,d in blocos.items(): print("BLOCO|"+b+"|"+json.dumps(d,separators=(",",":")))
for t,c in pal.items(): print("PAL|"+t+"|"+" ".join(c))
