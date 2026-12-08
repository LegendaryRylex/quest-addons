package dev.rylex.questaddons.client.review;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import org.jetbrains.annotations.Nullable;

final class ReviewOverlay {
    static final int MAX_ROWS = 14;
    private static final int WIDTH = 230;
    private static final int TOP_H = 14;
    private static final int BOTTOM_H = 12;
    private static final int TOP_PANEL_H = 1 + TOP_H + 1;
    private static final int BOTTOM_PANEL_H = 1 + BOTTOM_H + 3;
    private static final int GROUP_PAD = 3;
    private static final int BTN = 14;
    private static final int TIMER_W = 50;
    private static final int STEP_W = 11;
    private static final int ROW_H = 11;
    private static final int Z = 600;
    private static final double STEP = 0.5;
    private static final double FINE_STEP = 0.1;
    private static final int BG = 0xE6141420;
    private static final int BORDER = 0xFF3C3C52;
    private static final int HOVER = 0x38FFFFFF;
    private static final int TEXT = 0xFFE6E6EE;
    private static final int DIM = 0xFF8C8CA0;
    private static final int ACCENT = 0xFF5AAEFF;
    private static final int PAUSED = 0xFFFFCC55;
    private static final int DANGER = 0xFFFF6060;
    private static final int PINNED = 0xFFFFB040;

    private static boolean swallowRelease;

    private ReviewOverlay() {}

    record Rect(int x, int y, int w, int h) {
        boolean contains(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    record Layout(
            Rect top,
            Rect bottom,
            Rect pin,
            Rect title,
            Rect list,
            Rect close,
            Rect previous,
            Rect pause,
            Rect next,
            Rect timer,
            Rect less,
            Rect more,
            Rect confirmStop,
            Rect confirmCancel,
            Rect rows,
            int visibleRows) {}

    static Layout layout(int screenWidth, int size) {
        int width = Math.min(WIDTH, screenWidth - 4);
        int x = (screenWidth - width) / 2;
        int y = 1;
        int top = y + 1;
        int bottom = top + TOP_H + 1;
        Rect topPanel = new Rect(x, y, width, TOP_PANEL_H);
        Rect pin = new Rect(x + 2, top, BTN, TOP_H);
        Rect close = new Rect(x + width - 2 - BTN, top, BTN, TOP_H);
        Rect list = new Rect(close.x() - 1 - BTN, top, BTN, TOP_H);
        Rect title = new Rect(pin.x() + BTN + 3, top, list.x() - pin.x() - BTN - 6, TOP_H);
        int group = 3 * BTN + 2 + 6 + TIMER_W;
        int gx = x + (width - group) / 2;
        Rect bottomPanel = new Rect(gx - GROUP_PAD, y + TOP_PANEL_H - 1, group + 2 * GROUP_PAD, BOTTOM_PANEL_H);
        Rect previous = new Rect(gx, bottom, BTN, BOTTOM_H);
        Rect pause = new Rect(gx + BTN + 1, bottom, BTN, BOTTOM_H);
        Rect next = new Rect(gx + 2 * BTN + 2, bottom, BTN, BOTTOM_H);
        Rect timer = new Rect(next.x() + BTN + 6, bottom, TIMER_W, BOTTOM_H);
        Rect less = new Rect(timer.x(), bottom, STEP_W, BOTTOM_H);
        Rect more = new Rect(timer.x() + TIMER_W - STEP_W, bottom, STEP_W, BOTTOM_H);
        Rect stop = new Rect(x + width / 2 - 46, bottom, 44, BOTTOM_H);
        Rect cancel = new Rect(x + width / 2 + 2, bottom, 44, BOTTOM_H);
        int visible = Math.min(MAX_ROWS, size);
        Rect rows = new Rect(x, bottomPanel.y() + bottomPanel.h() + 1, width, visible * ROW_H + 4);
        return new Layout(
                topPanel,
                bottomPanel,
                pin,
                title,
                list,
                close,
                previous,
                pause,
                next,
                timer,
                less,
                more,
                stop,
                cancel,
                rows,
                visible);
    }

    static void render(GuiGraphics graphics, Screen screen, int mouseX, int mouseY) {
        ReviewTimeline timeline = ReviewController.timeline();
        ReviewSession session = ReviewController.session();
        if (!ReviewController.active() || timeline == null || session == null) {
            return;
        }
        Font font = Minecraft.getInstance().font;
        Layout layout = layout(screen.width, session.quests().size());
        graphics.pose().pushPose();
        graphics.pose().translate(0.0F, 0.0F, Z);
        panel(graphics, layout.top(), layout.bottom());
        List<Component> tooltip = new ArrayList<>();
        if (ReviewController.confirmStop) {
            renderConfirm(graphics, font, layout, mouseX, mouseY);
        } else {
            renderTop(graphics, font, layout, timeline, session, mouseX, mouseY, tooltip);
            renderControls(graphics, font, layout, timeline, mouseX, mouseY, tooltip);
        }
        if (ReviewController.listOpen) {
            renderList(graphics, font, layout, timeline, session, mouseX, mouseY, tooltip);
        }
        if (!tooltip.isEmpty()) {
            graphics.renderComponentTooltip(font, tooltip, mouseX, mouseY);
        }
        graphics.pose().popPose();
    }

    private static void renderTop(
            GuiGraphics graphics,
            Font font,
            Layout layout,
            ReviewTimeline timeline,
            ReviewSession session,
            int mouseX,
            int mouseY,
            List<Component> tooltip) {
        button(graphics, layout.pin(), mouseX, mouseY, ReviewController.pinned ? PINNED : DIM, ReviewIcons::pin);
        button(graphics, layout.list(), mouseX, mouseY, ReviewController.listOpen ? ACCENT : TEXT, ReviewIcons::list);
        button(
                graphics,
                layout.close(),
                mouseX,
                mouseY,
                layout.close().contains(mouseX, mouseY) ? DANGER : TEXT,
                ReviewIcons::close);

        ReviewSession.Entry entry = session.quests().get(timeline.index());
        Rect title = layout.title();
        String count = (timeline.index() + 1) + "/" + timeline.size();
        int textY = title.y() + (title.h() - 8) / 2 + 1;
        graphics.drawString(font, count, title.x(), textY, DIM, false);
        int nameX = title.x() + font.width(count) + 5;
        graphics.drawString(font, fit(font, entry.title(), title.x() + title.w() - nameX), nameX, textY, TEXT, false);

        if (layout.pin().contains(mouseX, mouseY)) {
            tooltip.add(Component.translatable(
                    ReviewController.pinned ? "questaddons.review.unpin" : "questaddons.review.pin"));
        } else if (layout.list().contains(mouseX, mouseY)) {
            tooltip.add(Component.translatable(
                    ReviewController.listOpen ? "questaddons.review.list_hide" : "questaddons.review.list_show"));
        } else if (layout.close().contains(mouseX, mouseY)) {
            tooltip.add(Component.translatable("questaddons.review.stop"));
            tooltip.add(Component.translatable("questaddons.review.stop_shift").withStyle(ChatFormatting.GRAY));
        } else if (title.contains(mouseX, mouseY)) {
            tooltip.add(Component.literal(entry.title()));
            tooltip.add(Component.translatable("questaddons.review.chapter", entry.chapter())
                    .withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.literal(entry.quest()).withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    private static void renderControls(
            GuiGraphics graphics,
            Font font,
            Layout layout,
            ReviewTimeline timeline,
            int mouseX,
            int mouseY,
            List<Component> tooltip) {
        boolean paused = timeline.paused();
        button(graphics, layout.previous(), mouseX, mouseY, TEXT, ReviewIcons::previous);
        button(
                graphics,
                layout.pause(),
                mouseX,
                mouseY,
                paused ? PAUSED : TEXT,
                paused ? ReviewIcons::play : ReviewIcons::pause);
        button(graphics, layout.next(), mouseX, mouseY, TEXT, ReviewIcons::next);

        Rect timer = layout.timer();
        String delay = seconds(timeline.delaySeconds());
        if (ReviewController.editingDelay) {
            graphics.fill(timer.x(), timer.y(), timer.x() + timer.w(), timer.y() + timer.h(), 0x30FFFFFF);
            stepButton(graphics, font, layout.less(), "-", mouseX, mouseY);
            stepButton(graphics, font, layout.more(), "+", mouseX, mouseY);
            graphics.drawString(
                    font, delay, timer.x() + (timer.w() - font.width(delay)) / 2, timer.y() + 2, PAUSED, false);
        } else {
            if (timer.contains(mouseX, mouseY)) {
                graphics.fill(timer.x(), timer.y(), timer.x() + timer.w(), timer.y() + timer.h(), HOVER);
            }
            String text = paused
                    ? Component.translatable("questaddons.review.paused").getString()
                    : seconds(timeline.remainingMs() / 1000.0);
            graphics.drawString(
                    font,
                    text,
                    timer.x() + (timer.w() - font.width(text)) / 2,
                    timer.y() + 2,
                    paused ? PAUSED : ACCENT,
                    false);
        }

        Rect bar = layout.bottom();
        int filled = Math.round((bar.w() - 2) * timeline.fraction());
        graphics.fill(
                bar.x() + 1,
                bar.y() + bar.h() - 2,
                bar.x() + 1 + filled,
                bar.y() + bar.h() - 1,
                paused ? PAUSED : ACCENT);

        if (layout.previous().contains(mouseX, mouseY)) {
            tip(tooltip, "questaddons.review.previous", ReviewKeys.PREVIOUS);
        } else if (layout.pause().contains(mouseX, mouseY)) {
            tip(
                    tooltip,
                    paused ? "questaddons.review.resume" : "questaddons.review.pause",
                    paused ? ReviewKeys.RESUME : ReviewKeys.PAUSE);
        } else if (layout.next().contains(mouseX, mouseY)) {
            tip(tooltip, "questaddons.review.next", ReviewKeys.NEXT);
        } else if (ReviewController.editingDelay && layout.less().contains(mouseX, mouseY)) {
            tooltip.add(Component.translatable("questaddons.review.delay_less"));
            tooltip.add(Component.translatable("questaddons.review.delay_step").withStyle(ChatFormatting.GRAY));
        } else if (ReviewController.editingDelay && layout.more().contains(mouseX, mouseY)) {
            tooltip.add(Component.translatable("questaddons.review.delay_more"));
            tooltip.add(Component.translatable("questaddons.review.delay_step").withStyle(ChatFormatting.GRAY));
        } else if (timer.contains(mouseX, mouseY)) {
            tooltip.add(Component.translatable(
                    ReviewController.editingDelay ? "questaddons.review.delay_done" : "questaddons.review.delay",
                    delay));
            tooltip.add(
                    Component.translatable("questaddons.review.delay_scroll").withStyle(ChatFormatting.GRAY));
        }
    }

    private static void renderConfirm(GuiGraphics graphics, Font font, Layout layout, int mouseX, int mouseY) {
        Rect bar = layout.top();
        Component question = Component.translatable("questaddons.review.confirm");
        graphics.drawString(
                font,
                question,
                bar.x() + (bar.w() - font.width(question)) / 2,
                layout.title().y() + 4,
                TEXT,
                false);
        textButton(
                graphics,
                font,
                layout.confirmStop(),
                Component.translatable("questaddons.review.confirm_stop"),
                mouseX,
                mouseY,
                DANGER);
        textButton(
                graphics,
                font,
                layout.confirmCancel(),
                Component.translatable("questaddons.review.confirm_cancel"),
                mouseX,
                mouseY,
                TEXT);
    }

    private static void renderList(
            GuiGraphics graphics,
            Font font,
            Layout layout,
            ReviewTimeline timeline,
            ReviewSession session,
            int mouseX,
            int mouseY,
            List<Component> tooltip) {
        Rect rows = layout.rows();
        panel(graphics, rows);
        List<ReviewSession.Entry> quests = session.quests();
        int first = clampScroll(quests.size(), layout.visibleRows());
        int numberWidth = font.width(String.valueOf(quests.size()));
        for (int row = 0; row < layout.visibleRows(); row++) {
            int index = first + row;
            ReviewSession.Entry entry = quests.get(index);
            Rect line = new Rect(rows.x() + 2, rows.y() + 2 + row * ROW_H, rows.w() - 6, ROW_H);
            if (index == timeline.index()) {
                graphics.fill(line.x(), line.y(), line.x() + line.w(), line.y() + line.h(), 0x6046A0FF);
            } else if (line.contains(mouseX, mouseY)) {
                graphics.fill(line.x(), line.y(), line.x() + line.w(), line.y() + line.h(), HOVER);
            }
            int color = index < timeline.index() ? DIM : TEXT;
            String number = String.valueOf(index + 1);
            graphics.drawString(
                    font, number, line.x() + 2 + numberWidth - font.width(number), line.y() + 2, DIM, false);
            int chapterWidth = Math.min(font.width(entry.chapter()), line.w() / 3);
            String chapter = fit(font, entry.chapter(), chapterWidth);
            graphics.drawString(font, chapter, line.x() + line.w() - 2 - font.width(chapter), line.y() + 2, DIM, false);
            int nameX = line.x() + numberWidth + 8;
            graphics.drawString(
                    font,
                    fit(font, entry.title(), line.x() + line.w() - chapterWidth - 8 - nameX),
                    nameX,
                    line.y() + 2,
                    color,
                    false);
            if (line.contains(mouseX, mouseY)) {
                tooltip.add(Component.translatable("questaddons.review.jump", entry.title()));
            }
        }
        if (quests.size() > layout.visibleRows()) {
            int track = rows.h() - 4;
            int thumb = Math.max(6, track * layout.visibleRows() / quests.size());
            int top = rows.y() + 2 + (track - thumb) * first / (quests.size() - layout.visibleRows());
            graphics.fill(rows.x() + rows.w() - 3, top, rows.x() + rows.w() - 1, top + thumb, DIM);
        }
    }

    static boolean mouseClicked(Screen screen, double mouseX, double mouseY, int button) {
        ReviewSession session = ReviewController.session();
        if (!ReviewController.active() || session == null) {
            return false;
        }
        Layout layout = layout(screen.width, session.quests().size());
        boolean inBar = inPanels(layout, mouseX, mouseY);
        boolean inList = ReviewController.listOpen && layout.rows().contains(mouseX, mouseY);
        if (!inBar && !inList) {
            ReviewController.confirmStop = false;
            ReviewController.editingDelay = false;
            return false;
        }
        swallowRelease = true;
        if (button != 0) {
            return true;
        }
        if (inList) {
            int row = (int) ((mouseY - layout.rows().y() - 2) / ROW_H);
            int first = clampScroll(session.quests().size(), layout.visibleRows());
            if (row >= 0 && row < layout.visibleRows()) {
                click();
                ReviewController.jump(first + row);
            }
            return true;
        }
        if (ReviewController.confirmStop) {
            if (layout.confirmStop().contains(mouseX, mouseY)) {
                click();
                ReviewController.stop();
            } else if (layout.confirmCancel().contains(mouseX, mouseY)) {
                click();
                ReviewController.confirmStop = false;
            }
            return true;
        }
        double step = Screen.hasShiftDown() ? FINE_STEP : STEP;
        if (ReviewController.editingDelay && layout.less().contains(mouseX, mouseY)) {
            ReviewController.changeDelay(-step);
        } else if (ReviewController.editingDelay && layout.more().contains(mouseX, mouseY)) {
            ReviewController.changeDelay(step);
        } else if (layout.timer().contains(mouseX, mouseY)) {
            ReviewController.editingDelay = !ReviewController.editingDelay;
        } else if (layout.previous().contains(mouseX, mouseY)) {
            ReviewController.previous();
        } else if (layout.pause().contains(mouseX, mouseY)) {
            ReviewController.togglePause();
        } else if (layout.next().contains(mouseX, mouseY)) {
            ReviewController.next();
        } else if (layout.list().contains(mouseX, mouseY)) {
            ReviewController.listOpen = !ReviewController.listOpen;
        } else if (layout.pin().contains(mouseX, mouseY)) {
            ReviewController.pinned = !ReviewController.pinned;
        } else if (layout.close().contains(mouseX, mouseY)) {
            if (Screen.hasShiftDown()) {
                ReviewController.stop();
            } else {
                ReviewController.confirmStop = true;
                ReviewController.editingDelay = false;
            }
        } else {
            return true;
        }
        click();
        return true;
    }

    static boolean mouseReleased() {
        boolean swallow = swallowRelease;
        swallowRelease = false;
        return swallow;
    }

    static boolean mouseScrolled(Screen screen, double mouseX, double mouseY, double amount) {
        ReviewSession session = ReviewController.session();
        if (!ReviewController.active() || session == null) {
            return false;
        }
        Layout layout = layout(screen.width, session.quests().size());
        if (ReviewController.listOpen && layout.rows().contains(mouseX, mouseY)) {
            ReviewController.listScroll -= (int) Math.signum(amount);
            clampScroll(session.quests().size(), layout.visibleRows());
            return true;
        }
        if (!ReviewController.confirmStop && layout.timer().contains(mouseX, mouseY)) {
            ReviewController.changeDelay(Math.signum(amount) * (Screen.hasShiftDown() ? FINE_STEP : STEP));
            return true;
        }
        return inPanels(layout, mouseX, mouseY);
    }

    private static int clampScroll(int size, int visible) {
        ReviewController.listScroll = Math.max(0, Math.min(ReviewController.listScroll, size - visible));
        return ReviewController.listScroll;
    }

    private static void click() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    private static String seconds(double value) {
        return String.format("%.1fs", value);
    }

    private static boolean inPanels(Layout layout, double mouseX, double mouseY) {
        return layout.top().contains(mouseX, mouseY) || layout.bottom().contains(mouseX, mouseY);
    }

    private static void panel(GuiGraphics graphics, Rect top, Rect bottom) {
        int topEnd = top.y() + top.h();
        int bottomEnd = bottom.y() + bottom.h();
        graphics.fill(top.x(), top.y(), top.x() + top.w(), topEnd, BG);
        graphics.fill(bottom.x(), topEnd, bottom.x() + bottom.w(), bottomEnd, BG);
        graphics.fill(top.x(), top.y(), top.x() + top.w(), top.y() + 1, BORDER);
        graphics.fill(top.x(), top.y(), top.x() + 1, topEnd, BORDER);
        graphics.fill(top.x() + top.w() - 1, top.y(), top.x() + top.w(), topEnd, BORDER);
        graphics.fill(top.x(), topEnd - 1, bottom.x() + 1, topEnd, BORDER);
        graphics.fill(bottom.x() + bottom.w() - 1, topEnd - 1, top.x() + top.w(), topEnd, BORDER);
        graphics.fill(bottom.x(), bottom.y(), bottom.x() + 1, bottomEnd, BORDER);
        graphics.fill(bottom.x() + bottom.w() - 1, bottom.y(), bottom.x() + bottom.w(), bottomEnd, BORDER);
        graphics.fill(bottom.x(), bottomEnd - 1, bottom.x() + bottom.w(), bottomEnd, BORDER);
    }

    static void panel(GuiGraphics graphics, Rect rect) {
        graphics.fill(rect.x(), rect.y(), rect.x() + rect.w(), rect.y() + rect.h(), BG);
        graphics.renderOutline(rect.x(), rect.y(), rect.w(), rect.h(), BORDER);
    }

    private static void button(
            GuiGraphics graphics, Rect rect, int mouseX, int mouseY, int color, ReviewIcons.Icon icon) {
        if (rect.contains(mouseX, mouseY)) {
            graphics.fill(rect.x(), rect.y(), rect.x() + rect.w(), rect.y() + rect.h(), HOVER);
        }
        icon.draw(graphics, rect.x() + (rect.w() - 8) / 2, rect.y() + (rect.h() - 8) / 2, color);
    }

    private static void stepButton(GuiGraphics graphics, Font font, Rect rect, String label, int mouseX, int mouseY) {
        if (rect.contains(mouseX, mouseY)) {
            graphics.fill(rect.x(), rect.y(), rect.x() + rect.w(), rect.y() + rect.h(), HOVER);
        }
        graphics.drawString(font, label, rect.x() + (rect.w() - font.width(label)) / 2 + 1, rect.y() + 2, TEXT, false);
    }

    private static void textButton(
            GuiGraphics graphics, Font font, Rect rect, Component label, int mouseX, int mouseY, int color) {
        graphics.fill(
                rect.x(),
                rect.y(),
                rect.x() + rect.w(),
                rect.y() + rect.h(),
                rect.contains(mouseX, mouseY) ? 0x60FFFFFF : 0x30FFFFFF);
        graphics.drawString(
                font,
                label,
                rect.x() + (rect.w() - font.width(label)) / 2,
                rect.y() + (rect.h() - 8) / 2,
                color,
                false);
    }

    private static void tip(List<Component> tooltip, String key, KeyMapping mapping) {
        tooltip.add(Component.translatable(key));
        if (!mapping.isUnbound()) {
            tooltip.add(Component.translatable("questaddons.review.key", mapping.getTranslatedKeyMessage())
                    .withStyle(ChatFormatting.GRAY));
        }
    }

    static String fit(Font font, String text, int room) {
        if (room <= 0) {
            return "";
        }
        if (font.width(text) <= room) {
            return text;
        }
        String ellipsis = "...";
        return font.plainSubstrByWidth(text, Math.max(0, room - font.width(ellipsis))) + ellipsis;
    }

    @Nullable
    static String keyName(KeyMapping mapping) {
        return mapping.isUnbound() ? null : mapping.getTranslatedKeyMessage().getString();
    }
}
