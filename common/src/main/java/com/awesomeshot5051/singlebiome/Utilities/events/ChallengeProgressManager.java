package com.awesomeshot5051.singlebiome.Utilities.events;

import com.awesomeshot5051.singlebiome.Backend.VariableStorage.*;
import com.awesomeshot5051.singlebiome.Utilities.data.*;
import net.minecraft.core.registries.*;
import net.minecraft.network.chat.*;
import net.minecraft.resources.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.stats.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.dimension.end.*;

import java.util.*;
import java.util.concurrent.*;

public class ChallengeProgressManager {

    public static void onServerStarted(MinecraftServer server) {
        ChallengeSavedData data = ChallengeSavedData.get(server.overworld());
        rebuildCache(data);
    }

    public static void onServerStopped() {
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

        Variables.GOAL_CACHE.clear();
        for (ChallengeGoal goal : data.getGoals()) {
            Variables.GOAL_CACHE.put(goal.encode(), data.getCompletedGoals().contains(goal.encode()));
        }
    }

    /**
     * Scans the player's inventory and location continuously to dynamically flip the booleans
     */
    public static void onPlayerTick(ServerPlayer player) {
        // Only run on the server side, once per second (every 20 ticks)
        if (player.tickCount % 20 != 0) return;

        checkGoals(player);

        boolean didUnlockSomething = false;
        List<String[]> completed = new ArrayList<>();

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
                    completed.add(new String[]{dimensionId, reqString});
                }
            }
        }

        if (didUnlockSomething) {
            ChallengeSavedData data = ChallengeSavedData.get(player.level().getLevel());
            rebuildCache(data);
            for (String[] done : completed) ChallengeMessages.sendCompleted(player, done[0], done[1]);

            // ==================== NEW: Handle Overworld Unlock ====================
            handleOverworldUnlockIfNeeded(player, data);
        }
    }

    /** Checks every goal that is not done yet for this player; announces and saves the ones that just completed. */
    public static void checkGoals(ServerPlayer player) {
        if (Variables.GOAL_CACHE.isEmpty()) return;
        ChallengeSavedData data = ChallengeSavedData.get(player.level().getLevel());
        boolean changed = false;
        for (ChallengeGoal goal : new ArrayList<>(data.getGoals())) {
            String key = goal.encode();
            if (data.getCompletedGoals().contains(key)) continue;
            if (isGoalMet(goal, player, data)) {
                data.markGoalComplete(key);
                changed = true;
                rebuildCache(data);
                ChallengeMessages.sendGoalCompleted(player, goal, GoalChecks.allGoalsDone(Variables.GOAL_CACHE));
            }
        }
        if (changed) data.setDirty();
    }

    private static boolean isGoalMet(ChallengeGoal goal, ServerPlayer player, ChallengeSavedData data) {
        String dimension = player.level().dimension().identifier().toString();
        switch (goal.type()) {
            case DEFEAT_DRAGON: {
                ServerLevel end = player.level().getServer().getLevel(Level.END);
                EnderDragonFight fight = end == null ? null : end.getDragonFight();
                return fight != null && fight.hasPreviouslyKilledDragon();
            }
            case DEFEAT_WITHER:
                return player.getStats().getValue(Stats.ENTITY_KILLED.get(net.minecraft.world.entity.EntityType.WITHER)) >= 1;
            case ESCAPE_NETHER:
                return !"minecraft:overworld".equals(data.getStartingDimension()) && "minecraft:overworld".equals(dimension);
            case REACH_DIMENSION:
                return goal.target().equals(dimension);
            case UNLOCK_ALL_DIMENSIONS:
                return GoalChecks.allDimensionsUnlocked(Variables.PROGRESS_CACHE);
            case COMPLETE_ALL_REQUIREMENTS:
                return GoalChecks.allRequirementsDone(Variables.PROGRESS_CACHE);
            case OBTAIN_ITEM: {
                Identifier id = Identifier.tryParse(goal.target());
                if (id == null) return false;
                if (BuiltInRegistries.ITEM.containsKey(id)) return countPlayerItems(player, BuiltInRegistries.ITEM.getValue(id)) >= goal.amount();
                if (BuiltInRegistries.BLOCK.containsKey(id)) return countPlayerItems(player, BuiltInRegistries.BLOCK.getValue(id).asItem()) >= goal.amount();
                return false;
            }
            case KILL_MOB: {
                Identifier id = Identifier.tryParse(goal.target());
                if (id == null || !BuiltInRegistries.ENTITY_TYPE.containsKey(id)) return false;
                return player.getStats().getValue(Stats.ENTITY_KILLED.get(BuiltInRegistries.ENTITY_TYPE.getValue(id))) >= goal.amount();
            }
            case VISIT_BIOME: {
                Identifier id = Identifier.tryParse(goal.target());
                return id != null && player.level().getBiome(player.blockPosition()).is(ResourceKey.create(Registries.BIOME, id));
            }
            case FIND_STRUCTURE: {
                Identifier id = Identifier.tryParse(goal.target());
                return id != null && player.level().getLevel().structureManager().getStructureWithPieceAt(
                        player.blockPosition(), holder -> holder.is(ResourceKey.create(Registries.STRUCTURE, id))).isValid();
            }
            case SURVIVE_DAYS:
                return player.getStats().getValue(Stats.CUSTOM.get(Stats.TIME_SINCE_DEATH)) >= goal.amount() * 24000L;
            default:
                return false;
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
    public static void onEntityKilled(net.minecraft.world.entity.LivingEntity entity, net.minecraft.world.damagesource.DamageSource source) {
        // If the entity wasn't killed by a player, ignore it
        if (entity.level().isClientSide() || !(source.getEntity() instanceof ServerPlayer player)) {
            return;
        }

        Identifier killedEntityId = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
        String killedEntityString = killedEntityId.toString();
        boolean didUnlockSomething = false;
        List<String[]> completed = new ArrayList<>();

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
                    int currentKills = player.getStats().getValue(Stats.ENTITY_KILLED.get(entity.getType()));

                    // We add +1 because the Vanilla stat increments slightly AFTER the death event completes
                    if (currentKills + 1 >= targetAmount) {
                        requirements.put(reqString, true);

                        ChallengeSavedData data = ChallengeSavedData.get(player.level().getLevel());
                        data.markRequirementComplete(dimensionId, reqString);

                        didUnlockSomething = true;
                        completed.add(new String[]{dimensionId, reqString});
                    }
                }
            }
        }

        if (didUnlockSomething) {
            ChallengeSavedData data = ChallengeSavedData.get(player.level().getLevel());
            rebuildCache(data);
            for (String[] done : completed) ChallengeMessages.sendCompleted(player, done[0], done[1]);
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