package com.fastsky;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;

public final class UltraSkyPass {
    private static int cachedTick = Integer.MIN_VALUE;
    private static int tex0, tex1, blend1;
    private static float alpha0, alpha1;
    private static float speed0, speed1;
    private static boolean rotate0, rotate1;

    private static int programId, vboId;
    private static int uTex0, uTex1, uAlpha0, uAlpha1, uBlend1, uRot0, uRot1;

    public static void init(int linkedProgram, int staticCubeVbo) {
        programId = linkedProgram;
        vboId = staticCubeVbo;
        uTex0 = GL20.glGetUniformLocation(programId, "uTex0");
        uTex1 = GL20.glGetUniformLocation(programId, "uTex1");
        uAlpha0 = GL20.glGetUniformLocation(programId, "uAlpha0");
        uAlpha1 = GL20.glGetUniformLocation(programId, "uAlpha1");
        uBlend1 = GL20.glGetUniformLocation(programId, "uBlend1");
        uRot0 = GL20.glGetUniformLocation(programId, "uRot0");
        uRot1 = GL20.glGetUniformLocation(programId, "uRot1");

        GL20.glUseProgram(programId);
        GL20.glUniform1i(uTex0, 0);
        GL20.glUniform1i(uTex1, 1);
        GL20.glUseProgram(0);
    }

    public static void invalidateCache() {
        cachedTick = Integer.MIN_VALUE;
    }

    public static void render(SkyPackLoader.SkyLayer[] layers, int timeOfDay, float partialTicks) {
        if (layers == null || layers.length == 0 || programId == 0) {
            return;
        }
        if (timeOfDay != cachedTick) {
            cachedTick = timeOfDay;
            tex0 = 0;
            tex1 = 0;
            alpha0 = 0f;
            alpha1 = 0f;
            blend1 = 2;
            rotate0 = false;
            rotate1 = false;
            speed0 = 0f;
            speed1 = 0f;
            for (SkyPackLoader.SkyLayer layer : layers) {
                float a = layer.alphaAt(timeOfDay);
                if (a <= 0.001f) {
                    continue;
                }
                if (tex0 == 0) {
                    tex0 = layer.textureId;
                    alpha0 = a;
                    rotate0 = layer.rotate;
                    speed0 = layer.speed;
                } else {
                    tex1 = layer.textureId;
                    alpha1 = a;
                    blend1 = layer.blendMode;
                    rotate1 = layer.rotate;
                    speed1 = layer.speed;
                    break;
                }
            }
        }
        if (tex0 == 0) {
            return;
        }

        float angleBase = ((timeOfDay + partialTicks) / 24000f) * 6.2831855f;
        float rot0 = rotate0 ? angleBase * speed0 : 0f;
        float rot1 = rotate1 ? angleBase * speed1 : 0f;

        boolean wasCull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        boolean wasFog = GL11.glIsEnabled(GL11.GL_FOG);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_FOG);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glDepthMask(false);
        GL11.glDepthFunc(GL11.GL_LEQUAL);

        GL20.glUseProgram(programId);
        GL20.glUniform1f(uAlpha0, alpha0);
        GL20.glUniform1f(uAlpha1, alpha1);
        GL20.glUniform1i(uBlend1, blend1);
        GL20.glUniform1f(uRot0, rot0);
        GL20.glUniform1f(uRot1, rot1);

        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, tex0);
        if (alpha1 > 0.001f && tex1 != 0) {
            GL13.glActiveTexture(GL13.GL_TEXTURE1);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, tex1);
        }

        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vboId);
        GL13.glClientActiveTexture(GL13.GL_TEXTURE0);
        GL11.glEnableClientState(GL11.GL_VERTEX_ARRAY);
        GL11.glEnableClientState(GL11.GL_TEXTURE_COORD_ARRAY);
        GL11.glVertexPointer(3, GL11.GL_FLOAT, 20, 0L);
        GL11.glTexCoordPointer(2, GL11.GL_FLOAT, 20, 12L);
        GL11.glDrawArrays(GL11.GL_QUADS, 0, 24);
        GL11.glDisableClientState(GL11.GL_TEXTURE_COORD_ARRAY);
        GL11.glDisableClientState(GL11.GL_VERTEX_ARRAY);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);

        GL13.glActiveTexture(GL13.GL_TEXTURE1);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL20.glUseProgram(0);

        GL11.glDepthFunc(GL11.GL_LESS);
        GL11.glDepthMask(true);
        if (wasFog) {
            GL11.glEnable(GL11.GL_FOG);
        }
        if (wasCull) {
            GL11.glEnable(GL11.GL_CULL_FACE);
        }
    }
}
