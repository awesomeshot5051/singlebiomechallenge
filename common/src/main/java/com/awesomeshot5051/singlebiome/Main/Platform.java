package com.awesomeshot5051.singlebiome.Main;

import com.awesomeshot5051.singlebiome.Utilities.network.ToggleChallengePayload;

import java.nio.file.Path;

/** Loader-specific services needed by the shared code. Installed by each loader's entrypoint. */
public interface Platform {

    Platform[] HOLDER = new Platform[1];

    static Platform get() {
        Platform p = HOLDER[0];
        if (p == null) throw new IllegalStateException("SingleBiomeChallenge platform not initialised");
        return p;
    }

    static void set(Platform platform) {
        HOLDER[0] = platform;
    }

    /** The loader's config directory. */
    Path configDir();

    /** Sends the toggle packet from the client to the server. */
    void sendToggleToServer(ToggleChallengePayload payload);
}
