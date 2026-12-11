package dev.rylex.questaddons.client.theme.ui;

import dev.ftb.mods.ftblibrary.client.gui.input.MouseButton;
import dev.ftb.mods.ftblibrary.client.gui.theme.Theme;
import dev.ftb.mods.ftblibrary.client.gui.widget.Panel;
import dev.ftb.mods.ftblibrary.client.gui.widget.Widget;
import dev.ftb.mods.ftblibrary.client.icon.IconHelper;
import dev.ftb.mods.ftblibrary.icon.Icon;
import dev.ftb.mods.ftblibrary.util.TooltipList;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

public class FlatButton extends Widget {
    public enum Style {
        NORMAL,
        PRIMARY,
        GHOST,
        DANGER
    }

    private Supplier<Component> label;

    @Nullable
    private Icon icon;

    private Style style = Style.NORMAL;
    private BiConsumer<FlatButton, MouseButton> action;
    private BooleanSupplier enabled = () -> true;
    private BooleanSupplier active = () -> false;

    @Nullable
    private Consumer<TooltipList> tooltip;

    public FlatButton(Panel parent, Component label, BiConsumer<FlatButton, MouseButton> action) {
        super(parent);
        this.label = () -> label;
        this.action = action;
    }

    public static FlatButton of(Panel parent, Component label, Runnable action) {
        return new FlatButton(parent, label, (button, mouse) -> {
            if (mouse.isLeft()) {
                action.run();
            }
        });
    }

    public FlatButton label(Supplier<Component> label) {
        this.label = label;
        return this;
    }

    public FlatButton icon(Icon icon) {
        this.icon = icon;
        return this;
    }

    public FlatButton style(Style style) {
        this.style = style;
        return this;
    }

    public FlatButton enabledWhen(BooleanSupplier enabled) {
        this.enabled = enabled;
        return this;
    }

    public FlatButton activeWhen(BooleanSupplier active) {
        this.active = active;
        return this;
    }

    public FlatButton tooltip(Consumer<TooltipList> tooltip) {
        this.tooltip = tooltip;
        return this;
    }

    public FlatButton tooltip(Component... lines) {
        this.tooltip = list -> {
            for (Component line : lines) {
                list.add(line);
            }
        };
        return this;
    }

    public boolean usable() {
        return enabled.getAsBoolean();
    }

    public int preferredWidth(Theme theme) {
        Component text = label.get();
        int textWidth = text.getString().isEmpty() ? 0 : theme.getStringWidth(text);
        int iconWidth = icon == null ? 0 : 10 + (textWidth > 0 ? 3 : 0);
        return textWidth + iconWidth + 10;
    }

    @Override
    public boolean mousePressed(MouseButton button) {
        if (!isMouseOver()) {
            return false;
        }
        if (usable()) {
            playClickSound();
            action.accept(this, button);
        }
        return true;
    }

    @Override
    public void draw(GuiGraphicsExtractor graphics, Theme theme, int x, int y, int w, int h) {
        boolean usable = usable();
        boolean hovered = usable && isMouseOver();
        boolean on = active.getAsBoolean();
        int fill =
                switch (style) {
                    case PRIMARY -> usable ? (hovered ? 0xFF6CB5FF : Ui.ACCENT_DARK) : Ui.RAISED;
                    case DANGER -> hovered ? 0xFF8A2E2E : 0xFF5A2323;
                    case GHOST -> hovered ? Ui.HOVER : 0;
                    case NORMAL -> hovered ? 0xFF323741 : Ui.RAISED;
                };
        if (on) {
            fill = Ui.SELECTED;
        }
        if (fill != 0) {
            Ui.fill(graphics, x, y, w, h, fill);
        }
        if (style != Style.GHOST || on) {
            Ui.outline(graphics, x, y, w, h, on ? Ui.ACCENT : Ui.LINE);
        }
        int color = !usable ? Ui.FAINT : style == Style.PRIMARY ? 0xFFFFFFFF : on ? Ui.ACCENT : Ui.TEXT;
        Component text = label.get();
        int textWidth = text.getString().isEmpty() ? 0 : theme.getStringWidth(text);
        int content = textWidth + (icon == null ? 0 : 8 + (textWidth > 0 ? 3 : 0));
        int cx = x + Math.max(3, (w - content) / 2);
        if (icon != null) {
            IconHelper.renderIcon(icon, graphics, cx, y + (h - 8) / 2, 8, 8);
            cx += 8 + (textWidth > 0 ? 3 : 0);
        }
        if (textWidth > 0) {
            Ui.textFit(graphics, theme, text, cx, y + (h - 8) / 2, x + w - cx - 2, color);
        }
    }

    @Override
    public void addMouseOverText(TooltipList list) {
        if (tooltip != null) {
            tooltip.accept(list);
        } else if (icon != null && !label.get().getString().isEmpty()) {
            list.add(label.get());
        }
    }
}
