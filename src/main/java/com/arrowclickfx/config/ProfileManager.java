package com.arrowclickfx.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.AtomicMoveNotSupportedException;

/**
 * Three local profile slots for independent Survival, Building and Exploration setups.
 * Each slot stores a complete config snapshot in the user's config directory.
 */
public final class ProfileManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path DIRECTORY = FabricLoader.getInstance().getConfigDir().resolve("arrowclickfx_profiles");
    private static final String[] NAMES = {"Выживание", "Строительство", "Исследование"};

    private ProfileManager() {}

    public static String name(int slot) {
        return NAMES[Math.floorMod(slot, NAMES.length)];
    }

    private static Path path(int slot) {
        return DIRECTORY.resolve("profile_" + (Math.floorMod(slot, NAMES.length) + 1) + ".json");
    }

    public static boolean exists(int slot) {
        return Files.isRegularFile(path(slot));
    }

    public static boolean save(int slot, ModConfig config) {
        Path target = path(slot);
        Path temporary = target.resolveSibling(target.getFileName() + ".tmp");
        try {
            Files.createDirectories(DIRECTORY);
            Files.writeString(temporary, GSON.toJson(config));
            try {
                Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException ignored) {
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
            }
            return true;
        } catch (IOException error) {
            try { Files.deleteIfExists(temporary); } catch (IOException ignored) {}
            System.err.println("[ArrowClickFX] Could not save profile: " + error.getMessage());
            return false;
        }
    }

    public static boolean load(int slot, ModConfig target) {
        Path source = path(slot);
        if (!Files.isRegularFile(source)) return false;
        try {
            ModConfig snapshot = GSON.fromJson(Files.readString(source), ModConfig.class);
            if (snapshot == null) return false;
            for (Field field : ModConfig.class.getFields()) {
                int modifiers = field.getModifiers();
                if (Modifier.isStatic(modifiers) || Modifier.isFinal(modifiers)) continue;
                field.set(target, field.get(snapshot));
            }
            target.syncAliases();
            target.save();
            return true;
        } catch (Exception error) {
            System.err.println("[ArrowClickFX] Could not load profile: " + error.getMessage());
            return false;
        }
    }
}
