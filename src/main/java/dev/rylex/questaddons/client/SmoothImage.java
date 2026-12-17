package dev.rylex.questaddons.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.ftb.mods.ftblibrary.icon.Color4I;
import dev.ftb.mods.ftblibrary.icon.WebPIcon;
import dev.ftb.mods.ftblibrary.icon.webp.WebPAnimation;
import dev.ftb.mods.ftblibrary.icon.webp.WebPFrameData;
import dev.ftb.mods.ftblibrary.icon.webp.WebPPlayer;
import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resources.metadata.texture.TextureMetadataSection;
import net.minecraft.server.packs.resources.Resource;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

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
                    .getSection(TextureMetadataSection.SERIALIZER)
                    .map(TextureMetadataSection::isBlur)
                    .orElse(false);
        } catch (IOException | RuntimeException e) {
            return false;
        }
    }

    public void draw(GuiGraphics graphics, int x, int y, int width, int height) {
        WebPAnimation current = icon.getCacheEntry().getAnimation();
        if (current == null) {
            icon.draw(graphics, x, y, width, height);
            return;
        }
        lastDraw = System.nanoTime();
        if (current != animation) {
            release();
            open(current);
        }
        advance();
        if (!ready || texture == null) {
            icon.draw(graphics, x, y, width, height);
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

    private void drawQuad(GuiGraphics graphics, SmoothTexture source, int x, int y, int width, int height) {
        Color4I tint = icon.color;
        float alpha = tint.alphai() / 255F;
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, source.getId());
        RenderSystem.setShaderColor(
                tint.redi() / 255F * alpha, tint.greeni() / 255F * alpha, tint.bluei() / 255F * alpha, alpha);
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);

        Matrix4f pose = graphics.pose().last().pose();
        BufferBuilder buffer =
                Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        buffer.addVertex(pose, x, y + height, 0).setUv(icon.minU, icon.maxV);
        buffer.addVertex(pose, x + width, y + height, 0).setUv(icon.maxU, icon.maxV);
        buffer.addVertex(pose, x + width, y, 0).setUv(icon.maxU, icon.minV);
        buffer.addVertex(pose, x, y, 0).setUv(icon.minU, icon.minV);
        BufferUploader.drawWithShader(buffer.buildOrThrow());

        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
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
