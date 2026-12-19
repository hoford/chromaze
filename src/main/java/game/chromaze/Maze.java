package game.chromaze;

import java.util.Arrays;
import static java.lang.Math.*;

final class Maze {
    static final String[] GRID={
        "#####################",
        "#...................#",
        "#.#####.###.#.#.###.#",
        "#.........#...#...#.#",
        "#.#####.#.#####.#.#.#",
        "#.#...#...#...#.#...#",
        "#.#.#.###.#.#.#.#.#.#",
        "#.......#.#.#.#.#.#.#",
        "#.###.#.#.#.#.#.#.#.#",
        "#...#.#.......#.#.#.#",
        "#.#.#.###.#.###.#.#.#",
        "#.#.#.#.......#.#...#",
        "#.#.#.#.#.#.#.#.###.#",
        "#.#.#.#.#.#.#.......#",
        "#.#.#.#.#.#.###.#.#.#",
        "#...#.#...#...#...#.#",
        "#.#.#.#####.#.#####.#",
        "#.#...#...#.........#",
        "#.###.#.#.###.#####.#",
        "#...................#",
        "#####################",
    };
    static final int N=21, SIZE=N*N, HZ=30, LIMIT=180*HZ, START=-3*HZ;
    static final int[] DIR={1,N,-1,-N};
    static final int FLOOR=validate(GRID), TARGET=(3*FLOOR+4)/5;
    static final int[] SPAWN={N+1,SIZE-2-N};
    static final int RULES=Arrays.hashCode(GRID)^LIMIT^(TARGET<<16)^Arrays.hashCode(SPAWN);
    static int validate(String[] grid){
        boolean[] visited=new boolean[SIZE];
        int[] queue=new int[SIZE];
        int count=0;
        for(int i=0;i<SIZE;i++){
            if(grid[i/N].charAt(i%N)!='.')continue;
            if(i<N||i>=SIZE-N||i%N==0||i%N==N-1)throw new IllegalArgumentException("open boundary");
            queue[0]=i;count++;
        }
        int end=1;visited[queue[0]]=true;
        for(int p=0;p<end;p++)for(int d:DIR){
            int v=queue[p]+d;
            if(!visited[v]&&grid[v/N].charAt(v%N)=='.'){queue[end++]=v;visited[v]=true;}
        }
        if(end!=count)throw new IllegalArgumentException("unreachable floor "+end+"/"+count);
        return count;
    }
    static boolean open(int v){return v>=0&&v<SIZE&&GRID[v/N].charAt(v%N)=='.';}
    static final class Runner {
        double x,z,yaw;
        int cell(){return (int)z*N+(int)x;}
        boolean fits(double a,double b){
            for(int i=(int)(a-.17);i<=(int)(a+.17);i++)
                for(int j=(int)(b-.17);j<=(int)(b+.17);j++)if(!open(j*N+i))return false;
            return true;
        }
        void move(double right,double forward){
            double k=3.0/HZ/max(1,hypot(right,forward));
            double dx=k*(cos(yaw)*forward-sin(yaw)*right);
            double dz=k*(sin(yaw)*forward+cos(yaw)*right);
            if(fits(x+dx,z))x+=dx;
            if(fits(x,z+dz))z+=dz;
        }
        boolean sees(Runner other){
            int n=(int)(hypot(x-other.x,z-other.z)*30)+1;
            for(int j=1;j<n;j++)if(!open((int)(x+(other.x-x)*j/n)+N*(int)(z+(other.z-z)*j/n)))return false;
            return true;
        }
    }
    final Runner[] r={new Runner(),new Runner()};
    final int[] owner=new int[SIZE],stamp=new int[SIZE],score={FLOOR,0,0},steals=new int[3];
    final int round;
    int tick=START,revision,leader,changes;
    boolean done;
    Maze(int round){
        this.round=round;
        for(int i=0;i<2;i++){
            int spawn=SPAWN[i^((round-1)&1)];
            r[i].x=spawn%N+.5;r[i].z=spawn/N+.5;r[i].yaw=spawn==SPAWN[0]?0:PI;
        }
    }
    void claim(int tile,int team){
        if(tile<0||owner[tile]==team)return;
        int before=owner[tile];
        if(before!=0)steals[team]++;
        score[before]--;score[team]++;
        owner[tile]=team;stamp[tile]=tick;revision++;
    }
    void resolve(int a,int b){
        if(a!=b){claim(a,1);claim(b,2);}
        int front=winner();
        if(front!=0){if(leader!=0&&front!=leader)changes++;leader=front;}
        done=max(score[1],score[2])>=TARGET||tick>=LIMIT;
    }
    int winner(){return score[1]==score[2]?0:score[1]>score[2]?1:2;}
    // One fixed step is at most 0.1 tile. Collidable wall corners prevent diagonal skips.
    void step(double side,double forward,double side2,double forward2){
        if(done)return;
        if(++tick<0)return;
        if(tick==0){resolve(r[0].cell(),r[1].cell());return;}
        int a=r[0].cell(),b=r[1].cell();
        r[0].move(side,forward);r[1].move(side2,forward2);
        resolve(a==r[0].cell()?-1:r[0].cell(),b==r[1].cell()?-1:r[1].cell());
    }
    static final class Bot {
        final int[] path=new int[SIZE],queue=new int[SIZE];
        int goal=-1,think;
        double drive(Maze m,int index,int delay){
            Runner me=m.r[index];
            if(m.tick<0)return 0;
            if(goal<0||hypot(goal%N+.5-me.x,goal/N+.5-me.z)<.001){
                int here=me.cell();
                Arrays.fill(path,-1);
                path[here]=here;queue[0]=here;
                int end=1;
                search:for(int i=0;i<end;i++){
                    int v=queue[i];
                    for(int k=0;k<4;k++){
                        int t=v+DIR[(k+here+m.round+index)%4];
                        if(path[t]!=-1||!open(t))continue;
                        queue[end++]=t;path[t]=v;
                        if(m.owner[t]!=index+1){
                            while(path[t]!=here)t=path[t];
                            goal=t;break search;
                        }
                    }
                }
                double angle=atan2(goal/N+.5-me.z,goal%N+.5-me.x);
                think=cos(me.yaw-angle)<.9?delay:0;
                me.yaw=angle;
            }
            return think-->0?0:1;
        }
    }
}
