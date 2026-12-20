import numpy as np, subprocess, sys, os
OUT=sys.argv[1]; os.makedirs(OUT,exist_ok=True); SR=44100; rng=np.random.default_rng(3)
t=lambda d:np.arange(int(SR*d))/SR
def env(x,a=.003,k=8): tt=np.arange(len(x))/SR; return x*np.minimum(tt/a,1)*np.exp(-k*tt)
def sq(f,tt,m=.35): return np.tanh(np.sin(2*np.pi*f*tt)*2.2)*m+np.sin(4*np.pi*f*tt)*.12
def mix(parts,d):
    o=np.zeros(int(SR*d)); 
    for at,x in parts: i=int(at*SR); n=min(len(x),len(o)-i); o[i:i+n]+=x[:n]
    return o
def eco(x,dl=.11,g=.28,n=3):
    o=x.copy()
    for k in range(1,n+1):
        i=int(dl*k*SR); o[i:]+=x[:-i]*g**k
    return o
def save(n,x,peak=.8):
    x=x/np.abs(x).max()*peak; f=min(len(x),400); x[-f:]*=np.linspace(1,0,f)
    subprocess.run(["ffmpeg","-y","-loglevel","error","-f","f32le","-ar",str(SR),"-ac","1","-i","-","-c:a","libvorbis","-q:a","5",f"{OUT}/{n}.ogg"],input=x.astype("<f4").tobytes(),check=True)
nota=lambda m:440*2**((m-69)/12)
def blip(m,d=.5,k=7): return env(sq(nota(m),t(d)),k=k)
def ruido(d,k): return env(rng.normal(size=int(SR*d)),a=.001,k=k)
tt=t(.07); save("tique",env(np.sin(2*np.pi*(1500-5000*tt)*tt),a=.0008,k=70)+np.pad(ruido(.02,200)*.15,(0,len(tt)-int(SR*.02))),.6)
tt=t(.9); sw=np.cumsum(nota(45)+(nota(69)-nota(45))*(tt/.9)**2)/SR; save("girar",np.sin(2*np.pi*sw)*np.sin(np.pi*tt/.9)+np.convolve(rng.normal(size=len(tt)),np.ones(24)/24,"same")*np.sin(np.pi*tt/.9)*1.2,.6)
save("revelar",eco(mix([(0,ruido(.35,14)*.25),(0,env(np.sin(2*np.pi*(150*t(.5)-110*t(.5)**2)),k=9)),(.06,blip(72,.9,4)),(.06,blip(76,.9,4)),(.06,blip(79,.9,4)),(.16,blip(84,1.1,4))],1.6)))
save("vitoria",eco(mix([(0,blip(72)),(.11,blip(76)),(.22,blip(79)),(.33,blip(84,1.2,3)),(.33,blip(79,1.2,3)*.6),(.33,blip(88,1.2,3)*.5)],1.9)))
save("derrota",mix([(0,blip(58,.35,6)),(.28,blip(57,.35,6)),(.56,blip(56,.35,6)),(.84,env(sq(nota(50)*(1-.10*t(1.1))+3*np.sin(2*np.pi*6*t(1.1)),t(1.1)),k=2.2))],2.0))
save("relogio",env(np.sin(2*np.pi*980*t(.12)),a=.001,k=38),.5)
save("urgente",mix([(0,env(sq(1245,t(.1)),k=26)),(.1,env(sq(932,t(.16)),k=20))],.28),.65)
save("passar",env(np.sin(2*np.pi*760*t(.05)),k=60),.35)
save("clicar",mix([(0,env(sq(520,t(.06)),k=45)),(.05,env(sq(780,t(.1)),k=30))],.17),.55)
save("parar",mix([(0,blip(67,.25,12)),(.1,blip(60,.4,9))],.55),.55)
# onda: estrondo grave que cresce e despenca
D=3.6; tt=t(D); n=rng.normal(size=len(tt)); g=np.cumsum(n-np.convolve(n,np.ones(900)/900,"same")); g-=np.convolve(g,np.ones(2205)/2205,"same"); g/=np.abs(g).max()
m=np.convolve(n,np.ones(14)/14,"same"); m/=np.abs(m).max()
cortes=np.zeros(len(tt)); c=.25
while c<D-.2:
    i=int(c*SR); q=ruido(.09,45)*.5; cortes[i:i+len(q)]+=q; c+=.16-.10*min(1,c/2)
queda=np.sin(2*np.pi*np.cumsum(170*np.exp(-tt*.55))/SR)
save("onda",(g*.9+m*.35*(tt/D)+cortes*.5+queda*.45)*np.minimum(tt/.4,1)*np.clip((D-tt)/.9,0,1),.85)
# volta: subida com notas
D=2.8; tt=t(D); sobe=np.sin(2*np.pi*np.cumsum(70*np.exp(tt*.62))/SR)*np.minimum(tt/.3,1)*np.clip((2.5-tt)/.3,0,1)*.3
save("voltar",eco(mix([(0,sobe)]+[(.12+i*.27,blip(k,.5,8)*.55) for i,k in enumerate((48,52,55,60,64,67,72,76))]+[(2.3,blip(84,.5,6)*.7)],D)),.7)

# a cor passou a valer: pancada grave com alarme
D=1.1; tt=t(D); save("proibido",eco(mix([(0,env(np.sin(2*np.pi*np.cumsum(150*np.exp(-tt*5)+42)/SR),k=4)*1.2),(0,ruido(.25,18)*.35),(.05,blip(51,.35,6)*.8),(.05,blip(57,.35,6)*.8),(.32,blip(51,.5,5)*.8),(.32,blip(57,.5,5)*.8)],D)),.8)
