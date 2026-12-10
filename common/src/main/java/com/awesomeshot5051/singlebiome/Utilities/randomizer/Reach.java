package com.awesomeshot5051.singlebiome.Utilities.randomizer;

import java.util.*;

/** Everything that can be obtained, killed, visited or found given which dimensions are reachable. */
public record Reach(Set<String> biomes, Set<String> structures, Set<String> mobs, Set<String> items, Set<String> blocks) {

    public static Reach empty() {
        return new Reach(Set.of(), Set.of(), Set.of(), Set.of(), Set.of());
    }
}
