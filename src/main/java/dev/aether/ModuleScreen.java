package dev.aether;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class ModuleScreen extends Screen {
    private static final int ROW_HEIGHT = 24;

    public ModuleScreen() {
        super(Text.literal("Aether Client"));
    }

    @Override
    protected void init() {
        int buttonWidth = Math.min(220, width - 40);
        int x = (width - buttonWidth) / 2;
        int totalHeight = Modules.ALL.size() * ROW_HEIGHT;
        int startY = Math.max(42, (height - totalHeight) / 2);

        for (int i = 0; i < Modules.ALL.size(); i++) {
            Module module = Modules.ALL.get(i);
            int y = startY + i * ROW_HEIGHT;
            addDrawableChild(ButtonWidget.builder(label(module), button -> {
                module.toggle(MinecraftClient.getInstance());
                button.setMessage(label(module));
            }).dimensions(x, y, buttonWidth, 20).build());
        }

        addDrawableChild(ButtonWidget.builder(Text.literal("Done"), button -> close())
            .dimensions(x, Math.min(height - 28, startY + totalHeight + 4), buttonWidth, 20)
            .build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 18, 0xFFFFFFFF);
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void close() {
        client.setScreen(null);
    }

    private static Text label(Module module) {
        return Text.literal(module.getName() + "  [" + (module.isEnabled() ? "ON" : "OFF") + "]");
    }
}
