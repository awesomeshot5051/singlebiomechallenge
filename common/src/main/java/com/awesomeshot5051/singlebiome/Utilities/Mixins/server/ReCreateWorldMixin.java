package com.awesomeshot5051.singlebiome.Utilities.Mixins.server;

import com.awesomeshot5051.singlebiome.Main.*;
import com.awesomeshot5051.singlebiome.Utilities.client.api.*;
import com.awesomeshot5051.singlebiome.Utilities.data.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.screens.worldselection.*;
import net.minecraft.nbt.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.storage.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

import java.io.*;
import java.util.*;

@Mixin(WorldSelectionList.WorldListEntry.class)
public abstract class ReCreateWorldMixin {

    // 1. In 26.1, WorldSummary is LevelSummary
    @Shadow
    @Final
    private LevelSummary summary;

    @Inject(method = "recreateWorld", at = @At("HEAD"))
    private void singlebiome$copyChallengeDataOnRecreate(CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        String levelId = this.summary.getLevelId();

        try (LevelStorageSource.LevelStorageAccess access = mc.getLevelSource().createAccess(levelId)) {
            File dataFile = access
                    .getDimensionPath(Level.OVERWORLD)
                    .resolve("data")
                    .resolve("singlebiomechallenge")
                    .resolve("challenge_data.dat")
                    .toFile();

            if (!dataFile.exists()) return;

            CompoundTag root = NbtIo.readCompressed(dataFile.toPath(), NbtAccounter.unlimitedHeap());

            if (!root.contains("data")) {
                SingleBiomeChallenge.LOGGER.warn("Single Biome Challenge: Found challenge_data.dat but no valid 'data' compound");
                return;
            }

            Optional<CompoundTag> dataTagOpt = root.getCompound("data");
            if (dataTagOpt.isEmpty()) {
                SingleBiomeChallenge.LOGGER.warn("Single Biome Challenge: Found challenge_data.dat but no valid 'data' compound");
                return;
            }
            CompoundTag dataTag = dataTagOpt.get();

            ChallengeSavedData.CODEC
                    .parse(NbtOps.INSTANCE, dataTag)
                    .resultOrPartial(err ->
                            SingleBiomeChallenge.LOGGER.error(
                                    "Single Biome Challenge: Failed to parse re-create data: {}", err
                            )
                    )
                    .ifPresent(data -> {
                        SingleBiomeAPI.pendingBiome = data.getSingleBiomeId();
                        SingleBiomeAPI.pendingCrossDimension = data.isCrossDimension();
                        SingleBiomeAPI.pendingStartingDimension = data.getStartingDimension();

                        SingleBiomeAPI.pendingChallenges.clear();
                        SingleBiomeAPI.pendingChallenges.addAll(data.getChallenges());
                        SingleBiomeAPI.pendingGoals.clear();
                        SingleBiomeAPI.pendingGoals.addAll(data.getGoals());
                        SingleBiomeAPI.pendingPackRefresh = !data.getSingleBiomeId().isEmpty();

                        SingleBiomeChallenge.LOGGER.info(
                                "Single Biome Challenge: Successfully cloned challenge settings for: {}", levelId
                        );
                    });

        } catch (Exception e) {
            SingleBiomeChallenge.LOGGER.error("Single Biome Challenge: Critical error during world re-creation data sync.", e);
        }
    }
}