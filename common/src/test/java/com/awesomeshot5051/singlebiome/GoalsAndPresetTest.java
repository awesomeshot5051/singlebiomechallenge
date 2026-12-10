package com.awesomeshot5051.singlebiome;

import com.awesomeshot5051.singlebiome.Utilities.data.*;
import com.awesomeshot5051.singlebiome.Utilities.events.*;
import com.awesomeshot5051.singlebiome.Utilities.preset.*;
import com.awesomeshot5051.singlebiome.Utilities.randomizer.*;
import com.awesomeshot5051.singlebiome.Utilities.server.Structures.*;
import net.minecraft.*;
import net.minecraft.data.registries.*;
import net.minecraft.nbt.*;
import net.minecraft.server.*;
import org.junit.jupiter.api.*;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class GoalsAndPresetTest {

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static ChallengePreset sample() {
        return new ChallengePreset("minecraft:plains", true, "minecraft:the_nether",
                List.of(new DimensionChallenge("minecraft:overworld", List.of("minecraft:oak_log#12", "minecraft:zombie#3", "minecraft:plains", "minecraft:village_plains"))),
                List.of(new ChallengeGoal(ChallengeGoal.Type.DEFEAT_DRAGON, "", 1),
                        new ChallengeGoal(ChallengeGoal.Type.OBTAIN_ITEM, "minecraft:diamond", 10),
                        new ChallengeGoal(ChallengeGoal.Type.SURVIVE_DAYS, "", 7)));
    }

    @Test
    void goalsSurviveEncodeAndDecode() {
        for (ChallengeGoal goal : sample().goals()) assertEquals(goal, ChallengeGoal.decode(goal.encode()));
        assertNull(ChallengeGoal.decode("nonsense"));
        assertNull(ChallengeGoal.decode("NOT_A_TYPE||1"));
        assertEquals("Obtain 10 x Diamond", sample().goals().get(1).describe());
    }

    @Test
    void presetRoundTripsThroughJson() {
        ChallengePreset preset = sample();
        assertEquals(preset, ChallengePreset.fromJson(preset.toJsonString()));
    }

    @Test
    void presetKeepsEverythingThatIsSetInTheSavedData() {
        ChallengeSavedData data = new ChallengeSavedData("minecraft:plains", true, "minecraft:the_nether",
                sample().challenges(), Map.of(), false, false, false, false, ChallengeGoal.encodeAll(sample().goals()), List.of(), false);
        assertEquals(sample(), ChallengePreset.fromSavedData(data));
    }

    @Test
    void savedDataKeepsGoalsAndTheirProgress() {
        ChallengeSavedData data = new ChallengeSavedData("", false, "minecraft:overworld", List.of(), Map.of(), false, false, false, false,
                ChallengeGoal.encodeAll(sample().goals()), List.of(sample().goals().getFirst().encode()), true);
        var tag = ChallengeSavedData.CODEC.encodeStart(NbtOps.INSTANCE, data).result().orElseThrow();
        ChallengeSavedData read = ChallengeSavedData.CODEC.parse(NbtOps.INSTANCE, tag).result().orElseThrow();
        assertEquals(sample().goals(), read.getGoals());
        assertEquals(Set.of(sample().goals().getFirst().encode()), read.getCompletedGoals());
        assertTrue(read.isSummaryShown());
    }

    @Test
    void importDropsWhatDoesNotExistAndSaysSo() {
        ChallengePreset preset = new ChallengePreset("minecraft:gone", false, "minecraft:overworld",
                List.of(new DimensionChallenge("minecraft:the_nether", List.of("minecraft:oak_log#2", "minecraft:not_an_item#4", "minecraft:plains")),
                        new DimensionChallenge("minecraft:made_up", List.of("minecraft:oak_log#1"))),
                List.of(new ChallengeGoal(ChallengeGoal.Type.OBTAIN_ITEM, "minecraft:missing", 1),
                        new ChallengeGoal(ChallengeGoal.Type.DEFEAT_DRAGON, "", 1)));
        var result = PresetValidator.validate(preset, id -> id.equals("minecraft:plains"), id -> false,
                id -> id.equals("minecraft:overworld") || id.equals("minecraft:the_nether"));

        assertEquals("", result.preset().biome());
        assertEquals(1, result.preset().challenges().size());
        assertEquals(List.of("minecraft:oak_log#2", "minecraft:plains"), result.preset().challenges().getFirst().requirements());
        assertEquals(1, result.preset().goals().size());
        assertFalse(result.problems().isEmpty());
    }

    @Test
    void importWillNotLockTheSpawnDimensionOrKeepBiomesWhenASingleBiomeIsSet() {
        ChallengePreset preset = new ChallengePreset("minecraft:plains", false, "minecraft:overworld",
                List.of(new DimensionChallenge("minecraft:overworld", List.of("minecraft:oak_log#1")),
                        new DimensionChallenge("minecraft:the_nether", List.of("minecraft:plains"))),
                List.of());
        var result = PresetValidator.validate(preset, id -> id.equals("minecraft:plains"), id -> false, id -> true);
        assertTrue(result.preset().challenges().isEmpty(), "spawn dimension locked or biome requirement kept");
    }

    @Test
    void goalsThatNeedPartsOfTheWorldAreOnlyOfferedWhenTheyExist() {
        var overworld = new ChallengePlanner.DimensionInfo("minecraft:overworld", StructureRules.Kind.OVERWORLD);
        var nether = new ChallengePlanner.DimensionInfo("minecraft:the_nether", StructureRules.Kind.NETHER);
        var end = new ChallengePlanner.DimensionInfo("minecraft:the_end", StructureRules.Kind.END);

        var noEnd = GoalPlanner.validTypes(new GoalPlanner.Setup(List.of(overworld, nether), "minecraft:overworld", "", false, List.of()));
        assertFalse(noEnd.contains(ChallengeGoal.Type.DEFEAT_DRAGON));
        assertFalse(noEnd.contains(ChallengeGoal.Type.ESCAPE_NETHER));
        assertFalse(noEnd.contains(ChallengeGoal.Type.UNLOCK_ALL_DIMENSIONS), "nothing is locked");

        var netherStart = GoalPlanner.validTypes(new GoalPlanner.Setup(List.of(overworld, nether, end), "minecraft:the_nether", "", false,
                List.of(new DimensionChallenge("minecraft:overworld", List.of("minecraft:oak_log#1")))));
        assertTrue(netherStart.contains(ChallengeGoal.Type.DEFEAT_DRAGON));
        assertTrue(netherStart.contains(ChallengeGoal.Type.ESCAPE_NETHER));
        assertTrue(netherStart.contains(ChallengeGoal.Type.UNLOCK_ALL_DIMENSIONS));

        var singleBiome = GoalPlanner.validTypes(new GoalPlanner.Setup(List.of(overworld), "minecraft:overworld", "minecraft:plains", false, List.of()));
        assertFalse(singleBiome.contains(ChallengeGoal.Type.VISIT_BIOME), "only one biome exists");
    }

    @Test
    void goalConditionsOnProgress() {
        assertFalse(GoalChecks.allDimensionsUnlocked(Map.of()));
        assertFalse(GoalChecks.allDimensionsUnlocked(Map.of("minecraft:the_nether", Map.of("a", true, "b", false))));
        assertTrue(GoalChecks.allDimensionsUnlocked(Map.of("minecraft:the_nether", Map.of("a", true), "minecraft:the_end", Map.of("b", true))));
        assertFalse(GoalChecks.allGoalsDone(Map.of()));
        assertTrue(GoalChecks.allGoalsDone(Map.of("x", true, "y", true)));
        assertFalse(GoalChecks.allGoalsDone(Map.of("x", true, "y", false)));
    }

    @Test
    void randomGoalsAreAlwaysValidForTheSetup() throws Exception {
        GameFacts facts = FactsBuilder.build(VanillaRegistries.createWorldLookup(), RandomizerVanillaDataTest.vanillaResources());
        var dims = List.of(new ChallengePlanner.DimensionInfo("minecraft:overworld", StructureRules.Kind.OVERWORLD),
                new ChallengePlanner.DimensionInfo("minecraft:the_nether", StructureRules.Kind.NETHER));
        var setup = new GoalPlanner.Setup(dims, "minecraft:overworld", "", false, List.of());
        for (long seed = 0; seed < 200; seed++) {
            for (ChallengeGoal goal : GoalPlanner.randomGoals(facts, setup, new Random(seed))) {
                assertNotEquals(ChallengeGoal.Type.DEFEAT_DRAGON, goal.type(), "no End in this world (seed " + seed + ")");
                assertTrue(goal.type().randomizable(), "the randomizer picked a requirement-like goal: " + goal + " (seed " + seed + ")");
                assertTrue(GoalPlanner.validTypes(setup).contains(goal.type()), goal.type() + " (seed " + seed + ")");
                if (goal.type() == ChallengeGoal.Type.REACH_DIMENSION) assertEquals("minecraft:the_nether", goal.target());
            }
        }
    }

    @Test
    void randomGoalsDoNotRepeatEachOther() throws Exception {
        GameFacts facts = FactsBuilder.build(VanillaRegistries.createWorldLookup(), RandomizerVanillaDataTest.vanillaResources());
        var dims = List.of(new ChallengePlanner.DimensionInfo("minecraft:overworld", StructureRules.Kind.OVERWORLD),
                new ChallengePlanner.DimensionInfo("minecraft:the_nether", StructureRules.Kind.NETHER),
                new ChallengePlanner.DimensionInfo("minecraft:the_end", StructureRules.Kind.END));
        var setup = new GoalPlanner.Setup(dims, "minecraft:the_nether", "", false,
                List.of(new DimensionChallenge("minecraft:overworld", List.of("minecraft:oak_log#1"))));
        for (long seed = 0; seed < 300; seed++) {
            List<ChallengeGoal> goals = GoalPlanner.randomGoals(facts, setup, new Random(seed));
            boolean unlockAll = goals.stream().anyMatch(g -> g.type() == ChallengeGoal.Type.UNLOCK_ALL_DIMENSIONS);
            boolean completeAll = goals.stream().anyMatch(g -> g.type() == ChallengeGoal.Type.COMPLETE_ALL_REQUIREMENTS);
            assertFalse(unlockAll && completeAll, "both 'all' goals (seed " + seed + ")");
            assertEquals(goals.size(), new HashSet<>(goals).size());
        }
        assertTrue(GoalPlanner.validTypes(setup).contains(ChallengeGoal.Type.DEFEAT_WITHER));
    }

    @Test
    void summaryCardListsEverythingThatIsSet() {
        String text = ChallengeSummary.toText(new ChallengePreset("minecraft:frozen_ocean", false, "minecraft:the_nether",
                List.of(new DimensionChallenge("minecraft:overworld", List.of("minecraft:iron_ingot#64", "minecraft:zombie#10", "minecraft:igloo")),
                        new DimensionChallenge("minecraft:the_end", List.of("minecraft:oak_log#2"))),
                List.of(new ChallengeGoal(ChallengeGoal.Type.UNLOCK_ALL_DIMENSIONS, "", 1))));
        for (String expected : List.of("SINGLE BIOME CHALLENGE", "Frozen Ocean", "The Nether", "Overworld", "The End", "64 x Iron Ingot",
                "Kill 10 x Zombie", "Visit Igloo", "To unlock Overworld:", "Unlock All Dimensions")) {
            assertTrue(text.contains(expected), "missing '" + expected + "' in:\n" + text);
        }
    }

    @Test
    void exportCodeRoundTripsAndStaysShort() {
        ChallengePreset preset = sample().withWorld(new ChallengePreset.WorldSettings("12345", "HARDCORE", "HARD", true, false, true));
        String code = ExportCode.encode(preset);
        assertTrue(code.startsWith(ExportCode.PREFIX));
        assertTrue(code.length() < 1500, "code is " + code.length() + " characters");
        assertEquals(preset, ExportCode.decode(code));
        assertEquals(preset, ExportCode.decode("  " + code.substring(0, 20) + "\n" + code.substring(20) + " "), "spaces and line breaks from pasting are ignored");
    }

    @Test
    void badExportCodesAreRejectedWithAMessage() {
        assertThrows(IllegalArgumentException.class, () -> ExportCode.decode("hello"));
        assertThrows(IllegalArgumentException.class, () -> ExportCode.decode("SBC1-not base64 !!"));
        assertThrows(IllegalArgumentException.class, () -> ExportCode.decode(ExportCode.encode(sample()).substring(0, 30)));
    }

    @Test
    void worldSettingsAreOptionalAndChecked() {
        assertNull(ChallengePreset.fromJson(sample().toJsonString()).world(), "settings must not appear unless they were exported");
        var good = sample().withWorld(new ChallengePreset.WorldSettings("7", "CREATIVE", "EASY", false, true, false));
        assertEquals(good, ChallengePreset.fromJson(good.toJsonString()));

        var bad = sample().withWorld(new ChallengePreset.WorldSettings("7", "NOT_A_MODE", "EASY", false, true, false));
        var result = PresetValidator.validate(bad, id -> true, id -> true, id -> true);
        assertNull(result.preset().world());
        assertFalse(result.problems().isEmpty());
    }
}
