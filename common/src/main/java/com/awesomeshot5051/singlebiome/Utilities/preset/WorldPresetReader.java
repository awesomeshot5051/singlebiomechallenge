package com.awesomeshot5051.singlebiome.Utilities.preset;

import com.awesomeshot5051.singlebiome.Utilities.data.*;
import net.minecraft.nbt.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.storage.*;

import java.io.*;
import java.nio.file.*;
import java.util.*;

/** Reads the challenge settings out of a world's save folder (without loading the world). */
public final class WorldPresetReader {

    private WorldPresetReader() {
    }

    /** The world's saved challenge settings, or empty if the world has none. */
    public static Optional<ChallengePreset> read(LevelStorageSource.LevelStorageAccess access) throws IOException {
        Path file = access.getDimensionPath(Level.OVERWORLD).resolve("data").resolve("singlebiomechallenge").resolve("challenge_data.dat");
        if (!Files.exists(file)) return Optional.empty();

        CompoundTag root = NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap());
        Optional<CompoundTag> data = root.getCompound("data");
        if (data.isEmpty()) return Optional.empty();

        return ChallengeSavedData.CODEC.parse(NbtOps.INSTANCE, data.get()).result().map(ChallengePreset::fromSavedData);
    }
}
