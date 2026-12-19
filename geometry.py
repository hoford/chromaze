import re,math,json,struct,pathlib,collections
from math import sin,cos,pi,tau
out=pathlib.Path('src/main/assets')
maze=re.findall(r'"([.#]{21})"',pathlib.Path('src/main/java/game/chromaze/Maze.java').read_text())
assert len(maze)==21
parts=collections.defaultdict(list)
def tri(m,a,b,c):
 u=[x-y for x,y in zip(b,a)];v=[x-y for x,y in zip(c,a)]
 n=[u[i-2]*v[i-1]-u[i-1]*v[i-2] for i in range(3)]
 l=math.sqrt(sum(t*t for t in n))
 if l<1e-8:return
 for p in (a,b,c):
  x,y,z=p
  uv=(x,z) if m=='floor' else ((x+z)*.62,(y+.36*z)*.61)
  if m=='wall':uv=(float(abs(n[0]/l)>.5),y)
  parts[m].append((*p,*(t/l for t in n),*uv))
def quad(m,a,b,c,d):tri(m,a,b,c);tri(m,a,c,d)
def box(m,x,y,z,w,h,d,rot=0):
 pts=[(x+i*w*cos(rot)-j*h*sin(rot),y+i*w*sin(rot)+j*h*cos(rot),z+k*d) for k in (-1,1) for j in (-1,1) for i in (-1,1)]
 for face in [(0,2,3,1),(4,5,7,6),(0,1,5,4),(3,2,6,7),(1,3,7,5),(2,0,4,6)]:quad(m,*(pts[i] for i in face))
def pod(m,x,y,z,w,h,d,n=12):
 def vertex(i,j):
  a=tau*i/n;r,b=[(.04,-1),(.8,-.84),(1,-.53),(1,.46),(.8,.84),(.04,1)][j]
  return (x+w*cos(a)*r,y+h*b,z+d*sin(a)*r)
 for k in range(5):
  for i in range(n):quad(m,vertex(i,k),vertex(i,k+1),vertex(i+1,k+1),vertex(i+1,k))
def save(name):
 buf=bytearray();views=[];acc=[];mats=[];prims=[];images=[];textures=[]
 def add(data,typ,count,kind,**extra):
  views.append(dict(buffer=0,byteOffset=len(buf),byteLength=len(data)))
  buf.extend(data);buf.extend(bytes(-len(buf)%4))
  acc.append(dict(bufferView=len(views)-1,componentType=typ,count=count,type=kind,**extra))
  return len(acc)-1
 for mat,rows in parts.items():
  shade,metal,rough,glow=colors[mat]
  rgb=[(v/255)**2 for v in bytes.fromhex(shade)]
  pbr=dict(baseColorFactor=rgb+[1],metallicFactor=metal,roughnessFactor=rough)
  if mat in ('wall','brush'):
   path='build/steel/'+('scifi_panels' if mat=='wall' else 'brushed_metal')+'_albedo.png'
   data=pathlib.Path(path).read_bytes()
   images.append(dict(bufferView=len(views),mimeType='image/png'))
   views.append(dict(buffer=0,byteOffset=len(buf),byteLength=len(data)))
   buf.extend(data);buf.extend(bytes(-len(buf)%4))
   pbr['baseColorTexture']=dict(index=len(textures));textures.append(dict(source=len(images)-1))
  mats.append(dict(name=mat,pbrMetallicRoughness=pbr,emissiveFactor=[c*glow for c in rgb],doubleSided=True))
  unique={};indices=[unique.setdefault(v,len(unique)) for v in rows];verts=list(unique)
  attrs={}
  for attr,i,n in [('POSITION',0,3),('NORMAL',3,3),('TEXCOORD_0',6,2)]:
   data=[v[i:i+n] for v in verts]
   attrs[attr]=add(b''.join(struct.pack('<%df'%n,*v) for v in data),5126,len(data),'VEC%d'%n,min=list(map(min,zip(*data))),max=list(map(max,zip(*data))))
  idx=add(struct.pack('<%dI'%len(indices),*indices),5125,len(indices),'SCALAR')
  prims.append(dict(attributes=attrs,indices=idx,material=len(mats)-1))
 obj=dict(asset=dict(version='2.0'),scene=0,scenes=[dict(nodes=[0])],nodes=[dict(mesh=0)],meshes=[dict(primitives=prims)],materials=mats,accessors=acc,bufferViews=views,buffers=[dict(byteLength=len(buf))])
 if images:obj.update(images=images,textures=textures)
 j=json.dumps(obj).encode();j+=b' '*(-len(j)%4)
 (out/(name+'.glb')).write_bytes(struct.pack('<4s4I',b'glTF',2,28+len(j)+len(buf),len(j),0x4e4f534a)+j+struct.pack('<I4s',len(buf),b'BIN\0')+buf)
 parts.clear()
colors={'wall':('d6e2ed',.35,.55,0),'brush':('808d9e',.6,.42,0),'dark':('1a2030',.45,.35,0),'rim':('d9e4ef',.91,.21,0),'white':('effcff',.2,.31,1),'floor':('ffffff',0,.5,0)}
for m,c in zip(['gold','mint','violet','rose','orange','blue'],['f8db57','55ffc2','ae71ff','ff548a','ff5b12','167dff']):colors[m]=(c,.24,.27,.88)
quad('floor',(0,0,0),(0,0,21),(21,0,21),(21,0,0))
save('floor')
for z,row in enumerate(maze):
 for x,tile in enumerate(row):
  if tile!='.':continue
  X=x+.5;Z=z+.5
  accent=['gold','mint','violet','rose'][(x>10)+2*(z>10)] if max(abs(x-10),abs(z-10))>3 else 'white'
  quad('dark',(x,1.14,z),(x+1,1.14,z),(x+1,1.14,z+1),(x,1.14,z+1))
  box('brush',X,1.14,Z,.46,.015,.46)
  if (x+z)%2==0:
   box('dark',X,1.11,Z,.28,.012,.28)
   box('white',X,1.09,Z,.23,.009,.23)
  for dx,dz in [(1,0),(-1,0),(0,1),(0,-1)]:
   if maze[z+dz][x+dx]!='#':continue
   def panel(m,u,y,w,h,offset):
    cx=X+dx*(.5-offset)+dz*u;cz=Z+dz*(.5-offset)-dx*u
    def p(side,up):return (cx+dz*w*side,y+h*up,cz-dx*w*side)
    quad(m,p(-1,-1),p(-1,1),p(1,1),p(1,-1))
   panel('dark',0,.575,.5,.575,0)
   panel('wall',0,.563,.474,.403,.004)
   panel('brush',0,.10,.49,.046,.005)
   panel('rim',0,.12,.47,.012,.009)
   panel(accent,0,.046,.446,.009,.009)
   panel(accent,0,1.018,.468,.021,.008)
   panel('rim',0,1.058,.47,.008,.007)
   for sign in (-1,1):panel('rim',sign*.478,.55,.009,.418,.006)
   if (x+z)%3==0:
    panel('dark',.316,.713,.096,.145,.013)
    for k in range(1+['gold','mint','violet','rose','white'].index(accent)):
     panel(accent,.316,.81-.049*k,.061,.009,.014)
  if (x+z)%4==0 and (x,z)!=(1,1):
   # Illuminated lintels with paired braces at corridor gateways.
   if maze[z-1][x]==maze[z+1][x]=='#':
    box('rim',X,1.037,Z,.04,.045,.5)
    box(accent,X,.986,Z,.046,.009,.48)
    for side in (-1,1):
     box('dark',X,.964,Z+.45*side,.052,.078,.05)
     box(accent,X,.882,Z+.45*side,.054,.009,.05)
   elif maze[z][x-1]==maze[z][x+1]=='#':
    box('rim',X,1.037,Z,.5,.045,.04)
    box(accent,X,.986,Z,.48,.009,.046)
    for side in (-1,1):
     box('rim',X+side*.426,.946,Z,.027,.125,.044,-side*.74)
  if x%2 and z%2 and (x+z)%4==0:
   for dx,dz in [(1,1),(-1,1),(-1,-1),(1,-1)]:
    if maze[z+dz][x+dx]=='#':
     xx=X+dx*.497;zz=Z+dz*.497
     box('dark',xx,.57,zz,.041,.57,.041)
     box(accent,xx,.58,zz,.043,.366,.043)
     box('rim',xx,.974,zz,.057,.021,.057)
# Separate primitive for the custom chrome material.
walls=parts.pop('wall')
save('vault')
parts['dark']=walls
save('mirrors')
for team in ('orange','blue'):
 pod('dark',0,.43,0,.127,.17,.09)
 pod(team,0,.495,0,.141,.119,.098)
 pod('rim',0,.67,0,.136,.13,.121)
 pod(team,0,.675,0,.14,.086,.128)
 pod('dark',0,.674,-.052,.138,.062,.102)
 box('white',0,.675,-.152,.085,.009,.004)
 for side in [-1,1]:
  pod('rim',side*.069,.222,0,.052,.16,.065)
  pod(team,side*.069,.093,-.021,.064,.065,.103)
  pod(team,side*.155,.486,0,.047,.082,.063)
  pod('rim',side*.177,.382,0,.037,.08,.05)
  pod('dark',side*.177,.319,-.017,.039,.042,.046)
  box('white',side*.074,.493,.088,.019,.012,.01)
 from reflections import bake
 bake(parts,colors,team,out)
 save(team)
