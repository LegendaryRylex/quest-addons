package dev.rylex.questaddons.client.review;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

final class ReviewHud {
    private static final int TEXT = 0xFFE6E6EE;
    private static final int DIM = 0xFF8C8CA0;
    private static final int PAUSED = 0xFFFFCC55;

    private ReviewHud() {}

    static void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        ReviewTimeline timeline = ReviewController.timeline();
        ReviewSession.Entry entry = ReviewController.current();
        if (!ReviewController.pinned
                || minecraft.screen != null
                || minecraft.options.hideGui
                || timeline == null
                || entry == null) {
            return;
        }
        Font font = minecraft.font;
        int width = Math.min(graphics.guiWidth() - 8, 300);
        int x = (graphics.guiWidth() - width) / 2;
        ReviewOverlay.Rect rect = new ReviewOverlay.Rect(x, 2, width, 26);
        ReviewOverlay.panel(graphics, rect);
        int iconColor = timeline.paused() ? PAUSED : DIM;
        if (timeline.paused()) {
            ReviewIcons.pause(graphics, x + 5, 6, iconColor);
        } else {
            ReviewIcons.pin(graphics, x + 5, 6, iconColor);
        }
        String status = Component.translatable(
                        timeline.paused() ? "questaddons.review.hud_paused" : "questaddons.review.hud_waiting",
                        timeline.index() + 1,
                        timeline.size())
                .getString();
        int statusWidth = font.width(status);
        graphics.drawString(font, status, x + 17, 6, timeline.paused() ? PAUSED : DIM, false);
        graphics.drawString(
                font,
                ReviewOverlay.fit(font, entry.title(), width - statusWidth - 26),
                x + 21 + statusWidth,
                6,
                TEXT,
                false);
        String resume = ReviewOverlay.keyName(ReviewKeys.RESUME);
        Component hint = resume == null
                ? Component.translatable("questaddons.review.hud_open")
                : Component.translatable("questaddons.review.hud_resume", resume);
        graphics.drawString(font, ReviewOverlay.fit(font, hint.getString(), width - 22), x + 17, 16, DIM, false);
    }
}
