package pl.purplevisuals;
public enum ModuleCategory {
    HUD("HUD"), PLAYER("Player"), WORLD("World"), RENDER("Render"), COMBAT("Combat"), MISC("Misc");
    public final String title;
    ModuleCategory(String title) { this.title = title; }
}
