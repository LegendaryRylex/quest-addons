package dev.rylex.questaddons.client.theme.ui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.ftb.mods.ftblibrary.ui.Theme;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import org.joml.Matrix4f;

public final class Ui {
    public static final int BACKGROUND = 0xF5121417;
    public static final int SURFACE = 0xFF1B1E23;
    public static final int RAISED = 0xFF252930;
    public static final int LINE = 0xFF353A42;
    public static final int TEXT = 0xFFEDEFF2;
    public static final int MUTED = 0xFFA9AFB7;
    public static final int FAINT = 0xFF7D838B;
    public static final int ACCENT = 0xFF5AA9FF;
    public static final int ACCENT_DARK = 0xFF2F6FB8;
    public static final int CHANGED = 0xFFFFB84D;
    public static final int WARN = 0xFFFF7A7A;
    public static final int GOOD = 0xFF73D07C;
    public static final int HOVER = 0x1CFFFFFF;
    public static final int PRESSED = 0x30FFFFFF;
    public static final int FIELD = 0xFF0B0C0E;
    public static final int SELECTED = 0x2A5AA9FF;

    private Ui() {}

    public static void fill(GuiGraphics graphics, int x, int y, int w, int h, int argb) {
        if (w > 0 && h > 0) {
            graphics.fill(x, y, x + w, y + h, argb);
        }
    }

    public static void outline(GuiGraphics graphics, int x, int y, int w, int h, int argb) {
        fill(graphics, x, y, w, 1, argb);
        fill(graphics, x, y + h - 1, w, 1, argb);
        fill(graphics, x, y + 1, 1, h - 2, argb);
        fill(graphics, x + w - 1, y + 1, 1, h - 2, argb);
    }

    public static void checker(GuiGraphics graphics, int x, int y, int w, int h) {
        fill(graphics, x, y, w, h, 0xFF9A9A9A);
        int size = 4;
        for (int cy = 0; cy < h; cy += size) {
            for (int cx = (cy / size) % 2 == 0 ? 0 : size; cx < w; cx += size * 2) {
                fill(graphics, x + cx, y + cy, Math.min(size, w - cx), Math.min(size, h - cy), 0xFFCFCFCF);
            }
        }
    }

    public static void swatch(GuiGraphics graphics, int x, int y, int w, int h, int argb) {
        checker(graphics, x + 1, y + 1, w - 2, h - 2);
        fill(graphics, x + 1, y + 1, w - 2, h - 2, argb);
        outline(graphics, x, y, w, h, 0xFF000000);
    }

    public static void gradient(GuiGraphics graphics, int x, int y, int w, int h, int tl, int tr, int bl, int br) {
        Matrix4f matrix = graphics.pose().last().pose();
        RenderSystem.enableBlend();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder buffer =
                Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        buffer.addVertex(matrix, x, y, 0).setColor(tl);
        buffer.addVertex(matrix, x, y + h, 0).setColor(bl);
        buffer.addVertex(matrix, x + w, y + h, 0).setColor(br);
        buffer.addVertex(matrix, x + w, y, 0).setColor(tr);
        BufferUploader.drawWithShader(buffer.buildOrThrow());
    }

    public static int text(GuiGraphics graphics, Theme theme, Object text, int x, int y, int argb) {
        return theme.drawString(graphics, text, x, y, dev.ftb.mods.ftblibrary.icon.Color4I.rgba(argb), 0);
    }

    public static void textFit(
            GuiGraphics graphics, Theme theme, Component text, int x, int y, int maxWidth, int argb) {
        if (maxWidth <= 0) {
            return;
        }
        FormattedText shown = theme.getStringWidth(text) > maxWidth
                ? FormattedText.composite(
                        theme.trimStringToWidth(text, maxWidth - theme.getStringWidth("...")), FormattedText.of("..."))
                : text;
        text(graphics, theme, shown, x, y, argb);
    }

    public static void textRight(GuiGraphics graphics, Theme theme, Object text, int right, int y, int argb) {
        int width = text instanceof FormattedText formatted
                ? theme.getStringWidth(formatted)
                : theme.getStringWidth(String.valueOf(text));
        text(graphics, theme, text, right - width, y, argb);
    }

    public static void textCentered(GuiGraphics graphics, Theme theme, Object text, int x, int y, int w, int argb) {
        int width = text instanceof FormattedText formatted
                ? theme.getStringWidth(formatted)
                : theme.getStringWidth(String.valueOf(text));
        text(graphics, theme, text, x + (w - width) / 2, y, argb);
    }

    public static void chevron(GuiGraphics graphics, int x, int y, boolean open, int argb) {
        if (open) {
            fill(graphics, x, y + 1, 5, 1, argb);
            fill(graphics, x + 1, y + 2, 3, 1, argb);
            fill(graphics, x + 2, y + 3, 1, 1, argb);
        } else {
            fill(graphics, x + 1, y, 1, 5, argb);
            fill(graphics, x + 2, y + 1, 1, 3, argb);
            fill(graphics, x + 3, y + 2, 1, 1, argb);
        }
    }

    public static int dim(int argb, float factor) {
        int a = argb >>> 24;
        return (Math.round(a * factor) << 24) | (argb & 0xFFFFFF);
    }
}
