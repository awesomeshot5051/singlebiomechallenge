package com.awesomeshot5051.singlebiome.Utilities.data;

import java.util.*;

public record DimensionChallenge(
            String dimensionId,      // e.g. "minecraft:the_nether"
            List<String> requirements
    ) {}