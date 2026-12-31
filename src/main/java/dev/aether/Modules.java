package dev.aether;

import dev.aether.Module.Category;
import java.util.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.*;
import net.minecraft.block.entity.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.scoreboard.Team;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.*;
import net.minecraft.util.math.*;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;

public class Modules {
    public static final List<Module> ALL = new ArrayList<>();
    static final int DELAY = 2;

    static List<WorldChunk> chunks(MinecraftClient mc) {
        List<WorldChunk> out = new ArrayList<>();
        ChunkPos p = mc.player.getChunkPos();
        int r = mc.options.getViewDistance().getValue();
        for (int x = p.x - r; x <= p.x + r; x++)
            for (int z = p.z - r; z <= p.z + r; z++) {
                WorldChunk c = mc.world.getChunkManager().getWorldChunk(x, z);
                if (c != null) out.add(c);
            }
        return out;
    }

    static boolean select(MinecraftClient mc, Item item) {
        for (int i = 0; i < 9; i++)
            if (mc.player.getInventory().getStack(i).isOf(item)) {
                mc.player.getInventory().setSelectedSlot(i);
                return true;
            }
        return false;
    }

    static void use(MinecraftClient mc, BlockHitResult hit) {
        mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND, hit);
        mc.player.swingHand(Hand.MAIN_HAND);
    }

    static void attack(MinecraftClient mc, net.minecraft.entity.Entity e) {
        mc.interactionManager.attackEntity(mc.player, e);
        mc.player.swingHand(Hand.MAIN_HAND);
    }

    static class CrystalMacro extends Module {
        int wait;
        CrystalMacro() { super("CrystalMacro", Category.COMBAT); }
        @Override public void tick(MinecraftClient mc) {
            if (wait > 0) { wait--; return; }
            if (mc.currentScreen != null || !mc.options.useKey.isPressed()
                    || !mc.player.getMainHandStack().isOf(Items.END_CRYSTAL)) return;
            if (mc.crosshairTarget instanceof EntityHitResult e && e.getEntity() instanceof EndCrystalEntity) {
                attack(mc, e.getEntity()); wait = DELAY;
            } else if (mc.crosshairTarget instanceof BlockHitResult b && b.getType() == HitResult.Type.BLOCK) {
                BlockState s = mc.world.getBlockState(b.getBlockPos());
                if (s.isOf(Blocks.OBSIDIAN) || s.isOf(Blocks.BEDROCK)) { use(mc, b); wait = DELAY; }
            }
        }
    }

    static class AnchorMacro extends Module {
        int wait;
        AnchorMacro() { super("AnchorMacro", Category.COMBAT); }
        @Override public void tick(MinecraftClient mc) {
            if (wait > 0) { wait--; return; }
            if (mc.currentScreen != null || !mc.options.useKey.isPressed()
                    || !(mc.crosshairTarget instanceof BlockHitResult b)) return;
            BlockState s = mc.world.getBlockState(b.getBlockPos());
            if (!s.isOf(Blocks.RESPAWN_ANCHOR)) return;
            if (s.get(RespawnAnchorBlock.CHARGES) == 0) {
                if (!select(mc, Items.GLOWSTONE)) return;
            } else if (!select(mc, Items.TOTEM_OF_UNDYING) && !select(mc, Items.RESPAWN_ANCHOR)) return;
            use(mc, b);
            wait = DELAY;
        }
    }

    static class AutoTotem extends Module {
        AutoTotem() { super("AutoTotem", Category.COMBAT); }
        @Override public void tick(MinecraftClient mc) {
            if (mc.player.currentScreenHandler != mc.player.playerScreenHandler
                    || mc.player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)) return;
            for (int i = 0; i < 36; i++)
                if (mc.player.getInventory().getStack(i).isOf(Items.TOTEM_OF_UNDYING)) {
                    mc.interactionManager.clickSlot(mc.player.playerScreenHandler.syncId,
                        i < 9 ? i + 36 : i, 40, SlotActionType.SWAP, mc.player);
                    return;
                }
        }
    }

    static class TriggerBot extends Module {
        TriggerBot() { super("TriggerBot", Category.COMBAT); }
        @Override public void tick(MinecraftClient mc) {
            if (mc.currentScreen == null && mc.crosshairTarget instanceof EntityHitResult e
                    && e.getEntity() instanceof PlayerEntity p && p.isAlive()
                    && mc.player.getAttackCooldownProgress(0.5f) >= 1f) attack(mc, p);
        }
    }

    static class AutoSprint extends Module {
        AutoSprint() { super("AutoSprint", Category.PLAYER); }
        @Override public void tick(MinecraftClient mc) {
            if (mc.player.input.playerInput.forward() && !mc.player.horizontalCollision) mc.player.setSprinting(true);
        }
    }

    static class Fullbright extends Module {
        Fullbright() { super("Fullbright", Category.RENDER); }
        @Override public void tick(MinecraftClient mc) {
            mc.player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 400, 0, false, false));
        }
        @Override public void disable(MinecraftClient mc) {
            if (mc.player != null) mc.player.removeStatusEffect(StatusEffects.NIGHT_VISION);
        }
    }

    static class PlayerEsp extends Module {
        final boolean tracers;
        PlayerEsp(String n, boolean tracers) { super(n, Category.RENDER); this.tracers = tracers; }
        @Override public void render(MinecraftClient mc, Draw d) {
            for (PlayerEntity p : mc.world.getPlayers()) {
                if (p == mc.player) continue;
                Vec3d pos = p.getLerpedPos(d.delta);
                if (tracers) d.line(d.eye, pos.add(0, 1, 0), 0xFFFF4444);
                else d.box(p.getBoundingBox().offset(pos.subtract(p.getPos())), 0xFFFF4444);
            }
        }
    }

    static class StorageEsp extends Module {
        StorageEsp() { super("StorageESP", Category.RENDER); }
        @Override public void render(MinecraftClient mc, Draw d) {
            for (WorldChunk c : chunks(mc))
                for (BlockEntity be : c.getBlockEntities().values()) {
                    int col = color(be);
                    if (col != 0) d.box(new Box(be.getPos()), col);
                }
        }
        static int color(BlockEntity be) {
            if (be instanceof ShulkerBoxBlockEntity) return 0xFFFF55FF;
            if (be instanceof EnderChestBlockEntity) return 0xFF8844FF;
            if (be instanceof ChestBlockEntity) return 0xFFFFAA00;
            if (be instanceof BarrelBlockEntity) return 0xFFAA7744;
            if (be instanceof HopperBlockEntity || be instanceof AbstractFurnaceBlockEntity) return 0xFFAAAAAA;
            return 0;
        }
    }

    static class SusChunks extends Module {
        final Map<ChunkPos, Boolean> seen = new HashMap<>();
        Object world;
        SusChunks() { super("SusChunks", Category.WORLD); }
        @Override public void tick(MinecraftClient mc) {
            if (world != mc.world) { seen.clear(); world = mc.world; }
            int budget = 2;
            for (WorldChunk c : chunks(mc)) {
                if (seen.containsKey(c.getPos())) continue;
                seen.put(c.getPos(), sus(c));
                if (--budget == 0) break;
            }
        }
        boolean sus(WorldChunk c) {
            for (BlockEntity be : c.getBlockEntities().values())
                if (be.getPos().getY() < 16 && StorageEsp.color(be) != 0) return true;
            ChunkSection[] sections = c.getSectionArray();
            int rotated = 0;
            for (int i = 0; i < sections.length; i++) {
                if (c.sectionIndexToCoord(i) >= 1) break;
                if (!sections[i].hasAny(s -> s.isOf(Blocks.DEEPSLATE))) continue;
                for (int x = 0; x < 16; x++) for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) {
                    BlockState s = sections[i].getBlockState(x, y, z);
                    if (s.isOf(Blocks.DEEPSLATE) && s.get(PillarBlock.AXIS) != Direction.Axis.Y) rotated++;
                }
            }
            return rotated >= 3;
        }
        @Override public void render(MinecraftClient mc, Draw d) {
            double y = mc.player.getY() - 1;
            seen.forEach((p, sus) -> {
                if (sus) d.box(new Box(p.getStartX(), y, p.getStartZ(), p.getEndX() + 1, y + 0.1, p.getEndZ() + 1), 0xFF44FF44);
            });
        }
        @Override public void disable(MinecraftClient mc) { seen.clear(); }
    }

    static class StaffList extends Module {
        final Set<String> names = new HashSet<>();
        StaffList() {
            super("StaffList", Category.WORLD);
            try {
                for (String s : java.nio.file.Files.readAllLines(FabricLoader.getInstance().getConfigDir().resolve("aether-staff.txt")))
                    names.add(s.trim().toLowerCase(Locale.ROOT));
            } catch (java.io.IOException ignored) {}
        }
        @Override public List<String> hud(MinecraftClient mc) {
            List<String> out = new ArrayList<>(List.of("Staff online:"));
            for (PlayerListEntry e : mc.getNetworkHandler().getPlayerList()) {
                String name = e.getProfile().getName();
                Text shown = e.getDisplayName() != null ? e.getDisplayName()
                    : Team.decorateName(e.getScoreboardTeam(), Text.literal(name));
                if (names.contains(name.toLowerCase(Locale.ROOT)) || shown.getString().toLowerCase(Locale.ROOT)
                        .matches("(?s).*(\\[|\\b)(owner|admin|mod|helper|staff)(\\]|\\s*\\|).*"))
                    out.add("  " + name);
            }
            return out;
        }
    }

    static class AntiVanish extends Module {
        AntiVanish() { super("AntiVanish", Category.WORLD); }
        @Override public List<String> hud(MinecraftClient mc) {
            var net = mc.getNetworkHandler();
            Set<String> out = new TreeSet<>();
            for (PlayerListEntry e : net.getPlayerList())
                if (!net.getListedPlayerListEntries().contains(e)) out.add("  " + e.getProfile().getName() + " (unlisted)");
            for (PlayerEntity p : mc.world.getPlayers())
                if (net.getPlayerListEntry(p.getUuid()) == null) out.add("  " + p.getGameProfile().getName() + " (not in tab)");
            List<String> lines = new ArrayList<>(List.of("Possibly vanished:"));
            lines.addAll(out);
            return lines;
        }
    }

    static {
        Collections.addAll(ALL, new CrystalMacro(), new AnchorMacro(), new AutoTotem(), new TriggerBot(),
            new AutoSprint(), new PlayerEsp("PlayerESP", false), new PlayerEsp("Tracers", true),
            new StorageEsp(), new Fullbright(), new SusChunks(), new StaffList(), new AntiVanish());
    }
}
