package com.awesomeshot5051.singlebiome.Utilities.events;

import com.awesomeshot5051.singlebiome.Backend.VariableStorage.*;
import com.awesomeshot5051.singlebiome.Utilities.server.Dimensions.*;
import com.awesomeshot5051.singlebiome.Utilities.data.*;
import net.minecraft.core.registries.*;
import net.minecraft.network.protocol.game.*;
import net.minecraft.network.chat.*;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;

import java.util.*;

import static com.awesomeshot5051.singlebiome.Utilities.strings.PrettifyString.*;

/** Chat messages about the requirements: the full list when joining, and a note whenever one is completed. */
public final class ChallengeMessages {

    private static final List<String> VANILLA_ORDER = List.of("minecraft:overworld", "minecraft:the_nether", "minecraft:the_end");

    private ChallengeMessages() {
    }

    /** One requirement as readable text: "64 x Oak Log", "Visit Plains", "Find Village". */
    public static String describe(String requirement) {
        String[] parts = requirement.split("#");
        String rawId = parts[0];
        String name = prettifyName(rawId);
        Identifier id = Identifier.tryParse(rawId);
        if (parts.length > 1) {
            if (id != null && BuiltInRegistries.ENTITY_TYPE.containsKey(id)) return "Kill " + parts[1] + " x " + name;
            return parts[1] + " x " + name;
        }
        if (id != null && (BuiltInRegistries.ITEM.containsKey(id) || BuiltInRegistries.BLOCK.containsKey(id))) return "1 x " + name;
        if (id != null && BuiltInRegistries.ENTITY_TYPE.containsKey(id)) return "Kill " + name;
        return "Visit " + name;
    }

    /** Announces a finished goal; when it was the last one the whole challenge is complete. */
    public static void sendGoalCompleted(ServerPlayer player, ChallengeGoal goal, boolean allDone) {
        player.sendSystemMessage(Component.literal("§d★ Goal completed: §f" + goal.describe()));
        if (allDone) {
            player.sendSystemMessage(Component.literal("§6§lChallenge complete!"));
            player.connection.send(new ClientboundSetTitleTextPacket(Component.literal("§6Challenge complete!")));
            player.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal("§f" + goal.describe())));
        } else {
            player.sendOverlayMessage(Component.literal("§dGoal completed: " + goal.describe()));
        }
    }

    /** The list of everything still to do, sent when a player joins. */
    public static void sendOverview(ServerPlayer player) {
        if (!Variables.GOAL_CACHE.isEmpty()) {
            player.sendSystemMessage(Component.literal("§6§lSingle Biome Challenge §r§7- goals:"));
            for (var goal : Variables.GOAL_CACHE.entrySet()) {
                ChallengeGoal parsed = ChallengeGoal.decode(goal.getKey());
                if (parsed == null) continue;
                player.sendSystemMessage(Component.literal((goal.getValue() ? "§a  ✔ §7§m" : "§d  ★ §f") + parsed.describe()));
            }
        }
        List<String> dims = new ArrayList<>();
        for (String dim : Variables.PROGRESS_CACHE.keySet()) {
            if (!Variables.isDimensionFullyUnlocked(dim)) dims.add(dim);
        }
        if (dims.isEmpty()) return;
        dims.sort(Comparator.comparingInt((String id) -> {
            int index = VANILLA_ORDER.indexOf(id);
            return index >= 0 ? index : VANILLA_ORDER.size();
        }));

        player.sendSystemMessage(Component.literal("§6§lSingle Biome Challenge §r§7- requirements:"));
        for (String dim : dims) {
            player.sendSystemMessage(Component.literal("§eTo unlock " + DimensionOption.displayFor(dim) + ":"));
            Map<String, Boolean> requirements = Variables.PROGRESS_CACHE.get(dim);
            List<String> sorted = new ArrayList<>(requirements.keySet());
            Collections.sort(sorted);
            for (String requirement : sorted) {
                boolean done = requirements.get(requirement);
                player.sendSystemMessage(Component.literal((done ? "§a  ✔ §7§m" : "§7  - §f") + describe(requirement)));
            }
        }
    }

    /** Sent when a requirement is completed; also announces when that finishes a whole dimension. */
    public static void sendCompleted(ServerPlayer player, String dimension, String requirement) {
        player.sendSystemMessage(Component.literal("§a✔ Completed: §f" + describe(requirement) + " §7(" + DimensionOption.displayFor(dimension) + ")"));
        Map<String, Boolean> requirements = Variables.PROGRESS_CACHE.get(dimension);
        if (requirements != null && requirements.values().stream().allMatch(Boolean::booleanValue)) {
            player.sendSystemMessage(Component.literal("§6§l" + DimensionOption.displayFor(dimension) + " unlocked!"));
        }
    }
}
