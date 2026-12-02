package com.arrowclickfx.timeline;

import com.arrowclickfx.client.ArrowClickFXClient;
import com.arrowclickfx.hud.ToastManager;
import com.arrowclickfx.particle.CustomParticleEngine;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.AtomicMoveNotSupportedException;
import java.util.ArrayList;
import java.util.List;

/** Small persistent cue timeline for sequencing cosmetic particle bursts. */
public final class EffectTimeline {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir()
            .resolve("arrowclickfx").resolve("timeline.json");
    private static final Type LIST_TYPE = new TypeToken<List<Cue>>() {}.getType();
    private static final int MAX_CUES = 8;
    private static final List<Cue> cues = new ArrayList<>();
    private static int playbackIndex = -1;
    private static int ticksUntilCue = 0;

    private EffectTimeline() {}

    private static final class Cue {
        int delayTicks;
        int amount;
        int color;
        Cue(int delayTicks, int amount, int color) {
            this.delayTicks = delayTicks;
            this.amount = amount;
            this.color = color;
        }
    }

    public static void load() {
        cues.clear();
        try {
            if (Files.isRegularFile(FILE)) {
                List<Cue> loaded = GSON.fromJson(Files.readString(FILE), LIST_TYPE);
                if (loaded != null) {
                    for (Cue cue : loaded) {
                        if (cue != null && cues.size() < MAX_CUES) {
                            cue.delayTicks = Math.max(0, Math.min(200, cue.delayTicks));
                            cue.amount = Math.max(1, Math.min(40, cue.amount));
                            cues.add(cue);
                        }
                    }
                }
            }
        } catch (Exception error) {
            ToastManager.push("Timeline", "Не удалось прочитать шкалу");
        }
    }

    public static void addCue() {
        if (cues.size() >= MAX_CUES) {
            ToastManager.push("Timeline", "Достигнут лимит: 8 событий");
            return;
        }
        int index = cues.size();
        int base = ArrowClickFXClient.CONFIG.accentColor;
        int color = switch (index % 4) {
            case 1 -> 0xFFFF79C6;
            case 2 -> 0xFF8CFFB0;
            case 3 -> 0xFFFFC46B;
            default -> base;
        };
        cues.add(new Cue(index == 0 ? 0 : 6, 8 + index * 2, color));
        save();
        ToastManager.push("Timeline", "Событие добавлено: " + cues.size() + "/8");
    }

    public static void play() {
        if (cues.isEmpty()) {
            ToastManager.push("Timeline", "Сначала добавь событие");
            return;
        }
        playbackIndex = 0;
        ticksUntilCue = 0;
        ToastManager.push("Timeline", "Воспроизведение запущено");
    }

    public static void clear() {
        cues.clear();
        playbackIndex = -1;
        ticksUntilCue = 0;
        save();
        ToastManager.push("Timeline", "Шкала очищена");
    }

    public static void tick(MinecraftClient client) {
        if (playbackIndex < 0) return;
        if (ArrowClickFXClient.CONFIG == null || !ArrowClickFXClient.CONFIG.enabled
                || !ArrowClickFXClient.CONFIG.particlesEnabled) {
            playbackIndex = -1;
            return;
        }
        if (client.player == null || client.world == null) return;
        if (ticksUntilCue > 0) {
            ticksUntilCue--;
            return;
        }
        if (playbackIndex >= cues.size()) {
            playbackIndex = -1;
            ToastManager.push("Timeline", "Последовательность завершена");
            return;
        }
        Cue cue = cues.get(playbackIndex);
        CustomParticleEngine.spawnBurst(client.player.getX(), client.player.getY() + 1.0,
                client.player.getZ(), cue.amount, cue.color);
        playbackIndex++;
        if (playbackIndex < cues.size()) ticksUntilCue = cues.get(playbackIndex).delayTicks;
    }

    public static int cueCount() { return cues.size(); }
    public static boolean isPlaying() { return playbackIndex >= 0; }

    public static int cueDelayAt(int index) {
        return index >= 0 && index < cues.size() ? cues.get(index).delayTicks : 0;
    }

    public static int cueAmountAt(int index) {
        return index >= 0 && index < cues.size() ? cues.get(index).amount : 0;
    }

    public static int cueColorAt(int index) {
        return index >= 0 && index < cues.size() ? cues.get(index).color : 0xFFFFFFFF;
    }

    public static void moveCue(int from, int to) {
        if (from < 0 || from >= cues.size() || to < 0 || to >= cues.size() || from == to) return;
        Cue cue = cues.remove(from);
        cues.add(to, cue);
        if (playbackIndex >= 0) playbackIndex = -1;
        save();
    }

    public static void removeCue(int index) {
        if (index < 0 || index >= cues.size()) return;
        cues.remove(index);
        playbackIndex = -1;
        save();
    }

    public static void adjustCueDelay(int index, int delta) {
        if (index < 0 || index >= cues.size()) return;
        Cue cue = cues.get(index);
        cue.delayTicks = Math.max(0, Math.min(200, cue.delayTicks + delta));
        save();
    }

    public static void adjustCueAmount(int index, int delta) {
        if (index < 0 || index >= cues.size()) return;
        Cue cue = cues.get(index);
        cue.amount = Math.max(1, Math.min(40, cue.amount + delta));
        save();
    }

    public static void cycleCueColor(int index) {
        if (index < 0 || index >= cues.size()) return;
        Cue cue = cues.get(index);
        int[] palette = {0xFF55D8FF, 0xFFFF79C6, 0xFF8CFFB0, 0xFFFFC46B,
                0xFFB69CFF, 0xFFFFFFFF, 0xFFFF667A};
        int next = 0;
        for (int i = 0; i < palette.length; i++) {
            if (palette[i] == cue.color) {
                next = (i + 1) % palette.length;
                break;
            }
        }
        cue.color = palette[next];
        save();
    }

    public static int lastDelayTicks() {
        return cues.isEmpty() ? 6 : cues.get(cues.size() - 1).delayTicks;
    }

    public static int lastAmount() {
        return cues.isEmpty() ? 8 : cues.get(cues.size() - 1).amount;
    }

    public static void adjustLastDelay(int delta) {
        if (cues.isEmpty()) return;
        Cue cue = cues.get(cues.size() - 1);
        cue.delayTicks = Math.max(0, Math.min(200, cue.delayTicks + delta));
        save();
    }

    public static void adjustLastAmount(int delta) {
        if (cues.isEmpty()) return;
        Cue cue = cues.get(cues.size() - 1);
        cue.amount = Math.max(1, Math.min(40, cue.amount + delta));
        save();
    }

    /** Writes a portable copy next to the live timeline file for sharing. */
    public static void exportShareable() {
        Path shared = FILE.resolveSibling("timeline-share.json");
        try {
            Files.createDirectories(shared.getParent());
            Files.writeString(shared, GSON.toJson(cues));
            ToastManager.push("Timeline", "Экспорт: timeline-share.json");
        } catch (IOException error) {
            ToastManager.push("Timeline", "Не удалось экспортировать шкалу");
        }
    }

    /** Imports only validated cosmetic cues and keeps the hard eight-cue limit. */
    public static void importShareable() {
        Path shared = FILE.resolveSibling("timeline-share.json");
        if (!Files.isRegularFile(shared)) {
            ToastManager.push("Timeline", "Файл timeline-share.json не найден");
            return;
        }
        try {
            List<Cue> imported = GSON.fromJson(Files.readString(shared), LIST_TYPE);
            if (imported == null) throw new IOException("Empty timeline");
            List<Cue> safe = new ArrayList<>();
            for (Cue cue : imported) {
                if (cue == null || safe.size() >= MAX_CUES) continue;
                safe.add(new Cue(Math.max(0, Math.min(200, cue.delayTicks)),
                        Math.max(1, Math.min(40, cue.amount)), cue.color | 0xFF000000));
            }
            cues.clear();
            cues.addAll(safe);
            playbackIndex = -1;
            ticksUntilCue = 0;
            save();
            ToastManager.push("Timeline", "Импортировано событий: " + cues.size());
        } catch (Exception error) {
            ToastManager.push("Timeline", "Файл шкалы повреждён");
        }
    }

    private static void save() {
        Path temp = FILE.resolveSibling(FILE.getFileName() + ".tmp");
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(temp, GSON.toJson(cues));
            try {
                Files.move(temp, FILE, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException ignored) {
                Files.move(temp, FILE, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException error) {
            try { Files.deleteIfExists(temp); } catch (IOException ignored) {}
            ToastManager.push("Timeline", "Не удалось сохранить шкалу");
        }
    }
}
