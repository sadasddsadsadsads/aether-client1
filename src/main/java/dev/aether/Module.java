package dev.aether;

import net.minecraft.client.MinecraftClient;

public abstract class Module {
    public enum Category {
        COMBAT,
        PLAYER,
        RENDER,
        WORLD
    }

    private final String name;
    private final Category category;
    private boolean enabled;

    protected Module(String name, Category category) {
        this.name = name;
        this.category = category;
    }

    public String getName() {
        return name;
    }

    public Category getCategory() {
        return category;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void toggle(MinecraftClient client) {
        setEnabled(client, !enabled);
    }

    public void setEnabled(MinecraftClient client, boolean enabled) {
        if (this.enabled == enabled) return;
        this.enabled = enabled;
        if (!enabled) disable(client);
    }

    public void tick(MinecraftClient client) {}

    public void render(MinecraftClient client, Draw draw) {}

    public java.util.List<String> hud(MinecraftClient client) {
        return java.util.List.of();
    }

    public void disable(MinecraftClient client) {}
}
