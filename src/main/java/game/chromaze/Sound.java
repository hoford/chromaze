package game.chromaze;

import android.media.*;
import java.io.*;
import static java.lang.Math.*;

final class Sound {
    final SoundPool pool=new SoundPool.Builder().setMaxStreams(6).setAudioAttributes(
            new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).build()).build();
    // SoundPool.play can block on the device audio service. Keep it off the frame callback.
    private final android.os.HandlerThread worker=new android.os.HandlerThread("Chromaze cues");
    private final android.os.Handler cues;
    final int[] samples=new int[3];
    Sound(Main activity){
        worker.start();
        cues=new android.os.Handler(worker.getLooper());
        for(int i=0;i<3;i++)try(android.content.res.AssetFileDescriptor file=activity.getAssets().openFd("cue"+i+".wav")){
            samples[i]=pool.load(file,1);
        }catch(IOException ignored){}
    }
    void play(int id,double pan,double volume){
        float left=(float)(volume*sqrt(1-pan)),right=(float)(volume*sqrt(1+pan));
        long time=android.os.SystemClock.uptimeMillis();
        cues.post(()->{
            if(android.os.SystemClock.uptimeMillis()-time<120)
                pool.play(samples[id],left,right,1,0,1);
        });
    }
    void clear(){
        cues.removeCallbacksAndMessages(null);
    }
    void close(){
        clear();
        cues.post(()->{pool.release();worker.quitSafely();});
    }
    void step(Maze.Runner me,Maze.Runner rival){
        double x=rival.x-me.x,z=rival.z-me.z,d=hypot(x,z);
        if(d>9)return;
        play(0,(z*cos(me.yaw)-x*sin(me.yaw))/max(.01,d),.55/(1+d*.36)*(me.sees(rival)?1:.28));
    }
}
