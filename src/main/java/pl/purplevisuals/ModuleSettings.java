package pl.purplevisuals;

import net.fabricmc.loader.api.FabricLoader;
import java.io.*;
import java.nio.file.*;
import java.util.Properties;

public final class ModuleSettings {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("purplevisuals-modules.properties");
    private static final Properties DATA = new Properties();
    private static boolean loaded;
    private static String key(String module, String field) {
        return module.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9]+", "_") + "." + field;
    }
    public static void load() {
        if (loaded) return;
        loaded = true;
        try (InputStream in = Files.newInputStream(FILE)) { DATA.load(in); } catch (Exception ignored) { }
    }
    public static void save() {
        load();
        try {
            Files.createDirectories(FILE.getParent());
            try (OutputStream out = Files.newOutputStream(FILE)) { DATA.store(out, "Purple Visuals per-module settings"); }
        } catch (IOException ignored) { }
    }
    public static int colorIndex(String module) { load(); return clamp(number(module,"color",0),0,5); }
    public static int size(String module) { load(); return clamp(number(module,"size",100),50,200); }
    public static int opacity(String module) { load(); return clamp(number(module,"opacity",100),20,100); }
    public static int speed(String module) { load(); return clamp(number(module,"speed",100),25,200); }
    public static int color(String module) {
        int[] colors={0xFFB36BFF,0xFFFF62C0,0xFF55DDF5,0xFF8BE36B,0xFFFFC857,0xFFFF6262};
        return colors[colorIndex(module)];
    }
    public static void cycle(String module, String field) {
        int value=switch(field) {
            case "color" -> (colorIndex(module)+1)%6;
            case "size" -> size(module)>=200?50:size(module)+25;
            case "opacity" -> opacity(module)>=100?20:opacity(module)+20;
            default -> speed(module)>=200?25:speed(module)+25;
        };
        DATA.setProperty(key(module,field),Integer.toString(value));
        save();
    }
    public static void reset(String module) {
        load();
        for(String field:new String[]{"color","size","opacity","speed"}) DATA.remove(key(module,field));
        save();
    }
    private static int number(String module,String field,int fallback) {
        try { return Integer.parseInt(DATA.getProperty(key(module,field),Integer.toString(fallback))); }
        catch(Exception ignored) { return fallback; }
    }
    private static int clamp(int v,int min,int max) { return Math.max(min,Math.min(max,v)); }
    private ModuleSettings() { }
}
