package dev.rylex.questaddons.client;

import dev.ftb.mods.ftblibrary.client.icon.IconHelper;
import dev.ftb.mods.ftblibrary.client.icon.webp.WebPCache;
import dev.ftb.mods.ftblibrary.icon.WebPIcon;
import dev.ftb.mods.ftblibrary.icon.webp.WebPAnimation;
import dev.ftb.mods.ftblibrary.icon.webp.WebPFrameData;
import dev.ftb.mods.ftblibrary.icon.webp.WebPPlayer;
import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.client.resources.metadata.texture.TextureMetadataSection;
import net.minecraft.server.packs.resources.Resource;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3x2f;

public final class SmoothImage {
    private static final long IDLE_NANOS = 15_000_000_000L;
    private static final Set<SmoothImage> LIVE = new HashSet<>();

    private final WebPIcon icon;
    private @Nullable WebPAnimation animation;
    private @Nullable WebPPlayer player;
    private @Nullable SmoothTexture texture;
    private @Nullable WebPFrameData uploaded;
    private boolean ready;
    private long lastDraw;

    public SmoothImage(WebPIcon icon) {
        this.icon = icon;
    }

    public static boolean isRequested(WebPIcon icon) {
        if (icon.uri != null) {
            return false;
        }
        return Minecraft.getInstance()
                .getResourceManager()
                .getResource(icon.texture)
                .map(SmoothImage::hasBlur)
                .orElse(false);
    }

    private static boolean hasBlur(Resource resource) {
        try {
            return resource.metadata()
                    .getSection(TextureMetadataSection.TYPE)
                    .map(TextureMetadataSection::blur)
                    .orElse(false);
        } catch (IOException | RuntimeException e) {
            return false;
        }
    }

    public void draw(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
        WebPAnimation current = WebPCache.get(icon.texture, icon.uri).getAnimation();
        if (current == null) {
            IconHelper.renderIcon(icon, graphics, x, y, width, height);
            return;
        }
        lastDraw = System.nanoTime();
        if (current != animation) {
            release();
            open(current);
        }
        advance();
        if (!ready || texture == null) {
            IconHelper.renderIcon(icon, graphics, x, y, width, height);
            return;
        }
        drawQuad(graphics, texture, x, y, width, height);
    }

    private void open(WebPAnimation current) {
        animation = current;
        texture = new SmoothTexture(current.getWidth(), current.getHeight());
        LIVE.add(this);
        if (current.isAnimated()) {
            player = WebPPlayer.forAnimation(current);
            return;
        }
        try {
            texture.upload(current.decodeFirstFrame());
            ready = true;
        } catch (IOException e) {
            ready = false;
        }
    }

    private void advance() {
        if (player == null || texture == null) {
            return;
        }
        WebPFrameData frame = player.update(lastDraw);
        if (frame != null && frame != uploaded) {
            texture.upload(frame.argb());
            uploaded = frame;
            ready = true;
        }
    }

    private void drawQuad(GuiGraphicsExtractor graphics, SmoothTexture source, int x, int y, int width, int height) {
        graphics.submitGuiElementRenderState(new BlitRenderState(
                RenderPipelines.GUI_TEXTURED_PREMULTIPLIED_ALPHA,
                TextureSetup.singleTexture(source.getTextureView(), source.getSampler()),
                new Matrix3x2f(graphics.pose()),
                x,
                y,
                x + width,
                y + height,
                icon.minU,
                icon.maxU,
                icon.minV,
                icon.maxV,
                SmoothPixels.premultiplied(icon.color.rgba()),
                graphics.peekScissorStack()));
    }

    public void release() {
        LIVE.remove(this);
        if (player != null) {
            player.close();
            player = null;
        }
        if (texture != null) {
            texture.close();
            texture = null;
        }
        animation = null;
        uploaded = null;
        ready = false;
    }

    public static void releaseIdle() {
        if (LIVE.isEmpty()) {
            return;
        }
        long now = System.nanoTime();
        for (SmoothImage image : List.copyOf(LIVE)) {
            if (now - image.lastDraw > IDLE_NANOS) {
                image.release();
            }
        }
    }
}
