package game.chromaze;
import static game.chromaze.Maze.*;
public class Check {
 public static void main(String[] args){
  System.out.println(FLOOR+" "+TARGET);
  assert FLOOR==220&&TARGET==132;
  Maze m=new Maze(1);
  assert !m.r[0].sees(m.r[1]);
  assert new Maze(2).r[0].cell()==m.r[1].cell();
  for(int i=0;i<SIZE;i++)if(open(i)){
   assert open(SIZE-1-i);int exits=0;
   for(int d:DIR)if(open(i+d))exits++;
   assert exits>=2;
  }
  String[] bad=GRID.clone();bad[1]="#.#"+bad[1].substring(3);bad[2]="#####################";
  try{validate(bad);throw new AssertionError();}catch(IllegalArgumentException ok){}
  for(int i=0;i<89;i++)m.step(0,1,0,1);
  assert m.score[0]==220;
  m.step(0,1,0,1);assert m.score[1]==1&&m.score[2]==1;
  m.resolve(22,22);assert m.owner[22]==1;
  m.resolve(-1,22);assert m.score[1]==0&&m.steals[2]==1;
  m.step(0,0,0,0);m.resolve(-1,22);assert m.stamp[22]==0&&m.score[2]==2;
  m=new Maze(1);m.tick=0;
  for(int i=0;i<SIZE&&!m.done;i++)if(open(i)){
   m.resolve(i,-1);assert m.done==(m.score[1]==132);
  }
  assert m.done;
  m=new Maze(1);m.tick=LIMIT-1;m.step(0,0,0,0);assert m.done&&m.winner()==0;
  m=new Maze(1);m.tick=LIMIT-1;m.claim(22,2);m.step(0,0,0,0);assert m.done&&m.winner()==2;
  // Both players cross into the same neutral square at the same instant.
  m=new Maze(1);m.tick=12;m.r[0].x=1.94;m.r[1].x=3.06;m.r[1].z=1.5;
  m.step(0,1,0,1);
  assert m.r[0].cell()==23&&m.r[1].cell()==23&&m.owner[23]==0;
  m.step(0,0,0,0);assert m.owner[23]==0;
  m=new Maze(1);m.tick=LIMIT-1;
  m.r[0].x=1.95;
  m.step(0,1,0,0);assert m.winner()==1&&m.done;
  m=new Maze(1);m.tick=0;
  m.step(1,1,0,0);assert Math.abs(Math.hypot(m.r[0].x-1.5,m.r[0].z-1.5)-.1)<1e-8;
  // Replay a two-second frame backlog as sixty fixed steps.
  m=new Maze(1);m.tick=-1;
  for(int k=0;k<=60;k++)m.step(0,1,0,0);
  assert m.score[1]==7;
  for(int i=22;i<=28;i++)assert m.owner[i]==1;
  for(int round=1;round<=10;round++){
   m=new Maze(round);Bot a=new Bot(),b=new Bot();
   while(!m.done){
    m.step(0,a.drive(m,0,round),0,b.drive(m,1,11-round));
    assert m.score[0]+m.score[1]+m.score[2]==FLOOR;
    for(Runner r:m.r)assert r.fits(r.x,r.z);
   }
   System.out.println(round+" "+m.tick/HZ+" s "+m.score[1]+" / "+m.score[2]);
  }
 }
}
