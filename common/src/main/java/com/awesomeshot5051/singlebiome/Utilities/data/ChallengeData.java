package com.awesomeshot5051.singlebiome.Utilities.data;

import java.util.ArrayList;
import java.util.List;

public class ChallengeData {
    private static String lockedDimension = "";
    private static List<String> requirements = new ArrayList<>();

    public static void set(String dim, List<String> reqs) {
        lockedDimension = dim;
        requirements.clear();
        requirements.addAll(reqs);
    }

    public static String getLockedDimension() {
        return lockedDimension;
    }

    public static List<String> getRequirements() {
        return requirements;
    }

    public static boolean isLocked(String dim) {
        return !lockedDimension.isEmpty() && lockedDimension.equals(dim);
    }

    public static boolean hasRequirement(String req) {
        return requirements.contains(req);
    }

    public static void clear() {
        lockedDimension = "";
        requirements.clear();
    }
}