package com.fastsky;

import org.polyfrost.oneconfig.api.config.v1.Config;
import org.polyfrost.oneconfig.api.config.v1.annotations.Switch;

public final class FastSkyConfig extends Config {
    @Switch(
        title = "Activar FastSky"
    )
    public static boolean enabled = true;

    public FastSkyConfig() {
        super("fastsky.json", "FastSky", Category.PERFORMANCE);
    }
}
