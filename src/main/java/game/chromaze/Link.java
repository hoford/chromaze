package game.chromaze;

import android.bluetooth.*;
import android.os.SystemClock;
import java.io.*;
import java.util.UUID;
import static game.chromaze.Maze.*;

// Reliable RFCOMM, complete state per revision. No delta chain to repair after a gap.
final class Link extends Thread {
    static final UUID SERVICE=UUID.fromString("dd3c6503-af5c-4c89-9599-c8f185a4ab27");
    static final int MAGIC=0x434d5a02;
    final BluetoothAdapter adapter;
    final BluetoothDevice target;
    final boolean host;
    volatile BluetoothSocket socket;
    volatile BluetoothServerSocket server;
    volatile boolean closed,online,suspended;
    volatile String error;
    volatile long beat=now(),lost;
    volatile byte[] outgoing;
    volatile byte[] incoming;
    long session;
    int sent,received;
    BluetoothDevice partner;
    static long now(){return SystemClock.elapsedRealtime();}
    Link(BluetoothAdapter a,BluetoothDevice device){
        adapter=a;target=device;host=device==null;
        if(host)session=UUID.randomUUID().getMostSignificantBits();
    }
    static byte[] encode(Maze m,int ready,float side,float forward,float yaw,boolean host){
        try{
            ByteArrayOutputStream bytes=new ByteArrayOutputStream(680);
            DataOutputStream out=new DataOutputStream(bytes);
            out.writeInt(ready);
            if(!host){
                out.writeFloat(side);out.writeFloat(forward);out.writeFloat(yaw);
                out.writeInt(m==null?0:m.round);
            }else if(m!=null){
                out.writeInt(m.round);out.writeShort(m.tick);out.writeBoolean(m.done);
                out.writeShort(m.revision);out.writeShort(m.changes);
                for(int i=0;i<2;i++){
                    Runner p=m.r[i];
                    out.writeDouble(p.x);out.writeDouble(p.z);out.writeFloat((float)p.yaw);
                    out.writeShort(m.steals[i+1]);
                }
                for(int i=0;i<SIZE;i++)if(open(i))out.writeShort((m.owner[i]<<14)|m.stamp[i]);
            }
            return bytes.toByteArray();
        }catch(IOException e){throw new AssertionError(e);}
    }
    static Maze decode(DataInputStream in)throws IOException{
        Maze m=new Maze(in.readInt());m.tick=in.readShort();m.done=in.readBoolean();
        m.revision=in.readUnsignedShort();m.changes=in.readUnsignedShort();
        if(m.round<1||m.tick<START||m.tick>LIMIT)throw new IOException();
        for(int i=0;i<2;i++){
            Runner p=m.r[i];p.x=in.readDouble();p.z=in.readDouble();p.yaw=in.readFloat();
            if(!(p.x>=1&&p.x<20&&p.z>=1&&p.z<20&&Double.isFinite(p.yaw))||!open(p.cell()))throw new IOException();
            m.steals[i+1]=in.readUnsignedShort();
        }
        for(int i=0;i<SIZE;i++)if(open(i)){
            int word=in.readUnsignedShort(),team=word>>14;
            if(team>2)throw new IOException();
            m.owner[i]=team;m.stamp[i]=word&16383;
            if(team!=0){m.score[0]--;m.score[team]++;}
        }
        return m;
    }
    void disconnect(){
        try{if(socket!=null)socket.close();}catch(IOException ignored){}
        try{if(server!=null)server.close();}catch(IOException ignored){}
    }
    void cancel(){closed=true;disconnect();interrupt();}
    void handshake(DataInputStream in,DataOutputStream out)throws IOException{
        out.writeInt(MAGIC);out.writeInt(RULES);out.writeInt(TARGET);out.writeLong(session);
        for(int v:SPAWN)out.writeInt(v);
        for(String row:GRID)out.writeUTF(row);
        out.flush();
        if(in.readInt()!=MAGIC||in.readInt()!=RULES||in.readInt()!=TARGET)throw new IOException("rules");
        long other=in.readLong();
        if(!host&&session==0)session=other;
        if(other!=session&&!(host&&other==0&&partner==null))throw new IOException("session");
        for(int v:SPAWN)if(in.readInt()!=v)throw new IOException("spawn");
        for(String row:GRID)if(!row.equals(in.readUTF()))throw new IOException("grid");
    }
    void send(DataOutputStream out)throws IOException{
        byte[] packet=outgoing;
        out.writeInt(++sent);out.writeShort(packet.length);out.write(packet);out.flush();
    }
    void receive(DataInputStream in)throws IOException{
        int seq=in.readInt(),size=in.readUnsignedShort();
        if(size<4||size>1024)throw new IOException("size");
        byte[] packet=new byte[size];in.readFully(packet);
        if(seq>received){incoming=packet;received=seq;beat=now();lost=0;online=true;}
    }
    public void run(){
        while(!closed){
            if(suspended){SystemClock.sleep(100);continue;}
            if(lost!=0&&now()-lost>=10000){error="Link lost • round cancelled";return;}
            try{
                if(host){
                    server=adapter.listenUsingRfcommWithServiceRecord("Chromaze",SERVICE);
                    if(closed)return;
                    socket=server.accept();server.close();
                    if(partner!=null&&!partner.equals(socket.getRemoteDevice()))continue;
                }else{
                    socket=target.createRfcommSocketToServiceRecord(SERVICE);
                    if(closed)return;
                    socket.connect();
                }
                DataInputStream in=new DataInputStream(new BufferedInputStream(socket.getInputStream()));
                DataOutputStream out=new DataOutputStream(new BufferedOutputStream(socket.getOutputStream()));
                handshake(in,out);
                partner=socket.getRemoteDevice();
                while(!closed){
                    long before=now();
                    if(host){receive(in);send(out);}
                    else{send(out);receive(in);Thread.sleep(Math.max(1,50-(now()-before)));}
                }
            }catch(SecurityException denied){
                error="Allow Nearby Devices in app settings to play over Bluetooth.";
                return;
            }catch(Exception ex){
                if(closed)return;
                if(partner==null){error="Could not connect. Check pairing and game version.";return;}
                if(lost==0)lost=now();
                online=false;
            }finally{disconnect();}
            SystemClock.sleep(host?100:420);
        }
    }
}
