package dev.rylex.questaddons.client;

import dev.ftb.mods.ftblibrary.icon.Color4I;
import dev.ftb.mods.ftblibrary.icon.Icon;
import net.minecraft.client.gui.GuiGraphics;

public final class DividerIcon extends Icon {
    private static final Color4I RULER = Color4I.rgb(0xC8C8C8);
    private static final Color4I GEM = Color4I.rgb(0xE6B428);
    private static final Color4I GEM_SHADE = Color4I.rgb(0x9C7414);

    @Override
    public void draw(GuiGraphics graphics, int x, int y, int w, int h) {
        int radius = Math.max(2, Math.min(w, h) / 4);
        int centerX = x + w / 2;
        int centerY = y + h / 2;
        int gap = radius + 2;
        RULER.draw(graphics, x, centerY, Math.max(0, centerX - gap - x), 1);
        RULER.draw(graphics, centerX + gap + 1, centerY, Math.max(0, x + w - centerX - gap - 1), 1);
        for (int dy = -radius; dy <= radius; dy++) {
            int half = radius - Math.abs(dy);
            (dy > 0 ? GEM_SHADE : GEM).draw(graphics, centerX - half, centerY + dy, half * 2 + 1, 1);
        }
    }
}
