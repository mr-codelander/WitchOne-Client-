package witchone.core;

public final class ClientModule {
    private final String name;
    private final String description;
    private final boolean implemented;
    private boolean enabled;

    public ClientModule(String name, String description, boolean implemented, boolean enabled) {
        this.name = name;
        this.description = description;
        this.implemented = implemented;
        this.enabled = enabled && implemented;
    }

    public String getName() { return name; }
    public String getDescription() { return description; }
    public boolean isImplemented() { return implemented; }
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = implemented && enabled; }
    public void toggle() { if (implemented) this.enabled = !this.enabled; }
}
