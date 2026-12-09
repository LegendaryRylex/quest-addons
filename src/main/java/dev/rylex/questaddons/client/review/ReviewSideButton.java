package dev.rylex.questaddons.client.review;

import dev.ftb.mods.ftblibrary.client.gui.input.MouseButton;
import dev.ftb.mods.ftblibrary.client.gui.widget.Panel;
import dev.ftb.mods.ftblibrary.client.gui.widget.Widget;
import dev.ftb.mods.ftblibrary.icon.Icon;
import dev.ftb.mods.ftblibrary.util.TooltipList;
import dev.ftb.mods.ftbquests.client.ClientQuestFile;
import dev.ftb.mods.ftbquests.client.gui.quests.OtherButtonsPanelBottom;
import dev.ftb.mods.ftbquests.client.gui.quests.QuestScreen;
import dev.ftb.mods.ftbquests.client.gui.quests.TabButton;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

final class ReviewSideButton extends TabButton {
    private static final Icon ICON =
            Icon.getIcon(Identifier.fromNamespaceAndPath("ftblibrary", "textures/icons/notes.png"));

    private ReviewSideButton(Panel panel) {
        super(panel, Component.translatable("questaddons.review.menu"), ICON);
    }

    static void ensure(Screen screen) {
        QuestScreen quests = QuestBook.questScreen(screen);
        if (quests == null) {
            return;
        }
        for (Widget widget : quests.getWidgets()) {
            if (widget instanceof OtherButtonsPanelBottom panel) {
                place(
                        panel,
                        ClientQuestFile.getInstance() != null
                                && ClientQuestFile.getInstance().canEdit());
                return;
            }
        }
    }

    private static void place(OtherButtonsPanelBottom panel, boolean editing) {
        List<Widget> buttons = panel.getWidgets();
        boolean present = buttons.stream().anyMatch(ReviewSideButton.class::isInstance);
        if (present == editing) {
            return;
        }
        if (!editing) {
            buttons.removeIf(ReviewSideButton.class::isInstance);
            panel.alignWidgets();
            return;
        }
        ReviewSideButton review = new ReviewSideButton(panel);
        panel.add(review);
        buttons.remove(review);
        int undo = -1;
        for (int i = 0; i < buttons.size(); i++) {
            if (buttons.get(i) instanceof OtherButtonsPanelBottom.UndoRedoButton) {
                undo = i;
            }
        }
        buttons.add(undo + 1, review);
        panel.alignWidgets();
    }

    @Override
    public void onClicked(MouseButton button) {
        playClickSound();
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.setScreen(new ReviewMenuScreen(minecraft.screen));
    }

    @Override
    public void addMouseOverText(TooltipList list) {
        list.add(Component.translatable("questaddons.review.menu"));
        list.add(Component.translatable("questaddons.review.menu_hint").withStyle(ChatFormatting.GRAY));
        ReviewTimeline timeline = ReviewController.timeline();
        if (ReviewController.active() && timeline != null) {
            list.add(Component.translatable("questaddons.review.menu_running", timeline.index() + 1, timeline.size())
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
