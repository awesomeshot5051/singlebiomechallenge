package com.awesomeshot5051.singlebiome.Utilities.preset;

import com.awesomeshot5051.singlebiome.Main.*;

import java.io.*;
import java.nio.charset.*;
import java.nio.file.*;
import java.util.*;

/** Preset files: the shared presets folder in the config directory, and the copy kept inside each world's save. */
public final class PresetStore {

    public static final String WORLD_FILE_NAME = "singlebiomechallenge_preset.json";

    private PresetStore() {
    }

    public static Path presetsFolder() {
        return Platform.get().configDir().resolve("singlebiomechallenge").resolve("presets");
    }

    /** A file name made from a world name: letters, digits, dashes and underscores only. */
    public static String safeName(String name) {
        String cleaned = name.replaceAll("[^A-Za-z0-9._-]+", "_").replaceAll("^[._]+", "");
        return cleaned.isEmpty() ? "world" : cleaned;
    }

    /** Writes the preset to the shared folder as {@code <name>.json}; returns the file. */
    public static Path writeShared(ChallengePreset preset, String worldName) throws IOException {
        Files.createDirectories(presetsFolder());
        Path file = presetsFolder().resolve(safeName(worldName) + ".json");
        Files.writeString(file, preset.toJsonString(), StandardCharsets.UTF_8);
        return file;
    }

    /** Writes the preset into the world's own folder. */
    public static Path writeIntoWorld(ChallengePreset preset, Path worldRoot) throws IOException {
        Files.createDirectories(worldRoot);
        Path file = worldRoot.resolve(WORLD_FILE_NAME);
        Files.writeString(file, preset.toJsonString(), StandardCharsets.UTF_8);
        return file;
    }

    /** The .json files in the shared presets folder, newest first. */
    public static List<Path> listShared() {
        Path folder = presetsFolder();
        if (!Files.isDirectory(folder)) return List.of();
        try (var stream = Files.list(folder)) {
            return stream.filter(p -> p.getFileName().toString().endsWith(".json"))
                    .sorted(Comparator.comparingLong((Path p) -> p.toFile().lastModified()).reversed())
                    .toList();
        } catch (IOException e) {
            return List.of();
        }
    }

    public static ChallengePreset read(Path file) throws IOException {
        return ChallengePreset.fromJson(Files.readString(file, StandardCharsets.UTF_8));
    }
}
