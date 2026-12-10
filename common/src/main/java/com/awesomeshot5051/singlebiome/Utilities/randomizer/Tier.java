package com.awesomeshot5051.singlebiome.Utilities.randomizer;

import java.util.random.*;

/** How hard something is to get, which decides how many of it the randomizer may ask for. */
public enum Tier {
    /** 1-64 */
    NORMAL(1, 64),
    /** 1-16 */
    TOUGH(1, 16),
    /** 0-1; zero means "not required". */
    IMPOSSIBLE(0, 1);

    private final int min;
    private final int max;

    Tier(int min, int max) {
        this.min = min;
        this.max = max;
    }

    public int min() {
        return min;
    }

    public int max() {
        return max;
    }

    public int roll(RandomGenerator random) {
        return min + random.nextInt(max - min + 1);
    }
}
