package com.awesomeshot5051.singlebiome.Utilities.data.datapack;

import com.awesomeshot5051.singlebiome.Utilities.client.api.*;
import com.google.gson.*;
import net.minecraft.server.packs.*;
import net.minecraft.world.level.storage.*;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.*;
import net.neoforged.neoforge.event.*;

import java.io.*;
import java.nio.charset.*;
import java.nio.file.*;
import java.util.*;

@EventBusSubscriber(modid = "singlebiomechallenge")
public class DataPackWriter {

    private static final String PACK_NAME = "singlebiome_active";

    public static Path getVirtualPackDir() {
        return net.neoforged.fml.loading.FMLPaths.CONFIGDIR.get().resolve("singlebiomechallenge").resolve("virtual_pack");
    }

    // 1. Injects the pack into memory BEFORE the world generates
    @SubscribeEvent
    public static void onAddPackFinders(AddPackFindersEvent event) {
        if (event.getPackType() != PackType.SERVER_DATA) return;

        try {
            Path tempPackDir = getVirtualPackDir();

            // CRITICAL: Always create data/minecraft so the pack registers the namespace!
            Files.createDirectories(tempPackDir.resolve("data").resolve("minecraft"));
            writeMcmeta(tempPackDir);

            net.minecraft.server.packs.PackLocationInfo info = new net.minecraft.server.packs.PackLocationInfo(
                    "singlebiome_virtual",
                    net.minecraft.network.chat.Component.literal("Single Biome Challenge Fix"),
                    net.minecraft.server.packs.repository.PackSource.BUILT_IN,
                    java.util.Optional.empty()
            );

            net.minecraft.server.packs.PackSelectionConfig config = new net.minecraft.server.packs.PackSelectionConfig(
                    true, net.minecraft.server.packs.repository.Pack.Position.TOP, false
            );

            net.minecraft.server.packs.repository.Pack pack = net.minecraft.server.packs.repository.Pack.readMetaAndCreate(
                    info,
                    new net.minecraft.server.packs.PathPackResources.PathResourcesSupplier(tempPackDir),
                    PackType.SERVER_DATA,
                    config
            );

            if (pack != null) {
                event.addRepositorySource(consumer -> consumer.accept(pack));
            }
        } catch (Exception e) {
            com.awesomeshot5051.singlebiome.Main.SingleBiomeChallenge.LOGGER.error("Failed to inject virtual pack", e);
        }
    }

    // 2. Called by UI "Done" button to prep the memory
    public static void updateVirtualPackState() {
        try {
            Path tempPackDir = getVirtualPackDir();
            String targetBiome = SingleBiomeAPI.pendingBiome;

            wipeDirectory(tempPackDir.resolve("data"));

            if (targetBiome != null && !targetBiome.isEmpty()) {
                writePackToPath(tempPackDir, targetBiome, SingleBiomeAPI.pendingStartingDimension, SingleBiomeAPI.pendingCrossDimension);
            } else {
                writeMcmeta(tempPackDir);
            }
        } catch (Exception e) {
            com.awesomeshot5051.singlebiome.Main.SingleBiomeChallenge.LOGGER.error("Failed to update virtual pack state", e);
        }
    }

    // 3. Called when the Server Stops to UNLOAD the pack and fix the Badlands leak
    public static void clearVirtualPack() {
        try {
            wipeDirectory(getVirtualPackDir().resolve("data"));
            writeMcmeta(getVirtualPackDir());
        } catch (Exception ignored) {
        }
    }

    // 4. Called as the server boots to physically bake it into the specific world's save folder
    public static void writePhysicalPack(net.minecraft.server.MinecraftServer server, String biomeId,
                                         String dimensionId, boolean crossDimension) throws IOException {
        Path packRoot = server.getWorldPath(LevelResource.ROOT).resolve("datapacks").resolve(PACK_NAME);
        writePackToPath(packRoot, biomeId, dimensionId, crossDimension);
    }

    // --- Core File Generators ---

    private static void writePackToPath(Path packRoot, String biomeId, String dimensionId, boolean crossDimension) throws IOException {
        wipeDirectory(packRoot.resolve("data"));
        Files.createDirectories(packRoot);
        writeMcmeta(packRoot);

        if (crossDimension) {
            writeDimensionFile(packRoot, "minecraft:overworld", "minecraft/dimension/overworld.json", biomeId);
            writeDimensionFile(packRoot, "minecraft:the_nether", "minecraft/dimension/the_nether.json", biomeId);
            writeDimensionFile(packRoot, "minecraft:the_end", "minecraft/dimension/the_end.json", biomeId);
        } else {
            writeDimensionFile(packRoot, dimensionId, dimensionFilePathFor(dimensionId), biomeId);
        }
    }

    private static void writeMcmeta(Path packRoot) throws IOException {
        JsonObject meta = new JsonObject();
        JsonObject pack = new JsonObject();
        pack.addProperty("description", "Single Biome Challenge");
        pack.addProperty("pack_format", 26);
        meta.add("pack", pack);
        writeJson(packRoot.resolve("pack.mcmeta"), meta);
    }

    private static void writeDimensionFile(Path packRoot, String dimensionId, String relativePath, String biomeId) throws IOException {
        Path file = packRoot.resolve("data").resolve(relativePath);
        Files.createDirectories(file.getParent());
        writeJson(file, buildDimensionJson(dimensionId, biomeId));
    }

    private static JsonObject buildDimensionJson(String dimensionId, String biomeId) {
        JsonObject root = new JsonObject();
        root.addProperty("type", dimensionTypeFor(dimensionId));

        JsonObject generator = new JsonObject();
        generator.addProperty("type", "minecraft:noise");
        generator.addProperty("settings", noiseSettingsFor(dimensionId));

        JsonObject biomeSource = new JsonObject();
        biomeSource.addProperty("type", "minecraft:fixed");
        biomeSource.addProperty("biome", biomeId);
        generator.add("biome_source", biomeSource);

        root.add("generator", generator);
        return root;
    }

    private static String dimensionTypeFor(String dimensionId) {
        return switch (dimensionId) {
            case "minecraft:the_nether" -> "minecraft:the_nether";
            case "minecraft:the_end" -> "minecraft:the_end";
            default -> "minecraft:overworld";
        };
    }

    private static String noiseSettingsFor(String dimensionId) {
        return switch (dimensionId) {
            case "minecraft:the_nether" -> "minecraft:nether";
            case "minecraft:the_end" -> "minecraft:end";
            default -> "minecraft:overworld";
        };
    }

    private static String dimensionFilePathFor(String dimensionId) {
        return switch (dimensionId) {
            case "minecraft:the_nether" -> "minecraft/dimension/the_nether.json";
            case "minecraft:the_end" -> "minecraft/dimension/the_end.json";
            default -> "minecraft/dimension/overworld.json";
        };
    }

    private static void writeJson(Path path, JsonObject obj) throws IOException {
        Gson gson = new GsonBuilder().setPrettyPrinting().create();
        try (Writer w = new OutputStreamWriter(Files.newOutputStream(path), StandardCharsets.UTF_8)) {
            gson.toJson(obj, w);
        }
    }

    public static void wipeDirectory(Path dir) throws IOException {
        if (!Files.exists(dir)) return;
        try (var stream = Files.walk(dir)) {
            stream.sorted(Comparator.reverseOrder()).map(Path::toFile).forEach(java.io.File::delete);
        }
    }
}