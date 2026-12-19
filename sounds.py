import math,random,wave,struct
random.seed(12)
for i in range(3):
 with wave.open('src/main/assets/cue%d.wav'%i,'wb') as out:
  out.setparams((1,2,22050,0,'NONE','not compressed'))
  samples=[]
  for j in range(4410):
   t=j/22050
   v=math.sin(math.tau*(110*t-230*t*t))+.22*random.uniform(-1,1) if i==0 else math.sin(math.tau*((470 if i==1 else 755)*t+(440 if i==1 else -1500)*t*t))
   samples.append(int(19000*v*math.exp(-t*(31 if i==0 else 22))*min(1,t*250)))
  out.writeframes(struct.pack('<4410h',*samples))
