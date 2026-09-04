package com.awesomeshot5051.singlebiome.Utilities.events;


import com.awesomeshot5051.singlebiome.Backend.VariableStorage.*;

import com.awesomeshot5051.singlebiome.Utilities.Mixins.server.*;

import com.awesomeshot5051.singlebiome.Utilities.client.api.*;

import com.awesomeshot5051.singlebiome.Utilities.data.*;

import com.awesomeshot5051.singlebiome.Utilities.data.datapack.*;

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

import net.neoforged.bus.api.*;

import net.neoforged.fml.common.*;

import net.neoforged.neoforge.event.level.LevelEvent;

import net.neoforged.neoforge.event.server.*;

import net.neoforged.neoforge.event.tick.*;


import java.io.*;

import java.util.*;


import static com.awesomeshot5051.singlebiome.Main.SingleBiomeChallenge.*;


@EventBusSubscriber(modid = "singlebiomechallenge")

public class WorldLoadHandler {


    public static Holder<Biome> targetBiomeOverride;


    @SubscribeEvent

    public static void onLevelLoad(LevelEvent.Load event) {

        if (!(event.getLevel() instanceof ServerLevel level)) return;

        if (level.dimension() != Level.OVERWORLD) return;


        ChallengeSavedData data = ChallengeSavedData.get(level);

        boolean dirty = false;


// --- Pending data flush (unchanged from your original) ---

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

        if (!SingleBiomeAPI.pendingChallenges.isEmpty()) {

            data.setChallenges(SingleBiomeAPI.pendingChallenges);

            SingleBiomeAPI.pendingChallenges.clear();

            dirty = true;

        }

        if (data.isCrossDimension() != SingleBiomeAPI.pendingCrossDimension) {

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

        ChallengeProgressManager.rebuildCache(data);


// NOTE: overworldNoiseSettings, netherSurfaceRules, endSurfaceRules

// no longer need to be set here — the data pack handles all of that.

    }


    @SubscribeEvent

    public static void onPlayerTickInEnd(PlayerTickEvent.Post event) {

        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        if (player.tickCount % 20 != 0) return;

        if (player.level().dimension() != Level.END) return;


        ServerLevel end = player.level().getServer().getLevel(Level.END);

        if (end == null) return;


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


    public static void tryDeferredEndPortalRestore(ServerLevel end, ChallengeSavedData data) {

        if (!data.isPendingEndPortalRestore()) return;


        EnderDragonFight fight = end.getDragonFight();

        if (fight == null) return;


        ((EndDragonFightInvoker) fight).singlebiome$spawnExitPortal(true);

        data.setPendingEndPortalRestore(false);

        data.setEndPortalSuppressed(false);

    }


    @SubscribeEvent

    public static void onPlayerFirstTick(PlayerTickEvent.Post event) {

        if (!(event.getEntity() instanceof ServerPlayer player)) return;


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


        player.setRespawnPosition(

                new ServerPlayer.RespawnConfig(

                        new net.minecraft.world.level.storage.LevelData.RespawnData(

                                net.minecraft.core.GlobalPos.of(targetDim, spawn),

                                0.0F, 0.0F),

                        true),

                false

        );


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


    @SubscribeEvent

    public static void onServerStarting(ServerStartingEvent event) {

        Variables.worldSpawnSet = false;


        try {

            ServerLevel overworld = event.getServer().getLevel(Level.OVERWORLD);

            if (overworld != null) {

                ChallengeSavedData data = ChallengeSavedData.get(overworld);

                String biomeId = data.getSingleBiomeId();

                if (biomeId != null && !biomeId.isEmpty()) {

                    Identifier id = Identifier.parse(biomeId);

                    ResourceKey<Biome> key = ResourceKey.create(Registries.BIOME, id);

                    event.getServer().registryAccess().lookupOrThrow(Registries.BIOME)

                            .get(key)

                            .ifPresent(ref -> targetBiomeOverride = ref);

                }

            }

        } catch (Exception ignored) {

// Handle cases where the level or registry might not be ready

        }


        var noiseSettings = event.getServer()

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


    @SubscribeEvent
    public static void onServerAboutToStart(ServerAboutToStartEvent event) {
        Variables.worldSpawnSet = false;
        MinecraftServer server = event.getServer();

        String biomeId = !SingleBiomeAPI.pendingBiome.isEmpty() ? SingleBiomeAPI.pendingBiome : Variables.targetBiomeId;
        String dimId = Variables.startingDimension != null ? Variables.startingDimension : "minecraft:overworld";
        boolean crossDim = Variables.crossDimensionBiome;

        if (biomeId != null && !biomeId.isEmpty()) {
            try {
                // Bake the virtual pack into the physical world folder so it survives future reloads!
                DataPackWriter.writePhysicalPack(server, biomeId, dimId, crossDim);
            } catch (IOException e) {
                LOGGER.atError().log("Failed to write physical pack", e);
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        targetBiomeOverride = null;
        Variables.overworldBiomeSource = null;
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