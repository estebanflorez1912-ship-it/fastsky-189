package com.fastsky;

import java.net.URL;
import java.util.Enumeration;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import net.fabricmc.api.ClientModInitializer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class FastSkyMod implements ClientModInitializer {
    private static final Logger LOGGER = LogManager.getLogger("FastSky");

    @Override
    public void onInitializeClient() {
        LOGGER.info("FastSky iniciado");
        try {
            Enumeration<URL> resources = getClass().getClassLoader().getResources("org/polyfrost/oneconfig");
            while (resources.hasMoreElements()) {
                String url = resources.nextElement().toString();
                if (url.startsWith("jar:file:") && url.contains("!")) {
                    String jarPath = url.substring("jar:file:".length(), url.indexOf('!'));
                    try (JarFile jar = new JarFile(java.net.URLDecoder.decode(jarPath, "UTF-8"))) {
                        Enumeration<JarEntry> entries = jar.entries();
                        while (entries.hasMoreElements()) {
                            String name = entries.nextElement().getName();
                            if (name.endsWith(".class") && (name.endsWith("/Config.class") || name.endsWith("/Switch.class"))) {
                                LOGGER.info("[FastSky-OneConfig] " + name);
                            }
                        }
                    }
                }
            }
        } catch (Throwable t) {
            LOGGER.warn("[FastSky-OneConfig] Error leyendo paquete: " + t.getMessage());
        }
    }
}
