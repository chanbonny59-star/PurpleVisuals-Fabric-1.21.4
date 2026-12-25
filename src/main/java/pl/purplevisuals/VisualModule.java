package pl.purplevisuals;
public final class VisualModule {
    public final String name, description;
    public final ModuleCategory category;
    public final boolean implemented;
    public boolean enabled;
    public VisualModule(String name, String description, ModuleCategory category, boolean implemented) {
        this.name=name; this.description=description; this.category=category; this.implemented=implemented;
    }
}
