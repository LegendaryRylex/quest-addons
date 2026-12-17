package dev.rylex.questaddons.client.theme;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.TextureUtil;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.Tickable;
import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.client.resources.metadata.texture.TextureMetadataSection;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.jetbrains.annotations.Nullable;

final class AnimatedThemeTexture extends AbstractTexture implements Tickable {
    private final ResourceLocation location;
    private final boolean moving;
    private @Nullable NativeImage sheet;
    private FrameSize size = new FrameSize(1, 1);
    private AnimationFrames frames = AnimationFrames.still();
    private int ticks;
    private int shown;

    AnimatedThemeTexture(ResourceLocation location, boolean moving) {
        this.location = location;
        this.moving = moving;
    }

    @Override
    public void load(ResourceManager manager) throws IOException {
        Resource resource = manager.getResourceOrThrow(location);
        NativeImage image;
        try (InputStream stream = resource.open()) {
            image = NativeImage.read(stream);
        }
        AnimationMetadataSection animation = resource.metadata()
                .getSection(AnimationMetadataSection.SERIALIZER)
                .orElse(AnimationMetadataSection.EMPTY);
        TextureMetadataSection texture = resource.metadata()
                .getSection(TextureMetadataSection.SERIALIZER)
                .orElse(new TextureMetadataSection(false, false));
        closeSheet();
        sheet = image;
        size = animation == AnimationMetadataSection.EMPTY
                ? new FrameSize(image.getWidth(), image.getHeight())
                : animation.calculateFrameSize(image.getWidth(), image.getHeight());
        int columns = Math.max(1, image.getWidth() / size.width());
        int rows = Math.max(1, image.getHeight() / size.height());
        List<AnimationFrames.Frame> listed = new ArrayList<>();
        animation.forEachFrame((index, time) -> listed.add(new AnimationFrames.Frame(index, time)));
        frames = AnimationFrames.of(listed, columns * rows, animation.getDefaultFrameTime());
        ticks = 0;
        blur = texture.isBlur();
        TextureUtil.prepareImage(getId(), size.width(), size.height());
        upload(moving ? frames.at(0) : 0, texture.isClamp());
    }

    @Override
    public void tick() {
        if (!moving || frames.duration() <= 1 || Minecraft.getInstance().screen == null) {
            return;
        }
        ticks = (ticks + 1) % frames.duration();
        int next = frames.at(ticks);
        if (next != shown) {
            bind();
            upload(next, false);
        }
    }

    private void upload(int frame, boolean clamp) {
        if (sheet == null) {
            return;
        }
        shown = frame;
        int columns = Math.max(1, sheet.getWidth() / size.width());
        int x = frame % columns * size.width();
        int y = frame / columns * size.height();
        bind();
        sheet.upload(0, 0, 0, x, y, size.width(), size.height(), blur, clamp, false, false);
    }

    private void closeSheet() {
        if (sheet != null) {
            sheet.close();
            sheet = null;
        }
    }

    @Override
    public void close() {
        closeSheet();
    }
}
