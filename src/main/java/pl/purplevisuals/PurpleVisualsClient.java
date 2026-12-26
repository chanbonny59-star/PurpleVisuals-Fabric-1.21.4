package pl.purplevisuals;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.argument;
import com.mojang.brigadier.arguments.StringArgumentType;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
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
    private static final Map<UUID,Boolean> previousGlow=new HashMap<>();
    private static int cosmeticTick=0;
    private static boolean wasOnGround=true;
    private static double lastTrailX=Double.NaN,lastTrailY=Double.NaN,lastTrailZ=Double.NaN;
    private static LivingEntity glowingTarget=null;
    private static boolean targetWasGlowing=false;
    public void onInitializeClient(){
        ModuleManager.load();
        ThemeConfig.load();
        FriendManager.load();
        registerFriendCommands();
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
            updatePlayerVisuals(client);
            updateRenderEffects(client);
        });
        HudRenderCallback.EVENT.register((drawContext,tickCounter)->renderHud(MinecraftClient.getInstance(),drawContext));
    }
    private static void registerFriendCommands(){
        ClientCommandRegistrationCallback.EVENT.register((dispatcher,registryAccess)->dispatcher.register(
            literal("pvfriend")
                .then(literal("add").then(argument("player",StringArgumentType.word()).executes(ctx->{
                    String name=StringArgumentType.getString(ctx,"player");
                    boolean added=FriendManager.add(name);
                    MinecraftClient c=MinecraftClient.getInstance();
                    if(c.player!=null)c.player.sendMessage(Text.literal((added?"Added friend: ":"Already a friend: ")+name),false);
                    return 1;
                })))
                .then(literal("remove").then(argument("player",StringArgumentType.word()).executes(ctx->{
                    String name=StringArgumentType.getString(ctx,"player");
                    boolean removed=FriendManager.remove(name);
                    MinecraftClient c=MinecraftClient.getInstance();
                    if(c.player!=null)c.player.sendMessage(Text.literal((removed?"Removed friend: ":"Friend not found: ")+name),false);
                    return 1;
                })))
                .then(literal("list").executes(ctx->{
                    MinecraftClient c=MinecraftClient.getInstance();
                    if(c.player!=null)c.player.sendMessage(Text.literal("Friends: "+(FriendManager.all().isEmpty()?"none":String.join(", ",FriendManager.all()))),false);
                    return 1;
                }))
        ));
    }
    private static void updatePlayerVisuals(MinecraftClient c){
        if(c.player==null||c.world==null)return;
        if(enabled("Player ESP")){
            for(PlayerEntity player:c.world.getPlayers()){
                if(player==c.player||FriendManager.isFriend(player.getGameProfile().getName()))continue;
                previousGlow.putIfAbsent(player.getUuid(),player.isGlowing());
                player.setGlowing(true);
            }
        }else{
            for(PlayerEntity player:c.world.getPlayers()){
                Boolean was=previousGlow.remove(player.getUuid());
                if(was!=null)player.setGlowing(was);
            }
        }
        if(enabled("China Hat")&&(++cosmeticTick%4)==0){
            double radius=.68*ModuleSettings.size("China Hat")/100.0;
            double y=c.player.getY()+c.player.getHeight()+.12;
            for(int i=0;i<18;i++){
                double a=(Math.PI*2*i)/18.0+cosmeticTick*.035;
                c.world.addParticle(ParticleTypes.END_ROD,c.player.getX()+Math.cos(a)*radius,y,c.player.getZ()+Math.sin(a)*radius,0,.002,0);
            }
        }
    }
    private static void updateRenderEffects(MinecraftClient c){
        if(c.player==null||c.world==null)return;
        boolean grounded=c.player.isOnGround();
        if(enabled("Jump Circles")&&grounded&&!wasOnGround){
            double radius=.72*ModuleSettings.size("Jump Circles")/100.0;
            for(int i=0;i<36;i++){
                double a=Math.PI*2*i/36.0;
                c.world.addParticle(ParticleTypes.END_ROD,c.player.getX()+Math.cos(a)*radius,c.player.getY()+.06,c.player.getZ()+Math.sin(a)*radius,-Math.cos(a)*.015,0,-Math.sin(a)*.015);
            }
        }
        wasOnGround=grounded;
        if(enabled("Trails")){
            double x=c.player.getX(),y=c.player.getY()+.12,z=c.player.getZ();
            if(!Double.isNaN(lastTrailX)&&c.player.squaredDistanceTo(lastTrailX,lastTrailY,lastTrailZ)>.035){
                c.world.addParticle(ParticleTypes.PORTAL,x,y,z,0,.015,0);
                if(c.world.random.nextBoolean())c.world.addParticle(ParticleTypes.END_ROD,x,y,z,0,.025,0);
            }
            lastTrailX=x;lastTrailY=y;lastTrailZ=z;
        }else{lastTrailX=Double.NaN;}
        if(enabled("Better Glow")&&c.crosshairTarget instanceof EntityHitResult hit&&hit.getEntity() instanceof LivingEntity living&&living!=c.player){
            if(glowingTarget!=living){
                if(glowingTarget!=null)glowingTarget.setGlowing(targetWasGlowing);
                glowingTarget=living;targetWasGlowing=living.isGlowing();
            }
            living.setGlowing(true);
        }else if(glowingTarget!=null){
            glowingTarget.setGlowing(targetWasGlowing);glowingTarget=null;targetWasGlowing=false;
        }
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
        if(previousTargetHealth>health && (enabled("Damage Particles")||enabled("Hit Color")||enabled("Hit Particles"))){
            for(int i=0;i<8;i++){
                double x=target.getX()+(c.world.random.nextDouble()-.5)*.8;
                double y=target.getY()+target.getHeight()*(.35+c.world.random.nextDouble()*.5);
                double z=target.getZ()+(c.world.random.nextDouble()-.5)*.8;
                if(enabled("Damage Particles"))c.world.addParticle(ParticleTypes.CRIT,x,y,z,0,.08,0);
                if(enabled("Hit Color"))c.world.addParticle(ParticleTypes.DAMAGE_INDICATOR,x,y,z,0,.06,0);
            }
        }
        if(previousTargetHealth>health && enabled("Hit Particles")) HitParticleFx.spawn(c,"Hit Particles");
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
        if(enabled("Name Tags") && c.crosshairTarget instanceof EntityHitResult nameHit && nameHit.getEntity() instanceof PlayerEntity namedPlayer && namedPlayer!=c.player){
            String tag=namedPlayer.getGameProfile().getName()+"  "+String.format("%.1f",namedPlayer.getHealth())+" HP";
            int tagX=(c.getWindow().getScaledWidth()-c.textRenderer.getWidth(tag))/2;
            line(ctx,tag,tagX,c.getWindow().getScaledHeight()/2+34,ModuleSettings.color("Name Tags"),ModuleSettings.opacity("Name Tags"));
        }
        if(enabled("Friends")&&!FriendManager.all().isEmpty()){
            String friends="FRIENDS: "+String.join(", ",FriendManager.all());
            line(ctx,friends,8,c.getWindow().getScaledHeight()-18,ModuleSettings.color("Friends"),ModuleSettings.opacity("Friends"));
        }
        if(enabled("Target Render") && c.crosshairTarget instanceof EntityHitResult hit && hit.getEntity() instanceof LivingEntity target){
            String label=target.getName().getString()+"  "+String.format("%.1f",target.getHealth())+"/"+String.format("%.1f",target.getMaxHealth())+" HP";
            int tx=(c.getWindow().getScaledWidth()-c.textRenderer.getWidth(label))/2;
            line(ctx,label,tx,c.getWindow().getScaledHeight()/2+18,ModuleSettings.color("Target Render"),ModuleSettings.opacity("Target Render"));
        }
        if(enabled("Hit Particles")) HitParticleFx.render(ctx);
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
