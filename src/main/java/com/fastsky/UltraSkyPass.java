package com.fastsky;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;

public final class UltraSkyPass {
    private static int cachedTick = Integer.MIN_VALUE;
    private static int tex0, tex1, blend1;
    private static float alpha0, alpha1;
    private static float rot0, rot1;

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
            float angleBase = ((timeOfDay + partialTicks) / 24000f) * 6.2831855f;
            for (SkyPackLoader.SkyLayer layer : layers) {
                float a = layer.alphaAt(timeOfDay);
                if (a <= 0.001f) {
                    continue;
                }
                if (tex0 == 0) {
                    tex0 = layer.textureId;
                    alpha0 = a;
                    rot0 = layer.rotate ? angleBase * layer.speed : 0f;
                } else {
                    tex1 = layer.textureId;
                    alpha1 = a;
                    blend1 = layer.blendMode;
                    rot1 = layer.rotate ? angleBase * layer.speed : 0f;
                    break;
                }
            }
        }
        if (tex0 == 0) {
            return;
        }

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
        GL20.glEnableVertexAttribArray(0);
        GL20.glVertexAttribPointer(0, 3, GL11.GL_FLOAT, false, 20, 0L);
        GL20.glEnableVertexAttribArray(1);
        GL20.glVertexAttribPointer(1, 2, GL11.GL_FLOAT, false, 20, 12L);
        GL11.glDrawArrays(GL11.GL_QUADS, 0, 24);
        GL20.glDisableVertexAttribArray(1);
        GL20.glDisableVertexAttribArray(0);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);

        GL13.glActiveTexture(GL13.GL_TEXTURE1);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL20.glUseProgram(0);

        GL11.glDepthFunc(GL11.GL_LESS);
        GL11.glDepthMask(true);
    }
}
