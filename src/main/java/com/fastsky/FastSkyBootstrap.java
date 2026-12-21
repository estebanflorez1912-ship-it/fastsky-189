package com.fastsky;

import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import javax.imageio.ImageIO;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;

public final class FastSkyBootstrap {
    private static boolean initialized = false;
    private static SkyPackLoader.SkyLayer[] activeLayers = new SkyPackLoader.SkyLayer[0];
    private static int lastReloadKey = 0;

    private static final String VERT_SRC =
        "#version 120\n" +
        "attribute vec3 aPos;\n" +
        "attribute vec2 aUv;\n" +
        "uniform float uRot0;\n" +
        "uniform float uRot1;\n" +
        "varying vec2 vUv0;\n" +
        "varying vec2 vUv1;\n" +
        "void main() {\n" +
        "    vUv0 = aUv;\n" +
        "    vUv1 = aUv;\n" +
        "    float c = cos(uRot0);\n" +
        "    float s = sin(uRot0);\n" +
        "    vec3 rotated = vec3(aPos.x * c - aPos.z * s, aPos.y, aPos.x * s + aPos.z * c);\n" +
        "    vec4 clip = gl_ProjectionMatrix * mat4(mat3(gl_ModelViewMatrix)) * vec4(rotated, 1.0);\n" +
        "    gl_Position = clip.xyww;\n" +
        "}\n";

    private static final String FRAG_SRC =
        "#version 120\n" +
        "uniform sampler2D uTex0;\n" +
        "uniform sampler2D uTex1;\n" +
        "uniform float uAlpha0;\n" +
        "uniform float uAlpha1;\n" +
        "uniform int uBlend1;\n" +
        "varying vec2 vUv0;\n" +
        "varying vec2 vUv1;\n" +
        "void main() {\n" +
        "    vec3 col = texture2D(uTex0, vUv0).rgb * uAlpha0;\n" +
        "    if (uAlpha1 > 0.001) {\n" +
        "        vec3 c1 = texture2D(uTex1, vUv1).rgb;\n" +
        "        if (uBlend1 == 0) col = c1;\n" +
        "        else if (uBlend1 == 1) col = mix(col, c1, uAlpha1);\n" +
        "        else if (uBlend1 == 2) col += c1 * uAlpha1;\n" +
        "        else if (uBlend1 == 3) col = mix(col, col * c1, uAlpha1);\n" +
        "        else if (uBlend1 == 4) col = mix(col, vec3(1.0) - (vec3(1.0) - col) * (vec3(1.0) - c1), uAlpha1);\n" +
        "    }\n" +
        "    gl_FragColor = vec4(col, 1.0);\n" +
        "}\n";

    public static void ensureInit() {
        if (initialized) {
            return;
        }
        initialized = true;
        int vs = compile(GL20.GL_VERTEX_SHADER, VERT_SRC);
        int fs = compile(GL20.GL_FRAGMENT_SHADER, FRAG_SRC);
        int program = GL20.glCreateProgram();
        GL20.glAttachShader(program, vs);
        GL20.glAttachShader(program, fs);
        GL20.glBindAttribLocation(program, 0, "aPos");
        GL20.glBindAttribLocation(program, 1, "aUv");
        GL20.glLinkProgram(program);
        GL20.glDeleteShader(vs);
        GL20.glDeleteShader(fs);
        UltraSkyPass.init(program, buildCubeVbo());
    }

    public static void ensureLoaded(int reloadKey, SkyPackLoader.ResourceOpener opener) {
        if (initialized && reloadKey == lastReloadKey) {
            return;
        }
        lastReloadKey = reloadKey;
        reload(opener);
    }

    public static void reload(SkyPackLoader.ResourceOpener opener) {
        ensureInit();
        for (SkyPackLoader.SkyLayer layer : activeLayers) {
            if (layer.textureId != 0) {
                GL11.glDeleteTextures(layer.textureId);
            }
        }
        activeLayers = SkyPackLoader.loadFromPack(opener, path -> {
            String normalized = path.replace('\\', '/').toLowerCase();
            try (InputStream in = opener.open(normalized)) {
                if (in == null) {
                    return 0;
                }
                BufferedImage img = ImageIO.read(in);
                return img == null ? 0 : FastSkyTextureUploader.upload3x2(img);
            } catch (Exception e) {
                return 0;
            }
        });
        UltraSkyPass.invalidateCache();
    }

    public static boolean draw(int timeOfDay, float partialTicks) {
        if (activeLayers.length == 0) {
            return false;
        }
        UltraSkyPass.render(activeLayers, timeOfDay, partialTicks);
        return true;
    }

    private static int compile(int type, String src) {
        int id = GL20.glCreateShader(type);
        GL20.glShaderSource(id, src);
        GL20.glCompileShader(id);
        return id;
    }

    private static int buildCubeVbo() {
        float[] v = {
            -1f, -1f, -1f, 0f / 3f, 0f / 2f,  1f, -1f, -1f, 1f / 3f, 0f / 2f,
             1f, -1f,  1f, 1f / 3f, 1f / 2f, -1f, -1f,  1f, 0f / 3f, 1f / 2f,
            -1f,  1f,  1f, 1f / 3f, 0f / 2f,  1f,  1f,  1f, 2f / 3f, 0f / 2f,
             1f,  1f, -1f, 2f / 3f, 1f / 2f, -1f,  1f, -1f, 1f / 3f, 1f / 2f,
            -1f,  1f,  1f, 2f / 3f, 0f / 2f, -1f, -1f,  1f, 2f / 3f, 1f / 2f,
             1f, -1f,  1f, 3f / 3f, 1f / 2f,  1f,  1f,  1f, 3f / 3f, 0f / 2f,
            -1f,  1f, -1f, 0f / 3f, 1f / 2f, -1f, -1f, -1f, 0f / 3f, 2f / 2f,
            -1f, -1f,  1f, 1f / 3f, 2f / 2f, -1f,  1f,  1f, 1f / 3f, 1f / 2f,
             1f,  1f, -1f, 1f / 3f, 1f / 2f,  1f, -1f, -1f, 1f / 3f, 2f / 2f,
            -1f, -1f, -1f, 2f / 3f, 2f / 2f, -1f,  1f, -1f, 2f / 3f, 1f / 2f,
             1f,  1f,  1f, 2f / 3f, 1f / 2f,  1f, -1f,  1f, 2f / 3f, 2f / 2f,
             1f, -1f, -1f, 3f / 3f, 2f / 2f,  1f,  1f, -1f, 3f / 3f, 1f / 2f
        };
        FloatBuffer buf = ByteBuffer.allocateDirect(v.length * Float.BYTES)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer();
        buf.put(v).flip();
        int id = GL15.glGenBuffers();
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, id);
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, buf, GL15.GL_STATIC_DRAW);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
        return id;
    }
}
