package com.awesomeshot5051.singlebiome.Utilities.randomizer;

import com.awesomeshot5051.singlebiome.Utilities.data.*;
import com.awesomeshot5051.singlebiome.Utilities.server.Structures.*;

import java.util.*;
import java.util.random.*;

/** Builds whole randomized challenges: the target biome, the dimensions to lock and what unlocks each. */
public final class ChallengePlanner {

    public record DimensionInfo(String id, StructureRules.Kind kind) {
    }

    public record Plan(String biome, boolean crossDimension, String startingDimension, List<DimensionChallenge> challenges, List<ChallengeGoal> goals) {
    }

    private static final double NO_BIOME_CHANCE = 0.25;
    private static final double LOCK_CHANCE = 0.5;

    private ChallengePlanner() {
    }

    /** The dimension kinds whose biomes are replaced by the single biome. */
    public static Set<StructureRules.Kind> replacedKinds(List<DimensionInfo> dims, String startingDimension, boolean cross, boolean biomeSet) {
        Set<StructureRules.Kind> replaced = EnumSet.noneOf(StructureRules.Kind.class);
        if (!biomeSet) return replaced;
        for (DimensionInfo dim : dims) {
            if (cross || dim.id().equals(startingDimension)) replaced.add(dim.kind());
        }
        return replaced;
    }

    /** The Overworld is the hub of travel: the Nether, the End and portal-linked dimensions are reached through it. */
    public static final String HUB = "minecraft:overworld";

    /**
     * The dimensions a player who spawns in {@code start} can be in while {@code locked} dimensions are still locked.
     * A player in the Nether or the End can only leave through the Overworld, so while the Overworld is locked they are
     * stuck where they started (the End's exit portal leads to the Overworld, never to the Nether).
     */
    public static List<DimensionInfo> reachableDimensions(List<DimensionInfo> dims, String start, Collection<String> locked) {
        boolean hasHub = dims.stream().anyMatch(d -> d.id().equals(HUB));
        List<DimensionInfo> reachable = new ArrayList<>();
        boolean canLeaveStart = !hasHub || start.equals(HUB) || !locked.contains(HUB);
        for (DimensionInfo dim : dims) {
            if (dim.id().equals(start)) {
                reachable.add(dim);
            } else if (canLeaveStart && !locked.contains(dim.id())) {
                reachable.add(dim);
            }
        }
        return reachable;
    }

    /**
     * The locked dimensions that can never be unlocked: their requirements need something that only exists in dimensions the
     * player cannot get to without unlocking something that is itself stuck. Empty means the challenge can be finished.
     */
    public static List<String> stuckDimensions(GameFacts facts, List<DimensionInfo> dims, String start, boolean cross, String biome,
                                               List<DimensionChallenge> challenges) {
        boolean biomeSet = biome != null && !biome.isEmpty();
        var replaced = replacedKinds(dims, start, cross, biomeSet);
        Map<String, List<String>> remaining = new LinkedHashMap<>();
        for (DimensionChallenge challenge : challenges) remaining.put(challenge.dimensionId(), challenge.requirements());

        boolean progress = true;
        while (progress && !remaining.isEmpty()) {
            progress = false;
            for (String dimension : new ArrayList<>(remaining.keySet())) {
                Set<StructureRules.Kind> allowed = kindsOf(reachableDimensions(dims, start, remaining.keySet()));
                Reach reach = Obtainability.compute(facts, allowed, replaced, biomeSet ? biome : null);
                if (remaining.get(dimension).stream().allMatch(r -> isReachable(reach, r))) {
                    remaining.remove(dimension);
                    progress = true;
                }
            }
        }
        return new ArrayList<>(remaining.keySet());
    }

    private static boolean isReachable(Reach reach, String requirement) {
        int hash = requirement.indexOf('#');
        if (hash < 0) return reach.biomes().contains(requirement) || reach.structures().contains(requirement);
        String id = requirement.substring(0, hash);
        return reach.items().contains(id) || reach.blocks().contains(id) || reach.mobs().contains(id);
    }

    public static Set<StructureRules.Kind> kindsOf(Collection<DimensionInfo> dims) {
        Set<StructureRules.Kind> kinds = EnumSet.noneOf(StructureRules.Kind.class);
        for (DimensionInfo dim : dims) kinds.add(dim.kind());
        return kinds;
    }

    /**
     * Random requirements for unlocking a dimension, using only what is reachable without the dimensions in
     * {@code lockedOut}. {@code biome} is the single biome ("" or null if none).
     */
    public static List<String> requirementsFor(GameFacts facts, List<DimensionInfo> dims, Collection<String> lockedOut,
                                               String startingDimension, boolean cross, String biome, RandomGenerator random) {
        Set<StructureRules.Kind> allowed = kindsOf(reachableDimensions(dims, startingDimension, lockedOut));
        boolean biomeSet = biome != null && !biome.isEmpty();
        Set<StructureRules.Kind> replaced = replacedKinds(dims, startingDimension, cross, biomeSet);

        Reach reach = Obtainability.compute(facts, allowed, replaced, biomeSet ? biome : null);
        Reach overworldOnly = Obtainability.compute(facts, EnumSet.of(StructureRules.Kind.OVERWORLD), replaced, biomeSet ? biome : null);
        return new RequirementRoller(facts, reach, overworldOnly, random).rollSet(!biomeSet);
    }

    /** A random dimension to lock: never the one the player starts in. Null if there is none. */
    public static String randomLockableDimension(List<DimensionInfo> dims, String startingDimension, RandomGenerator random) {
        List<String> candidates = dims.stream().map(DimensionInfo::id).filter(id -> !id.equals(startingDimension)).toList();
        return candidates.isEmpty() ? null : candidates.get(random.nextInt(candidates.size()));
    }

    /** Randomizes everything: target biome, cross-dimension toggle, spawn dimension, which dimensions are locked and how. */
    public static Plan randomizeAll(GameFacts facts, List<DimensionInfo> dims, List<String> biomeIds, RandomGenerator random) {
        String biome = (biomeIds.isEmpty() || random.nextDouble() < NO_BIOME_CHANCE) ? "" : biomeIds.get(random.nextInt(biomeIds.size()));
        boolean cross = random.nextBoolean();
        String start = dims.get(random.nextInt(dims.size())).id();

        List<String> lockedOrder = new ArrayList<>();
        for (DimensionInfo dim : dims) {
            if (!dim.id().equals(start) && random.nextDouble() < LOCK_CHANCE) lockedOrder.add(dim.id());
        }
        Collections.shuffle(lockedOrder, new Random(random.nextLong()));

        // Dimensions are unlocked in this order: a dimension may rely on the ones unlocked before it, never after.
        List<DimensionChallenge> challenges = new ArrayList<>();
        List<String> stillLocked = new ArrayList<>(lockedOrder);
        for (String dimensionId : lockedOrder) {
            List<String> requirements = requirementsFor(facts, dims, stillLocked, start, cross, biome, random);
            stillLocked.remove(dimensionId);
            if (!requirements.isEmpty()) challenges.add(new DimensionChallenge(dimensionId, requirements));
        }

        // Safety net: never hand out a challenge that can not be finished.
        List<String> stuck = stuckDimensions(facts, dims, start, cross, biome, challenges);
        while (!stuck.isEmpty()) {
            final List<String> toDrop = stuck;
            challenges.removeIf(c -> toDrop.contains(c.dimensionId()));
            stuck = stuckDimensions(facts, dims, start, cross, biome, challenges);
        }
        List<ChallengeGoal> goals = GoalPlanner.randomGoals(facts,
                new GoalPlanner.Setup(dims, start, biome, cross, challenges), random);
        return new Plan(biome, cross, start, challenges, goals);
    }
}
