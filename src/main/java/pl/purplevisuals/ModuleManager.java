package pl.purplevisuals;
import net.fabricmc.loader.api.FabricLoader;
import java.io.*;
import java.nio.file.*;
import java.util.*;

public final class ModuleManager {
    private static final List<VisualModule> MODULES = new ArrayList<>();
    private static final Path CONFIG = FabricLoader.getInstance().getConfigDir().resolve("purplevisuals.properties");
    private static int guiKey = 344; // GLFW_KEY_RIGHT_SHIFT
    static {
        add("FPS","Shows current frames per second.",ModuleCategory.HUD,true);
        add("Coordinates","Shows XYZ coordinates.",ModuleCategory.HUD,true);
        add("Keystrokes","Shows WASD and jump key states.",ModuleCategory.HUD,true);
        add("Armor HUD","Shows equipped armor durability.",ModuleCategory.HUD,true);
        add("Potions HUD","Shows active potion effects.",ModuleCategory.HUD,true);
        add("CPS Counter","Counts left and right mouse clicks per second.",ModuleCategory.HUD,true);
        add("Player ESP","Glowing outlines around other players; friends are excluded.",ModuleCategory.PLAYER,true);
        add("China Hat","Animated particle halo around your own head.",ModuleCategory.PLAYER,true);
        add("Name Tags","Displays the targeted player name and health below the crosshair.",ModuleCategory.PLAYER,true);
        add("Friends","Persistent friend list managed with /pvfriend add, remove and list.",ModuleCategory.PLAYER,true);
        add("Fullbright","Raises client gamma while enabled.",ModuleCategory.WORLD,true);
        add("Custom Time","Override world time; renderer planned.",ModuleCategory.WORLD,false);
        add("Ambience","Custom world ambience; planned.",ModuleCategory.WORLD,false);
        add("Block Highlight","Custom block selection outline; planned.",ModuleCategory.WORLD,false);
        add("Custom Crosshair","Draws a configurable purple crosshair overlay.",ModuleCategory.RENDER,true);
        add("Hit Particles","Custom animated crosses, rings, snowballs, diamonds, stars and streaks on hit.",ModuleCategory.RENDER,true);
        add("Jump Circles","Animated particle ring when you land after a jump.",ModuleCategory.RENDER,true);
        add("Trails","Leaves a configurable particle trail behind your moving player.",ModuleCategory.RENDER,true);
        add("Motion Blur","Camera motion blur shader; planned.",ModuleCategory.RENDER,false);
        add("Hands Shader","First-person hand shader; planned.",ModuleCategory.RENDER,false);
        add("Better Glow","Applies a glow outline to the entity under your crosshair.",ModuleCategory.RENDER,true);
        add("Hit Color","Emits colored impact particles when the targeted entity takes damage.",ModuleCategory.RENDER,true);
        add("Damage Particles","Purple critical particles when target takes damage.",ModuleCategory.RENDER,true);
        add("Target Render","Shows the name and health of the entity under your crosshair.",ModuleCategory.COMBAT,true);
        add("Hitboxes","Custom entity hitbox rendering; planned.",ModuleCategory.COMBAT,false);
        add("Kill Effect","Purple soul/portal burst when the aimed-at living target dies.",ModuleCategory.COMBAT,true);
        add("Sound Effects","Custom UI/game event sounds; planned.",ModuleCategory.MISC,false);
        add("Custom GUI","Theme and layout options for ClickGUI.",ModuleCategory.MISC,true);
    }
    private static void add(String n,String d,ModuleCategory c,boolean impl){ MODULES.add(new VisualModule(n,d,c,impl)); }
    public static List<VisualModule> in(ModuleCategory c){ return MODULES.stream().filter(m->m.category==c).toList(); }
    public static VisualModule find(String n){ return MODULES.stream().filter(m->m.name.equals(n)).findFirst().orElse(null); }
    public static int guiKey(){ return guiKey; }
    public static void setGuiKey(int key){ guiKey=key; save(); }
    public static void load(){
        if(!Files.exists(CONFIG)) return;
        Properties p=new Properties();
        try(InputStream in=Files.newInputStream(CONFIG)){
            p.load(in); guiKey=Integer.parseInt(p.getProperty("guiKey","344"));
            for(var m:MODULES)m.enabled=Boolean.parseBoolean(p.getProperty(m.name,"false"));
        } catch(Exception ignored){}
    }
    public static void save(){
        Properties p=new Properties(); p.setProperty("guiKey",Integer.toString(guiKey));
        for(var m:MODULES)p.setProperty(m.name,Boolean.toString(m.enabled));
        try{ Files.createDirectories(CONFIG.getParent()); try(OutputStream out=Files.newOutputStream(CONFIG)){p.store(out,"Purple Visuals configuration");} }catch(IOException ignored){}
    }
    private ModuleManager(){}
}
