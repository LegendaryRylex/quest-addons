package dev.rylex.questaddons.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.TextureUtil;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.server.packs.resources.ResourceManager;
import org.lwjgl.opengl.GL11C;
import org.lwjgl.opengl.GL14C;
import org.lwjgl.opengl.GL30C;

public final class SmoothTexture extends AbstractTexture {
    private static final float SHARPER_MIPS = -0.5F;

    private final NativeImage pixels;

    public SmoothTexture(int width, int height) {
        pixels = new NativeImage(width, height, true);
        TextureUtil.prepareImage(getId(), SmoothPixels.mipLevels(width, height), width, height);
        GlStateManager._texParameter(GL11C.GL_TEXTURE_2D, GL14C.GL_TEXTURE_LOD_BIAS, SHARPER_MIPS);
    }

    public void upload(int[] argb) {
        int width = pixels.getWidth();
        int height = pixels.getHeight();
        if (argb.length < width * height) {
            return;
        }
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                pixels.setPixelRGBA(x, y, SmoothPixels.premultipliedAbgr(argb[y * width + x]));
            }
        }
        bind();
        pixels.upload(0, 0, 0, 0, 0, width, height, true, true, true, false);
        GL30C.glGenerateMipmap(GL11C.GL_TEXTURE_2D);
    }

    @Override
    public void load(ResourceManager resourceManager) {}

    @Override
    public void close() {
        pixels.close();
        releaseId();
    }
}
