package com.awesomeshot5051.singlebiome;

import com.awesomeshot5051.singlebiome.Utilities.data.*;
import com.awesomeshot5051.singlebiome.Utilities.preset.*;
import com.awesomeshot5051.singlebiome.Utilities.randomizer.*;
import com.awesomeshot5051.singlebiome.Utilities.server.Structures.*;
import com.google.gson.*;
import net.minecraft.*;
import net.minecraft.data.registries.*;
import net.minecraft.resources.*;
import net.minecraft.server.*;
import net.minecraft.server.packs.*;
import net.minecraft.server.packs.repository.*;
import net.minecraft.server.packs.resources.*;
import org.junit.jupiter.api.*;

import java.io.*;
import java.nio.file.*;
import net.minecraft.network.chat.*;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Runs the randomizer's data analysis against the real vanilla data (registries, recipes, loot tables), so the rules
 * ("netherite needs the Nether", "a locked End never asks for a shulker") are checked without launching the game.
 */
class RandomizerVanillaDataTest {

    static GameFacts facts;
    static Reach overworld;
    static Reach overworldAndNether;
    static final Set<StructureRules.Kind> OW = EnumSet.of(StructureRules.Kind.OVERWORLD);
    static final Set<StructureRules.Kind> OW_NETHER = EnumSet.of(StructureRules.Kind.OVERWORLD, StructureRules.Kind.NETHER);
    static final Set<StructureRules.Kind> NONE = EnumSet.noneOf(StructureRules.Kind.class);

    @BeforeAll
    static void load() throws Exception {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        ResourceManager resources = vanillaResources();
        facts = FactsBuilder.build(VanillaRegistries.createWorldLookup(), resources);

        // Biome tags are not bound outside a running game, so read the dimension tags from the data pack itself.
        Set<String> nether = tagValues(resources, "is_nether");
        Set<String> end = tagValues(resources, "is_end");
        for (String biome : new ArrayList<>(facts.biomeKinds.keySet())) {
            facts.biomeKinds.put(biome, nether.contains(biome) ? StructureRules.Kind.NETHER
                    : end.contains(biome) ? StructureRules.Kind.END : StructureRules.Kind.OVERWORLD);
        }
        for (String structure : new ArrayList<>(facts.structureKinds.keySet())) {
            Set<String> biomes = structureBiomes(resources, structure);
            boolean isNether = !biomes.isEmpty() && nether.containsAll(biomes);
            boolean isEnd = !biomes.isEmpty() && end.containsAll(biomes);
            facts.structureKinds.put(structure, isNether ? StructureRules.Kind.NETHER : isEnd ? StructureRules.Kind.END : StructureRules.Kind.OVERWORLD);
        }

        overworld = Obtainability.compute(facts, OW, NONE, null);
        overworldAndNether = Obtainability.compute(facts, OW_NETHER, NONE, null);
    }

    /** The data of the vanilla game jar on the test classpath, opened like a data pack. */
    static ResourceManager vanillaResources() throws Exception {
        Path jar = Path.of(Bootstrap.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        FileSystem fs = FileSystems.newFileSystem(jar);
        PackLocationInfo info = new PackLocationInfo("vanilla_test", Component.literal("vanilla"), PackSource.BUILT_IN, Optional.empty());
        return new MultiPackResourceManager(PackType.SERVER_DATA, List.of(new PathPackResources(info, fs.getPath("/"))));
    }

    private static JsonObject json(ResourceManager resources, String path) throws IOException {
        var resource = resources.getResource(Identifier.withDefaultNamespace(path));
        if (resource.isEmpty()) return new JsonObject();
        try (Reader reader = resource.get().openAsReader()) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    /** All ids in a tag (tags/&lt;dir&gt;/&lt;name&gt;.json), following nested #tag references. */
    private static Set<String> expand(ResourceManager resources, String dir, String name) throws IOException {
        Set<String> out = new HashSet<>();
        JsonObject tag = json(resources, "tags/" + dir + "/" + name + ".json");
        if (!tag.has("values")) return out;
        for (JsonElement value : tag.getAsJsonArray("values")) {
            String s = value.isJsonObject() ? value.getAsJsonObject().get("id").getAsString() : value.getAsString();
            if (s.startsWith("#")) out.addAll(expand(resources, dir, s.substring(s.indexOf(':') + 1)));
            else out.add(s);
        }
        return out;
    }

    private static Set<String> tagValues(ResourceManager resources, String name) throws IOException {
        return expand(resources, "worldgen/biome", name);
    }

    private static Set<String> structureBiomes(ResourceManager resources, String structure) throws IOException {
        JsonObject definition = json(resources, "worldgen/structure/" + structure.substring(structure.indexOf(':') + 1) + ".json");
        if (!definition.has("biomes") || !definition.get("biomes").isJsonPrimitive()) return Set.of();
        String ref = definition.get("biomes").getAsString();
        if (!ref.startsWith("#")) return Set.of(ref);
        return expand(resources, "worldgen/biome", ref.substring(ref.indexOf(':') + 1));
    }

    @Test
    void readsRealData() {
        assertTrue(facts.recipes.containsKey("minecraft:netherite_ingot"), "recipes were not read");
        assertTrue(facts.loot.size() > 500, "loot tables were not read");
        assertTrue(facts.mobHealth.get("minecraft:ender_dragon") >= Obtainability.BOSS_HEALTH);
        assertTrue(facts.biomeKinds.containsValue(StructureRules.Kind.NETHER), "no Nether biomes found");
        assertTrue(facts.structureKinds.containsValue(StructureRules.Kind.NETHER), "no Nether structures found");
    }

    @Test
    void netherGatedThingsNeedTheNether() {
        assertFalse(overworld.items().contains("minecraft:netherite_ingot"), "netherite ingot reachable");
        assertTrue(overworldAndNether.items().contains("minecraft:netherite_ingot"));
        assertFalse(overworld.mobs().contains("minecraft:blaze"), "blaze via " + facts.biomeMobs.entrySet().stream().filter(e -> e.getValue().contains("minecraft:blaze")).map(e -> e.getKey() + ":" + facts.biomeKinds.get(e.getKey())).toList() + " " + facts.structureMobs.entrySet().stream().filter(e -> e.getValue().contains("minecraft:blaze")).map(e -> e.getKey() + ":" + facts.structureKinds.get(e.getKey())).toList());
        assertTrue(overworldAndNether.mobs().contains("minecraft:blaze"));
        assertFalse(overworld.biomes().contains("minecraft:nether_wastes"), "nether biome in overworld");
        assertTrue(overworldAndNether.biomes().contains("minecraft:nether_wastes"));
    }

    @Test
    void overworldBasicsAreReachable() {
        assertTrue(overworld.items().contains("minecraft:iron_pickaxe"));
        assertTrue(overworld.items().contains("minecraft:oak_planks"));
        assertTrue(overworld.mobs().contains("minecraft:zombie"));
        assertTrue(overworld.biomes().contains("minecraft:plains"));
    }

    @Test
    void bossesAreNeverRequired() {
        Reach everything = Obtainability.compute(facts, EnumSet.allOf(StructureRules.Kind.class), NONE, null);
        assertFalse(everything.mobs().contains("minecraft:ender_dragon"));
        assertFalse(everything.mobs().contains("minecraft:wither"));
    }

    @Test
    void lockedEndNeverRequiresEndOnlyMobs() {
        assertFalse(overworldAndNether.mobs().contains("minecraft:shulker"), "a shulker only spawns in the End");
        assertFalse(overworldAndNether.structures().stream().anyMatch(s -> facts.structureKinds.get(s) == StructureRules.Kind.END));
    }

    @Test
    void difficultyTiersAreDerivedFromData() {
        assertEquals(Tier.TOUGH, Obtainability.itemTier(facts, "minecraft:netherite_ingot", overworld));
        assertEquals(Tier.IMPOSSIBLE, Obtainability.itemTier(facts, "minecraft:trident", overworld));
        assertEquals(Tier.IMPOSSIBLE, Obtainability.itemTier(facts, "minecraft:elytra", overworld));
        assertEquals(Tier.NORMAL, Obtainability.itemTier(facts, "minecraft:oak_planks", overworld));
        assertEquals(Tier.NORMAL, Obtainability.itemTier(facts, "minecraft:rotten_flesh", overworld));
        assertEquals(Tier.NORMAL, Obtainability.mobTier(facts, "minecraft:zombie"));
        assertEquals(Tier.IMPOSSIBLE, Obtainability.mobTier(facts, "minecraft:ender_dragon"));
    }

    @Test
    void randomPlansRespectLocks() {
        List<ChallengePlanner.DimensionInfo> dims = List.of(
                new ChallengePlanner.DimensionInfo("minecraft:overworld", StructureRules.Kind.OVERWORLD),
                new ChallengePlanner.DimensionInfo("minecraft:the_nether", StructureRules.Kind.NETHER),
                new ChallengePlanner.DimensionInfo("minecraft:the_end", StructureRules.Kind.END));
        List<String> biomes = new ArrayList<>(facts.biomeKinds.keySet());

        for (long seed = 0; seed < 150; seed++) {
            Random random = new Random(seed);
            ChallengePlanner.Plan plan = ChallengePlanner.randomizeAll(facts, dims, biomes, random);
            for (DimensionChallenge challenge : plan.challenges()) {
                assertNotEquals(plan.startingDimension(), challenge.dimensionId(), "locked the spawn dimension (seed " + seed + ")");
                assertFalse(challenge.requirements().isEmpty());
                for (String requirement : challenge.requirements()) {
                    String id = requirement.contains("#") ? requirement.substring(0, requirement.indexOf('#')) : requirement;
                    // No requirement may live in the dimension it unlocks (or in anything locked at the same time).
                    if (facts.mobHealth.containsKey(id)) {
                        assertTrue(facts.mobHealth.get(id) < Obtainability.BOSS_HEALTH, id + " is a boss (seed " + seed + ")");
                    }
                    if (challenge.dimensionId().equals("minecraft:the_nether")) {
                        assertNotEquals("minecraft:blaze", id, "Nether asked for a Nether-only mob (seed " + seed + ")");
                        assertNotEquals("minecraft:netherite_ingot", id);
                    }
                    if (requirement.contains("#")) {
                        int quantity = Integer.parseInt(requirement.substring(requirement.indexOf('#') + 1));
                        assertTrue(quantity >= 1 && quantity <= 64, requirement);
                    }
                }
            }
        }
    }

    private static final List<ChallengePlanner.DimensionInfo> DIMS = List.of(
            new ChallengePlanner.DimensionInfo("minecraft:overworld", StructureRules.Kind.OVERWORLD),
            new ChallengePlanner.DimensionInfo("minecraft:the_nether", StructureRules.Kind.NETHER),
            new ChallengePlanner.DimensionInfo("minecraft:the_end", StructureRules.Kind.END));

    @Test
    void aPlayerInTheEndCanOnlyLeaveThroughTheOverworld() {
        var stuck = ChallengePlanner.stuckDimensions(facts, DIMS, "minecraft:the_end", false, "",
                List.of(new DimensionChallenge("minecraft:overworld", List.of("minecraft:basalt_deltas"))));
        assertEquals(List.of("minecraft:overworld"), stuck, "visiting a Nether biome from the End is a soft lock");

        var fine = ChallengePlanner.stuckDimensions(facts, DIMS, "minecraft:the_end", false, "",
                List.of(new DimensionChallenge("minecraft:overworld", List.of("minecraft:enderman#2"))));
        assertTrue(fine.isEmpty());
    }

    @Test
    void locksThatDependOnEachOtherInACircleAreStuck() {
        var stuck = ChallengePlanner.stuckDimensions(facts, DIMS, "minecraft:overworld", false, "", List.of(
                new DimensionChallenge("minecraft:the_nether", List.of("minecraft:end_stone#1")),
                new DimensionChallenge("minecraft:the_end", List.of("minecraft:basalt_deltas"))));
        assertEquals(2, stuck.size());
    }

    @Test
    void randomizedChallengesCanAlwaysBeFinished() {
        List<String> biomes = new ArrayList<>(facts.biomeKinds.keySet());
        for (long seed = 0; seed < 400; seed++) {
            ChallengePlanner.Plan plan = ChallengePlanner.randomizeAll(facts, DIMS, biomes, new Random(seed));
            assertTrue(ChallengePlanner.stuckDimensions(facts, DIMS, plan.startingDimension(), plan.crossDimension(), plan.biome(), plan.challenges()).isEmpty(),
                    "soft lock (seed " + seed + "): start " + plan.startingDimension() + " " + plan.challenges());
        }
    }

    @Test
    void requirementsForALockedOverworldFromTheEndStayInTheEnd() {
        Reach endOnly = Obtainability.compute(facts, EnumSet.of(StructureRules.Kind.END), EnumSet.noneOf(StructureRules.Kind.class), null);
        for (long seed = 0; seed < 200; seed++) {
            for (String requirement : ChallengePlanner.requirementsFor(facts, DIMS, List.of("minecraft:overworld"), "minecraft:the_end", false, "", new Random(seed))) {
                String id = requirement.contains("#") ? requirement.substring(0, requirement.indexOf('#')) : requirement;
                boolean inEnd = endOnly.biomes().contains(id) || endOnly.structures().contains(id) || endOnly.items().contains(id)
                        || endOnly.blocks().contains(id) || endOnly.mobs().contains(id);
                assertTrue(inEnd, id + " cannot be found without leaving the End (seed " + seed + ")");
            }
        }
    }

    @Test
    void aRealGeneratedSoftLockIsCaught() {
        // Generated in game: spawn in the End with a single biome applied everywhere, and the Overworld locked behind Overworld
        // structures, items and mobs. Nothing in the End can provide those.
        ChallengePreset preset = ExportCode.decode("SBC1-H4sIAAAAAAAA_42RwUoDMRCG3yV77UVKFfZWrQextoeqFynDNJlmh2aTOMm6lNJ3N6sgXRDxEkjm_z6GPycVhRLlV5LEwav6aqISe-volkNLqlYte9KC-1ynFp0D8gY4OfQmqYnCGN3xK_oc5s4tuCU_iJKqs3RUZBF7__M88uWGBluxuKAPZC7ht5Myv0Lhg6QP4gZM6L1joRLLA3KRwl3ZL3gyoLGNEJwBK6HPDaQonSbIyBaL4j_IjkU3sA-lqPwXkvpyjgIBD9Cgt6VQSGx9dT0dzaNwKVXKHXbC-gCp7CWpuhmlbIdiGH01HdMaczWbqe15O1E2oPuuLR_j8G0vq-X67hHmyyUsHp7uV5uH9WqjztvzJ2ypKmHyAQAA");
        assertEquals("minecraft:the_end", preset.startingDimension());
        var stuck = ChallengePlanner.stuckDimensions(facts, DIMS, preset.startingDimension(), preset.crossDimension(), preset.biome(), preset.challenges());
        assertEquals(List.of("minecraft:overworld"), stuck);
    }
}
