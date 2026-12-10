package com.awesomeshot5051.singlebiome.Utilities.client;

import com.awesomeshot5051.singlebiome.Utilities.Mixins.client.*;
import com.mojang.datafixers.util.*;
import com.google.common.collect.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.screens.worldselection.*;
import net.minecraft.server.packs.repository.*;
import net.minecraft.world.level.*;

import java.nio.file.*;
import java.util.*;

/**
 * Vanilla builds the world from the registries it loaded when Create World was opened, long before the player
 * picked a biome. After the virtual single-biome pack is rewritten, the world creation context must be reloaded
 * so the new dimensions (and ocean terrain) are what actually get generated.
 */
public final class WorldgenRefresher {

    private WorldgenRefresher() {
    }

    public static void reload(CreateWorldScreen screen) {
        CreateWorldScreenInvoker invoker = (CreateWorldScreenInvoker) screen;
        WorldDataConfiguration current = screen.getUiState().getSettings().dataConfiguration();

        Pair<Path, PackRepository> settings = invoker.singlebiome$getDataPackSelectionSettings(current);
        if (settings == null) {
            Minecraft.getInstance().setScreenAndShow(screen);
            return;
        }
        PackRepository repo = settings.getSecond();
        // Rebuild the pack list so the (required) virtual pack is selected and re-read from disk.
        repo.reload();
        repo.setSelected(current.dataPacks().getEnabled());

        List<String> enabled = ImmutableList.copyOf(repo.getSelectedIds());
        List<String> disabled = repo.getAvailableIds().stream().filter(id -> !enabled.contains(id)).collect(ImmutableList.toImmutableList());
        WorldDataConfiguration newConfig = new WorldDataConfiguration(new DataPackConfig(enabled, disabled), current.enabledFeatures());

        invoker.singlebiome$applyNewPackConfig(repo, newConfig, _ -> Minecraft.getInstance().setScreenAndShow(screen));
    }
}
