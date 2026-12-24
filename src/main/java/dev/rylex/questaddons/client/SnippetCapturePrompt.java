package dev.rylex.questaddons.client;

import dev.ftb.mods.ftblibrary.ui.Panel;
import dev.ftb.mods.ftblibrary.ui.Theme;
import dev.ftb.mods.ftblibrary.ui.Widget;
import dev.ftb.mods.ftblibrary.ui.input.MouseButton;
import dev.rylex.questaddons.client.theme.ui.Ui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

public final class SnippetCapturePrompt extends Widget {
    private static final int Z = 300;
    private static final Component MESSAGE = Component.translatable("questaddons.gui.custom.capture");

    private boolean waiting;

    public SnippetCapturePrompt(Panel parent) {
        super(parent);
    }

    public void start() {
        waiting = true;
    }

    public void stop() {
        waiting = false;
    }

    public boolean waiting() {
        return waiting;
    }

    @Override
    public boolean shouldDraw() {
        return waiting;
    }

    @Override
    public boolean mousePressed(MouseButton button) {
        return waiting && isMouseOver();
    }

    @Override
    public void draw(GuiGraphics graphics, Theme theme, int x, int y, int w, int h) {
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, Z);
        Ui.fill(graphics, x, y, w, h, Ui.SURFACE);
        Ui.outline(graphics, x, y, w, h, Ui.ACCENT);
        int textWidth = Math.min(theme.getStringWidth(MESSAGE), w - 8);
        Ui.textFit(graphics, theme, MESSAGE, x + (w - textWidth) / 2, y + (h - 8) / 2, w - 8, Ui.TEXT);
        graphics.pose().popPose();
    }
}
