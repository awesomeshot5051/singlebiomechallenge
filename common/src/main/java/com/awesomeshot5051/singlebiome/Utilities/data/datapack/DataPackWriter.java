package com.awesomeshot5051.singlebiome.Utilities.data.datapack;

import com.awesomeshot5051.singlebiome.Utilities.client.api.*;
import com.google.gson.*;
import net.minecraft.server.packs.*;
import net.minecraft.world.level.storage.*;

import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.world.level.dimension.*;
import com.mojang.serialization.JsonOps;

import java.io.*;
import java.nio.charset.*;
import java.nio.file.*;
import java.util.*;

public class DataPackWriter {

    private static final String PACK_NAME = "singlebiome_active";

    public static Path getVirtualPackDir() {
        return com.awesomeshot5051.singlebiome.Main.Platform.get().configDir().resolve("singlebiomechallenge").resolve("virtual_pack");
    }

    // 1. Injects the pack into memory BEFORE the world generates
    // Loaders call this when collecting SERVER_DATA pack sources.
    public static void onAddPackFinders(java.util.function.Consumer<net.minecraft.server.packs.repository.RepositorySource> adder) {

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
                adder.accept(consumer -> consumer.accept(pack));
            }
        } catch (Exception e) {
            com.awesomeshot5051.singlebiome.Main.SingleBiomeChallenge.LOGGER.error("Failed to inject virtual pack", e);
        }
    }

    // 2. Called by UI "Done" button to prep the memory
    public static void updateVirtualPackState(HolderLookup.Provider registries, Registry<LevelStem> stems) {
        try {
            Path tempPackDir = getVirtualPackDir();
            String targetBiome = SingleBiomeAPI.pendingBiome;

            wipeDirectory(tempPackDir.resolve("data"));

            if (targetBiome != null && !targetBiome.isEmpty()) {
                writePackToPath(tempPackDir, targetBiome, SingleBiomeAPI.pendingStartingDimension, SingleBiomeAPI.pendingCrossDimension, registries, stems);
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

    // 4. Called as the world loads to physically bake it into the specific world's save folder
    public static void writePhysicalPack(net.minecraft.server.MinecraftServer server, String biomeId,
                                         String dimensionId, boolean crossDimension) throws IOException {
        Path packRoot = server.getWorldPath(LevelResource.ROOT).resolve("datapacks").resolve(PACK_NAME);
        writePackToPath(packRoot, biomeId, dimensionId, crossDimension,
                server.registryAccess(), server.registryAccess().lookupOrThrow(Registries.LEVEL_STEM));
    }

    // --- Core File Generators ---

    /** Noise settings whose terrain is shaped by the Overworld continentalness function. */
    private static final Set<String> OVERWORLD_TERRAIN = Set.of("minecraft:overworld", "minecraft:large_biomes", "minecraft:amplified");

    private static void writePackToPath(Path packRoot, String biomeId, String dimensionId, boolean crossDimension,
                                        HolderLookup.Provider registries, Registry<LevelStem> stems) throws IOException {
        wipeDirectory(packRoot.resolve("data"));
        Files.createDirectories(packRoot);
        writeMcmeta(packRoot);

        // Every dimension of the world is read from the dimension registry (modded ones included); only the biome
        // source is replaced, so each dimension keeps its own type, terrain and noise settings.
        boolean overworldTerrain = false;
        for (var entry : stems.entrySet()) {
            String id = entry.getKey().identifier().toString();
            if (!crossDimension && !id.equals(dimensionId)) continue;

            JsonObject stemJson = buildDimensionJson(entry.getValue(), biomeId, registries);
            if (stemJson == null) continue; // not a noise generator: nothing to replace
            writeDimensionFile(packRoot, id, stemJson);

            String settings = stemJson.getAsJsonObject("generator").has("settings")
                    ? stemJson.getAsJsonObject("generator").get("settings").getAsString() : "";
            if (OVERWORLD_TERRAIN.contains(settings)) overworldTerrain = true;
        }

        // A fixed biome only recolours the world: terrain comes from the noise router, which ignores biomes.
        // For ocean biomes the Overworld terrain must therefore be told to actually generate sea floor.
        Double continentalness = oceanContinentalness(biomeId);
        if (overworldTerrain && continentalness != null) {
            writeOceanContinents(packRoot, continentalness);
        }
    }

    /**
     * The dimension as JSON with its biome source replaced by the single biome, or null if it has no biome source
     * (flat and debug worlds). Nether-like dimensions keep the Warped Forest, see {@link #buildNetherBiomeSource}.
     */
    private static JsonObject buildDimensionJson(LevelStem stem, String biomeId, HolderLookup.Provider registries) {
        var encoded = LevelStem.CODEC.encodeStart(RegistryOps.create(JsonOps.INSTANCE, registries), stem).result();
        if (encoded.isEmpty() || !encoded.get().isJsonObject()) return null;

        JsonObject root = encoded.get().getAsJsonObject();
        if (!root.has("generator") || !root.get("generator").isJsonObject()) return null;
        JsonObject generator = root.getAsJsonObject("generator");
        if (!generator.has("biome_source")) return null;

        boolean netherLike = generator.has("settings") && "minecraft:nether".equals(generator.get("settings").getAsString());
        if (netherLike) {
            generator.add("biome_source", buildNetherBiomeSource(biomeId));
        } else {
            JsonObject biomeSource = new JsonObject();
            biomeSource.addProperty("type", "minecraft:fixed");
            biomeSource.addProperty("biome", biomeId);
            generator.add("biome_source", biomeSource);
        }
        return root;
    }

    private static void writeDimensionFile(Path packRoot, String dimensionId, JsonObject json) throws IOException {
        Identifier id = Identifier.parse(dimensionId);
        Path file = packRoot.resolve("data").resolve(id.getNamespace()).resolve("dimension").resolve(id.getPath() + ".json");
        Files.createDirectories(file.getParent());
        writeJson(file, json);
    }

    /**
     * The continentalness the Overworld terrain is forced to for an ocean biome, or null for non-ocean biomes.
     * Vanilla bands: deep ocean -1.05..-0.455, ocean -0.455..-0.19.
     */
    private static Double oceanContinentalness(String biomeId) {
        if (biomeId == null || !biomeId.contains("ocean")) return null;
        return biomeId.contains("deep_") ? -0.75 : -0.33;
    }

    private static void writeOceanContinents(Path packRoot, double continentalness) throws IOException {
        Path file = packRoot.resolve("data").resolve("minecraft").resolve("worldgen").resolve("density_function")
                .resolve("overworld").resolve("continents.json");
        Files.createDirectories(file.getParent());
        JsonObject root = new JsonObject();
        root.addProperty("type", "minecraft:constant");
        root.addProperty("argument", continentalness);
        writeJson(file, root);
    }

    public static void writeMcmeta(Path packRoot) throws IOException {
        JsonObject meta = new JsonObject();
        JsonObject pack = new JsonObject();
        pack.addProperty("description", "Single Biome Challenge");
        // 26.4 reads min_format/max_format; a stale pack_format makes the pack incompatible with the running game.
        int format = net.minecraft.SharedConstants.getCurrentVersion().packVersion(PackType.SERVER_DATA).major();
        pack.addProperty("min_format", format);
        pack.addProperty("max_format", format);
        meta.add("pack", pack);
        writeJson(packRoot.resolve("pack.mcmeta"), meta);
    }



    /**
     * The Nether keeps vanilla's five-biome climate layout, but every biome except the Warped Forest becomes the
     * single biome. The Warped Forest is left alone (it has unique features), and it also keeps the Nether
     * recognisable to the structure logic so Fortresses and Bastions still generate.
     */
    private static JsonObject buildNetherBiomeSource(String biomeId) {
        // temperature, humidity, offset: vanilla's nether preset
        Object[][] entries = {
                {"minecraft:nether_wastes", 0.0, 0.0, 0.0},
                {"minecraft:soul_sand_valley", 0.0, -0.5, 0.0},
                {"minecraft:crimson_forest", 0.4, 0.0, 0.0},
                {"minecraft:warped_forest", 0.0, 0.5, 0.375},
                {"minecraft:basalt_deltas", -0.5, 0.0, 0.175},
        };
        JsonArray biomes = new JsonArray();
        for (Object[] e : entries) {
            String vanilla = (String) e[0];
            JsonObject entry = new JsonObject();
            entry.addProperty("biome", "minecraft:warped_forest".equals(vanilla) ? vanilla : biomeId);
            JsonObject params = new JsonObject();
            params.addProperty("temperature", (Double) e[1]);
            params.addProperty("humidity", (Double) e[2]);
            params.addProperty("continentalness", 0.0);
            params.addProperty("erosion", 0.0);
            params.addProperty("depth", 0.0);
            params.addProperty("weirdness", 0.0);
            params.addProperty("offset", (Double) e[3]);
            entry.add("parameters", params);
            biomes.add(entry);
        }
        JsonObject source = new JsonObject();
        source.addProperty("type", "minecraft:multi_noise");
        source.add("biomes", biomes);
        return source;
    }




    private static void writeJson(Path path, JsonElement obj) throws IOException {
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