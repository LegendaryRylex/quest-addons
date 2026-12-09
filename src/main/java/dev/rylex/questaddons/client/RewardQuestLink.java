package dev.rylex.questaddons.client;

import dev.ftb.mods.ftblibrary.client.gui.CursorType;
import dev.ftb.mods.ftblibrary.client.gui.input.MouseButton;
import dev.ftb.mods.ftblibrary.client.gui.widget.Panel;
import dev.ftb.mods.ftblibrary.client.gui.widget.TextField;
import dev.ftb.mods.ftblibrary.util.TooltipList;
import dev.ftb.mods.ftbquests.client.ClientQuestFile;
import dev.ftb.mods.ftbquests.client.gui.quests.QuestScreen;
import dev.ftb.mods.ftbquests.quest.Quest;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

public final class RewardQuestLink extends TextField {
    private final Quest quest;

    @Nullable
    private final QuestScreen questScreen;

    public RewardQuestLink(Panel row, Quest quest, @Nullable QuestScreen questScreen) {
        super(row);
        this.quest = quest;
        this.questScreen = questScreen;
    }

    @Override
    public boolean checkMouseOver(int mouseX, int mouseY) {
        return getParent().isMouseOver() && mouseX < getX() + width;
    }

    @Override
    public boolean mousePressed(MouseButton button) {
        if (!button.isLeft() || !isMouseOver()) {
            return false;
        }
        playClickSound();
        if (questScreen != null) {
            questScreen.open(quest, true);
        } else {
            ClientQuestFile.openGui(quest, true);
        }
        return true;
    }

    @Override
    public void addMouseOverText(TooltipList list) {
        list.add(Component.translatable("questaddons.gui.pinned_tracker.open").withStyle(ChatFormatting.GRAY));
    }

    @Override
    public CursorType getCursor() {
        return CursorType.HAND;
    }
}
