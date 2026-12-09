package dev.rylex.questaddons.client.review;

import net.minecraft.client.gui.GuiGraphicsExtractor;

final class ReviewIcons {
    @FunctionalInterface
    interface Icon {
        void draw(GuiGraphicsExtractor graphics, int x, int y, int color);
    }

    private ReviewIcons() {}

    static void previous(GuiGraphicsExtractor graphics, int x, int y, int color) {
        graphics.fill(x + 1, y, x + 2, y + 8, color);
        for (int i = 0; i < 4; i++) {
            graphics.fill(x + 3 + i, y + 3 - i, x + 4 + i, y + 5 + i, color);
        }
    }

    static void next(GuiGraphicsExtractor graphics, int x, int y, int color) {
        for (int i = 0; i < 4; i++) {
            graphics.fill(x + 1 + i, y + i, x + 2 + i, y + 8 - i, color);
        }
        graphics.fill(x + 6, y, x + 7, y + 8, color);
    }

    static void play(GuiGraphicsExtractor graphics, int x, int y, int color) {
        for (int i = 0; i < 4; i++) {
            graphics.fill(x + 2 + i, y + i, x + 3 + i, y + 8 - i, color);
        }
    }

    static void pause(GuiGraphicsExtractor graphics, int x, int y, int color) {
        graphics.fill(x + 1, y, x + 3, y + 8, color);
        graphics.fill(x + 5, y, x + 7, y + 8, color);
    }

    static void list(GuiGraphicsExtractor graphics, int x, int y, int color) {
        for (int row = 0; row < 3; row++) {
            graphics.fill(x, y + 1 + row * 3, x + 1, y + 2 + row * 3, color);
            graphics.fill(x + 2, y + 1 + row * 3, x + 8, y + 2 + row * 3, color);
        }
    }

    static void pin(GuiGraphicsExtractor graphics, int x, int y, int color) {
        graphics.fill(x + 2, y, x + 6, y + 1, color);
        graphics.fill(x + 3, y + 1, x + 5, y + 4, color);
        graphics.fill(x + 1, y + 4, x + 7, y + 5, color);
        graphics.fill(x + 3, y + 5, x + 5, y + 6, color);
        graphics.fill(x + 3, y + 6, x + 4, y + 8, color);
    }

    static void close(GuiGraphicsExtractor graphics, int x, int y, int color) {
        for (int i = 0; i < 7; i++) {
            graphics.fill(x + i, y + i, x + i + 2, y + i + 1, color);
            graphics.fill(x + 6 - i, y + i, x + 8 - i, y + i + 1, color);
        }
        graphics.fill(x, y + 7, x + 2, y + 8, color);
        graphics.fill(x + 6, y + 7, x + 8, y + 8, color);
    }
}
