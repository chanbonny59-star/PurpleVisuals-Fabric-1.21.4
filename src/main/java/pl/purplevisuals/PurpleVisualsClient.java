package pl.purplevisuals;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.hit.EntityHitResult;
import org.lwjgl.glfw.GLFW;

public final class PurpleVisualsClient implements ClientModInitializer {
    private static KeyBinding openGuiKey;
    public static void setGuiKey(int key) {
        ModuleManager.setGuiKey(key);
        if (openGuiKey != null) {
            openGuiKey.setBoundKey(InputUtil.fromKeyCode(key, 0));
            KeyBinding.updateKeysByCode();
        }
    }
    private static double previousGamma=1.0;
    private static boolean gammaCaptured=false;
    private static boolean leftWasDown=false, rightWasDown=false;
    private static int leftCps=0, rightCps=0;
    private static long cpsWindowStart=System.currentTimeMillis();
    private static LivingEntity trackedTarget=null;
    private static float previousTargetHealth=-1;
    public void onInitializeClient(){
        ModuleManager.load();
        ThemeConfig.load();
        openGuiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.purplevisuals.open", InputUtil.Type.KEYSYM,
            ModuleManager.guiKey(), "category.purplevisuals"));
        ClientTickEvents.END_CLIENT_TICK.register(client->{
            while(openGuiKey.wasPressed()){
                if(client.currentScreen instanceof ClickGuiScreen) client.setScreen(null);
                else if(client.currentScreen==null) client.setScreen(new ClickGuiScreen());
            }
            updateClickCounter(client);
            updateFullbright(client);
            updateTargetEffects(client);
        });
        HudRenderCallback.EVENT.register((drawContext,tickCounter)->renderHud(MinecraftClient.getInstance(),drawContext));
    }
    private static void updateClickCounter(MinecraftClient c){
        if(c.getWindow()==null || c.player==null)return;
        long handle=c.getWindow().getHandle();
        boolean left=org.lwjgl.glfw.GLFW.glfwGetMouseButton(handle,org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_LEFT)==org.lwjgl.glfw.GLFW.GLFW_PRESS;
        boolean right=org.lwjgl.glfw.GLFW.glfwGetMouseButton(handle,org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_RIGHT)==org.lwjgl.glfw.GLFW.GLFW_PRESS;
        if(left&&!leftWasDown)leftCps++;
        if(right&&!rightWasDown)rightCps++;
        leftWasDown=left; rightWasDown=right;
        long now=System.currentTimeMillis();
        if(now-cpsWindowStart>=1000){leftCps=Math.min(leftCps,30);rightCps=Math.min(rightCps,30);cpsWindowStart=now;}
    }
    private static boolean enabled(String n){ var m=ModuleManager.find(n); return m!=null&&m.enabled; }
    private static void updateFullbright(MinecraftClient c){
        if(c.options==null)return;
        if(enabled("Fullbright")){
            if(!gammaCaptured){previousGamma=c.options.getGamma().getValue();gammaCaptured=true;}
            c.options.getGamma().setValue(16.0);
        } else if(gammaCaptured){c.options.getGamma().setValue(previousGamma);gammaCaptured=false;}
    }
    private static void updateTargetEffects(MinecraftClient c){
        if(c.player==null||c.world==null){trackedTarget=null;previousTargetHealth=-1;return;}
        if(!(c.crosshairTarget instanceof EntityHitResult hit) || !(hit.getEntity() instanceof LivingEntity target) || target==c.player){
            trackedTarget=null;previousTargetHealth=-1;return;
        }
        float health=target.getHealth();
        if(trackedTarget!=target){trackedTarget=target;previousTargetHealth=health;return;}
        if(previousTargetHealth>health && enabled("Damage Particles")){
            for(int i=0;i<5;i++) c.world.addParticle(ParticleTypes.CRIT,target.getX()+(c.world.random.nextDouble()-.5)*.8,target.getY()+target.getHeight()*.6,target.getZ()+(c.world.random.nextDouble()-.5)*.8,0,.08,0);
        }
        if(previousTargetHealth>0 && health<=0 && enabled("Kill Effect")){
            spawnKillEffect(c,target);
        }
        previousTargetHealth=health;
    }

    private static void spawnKillEffect(MinecraftClient c, LivingEntity target){
        if(c.world==null)return;
        String module="Kill Effect";
        int count=ModuleSettings.particleCount(module);
        int style=ModuleSettings.effectStyle(module);
        double radius=0.7*ModuleSettings.size(module)/100.0;
        double lift=0.55*ModuleSettings.duration(module)/100.0;
        for(int i=0;i<count;i++){
            double angle=(Math.PI*2.0*i)/count;
            double jitter=(c.world.random.nextDouble()-.5)*.22;
            double x=target.getX()+Math.cos(angle)*(radius+jitter);
            double z=target.getZ()+Math.sin(angle)*(radius+jitter);
            double y=target.getY()+target.getHeight()*(.25+c.world.random.nextDouble()*.65);
            double vx=Math.cos(angle)*(.025+ModuleSettings.speed(module)*.00035);
            double vz=Math.sin(angle)*(.025+ModuleSettings.speed(module)*.00035);
            double vy=.025+c.world.random.nextDouble()*.10;
            switch(style){
                case 0 -> c.world.addParticle(ParticleTypes.SOUL,x,y,z,vx,vy+lift*.05,vz);
                case 1 -> c.world.addParticle(ParticleTypes.PORTAL,x,y,z,vx,vy+lift*.08,vz);
                case 2 -> c.world.addParticle(ParticleTypes.ENCHANT,x,y,z,vx,vy+lift*.1,vz);
                case 3 -> c.world.addParticle(ParticleTypes.ELECTRIC_SPARK,x,y,z,vx*2,vy*2,vz*2);
                case 4 -> c.world.addParticle(ParticleTypes.FLAME,x,y,z,vx,vy+lift*.08,vz);
                case 5 -> c.world.addParticle(ParticleTypes.TOTEM_OF_UNDYING,x,y,z,vx,vy+lift*.12,vz);
                case 6 -> c.world.addParticle(ParticleTypes.END_ROD,x,y,z,vx,vy+lift*.16,vz);
                default -> c.world.addParticle(ParticleTypes.WITCH,x,y,z,vx,vy+lift*.08,vz);
            }
            if(i%3==0)c.world.addParticle(ParticleTypes.CRIT,x,y,z,vx*.5,vy*.5,vz*.5);
            if(ModuleSettings.glow(module)&&i%5==0)c.world.addParticle(ParticleTypes.GLOW,x,y,z,0,.015,0);
        }
        for(int ring=0;ring<2;ring++){
            int segments=Math.max(24,count/2);
            for(int i=0;i<segments;i++){
                double a=(Math.PI*2*i)/segments;
                double r=radius*(ring==0?1.0:1.55);
                c.world.addParticle(style==3?ParticleTypes.ELECTRIC_SPARK:ParticleTypes.END_ROD,
                    target.getX()+Math.cos(a)*r,target.getY()+.08+ring*.18,target.getZ()+Math.sin(a)*r,
                    Math.cos(a)*.035,.015,Math.sin(a)*.035);
            }
        }
    }
    private static void renderHud(MinecraftClient c,net.minecraft.client.gui.DrawContext ctx){
        if(c.player==null||c.world==null||c.options.hudHidden)return;
        ctx.getMatrices().push();
        float hudScale = ThemeConfig.hudScale() / 100.0f;
        ctx.getMatrices().scale(hudScale, hudScale, 1.0f);
        int y=8, purple=ThemeConfig.accent();
        if(enabled("FPS")){line(ctx,"FPS: "+c.getCurrentFps(),8,y,ModuleSettings.color("FPS"),ModuleSettings.opacity("FPS"));y+=12;}
        if(enabled("CPS Counter")){line(ctx,"CPS: "+leftCps+" | "+rightCps,8,y,ModuleSettings.color("CPS Counter"),ModuleSettings.opacity("CPS Counter"));y+=12;}
        if(enabled("Coordinates")){var p=c.player.getPos();line(ctx,String.format("XYZ: %.1f / %.1f / %.1f",p.x,p.y,p.z),8,y,ModuleSettings.color("Coordinates"),ModuleSettings.opacity("Coordinates"));y+=12;}
        if(enabled("Keystrokes")){
            String keys=(c.options.forwardKey.isPressed()?"[W]":" W ")+(c.options.leftKey.isPressed()?"[A]":" A ")+(c.options.backKey.isPressed()?"[S]":" S ")+(c.options.rightKey.isPressed()?"[D]":" D ")+(c.options.jumpKey.isPressed()?" [SPACE]":" SPACE ");
            line(ctx,keys,8,y,ModuleSettings.color("Keystrokes"),ModuleSettings.opacity("Keystrokes"));y+=12;
        }
        if(enabled("Armor HUD")){
            StringBuilder b=new StringBuilder("ARMOR: ");
            for(ItemStack s:c.player.getArmorItems()) b.append(s.isEmpty()?"-- ":s.isDamageable()? (s.getMaxDamage()-s.getDamage())+" ":"OK ");
            line(ctx,b.toString(),8,y,ModuleSettings.color("Armor HUD"),ModuleSettings.opacity("Armor HUD"));y+=12;
        }
        if(enabled("Potions HUD")) for(StatusEffectInstance e:c.player.getStatusEffects()){
            line(ctx,e.getEffectType().value().getName().getString()+" "+(e.getAmplifier()+1)+" ("+(e.getDuration()/20)+"s)",8,y,ModuleSettings.color("Potions HUD"),ModuleSettings.opacity("Potions HUD"));y+=12;
        }
        if(enabled("Target Render") && c.crosshairTarget instanceof EntityHitResult hit && hit.getEntity() instanceof LivingEntity target){
            String label=target.getName().getString()+"  "+String.format("%.1f",target.getHealth())+"/"+String.format("%.1f",target.getMaxHealth())+" HP";
            int tx=(c.getWindow().getScaledWidth()-c.textRenderer.getWidth(label))/2;
            line(ctx,label,tx,c.getWindow().getScaledHeight()/2+18,ModuleSettings.color("Target Render"),ModuleSettings.opacity("Target Render"));
        }
        if(enabled("Custom Crosshair")){
            int cx=c.getWindow().getScaledWidth()/2, cy=c.getWindow().getScaledHeight()/2;
            int arm=Math.max(2,ModuleSettings.size("Custom Crosshair")/20);
            int color=ModuleSettings.color("Custom Crosshair");
            ctx.fill(cx-1,cy-arm-2,cx+2,cy-2,color);
            ctx.fill(cx-1,cy+2,cx+2,cy+arm+2,color);
            ctx.fill(cx-arm-2,cy-1,cx-2,cy+2,color);
            ctx.fill(cx+2,cy-1,cx+arm+2,cy+2,color);
        }
        ctx.getMatrices().pop();
    }
    private static void line(net.minecraft.client.gui.DrawContext ctx,String s,int x,int y,int color){
        line(ctx,s,x,y,color,100);
    }
    private static void line(net.minecraft.client.gui.DrawContext ctx,String s,int x,int y,int color,int opacity){
        int w=MinecraftClient.getInstance().textRenderer.getWidth(s);
        int alpha=(int)(0x99*Math.max(0,Math.min(100,opacity))/100.0);
        ctx.fill(x-3,y-2,x+w+4,y+10,(alpha<<24)|0x000B0712);
        ctx.drawTextWithShadow(MinecraftClient.getInstance().textRenderer,Text.literal(s),x,y,color);
    }
}
