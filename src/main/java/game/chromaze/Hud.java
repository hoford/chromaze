package game.chromaze;
import android.graphics.*;
import android.view.*;
import static java.lang.Math.*;
import static game.chromaze.Maze.*;

final class Hud extends View {
    static final int WHITE=0xfff7faff,SOFT=0xffc2d1dd,INK=0xff071123,PANEL=0xf0122034,ORANGE=0xffff712b,BLUE=0xff419aff,LIME=0xffcfff57;
    final Main a;
    final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    final Typeface bold=Typeface.create("sans-serif-black",Typeface.ITALIC),regular=Typeface.create("sans-serif-medium",Typeface.NORMAL);
    Canvas c;float w,h,s;
    int stick=-1,turn=-1;
    float cx,cy,tx;
    Hud(Main app){super(app);a=app;}
    void rect(float x,float y,float dx,float dy,int col,float radius){
        p.setColor(col);p.setStyle(Paint.Style.FILL);
        c.drawRoundRect(x*w,y*h,(x+dx)*w,(y+dy)*h,radius*s,radius*s,p);
    }
    void text(String str,float x,float y,float size,int col){
        p.setColor(col);p.setTextAlign(Paint.Align.CENTER);p.setTextSize(size*s);
        p.setTypeface(size>=43?bold:regular);c.drawText(str,x*w,y*h,p);
    }
    void button(String label,int x,int y,int width,int bg){
        rect(x,y,width,96,bg,19);text(label,x+width*.5f,y+62,37,bg==LIME?INK:WHITE);
    }
    void sign(int team,float x,float y,float size,int col){
        p.setColor(col);
        if(team==1){
            p.setStrokeWidth(size*s*.29f);p.setStrokeCap(Paint.Cap.ROUND);
            for(int i=-1;i<=1;i+=2)c.drawLine(x*w-size*s*.4f,y*h+size*s*.51f*i,x*w+size*s*.3f,y*h,p);
        }else for(int i=-1;i<=1;i+=2)for(int j=-1;j<=1;j+=2)c.drawCircle(x*w+i*size*s*.33f,y*h+j*size*s*.33f,size*s*.22f,p);
    }
    boolean settings;
    void displaySettings(){
        Resolution r=a.world.resolution;
        c.drawColor(0x9904101b);
        rect(205,55,1190,790,0xfa071123,38);
        text("RENDER RESOLUTION",800,155,59,WHITE);
        text("Current   "+r.width+" × "+r.height+"    •    Chrome reflections on",800,220,33,SOFT);
        for(int i=0;i<Resolution.options.length;i++){
            int value=Resolution.options[i];
            boolean unavailable=value>0&&value>=getWidth();
            String label=value==0?"Auto":value<0?"Native":value+" × "+r.pixels(value);
            int x=270+i%3*360,y=270+i/3*118;
            if(unavailable)text(label,x+170,y+62,37,0xff566477);
            else button(label,x,y,340,r.mode==value?LIME:PANEL);
        }
        text("Auto adjusts during play to target 60 FPS on this phone.",800,669,31,SOFT);
        button("Done",605,703,390,PANEL);
    }
    void choose(float x,float y){
        if(x>=605&&x<=995&&y>=703&&y<=799){settings=false;return;}
        for(int i=0;i<Resolution.options.length;i++){
            int left=270+i%3*360,top=270+i/3*118;
            int value=Resolution.options[i];
            if(x>=left&&x<=left+340&&y>=top&&y<=top+96&&value<getWidth())
                a.world.resolution.select(value);
        }
    }
    void lobby(){
        if(settings){displaySettings();return;}
        c.drawColor(0x5004101b);
        rect(75,72,753,758,0xf5081424,34);
        text("CHROMAZE",450,229,111,WHITE);
        rect(169,265,271,9,ORANGE,4);rect(448,265,271,9,BLUE,4);
        text("Paint or steal 60% of the maze to win.",450,342,34,WHITE);
        text("Left thumb to run   /   Drag right side to turn",450,396,28,SOFT);
        if(a.link==null){
            button("Solo run",142,470,618,LIME);
            button("Host",142,588,297,PANEL);button("Join",463,588,297,PANEL);
            text("Two players   •   Pair phones in Bluetooth settings",450,756,25,SOFT);
        }else{
            boolean ok=a.paired();
            text(ok?(a.me==0?"You are orange":"You are blue"):a.me==0?"Waiting for a runner…":"Connecting…",450,498,41,a.me==0?ORANGE:BLUE);
            text(ok?(a.remoteReady==1?"Rival ready":"Waiting for rival to get ready"):"Nearby Bluetooth match",450,552,29,SOFT);
            button(a.ready==1?"Ready ✓":"Ready",142,606,328,ok?LIME:PANEL);
            button("Cancel",490,606,270,PANEL);
        }
        rect(905,586,612,206,0xe5081424,22);
        sign(1,995,653,46,ORANGE);sign(2,1256,653,46,BLUE);
        text("ORANGE",1108,665,30,ORANGE);text("BLUE",1355,665,30,BLUE);
        text(TARGET+" of "+FLOOR+" tiles    /    3 minutes",1210,748,32,WHITE);
        button("Settings",960,60,290,PANEL);
        button(a.muted?"Muted":"Sound",1280,60,240,PANEL);
    }
    void race(){
        Maze m=a.match;
        rect(250,20,1100,124,0xe0071123,22);
        int sec=(max(0,LIMIT-max(0,m.tick))+HZ-1)/HZ;
        text(sec/60+":"+(sec%60<10?"0":"")+sec%60,800,88,55,WHITE);
        for(int id=1;id<=2;id++){
            int color=id==1?ORANGE:BLUE;
            sign(id,id==1?311:1288,70,39,color);
            int x=id==1?461:1139;
            float pulse=m.score[id]>=TARGET-5&&m.winner()==id?(float)(6+6*sin(m.tick*.39)):0;
            text(m.score[id]+" / "+TARGET,x,88,47+pulse,color);
            text(id==a.me+1?"YOU":"RIVAL",id==1?630:970,77,24,SOFT);
        }
        rect(290,110,1020,16,0xff586576,7);
        float unit=1020f/FLOOR;
        rect(290,110,unit*m.score[1],16,ORANGE,6);
        rect(1310-unit*m.score[2],110,unit*m.score[2],16,BLUE,6);
        for(int i:new int[]{TARGET,FLOOR-TARGET})rect(288+unit*i,104,4,28,WHITE,2);
        button("Exit",22,30,186,PANEL);button(a.muted?"Muted":"Sound",1392,30,186,PANEL);
        if(m.done){results();return;}
        if(a.paused()){
            rect(404,340,792,174,PANEL,30);
            text("Reconnecting… "+max(0,10-(Link.now()-a.offline)/1000),800,444,50,WHITE);return;
        }
        if(m.tick<HZ/2){
            rect(652,306,296,203,0xca071123,42);
            text(m.tick<0?""+((-m.tick+HZ-1)/HZ):"GO",800,452,121,LIME);
            text("Own "+TARGET+" tiles   •   "+(a.me==0?"Orange chevrons":"Blue dots"),800,567,37,WHITE);
        }
        if(m.tick>=0){
            int tile=m.r[a.me].cell(),owner=m.owner[tile];
            if(owner>0){
                float glow=max(0,1-(m.tick-m.stamp[tile])/15f);
                int col=owner==1?ORANGE:BLUE;
                rect(694,870,212,10,col,5);
                if(glow>0)rect(694,870-9*glow,212,10*glow,col,5);
                sign(owner,800,835,35,col);
            }
        }
        if(stick!=-1){
            p.setColor(0x77081829);c.drawCircle(cx,cy,113*s,p);
            p.setColor(0x99ffffff);c.drawCircle(cx+a.side*99*s,cy-a.forward*99*s,45*s,p);
        }else if(m.tick<150)text("MOVE",255,796,29,WHITE);
        if(turn==-1&&m.tick<150)text("‹   TURN   ›",1345,796,29,WHITE);
    }
    void results(){
        Maze m=a.match;
        c.drawColor(0xcf040e1d);
        rect(117,114,629,673,INK,25);
        float step=min(600*w,630*h)/N;
        for(int i=0;i<SIZE;i++)if(open(i)){
            int t=m.owner[i];p.setColor(t==0?0xff66778b:t==1?ORANGE:BLUE);
            float x=431*w+(i%N-10.5f)*step,y=450*h+(i/N-10.5f)*step;
            c.drawRect(x,y,x+step-1,y+step-1,p);
        }
        text(m.winner()==0?"DRAW":m.winner()==a.me+1?"VICTORY":"DEFEAT",1120,263,91,WHITE);
        text("Orange  "+m.score[1],965,360,39,ORANGE);text("Blue  "+m.score[2],1282,360,39,BLUE);
        text((max(m.score[1],m.score[2])>=TARGET?"Target reached":"Time up")+"  •  Margin "+abs(m.score[1]-m.score[2]),1120,444,35,WHITE);
        boolean waiting=a.ready==m.round+1;
        button(waiting?"Waiting for rival…":"Rematch",849,522,545,LIME);
        button("Lobby",849,643,545,PANEL);
        text(a.remoteReady==m.round+1?"Rival wants a rematch":"Rematch swaps starts",1120,801,29,SOFT);
    }
    protected void onDraw(Canvas canvas){
        c=canvas;w=getWidth()/1600f;h=getHeight()/900f;s=min(w,h*1.07f);
        if(a.match==null)lobby();else race();
    }
    void reset(){stick=turn=-1;a.side=a.forward=0;}
    public boolean onTouchEvent(MotionEvent e){
        int ac=e.getActionMasked(),i=e.getActionIndex(),id=e.getPointerId(i);
        float x=e.getX(i)/w,y=e.getY(i)/h;
        if(ac==MotionEvent.ACTION_CANCEL||ac==MotionEvent.ACTION_UP){reset();return true;}
        if(ac==MotionEvent.ACTION_POINTER_UP){
            if(id==stick){stick=-1;a.side=a.forward=0;}if(id==turn)turn=-1;
        }
        if(ac==MotionEvent.ACTION_DOWN||ac==MotionEvent.ACTION_POINTER_DOWN){
            if(a.match==null){
                if(settings){choose(x,y);return true;}
                if(x>=960&&x<=1250&&y>=60&&y<=156){settings=true;return true;}
                if(x>=1280&&y<165){a.muted=!a.muted;a.sound.clear();}
                else if(x>=142&&x<=760){
                    if(a.link==null){
                        if(y>=470&&y<=566)a.play();
                        if(y>=588&&y<=684)a.connect(x<450?1:2);
                    }else if(y>=606&&y<=702){if(x<480)a.play();else a.leave(null);}
                }
                return true;
            }
            if(a.match.done){
                if(x>849&&x<1394){if(y>=522&&y<=618)a.play();else if(y>=643&&y<=739)a.leave(null);}
                return true;
            }
            if(y<136&&x<214){a.leave(null);return true;}
            if(y<136&&x>1390){a.muted=!a.muted;a.sound.clear();return true;}
            if(x<800&&stick<0){stick=id;cx=e.getX(i);cy=e.getY(i);}
            else if(x>=800&&turn<0){turn=id;tx=e.getX(i);}
        }
        if(ac==MotionEvent.ACTION_MOVE){
            int k=e.findPointerIndex(stick);
            if(k>=0){
                float dx=e.getX(k)-cx,dz=cy-e.getY(k);
                float len=max(99*s,(float)hypot(dx,dz));
                a.side=dx/len;a.forward=dz/len;
            }
            k=e.findPointerIndex(turn);
            if(k>=0){a.yaw+=(e.getX(k)-tx)*3.85/getWidth();tx=e.getX(k);}
        }
        return true;
    }
}
