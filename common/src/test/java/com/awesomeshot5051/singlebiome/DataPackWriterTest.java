package com.awesomeshot5051.singlebiome;

import com.awesomeshot5051.singlebiome.Utilities.data.datapack.*;
import net.minecraft.*;
import net.minecraft.network.chat.*;
import net.minecraft.server.*;
import net.minecraft.server.packs.*;
import net.minecraft.server.packs.repository.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.*;

import java.nio.file.*;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Guards the bug where the generated pack.mcmeta carried a stale pack_format, so Minecraft treated the pack as
 * incompatible and silently never applied the single biome.
 */
class DataPackWriterTest {

    @BeforeAll
    static void bootstrapMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void generatedPackIsCompatibleWithTheRunningGame(@TempDir Path dir) throws Exception {
        Files.createDirectories(dir.resolve("data").resolve("minecraft"));
        DataPackWriter.writeMcmeta(dir);

        PackLocationInfo info = new PackLocationInfo("singlebiome_test", Component.literal("test"), PackSource.BUILT_IN, Optional.empty());
        Pack pack = Pack.readMetaAndCreate(info, new PathPackResources.PathResourcesSupplier(dir), PackType.SERVER_DATA,
                new PackSelectionConfig(true, Pack.Position.TOP, false));

        assertNotNull(pack, "pack.mcmeta could not be read");
        assertEquals(PackCompatibility.COMPATIBLE, pack.getCompatibility(), "the generated data pack is incompatible with this Minecraft version");
    }
}
