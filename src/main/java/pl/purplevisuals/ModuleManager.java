package pl.purplevisuals;
import net.fabricmc.loader.api.FabricLoader;
import java.io.*;
import java.nio.file.*;
import java.util.*;

public final class ModuleManager {
    private static final List<VisualModule> MODULES = new ArrayList<>();
    private static final Path CONFIG = FabricLoader.getInstance().getConfigDir().resolve("purplevisuals.properties");
    static {
        add("FPS","Shows current frames per second.",ModuleCategory.HUD,true);
        add("Coordinates","Shows XYZ coordinates.",ModuleCategory.HUD,true);
        add("Keystrokes","Shows WASD and jump key states.",ModuleCategory.HUD,true);
        add("Armor HUD","Shows equipped armor durability.",ModuleCategory.HUD,true);
        add("Potions HUD","Shows active potion effects.",ModuleCategory.HUD,true);
        add("CPS Counter","Click counter; mouse input hook not implemented.",ModuleCategory.HUD,false);
        add("Player ESP","Player outlines and boxes; renderer planned.",ModuleCategory.PLAYER,false);
        add("China Hat","Cosmetic hat above your player; renderer planned.",ModuleCategory.PLAYER,false);
        add("Name Tags","Enhanced player name tags; renderer planned.",ModuleCategory.PLAYER,false);
        add("Friends","Friend list and friend highlighting; planned.",ModuleCategory.PLAYER,false);
        add("Fullbright","Raises client gamma while enabled.",ModuleCategory.WORLD,true);
        add("Custom Time","Override world time; renderer planned.",ModuleCategory.WORLD,false);
        add("Ambience","Custom world ambience; planned.",ModuleCategory.WORLD,false);
        add("Block Highlight","Custom block selection outline; planned.",ModuleCategory.WORLD,false);
        add("Custom Crosshair","Custom crosshair renderer; planned.",ModuleCategory.RENDER,false);
        add("Jump Circles","Jump/landing ring particles; planned.",ModuleCategory.RENDER,false);
        add("Trails","Projectile and movement trails; planned.",ModuleCategory.RENDER,false);
        add("Motion Blur","Camera motion blur shader; planned.",ModuleCategory.RENDER,false);
        add("Hands Shader","First-person hand shader; planned.",ModuleCategory.RENDER,false);
        add("Better Glow","Custom entity glow; planned.",ModuleCategory.RENDER,false);
        add("Hit Color","Tint target on damage; planned.",ModuleCategory.RENDER,false);
        add("Damage Particles","Particles on damage; planned.",ModuleCategory.RENDER,false);
        add("Target Render","Target portrait/render panel; planned.",ModuleCategory.COMBAT,false);
        add("Hitboxes","Custom entity hitbox rendering; planned.",ModuleCategory.COMBAT,false);
        add("Kill Effect","Visual effect on elimination; planned.",ModuleCategory.COMBAT,false);
        add("Sound Effects","Custom UI/game event sounds; planned.",ModuleCategory.MISC,false);
        add("Custom GUI","Theme and layout options for ClickGUI.",ModuleCategory.MISC,true);
    }
    private static void add(String n,String d,ModuleCategory c,boolean impl){ MODULES.add(new VisualModule(n,d,c,impl)); }
    public static List<VisualModule> in(ModuleCategory c){ return MODULES.stream().filter(m->m.category==c).toList(); }
    public static VisualModule find(String n){ return MODULES.stream().filter(m->m.name.equals(n)).findFirst().orElse(null); }
    public static void load(){
        if(!Files.exists(CONFIG)) return;
        Properties p=new Properties();
        try(InputStream in=Files.newInputStream(CONFIG)){ p.load(in); for(var m:MODULES)m.enabled=Boolean.parseBoolean(p.getProperty(m.name,"false")); }
        catch(IOException ignored){}
    }
    public static void save(){
        Properties p=new Properties(); for(var m:MODULES)p.setProperty(m.name,Boolean.toString(m.enabled));
        try{ Files.createDirectories(CONFIG.getParent()); try(OutputStream out=Files.newOutputStream(CONFIG)){p.store(out,"Purple Visuals configuration");} }catch(IOException ignored){}
    }
    private ModuleManager(){}
}
