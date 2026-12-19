# Gera as texturas da roleta (arte original do mod).
import cairocffi as c, math, random, sys, os
import numpy as np
from PIL import Image
OUT=sys.argv[1]; os.makedirs(OUT,exist_ok=True)
S=512; R=S/2
CORES=[("vermelho",0xE02B2B),("laranja",0xF5821F),("amarelo",0xFFD11A),("verde",0x4CAF2A),("ciano",0x17BFC4),("azul",0x2450C8),("roxo",0x7A2BB5),("rosa",0xF472B0),("marrom",0x7A4A26),("cinza",0x858B90),("preto",0x1B1B20),("branco",0xF4F6F7)]
N=len(CORES); A=2*math.pi/N
rgb=lambda h:((h>>16&255)/255,(h>>8&255)/255,(h&255)/255)
def surf(): 
    s=c.ImageSurface(c.FORMAT_ARGB32,S,S); return s,c.Context(s)
def save(s,n):
    s.flush(); a=np.frombuffer(s.get_data(),np.uint8).reshape(S,S,4).astype(np.float32)
    al=a[...,3:4]; col=np.where(al>0,a[...,:3]*255/np.maximum(al,1),0)
    Image.fromarray(np.dstack([col[...,::-1],al]).clip(0,255).astype(np.uint8)).save(f"{OUT}/{n}.png")
def wedge(x,i,r):
    a=-math.pi/2+(i-.5)*A; x.move_to(R,R); x.arc(R,R,r,a,a+A); x.close_path()
random.seed(7)
# disco (gira): fatia i centrada no topo quando a rotação é -i*30 graus
s,x=surf(); RD=212
for i,(n,h) in enumerate(CORES):
    b=rgb(h); x.save(); wedge(x,i,RD); x.clip()
    x.set_source_rgb(*b); x.paint()
    p=16
    for gx in range(0,S,p):      # grão de "pixel" para lembrar bloco
        for gy in range(0,S,p):
            d=random.choice([-.075,-.035,0,0,.03,.065])
            x.set_source_rgba(*( (1,1,1) if d>0 else (0,0,0)),abs(d)*1.5); x.rectangle(gx,gy,p,p); x.fill()
    g=c.RadialGradient(R,R,60,R,R,RD); g.add_color_stop_rgba(0,0,0,0,.28); g.add_color_stop_rgba(.35,0,0,0,0); g.add_color_stop_rgba(.9,1,1,1,.10); g.add_color_stop_rgba(1,0,0,0,.18)
    x.set_source(g); x.paint(); x.restore()
for i in range(N):
    a=-math.pi/2+(i-.5)*A; x.move_to(R,R); x.line_to(R+RD*math.cos(a),R+RD*math.sin(a))
    x.set_source_rgba(.07,.06,.10,1); x.set_line_width(5); x.stroke()
save(s,"disco")
# fatia acesa (topo)
s,x=surf(); wedge(x,0,RD); g=c.RadialGradient(R,R,40,R,R,RD); g.add_color_stop_rgba(0,1,1,1,.15); g.add_color_stop_rgba(1,1,1,1,.75); x.set_source(g); x.fill_preserve(); x.set_source_rgba(1,1,1,1); x.set_line_width(8); x.stroke(); save(s,"fatia_acesa")
# sombra que escurece as outras fatias na revelação
s,x=surf(); a=-math.pi/2+A/2; x.move_to(R,R); x.arc(R,R,RD,a,a+2*math.pi-A); x.close_path(); x.set_source_rgba(.03,.02,.06,.68); x.fill(); save(s,"sombra")
# aro com lâmpadas (dois quadros)
for q in (0,1):
    s,x=surf()
    for r,w,col in ((228,44,(.07,.06,.10)),(228,34,(.20,.15,.28)),(236,10,(.31,.24,.42)),(214,6,(.12,.09,.17))):
        x.arc(R,R,r,0,7); x.set_line_width(w); x.set_source_rgb(*col); x.stroke()
    L=24
    for k in range(L):
        a=-math.pi/2+(k+.5)*2*math.pi/L; px,py=R+228*math.cos(a),R+228*math.sin(a); on=(k+q)%2==0
        if on:
            g=c.RadialGradient(px,py,2,px,py,24); g.add_color_stop_rgba(0,1,.85,.3,.75); g.add_color_stop_rgba(1,1,.7,.1,0); x.set_source(g); x.arc(px,py,24,0,7); x.fill()
        x.save(); x.translate(px,py); x.rotate(a)
        x.set_source_rgb(.07,.05,.08); x.rectangle(-10,-10,20,20); x.fill()
        x.set_source_rgb(*((1,.80,.20) if on else (.52,.36,.13))); x.rectangle(-7,-7,14,14); x.fill()
        x.set_source_rgb(*((1,.97,.75) if on else (.64,.47,.2))); x.rectangle(-7,-7,7,7); x.fill(); x.restore()
    save(s,f"aro_{q}")
# centro: cubo isométrico original
s,x=surf(); x.arc(R,R,50,0,7); x.set_source_rgb(.07,.06,.10); x.fill(); x.arc(R,R,42,0,7); x.set_source_rgb(.26,.19,.37); x.fill()
e=27; dx=e*math.cos(math.pi/6); dy=e/2
for pts,col in (([(0,-e),(dx,-dy),(0,0),(-dx,-dy)],(1,.86,.32)),([(-dx,-dy),(0,0),(0,e),(-dx,dy)],(.93,.62,.12)),([(dx,-dy),(0,0),(0,e),(dx,dy)],(.72,.42,.06))):
    x.move_to(R+pts[0][0],R+pts[0][1]); [x.line_to(R+a,R+b) for a,b in pts[1:]]; x.close_path(); x.set_source_rgb(*col); x.fill()
save(s,"centro")
# ponteiro (balança em torno do topo)
s,x=surf()
def tri(k):
    x.move_to(R-34+k,6+k*.6); x.line_to(R+34-k,6+k*.6); x.line_to(R,86-k*1.9); x.close_path()
x.set_line_join(c.LINE_JOIN_ROUND)
tri(0); x.set_source_rgb(.07,.05,.08); x.fill_preserve(); x.set_line_width(8); x.stroke()
tri(2); x.set_source_rgb(.90,.13,.16); x.fill(); tri(13); x.set_source_rgb(1,.80,.20); x.fill(); save(s,"ponteiro")
# brilho atrás da roleta
yy,xx=np.mgrid[0:256,0:256]-127.5; r=np.hypot(xx,yy)/128; al=(np.clip(1-r,0,1)**1.6*255).astype(np.uint8); w=np.full((256,256),255,np.uint8)
Image.fromarray(np.dstack([w,w,w,al])).save(f"{OUT}/brilho.png")
for f in os.listdir(OUT):
    if f.endswith(".png"): open(f"{OUT}/{f}.mcmeta","w").write('{"texture":{"blur":true,"clamp":true}}\n')
# prévia
bg=Image.new("RGBA",(S,S),(70,110,150,255))
for n in ("disco","sombra","aro_0","centro","ponteiro"): bg.alpha_composite(Image.open(f"{OUT}/{n}.png"))
b2=Image.new("RGBA",(S,S),(70,110,150,255))
for n in ("disco","fatia_acesa","aro_1","centro","ponteiro"): b2.alpha_composite(Image.open(f"{OUT}/{n}.png"))
p=Image.new("RGBA",(S*2,S)); p.paste(b2,(0,0)); p.paste(bg,(S,0)); p.save("/home/claude/arte/previa.png")
