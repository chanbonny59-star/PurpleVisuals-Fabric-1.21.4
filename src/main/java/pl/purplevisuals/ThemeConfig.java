package pl.purplevisuals;

import net.fabricmc.loader.api.FabricLoader;
import java.io.*;
import java.nio.file.*;
import java.util.Properties;

public final class ThemeConfig {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("purplevisuals-theme.properties");
    private static final String[] NAMES = {"Purple", "Neon Pink", "Cyan", "Lime", "Gold", "Red"};
    private static final int[] COLORS = {0xFFB36BFF, 0xFFFF62C0, 0xFF55DDF5, 0xFF8BE36B, 0xFFFFC857, 0xFFFF6262};
    private static int themeIndex = 0;
    private static int hudScale = 100;
    private static int panelOpacity = 100;
    public static void load() {
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(FILE)) {
            p.load(in);
            themeIndex = Math.floorMod(Integer.parseInt(p.getProperty("theme", "0")), COLORS.length);
            hudScale = clamp(Integer.parseInt(p.getProperty("hudScale", "100")), 75, 150);
            panelOpacity = clamp(Integer.parseInt(p.getProperty("panelOpacity", "100")), 60, 100);
        } catch (Exception ignored) { }
    }
    public static void save() {
        Properties p = new Properties();
        p.setProperty("theme", Integer.toString(themeIndex));
        p.setProperty("hudScale", Integer.toString(hudScale));
        p.setProperty("panelOpacity", Integer.toString(panelOpacity));
        try {
            Files.createDirectories(FILE.getParent());
            try (OutputStream out = Files.newOutputStream(FILE)) { p.store(out, "Purple Visuals theme"); }
        } catch (IOException ignored) { }
    }
    public static int accent() { return COLORS[themeIndex]; }
    public static String themeName() { return NAMES[themeIndex]; }
    public static int hudScale() { return hudScale; }
    public static int panelOpacity() { return panelOpacity; }
    public static void nextTheme() { themeIndex = (themeIndex + 1) % COLORS.length; save(); }
    public static void changeHudScale() { hudScale = hudScale >= 150 ? 75 : hudScale + 25; save(); }
    public static void changeOpacity() { panelOpacity = panelOpacity >= 100 ? 60 : panelOpacity + 10; save(); }
    private static int clamp(int v, int min, int max) { return Math.max(min, Math.min(max, v)); }
    private ThemeConfig() { }
}
