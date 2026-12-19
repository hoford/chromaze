package game.chromaze;
import android.app.*;
import android.os.*;
import android.bluetooth.*;
import android.view.*;
import android.widget.Toast;
import java.io.*;
import static java.lang.Math.*;
import static game.chromaze.Maze.*;

public class Main extends Activity implements Choreographer.FrameCallback {
    BluetoothAdapter adapter;
    World world;
    Hud hud;
    Sound sound;
    Link link;
    Maze match;
    final Maze demo=new Maze(-1);
    final Runner camera=new Runner(),other=new Runner();
    Bot bot;
    int me,ready,remoteReady;
    float side,forward,remoteSide,remoteForward,remoteYaw;
    double yaw,acc;
    long last,published,offline,lastHud;
    byte[] seen;
    boolean muted;
    final double[] distance={0,0},oldX={0,0},oldZ={0,0};
    final StringBuilder history=new StringBuilder();
    int lastScore=-1;
    public void onCreate(Bundle state){
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        SurfaceView surface=new SurfaceView(this);setContentView(surface);
        world=new World(surface);sound=new Sound(this);
        hud=new Hud(this);addContentView(hud,new ViewGroup.LayoutParams(-1,-1));
        demo.r[0].yaw=.1;demo.r[1].x=5.5;demo.r[1].z=1.46;
        for(int x=1;x<10;x++)demo.claim(N+x,x<5?1:2);
        demo.tick=120;
        if(Build.VERSION.SDK_INT>=33){
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, this::navigateBack);
        }
    }
    public void onWindowFocusChanged(boolean yes){super.onWindowFocusChanged(yes);if(yes)getWindow().getDecorView().setSystemUiVisibility(5894);}
    void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
    boolean paired(){return link!=null&&link.online&&Link.now()-link.beat<1250;}
    boolean paused(){return link!=null&&!paired()&&match!=null&&!match.done;}
    void leave(String reason){
        if(link!=null)link.cancel();
        link=null;match=null;ready=remoteReady=me=0;offline=0;seen=null;hud.reset();
        if(reason!=null)toast(reason);
    }
    // API 26–32 dispatch through Activity. API 33+ uses the callback registered above.
    @android.annotation.SuppressLint("GestureBackNavigation")
    @Override public void onBackPressed(){navigateBack();}
    private void navigateBack(){
        if(hud.settings)hud.settings=false;
        else if(match!=null||link!=null)leave(null);
        else finish();
    }
 void connect(int choice){
  if(Build.VERSION.SDK_INT>=31&&checkSelfPermission(android.Manifest.permission.BLUETOOTH_CONNECT)!=android.content.pm.PackageManager.PERMISSION_GRANTED){
   requestPermissions(new String[]{"android.permission.BLUETOOTH_CONNECT"},choice);return;
  }
  adapter=getSystemService(BluetoothManager.class).getAdapter();
  if(adapter==null){toast("Bluetooth unavailable");return;}
  if(!adapter.isEnabled()){startActivityForResult(new android.content.Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE),choice);return;}
  if(choice==1){open(null);return;}
  BluetoothDevice[] devices=adapter.getBondedDevices().toArray(new BluetoothDevice[0]);
  String[] names=new String[devices.length];
  for(int i=0;i<devices.length;i++)names[i]=devices[i].getName();
  new AlertDialog.Builder(this).setTitle(names.length==0?"Pair phones first":"Choose host").setItems(names,(d,i)->open(devices[i]))
   .setPositiveButton("Pair in Settings",(d,i)->startActivity(new android.content.Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS)))
   .setNegativeButton("Cancel",null).show();
 }
 protected void onActivityResult(int request,int result,android.content.Intent data){
  super.onActivityResult(request,result,data);if(result==RESULT_OK)connect(request);
 }
 public void onRequestPermissionsResult(int request,String[] names,int[] result){
  super.onRequestPermissionsResult(request,names,result);
  if(result.length>0&&result[0]==android.content.pm.PackageManager.PERMISSION_GRANTED)connect(request);else toast("Nearby devices permission needed");
 }
    void open(BluetoothDevice device){
        leave(null);me=device==null?0:1;
        link=new Link(adapter,device);
        publish();link.start();
    }
    void publish(){
        link.outgoing=Link.encode(match,ready,side,forward,(float)yaw,me==0);
        published=Link.now();
    }
    void play(){
        int next=match==null?1:match.round+1;
        if(link==null){begin(new Maze(next));return;}
        if(paired()){ready=ready==next?0:next;publish();}
    }
    void begin(Maze state){
        hud.settings=false;match=state;bot=new Bot();hud.reset();ready=remoteReady=0;
        acc=remoteSide=remoteForward=0;
        yaw=state.r[me].yaw;remoteYaw=(float)state.r[1].yaw;
        camera.x=state.r[me].x;camera.z=state.r[me].z;
        other.x=state.r[1-me].x;other.z=state.r[1-me].z;
        for(int i=0;i<2;i++){oldX[i]=state.r[i].x;oldZ[i]=state.r[i].z;distance[i]=0;}
        history.setLength(0);lastScore=-1;
    }
    void receive(byte[] data)throws IOException{
        DataInputStream in=new DataInputStream(new ByteArrayInputStream(data));
        remoteReady=in.readInt();
        if(me==0){
            float s=in.readFloat(),f=in.readFloat(),angle=in.readFloat();
            if(!Float.isFinite(angle)||!(abs(s)<=1&&abs(f)<=1))throw new IOException();
            if(match!=null&&in.readInt()==match.round){remoteSide=s;remoteForward=f;remoteYaw=angle;}
        }else if(in.available()>0){
            Maze m=Link.decode(in);
            if(match==null||m.round>match.round)begin(m);
            else if(m.round==match.round&&m.tick>=match.tick)match=m;
        }
    }
    void network(){
        long now=Link.now();
        if(link.error!=null){leave(link.error);return;}
        if(!paired()){
            if(link.online){link.online=false;link.disconnect();}
            if(link.lost!=0||match!=null){
                if(offline==0){offline=now;hud.reset();}
                if(now-offline>=10000)leave("Link lost • round cancelled");
            }else if(now-link.beat>90000)leave("Connection timed out");
            return;
        }
        offline=0;
        byte[] packet=link.incoming;
        if(seen!=packet)try{receive(packet);seen=packet;}catch(IOException e){leave("Incompatible game data");return;}
        if(me==0&&ready>0&&ready==remoteReady&&(match==null||match.done)){
            begin(new Maze(ready));publish();
        }
    }
    void record(){
        if(me!=0||match.tick<0)return;
        int value=match.score[1]*1000+match.score[2];
        if(value!=lastScore){
            history.append(match.tick).append(',').append(match.score[1]).append(',').append(match.score[2]).append('\n');
            lastScore=value;
        }
        if(match.done){
            String summary="round="+match.round+" orangeSpawn="+SPAWN[(match.round-1)%2]+" mode="+(link==null?"solo":"pair")+
                " seconds="+match.tick/(double)HZ+" steals="+match.steals[1]+","+match.steals[2]+" leadChanges="+match.changes+
                " result="+match.winner()+" reason="+(max(match.score[1],match.score[2])>=TARGET?"target":"time");
            android.util.Log.i("Chromaze",summary);
            try(FileOutputStream out=openFileOutput("matches.csv",MODE_APPEND)){
                out.write(("# "+summary+"\ntick,orange,blue\n"+history).getBytes(java.nio.charset.StandardCharsets.UTF_8));
            }catch(IOException ignored){}
        }
    }
    void update(double dt){
        if(match==null||paused())return;
        Runner self=match.r[me],rival=match.r[1-me];
        if(!match.done)self.yaw=yaw;
        if(me==0&&!match.done){
            acc+=dt;
            while(acc>=1.0/HZ&&!match.done){
                acc-=1.0/HZ;
                if(link==null)remoteForward=(float)bot.drive(match,1,14);
                else rival.yaw=remoteYaw;
                match.step(side,forward,remoteSide,remoteForward);record();
            }
        }
        double f=1-exp(-dt*26);
        // Never interpolate a viewpoint through the inside of a tight corner.
        camera.yaw=yaw;
        if(me==1&&!match.done&&match.tick>=0)
            {
                double remain=dt*HZ;
                while(remain>0){
                    double step=min(1,remain);
                    camera.move(side*step,forward*step);remain-=step;
                }
            }
        double dx=self.x-camera.x,dz=self.z-camera.z;
        double k=hypot(dx,dz)>.38?1:f;
        camera.x+=k*dx;camera.z+=k*dz;
        if(!camera.fits(camera.x,camera.z)){camera.x=self.x;camera.z=self.z;}
        other.x+=(rival.x-other.x)*f;other.z+=(rival.z-other.z)*f;other.yaw=rival.yaw;
        for(int i=0;i<2;i++){
            Runner p=match.r[i];
            distance[i]+=hypot(p.x-oldX[i],p.z-oldZ[i]);oldX[i]=p.x;oldZ[i]=p.z;
            if(distance[i]>.92){
                distance[i]=0;
                if(!muted){if(i==me)sound.play(0,0,.14);else sound.step(self,rival);}
            }
        }
    }
    public void doFrame(long t){
        double dt=last==0?0:min(.5,(t-last)*1e-9);last=t;
        int count=match==null?0:match.score[me+1],steals=match==null?0:match.steals[me+1];
        if(link!=null)network();
        update(dt);
        if(link!=null&&Link.now()-published>=32)publish();
        if(match==null){
            demo.r[0].yaw=.18*sin(t*4e-10);
            world.draw(t,demo,0,demo.r[0],demo.r[1]);
        }else{
            if(!muted&&match.score[me+1]>count)sound.play(match.steals[me+1]>steals?2:1,0,.29);
            world.draw(t,match,me,camera,other);
        }
        if(t-lastHud>=32_000_000L){
            hud.invalidate();lastHud=t;
        }
        Choreographer.getInstance().postFrameCallback(this);
    }
    protected void onResume(){super.onResume();if(link!=null)link.suspended=false;last=0;Choreographer.getInstance().postFrameCallback(this);}
    protected void onPause(){sound.clear();hud.reset();Choreographer.getInstance().removeFrameCallback(this);if(link!=null&&link.online){link.suspended=true;link.disconnect();}super.onPause();}
    protected void onDestroy(){if(link!=null)link.cancel();sound.close();world.close();super.onDestroy();}
}
