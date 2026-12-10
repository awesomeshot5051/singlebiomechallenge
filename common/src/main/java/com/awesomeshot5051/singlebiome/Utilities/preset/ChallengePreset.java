package com.awesomeshot5051.singlebiome.Utilities.preset;

import com.awesomeshot5051.singlebiome.Utilities.data.*;
import com.google.gson.*;

import java.util.*;

/**
 * Everything that is set up for a Single Biome Challenge world, as a shareable file: the target biome, the
 * cross-dimension toggle, the spawn dimension, the locked dimensions with their requirements and the goals.
 * The world seed and vanilla world options are deliberately not part of it.
 */
public record ChallengePreset(String biome, boolean crossDimension, String startingDimension,
                              List<DimensionChallenge> challenges, List<ChallengeGoal> goals) {

    public static final int VERSION = 1;

    public ChallengePreset {
        biome = biome == null ? "" : biome;
        startingDimension = startingDimension == null || startingDimension.isEmpty() ? "minecraft:overworld" : startingDimension;
        challenges = List.copyOf(challenges);
        goals = List.copyOf(goals);
    }

    public static ChallengePreset fromSavedData(ChallengeSavedData data) {
        return new ChallengePreset(data.getSingleBiomeId(), data.isCrossDimension(), data.getStartingDimension(),
                List.copyOf(data.getChallenges()), List.copyOf(data.getGoals()));
    }

    public JsonObject toJson() {
        JsonObject root = new JsonObject();
        root.addProperty("presetVersion", VERSION);
        root.addProperty("singleBiome", biome);
        root.addProperty("applyBiomeToAllDimensions", crossDimension);
        root.addProperty("spawnDimension", startingDimension);

        JsonArray locked = new JsonArray();
        for (DimensionChallenge challenge : challenges) {
            JsonObject entry = new JsonObject();
            entry.addProperty("dimension", challenge.dimensionId());
            JsonArray requirements = new JsonArray();
            challenge.requirements().forEach(requirements::add);
            entry.add("requirements", requirements);
            locked.add(entry);
        }
        root.add("lockedDimensions", locked);

        JsonArray goalArray = new JsonArray();
        for (ChallengeGoal goal : goals) {
            JsonObject entry = new JsonObject();
            entry.addProperty("type", goal.type().name());
            if (!goal.target().isEmpty()) entry.addProperty("target", goal.target());
            if (goal.type().needsAmount()) entry.addProperty("amount", goal.amount());
            goalArray.add(entry);
        }
        root.add("goals", goalArray);
        return root;
    }

    public String toJsonString() {
        return new GsonBuilder().setPrettyPrinting().create().toJson(toJson());
    }

    /** Parses a preset; missing fields get defaults and unknown goal types are dropped. Throws if the text is not a JSON object. */
    public static ChallengePreset fromJson(String text) {
        JsonElement parsed = JsonParser.parseString(text);
        if (!parsed.isJsonObject()) throw new JsonParseException("A preset must be a JSON object");
        JsonObject root = parsed.getAsJsonObject();

        List<DimensionChallenge> challenges = new ArrayList<>();
        if (root.has("lockedDimensions") && root.get("lockedDimensions").isJsonArray()) {
            for (JsonElement element : root.getAsJsonArray("lockedDimensions")) {
                if (!element.isJsonObject()) continue;
                JsonObject entry = element.getAsJsonObject();
                if (!entry.has("dimension")) continue;
                List<String> requirements = new ArrayList<>();
                if (entry.has("requirements") && entry.get("requirements").isJsonArray()) {
                    for (JsonElement requirement : entry.getAsJsonArray("requirements")) {
                        if (requirement.isJsonPrimitive()) requirements.add(requirement.getAsString());
                    }
                }
                challenges.add(new DimensionChallenge(entry.get("dimension").getAsString(), requirements));
            }
        }

        List<ChallengeGoal> goals = new ArrayList<>();
        if (root.has("goals") && root.get("goals").isJsonArray()) {
            for (JsonElement element : root.getAsJsonArray("goals")) {
                if (!element.isJsonObject()) continue;
                JsonObject entry = element.getAsJsonObject();
                try {
                    ChallengeGoal.Type type = ChallengeGoal.Type.valueOf(entry.get("type").getAsString());
                    String target = entry.has("target") ? entry.get("target").getAsString() : "";
                    int amount = entry.has("amount") ? entry.get("amount").getAsInt() : 1;
                    goals.add(new ChallengeGoal(type, target, amount));
                } catch (RuntimeException ignored) {
                    // unknown or malformed goal: skipped
                }
            }
        }

        return new ChallengePreset(
                string(root, "singleBiome", ""),
                root.has("applyBiomeToAllDimensions") && root.get("applyBiomeToAllDimensions").getAsBoolean(),
                string(root, "spawnDimension", "minecraft:overworld"),
                challenges, goals);
    }

    private static String string(JsonObject root, String key, String fallback) {
        return root.has(key) && root.get(key).isJsonPrimitive() ? root.get(key).getAsString() : fallback;
    }
}
