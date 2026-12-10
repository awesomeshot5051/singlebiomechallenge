package com.awesomeshot5051.singlebiome.Utilities.data;

import java.util.*;

import static com.awesomeshot5051.singlebiome.Utilities.strings.PrettifyString.*;

/**
 * An optional goal for the whole challenge ("Defeat the Dragon"). A world can have several; the challenge is won when all are done.
 *
 * @param target the item, mob, biome, structure or dimension id for the types that need one, otherwise ""
 * @param amount how many (items, kills, days) for the types that need it, otherwise 1
 */
public record ChallengeGoal(Type type, String target, int amount) {

    public enum Type {
        DEFEAT_DRAGON("Defeat the Ender Dragon", false, false, true),
        DEFEAT_WITHER("Defeat the Wither", false, false, true),
        ESCAPE_NETHER("Escape the Nether (enter the Overworld)", false, false, true),
        REACH_DIMENSION("Reach a Dimension", true, false, true),
        UNLOCK_ALL_DIMENSIONS("Unlock All Dimensions", false, false, true),
        COMPLETE_ALL_REQUIREMENTS("Complete All Requirements", false, false, true),
        SURVIVE_DAYS("Survive for Days", false, true, true),
        // These ask for the same kind of thing as a requirement ("get 4 glass"), so the randomizer never picks them as a goal.
        OBTAIN_ITEM("Obtain an Item", true, true, false),
        KILL_MOB("Kill a Mob", true, true, false),
        FIND_STRUCTURE("Find a Structure", true, false, false),
        VISIT_BIOME("Visit a Biome", true, false, false);

        private final String label;
        private final boolean needsTarget;
        private final boolean needsAmount;
        private final boolean randomizable;

        Type(String label, boolean needsTarget, boolean needsAmount, boolean randomizable) {
            this.label = label;
            this.needsTarget = needsTarget;
            this.needsAmount = needsAmount;
            this.randomizable = randomizable;
        }

        public String label() {
            return label;
        }

        public boolean needsTarget() {
            return needsTarget;
        }

        public boolean needsAmount() {
            return needsAmount;
        }

        /** Whether the randomizer may pick this type (the others duplicate what requirements already do). */
        public boolean randomizable() {
            return randomizable;
        }
    }

    public ChallengeGoal {
        if (target == null) target = "";
        if (amount < 1) amount = 1;
    }

    /** The goal as one string, used for saving and as a key: {@code OBTAIN_ITEM|minecraft:diamond|10}. */
    public String encode() {
        return type.name() + "|" + target + "|" + amount;
    }

    /** The goal from {@link #encode()}, or null if the text is not a goal. */
    public static ChallengeGoal decode(String text) {
        if (text == null) return null;
        String[] parts = text.split("\\|", -1);
        if (parts.length != 3) return null;
        try {
            Type type = Type.valueOf(parts[0]);
            int amount = Integer.parseInt(parts[2]);
            return new ChallengeGoal(type, parts[1], amount);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** A readable sentence: "Obtain 10 x Diamond". */
    public String describe() {
        return switch (type) {
            case DEFEAT_DRAGON, DEFEAT_WITHER, ESCAPE_NETHER, UNLOCK_ALL_DIMENSIONS, COMPLETE_ALL_REQUIREMENTS -> type.label();
            case REACH_DIMENSION -> "Reach " + prettifyName(target);
            case OBTAIN_ITEM -> "Obtain " + amount + " x " + prettifyName(target);
            case KILL_MOB -> "Kill " + amount + " x " + prettifyName(target);
            case FIND_STRUCTURE -> "Find a " + prettifyName(target);
            case VISIT_BIOME -> "Visit " + prettifyName(target);
            case SURVIVE_DAYS -> "Survive " + amount + (amount == 1 ? " day" : " days");
        };
    }

    public static List<String> encodeAll(Collection<ChallengeGoal> goals) {
        List<String> out = new ArrayList<>();
        for (ChallengeGoal goal : goals) out.add(goal.encode());
        return out;
    }

    public static List<ChallengeGoal> decodeAll(Collection<String> encoded) {
        List<ChallengeGoal> out = new ArrayList<>();
        for (String text : encoded) {
            ChallengeGoal goal = decode(text);
            if (goal != null) out.add(goal);
        }
        return out;
    }
}
