package com.arrowclickfx.swarm;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.Vec3d;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;

/**
 * Local per-world/player progression. XP is stored separately from visual settings
 * so changing or repairing the regular config cannot erase survival progress.
 */
public final class SwarmEvolutionSystem {
    public enum Stage {
        BABIES("Дети", 0L, 0.50f, 1.0f),
        ADEPTS("Подростки", 100L, 0.80f, 5.0f),
        WARRIORS("Воины", 500L, 1.00f, 18.0f),
        MASTERS("Мастера", 1800L, 1.20f, 45.0f),
        ASCENDED("Древние боги", 5000L, 1.35f, 100.0f);

        public final String label;
        public final long requiredXp;
        public final float scale;
        public final float displayedDamage;
        Stage(String label, long requiredXp, float scale, float displayedDamage) {
            this.label = label;
            this.requiredXp = requiredXp;
            this.scale = scale;
            this.displayedDamage = displayedDamage;
        }
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("arrowclickfx-evolution.json");
    private static final Map<String, Progress> PROFILES = new HashMap<>();
    private static String activeKey = "";
    private static Vec3d lastPosition;
    private static double distanceRemainder;
    private static int creativeStage = 4;
    private static boolean loaded;

    private static final class Store {
        Map<String, Progress> profiles = new HashMap<>();
    }
    private static final class Progress {
        long xp;
        double distance;
        long kills;
        long blocks;
    }

    private SwarmEvolutionSystem() {}

    public static void tick(MinecraftClient client) {
        if (client == null || client.player == null || client.world == null) return;
        ensureLoaded();
        String key = client.world.getRegistryKey().getValue() + "/" + client.player.getUuidAsString();
        if (!key.equals(activeKey)) {
            activeKey = key;
            lastPosition = new Vec3d(client.player.getX(), client.player.getY(), client.player.getZ());
            distanceRemainder = 0;
        }
        if (client.player.isCreative()) {
            lastPosition = new Vec3d(client.player.getX(), client.player.getY(), client.player.getZ());
            return;
        }
        Vec3d now = new Vec3d(client.player.getX(), client.player.getY(), client.player.getZ());
        if (lastPosition != null) {
            double moved = now.distanceTo(lastPosition);
            if (Double.isFinite(moved) && moved < 16.0) {
                distanceRemainder += moved;
                Progress p = progress();
                p.distance += moved;
                boolean gainedXp = false;
                while (distanceRemainder >= 16.0) {
                    p.xp += 1;
                    distanceRemainder -= 16.0;
                    gainedXp = true;
                }
                if (gainedXp) save();
            }
        }
        lastPosition = now;
    }

    public static void recordKill(MinecraftClient client) {
        if (client == null || client.player == null || client.player.isCreative()) return;
        Progress p = progress();
        p.kills++;
        p.xp += 25;
        save();
    }

    public static void recordBlockBreak(MinecraftClient client) {
        if (client == null || client.player == null || client.player.isCreative()) return;
        Progress p = progress();
        p.blocks++;
        p.xp += 1;
        save();
    }

    public static Stage getStage(MinecraftClient client) {
        if (client != null && client.player != null && client.player.isCreative()) {
            return Stage.values()[Math.max(0, Math.min(4, creativeStage))];
        }
        long xp = progress().xp;
        Stage result = Stage.BABIES;
        for (Stage stage : Stage.values()) if (xp >= stage.requiredXp) result = stage;
        return result;
    }

    public static void setCreativeStage(int stage) {
        creativeStage = Math.max(0, Math.min(4, stage));
    }
    public static int getCreativeStage() { return creativeStage; }
    public static long getXp() { return progress().xp; }
    public static long getKills() { return progress().kills; }
    public static long getBlocks() { return progress().blocks; }
    public static double getDistance() { return progress().distance; }
    public static float getScale(MinecraftClient client) { return getStage(client).scale; }
    public static float getDisplayedDamage(MinecraftClient client) { return getStage(client).displayedDamage; }

    private static Progress progress() {
        ensureLoaded();
        return PROFILES.computeIfAbsent(activeKey.isEmpty() ? "unbound" : activeKey, k -> new Progress());
    }

    private static void ensureLoaded() {
        if (loaded) return;
        loaded = true;
        try {
            if (Files.exists(FILE)) {
                Store store = GSON.fromJson(Files.readString(FILE), Store.class);
                if (store != null && store.profiles != null) PROFILES.putAll(store.profiles);
            }
        } catch (Exception error) {
            try { Files.copy(FILE, FILE.resolveSibling("arrowclickfx-evolution.json.broken"),
                    StandardCopyOption.REPLACE_EXISTING); } catch (Exception ignored) {}
        }
    }

    public static void save() {
        ensureLoaded();
        try {
            Files.createDirectories(FILE.getParent());
            Store store = new Store();
            store.profiles.putAll(PROFILES);
            Path temp = FILE.resolveSibling("arrowclickfx-evolution.json.tmp");
            Files.writeString(temp, GSON.toJson(store));
            try {
                Files.move(temp, FILE, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException ignored) {
                Files.move(temp, FILE, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException error) {
            System.err.println("[ArrowClickFX] Evolution save failed: " + error.getMessage());
        }
    }
}
