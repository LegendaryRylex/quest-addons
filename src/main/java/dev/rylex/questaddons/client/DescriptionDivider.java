package dev.rylex.questaddons.client;

import com.mojang.serialization.MapCodec;
import dev.ftb.mods.ftblibrary.ui.Panel;
import dev.ftb.mods.ftblibrary.ui.Theme;
import dev.ftb.mods.ftblibrary.ui.Widget;
import dev.ftb.mods.ftbquests.quest.Quest;
import dev.ftb.mods.ftbquests.util.component.ContentType;
import dev.ftb.mods.ftbquests.util.component.QuestDescriptionLine;
import java.util.Optional;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.HolderLookup;

public record DescriptionDivider(DividerTag tag) implements QuestDescriptionLine {
    private static final ContentType<DescriptionDivider> TYPE =
            new ContentType<>("questaddons:divider", MapCodec.unit(new DescriptionDivider(DividerTag.DEFAULT)));

    public static Optional<DescriptionDivider> parse(String raw) {
        return DividerTag.parse(raw).map(DescriptionDivider::new);
    }

    public DividerRender render() {
        return DividerRender.of(tag);
    }

    @Override
    public ContentType<?> contentType() {
        return TYPE;
    }

    @Override
    public String asBlockComponentJson(HolderLookup.Provider provider) {
        return tag.text();
    }

    @Override
    public Widget createWidget(Panel parent, Quest quest, EditCallback editCallback, boolean forPreview) {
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
        public void draw(GuiGraphics graphics, Theme theme, int x, int y, int w, int h) {
            divider.render().draw(graphics, x, y, w, h);
        }
    }
}
