package dev.rylex.questaddons.client;

import dev.ftb.mods.ftblibrary.icon.Icon;
import dev.ftb.mods.ftblibrary.icon.WebPIcon;
import dev.ftb.mods.ftblibrary.ui.AnimatedImageWidget;
import dev.ftb.mods.ftblibrary.ui.Panel;
import dev.ftb.mods.ftblibrary.ui.Theme;
import java.util.Objects;
import net.minecraft.client.gui.GuiGraphics;
import org.jetbrains.annotations.Nullable;

public final class AnimatedImage {
    private @Nullable AnimatedImageWidget widget;

    public void draw(Panel parent, GuiGraphics graphics, Icon icon, int x, int y, int width, int height) {
        if (!(icon instanceof WebPIcon webp)) {
            release();
            icon.draw(graphics, x, y, width, height);
            return;
        }
        if (widget == null || !matches(widget.getIcon(), webp)) {
            release();
            widget = new AnimatedImageWidget(parent, webp);
        }
        widget.draw(graphics, Theme.DEFAULT, x, y, width, height);
    }

    public void release() {
        if (widget != null) {
            widget.release();
            widget = null;
        }
    }

    private static boolean matches(WebPIcon current, WebPIcon next) {
        return current.equals(next) && Objects.equals(current.uri, next.uri) && current.color.equals(next.color);
    }
}
