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
                              List<DimensionChallenge> challenges, List<ChallengeGoal> goals, WorldSettings world) {

    /**
     * Optional vanilla world settings stored with a preset (the seed, game mode and so on).
     *
     * @param seed the seed as typed on the Create World screen ("" for a random one)
     * @param gameMode SURVIVAL, HARDCORE or CREATIVE
     * @param difficulty PEACEFUL, EASY, NORMAL or HARD
     */
    public record WorldSettings(String seed, String gameMode, String difficulty, boolean allowCommands,
                                boolean generateStructures, boolean bonusChest) {
    }

    /** A preset without world settings. */
    public ChallengePreset(String biome, boolean crossDimension, String startingDimension,
                           List<DimensionChallenge> challenges, List<ChallengeGoal> goals) {
        this(biome, crossDimension, startingDimension, challenges, goals, null);
    }

    public ChallengePreset withWorld(WorldSettings settings) {
        return new ChallengePreset(biome, crossDimension, startingDimension, challenges, goals, settings);
    }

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

        if (world != null) {
            JsonObject settings = new JsonObject();
            settings.addProperty("seed", world.seed());
            settings.addProperty("gameMode", world.gameMode());
            settings.addProperty("difficulty", world.difficulty());
            settings.addProperty("allowCommands", world.allowCommands());
            settings.addProperty("generateStructures", world.generateStructures());
            settings.addProperty("bonusChest", world.bonusChest());
            root.add("worldSettings", settings);
        }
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

        WorldSettings world = null;
        if (root.has("worldSettings") && root.get("worldSettings").isJsonObject()) {
            JsonObject w = root.getAsJsonObject("worldSettings");
            world = new WorldSettings(string(w, "seed", ""), string(w, "gameMode", "SURVIVAL"), string(w, "difficulty", "NORMAL"),
                    bool(w, "allowCommands", false), bool(w, "generateStructures", true), bool(w, "bonusChest", false));
        }

        return new ChallengePreset(
                string(root, "singleBiome", ""),
                root.has("applyBiomeToAllDimensions") && root.get("applyBiomeToAllDimensions").getAsBoolean(),
                string(root, "spawnDimension", "minecraft:overworld"),
                challenges, goals, world);
    }

    private static boolean bool(JsonObject root, String key, boolean fallback) {
        return root.has(key) && root.get(key).isJsonPrimitive() ? root.get(key).getAsBoolean() : fallback;
    }

    private static String string(JsonObject root, String key, String fallback) {
        return root.has(key) && root.get(key).isJsonPrimitive() ? root.get(key).getAsString() : fallback;
    }
}
