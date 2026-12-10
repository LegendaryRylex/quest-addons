package dev.rylex.questaddons.client;

import dev.ftb.mods.ftblibrary.client.gui.theme.Theme;
import dev.ftb.mods.ftblibrary.client.gui.widget.Panel;
import dev.ftb.mods.ftblibrary.client.gui.widget.Widget;
import java.util.Optional;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

public record DescriptionDivider(DividerTag tag) {
    public static Optional<DescriptionDivider> parse(String raw) {
        return DividerTag.parse(raw).map(DescriptionDivider::new);
    }

    public DividerRender render() {
        return DividerRender.of(tag);
    }

    public static Optional<DescriptionDivider> parse(Component line) {
        return parse(line.getString());
    }

    public Widget createWidget(Panel parent) {
        return new DividerWidget(parent, this);
    }

    private static final class DividerWidget extends Widget {
        private final DescriptionDivider divider;

        private DividerWidget(Panel parent, DescriptionDivider divider) {
            super(parent);
            this.divider = divider;
            setSize(parent.width, divider.render().height());
        }

        @Override
        public void draw(GuiGraphicsExtractor graphics, Theme theme, int x, int y, int w, int h) {
            divider.render().draw(graphics, x, y, w, h);
        }
    }
}
