package com.awesomeshot5051.singlebiome.Utilities.client.hud;

import com.awesomeshot5051.singlebiome.Main.*;

import java.io.*;
import java.nio.charset.*;
import java.nio.file.*;
import java.util.*;
import java.util.function.*;

/**
 * Client-side options for the requirements HUD. The loaders may replace the storage (NeoForge keeps these in its own
 * client config so its config screen shows them); by default they live in a small properties file.
 */
public final class ClientSettings {

    /** Which locked dimensions the HUD lists. */
    public enum HudMode {
        SHOW_ALL("Show all"),
        SHOW_NEXT("Show next");

        private final String label;

        HudMode(String label) {
            this.label = label;
        }

        public String label() {
            return label;
        }
    }

    /** How items, blocks and mobs are drawn. */
    public enum IconMode {
        ICONS("Show Item Icons"),
        HIDDEN("Hide Item Icons"),
        ICONS_AND_LABELS("Show Item Icons and Labels");

        private final String label;

        IconMode(String label) {
            this.label = label;
        }

        public String label() {
            return label;
        }
    }

    public static final int MIN_SCALE = 40;
    public static final int MAX_SCALE = 150;
    public static final int DEFAULT_SCALE = 70;

    private static boolean visible = true;
    private static HudMode mode = HudMode.SHOW_NEXT;
    private static int scale = DEFAULT_SCALE;
    private static IconMode iconMode = IconMode.ICONS;
    private static boolean summaryCard = true;

    public static BooleanSupplier hudVisible = () -> visible;
    public static Consumer<Boolean> setHudVisible = value -> {
        visible = value;
        save();
    };
    public static Supplier<HudMode> hudMode = () -> mode;
    public static Consumer<HudMode> setHudMode = value -> {
        mode = value;
        save();
    };

    /** HUD size in percent. */
    public static IntSupplier hudScale = () -> scale;
    public static Consumer<Integer> setHudScale = value -> {
        scale = Math.max(MIN_SCALE, Math.min(MAX_SCALE, value));
        save();
    };
    public static Supplier<IconMode> hudIconMode = () -> iconMode;
    public static Consumer<IconMode> setHudIconMode = value -> {
        iconMode = value;
        save();
    };

    /** Show the challenge card the first time you load into a world. */
    public static BooleanSupplier showSummaryCard = () -> summaryCard;
    public static Consumer<Boolean> setShowSummaryCard = value -> {
        summaryCard = value;
        save();
    };

    private ClientSettings() {
    }

    public static void toggleVisible() {
        setHudVisible.accept(!hudVisible.getAsBoolean());
    }

    private static Path file() {
        return Platform.get().configDir().resolve(SingleBiomeChallenge.MODID + "-client.properties");
    }

    /** Reads the default file-backed settings (used when the loader does not provide its own storage). */
    public static void load() {
        Path file = file();
        if (!Files.exists(file)) return;
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            Properties properties = new Properties();
            properties.load(reader);
            visible = Boolean.parseBoolean(properties.getProperty("hudVisible", "true"));
            summaryCard = Boolean.parseBoolean(properties.getProperty("showSummaryCard", "true"));
            mode = "SHOW_ALL".equals(properties.getProperty("hudMode")) ? HudMode.SHOW_ALL : HudMode.SHOW_NEXT;
            try {
                scale = Math.max(MIN_SCALE, Math.min(MAX_SCALE, Integer.parseInt(properties.getProperty("hudScale", Integer.toString(DEFAULT_SCALE)))));
            } catch (NumberFormatException e) {
                scale = DEFAULT_SCALE;
            }
            try {
                iconMode = IconMode.valueOf(properties.getProperty("hudIconMode", IconMode.ICONS.name()));
            } catch (IllegalArgumentException e) {
                iconMode = IconMode.ICONS;
            }
        } catch (IOException e) {
            SingleBiomeChallenge.LOGGER.error("Failed to read {}", file, e);
        }
    }

    private static void save() {
        Path file = file();
        try {
            Files.createDirectories(file.getParent());
            Properties properties = new Properties();
            properties.setProperty("hudVisible", Boolean.toString(visible));
            properties.setProperty("showSummaryCard", Boolean.toString(summaryCard));
            properties.setProperty("hudMode", mode.name());
            properties.setProperty("hudScale", Integer.toString(scale));
            properties.setProperty("hudIconMode", iconMode.name());
            try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                properties.store(writer, "SingleBiomeChallenge client options");
            }
        } catch (IOException e) {
            SingleBiomeChallenge.LOGGER.error("Failed to write {}", file, e);
        }
    }
}
