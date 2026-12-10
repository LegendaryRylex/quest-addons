package dev.rylex.questaddons.client;

import dev.ftb.mods.ftblibrary.client.icon.IconHelper;
import dev.ftb.mods.ftblibrary.client.icon.IconRenderer;
import dev.ftb.mods.ftblibrary.icon.Color4I;
import dev.ftb.mods.ftblibrary.icon.Icon;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class DividerIcon extends Icon<DividerIcon> {
    private static final Color4I RULER = Color4I.rgb(0xC8C8C8);
    private static final Color4I GEM = Color4I.rgb(0xE6B428);
    private static final Color4I GEM_SHADE = Color4I.rgb(0x9C7414);

    @Override
    public IconRenderer<DividerIcon> getRenderer() {
        return (icon, graphics, x, y, w, h) -> render(graphics, x, y, w, h);
    }

    private static void render(GuiGraphicsExtractor graphics, int x, int y, int w, int h) {
        int radius = Math.max(2, Math.min(w, h) / 4);
        int centerX = x + w / 2;
        int centerY = y + h / 2;
        int gap = radius + 2;
        IconHelper.renderIcon(RULER, graphics, x, centerY, Math.max(0, centerX - gap - x), 1);
        IconHelper.renderIcon(RULER, graphics, centerX + gap + 1, centerY, Math.max(0, x + w - centerX - gap - 1), 1);
        for (int dy = -radius; dy <= radius; dy++) {
            int half = radius - Math.abs(dy);
            IconHelper.renderIcon((dy > 0 ? GEM_SHADE : GEM), graphics, centerX - half, centerY + dy, half * 2 + 1, 1);
        }
    }
}
