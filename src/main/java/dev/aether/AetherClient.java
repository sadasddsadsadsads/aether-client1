package dev.aether;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.text.Text;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;

public class AetherClient implements ClientModInitializer {
    private static KeyBinding openMenuKey;

    @Override
    public void onInitializeClient() {
        openMenuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.aether.open_menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT,
            KeyBinding.Category.MISC));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openMenuKey.wasPressed()) {
                if (client.currentScreen instanceof ModuleScreen) client.setScreen(null);
                else client.setScreen(new ModuleScreen());
            }
            if (client.player == null || client.world == null) return;
            for (Module module : Modules.ALL)
                if (module.isEnabled()) module.tick(client);
        });

        WorldRenderEvents.AFTER_ENTITIES.register(context -> {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.player == null || client.world == null) return;
            Draw draw = new Draw(context.matrices(), context.consumers(),
                client.gameRenderer.getCamera(), client.getRenderTickCounter().getTickProgress(false));
            for (Module module : Modules.ALL)
                if (module.isEnabled()) module.render(client, draw);
        });

        HudRenderCallback.EVENT.register((drawContext, tickCounter) -> {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.player == null || client.world == null) return;
            int y = 8;
            for (Module module : Modules.ALL) {
                if (!module.isEnabled()) continue;
                for (String line : module.hud(client)) {
                    drawContext.drawTextWithShadow(client.textRenderer, line, 8, y, 0xFFFFFFFF);
                    y += 10;
                }
            }
        });

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
            dispatcher.register(literal("aether")
                .then(literal("list").executes(context -> {
                    for (Module module : Modules.ALL) {
                        context.getSource().sendFeedback(Text.literal(
                            module.getName() + " [" + module.getCategory().name().toLowerCase()
                                + "] " + (module.isEnabled() ? "ON" : "OFF")));
                    }
                    return Modules.ALL.size();
                }))
                .then(literal("toggle")
                    .then(argument("module", StringArgumentType.word())
                        .suggests((context, builder) -> {
                            for (Module module : Modules.ALL) builder.suggest(module.getName());
                            return builder.buildFuture();
                        })
                        .executes(context -> {
                            String name = StringArgumentType.getString(context, "module");
                            for (Module module : Modules.ALL) {
                                if (!module.getName().equalsIgnoreCase(name)) continue;
                                module.toggle(MinecraftClient.getInstance());
                                context.getSource().sendFeedback(Text.literal(module.getName() + " "
                                    + (module.isEnabled() ? "enabled" : "disabled")));
                                return 1;
                            }
                            context.getSource().sendError(Text.literal("Unknown module: " + name));
                            return 0;
                        })))));
    }
}
