package com.fastsky;

import net.fabricmc.api.ClientModInitializer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class FastSkyMod implements ClientModInitializer {
    private static final Logger LOGGER = LogManager.getLogger("FastSky");

    @Override
    public void onInitializeClient() {
        LOGGER.info("FastSky iniciado correctamente en cliente 1.8.9");
    }
}
