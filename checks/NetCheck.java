package game.chromaze;
import java.io.*;
import static game.chromaze.Maze.*;
public class NetCheck {
 public static void main(String[] args)throws Exception {
  for(int round=1;round<=10;round++){
   Maze m=new Maze(round);Bot a=new Bot(),b=new Bot();
   while(!m.done){
    m.step(0,a.drive(m,0,round),0,b.drive(m,1,11-round));
    if(!m.done&&(m.tick%2!=0||m.tick%7==0))continue;
    byte[] packet=Link.encode(m,0,0,0,0,true);
    DataInputStream in=new DataInputStream(new ByteArrayInputStream(packet));in.readInt();
    Maze peer=Link.decode(in);
    assert java.util.Arrays.equals(peer.score,m.score);
    assert java.util.Arrays.equals(peer.owner,m.owner);
    assert java.util.Arrays.equals(peer.stamp,m.stamp);
    assert peer.tick==m.tick&&peer.revision==m.revision&&peer.done==m.done&&peer.winner()==m.winner();
    for(int i=0;i<2;i++)assert peer.r[i].cell()==m.r[i].cell();
   }
  }
  System.out.println("10 paired simulations with skipped packets passed");
 }
}
