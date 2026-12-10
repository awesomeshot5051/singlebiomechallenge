package com.awesomeshot5051.singlebiome.Utilities.events;


import com.awesomeshot5051.singlebiome.Backend.VariableStorage.*;

import com.awesomeshot5051.singlebiome.Utilities.Mixins.server.*;

import com.awesomeshot5051.singlebiome.Utilities.client.api.*;

import com.awesomeshot5051.singlebiome.Utilities.data.*;

import com.awesomeshot5051.singlebiome.Utilities.data.datapack.*;
import com.awesomeshot5051.singlebiome.Utilities.server.Dimensions.*;
import com.awesomeshot5051.singlebiome.Utilities.server.Structures.*;

import net.minecraft.core.*;

import net.minecraft.core.registries.*;

import net.minecraft.resources.*;

import net.minecraft.server.*;

import net.minecraft.server.level.*;

import net.minecraft.stats.*;

import net.minecraft.tags.*;

import net.minecraft.util.*;

import net.minecraft.world.level.*;

import net.minecraft.world.level.biome.*;

import net.minecraft.world.level.block.*;

import net.minecraft.world.level.block.state.*;

import net.minecraft.world.level.dimension.end.*;

import net.minecraft.world.level.levelgen.*;







import java.io.*;

import java.util.*;


import static com.awesomeshot5051.singlebiome.Main.SingleBiomeChallenge.*;



public class WorldLoadHandler {


    public static Holder<Biome> targetBiomeOverride;



    public static void onLevelLoad(ServerLevel level) {

        // Remember every dimension whose biome was replaced (the light/ceiling tweaks only apply to those).
        if (StructureRules.isOverridden(level.getChunkSource().getGenerator())) {
            OverriddenDimensions.register(level.dimensionType());
        }

        if (level.dimension() != Level.OVERWORLD) return;


        ChallengeSavedData data = ChallengeSavedData.get(level);

        boolean dirty = false;


// --- Pending data flush (unchanged from your original) ---

        // Pending values only describe a world being created; on a normal load they are defaults and must
        // not overwrite what is saved (this used to reset the cross-dimension flag on every reload).
        boolean creatingWorld = !SingleBiomeAPI.pendingBiome.isEmpty();

        if (!SingleBiomeAPI.pendingBiome.isEmpty()) {

            data.setSingleBiomeId(SingleBiomeAPI.pendingBiome);

            SingleBiomeAPI.pendingBiome = "";

            dirty = true;

        }

        if (SingleBiomeAPI.pendingStartingDimension != null &&

                !"minecraft:overworld".equals(SingleBiomeAPI.pendingStartingDimension)) {

            data.setStartingDimension(SingleBiomeAPI.pendingStartingDimension);

            Variables.startingDimension = SingleBiomeAPI.pendingStartingDimension;

            SingleBiomeAPI.pendingStartingDimension = "minecraft:overworld";

            dirty = true;

        }

        if (!SingleBiomeAPI.pendingGoals.isEmpty()) {

            data.setGoals(new ArrayList<>(SingleBiomeAPI.pendingGoals));

            SingleBiomeAPI.pendingGoals.clear();

            dirty = true;

        }

        if (!SingleBiomeAPI.pendingChallenges.isEmpty()) {

            data.setChallenges(SingleBiomeAPI.pendingChallenges);

            SingleBiomeAPI.pendingChallenges.clear();

            dirty = true;

        }

        if (creatingWorld && data.isCrossDimension() != SingleBiomeAPI.pendingCrossDimension) {

            data.setCrossDimension(SingleBiomeAPI.pendingCrossDimension);

            dirty = true;

        }

        if (dirty) data.setDirty();


// --- Resolve targetBiomeOverride for challenge logic (keep this) ---

        if (!data.getSingleBiomeId().isEmpty()) {

            Identifier id = Identifier.parse(data.getSingleBiomeId());

            ResourceKey<Biome> key = ResourceKey.create(Registries.BIOME, id);

            level.getServer()

                    .registryAccess()

                    .lookupOrThrow(Registries.BIOME)

                    .get(key)

                    .ifPresent(ref -> targetBiomeOverride = ref);

        }


        Variables.crossDimensionBiome = data.isCrossDimension();
        bakePhysicalPack(level.getServer(), data);

        ChallengeProgressManager.rebuildCache(data);


// NOTE: overworldNoiseSettings, netherSurfaceRules, endSurfaceRules

// no longer need to be set here — the data pack handles all of that.

    }



    public static void onPlayerTickInEnd(ServerPlayer player) {

        if (player.tickCount % 20 != 0) return;

        if (player.level().dimension() != Level.END) return;


        ServerLevel end = player.level().getServer().getLevel(Level.END);

        if (end == null) return;

        placeEndSpikesIfNeeded(end);

        EnderDragonFight fight = end.getDragonFight();

        if (fight == null) return;


        ChallengeSavedData data =

                ChallengeSavedData.get(player.level().getServer().overworld());


        boolean overworldUnlocked =

                Variables.isDimensionFullyUnlocked("minecraft:overworld");


        if (!overworldUnlocked) {

            if (!fight.hasPreviouslyKilledDragon()) return;

            if (data.isEndPortalSuppressed()) return;


            ((EndDragonFightInvoker) fight).singlebiome$spawnExitPortal(false);

            data.setEndPortalSuppressed(true);

            data.setPendingEndPortalRestore(true);

            return;

        }


        tryDeferredEndPortalRestore(end, data);

    }


    /**
     * The obsidian pillars (and their crystals) are a feature of the vanilla "the_end" biome. When the End uses the
     * single biome instead, nothing places them, so place them once ourselves.
     */
    private static void placeEndSpikesIfNeeded(ServerLevel end) {
        ChallengeSavedData data = ChallengeSavedData.get(end.getServer().overworld());
        if (data.areEndSpikesPlaced()) return;

        var biomeSource = end.getChunkSource().getGenerator().getBiomeSource();
        boolean hasVanillaEndBiome = biomeSource.possibleBiomes().stream().anyMatch(h -> h.is(Biomes.THE_END));
        if (hasVanillaEndBiome) {
            // Vanilla End biomes place the pillars on their own.
            data.setEndSpikesPlaced(true);
            return;
        }

        var spike = end.registryAccess().lookupOrThrow(Registries.CONFIGURED_FEATURE)
                .get(ResourceKey.create(Registries.CONFIGURED_FEATURE, Identifier.withDefaultNamespace("end_spike")));
        if (spike.isEmpty()) return;

        try {
            var generator = end.getChunkSource().getGenerator();
            // Every spike is placed by the chunk its centre is in; they all lie within ~43 blocks of the origin.
            for (int cx = -4; cx <= 3; cx++) {
                for (int cz = -4; cz <= 3; cz++) {
                    spike.get().value().place(end, generator, end.getRandom(), new BlockPos(cx * 16, 0, cz * 16));
                }
            }
            data.setEndSpikesPlaced(true);
        } catch (Exception e) {
            LOGGER.error("Failed to place End pillars", e);
        }
    }

    public static void tryDeferredEndPortalRestore(ServerLevel end, ChallengeSavedData data) {

        if (!data.isPendingEndPortalRestore()) return;


        EnderDragonFight fight = end.getDragonFight();

        if (fight == null) return;


        ((EndDragonFightInvoker) fight).singlebiome$spawnExitPortal(true);

        data.setPendingEndPortalRestore(false);

        data.setEndPortalSuppressed(false);

    }



    public static void onPlayerFirstTick(ServerPlayer player) {


        if (player.getStats().getValue(Stats.CUSTOM.get(Stats.LEAVE_GAME)) != 0) return;

        if (Variables.worldSpawnSet) return;


        ServerLevel overworld = player.level().getServer().overworld();

        ChallengeSavedData data = ChallengeSavedData.get(overworld);


        if ("minecraft:overworld".equals(data.getStartingDimension())) return;


        ResourceKey<Level> targetDim =

                ResourceKey.create(Registries.DIMENSION,

                        Identifier.parse(data.getStartingDimension()));


        ServerLevel target = player.level().getServer().getLevel(targetDim);

        if (target == null) return;


        BlockPos spawn = findSafeDimensionSpawn(target);


        // Respawn in the starting dimension only while the Overworld is still locked. Otherwise the End's exit portal (which
        // sends you to your respawn point) would keep sending you back to the End even though the Overworld is open.
        boolean endStartWithOpenOverworld = targetDim == Level.END && Variables.isDimensionFullyUnlocked("minecraft:overworld");
        if (!endStartWithOpenOverworld) {
        player.setRespawnPosition(

                new ServerPlayer.RespawnConfig(

                        new net.minecraft.world.level.storage.LevelData.RespawnData(

                                net.minecraft.core.GlobalPos.of(targetDim, spawn),

                                0.0F, 0.0F),

                        true),

                false

        );
        }

        player.teleportTo(

                target,

                spawn.getX() + 0.5,

                spawn.getY() + 1,

                spawn.getZ() + 0.5,

                Set.of(),

                0.0F,

                0.0F,

                true

        );


        Variables.worldSpawnSet = true;

    }



        /** Resolves the single-biome override from saved data (needs the overworld to be loaded). */
    public static void applyBiomeOverride(MinecraftServer server) {
        try {

            ServerLevel overworld = server.getLevel(Level.OVERWORLD);

            if (overworld != null) {

                ChallengeSavedData data = ChallengeSavedData.get(overworld);

                String biomeId = data.getSingleBiomeId();

                if (biomeId != null && !biomeId.isEmpty()) {

                    Identifier id = Identifier.parse(biomeId);

                    ResourceKey<Biome> key = ResourceKey.create(Registries.BIOME, id);

                    server.registryAccess().lookupOrThrow(Registries.BIOME)

                            .get(key)

                            .ifPresent(ref -> targetBiomeOverride = ref);

                }

            }

        } catch (Exception ignored) {

// Handle cases where the level or registry might not be ready

        }
    }

    public static void onServerStarting(MinecraftServer server) {
        Variables.worldSpawnSet = false;
        applyBiomeOverride(server);

        var noiseSettings = server

                .registryAccess()

                .lookupOrThrow(Registries.NOISE_SETTINGS);


        Variables.overworldNoiseSettings = noiseSettings.get(NoiseGeneratorSettings.OVERWORLD)

                .orElse(null);

        Variables.netherSurfaceRules = noiseSettings.getOptional(NoiseGeneratorSettings.NETHER)

                .map(NoiseGeneratorSettings::surfaceRule)

                .orElse(null);

        Variables.endSurfaceRules = noiseSettings.getOptional(NoiseGeneratorSettings.END)

                .map(NoiseGeneratorSettings::surfaceRule)

                .orElse(null);

    }


    public static void onServerAboutToStart(MinecraftServer server) {
        Variables.worldSpawnSet = false;
        // The world-folder pack is written from the saved challenge data in onLevelLoad.
        resolveSettingsEarly(server);
    }

    /**
     * The structure logic runs while the very first level is still being created, before onLevelLoad. Resolve the
     * single biome here already (from the pending world-creation settings, or else the saved file).
     */
    private static void resolveSettingsEarly(MinecraftServer server) {
        targetBiomeOverride = null;
        Variables.crossDimensionBiome = false;
        Variables.startingDimension = null;
        OverriddenDimensions.clear();
        try {
            String biomeId = SingleBiomeAPI.pendingBiome;
            boolean cross = SingleBiomeAPI.pendingCrossDimension;
            String startDim = SingleBiomeAPI.pendingStartingDimension;

            if (biomeId == null || biomeId.isEmpty()) {
                java.nio.file.Path file = server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT)
                        .resolve("dimensions").resolve("minecraft").resolve("overworld")
                        .resolve("data").resolve("singlebiomechallenge").resolve("challenge_data.dat");
                if (!java.nio.file.Files.exists(file)) return;
                var root = net.minecraft.nbt.NbtIo.readCompressed(file, net.minecraft.nbt.NbtAccounter.unlimitedHeap());
                var dataTag = root.getCompound("data");
                if (dataTag.isEmpty()) return;
                var saved = ChallengeSavedData.CODEC.parse(net.minecraft.nbt.NbtOps.INSTANCE, dataTag.get()).result();
                if (saved.isEmpty()) return;
                biomeId = saved.get().getSingleBiomeId();
                cross = saved.get().isCrossDimension();
                startDim = saved.get().getStartingDimension();
            }
            if (biomeId == null || biomeId.isEmpty()) return;

            ResourceKey<Biome> key = ResourceKey.create(Registries.BIOME, Identifier.parse(biomeId));
            server.registryAccess().lookupOrThrow(Registries.BIOME).get(key).ifPresent(ref -> targetBiomeOverride = ref);
            Variables.crossDimensionBiome = cross;
            Variables.startingDimension = startDim;
        } catch (Exception e) {
            LOGGER.warn("Could not resolve single biome settings early", e);
        }
    }

    /**
     * Bakes the single-biome data pack into the world folder so it keeps being applied on every later load
     * (a world's saved dimensions are overridden by whatever the data packs provide).
     * Uses the authoritative saved data, so the cross-dimension flag and starting dimension are always correct.
     */
    private static void bakePhysicalPack(MinecraftServer server, ChallengeSavedData data) {
        String biomeId = data.getSingleBiomeId();
        if (biomeId == null || biomeId.isEmpty()) return;
        try {
            DataPackWriter.writePhysicalPack(server, biomeId, data.getStartingDimension(), data.isCrossDimension());
        } catch (IOException e) {
            LOGGER.atError().log("Failed to write physical pack", e);
        }
    }

    public static void onServerStopped(MinecraftServer server) {
        targetBiomeOverride = null;
        Variables.overworldBiomeSource = null;
        Variables.crossDimensionBiome = false;
        Variables.startingDimension = null;
        OverriddenDimensions.clear();
        Variables.worldSpawnSet = false;

        // CRITICAL FIX: Wipe the virtual pack from memory so it doesn't bleed into new worlds!
        SingleBiomeAPI.clearPending();
        DataPackWriter.clearVirtualPack();
    }


    private static BlockPos findSafeDimensionSpawn(ServerLevel level) {

        if (level.dimension() == Level.END) {

            return findOuterEndIslandSpawn(level);

        }

        BlockPos center = level.getRespawnData().pos();

        for (int xOffset = -16; xOffset <= 16; xOffset += 2) {

            for (int zOffset = -16; zOffset <= 16; zOffset += 2) {

                BlockPos checkPos = center.offset(xOffset, 0, zOffset);

                BlockPos candidate;


                if (level.dimension() == Level.NETHER) {

                    candidate = findNetherFloor(level, checkPos.getX(), checkPos.getZ());

                } else {

                    int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, checkPos.getX(), checkPos.getZ());

                    candidate = new BlockPos(checkPos.getX(), y, checkPos.getZ());

                }


                BlockState floor = level.getBlockState(candidate.below());

                boolean isLava = floor.is(Blocks.LAVA) || floor.getFluidState().is(FluidTags.LAVA);


                if (!isLava && level.getBlockState(candidate).isAir() && level.getBlockState(candidate.above()).isAir()) {

                    return candidate;

                }

            }

        }

        return center;

    }


    private static BlockPos findNetherFloor(ServerLevel level, int x, int z) {

        for (int y = 31; y < 100; y++) {

            BlockPos p = new BlockPos(x, y, z);

            BlockState floor = level.getBlockState(p.below());


            if (level.getBlockState(p).isAir() && level.getBlockState(p.above()).isAir() && !floor.isAir()) {

                if (!floor.is(Blocks.LAVA) && floor.getFluidState().isEmpty()) {

                    return p;

                }

            }

        }

        return new BlockPos(x, 64, z);

    }


    private static BlockPos findOuterEndIslandSpawn(ServerLevel level) {

        RandomSource random = level.getRandom();


        for (int i = 0; i < 128; i++) {

            double angle = random.nextDouble() * Math.PI * 2;

            int radius = 1024 + random.nextInt(512);


            int x = (int) (Math.cos(angle) * radius);

            int z = (int) (Math.sin(angle) * radius);


            ChunkPos chunkPos = new ChunkPos(x >> 4, z >> 4);

            level.getChunkSource().getChunk(chunkPos.x(), chunkPos.z(), true);


            for (int y = 120; y > 40; y--) {

                BlockPos pos = new BlockPos(x, y, z);

                BlockState below = level.getBlockState(pos.below());


                if (!below.isAir()

                        && !below.getFluidState().is(FluidTags.LAVA)

                        && level.getBlockState(pos).isAir()

                        && level.getBlockState(pos.relative(Direction.UP)).isAir()) {

                    return pos;

                }

            }

        }

        BlockPos fallback = new BlockPos(1200, 64, 0);

        level.setBlock(fallback.below(), Blocks.END_STONE.defaultBlockState(), 3);

        return fallback.above();

    }

}