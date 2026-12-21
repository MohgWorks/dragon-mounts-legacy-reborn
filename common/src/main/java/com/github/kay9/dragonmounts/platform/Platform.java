package com.github.kay9.dragonmounts.platform;

import java.nio.file.Path;

/**
 * The few things common code needs from the mod loader.
 * Each loader module sets {@link #INSTANCE} before anything else runs.
 */
public interface Platform
{
    Platform[] HOLDER = new Platform[1];

    static Platform get()
    {
        return HOLDER[0];
    }

    static void set(Platform platform)
    {
        HOLDER[0] = platform;
    }

    Path configDir();

    String loaderName();
}
