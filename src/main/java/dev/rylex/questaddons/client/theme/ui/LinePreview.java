package dev.rylex.questaddons.client.theme.ui;

import dev.rylex.questaddons.client.DesignPicker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;

public record LinePreview(Identifier texture) implements DesignPicker.Preview {
    private static final int HEIGHT = 32;
    private static final int WHITE = 0xFFFFFFFF;

    @Override
    public int height() {
        return HEIGHT;
    }

    @Override
    public void draw(GuiGraphicsExtractor graphics, int x, int y, int w, int h) {
        int line = Math.min(h, HEIGHT);
        draw(graphics, texture, x, y + (h - line) / 2, w, line, WHITE, 1);
    }

    static void draw(
            GuiGraphicsExtractor graphics, Identifier texture, int x, int y, int w, int h, int argb, double speed) {
        float u0 = -(float) (Util.getMillis() / 1000.0 * speed % 1.0);
        float u1 = u0 + w / (float) h;
        QuadRender.scrolling(graphics, texture, x, y, w, h, u0, u1, argb);
    }
}
