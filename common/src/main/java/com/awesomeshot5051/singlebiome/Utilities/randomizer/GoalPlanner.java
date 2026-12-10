package com.awesomeshot5051.singlebiome.Utilities.randomizer;

import com.awesomeshot5051.singlebiome.Utilities.data.*;
import com.awesomeshot5051.singlebiome.Utilities.server.Structures.*;

import java.util.*;
import java.util.random.*;

/** Picks random challenge goals that can actually be reached in the world as it is set up. */
public final class GoalPlanner {

    private static final double NO_GOAL_CHANCE = 0.5;
    private static final int MAX_RANDOM_GOALS = 2;

    private GoalPlanner() {
    }

    /** What the world looks like, so only goals that make sense are offered. */
    public record Setup(List<ChallengePlanner.DimensionInfo> dimensions, String startingDimension, String biome,
                        boolean crossDimension, List<DimensionChallenge> challenges) {
        boolean biomeSet() {
            return biome != null && !biome.isEmpty();
        }
    }

    /** The goal types that make sense for this setup (the dragon needs an End, "escape the Nether" needs to start there, ...). */
    public static List<ChallengeGoal.Type> validTypes(Setup setup) {
        List<ChallengeGoal.Type> types = new ArrayList<>();
        StructureRules.Kind startKind = setup.dimensions().stream().filter(d -> d.id().equals(setup.startingDimension()))
                .map(ChallengePlanner.DimensionInfo::kind).findFirst().orElse(StructureRules.Kind.OVERWORLD);
        boolean hasEnd = setup.dimensions().stream().anyMatch(d -> d.kind() == StructureRules.Kind.END);
        boolean hasOtherDimension = setup.dimensions().stream().anyMatch(d -> !d.id().equals(setup.startingDimension()));
        boolean hasRequirements = setup.challenges().stream().anyMatch(c -> !c.requirements().isEmpty());

        boolean hasNether = setup.dimensions().stream().anyMatch(d -> d.kind() == StructureRules.Kind.NETHER);

        for (ChallengeGoal.Type type : ChallengeGoal.Type.values()) {
            boolean ok = switch (type) {
                case DEFEAT_DRAGON -> hasEnd;
                case DEFEAT_WITHER -> hasNether;
                case ESCAPE_NETHER -> startKind == StructureRules.Kind.NETHER && setup.dimensions().stream().anyMatch(d -> d.id().equals("minecraft:overworld"));
                case REACH_DIMENSION -> hasOtherDimension;
                case UNLOCK_ALL_DIMENSIONS, COMPLETE_ALL_REQUIREMENTS -> hasRequirements;
                case VISIT_BIOME -> !setup.biomeSet();
                default -> true;
            };
            if (ok) types.add(type);
        }
        return types;
    }

    /** One random goal of a random valid type that is not already in {@code existing}; null if nothing fits. */
    public static ChallengeGoal randomGoal(GameFacts facts, Setup setup, Collection<ChallengeGoal> existing, RandomGenerator random) {
        List<ChallengeGoal.Type> types = new ArrayList<>(validTypes(setup));
        types.removeIf(t -> !t.randomizable()); // item / mob / structure / biome goals are what requirements are for
        Collections.shuffle(types, new Random(random.nextLong()));
        for (ChallengeGoal.Type type : types) {
            ChallengeGoal goal = goalOfType(facts, setup, type, random);
            if (goal != null && !redundant(existing, goal)) return goal;
        }
        return null;
    }

    /** Zero, one or two random goals (half of all worlds get none: goals are optional). */
    public static List<ChallengeGoal> randomGoals(GameFacts facts, Setup setup, RandomGenerator random) {
        List<ChallengeGoal> goals = new ArrayList<>();
        if (random.nextDouble() < NO_GOAL_CHANCE) return goals;
        int count = 1 + random.nextInt(MAX_RANDOM_GOALS);
        for (int i = 0; i < count; i++) {
            ChallengeGoal goal = randomGoal(facts, setup, goals, random);
            if (goal != null) goals.add(goal);
        }
        return goals;
    }

    /** True if the goal repeats one that is already there (same goal, or one that always finishes together with it). */
    static boolean redundant(Collection<ChallengeGoal> existing, ChallengeGoal goal) {
        for (ChallengeGoal other : existing) {
            if (other.type() == goal.type() && other.target().equals(goal.target())) return true;
            // "Unlock all dimensions" and "complete all requirements" are finished by exactly the same thing.
            boolean bothAll = EnumSet.of(ChallengeGoal.Type.UNLOCK_ALL_DIMENSIONS, ChallengeGoal.Type.COMPLETE_ALL_REQUIREMENTS).containsAll(List.of(other.type(), goal.type()));
            if (bothAll) return true;
            // Escaping the Nether is reaching the Overworld.
            boolean escape = (other.type() == ChallengeGoal.Type.ESCAPE_NETHER && goal.type() == ChallengeGoal.Type.REACH_DIMENSION && goal.target().equals("minecraft:overworld"))
                    || (goal.type() == ChallengeGoal.Type.ESCAPE_NETHER && other.type() == ChallengeGoal.Type.REACH_DIMENSION && other.target().equals("minecraft:overworld"));
            if (escape) return true;
        }
        return false;
    }

    private static ChallengeGoal goalOfType(GameFacts facts, Setup setup, ChallengeGoal.Type type, RandomGenerator random) {
        switch (type) {
            case REACH_DIMENSION: {
                List<String> others = setup.dimensions().stream().map(ChallengePlanner.DimensionInfo::id)
                        .filter(id -> !id.equals(setup.startingDimension())).toList();
                return others.isEmpty() ? null : new ChallengeGoal(type, others.get(random.nextInt(others.size())), 1);
            }
            case SURVIVE_DAYS:
                return new ChallengeGoal(type, "", 3 + random.nextInt(18));
            case OBTAIN_ITEM:
            case KILL_MOB:
            case FIND_STRUCTURE:
            case VISIT_BIOME: {
                // Everything is reachable eventually (locked dimensions can be unlocked), so use all dimensions.
                Set<StructureRules.Kind> all = ChallengePlanner.kindsOf(setup.dimensions());
                var replaced = ChallengePlanner.replacedKinds(setup.dimensions(), setup.startingDimension(), setup.crossDimension(), setup.biomeSet());
                String biome = setup.biomeSet() ? setup.biome() : null;
                Reach reach = Obtainability.compute(facts, all, replaced, biome);
                Reach overworldOnly = Obtainability.compute(facts, EnumSet.of(StructureRules.Kind.OVERWORLD), replaced, biome);
                RequirementRoller roller = new RequirementRoller(facts, reach, overworldOnly, random);
                RequirementRoller.Category category = switch (type) {
                    case OBTAIN_ITEM -> RequirementRoller.Category.ITEM;
                    case KILL_MOB -> RequirementRoller.Category.MOB;
                    case FIND_STRUCTURE -> RequirementRoller.Category.STRUCTURE;
                    default -> RequirementRoller.Category.BIOME;
                };
                String pick = roller.rollOne(category);
                if (pick == null) return null;
                int hash = pick.indexOf('#');
                String id = hash < 0 ? pick : pick.substring(0, hash);
                int amount = hash < 0 ? 1 : Integer.parseInt(pick.substring(hash + 1));
                return new ChallengeGoal(type, id, amount);
            }
            default:
                return new ChallengeGoal(type, "", 1);
        }
    }
}
