package pl.purplevisuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/** Screen-space hit particles drawn with custom geometry (no vanilla particle sprites). */
public final class HitParticleFx {
    private static final List<Particle> ACTIVE=new ArrayList<>();
    private static final Random RANDOM=new Random();
    private static final class Particle {
        double x,y,vx,vy,rotation,spin;
        int age,life,shape;
        Particle(double x,double y,double vx,double vy,double rotation,double spin,int life,int shape){
            this.x=x;this.y=y;this.vx=vx;this.vy=vy;this.rotation=rotation;this.spin=spin;this.life=life;this.shape=shape;
        }
    }
    public static void spawn(MinecraftClient client,String module){
        if(client==null||client.getWindow()==null)return;
        int cx=client.getWindow().getScaledWidth()/2;
        int cy=client.getWindow().getScaledHeight()/2+28;
        int count=ModuleSettings.particleCount(module);
        int shape=ModuleSettings.hitShape(module);
        double scale=ModuleSettings.size(module)/100.0;
        for(int i=0;i<count;i++){
            double a=RANDOM.nextDouble()*Math.PI*2;
            double speed=(1.1+RANDOM.nextDouble()*2.5)*ModuleSettings.speed(module)/100.0;
            double offset=RANDOM.nextDouble()*7;
            ACTIVE.add(new Particle(cx+Math.cos(a)*offset,cy+Math.sin(a)*offset,
                Math.cos(a)*speed,Math.sin(a)*speed-1.0,
                RANDOM.nextDouble()*Math.PI*2,(RANDOM.nextDouble()-.5)*.22,
                18+RANDOM.nextInt(18),shape));
        }
    }
    public static void render(DrawContext ctx){
        if(ACTIVE.isEmpty())return;
        Iterator<Particle> it=ACTIVE.iterator();
        while(it.hasNext()){
            Particle p=it.next();
            p.x+=p.vx;p.y+=p.vy;p.vy+=.075;p.vx*=.985;p.rotation+=p.spin;p.age++;
            if(p.age>=p.life){it.remove();continue;}
            double fade=1.0-(double)p.age/p.life;
            int color=ModuleSettings.color("Hit Particles");
            int alpha=(int)(255*fade*ModuleSettings.opacity("Hit Particles")/100.0);
            color=(alpha<<24)|(color&0x00FFFFFF);
            int size=Math.max(2,(int)(3.0*ModuleSettings.size("Hit Particles")/100.0*fade+.5));
            drawShape(ctx,p,(int)p.x,(int)p.y,size,color);
        }
    }
    private static void drawShape(DrawContext c,Particle p,int x,int y,int s,int color){
        switch(p.shape){
            case 0 -> { // sharp cross
                c.fill(x-s,y-1,x+s+1,y+2,color);c.fill(x-1,y-s,x+2,y+s+1,color);
            }
            case 1 -> { // hollow ring
                for(int i=0;i<16;i++){double a=Math.PI*2*i/16.0;c.fill(x+(int)(Math.cos(a)*s*1.7),y+(int)(Math.sin(a)*s*1.7),x+(int)(Math.cos(a)*s*1.7)+2,y+(int)(Math.sin(a)*s*1.7)+2,color);}
            }
            case 2 -> { // snowball / soft round particle
                for(int dy=-s;dy<=s;dy++)for(int dx=-s;dx<=s;dx++)if(dx*dx+dy*dy<=s*s)c.fill(x+dx,y+dy,x+dx+1,y+dy+1,color);
                c.fill(x-s/2,y-s/2,x+1,y+1,0x66FFFFFF);
            }
            case 3 -> { // diamond shard
                for(int i=0;i<s+2;i++){c.fill(x-i,y-s+i,x+i+1,y-s+i+1,color);c.fill(x-i,y+i,x+i+1,y+i+1,color);}
            }
            case 4 -> { // four point star
                c.fill(x-1,y-s*2,x+2,y+s*2+1,color);c.fill(x-s*2,y-1,x+s*2+1,y+2,color);
                c.fill(x-s,y-s,x+s+1,y+s+1,color);
            }
            default -> { // tiny streak
                int dx=(int)(Math.cos(p.rotation)*s*2),dy=(int)(Math.sin(p.rotation)*s*2);
                for(int i=0;i<5;i++){int xx=x-dx*i/5,yy=y-dy*i/5;c.fill(xx,yy,xx+2,yy+2,color);}
            }
        }
    }
    public static void clear(){ACTIVE.clear();}
    private HitParticleFx(){}
}
