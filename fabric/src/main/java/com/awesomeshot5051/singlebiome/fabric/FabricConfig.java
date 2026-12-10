package com.awesomeshot5051.singlebiome.fabric;

import com.awesomeshot5051.singlebiome.Main.*;

import java.io.*;
import java.nio.charset.*;
import java.nio.file.*;

/** Minimal TOML-compatible config (same file name and key as the NeoForge build). */
public final class FabricConfig {

    private static volatile boolean cheatsEnabled = false;

    private FabricConfig() {
    }

    public static void load(Path configDir) {
        Path file = configDir.resolve(SingleBiomeChallenge.MODID + "-common.toml");
        try {
            Files.createDirectories(configDir);
            if (!Files.exists(file)) {
                Files.writeString(file, """
                        #Allow creative players or players with cheats enabled to manually toggle challenge progress in the progress screen.
                        #This does NOT enable commands - only the in-game GUI toggling.
                        cheatsEnabled = false
                        """, StandardCharsets.UTF_8);
            }
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                String t = line.trim();
                if (t.startsWith("#")) continue;
                int eq = t.indexOf('=');
                if (eq > 0 && t.substring(0, eq).trim().equals("cheatsEnabled")) {
                    cheatsEnabled = Boolean.parseBoolean(t.substring(eq + 1).trim());
                }
            }
        } catch (IOException e) {
            SingleBiomeChallenge.LOGGER.error("Failed to read config {}", file, e);
        }
        Config.CHEATS_ENABLED = () -> cheatsEnabled;
    }
}
