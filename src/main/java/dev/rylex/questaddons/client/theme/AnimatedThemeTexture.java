package dev.rylex.questaddons.client.theme;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.AddressMode;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.TextureFormat;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.MipmapStrategy;
import net.minecraft.client.renderer.texture.ReloadableTexture;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.client.renderer.texture.TickableTexture;
import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.client.resources.metadata.texture.TextureMetadataSection;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.jetbrains.annotations.Nullable;

final class AnimatedThemeTexture extends ReloadableTexture implements TickableTexture {
    private record Layout(FrameSize size, AnimationFrames frames) {}

    private final boolean moving;
    private @Nullable NativeImage sheet;
    private Layout layout = new Layout(new FrameSize(1, 1), AnimationFrames.still());
    private volatile Layout loaded = layout;
    private int ticks;
    private int shown;

    AnimatedThemeTexture(Identifier location, boolean moving) {
        super(location);
        this.moving = moving;
    }

    @Override
    public TextureContents loadContents(ResourceManager manager) throws IOException {
        Resource resource = manager.getResourceOrThrow(resourceId());
        NativeImage image;
        try (InputStream stream = resource.open()) {
            image = NativeImage.read(stream);
        }
        AnimationMetadataSection animation =
                resource.metadata().getSection(AnimationMetadataSection.TYPE).orElse(null);
        TextureMetadataSection texture = resource.metadata()
                .getSection(TextureMetadataSection.TYPE)
                .orElse(new TextureMetadataSection(false, false, MipmapStrategy.AUTO, 0.0F));
        FrameSize size = animation == null
                ? new FrameSize(image.getWidth(), image.getHeight())
                : animation.calculateFrameSize(image.getWidth(), image.getHeight());
        int columns = Math.max(1, image.getWidth() / size.width());
        int rows = Math.max(1, image.getHeight() / size.height());
        AnimationFrames frames = AnimationFrames.still();
        if (animation != null) {
            int fallback = animation.defaultFrameTime();
            List<AnimationFrames.Frame> listed = new ArrayList<>();
            animation
                    .frames()
                    .ifPresent(list -> list.forEach(
                            frame -> listed.add(new AnimationFrames.Frame(frame.index(), frame.timeOr(fallback)))));
            frames = AnimationFrames.of(listed, columns * rows, fallback);
        }
        loaded = new Layout(size, frames);
        return new TextureContents(image, texture);
    }

    @Override
    public void apply(TextureContents contents) {
        AddressMode mode = contents.clamp() ? AddressMode.CLAMP_TO_EDGE : AddressMode.REPEAT;
        FilterMode filter = contents.blur() ? FilterMode.LINEAR : FilterMode.NEAREST;
        sampler = RenderSystem.getSamplerCache().getSampler(mode, mode, filter, filter, false);
        close();
        layout = loaded;
        sheet = contents.image();
        GpuDevice device = RenderSystem.getDevice();
        texture = device.createTexture(
                resourceId()::toString,
                5,
                TextureFormat.RGBA8,
                layout.size().width(),
                layout.size().height(),
                1,
                1);
        textureView = device.createTextureView(texture);
        ticks = 0;
        upload(moving ? layout.frames().at(0) : 0);
    }

    @Override
    public void tick() {
        if (!moving || layout.frames().duration() <= 1 || Minecraft.getInstance().screen == null) {
            return;
        }
        ticks = (ticks + 1) % layout.frames().duration();
        int next = layout.frames().at(ticks);
        if (next != shown) {
            upload(next);
        }
    }

    private void upload(int frame) {
        if (sheet == null || texture == null) {
            return;
        }
        shown = frame;
        FrameSize size = layout.size();
        int columns = Math.max(1, sheet.getWidth() / size.width());
        int x = frame % columns * size.width();
        int y = frame / columns * size.height();
        RenderSystem.getDevice()
                .createCommandEncoder()
                .writeToTexture(texture, sheet, 0, 0, 0, 0, size.width(), size.height(), x, y);
    }

    @Override
    public void close() {
        if (sheet != null) {
            sheet.close();
            sheet = null;
        }
        super.close();
    }
}
