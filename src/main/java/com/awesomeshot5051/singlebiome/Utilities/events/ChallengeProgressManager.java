package com.awesomeshot5051.singlebiome.Utilities.events;

import com.awesomeshot5051.singlebiome.Backend.VariableStorage.*;
import com.awesomeshot5051.singlebiome.Utilities.data.*;
import net.minecraft.core.registries.*;
import net.minecraft.network.chat.*;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.stats.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.dimension.end.*;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.*;
import net.neoforged.neoforge.event.entity.living.*;
import net.neoforged.neoforge.event.server.*;
import net.neoforged.neoforge.event.tick.*;

import java.util.*;
import java.util.concurrent.*;

@EventBusSubscriber(modid = "singlebiomechallenge") // Logical Server
public class ChallengeProgressManager {

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        ChallengeSavedData data = ChallengeSavedData.get(event.getServer().overworld());
        rebuildCache(data);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        // Wipe memory so it doesn't bleed into other worlds
        Variables.PROGRESS_CACHE.clear();
    }

    /**
     * Translates the disk data into our fast nested-map inside the Variables class
     */
    public static void rebuildCache(ChallengeSavedData data) {
        Variables.PROGRESS_CACHE.clear();

        for (DimensionChallenge challenge : data.getChallenges()) {
            Map<String, Boolean> requirementsMap = new ConcurrentHashMap<>();
            List<String> completedOnDisk = data.getCompletedRequirements().getOrDefault(challenge.dimensionId(), List.of());

            for (String req : challenge.requirements()) {
                requirementsMap.put(req, completedOnDisk.contains(req));
            }

            Variables.PROGRESS_CACHE.put(challenge.dimensionId(), requirementsMap);
        }
    }

    /**
     * Scans the player's inventory and location continuously to dynamically flip the booleans
     */
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        // Only run on the server side, once per second (every 20 ticks)
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 0) return;

        boolean didUnlockSomething = false;

        for (Map.Entry<String, Map<String, Boolean>> dimensionEntry : Variables.PROGRESS_CACHE.entrySet()) {
            String dimensionId = dimensionEntry.getKey();
            Map<String, Boolean> requirements = dimensionEntry.getValue();

            for (Map.Entry<String, Boolean> reqEntry : requirements.entrySet()) {
                if (reqEntry.getValue()) continue; // Skip if already unlocked

                String reqString = reqEntry.getKey();

                // Parse the string for our quantity token (e.g. "minecraft:apple#50")
                String[] parts = reqString.split("#");
                Identifier reqId = Identifier.parse(parts[0]);
                int targetAmount = parts.length > 1 ? Integer.parseInt(parts[1]) : 1;

                boolean justUnlocked = false;

                // 1. IS IT AN ITEM? (Count all occurrences in inventory)
                if (BuiltInRegistries.ITEM.containsKey(reqId)) {
                    Item targetItem = BuiltInRegistries.ITEM.getValue(reqId);
                    if (countPlayerItems(player, targetItem) >= targetAmount) {
                        justUnlocked = true;
                    }
                }
                // 2. IS IT A BLOCK? (Count block-items in inventory)
                else if (BuiltInRegistries.BLOCK.containsKey(reqId)) {
                    Block targetBlock = BuiltInRegistries.BLOCK.getValue(reqId);
                    if (countPlayerItems(player, targetBlock.asItem()) >= targetAmount) {
                        justUnlocked = true;
                    }
                }
                // 3. IS IT A BIOME? (Check where the player is standing)
                else if (player.level().getBiome(player.blockPosition()).is(ResourceKey.create(Registries.BIOME, reqId))) {
                    justUnlocked = true;
                }
                // 4. IS IT A STRUCTURE? (Check if the chunk contains the structure via Predicate)
                else if (player.level().getLevel().structureManager().getStructureWithPieceAt(
                        player.blockPosition(),
                        holder -> holder.is(ResourceKey.create(Registries.STRUCTURE, reqId))
                ).isValid()) {
                    justUnlocked = true;
                }

                // If any of the above triggered, unlock it!
                if (justUnlocked) {
                    requirements.put(reqString, true);

                    ChallengeSavedData data = ChallengeSavedData.get(player.level().getLevel());
                    data.markRequirementComplete(dimensionId, reqString);

                    didUnlockSomething = true;
                }
            }
        }

        if (didUnlockSomething) {
            ChallengeSavedData data = ChallengeSavedData.get(player.level().getLevel());
            rebuildCache(data);

            // ==================== NEW: Handle Overworld Unlock ====================
            handleOverworldUnlockIfNeeded(player, data);
        }
    }

    /**
     * Called only when something was unlocked this tick.
     * Clears the player's personal respawn point **only** if:
     * A) Starting dimension is the End
     * B) Overworld has just become fully unlocked
     */
    public static void handleOverworldUnlockIfNeeded(ServerPlayer player, ChallengeSavedData data) {
        // Only relevant if the challenge started in the End
        if (!"minecraft:the_end".equals(data.getStartingDimension())) {
            return;
        }

        // Only act once the Overworld becomes fully unlocked
        if (!Variables.isDimensionFullyUnlocked("minecraft:overworld")) {
            return;
        }

        ServerLevel endLevel = player.level().getServer().getLevel(Level.END);
        if (endLevel == null) {
            return;
        }

        EnderDragonFight fight = endLevel.getDragonFight();

        if (fight != null) {
            // ✅ Fight exists → restore portal immediately
            WorldLoadHandler.tryDeferredEndPortalRestore(endLevel, data);
        } else {
            // ✅ Fight does not exist yet → defer restoration
            data.setPendingEndPortalRestore(true);
            data.setDirty();
        }

        // ✅ Clear player respawn so End portal falls back to world spawn
        player.setRespawnPosition(null, false);

        player.sendSystemMessage(
                Component.literal("§aThe Overworld has been unlocked! Jump through the End portal to return there.")
        );
    }


    /**
     * Listens specifically for when an entity dies to check for Mob Requirements
     */
    @SubscribeEvent
    public static void onEntityKilled(LivingDeathEvent event) {
        // If the entity wasn't killed by a player, ignore it
        if (event.getEntity().level().isClientSide() || !(event.getSource().getEntity() instanceof ServerPlayer player)) {
            return;
        }

        Identifier killedEntityId = BuiltInRegistries.ENTITY_TYPE.getKey(event.getEntity().getType());
        String killedEntityString = killedEntityId.toString();
        boolean didUnlockSomething = false;

        for (Map.Entry<String, Map<String, Boolean>> dimensionEntry : Variables.PROGRESS_CACHE.entrySet()) {
            String dimensionId = dimensionEntry.getKey();
            Map<String, Boolean> requirements = dimensionEntry.getValue();

            for (Map.Entry<String, Boolean> reqEntry : requirements.entrySet()) {
                if (reqEntry.getValue()) continue; // Already unlocked

                String reqString = reqEntry.getKey();

                // Parse the target mob and the required kill count
                String[] parts = reqString.split("#");
                String targetMobId = parts[0];
                int targetAmount = parts.length > 1 ? Integer.parseInt(parts[1]) : 1;

                if (targetMobId.equals(killedEntityString)) {
                    // Fetch the vanilla statistic for how many of this mob the player has killed
                    int currentKills = player.getStats().getValue(Stats.ENTITY_KILLED.get(event.getEntity().getType()));

                    // We add +1 because the Vanilla stat increments slightly AFTER the death event completes
                    if (currentKills + 1 >= targetAmount) {
                        requirements.put(reqString, true);

                        ChallengeSavedData data = ChallengeSavedData.get(player.level().getLevel());
                        data.markRequirementComplete(dimensionId, reqString);

                        didUnlockSomething = true;
                    }
                }
            }
        }

        if (didUnlockSomething) {
            ChallengeSavedData data = ChallengeSavedData.get(player.level().getLevel());
            rebuildCache(data);
            handleOverworldUnlockIfNeeded(player, data);   // also check on mob kills
        }
    }

    /**
     * Helper method to accurately count total amount of a specific item across the entire inventory
     */
    private static int countPlayerItems(ServerPlayer player, Item targetItem) {
        if (targetItem == null || targetItem == net.minecraft.world.item.Items.AIR) return 0;

        int total = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(targetItem)) {
                total += stack.getCount();
            }
        }
        return total;
    }
}