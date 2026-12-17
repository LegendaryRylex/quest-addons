package dev.rylex.questaddons.client.theme.ui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.rylex.questaddons.client.DesignPicker;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

public record LinePreview(ResourceLocation texture) implements DesignPicker.Preview {
    private static final int HEIGHT = 32;
    private static final int WHITE = 0xFFFFFFFF;

    @Override
    public int height() {
        return HEIGHT;
    }

    @Override
    public void draw(GuiGraphics graphics, int x, int y, int w, int h) {
        int line = Math.min(h, HEIGHT);
        draw(graphics, texture, x, y + (h - line) / 2, w, line, WHITE, 1);
    }

    static void draw(
            GuiGraphics graphics, ResourceLocation texture, int x, int y, int w, int h, int argb, double speed) {
        float u0 = -(float) (Util.getMillis() / 1000.0 * speed % 1.0);
        float u1 = u0 + w / (float) h;
        Matrix4f matrix = graphics.pose().last().pose();
        RenderSystem.setShaderTexture(0, texture);
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.enableBlend();
        BufferBuilder buffer =
                Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        buffer.addVertex(matrix, x, y, 0).setUv(u0, 0).setColor(argb);
        buffer.addVertex(matrix, x, y + h, 0).setUv(u0, 1).setColor(argb);
        buffer.addVertex(matrix, x + w, y + h, 0).setUv(u1, 1).setColor(argb);
        buffer.addVertex(matrix, x + w, y, 0).setUv(u1, 0).setColor(argb);
        BufferUploader.drawWithShader(buffer.buildOrThrow());
    }
}
