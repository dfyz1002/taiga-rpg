package taiga;

import net.minecraft.client.gui.DrawContext;
import static java.lang.Math.*;

/** Screen-space engraving over the world particles. Never touches the shader pipeline. */
final class Sigil {
    static void stroke(DrawContext d,int x,int y,int u,int v,int c){
        int steps=max(abs(x-u),abs(y-v));
        if(steps==0)return;
        for(int i=0;i<=steps;i++){
            int a=x+(u-x)*i/steps,b=y+(v-y)*i/steps;
            d.fill(a,b,a+1,b+1,c);
        }
    }
    static void draw(DrawContext d,int type,int progress,int color,boolean lance){
        int cx=d.getScaledWindowWidth()/2,cy=d.getScaledWindowHeight()/2;
        double t=System.nanoTime()/1e9;
        int n=6+type;
        int r=(int)((.09+.055*progress/100.)*d.getScaledWindowHeight());
        int pale=0xc0ffffff,ink=(color&0xffffff)|0xb0000000;
        var m=d.getMatrices();m.push();m.translate(cx,cy,0);
        for(int j=0;j<2;j++){
            int radius=r+j*7;
            int lines=60;
            for(int i=0;i<lines;i++){
                double a=(i*2*Math.PI/lines)+(j==0?t:-t)*.48,b=a+2*Math.PI/lines;
                if(j==1&&i%5==0)continue;
                stroke(d,(int)round(radius*cos(a)),(int)round(radius*sin(a)),(int)round(radius*cos(b)),(int)round(radius*sin(b)),j==0?ink:pale);
            }
        }
        for(int i=0;i<n;i++){
            double a=2*PI*i/n+t*.44;
            int x=(int)(r*cos(a)),y=(int)(r*sin(a));
            int c=i*100<n*progress?pale:ink;
            d.fill(x-2,y-2,x+3,y+3,0xaa0e2943);
            d.fill(x,y-3,x+1,y+4,c);d.fill(x-3,y,x+4,y+1,c);
            int k=r+13;
            stroke(d,(int)((r+6)*cos(a-.08)),(int)((r+6)*sin(a-.08)),(int)(k*cos(a)),(int)(k*sin(a)),ink);
            stroke(d,(int)((r+6)*cos(a+.08)),(int)((r+6)*sin(a+.08)),(int)(k*cos(a)),(int)(k*sin(a)),ink);
        }
        if(lance){
            // Faceted spear grows towards the reticle, leaving the central sight clear.
            for(int i=0;i<progress*.85;i++){
                int x=9+i,y=5+i/2,w=min(6,i/5+1);
                if(i>34)w=2;
                d.fill(x,y-w,x+1,y,0xe4c3faff);
                d.fill(x,y,x+1,y+w,0xe442aed6);
                if(i<34)d.fill(x,y,x+1,y+1,0xffffffff);
            }
        }
        m.pop();
    }
}
