package com.awesomeshot5051.singlebiome.Utilities.randomizer;

import com.awesomeshot5051.singlebiome.Main.*;
import com.awesomeshot5051.singlebiome.Utilities.Mixins.client.*;
import com.awesomeshot5051.singlebiome.Utilities.client.api.*;
import com.awesomeshot5051.singlebiome.Utilities.data.*;
import com.awesomeshot5051.singlebiome.Utilities.server.Dimensions.*;
import net.minecraft.client.gui.screens.worldselection.*;
import net.minecraft.server.packs.*;
import net.minecraft.server.packs.repository.*;
import net.minecraft.server.packs.resources.*;

import java.util.*;
import java.util.random.*;

/** Glue between the Create World screens and the randomizer: gathers the game facts once and answers the buttons. */
public final class RandomizerContext {

    private static GameFacts cachedFacts;
    private static CreateWorldScreen cachedFor;
    private static List<String> cachedPacks = List.of();

    private RandomizerContext() {
    }

    public static RandomGenerator newRandom() {
        return new SplittableRandomSource();
    }

    public static GameFacts facts(CreateWorldScreen screen) {
        var settings = screen.getUiState().getSettings();
        List<String> packs = List.copyOf(settings.dataConfiguration().dataPacks().getEnabled());
        if (cachedFacts != null && cachedFor == screen && cachedPacks.equals(packs)) return cachedFacts;

        List<PackResources> opened = List.of();
        try {
            CreateWorldScreenInvoker invoker = (CreateWorldScreenInvoker) screen;
            var selection = invoker.singlebiome$getDataPackSelectionSettings(settings.dataConfiguration());
            PackRepository repo = selection.getSecond();
            repo.reload();
            repo.setSelected(settings.dataConfiguration().dataPacks().getEnabled());
            opened = repo.openAllSelected();
            try (MultiPackResourceManager resources = new MultiPackResourceManager(PackType.SERVER_DATA, opened)) {
                cachedFacts = FactsBuilder.build(settings.worldgenLoadContext(), resources);
            }
        } catch (Exception e) {
            SingleBiomeChallenge.LOGGER.error("Randomizer: could not read the game data", e);
            cachedFacts = new GameFacts();
        }
        cachedFor = screen;
        cachedPacks = packs;
        return cachedFacts;
    }

    public static List<ChallengePlanner.DimensionInfo> dimensions(CreateWorldScreen screen) {
        List<ChallengePlanner.DimensionInfo> dims = new ArrayList<>();
        for (DimensionOption option : DimensionOption.getAll(screen)) {
            dims.add(new ChallengePlanner.DimensionInfo(option.id(), DimensionOption.kindOf(screen, option.id())));
        }
        return dims;
    }

    /** Dimensions already locked by other challenges (the one being edited excluded) plus the one being configured. */
    public static List<String> lockedOut(String dimensionBeingConfigured, Integer editingIndex) {
        List<String> locked = new ArrayList<>();
        for (int i = 0; i < SingleBiomeAPI.pendingChallenges.size(); i++) {
            if (editingIndex != null && editingIndex == i) continue;
            locked.add(SingleBiomeAPI.pendingChallenges.get(i).dimensionId());
        }
        if (dimensionBeingConfigured != null && !locked.contains(dimensionBeingConfigured)) locked.add(dimensionBeingConfigured);
        return locked;
    }

    /** A roller for requirements that unlock {@code dimensionId}, honouring everything else the player has set up. */
    public static RequirementRoller rollerFor(CreateWorldScreen screen, String dimensionId, Integer editingIndex, RandomGenerator random) {
        GameFacts facts = facts(screen);
        List<ChallengePlanner.DimensionInfo> dims = dimensions(screen);
        List<String> lockedOut = lockedOut(dimensionId, editingIndex);

        Set<com.awesomeshot5051.singlebiome.Utilities.server.Structures.StructureRules.Kind> allowed =
                ChallengePlanner.kindsOf(ChallengePlanner.reachableDimensions(dims, SingleBiomeAPI.pendingStartingDimension, lockedOut));
        String biome = SingleBiomeAPI.pendingBiome;
        boolean biomeSet = biome != null && !biome.isEmpty();
        var replaced = ChallengePlanner.replacedKinds(dims, SingleBiomeAPI.pendingStartingDimension, SingleBiomeAPI.pendingCrossDimension, biomeSet);
        Reach reach = Obtainability.compute(facts, allowed, replaced, biomeSet ? biome : null);
        Reach overworldOnly = Obtainability.compute(facts,
                EnumSet.of(com.awesomeshot5051.singlebiome.Utilities.server.Structures.StructureRules.Kind.OVERWORLD), replaced, biomeSet ? biome : null);
        return new RequirementRoller(facts, reach, overworldOnly, random);
    }

    /** Random requirements for a dimension (what the "Randomize requirements" button fills in). */
    public static List<String> randomRequirements(CreateWorldScreen screen, String dimensionId, Integer editingIndex, RandomGenerator random) {
        return ChallengePlanner.requirementsFor(facts(screen), dimensions(screen), lockedOut(dimensionId, editingIndex),
                SingleBiomeAPI.pendingStartingDimension, SingleBiomeAPI.pendingCrossDimension, SingleBiomeAPI.pendingBiome, random);
    }

    public static String randomLockableDimension(CreateWorldScreen screen, RandomGenerator random) {
        return ChallengePlanner.randomLockableDimension(dimensions(screen), SingleBiomeAPI.pendingStartingDimension, random);
    }

    /** Randomizes everything and writes it to the pending settings, exactly as if the player had filled it in. */
    public static void randomizeAll(CreateWorldScreen screen, List<String> biomeIds, RandomGenerator random) {
        ChallengePlanner.Plan plan = ChallengePlanner.randomizeAll(facts(screen), dimensions(screen), biomeIds, random);
        SingleBiomeAPI.pendingBiome = plan.biome();
        SingleBiomeAPI.pendingCrossDimension = plan.crossDimension();
        SingleBiomeAPI.pendingStartingDimension = plan.startingDimension();
        SingleBiomeAPI.pendingChallenges.clear();
        SingleBiomeAPI.pendingChallenges.addAll(plan.challenges());
        SingleBiomeAPI.pendingGoals.clear();
        SingleBiomeAPI.pendingGoals.addAll(plan.goals());
    }

    public static GoalPlanner.Setup currentSetup(CreateWorldScreen screen) {
        return new GoalPlanner.Setup(dimensions(screen), SingleBiomeAPI.pendingStartingDimension, SingleBiomeAPI.pendingBiome,
                SingleBiomeAPI.pendingCrossDimension, List.copyOf(SingleBiomeAPI.pendingChallenges));
    }

    public static List<ChallengeGoal.Type> validTypes(CreateWorldScreen screen) {
        List<ChallengeGoal.Type> types = GoalPlanner.validTypes(currentSetup(screen));
        return types.isEmpty() ? List.of(ChallengeGoal.Type.SURVIVE_DAYS) : types;
    }

    /** A random goal that fits the current setup and is not already set, or null. */
    public static ChallengeGoal randomGoal(CreateWorldScreen screen, RandomGenerator random) {
        return GoalPlanner.randomGoal(facts(screen), currentSetup(screen), SingleBiomeAPI.pendingGoals, random);
    }

    /** java.util.Random as a RandomGenerator, seeded from the clock. */
    private static final class SplittableRandomSource implements RandomGenerator {
        private final Random random = new Random();

        @Override
        public long nextLong() {
            return random.nextLong();
        }

        @Override
        public int nextInt(int bound) {
            return random.nextInt(bound);
        }
    }
}
