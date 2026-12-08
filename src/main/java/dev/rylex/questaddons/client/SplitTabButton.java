package dev.rylex.questaddons.client;

import dev.ftb.mods.ftblibrary.icon.Icons;
import dev.ftb.mods.ftblibrary.ui.Panel;
import dev.ftb.mods.ftblibrary.ui.input.MouseButton;
import dev.ftb.mods.ftblibrary.util.TooltipList;
import dev.ftb.mods.ftbquests.client.gui.quests.QuestScreen;
import dev.ftb.mods.ftbquests.client.gui.quests.TabButton;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

public class SplitTabButton extends TabButton {
    public SplitTabButton(Panel panel) {
        super(panel, Component.translatable("questaddons.gui.split_view"), Icons.MAP);
    }

    @Override
    public void onClicked(MouseButton button) {
        if (getGui() instanceof QuestScreen screen && (button.isLeft() || button.isRight())) {
            playClickSound();
            SplitView.toggle(screen, button.isRight() ? SplitOrientation.STACKED : SplitOrientation.SIDE_BY_SIDE);
        }
    }

    @Override
    public void addMouseOverText(TooltipList list) {
        list.add(Component.translatable("questaddons.gui.split_view"));
        list.add(Component.translatable("questaddons.gui.split_view.tooltip").withStyle(ChatFormatting.GRAY));
        QuestAddonsKeys.hint(QuestAddonsKeys.SPLIT_VIEW).ifPresent(list::add);
        list.add(Component.translatable("questaddons.gui.split_view.tooltip.stacked")
                .withStyle(ChatFormatting.GRAY));
        QuestAddonsKeys.hint(QuestAddonsKeys.SPLIT_VIEW_STACKED).ifPresent(list::add);
        list.add(Component.translatable("questaddons.gui.split_view.tooltip.close")
                .withStyle(ChatFormatting.GRAY));
    }
}
