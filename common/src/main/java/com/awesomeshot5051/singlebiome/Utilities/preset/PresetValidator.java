package com.awesomeshot5051.singlebiome.Utilities.preset;

import com.awesomeshot5051.singlebiome.Utilities.data.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;

import java.util.*;
import java.util.function.*;

/** Checks an imported preset against the world being created and drops (and reports) whatever does not exist there. */
public final class PresetValidator {

    /** @param preset the usable part of the file; @param problems what was dropped or changed, for the player to read */
    public record Result(ChallengePreset preset, List<String> problems) {
    }

    private PresetValidator() {
    }

    public static Result validate(ChallengePreset preset, Predicate<String> biomeExists, Predicate<String> structureExists,
                                  Predicate<String> dimensionExists) {
        List<String> problems = new ArrayList<>();

        String biome = preset.biome();
        if (!biome.isEmpty() && !biomeExists.test(biome)) {
            problems.add("Unknown biome " + biome + ": no single biome set");
            biome = "";
        }
        boolean biomeSet = !biome.isEmpty();

        String start = preset.startingDimension();
        if (!dimensionExists.test(start)) {
            problems.add("Unknown spawn dimension " + start + ": using the Overworld");
            start = "minecraft:overworld";
        }

        List<DimensionChallenge> challenges = new ArrayList<>();
        Set<String> seenDimensions = new HashSet<>();
        for (DimensionChallenge challenge : preset.challenges()) {
            String dimension = challenge.dimensionId();
            if (!dimensionExists.test(dimension)) {
                problems.add("Unknown dimension " + dimension + ": its lock was skipped");
                continue;
            }
            if (dimension.equals(start)) {
                problems.add(dimension + " is the spawn dimension and cannot be locked: its lock was skipped");
                continue;
            }
            if (!seenDimensions.add(dimension)) {
                problems.add(dimension + " was locked twice: the second lock was skipped");
                continue;
            }
            List<String> requirements = new ArrayList<>();
            for (String requirement : challenge.requirements()) {
                String problem = checkRequirement(requirement, biomeSet, biomeExists, structureExists);
                if (problem == null) requirements.add(requirement);
                else problems.add(dimension + ": " + problem);
            }
            if (requirements.isEmpty()) {
                problems.add(dimension + " has no valid requirements left: its lock was skipped");
            } else {
                challenges.add(new DimensionChallenge(dimension, requirements));
            }
        }

        List<ChallengeGoal> goals = new ArrayList<>();
        for (ChallengeGoal goal : preset.goals()) {
            String problem = checkGoal(goal, biomeExists, structureExists, dimensionExists);
            if (problem == null) goals.add(goal);
            else problems.add("Goal skipped: " + problem);
        }

        ChallengePreset.WorldSettings world = preset.world();
        if (world != null && (!oneOf(world.gameMode(), "SURVIVAL", "HARDCORE", "CREATIVE") || !oneOf(world.difficulty(), "PEACEFUL", "EASY", "NORMAL", "HARD"))) {
            problems.add("The world settings have an unknown game mode or difficulty: they were not imported");
            world = null;
        }
        return new Result(new ChallengePreset(biome, preset.crossDimension(), start, challenges, goals, world), problems);
    }

    private static boolean oneOf(String value, String... allowed) {
        return Arrays.asList(allowed).contains(value);
    }

    /** Null if the requirement is usable, otherwise why not. */
    static String checkRequirement(String requirement, boolean biomeSet, Predicate<String> biomeExists, Predicate<String> structureExists) {
        int hash = requirement.indexOf('#');
        if (hash >= 0) {
            String id = requirement.substring(0, hash);
            try {
                if (Integer.parseInt(requirement.substring(hash + 1)) < 1) return "bad amount in " + requirement;
            } catch (NumberFormatException e) {
                return "bad amount in " + requirement;
            }
            return itemBlockOrMob(id) ? null : "unknown item, block or mob " + id;
        }
        if (biomeExists.test(requirement)) {
            return biomeSet ? "biome " + requirement + " ignored because a single biome is set" : null;
        }
        if (structureExists.test(requirement)) return null;
        return "unknown biome or structure " + requirement;
    }

    static String checkGoal(ChallengeGoal goal, Predicate<String> biomeExists, Predicate<String> structureExists, Predicate<String> dimensionExists) {
        String target = goal.target();
        return switch (goal.type()) {
            case REACH_DIMENSION -> dimensionExists.test(target) ? null : "unknown dimension " + target;
            case OBTAIN_ITEM -> itemOrBlock(target) ? null : "unknown item " + target;
            case KILL_MOB -> mob(target) ? null : "unknown mob " + target;
            case FIND_STRUCTURE -> structureExists.test(target) ? null : "unknown structure " + target;
            case VISIT_BIOME -> biomeExists.test(target) ? null : "unknown biome " + target;
            default -> null;
        };
    }

    private static Identifier id(String text) {
        return Identifier.tryParse(text);
    }

    private static boolean itemOrBlock(String text) {
        Identifier id = id(text);
        return id != null && (BuiltInRegistries.ITEM.containsKey(id) || BuiltInRegistries.BLOCK.containsKey(id));
    }

    private static boolean mob(String text) {
        Identifier id = id(text);
        return id != null && BuiltInRegistries.ENTITY_TYPE.containsKey(id);
    }

    private static boolean itemBlockOrMob(String text) {
        return itemOrBlock(text) || mob(text);
    }
}
