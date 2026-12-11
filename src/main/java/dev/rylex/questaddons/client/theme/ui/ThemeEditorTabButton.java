package dev.rylex.questaddons.client.theme.ui;

import dev.ftb.mods.ftblibrary.client.gui.input.MouseButton;
import dev.ftb.mods.ftblibrary.client.gui.theme.Theme;
import dev.ftb.mods.ftblibrary.client.gui.widget.Panel;
import dev.ftb.mods.ftblibrary.icon.Icons;
import dev.ftb.mods.ftblibrary.util.TooltipList;
import dev.ftb.mods.ftbquests.client.gui.quests.QuestScreen;
import dev.ftb.mods.ftbquests.client.gui.quests.TabButton;
import dev.rylex.questaddons.client.QuestAddonsKeys;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

public class ThemeEditorTabButton extends TabButton {
    public ThemeEditorTabButton(Panel panel) {
        super(panel, Component.translatable("questaddons.theme.title"), Icons.ART);
    }

    @Override
    public void onClicked(MouseButton button) {
        if (getGui() instanceof QuestScreen screen && button.isLeft()) {
            playClickSound();
            ThemeEditor.toggle(screen);
        }
    }

    @Override
    public void draw(GuiGraphicsExtractor graphics, Theme theme, int x, int y, int w, int h) {
        if (ThemeEditor.isOpen()) {
            Ui.fill(graphics, x, y, w, h, 0x405AA9FF);
        }
        super.draw(graphics, theme, x, y, w, h);
    }

    @Override
    public void addMouseOverText(TooltipList list) {
        list.add(Component.translatable("questaddons.theme.title"));
        list.add(Component.translatable("questaddons.theme.tab.tooltip").withStyle(ChatFormatting.GRAY));
        QuestAddonsKeys.hint(QuestAddonsKeys.THEME_EDITOR).ifPresent(list::add);
    }
}
