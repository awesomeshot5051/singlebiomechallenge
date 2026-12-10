package com.awesomeshot5051.singlebiome.Utilities.preset;

import net.minecraft.nbt.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.storage.*;

import java.io.*;
import java.nio.file.*;
import java.util.*;

/** Reads the vanilla world settings (seed, game mode, ...) of an existing world, for presets that include them. */
public final class WorldSettingsReader {

    private WorldSettingsReader() {
    }

    public static ChallengePreset.WorldSettings read(LevelStorageSource.LevelStorageAccess access) throws IOException {
        LevelSettings settings = access.fixAndGetSummary().getSettings();

        String gameMode = settings.difficultySettings().hardcore() ? "HARDCORE"
                : settings.gameType() == GameType.CREATIVE ? "CREATIVE" : "SURVIVAL";

        String seed = "";
        boolean structures = true;
        boolean bonusChest = false;
        Path file = access.getLevelPath(LevelResource.ROOT).resolve("data").resolve("minecraft").resolve("world_gen_settings.dat");
        if (Files.exists(file)) {
            CompoundTag root = NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap());
            CompoundTag data = root.getCompound("data").orElse(root);
            seed = data.getLong("seed").map(String::valueOf).orElse("");
            structures = data.getBoolean("generate_structures").orElse(true);
            bonusChest = data.getBoolean("bonus_chest").orElse(false);
        }
        return new ChallengePreset.WorldSettings(seed, gameMode, settings.difficultySettings().difficulty().name(),
                settings.allowCommands(), structures, bonusChest);
    }
}
