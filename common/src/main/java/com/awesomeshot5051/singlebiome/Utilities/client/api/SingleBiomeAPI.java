package com.awesomeshot5051.singlebiome.Utilities.client.api;

import com.awesomeshot5051.singlebiome.Utilities.data.*;

import java.util.*;

public final class SingleBiomeAPI {


    // Variables to temporarily hold data between the UI screen and World Generation
    public static String pendingLockedDimension = "";
    public static final List<String> pendingRequirements = new ArrayList<>();
    public static String pendingBiome = "";
    public static String pendingStructure = "";
    public static String pendingStartingDimension = "minecraft:overworld";
    public static final List<DimensionChallenge> pendingChallenges = new ArrayList<>();
    public static boolean pendingCrossDimension = false;
    public static final List<ChallengeGoal> pendingGoals = new ArrayList<>();
    /** Set by "Re-Create": the settings were copied from another world, so the virtual pack must be written once Create World opens. */
    public static boolean pendingPackRefresh = false;

    public static void clearPending() {
        pendingBiome = "";
        pendingStructure = "";
        pendingLockedDimension = "";
        pendingRequirements.clear();
        pendingChallenges.clear();
        pendingGoals.clear();
        pendingCrossDimension = false;
    }


    public static String detectNamespace(String id) {
        if (id == null || !id.contains(":")) return "minecraft";
        return id.substring(0, id.indexOf(":"));
    }


}