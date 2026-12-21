package com.fastsky;

import java.awt.image.BufferedImage;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL30;

public final class FastSkyTextureUploader {
    public static int upload3x2(BufferedImage img) {
        int w = img.getWidth();
        int h = img.getHeight();
        int[] argb = new int[w * h];
        img.getRGB(0, 0, w, h, argb, 0, w);

        boolean opaque = true;
        for (int p : argb) {
            if (((p >>> 24) & 0xFF) != 255) {
                opaque = false;
                break;
            }
        }

        int bpp = opaque ? 3 : 4;
        ByteBuffer buf = ByteBuffer.allocateDirect(w * h * bpp).order(ByteOrder.nativeOrder());
        for (int p : argb) {
            buf.put((byte) ((p >>> 16) & 0xFF));
            buf.put((byte) ((p >>> 8) & 0xFF));
            buf.put((byte) (p & 0xFF));
            if (!opaque) {
                buf.put((byte) ((p >>> 24) & 0xFF));
            }
        }
        buf.flip();

        int texId = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texId);
        GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 1);
        GL11.glTexImage2D(
            GL11.GL_TEXTURE_2D,
            0,
            opaque ? GL11.GL_RGB8 : GL11.GL_RGBA8,
            w,
            h,
            0,
            opaque ? GL11.GL_RGB : GL11.GL_RGBA,
            GL11.GL_UNSIGNED_BYTE,
            buf
        );
        GL30.glGenerateMipmap(GL11.GL_TEXTURE_2D);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR_MIPMAP_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);
        return texId;
    }
}
