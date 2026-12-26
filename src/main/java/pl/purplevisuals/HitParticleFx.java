package pl.purplevisuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * Custom screen-space impact VFX. These are drawn as layered geometry,
 * not Minecraft's built-in particle sprites.
 */
public final class HitParticleFx {
    private static final List<Particle> ACTIVE = new ArrayList<>();
    private static final Random RANDOM = new Random();

    private static final class Particle {
        double x, y, vx, vy, rotation, spin;
        int age, life, shape, seed;
        float radius;
        Particle(double x, double y, double vx, double vy, double rotation,
                 double spin, int life, int shape, float radius, int seed) {
            this.x=x; this.y=y; this.vx=vx; this.vy=vy;
            this.rotation=rotation; this.spin=spin; this.life=life;
            this.shape=shape; this.radius=radius; this.seed=seed;
        }
    }

    public static void spawn(MinecraftClient client, String module) {
        if (client == null || client.getWindow() == null) return;
        int cx = client.getWindow().getScaledWidth() / 2;
        int cy = client.getWindow().getScaledHeight() / 2 + 18;
        int count = ModuleSettings.particleCount(module);
        int shape = ModuleSettings.hitShape(module);
        double size = ModuleSettings.size(module) / 100.0;
        double speed = ModuleSettings.speed(module) / 100.0;

        // A tight, bright burst around the hit marker, with varied trajectories.
        for (int i=0; i<count; i++) {
            double angle = (Math.PI * 2.0 * i / count) + (RANDOM.nextDouble()-.5)*.24;
            double velocity = (1.35 + RANDOM.nextDouble()*2.9) * speed;
            double offset = RANDOM.nextDouble()*5.0;
            double vx = Math.cos(angle)*velocity + (RANDOM.nextDouble()-.5)*.55;
            double vy = Math.sin(angle)*velocity - (0.45+RANDOM.nextDouble()*1.25);
            ACTIVE.add(new Particle(cx+Math.cos(angle)*offset, cy+Math.sin(angle)*offset,
                vx, vy, angle, (RANDOM.nextDouble()-.5)*.16,
                34+RANDOM.nextInt(20), shape, (float)(size*(.78+RANDOM.nextDouble()*.62)),
                RANDOM.nextInt()));
        }
    }

    public static void render(DrawContext ctx) {
        if (ACTIVE.isEmpty()) return;
        Iterator<Particle> it = ACTIVE.iterator();
        while (it.hasNext()) {
            Particle p = it.next();
            p.x += p.vx;
            p.y += p.vy;
            p.vx *= .982;
            p.vy = p.vy*.982 + .035;
            p.rotation += p.spin;
            p.age++;
            if (p.age >= p.life) { it.remove(); continue; }

            double t = (double)p.age / p.life;
            double fade = 1.0 - t;
            // Keep particles readable for most of their lifetime.
            double alphaCurve = Math.pow(fade, .62);
            int base = ModuleSettings.color("Hit Particles") & 0x00FFFFFF;
            int alpha = (int)(255 * alphaCurve * ModuleSettings.opacity("Hit Particles") / 100.0);
            int core = (alpha << 24) | base;
            int glow = ((int)(Math.min(110, alpha*.48) << 24)) | base;
            int x = (int)Math.round(p.x), y = (int)Math.round(p.y);
            int s = Math.max(3, (int)Math.round((5.5 + p.radius*2.7) * (.78 + fade*.42)));

            // Multi-layer soft halo + bright center gives the geometry contrast.
            int haloA = Math.max(0, Math.min(255, alpha/5));
            int haloB = Math.max(0, Math.min(255, alpha/3));
            ctx.fill(x-s*2, y-s*2, x+s*2+1, y+s*2+1, (haloA<<24)|base);
            ctx.fill(x-s, y-s, x+s+1, y+s+1, (haloB<<24)|base);
            drawShape(ctx, p, x, y, s, glow, core);
            // Tiny white-hot center glint, not a vanilla particle texture.
            if (alpha > 90) ctx.fill(x-1,y-1,x+2,y+2,(Math.min(220,alpha)<<24)|0x00FFFFFF);
        }
    }

    private static void drawShape(DrawContext c, Particle p, int x, int y, int s, int glow, int core) {
        switch (p.shape) {
            case 0 -> { // double cross / reticle
                c.fill(x-s*2,y-2,x+s*2+1,y+3,glow);
                c.fill(x-2,y-s*2,x+3,y+s*2+1,glow);
                c.fill(x-s,y-1,x+s+1,y+2,core);
                c.fill(x-1,y-s,x+2,y+s+1,core);
                c.fill(x-s*2,y-s*2,x-s*2+3,y-s*2+3,core);
                c.fill(x+s*2-2,y+s*2-2,x+s*2+1,y+s*2+1,core);
            }
            case 1 -> { // crisp expanding ring
                int radius = Math.max(5,s*2);
                for (int i=0;i<32;i++) {
                    double a = Math.PI*2*i/32.0 + p.rotation*.18;
                    int px=x+(int)(Math.cos(a)*radius), py=y+(int)(Math.sin(a)*radius);
                    c.fill(px-2,py-2,px+3,py+3,glow);
                    c.fill(px-1,py-1,px+2,py+2,core);
                }
                int inner=radius/2;
                for(int i=0;i<16;i++){
                    double a=Math.PI*2*i/16.0-p.rotation*.22;
                    int px=x+(int)(Math.cos(a)*inner),py=y+(int)(Math.sin(a)*inner);
                    c.fill(px-1,py-1,px+2,py+2,core);
                }
            }
            case 2 -> { // luminous orb / snowball
                int r=Math.max(3,s);
                for(int dy=-r;dy<=r;dy++) for(int dx=-r;dx<=r;dx++){
                    double d=(double)dx*dx+(double)dy*dy;
                    if(d<=r*r)c.fill(x+dx,y+dy,x+dx+1,y+dy+1,glow);
                    if(d<=(r*.66)*(r*.66))c.fill(x+dx,y+dy,x+dx+1,y+dy+1,core);
                }
                c.fill(x-r/2,y-r/2,x+1,y+1,(Math.min(220,(core>>>24)+35)<<24)|0x00FFFFFF);
            }
            case 3 -> { // rotating crystal / diamond shards
                for(int i=0;i<s+3;i++){
                    int half=Math.max(1,(int)((s+2-i)*.72));
                    c.fill(x-half-1,y-s+i-1,x+half+2,y-s+i+2,glow);
                    c.fill(x-half,y-s+i,x+half+1,y-s+i+1,core);
                    c.fill(x-half-1,y+i-1,x+half+2,y+i+2,glow);
                    c.fill(x-half,y+i,x+half+1,y+i+1,core);
                }
            }
            case 4 -> { // four-point star with diagonal sparkle
                c.fill(x-2,y-s*2,x+3,y+s*2+1,glow);
                c.fill(x-s*2,y-2,x+s*2+1,y+3,glow);
                c.fill(x-1,y-s*2,x+2,y+s*2+1,core);
                c.fill(x-s*2,y-1,x+s*2+1,y+2,core);
                for(int k=-1;k<=1;k++){
                    c.fill(x-s+k,y-s+k,x-s+k+2,y-s+k+2,core);
                    c.fill(x+s+k,y+s+k,x+s+k+2,y+s+k+2,core);
                }
            }
            default -> { // tapered energy streak with a fading tail
                int dx=(int)(Math.cos(p.rotation)*s*2.7);
                int dy=(int)(Math.sin(p.rotation)*s*2.7);
                for(int i=5;i>=0;i--){
                    int xx=x-dx*i/5, yy=y-dy*i/5;
                    int r=Math.max(1,3-i/2);
                    c.fill(xx-r-1,yy-r-1,xx+r+2,yy+r+2,glow);
                    c.fill(xx-r/2,yy-r/2,xx+r/2+1,yy+r/2+1,core);
                }
            }
        }
    }

    public static void clear() { ACTIVE.clear(); }
    private HitParticleFx() { }
}
