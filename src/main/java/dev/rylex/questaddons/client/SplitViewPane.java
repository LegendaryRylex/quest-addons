package dev.rylex.questaddons.client;

import dev.ftb.mods.ftblibrary.client.gui.widget.ModalPanel;
import dev.ftb.mods.ftbquests.client.ClientQuestFile;
import dev.ftb.mods.ftbquests.client.gui.quests.QuestScreen;

public class SplitViewPane extends QuestScreen {
    private final ClientQuestFile questFile;
    private int paneX;
    private int paneY;
    private boolean pushingModal;

    public SplitViewPane(ClientQuestFile file) {
        super(file, null);
        questFile = file;
        setOnlyRenderWidgetsInside(true);
        setOnlyInteractWithWidgetsInside(true);
    }

    public boolean isBackedBy(ClientQuestFile file) {
        return questFile == file;
    }

    public void setBounds(int x, int y, int w, int h) {
        if (paneX == x && paneY == y && width == w && height == h) {
            return;
        }

        paneX = x;
        paneY = y;
        setSize(w, h);
        refreshWidgets();
    }

    @Override
    public void pushModalPanel(ModalPanel panel) {
        pushingModal = true;
        try {
            super.pushModalPanel(panel);
        } finally {
            pushingModal = false;
        }
    }

    @Override
    public int getX() {
        return pushingModal ? 0 : paneX;
    }

    @Override
    public int getY() {
        return pushingModal ? 0 : paneY;
    }

    @Override
    public void addWidgets() {
        super.addWidgets();
        getWidgets().removeIf(widget -> widget == otherButtonsTopPanel || widget == otherButtonsBottomPanel);
    }

    @Override
    public boolean onInit() {
        return true;
    }

    @Override
    public boolean checkMouseOver(int mouseX, int mouseY) {
        return mouseX >= paneX && mouseY >= paneY && mouseX < paneX + width && mouseY < paneY + height;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public void onClosed() {}
}
