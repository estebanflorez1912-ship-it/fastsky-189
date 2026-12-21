package com.fastsky;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

public final class SkyPackLoader {
    public static final class SkyLayer {
        public final int textureId;
        public final int startFadeIn, endFadeIn, startFadeOut, endFadeOut;
        public final int blendMode;
        public final boolean rotate;
        public final float speed;
        public final float axisX, axisY, axisZ;

        public SkyLayer(
            int textureId, int sIn, int eIn, int sOut, int eOut,
            int blendMode, boolean rotate, float speed,
            float ax, float ay, float az
        ) {
            this.textureId = textureId;
            this.startFadeIn = sIn;
            this.endFadeIn = eIn;
            this.startFadeOut = sOut;
            this.endFadeOut = eOut;
            this.blendMode = blendMode;
            this.rotate = rotate;
            this.speed = speed;
            float len = (float) Math.sqrt(ax * ax + ay * ay + az * az);
            this.axisX = len > 1e-5f ? ax / len : 0f;
            this.axisY = len > 1e-5f ? ay / len : 1f;
            this.axisZ = len > 1e-5f ? az / len : 0f;
        }

        public float alphaAt(int timeOfDay) {
            if (startFadeIn < 0) {
                return 1f;
            }
            if (inRange(timeOfDay, endFadeIn, startFadeOut)) {
                return 1f;
            }
            if (inRange(timeOfDay, startFadeIn, endFadeIn)) {
                return spanProgress(timeOfDay, startFadeIn, endFadeIn);
            }
            if (inRange(timeOfDay, startFadeOut, endFadeOut)) {
                return 1f - spanProgress(timeOfDay, startFadeOut, endFadeOut);
            }
            return 0f;
        }
    }

    public static SkyLayer[] loadFromPack(ResourceOpener opener, TextureUploader uploader) {
        String[] roots = {
            "optifine/sky/world0/",
            "mcpatcher/sky/world0/"
        };
        List<String> propNames = new ArrayList<>();
        propNames.add("sky.properties");
        propNames.add("day.properties");
        propNames.add("night.properties");
        for (int i = 0; i < 64; i++) {
            propNames.add("sky" + i + ".properties");
            propNames.add("sky_" + i + ".properties");
        }

        List<SkyLayer> out = new ArrayList<>();
        for (String root : roots) {
            for (String propName : propNames) {
                String propPath = root + propName;
                try (InputStream in = opener.open(propPath)) {
                    if (in == null) {
                        continue;
                    }
                    Properties p = new Properties();
                    p.load(in);
                    String baseName = propName.substring(0, propName.length() - ".properties".length());
                    String src = p.getProperty("source", "./" + baseName + ".png");
                    String texPath = resolvePath(root, src);
                    int texId = uploader.uploadWithMipmaps(texPath);
                    if (texId == 0) {
                        texId = uploader.uploadWithMipmaps(root + baseName + ".png");
                    }
                    if (texId == 0) {
                        System.out.println("[FastSky] No se pudo cargar textura: " + texPath);
                        continue;
                    }
                    int sIn = parseTicks(p.getProperty("startFadeIn"));
                    int eIn = parseTicks(p.getProperty("endFadeIn"));
                    int sOut = parseTicks(p.getProperty("startFadeOut"));
                    int eOut = parseTicks(p.getProperty("endFadeOut"));
                    int blend = parseBlend(p.getProperty("blend", "add"));
                    boolean rotate = Boolean.parseBoolean(p.getProperty("rotate", "true"));
                    float speed = Float.parseFloat(p.getProperty("speed", "1.0").trim());
                    float[] axis = parseAxis(p.getProperty("axis", "0.0 0.0 1.0"));
                    out.add(new SkyLayer(texId, sIn, eIn, sOut, eOut, blend, rotate, speed, axis[0], axis[1], axis[2]));
                    System.out.println("[FastSky] Capa cargada: " + propPath + " -> " + texPath);
                } catch (Exception ignored) {
                }
            }
            if (out.isEmpty()) {
                String[] directPngs = { "sky.png", "sky0.png", "sky1.png", "sky2.png", "day.png", "night.png" };
                for (String png : directPngs) {
                    int texId = uploader.uploadWithMipmaps(root + png);
                    if (texId != 0) {
                        out.add(new SkyLayer(texId, -1, -1, -1, -1, 0, false, 1.0f, 0f, 0f, 1f));
                        System.out.println("[FastSky] PNG directo cargado: " + root + png);
                        break;
                    }
                }
            }
            if (!out.isEmpty()) {
                break;
            }
        }
        System.out.println("[FastSky] Capas cargadas: " + out.size());
        return out.toArray(new SkyLayer[0]);
    }

    private static int parseTicks(String hhmm) {
        if (hhmm == null || hhmm.isEmpty()) {
            return -1;
        }
        String[] parts = hhmm.trim().split(":");
        int h = Integer.parseInt(parts[0]);
        int m = parts.length > 1 ? Integer.parseInt(parts[1]) : 0;
        int mcHours = (h + 18) % 24;
        return (mcHours * 1000) + Math.round((m / 60f) * 1000f);
    }

    private static int parseBlend(String name) {
        switch (name.trim().toLowerCase()) {
            case "replace": return 0;
            case "alpha": return 1;
            case "multiply": return 3;
            case "screen": return 4;
            default: return 2;
        }
    }

    private static float[] parseAxis(String raw) {
        String[] s = raw.trim().split("\\s+");
        if (s.length != 3) {
            return new float[] { 0f, 0f, 1f };
        }
        return new float[] {
            Float.parseFloat(s[0]),
            Float.parseFloat(s[1]),
            Float.parseFloat(s[2])
        };
    }

    private static String resolvePath(String root, String src) {
        String clean = src.trim().replace('\\', '/');
        if (clean.startsWith("./")) {
            return root + clean.substring(2);
        }
        if (clean.startsWith("/")) {
            return clean.substring(1);
        }
        if (clean.startsWith("optifine/") || clean.startsWith("mcpatcher/") || clean.startsWith("assets/")) {
            return clean;
        }
        return root + clean;
    }

    private static boolean inRange(int t, int a, int b) {
        return a <= b ? (t >= a && t < b) : (t >= a || t < b);
    }

    private static float spanProgress(int t, int a, int b) {
        int span = (b - a + 24000) % 24000;
        if (span <= 0) {
            return 1f;
        }
        return ((t - a + 24000) % 24000) / (float) span;
    }

    public interface ResourceOpener {
        InputStream open(String minecraftRelativePath);
    }

    public interface TextureUploader {
        int uploadWithMipmaps(String minecraftRelativePath);
    }
}
