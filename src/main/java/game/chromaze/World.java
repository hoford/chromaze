package game.chromaze;
import static game.chromaze.Maze.*;
import static java.lang.Math.*;
import com.google.android.filament.*;
import com.google.android.filament.gltfio.*;
import android.view.SurfaceView;
import java.nio.*;
import android.opengl.Matrix;
class World implements android.view.SurfaceHolder.Callback {
 static { Filament.init(); Gltfio.init(); }
 Engine e=Engine.create();
 Renderer renderer=e.createRenderer();
 Scene scene=e.createScene();
 View view=e.createView();
 EntityManager entities=EntityManager.get();
 int eye=entities.create(),sun=entities.create();
 Camera cam=e.createCamera(eye);
 SwapChain swap;
 UbershaderProvider provider=new UbershaderProvider(e);
 AssetLoader loader=new AssetLoader(e,provider,entities);
 ResourceLoader resources=new ResourceLoader(e);

 final android.content.res.AssetManager files;
 final java.util.ArrayList<FilamentAsset> models=new java.util.ArrayList<>();
 final Texture studio,grid,grain;
 final IndirectLight light;
 final Material material,chrome;
 final MaterialInstance mirror;
 final Texture[] views=new Texture[2];
 final TextureSampler linear=new TextureSampler(TextureSampler.MagFilter.LINEAR);
 int reflected=-1;
 final MaterialInstance floor;
 final int[] robots=new int[2];
 final float[] m=new float[16];
 int width,height,version=-1;
 Maze shown;
 final Resolution resolution;
 World(SurfaceView surface){
  files=surface.getContext().getAssets();
  view.setCamera(cam);view.setScene(scene);
  new LightManager.Builder(LightManager.Type.DIRECTIONAL).direction(.31f,-1,.44f).intensity(58000).build(e,sun);
  scene.addEntity(sun);cam.setExposure(16,1f/125,100);
  studio=studioTexture(true);
  light=new IndirectLight.Builder().reflections(studio).irradiance(1,new float[]{.66f,.72f,.91f}).intensity(49000).build(e);
  scene.setIndirectLight(light);
  load("vault");
  for(int i=0;i<2;i++)robots[i]=e.getTransformManager().getInstance(load(i==0?"orange":"blue").getRoot());
  ByteBuffer data=read("floor.filamat");
  material=new Material.Builder().payload(data,data.remaining()).build(e);
  floor=material.createInstance();
  grid=new Texture.Builder().width(N).height(N).levels(1).format(Texture.InternalFormat.RGBA8).build(e);
  floor.setParameter("stateMap",grid,new TextureSampler(TextureSampler.MagFilter.NEAREST));
  grain=new Texture.Builder().width(256).height(256).levels(9).format(Texture.InternalFormat.RGBA8).build(e);
  try(java.io.InputStream in=files.open("grain.png")){
   android.graphics.Bitmap b=android.graphics.BitmapFactory.decodeStream(in);
   ByteBuffer raw=ByteBuffer.allocateDirect(b.getByteCount());b.copyPixelsToBuffer(raw);raw.flip();b.recycle();
   grain.setImage(e,0,new Texture.PixelBufferDescriptor(raw,Texture.Format.RGBA,Texture.Type.UBYTE));grain.generateMipmaps(e);
  }catch(java.io.IOException ex){throw new IllegalStateException(ex);}
  floor.setParameter("metal",grain,new TextureSampler(TextureSampler.MinFilter.LINEAR_MIPMAP_LINEAR,TextureSampler.MagFilter.LINEAR,TextureSampler.WrapMode.REPEAT));
  for(int id:load("floor").getRenderableEntities())e.getRenderableManager().setMaterialInstanceAt(e.getRenderableManager().getInstance(id),0,floor);
  data=read("chrome.filamat");
  chrome=new Material.Builder().payload(data,data.remaining()).build(e);
  mirror=chrome.createInstance();
  mirror.setParameter("stateMap",grid,new TextureSampler(TextureSampler.MagFilter.NEAREST));
  mirror.setParameter("metal",grain,new TextureSampler(TextureSampler.MinFilter.LINEAR_MIPMAP_LINEAR,TextureSampler.MagFilter.LINEAR,TextureSampler.WrapMode.REPEAT));
  for(int i=0;i<2;i++){
   try(java.io.InputStream in=files.open((i==0?"blue":"orange")+"-views.png")){
    android.graphics.Bitmap b=android.graphics.BitmapFactory.decodeStream(in);
    ByteBuffer raw=ByteBuffer.allocateDirect(b.getByteCount());b.copyPixelsToBuffer(raw);raw.flip();
    views[i]=new Texture.Builder().width(b.getWidth()).height(b.getHeight()).levels(1).format(Texture.InternalFormat.SRGB8_A8).build(e);
    b.recycle();
    views[i].setImage(e,0,new Texture.PixelBufferDescriptor(raw,Texture.Format.RGBA,Texture.Type.UBYTE));
   }catch(java.io.IOException ex){throw new IllegalStateException(ex);}
  }
  // Let the opaque maze populate depth before expensive mirror shading.
  RenderableManager rm=e.getRenderableManager();
  for(int id:load("mirrors").getRenderableEntities()){
   int renderable=rm.getInstance(id);
   rm.setPriority(renderable,7);
   rm.setMaterialInstanceAt(renderable,0,mirror);
  }
  resolution=new Resolution(surface);
  surface.getHolder().addCallback(this);
 }
 Texture studioTexture(boolean rail){
  int n=96;
  Texture map=new Texture.Builder().width(n).height(n).levels(1).sampler(Texture.Sampler.SAMPLER_CUBEMAP)
   .format(Texture.InternalFormat.RGBA8).build(e);
  ByteBuffer bytes=ByteBuffer.allocateDirect(24*n*n);
  int[] offsets=new int[6];
  for(int f=0;f<6;f++){
   offsets[f]=bytes.position();
   for(int y=0;y<n;y++)for(int x=0;x<n;x++){
    float u=(x+.5f)/n,v=(y+.5f)/n;
    float stripe=u+.36f*v;
    int rgb=stripe<.28?0x234ca4:stripe<.41?0xfaffff:stripe<.64?0x020617:
     stripe<.735?0xc6eaff:stripe<.86?0x0b173d:stripe<.9?0xffffff:0x315595;
    if(f!=2&&v>.55)rgb=0x080e26;
    if(rail){
     if(f==2&&stripe>.49&&stripe<.62)rgb=0xfff6db;
     else if(f==2&&stripe>.72&&stripe<.90)rgb=0xffe8bf;
     else if(f!=2&&v>.48){
      float arc=u+.14f*v;
      rgb=v>.83?0x070a10:v>.756?0x38445c:v>.707?0x0c1323:
        arc<.24||arc>.91?0xc9eaff:arc<.29||arc>.87?0xfaffff:
        arc>.54&&arc<.58?0x6384b2:0x10182c;
     }
    }
    bytes.put((byte)(rgb>>16)).put((byte)(rgb>>8)).put((byte)rgb).put((byte)255);
   }
  }
  // Feather the strip lights so highlights roll across glass and curved metal.
  byte[] face=new byte[n*n*4];
  for(int base:offsets){
   for(int stride:new int[]{4,4*n}){
    bytes.position(base);bytes.get(face);
    for(int y=3;y<n-3;y++)for(int x=3;x<n-3;x++){
     for(int c=0;c<3;c++){
      int k=4*(y*n+x)+c, sum=0;
      for(int i=-3;i<=3;i++)sum+=face[k+i*stride]&255;
      bytes.put(base+k,(byte)(sum/7));
     }
    }
   }
  }
  bytes.flip();
  map.setImage(e,0,new Texture.PixelBufferDescriptor(bytes,Texture.Format.RGBA,Texture.Type.UBYTE),offsets);
  return map;
 }
 ByteBuffer read(String path){
  try(java.io.DataInputStream in=new java.io.DataInputStream(files.open(path))){
   byte[] bytes=new byte[in.available()];in.readFully(bytes);
   ByteBuffer data=ByteBuffer.allocateDirect(bytes.length);data.put(bytes);data.flip();return data;
  }catch(java.io.IOException ex){throw new IllegalStateException(ex);}
 }
 FilamentAsset load(String name){
  FilamentAsset a=loader.createAsset(read(name+".glb"));
  models.add(a);resources.loadResources(a);a.releaseSourceData();scene.addEntities(a.getEntities());return a;
 }
 void draw(long time,Maze maze,int me,Runner camera,Runner rival){
  if(swap==null||height==0)return;
  if(shown==null||shown.round!=maze.round||version!=maze.revision){
   ByteBuffer bytes=ByteBuffer.allocateDirect(SIZE*4);
   for(int i=0;i<SIZE;i++){
    bytes.put((byte)(maze.owner[i]*127)).put((byte)(maze.stamp[i]>>8)).put((byte)maze.stamp[i]).put((byte)(open(i)?255:0));
   }
   bytes.flip();grid.setImage(e,0,new Texture.PixelBufferDescriptor(bytes,Texture.Format.RGBA,Texture.Type.UBYTE));
   shown=maze;version=maze.revision;
  }
  float seconds=max(0,maze.tick)/(float)HZ;
  floor.setParameter("clock",seconds);
  mirror.setParameter("clock",seconds);
  if(reflected!=me){mirror.setParameter("runner",views[me],linear);reflected=me;}
  mirror.setParameter("eye",(float)camera.x,.49f,(float)camera.z);
  double range=hypot(camera.x-rival.x,camera.z-rival.z);
  boolean visible=range>=.19&&camera.sees(rival);
  mirror.setParameter("opponent",(float)rival.x,(float)rival.z,(float)rival.yaw,visible?1f:0f);
  for(int i=0;i<2;i++){
   Matrix.setIdentityM(m,0);
   Matrix.translateM(m,0,(float)rival.x,i==me||range<.19?-30:0,(float)rival.z);
   Matrix.rotateM(m,0,(float)(-90-toDegrees(rival.yaw)),0,1,0);
   e.getTransformManager().setTransform(robots[i],m);
  }

  cam.lookAt(camera.x,.49,camera.z,camera.x+cos(camera.yaw),.49,camera.z+sin(camera.yaw),0,1,0);
  boolean rendered=renderer.beginFrame(swap,time);
  if(rendered){renderer.render(view);renderer.endFrame();}
  resolution.sample(time,rendered,maze.round>0&&maze.tick>=0&&!maze.done);
 }
 public void surfaceCreated(android.view.SurfaceHolder h){
  android.view.Surface target=h.getSurface();
  if(android.os.Build.VERSION.SDK_INT>=30)
   target.setFrameRate(60f,android.view.Surface.FRAME_RATE_COMPATIBILITY_DEFAULT);
  swap=e.createSwapChain(target);
 }
 public void surfaceChanged(android.view.SurfaceHolder h,int f,int w,int y){width=w;height=y;view.setViewport(new Viewport(0,0,w,y));if(y>0)cam.setProjection(85,(double)w/y,.024,38,Camera.Fov.HORIZONTAL);}
 public void surfaceDestroyed(android.view.SurfaceHolder h){if(swap!=null){e.destroySwapChain(swap);swap=null;e.flushAndWait();}}
 void close(){
  surfaceDestroyed(null);e.destroyView(view);e.destroyScene(scene);
  for(FilamentAsset model:models)loader.destroyAsset(model);
  e.destroyMaterialInstance(mirror);e.destroyMaterial(chrome);
  for(Texture atlas:views)e.destroyTexture(atlas);
  e.destroyMaterialInstance(floor);e.destroyMaterial(material);e.destroyTexture(grid);e.destroyTexture(grain);
  resources.destroy();loader.destroy();provider.destroyMaterials();provider.destroy();
  e.destroyIndirectLight(light);e.destroyTexture(studio);
  e.destroyEntity(sun);e.destroyCameraComponent(eye);entities.destroy(sun);entities.destroy(eye);
  e.destroyRenderer(renderer);e.destroy();
 }
}
