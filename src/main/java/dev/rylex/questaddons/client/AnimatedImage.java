package dev.rylex.questaddons.client;

import dev.ftb.mods.ftblibrary.client.gui.widget.AnimatedImageWidget;
import dev.ftb.mods.ftblibrary.client.gui.widget.Panel;
import dev.ftb.mods.ftblibrary.client.icon.IconHelper;
import dev.ftb.mods.ftblibrary.icon.Icon;
import dev.ftb.mods.ftblibrary.icon.WebPIcon;
import java.util.Objects;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.jetbrains.annotations.Nullable;

public final class AnimatedImage {
    private @Nullable AnimatedImageWidget widget;

    public void draw(Panel parent, GuiGraphicsExtractor graphics, Icon<?> icon, int x, int y, int width, int height) {
        if (!(icon instanceof WebPIcon webp)) {
            release();
            IconHelper.renderIcon(icon, graphics, x, y, width, height);
            return;
        }
        if (widget == null || !matches(widget.getIcon(), webp)) {
            release();
            widget = new AnimatedImageWidget(parent, webp);
        }
        widget.draw(graphics, parent.getGui().getTheme(), x, y, width, height);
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
