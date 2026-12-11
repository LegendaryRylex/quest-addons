package dev.rylex.questaddons.client.theme.ui;

import dev.ftb.mods.ftblibrary.client.gui.theme.Theme;
import dev.ftb.mods.ftblibrary.client.gui.widget.BaseScreen;
import dev.ftb.mods.ftblibrary.client.gui.widget.ModalPanel;
import dev.ftb.mods.ftblibrary.client.gui.widget.Widget;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class ColorPopup extends ModalPanel {
    private static final int PAD = 5;
    private final ColorPicker picker;

    private ColorPopup(BaseScreen screen, IntSupplier read, IntConsumer write) {
        super(screen);
        picker = new ColorPicker(this, read, write, null);
        setExtraZlevel(300);
    }

    public static void open(Widget anchor, IntSupplier read, IntConsumer write) {
        BaseScreen gui = anchor.getGui();
        ColorPopup popup = new ColorPopup(gui, read, write);
        int w = Math.min(gui.width - 8, 170);
        int h = popup.picker.preferredHeight(w - PAD * 2) + PAD * 2;
        popup.setSize(w, h);
        gui.pushModalPanel(popup);
        int x = Math.max(4, Math.min(anchor.getX() - gui.getX(), gui.width - w - 4));
        int y = anchor.getY() - gui.getY() + anchor.height + 2;
        if (y + h > gui.height - 4) {
            y = anchor.getY() - gui.getY() - h - 2;
        }
        popup.setPos(x, Math.max(4, y));
    }

    @Override
    public void addWidgets() {
        add(picker);
    }

    @Override
    public void alignWidgets() {
        picker.setPosAndSize(PAD, PAD, width - PAD * 2, height - PAD * 2);
        picker.alignWidgets();
    }

    @Override
    public void drawBackground(GuiGraphicsExtractor graphics, Theme theme, int x, int y, int w, int h) {
        Ui.fill(graphics, x + 2, y + 2, w, h, 0x60000000);
        Ui.fill(graphics, x, y, w, h, Ui.SURFACE);
        Ui.outline(graphics, x, y, w, h, Ui.LINE);
    }
}
