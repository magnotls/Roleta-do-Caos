import json,colorsys,collections,re
B={};P={}
for l in open('/tmp/blocos.txt'): _,n,j=l.rstrip('\n').split('|',2); B[n]=json.loads(j)
for l in open('/tmp/pal.txt'):
    _,t,c=l.rstrip('\n').split('|'); P[t]=[(int(x[:2],16),int(x[2:4],16),int(x[4:6],16),int(x[7:])) for x in c.split()]
MAPA={l.split('|')[0]:l.strip().split('|')[2].strip('[]').split(', ') for l in open('/tmp/cores.txt')}
TINT=(0x79,0xC0,0x5A)
def media(ts,t):
    r=[0,0,0];w=0
    for x in ts:
        for a,b,c,n in P.get(x,[]): r[0]+=a*n;r[1]+=b*n;r[2]+=c*n;w+=n
    if not w: return None
    r=[v/w+3 for v in r]
    if t: r=[v*k/255 for v,k in zip(r,TINT)]
    return tuple(min(255,v) for v in r)
def cor(c):
    h,s,v=colorsys.rgb_to_hsv(*[x/255 for x in c]); h*=360
    if v<.19 or (v<.27 and s<.3): return 'PRETO'
    if s<.13: return 'BRANCO' if v>.76 else 'CINZA'
    if h<12 or h>=345: return 'ROSA' if v>.7 and s<.55 else 'VERMELHO' if s>.42 else 'MARROM'
    if h<40:
        if v>.8 and s<.28: return 'BRANCO'
        if s>.6 and v>.62: return 'LARANJA'
        return 'AMARELO' if v>.72 and h>33 else 'MARROM'
    if h<66: return 'AMARELO' if v>.6 else 'MARROM' if h<50 else 'VERDE'
    if h<158: return 'VERDE'
    if h<197: return 'CIANO'
    if h<250: return 'AZUL'
    if h<292: return 'ROXO'
    return 'ROSA'
def auto(n):
    d=B[n]; ts=d.get('cima') or d.get('tudo') or d.get('lado') or d.get('baixo') or []
    m=media(ts,d['t']); return (cor(m),m) if m else (None,None)
