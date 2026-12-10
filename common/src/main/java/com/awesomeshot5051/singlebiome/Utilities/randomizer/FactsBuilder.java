package com.awesomeshot5051.singlebiome.Utilities.randomizer;

import com.awesomeshot5051.singlebiome.Main.*;
import com.awesomeshot5051.singlebiome.Utilities.server.Structures.*;
import com.google.gson.*;
import com.mojang.serialization.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.server.packs.resources.*;
import net.minecraft.tags.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.biome.*;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.placement.*;
import net.minecraft.world.level.levelgen.structure.*;

import java.io.*;
import java.util.*;

/**
 * Reads {@link GameFacts} from the game: worldgen registries (biomes, features, structures, noise settings), the static
 * registries (items, blocks, entities) and the recipes, loot tables and tags found in the data packs.
 * <p>
 * Everything is discovered by scanning data, never by naming vanilla content, so modded content is included.
 */
public final class FactsBuilder {

    private final HolderLookup.Provider registries;
    private final ResourceManager resources;
    private final GameFacts facts = new GameFacts();
    private final Map<Identifier, Set<String>> tagCache = new HashMap<>();
    private final Map<Identifier, JsonObject> tagJson = new HashMap<>();

    private FactsBuilder(HolderLookup.Provider registries, ResourceManager resources) {
        this.registries = registries;
        this.resources = resources;
    }

    public static GameFacts build(HolderLookup.Provider registries, ResourceManager resources) {
        FactsBuilder builder = new FactsBuilder(registries, resources);
        builder.run();
        return builder.facts;
    }

    private void run() {
        step("registries", this::readStaticRegistries);
        step("biomes", this::readBiomes);
        step("structures", this::readStructures);
        step("terrain", this::readTerrain);
        step("tags", this::readTags);
        step("recipes", this::readRecipes);
        step("loot", this::readLoot);
    }

    private void step(String name, Runnable action) {
        try {
            action.run();
        } catch (Exception e) {
            SingleBiomeChallenge.LOGGER.warn("Randomizer: could not read {} data, results will be less precise", name, e);
        }
    }

    // ── Static registries ─────────────────────────────────────────────────

    private void readStaticRegistries() {
        for (Item item : BuiltInRegistries.ITEM) {
            String id = BuiltInRegistries.ITEM.getKey(item).toString();
            if (item == Items.AIR) continue;
            int rarity = 0;
            try {
                rarity = item.getDefaultInstance().getRarity().ordinal();
            } catch (RuntimeException ignored) {
                // Item components are data driven and may not be bound yet: treat as common.
            }
            facts.itemRarity.put(id, rarity);
        }
        for (Block block : BuiltInRegistries.BLOCK) {
            Item item = block.asItem();
            if (item == Items.AIR) continue;
            facts.blockItem.put(BuiltInRegistries.BLOCK.getKey(block).toString(), BuiltInRegistries.ITEM.getKey(item).toString());
        }
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            if (!DefaultAttributes.hasSupplier(type)) continue;
            @SuppressWarnings("unchecked")
            AttributeSupplier supplier = DefaultAttributes.getSupplier((EntityType<? extends LivingEntity>) type);
            if (!supplier.hasAttribute(Attributes.MAX_HEALTH)) continue;
            String id = BuiltInRegistries.ENTITY_TYPE.getKey(type).toString();
            facts.mobHealth.put(id, supplier.getBaseValue(Attributes.MAX_HEALTH));
        }
    }

    // ── Worldgen registries ───────────────────────────────────────────────

    private RegistryOps<JsonElement> ops() {
        return RegistryOps.create(JsonOps.INSTANCE, registries);
    }

    private <T> Set<String> encodedStrings(Codec<T> codec, T value) {
        Set<String> strings = new HashSet<>();
        codec.encodeStart(ops(), value).result().ifPresent(json -> collectStrings(json, strings));
        return strings;
    }

    private static void collectStrings(JsonElement element, Set<String> out) {
        if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()) {
            out.add(element.getAsString());
        } else if (element.isJsonArray()) {
            for (JsonElement child : element.getAsJsonArray()) collectStrings(child, out);
        } else if (element.isJsonObject()) {
            for (var entry : element.getAsJsonObject().entrySet()) collectStrings(entry.getValue(), out);
        }
    }

    private void readBiomes() {
        Map<Holder<PlacedFeature>, Set<String>> blocksOfFeature = new IdentityHashMap<>();
        var lookup = registries.lookupOrThrow(Registries.BIOME);
        lookup.listElements().forEach(ref -> {
            String id = ref.key().identifier().toString();
            StructureRules.Kind kind = StructureRules.Kind.OVERWORLD;
            try {
                kind = StructureRules.homeOf(ref);
            } catch (RuntimeException ignored) {
                // tags not bound (only happens outside a running game)
            }
            facts.biomeKinds.put(id, kind);

            Set<String> mobs = new HashSet<>();
            for (String s : encodedStrings(Biome.DIRECT_CODEC, ref.value())) {
                if (facts.mobHealth.containsKey(s)) mobs.add(s);
            }
            facts.biomeMobs.put(id, mobs);

            Set<String> blocks = new HashSet<>();
            for (HolderSet<PlacedFeature> step : ref.value().getGenerationSettings().features()) {
                for (Holder<PlacedFeature> placed : step) {
                    blocks.addAll(blocksOfFeature.computeIfAbsent(placed, this::blocksOf));
                }
            }
            facts.biomeBlocks.put(id, blocks);
        });
    }

    private Set<String> blocksOf(Holder<PlacedFeature> placed) {
        Set<String> blocks = new HashSet<>();
        for (String s : encodedStrings(PlacedFeature.DIRECT_CODEC, placed.value())) {
            if (isBlockId(s)) blocks.add(s);
        }
        return blocks;
    }

    private static boolean isBlockId(String s) {
        Identifier id = Identifier.tryParse(s);
        return id != null && BuiltInRegistries.BLOCK.containsKey(id);
    }

    private void readStructures() {
        registries.lookupOrThrow(Registries.STRUCTURE).listElements().forEach(ref -> {
            String id = ref.key().identifier().toString();
            StructureRules.Kind kind = StructureRules.Kind.OVERWORLD;
            try {
                kind = StructureRules.homeOf(ref.value().biomes());
            } catch (RuntimeException ignored) {
                // tags not bound (only happens outside a running game)
            }
            facts.structureKinds.put(id, kind);
            // Only the spawn overrides add mobs; a structure's other strings are not spawns.
            Set<String> overrides = new HashSet<>();
            for (var override : ref.value().spawnOverrides().values()) {
                for (String s : encodedStrings(StructureSpawnOverride.CODEC, override)) {
                    if (facts.mobHealth.containsKey(s)) overrides.add(s);
                }
            }
            facts.structureMobs.put(id, overrides.isEmpty() ? Set.of() : overrides);
        });
    }

    private void readTerrain() {
        registries.lookupOrThrow(Registries.NOISE_SETTINGS).listElements().forEach(ref -> {
            StructureRules.Kind kind = ref.is(NoiseGeneratorSettings.NETHER) ? StructureRules.Kind.NETHER
                    : ref.is(NoiseGeneratorSettings.END) ? StructureRules.Kind.END
                    : StructureRules.Kind.OVERWORLD;
            Set<String> blocks = facts.baseBlocks.computeIfAbsent(kind, k -> new HashSet<>());
            blocks.add(BuiltInRegistries.BLOCK.getKey(ref.value().defaultFluid().getBlock()).toString());
            // 26.4 has no default block any more: the terrain is whatever the material rule places.
            ref.value().materialRule().unwrapKey().ifPresent(key -> blocksInMaterialRule(key.identifier(), blocks, 0));
        });
    }

    private void blocksInMaterialRule(Identifier ruleId, Set<String> blocks, int depth) {
        if (depth > 8) return;
        var resource = resources.getResource(Identifier.fromNamespaceAndPath(ruleId.getNamespace(), "worldgen/material_rule/" + ruleId.getPath() + ".json"));
        if (resource.isEmpty()) return;
        JsonObject json = readJson(resource.get());
        if (json == null) return;
        Set<String> strings = new HashSet<>();
        collectStrings(json, strings);
        for (String s : strings) {
            if (isBlockId(s)) {
                blocks.add(s);
            } else {
                Identifier nested = Identifier.tryParse(s);
                if (nested != null && !nested.equals(ruleId)) blocksInMaterialRule(nested, blocks, depth + 1);
            }
        }
    }

    // ── Data packs ────────────────────────────────────────────────────────

    private void readTags() {
        var found = resources.listResources("tags/item", id -> id.getPath().endsWith(".json"));
        for (var entry : found.entrySet()) {
            JsonObject json = readJson(entry.getValue());
            if (json == null) continue;
            String path = entry.getKey().getPath();
            String name = path.substring("tags/item/".length(), path.length() - ".json".length());
            Identifier tagId = Identifier.fromNamespaceAndPath(entry.getKey().getNamespace(), name);
            // Several packs can contribute to one tag: merge their value lists.
            JsonObject existing = tagJson.get(tagId);
            if (existing == null) {
                tagJson.put(tagId, json);
            } else if (json.has("values") && existing.has("values")) {
                existing.getAsJsonArray("values").addAll(json.getAsJsonArray("values"));
            }
        }
    }

    private Set<String> itemsInTag(Identifier tagId, Set<Identifier> visiting) {
        Set<String> cached = tagCache.get(tagId);
        if (cached != null) return cached;
        Set<String> items = new HashSet<>();
        JsonObject json = tagJson.get(tagId);
        if (json != null && visiting.add(tagId)) {
            for (JsonElement value : json.getAsJsonArray("values")) {
                String s = value.isJsonObject() ? value.getAsJsonObject().get("id").getAsString() : value.getAsString();
                if (s.startsWith("#")) {
                    Identifier nested = Identifier.tryParse(s.substring(1));
                    if (nested != null) items.addAll(itemsInTag(nested, visiting));
                } else {
                    items.add(s);
                }
            }
            visiting.remove(tagId);
        }
        tagCache.put(tagId, items);
        return items;
    }

    private JsonObject readJson(Resource resource) {
        try (Reader reader = resource.openAsReader()) {
            JsonElement element = JsonParser.parseReader(reader);
            return element.isJsonObject() ? element.getAsJsonObject() : null;
        } catch (Exception e) {
            return null;
        }
    }

    private static final List<String> INGREDIENT_KEYS = List.of("ingredients", "ingredient", "base", "addition", "template", "input", "material");

    private void readRecipes() {
        var found = resources.listResources("recipe", id -> id.getPath().endsWith(".json"));
        for (var entry : found.entrySet()) {
            JsonObject json = readJson(entry.getValue());
            if (json == null) continue;

            String result = resultOf(json.get("result"));
            if (result == null || !facts.itemRarity.containsKey(result)) continue;

            List<Set<String>> slots = new ArrayList<>();
            for (String key : INGREDIENT_KEYS) {
                if (!json.has(key)) continue;
                JsonElement value = json.get(key);
                if (key.equals("ingredients") && value.isJsonArray()) {
                    for (JsonElement ingredient : value.getAsJsonArray()) addSlot(slots, ingredient);
                } else {
                    addSlot(slots, value);
                }
            }
            if (json.has("key") && json.get("key").isJsonObject()) {
                for (var keyed : json.getAsJsonObject("key").entrySet()) addSlot(slots, keyed.getValue());
            }
            if (slots.isEmpty()) continue;
            facts.recipes.computeIfAbsent(result, r -> new ArrayList<>()).add(slots);
        }
    }

    private static String resultOf(JsonElement result) {
        if (result == null) return null;
        if (result.isJsonPrimitive()) return result.getAsString();
        if (result.isJsonObject() && result.getAsJsonObject().has("id")) return result.getAsJsonObject().get("id").getAsString();
        return null;
    }

    private void addSlot(List<Set<String>> slots, JsonElement ingredient) {
        Set<String> alternatives = new HashSet<>();
        collectIngredient(ingredient, alternatives);
        if (!alternatives.isEmpty()) slots.add(alternatives);
    }

    private void collectIngredient(JsonElement element, Set<String> out) {
        if (element.isJsonArray()) {
            for (JsonElement child : element.getAsJsonArray()) collectIngredient(child, out);
        } else if (element.isJsonPrimitive()) {
            String s = element.getAsString();
            if (s.startsWith("#")) {
                Identifier tag = Identifier.tryParse(s.substring(1));
                if (tag != null) out.addAll(itemsInTag(tag, new HashSet<>()));
            } else {
                out.add(s);
            }
        } else if (element.isJsonObject()) {
            JsonObject object = element.getAsJsonObject();
            if (object.has("item")) collectIngredient(object.get("item"), out);
            if (object.has("tag")) collectIngredient(new JsonPrimitive("#" + object.get("tag").getAsString()), out);
        }
    }

    private void readLoot() {
        var found = resources.listResources("loot_table", id -> id.getPath().endsWith(".json"));
        Map<String, GameFacts.LootSource> byTable = new LinkedHashMap<>();
        Map<String, List<String>> references = new HashMap<>();
        for (var entry : found.entrySet()) {
            JsonObject json = readJson(entry.getValue());
            if (json == null) continue;
            String path = entry.getKey().getPath();
            path = path.substring("loot_table/".length(), path.length() - ".json".length());
            int slash = path.indexOf('/');
            String type = slash < 0 ? "other" : path.substring(0, slash);
            String rest = slash < 0 ? path : path.substring(slash + 1);
            String owner = "blocks".equals(type) || "entities".equals(type) ? entry.getKey().getNamespace() + ":" + rest : rest;

            Map<String, Double> items = new HashMap<>();
            List<String> refs = new ArrayList<>();
            if (json.has("pools")) {
                for (JsonElement pool : json.getAsJsonArray("pools")) {
                    if (pool.isJsonObject()) walkPool(pool.getAsJsonObject(), 1.0, items, refs, entry.getKey().getNamespace());
                }
            }
            String key = entry.getKey().getNamespace() + ":" + path;
            byTable.put(key, new GameFacts.LootSource(type, owner, items));
            references.put(key, refs);
        }
        // Tables that pull in other tables (fishing, bartering, ...) get those items too.
        for (var entry : byTable.entrySet()) {
            Set<String> seen = new HashSet<>();
            collectReferenced(entry.getKey(), byTable, references, entry.getValue().items(), seen, 0);
            facts.loot.add(entry.getValue());
        }
    }

    private void collectReferenced(String table, Map<String, GameFacts.LootSource> byTable, Map<String, List<String>> references,
                                   Map<String, Double> into, Set<String> seen, int depth) {
        if (depth > 6 || !seen.add(table)) return;
        for (String ref : references.getOrDefault(table, List.of())) {
            GameFacts.LootSource other = byTable.get(ref);
            if (other == null) continue;
            for (var item : other.items().entrySet()) into.merge(item.getKey(), item.getValue(), Math::max);
            collectReferenced(ref, byTable, references, into, seen, depth + 1);
        }
    }

    private void walkPool(JsonObject node, double inherited, Map<String, Double> items, List<String> refs, String namespace) {
        double chance = Math.min(inherited, chanceOf(node.get("conditions")));
        JsonElement entries = node.get("entries");
        if (entries == null || !entries.isJsonArray()) {
            entries = node.get("children");
        }
        if (entries == null || !entries.isJsonArray()) return;
        for (JsonElement element : entries.getAsJsonArray()) {
            if (!element.isJsonObject()) continue;
            JsonObject entry = element.getAsJsonObject();
            double entryChance = Math.min(chance, chanceOf(entry.get("conditions")));
            String type = entry.has("type") ? entry.get("type").getAsString() : "";
            if (type.endsWith("item") && entry.has("name")) {
                items.merge(entry.get("name").getAsString(), entryChance, Math::max);
            } else if (type.endsWith("loot_table") && entry.has("value") && entry.get("value").isJsonPrimitive()) {
                Identifier ref = Identifier.tryParse(entry.get("value").getAsString());
                if (ref != null) refs.add(ref.getNamespace() + ":" + ref.getPath());
            } else if (type.endsWith("tag") && entry.has("name")) {
                Identifier tag = Identifier.tryParse(entry.get("name").getAsString());
                if (tag != null) {
                    for (String item : itemsInTag(tag, new HashSet<>())) items.merge(item, entryChance, Math::max);
                }
            }
            if (entry.has("children")) walkPool(entry, entryChance, items, refs, namespace);
        }
    }

    /** The smallest random_chance found in a condition list; 1.0 when there is none. */
    private static double chanceOf(JsonElement conditions) {
        double chance = 1.0;
        if (conditions == null || !conditions.isJsonArray()) return chance;
        for (JsonElement condition : conditions.getAsJsonArray()) {
            if (!condition.isJsonObject()) continue;
            JsonObject object = condition.getAsJsonObject();
            String type = object.has("condition") ? object.get("condition").getAsString() : "";
            if (!type.contains("random_chance")) continue;
            if (object.has("chance") && object.get("chance").isJsonPrimitive()) {
                chance = Math.min(chance, object.get("chance").getAsDouble());
            } else if (object.has("unenchanted_chance") && object.get("unenchanted_chance").isJsonPrimitive()) {
                chance = Math.min(chance, object.get("unenchanted_chance").getAsDouble());
            } else {
                chance = Math.min(chance, 0.5);
            }
        }
        return chance;
    }
}
