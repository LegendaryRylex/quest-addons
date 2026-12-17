package dev.rylex.questaddons.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.TextureFormat;
import net.minecraft.client.renderer.texture.AbstractTexture;

public final class SmoothTexture extends AbstractTexture {
    private final NativeImage[] images;
    private final int[][] levels;

    public SmoothTexture(int width, int height) {
        int count = SmoothPixels.mipLevels(width, height) + 1;
        images = new NativeImage[count];
        levels = new int[count][];
        for (int level = 0; level < count; level++) {
            images[level] = new NativeImage(width >> level, height >> level, true);
            levels[level] = new int[(width >> level) * (height >> level)];
        }
        GpuDevice device = RenderSystem.getDevice();
        texture = device.createTexture(
                () -> "Quest Addons smooth image",
                GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING,
                TextureFormat.RGBA8,
                width,
                height,
                1,
                count);
        textureView = device.createTextureView(texture);
        sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR, true);
    }

    public void upload(int[] argb) {
        if (texture == null || argb.length < levels[0].length) {
            return;
        }
        for (int i = 0; i < levels[0].length; i++) {
            levels[0][i] = SmoothPixels.premultipliedAbgr(argb[i]);
        }
        for (int level = 1; level < levels.length; level++) {
            SmoothPixels.halve(
                    levels[level - 1], images[level - 1].getWidth(), levels[level], images[level].getWidth());
        }
        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        for (int level = 0; level < levels.length; level++) {
            NativeImage image = images[level];
            int width = image.getWidth();
            int height = image.getHeight();
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    image.setPixelABGR(x, y, levels[level][y * width + x]);
                }
            }
            encoder.writeToTexture(texture, image, level, 0, 0, 0, width, height, 0, 0);
        }
    }

    @Override
    public void close() {
        for (NativeImage image : images) {
            image.close();
        }
        super.close();
    }
}
