package com.awesomeshot5051.singlebiome.Utilities.client.hud;

import com.awesomeshot5051.singlebiome.Backend.VariableStorage.*;
import com.awesomeshot5051.singlebiome.Utilities.data.*;
import com.awesomeshot5051.singlebiome.Utilities.server.Dimensions.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.*;
import net.minecraft.core.registries.*;
import net.minecraft.network.chat.*;
import net.minecraft.resources.*;
import net.minecraft.stats.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;

import java.util.*;

import static com.awesomeshot5051.singlebiome.Utilities.strings.PrettifyString.*;

/**
 * The requirements list in the top left corner: for each locked dimension, what still has to be done to unlock it.
 * Items, blocks and mobs show an icon and "have/need"; biomes and structures show Visited / Not Visited.
 */
public final class ChallengeHud {

    private static final int ROW = 18;
    private static final int PAD = 4;
    private static final List<String> VANILLA_ORDER = List.of("minecraft:overworld", "minecraft:the_nether", "minecraft:the_end");

    private ChallengeHud() {
    }

    /** Locked dimensions in the order they are meant to be unlocked, limited to the next one in "show next" mode. */
    public static List<String> dimensionsToShow(Collection<String> challengedDimensions, java.util.function.Predicate<String> isUnlocked, ClientSettings.HudMode mode) {
        List<String> locked = new ArrayList<>();
        for (String id : challengedDimensions) {
            if (!isUnlocked.test(id)) locked.add(id);
        }
        locked.sort(Comparator.comparingInt((String id) -> {
            int index = VANILLA_ORDER.indexOf(id);
            return index >= 0 ? index : VANILLA_ORDER.size();
        }).thenComparing(Comparator.naturalOrder()));
        if (mode == ClientSettings.HudMode.SHOW_NEXT && locked.size() > 1) return List.of(locked.getFirst());
        return locked;
    }

    public static void render(GuiGraphicsExtractor graphics) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !ClientSettings.hudVisible.getAsBoolean()) return;
        if (Variables.PROGRESS_CACHE.isEmpty() && Variables.GOAL_CACHE.isEmpty()) return;

        List<String> dims = dimensionsToShow(Variables.PROGRESS_CACHE.keySet(), Variables::isDimensionFullyUnlocked, ClientSettings.hudMode.get());
        if (dims.isEmpty() && Variables.GOAL_CACHE.isEmpty()) return;

        float scale = ClientSettings.hudScale.getAsInt() / 100f;
        graphics.pose().pushMatrix();
        graphics.pose().scale(scale, scale);
        try {
            drawAll(graphics, mc, dims);
        } finally {
            graphics.pose().popMatrix();
        }
    }

    private static void drawAll(GuiGraphicsExtractor graphics, Minecraft mc, List<String> dims) {
        int y = PAD;
        y = drawGoals(graphics, mc, y);
        for (String dim : dims) {
            Map<String, Boolean> requirements = Variables.PROGRESS_CACHE.get(dim);
            if (requirements == null || requirements.isEmpty()) continue;

            Component header = Component.literal("Unlocks " + DimensionOption.displayFor(dim) + ":");
            drawPanelRow(graphics, mc, PAD, y, mc.font.width(header) + 2 * PAD, 12);
            graphics.text(mc.font, header, PAD * 2, y + 2, 0xFFFFAA00, true);
            y += 14;

            List<String> sorted = new ArrayList<>(requirements.keySet());
            Collections.sort(sorted);
            for (String requirement : sorted) {
                y += drawRequirement(graphics, mc, y, requirement, requirements.get(requirement));
            }
            y += 4;
        }
    }

    private static int drawGoals(GuiGraphicsExtractor graphics, Minecraft mc, int y) {
        List<Map.Entry<String, Boolean>> goals;
        synchronized (Variables.GOAL_CACHE) {
            goals = new ArrayList<>(Variables.GOAL_CACHE.entrySet());
        }
        if (goals.isEmpty()) return y;

        Component header = Component.literal("Goals:");
        drawPanelRow(graphics, mc, PAD, y, mc.font.width(header) + 2 * PAD, 12);
        graphics.text(mc.font, header, PAD * 2, y + 2, 0xFFFF55FF, true);
        y += 14;
        for (var entry : goals) {
            ChallengeGoal goal = ChallengeGoal.decode(entry.getKey());
            if (goal == null) continue;
            boolean done = entry.getValue();
            String text = goalText(mc, goal, done);
            drawPanelRow(graphics, mc, PAD, y, mc.font.width(text) + 2 * PAD, 12);
            graphics.text(mc.font, text, PAD * 2, y + 2, done ? 0xFF55FF55 : 0xFFFFFFFF, true);
            y += 13;
        }
        return y + 4;
    }

    /** "Obtain Diamond: 3/10", "Kill Zombie: 4/10", "Survive: 2/5 days", otherwise the goal as a sentence. */
    private static String goalText(Minecraft mc, ChallengeGoal goal, boolean done) {
        String name = prettifyName(goal.target());
        Identifier id = Identifier.tryParse(goal.target());
        switch (goal.type()) {
            case OBTAIN_ITEM: {
                Item item = id == null ? Items.AIR
                        : BuiltInRegistries.ITEM.containsKey(id) ? BuiltInRegistries.ITEM.getValue(id)
                        : BuiltInRegistries.BLOCK.containsKey(id) ? BuiltInRegistries.BLOCK.getValue(id).asItem() : Items.AIR;
                return "Obtain " + name + ": " + counter(done, countItems(mc, item), goal.amount());
            }
            case KILL_MOB: {
                int kills = id != null && BuiltInRegistries.ENTITY_TYPE.containsKey(id) ? countKills(mc, BuiltInRegistries.ENTITY_TYPE.getValue(id)) : 0;
                return "Kill " + name + ": " + counter(done, kills, goal.amount());
            }
            case SURVIVE_DAYS:
                return "Survive: " + counter(done, survivedDays(mc), goal.amount()) + " days";
            case FIND_STRUCTURE:
            case VISIT_BIOME:
                return goal.describe() + ": " + (done ? "Visited" : "Not Visited");
            default:
                return goal.describe();
        }
    }

    private static int survivedDays(Minecraft mc) {
        try {
            var server = mc.getSingleplayerServer();
            if (server == null || mc.player == null) return 0;
            var player = server.getPlayerList().getPlayer(mc.player.getUUID());
            return player == null ? 0 : player.getStats().getValue(Stats.CUSTOM.get(Stats.TIME_SINCE_DEATH)) / 24000;
        } catch (RuntimeException e) {
            return 0;
        }
    }

    private static void drawPanelRow(GuiGraphicsExtractor graphics, Minecraft mc, int x, int y, int width, int height) {
        graphics.fill(x, y, x + width, y + height, 0x90000000);
    }

    private static int drawRequirement(GuiGraphicsExtractor graphics, Minecraft mc, int y, String requirement, boolean done) {
        String[] parts = requirement.split("#");
        String rawId = parts[0];
        int need = parts.length > 1 ? parseInt(parts[1]) : 1;
        Identifier id = Identifier.tryParse(rawId);
        String name = prettifyName(rawId);

        ClientSettings.IconMode iconMode = ClientSettings.hudIconMode.get();
        ItemStack icon = ItemStack.EMPTY;
        boolean label = iconMode != ClientSettings.IconMode.ICONS;
        String text;
        if (id != null && BuiltInRegistries.ITEM.containsKey(id)) {
            Item item = BuiltInRegistries.ITEM.getValue(id);
            icon = new ItemStack(item);
            text = counter(done, countItems(mc, item), need);
        } else if (id != null && BuiltInRegistries.BLOCK.containsKey(id)) {
            Item item = BuiltInRegistries.BLOCK.getValue(id).asItem();
            icon = new ItemStack(item);
            text = counter(done, countItems(mc, item), need);
        } else if (id != null && BuiltInRegistries.ENTITY_TYPE.containsKey(id)) {
            EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getValue(id);
            var egg = SpawnEggItem.byId(type);
            if (egg.isPresent()) icon = new ItemStack(egg.get());
            text = counter(done, countKills(mc, type), need);
            if (icon.isEmpty()) label = true; // no spawn egg to show: the name is the only way to tell what it is
        } else {
            text = name + ": " + (done ? "Visited" : "Not Visited");
            label = false;
        }
        if (iconMode == ClientSettings.IconMode.HIDDEN) {
            icon = ItemStack.EMPTY;
            label = true;
        }
        if (label && !text.contains(":")) text = name + ": " + text;

        int color = done ? 0xFF55FF55 : 0xFFFFFFFF;
        int width = mc.font.width(text) + 2 * PAD + (icon.isEmpty() ? 0 : 18);
        drawPanelRow(graphics, mc, PAD, y, width, ROW);
        int textX = PAD * 2;
        if (!icon.isEmpty()) {
            graphics.item(icon, PAD * 2, y + 1);
            textX += 18;
        }
        graphics.text(mc.font, text, textX, y + 5, color, true);
        return ROW;
    }

    private static String counter(boolean done, int have, int need) {
        return (done ? need : Math.min(have, need)) + "/" + need;
    }

    private static int parseInt(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return 1;
        }
    }

    private static int countItems(Minecraft mc, Item item) {
        if (mc.player == null || item == Items.AIR) return 0;
        int total = 0;
        var inventory = mc.player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.is(item)) total += stack.getCount();
        }
        return total;
    }

    private static int countKills(Minecraft mc, EntityType<?> type) {
        try {
            var server = mc.getSingleplayerServer();
            if (server == null || mc.player == null) return 0;
            var player = server.getPlayerList().getPlayer(mc.player.getUUID());
            return player == null ? 0 : player.getStats().getValue(Stats.ENTITY_KILLED.get(type));
        } catch (RuntimeException e) {
            return 0;
        }
    }
}
