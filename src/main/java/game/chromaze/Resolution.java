package game.chromaze;

import android.content.SharedPreferences;
import android.view.SurfaceView;

final class Resolution {
    static final int AUTO=0, NATIVE=-1;
    static final int[] options={AUTO,960,1056,1280,1440,1600,1920,2160,NATIVE};
    private final SurfaceView surface;
    private final SharedPreferences prefs;
    private final int initial, ceiling;
    int mode, width, height;
    private int budget, frames, fastWindows;
    private long start, last, retry;

    Resolution(SurfaceView surface){
        this.surface=surface;
        prefs=surface.getContext().getSharedPreferences("display",0);
        String model=android.os.Build.MODEL;
        initial="X4000".equals(model)?2400:"Pixel XL".equals(model)?1440:1280;
        ceiling="Pixel XL".equals(model)?1440:Integer.MAX_VALUE;
        budget=initial;
        mode=prefs.getInt("width",AUTO);
        surface.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->apply());
    }

    void select(int value){
        mode=value;
        budget=initial;
        retry=start=last=0;
        fastWindows=0;
        prefs.edit().putInt("width",mode).apply();
        apply();
    }

    int pixels(int w){
        return Math.round(w*(float)surface.getHeight()/Math.max(1,surface.getWidth()));
    }

    private void apply(){
        int full=surface.getWidth();
        if(full<=0||surface.getHeight()<=0)return;
        int target=Math.min(full,mode==AUTO?budget:mode==NATIVE?full:mode);
        int h=pixels(target);
        if(width==target&&height==h)return;
        width=target;height=h;
        surface.getHolder().setFixedSize(width,height);
        start=0;
        fastWindows=0;
    }

    // Count successful Filament submissions per wall-clock window, including skipped vsyncs.
    void sample(long now,boolean rendered,boolean playing){
        if(mode!=AUTO||!playing||width==0){start=0;return;}
        if(start==0||now-last>500_000_000L){
            start=last=now;frames=fastWindows=0;return;
        }
        last=now;
        if(rendered)frames++;
        long elapsed=now-start;
        if(elapsed<5_000_000_000L)return;
        double fps=frames*1e9/elapsed;
        frames=0;start=now;
        if(fps<58){
            int lower=width;
            for(int w:options)if(w>0&&w<width)lower=w;
            budget=lower;
            retry=now+60_000_000_000L;
            fastWindows=0;
            apply();
        }else if(fps>=59.4&&now>=retry){
            if(++fastWindows<3)return;
            fastWindows=0;
            int upper=Math.min(ceiling,surface.getWidth());
            for(int w:options)if(w>width)upper=Math.min(upper,w);
            if(upper>width){budget=upper;apply();}
        }else fastWindows=0;
    }
}
