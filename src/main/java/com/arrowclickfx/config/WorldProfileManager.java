package com.arrowclickfx.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.server.MinecraftServer;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.util.HexFormat;

/**
 * Optional per-save snapshots. Only integrated singleplayer worlds are handled;
 * multiplayer servers never trigger automatic profile changes.
 */
public final class WorldProfileManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path DIRECTORY = FabricLoader.getInstance().getConfigDir()
            .resolve("arrowclickfx_world_profiles");
    private static String activeKey;

    private WorldProfileManager() {}

    public static void tick(MinecraftClient client, ModConfig config) {
        if (config == null || !config.worldProfilesEnabled || !client.isInSingleplayer()
                || client.getServer() == null || client.world == null) {
            if (activeKey != null) {
                saveCurrent(config);
                activeKey = null;
            }
            return;
        }

        String key = worldKey(client.getServer(), client.world.getRegistryKey().getValue().toString());
        if (key.equals(activeKey)) return;

        if (activeKey != null) saveCurrent(config);
        activeKey = key;
        load(key, config);
    }

    public static void saveCurrent(ModConfig config) {
        if (activeKey == null || config == null || !config.worldProfilesEnabled) return;
        Path target = path(activeKey);
        Path temporary = target.resolveSibling(target.getFileName() + ".tmp");
        try {
            Files.createDirectories(DIRECTORY);
            Files.writeString(temporary, GSON.toJson(config));
            try {
                Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (java.nio.file.AtomicMoveNotSupportedException ignored) {
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException error) {
            try { Files.deleteIfExists(temporary); } catch (IOException ignored) {}
            System.err.println("[ArrowClickFX] Could not save world profile: " + error.getMessage());
        }
    }

    private static void load(String key, ModConfig target) {
        Path source = path(key);
        if (!Files.isRegularFile(source)) return;
        try {
            ModConfig snapshot = GSON.fromJson(Files.readString(source), ModConfig.class);
            if (snapshot == null) return;
            for (Field field : ModConfig.class.getFields()) {
                int modifiers = field.getModifiers();
                if (Modifier.isStatic(modifiers) || Modifier.isFinal(modifiers)) continue;
                field.set(target, field.get(snapshot));
            }
            target.syncAliases();
            target.save();
        } catch (Exception error) {
            System.err.println("[ArrowClickFX] Could not load world profile: " + error.getMessage());
        }
    }

    private static String worldKey(MinecraftServer server, String dimension) {
        String saveName = server.getSaveProperties().getLevelName();
        return saveName + "|" + dimension;
    }

    private static Path path(String key) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(key.getBytes(StandardCharsets.UTF_8));
            return DIRECTORY.resolve(HexFormat.of().formatHex(digest) + ".json");
        } catch (Exception error) {
            return DIRECTORY.resolve(Integer.toHexString(key.hashCode()) + ".json");
        }
    }
}
