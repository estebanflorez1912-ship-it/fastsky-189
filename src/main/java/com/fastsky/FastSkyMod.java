package com.fastsky;

import net.fabricmc.api.ClientModInitializer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class FastSkyMod implements ClientModInitializer {
    private static final Logger LOGGER = LogManager.getLogger("FastSky");
    public static FastSkyConfig config;

    @Override
    public void onInitializeClient() {
        config = new FastSkyConfig();
        config.initialize();
        LOGGER.info("FastSky registrado en OneConfig");
    }
}
