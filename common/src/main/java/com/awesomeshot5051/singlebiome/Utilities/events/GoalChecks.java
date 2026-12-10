package com.awesomeshot5051.singlebiome.Utilities.events;

import java.util.*;

/** The goal conditions that depend only on the requirement progress, kept free of game objects so they can be tested. */
public final class GoalChecks {

    private GoalChecks() {
    }

    /** Every locked dimension has all its requirements done (false when nothing is locked, there is nothing to unlock). */
    public static boolean allDimensionsUnlocked(Map<String, Map<String, Boolean>> progress) {
        if (progress.isEmpty()) return false;
        for (Map<String, Boolean> requirements : progress.values()) {
            for (boolean done : requirements.values()) {
                if (!done) return false;
            }
        }
        return true;
    }

    /** Every requirement of every dimension is done. */
    public static boolean allRequirementsDone(Map<String, Map<String, Boolean>> progress) {
        return allDimensionsUnlocked(progress);
    }

    public static boolean allGoalsDone(Map<String, Boolean> goals) {
        if (goals.isEmpty()) return false;
        for (boolean done : goals.values()) {
            if (!done) return false;
        }
        return true;
    }
}
