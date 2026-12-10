package com.awesomeshot5051.singlebiome.Utilities.data;

import com.mojang.serialization.*;
import com.mojang.serialization.codecs.*;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.world.level.saveddata.*;

import java.util.*;

public class ChallengeSavedData extends SavedData {

    public static final Codec<DimensionChallenge> CHALLENGE_CODEC =
            RecordCodecBuilder.create(instance -> instance.group(
                    Codec.STRING.fieldOf("dimensionId").forGetter(DimensionChallenge::dimensionId),
                    Codec.STRING.listOf().fieldOf("requirements").forGetter(DimensionChallenge::requirements)
            ).apply(instance, DimensionChallenge::new));

    public static final Codec<ChallengeSavedData> CODEC =
            RecordCodecBuilder.create(instance -> instance.group(
                    Codec.STRING.optionalFieldOf("SingleBiomeId", "")
                            .forGetter(ChallengeSavedData::getSingleBiomeId),
                    Codec.BOOL.optionalFieldOf("CrossDimension", false)
                            .forGetter(ChallengeSavedData::isCrossDimension),
                    Codec.STRING.optionalFieldOf("StartingDimension", "minecraft:overworld")
                            .forGetter(ChallengeSavedData::getStartingDimension),
                    CHALLENGE_CODEC.listOf()
                            .optionalFieldOf("Challenges", List.of())
                            .forGetter(ChallengeSavedData::getChallenges),
                    Codec.unboundedMap(Codec.STRING, Codec.STRING.listOf())
                            .optionalFieldOf("CompletedRequirements", Map.of())
                            .forGetter(ChallengeSavedData::getCompletedRequirements),
                    Codec.BOOL.optionalFieldOf("PendingEndPortalRestore", false)
                            .forGetter(ChallengeSavedData::isPendingEndPortalRestore),
                    Codec.BOOL.optionalFieldOf("EndPortalSuppressed", false)
                            .forGetter(ChallengeSavedData::isEndPortalSuppressed),
                    Codec.BOOL.optionalFieldOf("overworldWasUnlocked", false)
                            .forGetter(ChallengeSavedData::wasDimensionUnlocked),
                    Codec.BOOL.optionalFieldOf("EndSpikesPlaced", false)
                            .forGetter(ChallengeSavedData::areEndSpikesPlaced),
                    Codec.STRING.listOf().optionalFieldOf("Goals", List.of())
                            .forGetter(d -> ChallengeGoal.encodeAll(d.getGoals())),
                    Codec.STRING.listOf().optionalFieldOf("CompletedGoals", List.of())
                            .forGetter(d -> List.copyOf(d.getCompletedGoals())),
                    Codec.BOOL.optionalFieldOf("SummaryShown", false)
                            .forGetter(ChallengeSavedData::isSummaryShown)
            ).apply(instance, ChallengeSavedData::new));

    public static final SavedDataType<ChallengeSavedData> TYPE =
            new SavedDataType<>(
                    Identifier.fromNamespaceAndPath("singlebiomechallenge", "challenge_data"),
                    ChallengeSavedData::new,
                    CODEC,
                    null
            );
    private boolean dimensionUnlocked;
    private String singleBiomeId;
    private String startingDimension;
    private boolean crossDimension;

    private final List<DimensionChallenge> challenges = new ArrayList<>();
    private final Map<String, List<String>> completedRequirements = new HashMap<>();

    private boolean pendingEndPortalRestore;
    private boolean endPortalSuppressed;
    private boolean endSpikesPlaced;

    public ChallengeSavedData() {
        this.singleBiomeId = "";
        this.crossDimension = false;
        this.startingDimension = "minecraft:overworld";
        this.pendingEndPortalRestore = false;
        this.endPortalSuppressed = false;
        this.dimensionUnlocked = false;
    }

    public ChallengeSavedData(
            String singleBiomeId,
            boolean crossDimension,
            String startingDimension,
            List<DimensionChallenge> challenges,
            Map<String, List<String>> completedRequirements,
            boolean pendingEndPortalRestore,
            boolean endPortalSuppressed,
            boolean dimensionUnlocked,
            boolean endSpikesPlaced,
            List<String> goals,
            List<String> completedGoals,
            boolean summaryShown
    ) {
        this.summaryShown = summaryShown;
        this.singleBiomeId = singleBiomeId;
        this.crossDimension = crossDimension;
        this.startingDimension = startingDimension;

        this.challenges.addAll(challenges);

        completedRequirements.forEach((dimension, reqs) ->
                this.completedRequirements.put(dimension, new ArrayList<>(reqs))
        );

        this.pendingEndPortalRestore = pendingEndPortalRestore;
        this.endPortalSuppressed = endPortalSuppressed;
        this.dimensionUnlocked = dimensionUnlocked;
        this.endSpikesPlaced = endSpikesPlaced;
        this.goals.addAll(ChallengeGoal.decodeAll(goals));
        this.completedGoals.addAll(completedGoals);
    }

    private boolean summaryShown;

    /** Whether the challenge summary card has already been shown for this world. */
    public boolean isSummaryShown() {
        return summaryShown;
    }

    public void setSummaryShown(boolean shown) {
        if (this.summaryShown != shown) {
            this.summaryShown = shown;
            setDirty();
        }
    }

    private final List<ChallengeGoal> goals = new ArrayList<>();
    private final Set<String> completedGoals = new LinkedHashSet<>();

    public List<ChallengeGoal> getGoals() {
        return goals;
    }

    public void setGoals(List<ChallengeGoal> newGoals) {
        this.goals.clear();
        this.goals.addAll(newGoals);
        this.completedGoals.retainAll(ChallengeGoal.encodeAll(newGoals));
        setDirty();
    }

    /** Encoded goals that are done. */
    public Set<String> getCompletedGoals() {
        return completedGoals;
    }

    public boolean markGoalComplete(String encodedGoal) {
        if (completedGoals.add(encodedGoal)) {
            setDirty();
            return true;
        }
        return false;
    }

    public boolean areEndSpikesPlaced() {
        return endSpikesPlaced;
    }

    public void setEndSpikesPlaced(boolean placed) {
        if (this.endSpikesPlaced != placed) {
            this.endSpikesPlaced = placed;
            setDirty();
        }
    }

    public String getSingleBiomeId() {
        return singleBiomeId;
    }

    public void setSingleBiomeId(String id) {
        if (!this.singleBiomeId.equals(id)) {
            this.singleBiomeId = id;
            setDirty();
        }
    }

    public String getStartingDimension() {
        return startingDimension;
    }

    public void setStartingDimension(String dim) {
        if (!this.startingDimension.equals(dim)) {
            this.startingDimension = dim;
            setDirty();
        }
    }

    public boolean isCrossDimension() {
        return crossDimension;
    }

    public void setCrossDimension(boolean cross) {
        if (this.crossDimension != cross) {
            this.crossDimension = cross;
            setDirty();
        }
    }

    public List<DimensionChallenge> getChallenges() {
        return challenges;
    }

    public void setChallenges(List<DimensionChallenge> newChallenges) {
        this.challenges.clear();
        this.challenges.addAll(newChallenges);
        setDirty();
    }

    public Map<String, List<String>> getCompletedRequirements() {
        return completedRequirements;
    }

    public void markRequirementComplete(String dimensionId, String requirement) {
        List<String> reqs = completedRequirements
                .computeIfAbsent(dimensionId, k -> new ArrayList<>());

        if (!reqs.contains(requirement)) {
            reqs.add(requirement);
            setDirty();
        }
    }

    public void resetRequirement(String dimensionId, String requirement) {
        List<String> reqs = completedRequirements.get(dimensionId);
        if (reqs != null && reqs.remove(requirement)) {
            setDirty();
        }
    }

    public boolean isPendingEndPortalRestore() {
        return pendingEndPortalRestore;
    }

    public boolean wasDimensionUnlocked() {
        return dimensionUnlocked;
    }

    public void setDimensionUnlocked(boolean value) {
        if (this.dimensionUnlocked != value) {
            this.dimensionUnlocked = value;
            setDirty();
        }
    }

    public void setPendingEndPortalRestore(boolean pending) {
        if (this.pendingEndPortalRestore != pending) {
            this.pendingEndPortalRestore = pending;
            setDirty();
        }
    }

    public boolean isEndPortalSuppressed() {
        return endPortalSuppressed;
    }

    public void setEndPortalSuppressed(boolean suppressed) {
        if (this.endPortalSuppressed != suppressed) {
            this.endPortalSuppressed = suppressed;
            setDirty();
        }
    }

    public static ChallengeSavedData get(ServerLevel level) {
        return level.getServer()
                .overworld()
                .getDataStorage()
                .computeIfAbsent(TYPE);
    }
}