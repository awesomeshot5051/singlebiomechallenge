package com.awesomeshot5051.singlebiome.Utilities.client.screens;

import com.awesomeshot5051.singlebiome.Utilities.client.api.*;
import com.awesomeshot5051.singlebiome.Utilities.data.*;
import com.awesomeshot5051.singlebiome.Utilities.randomizer.*;
import com.awesomeshot5051.singlebiome.Utilities.server.*;
import com.awesomeshot5051.singlebiome.Utilities.server.Biomes.*;
import com.awesomeshot5051.singlebiome.Utilities.server.Dimensions.*;
import com.awesomeshot5051.singlebiome.Utilities.server.Items.*;
import com.awesomeshot5051.singlebiome.Utilities.server.Mobs.*;
import com.awesomeshot5051.singlebiome.Utilities.server.Structures.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.gui.screens.worldselection.*;
import net.minecraft.core.registries.*;
import net.minecraft.network.chat.*;

import java.util.*;
import java.util.stream.*;

import static com.awesomeshot5051.singlebiome.Utilities.server.ChallengeOption.*;

/** Optional challenge goals: what the player has to achieve to win. All goals must be completed. */
public class GoalScreen extends Screen {

    private static final String NO_MATCHES = "No matches found";

    private final SingleBiomeChallengeScreen parentScreen;
    private final CreateWorldScreen createWorldScreen;

    private ChallengeGoal.Type type = ChallengeGoal.Type.DEFEAT_DRAGON;
    private String query = "";
    private String selected = "";
    private String amountText = "1";

    private CycleButton<String> resultSelector;
    private int resultsY = 124;

    public GoalScreen(SingleBiomeChallengeScreen parent) {
        super(Component.literal("Challenge Goals"));
        this.parentScreen = parent;
        this.createWorldScreen = parent.getCreateWorldScreen();
    }

    @Override
    protected void init() {
        clearWidgets();
        resultSelector = null;
        int centerX = this.width / 2;

        addRenderableWidget(new StringWidget(centerX - 150, 10, 300, 20, Component.literal("Challenge Goals (optional)"), font));
        addRenderableWidget(new StringWidget(centerX - 150, 26, 300, 20, Component.literal("§7The challenge is won when every goal is done"), font));

        List<ChallengeGoal.Type> types = RandomizerContext.validTypes(createWorldScreen);
        if (!types.contains(type)) type = types.getFirst();
        addRenderableWidget(CycleButton.<ChallengeGoal.Type>builder(t -> Component.literal(t.label()), type)
                .withValues(types)
                .withTooltip(t -> Tooltip.create(Component.literal("What the player has to do")))
                .create(centerX - 150, 48, 300, 20, Component.literal("Goal"), (_, value) -> {
                    type = value;
                    query = "";
                    selected = "";
                    amountText = value == ChallengeGoal.Type.SURVIVE_DAYS ? "3" : "1";
                    init();
                }));

        // Add Goal and Randomize sit directly under the goal selector, centred with an even gap.
        addRenderableWidget(Button.builder(Component.literal("Add Goal"), _ -> addGoal())
                .bounds(centerX - 150, 72, 148, 20)
                .tooltip(Tooltip.create(Component.literal("Add this goal")))
                .build());
        addRenderableWidget(Button.builder(Component.literal("Randomize"), _ -> randomGoal())
                .bounds(centerX + 2, 72, 148, 20)
                .tooltip(Tooltip.create(Component.literal("Add a random goal that fits your setup (for example never the dragon when there is no End)")))
                .build());

        int y = 100;
        if (type.needsTarget()) {
            EditBox search = new EditBox(font, centerX - 150, y, 300, 20, Component.literal("Search..."));
            search.setValue(query);
            search.setResponder(text -> {
                query = text;
                selected = "";
                refreshResults();
            });
            addRenderableWidget(search);
            resultsY = y + 24;
            refreshResults();
            y += 48;
        }
        if (type.needsAmount()) {
            EditBox amount = new EditBox(font, centerX - 50, y, 100, 20, Component.literal("Amount"));
            amount.setValue(amountText);
            amount.setHint(Component.literal(type == ChallengeGoal.Type.SURVIVE_DAYS ? "Minecraft days" : "Amount"));
            amount.setTooltip(Tooltip.create(Component.literal(type == ChallengeGoal.Type.SURVIVE_DAYS
                    ? "Minecraft days to survive without dying (one day is 20 real minutes)" : "How many")));
            amount.setResponder(text -> {
                if (!text.matches("\\d*")) amount.setValue(text.replaceAll("\\D", ""));
                else amountText = text;
            });
            addRenderableWidget(amount);
            y += 28;
        }

        addRenderableWidget(new StringWidget(centerX - 150, y + 4, 300, 20, Component.literal("Current goals:"), font));
        y += 24;
        List<ChallengeGoal> goals = SingleBiomeAPI.pendingGoals;
        if (goals.isEmpty()) {
            addRenderableWidget(new StringWidget(centerX - 150, y, 300, 20, Component.literal("§7None (the challenge has no goal)"), font));
        }
        for (int i = 0; i < goals.size() && y < this.height - 55; i++) {
            final int index = i;
            addRenderableWidget(new StringWidget(centerX - 150, y + 3, 270, 20, Component.literal("§d★ §f" + goals.get(i).describe()), font));
            addRenderableWidget(Button.builder(Component.literal("✕"), _ -> {
                        SingleBiomeAPI.pendingGoals.remove(index);
                        init();
                    })
                    .bounds(centerX + 125, y, 25, 20)
                    .tooltip(Tooltip.create(Component.literal("Remove this goal")))
                    .build());
            y += 22;
        }

        addRenderableWidget(Button.builder(Component.literal("Done"), _ -> Minecraft.getInstance().setScreenAndShow(parentScreen))
                .bounds(centerX - 50, this.height - 30, 100, 20)
                .build());
    }

    private List<? extends ChallengeOption> options() {
        return switch (type) {
            case OBTAIN_ITEM -> getStaticRegistryOptions(BuiltInRegistries.ITEM, ItemOption::new);
            case KILL_MOB -> getStaticRegistryOptions(BuiltInRegistries.ENTITY_TYPE, MobOption::new);
            case FIND_STRUCTURE -> getDynamicRegistryOptions(createWorldScreen, Registries.STRUCTURE, StructureOption::new);
            case VISIT_BIOME -> BiomeOption.getAllBiomeOptions(createWorldScreen);
            case REACH_DIMENSION -> DimensionOption.getAll(createWorldScreen).stream()
                    .filter(d -> !d.id().equals(SingleBiomeAPI.pendingStartingDimension)).toList();
            default -> List.of();
        };
    }

    private void refreshResults() {
        if (resultSelector != null) {
            removeWidget(resultSelector);
            resultSelector = null;
        }
        String q = query.trim().toLowerCase();
        List<String> names = options().stream().map(ChallengeOption::displayName)
                .filter(n -> q.isEmpty() || n.toLowerCase().contains(q)).collect(Collectors.toList());
        if (names.isEmpty()) names = List.of(NO_MATCHES);
        String initial = names.contains(selected) ? selected : names.getFirst();
        selected = initial;
        resultSelector = CycleButton.builder(Component::literal, initial)
                .withValues(names)
                .create(this.width / 2 - 150, resultsY, 300, 20, Component.literal("Target"), (_, value) -> selected = value);
        addRenderableWidget(resultSelector);
    }

    private void addGoal() {
        String target = "";
        if (type.needsTarget()) {
            if (resultSelector == null || NO_MATCHES.equals(resultSelector.getValue())) return;
            String name = resultSelector.getValue();
            target = options().stream().filter(o -> o.displayName().equals(name)).map(ChallengeOption::id).findFirst().orElse("");
            if (target.isEmpty()) return;
        }
        int amount = 1;
        if (type.needsAmount()) {
            try {
                amount = Math.max(1, Integer.parseInt(amountText));
            } catch (NumberFormatException e) {
                amount = 1;
            }
        }
        add(new ChallengeGoal(type, target, amount));
    }

    private void randomGoal() {
        ChallengeGoal goal = RandomizerContext.randomGoal(createWorldScreen, RandomizerContext.newRandom());
        if (goal != null) add(goal);
    }

    private void add(ChallengeGoal goal) {
        boolean duplicate = SingleBiomeAPI.pendingGoals.stream().anyMatch(g -> g.type() == goal.type() && g.target().equals(goal.target()));
        if (!duplicate) SingleBiomeAPI.pendingGoals.add(goal);
        init();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
