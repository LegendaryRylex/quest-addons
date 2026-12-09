package dev.rylex.questaddons.client;

import dev.ftb.mods.ftblibrary.client.gui.input.MouseButton;
import dev.ftb.mods.ftblibrary.client.gui.theme.Theme;
import dev.ftb.mods.ftblibrary.client.gui.widget.Panel;
import dev.ftb.mods.ftblibrary.client.icon.IconHelper;
import dev.ftb.mods.ftblibrary.icon.Icons;
import dev.ftb.mods.ftblibrary.util.TooltipList;
import dev.ftb.mods.ftbquests.client.gui.quests.QuestScreen;
import dev.ftb.mods.ftbquests.client.gui.quests.TabButton;
import dev.ftb.mods.ftbquests.quest.theme.property.ThemeProperties;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

public class SplitTabButton extends TabButton {
    public SplitTabButton(Panel panel) {
        super(panel, Component.translatable("questaddons.gui.split_view"), Icons.EXPAND);
    }

    @Override
    public void onClicked(MouseButton button) {
        playClickSound();
        if (getGui() instanceof QuestScreen screen) {
            SplitView.toggle(screen, button.isRight() ? SplitOrientation.STACKED : SplitOrientation.SIDE_BY_SIDE);
        }
    }

    @Override
    public void draw(GuiGraphicsExtractor graphics, Theme theme, int x, int y, int w, int h) {
        if (SplitView.isOpen() && !isMouseOver()) {
            IconHelper.renderIcon(ThemeProperties.WIDGET_BACKGROUND.get(), graphics, x + 1, y, w - 2, h);
        }
        super.draw(graphics, theme, x, y, w, h);
    }

    @Override
    public void addMouseOverText(TooltipList list) {
        list.add(Component.translatable("questaddons.gui.split_view"));
        list.add(Component.translatable("questaddons.gui.split_view.open").withStyle(ChatFormatting.GRAY));
        QuestAddonsKeys.hint(QuestAddonsKeys.SPLIT_VIEW).ifPresent(list::add);
        list.add(Component.translatable("questaddons.gui.split_view.stack").withStyle(ChatFormatting.GRAY));
        QuestAddonsKeys.hint(QuestAddonsKeys.SPLIT_VIEW_STACKED).ifPresent(list::add);
        list.add(Component.translatable("questaddons.gui.split_view.close").withStyle(ChatFormatting.GRAY));
    }
}
