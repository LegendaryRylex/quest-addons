package dev.rylex.questaddons.client.review;

import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

final class ReviewMenuScreen extends Screen {
    private static final int TEXT = 0xFFE6E6EE;
    private static final int DIM = 0xFF8C8CA0;
    private static final int WARN = 0xFFFFCC55;
    private static final int MAX_MISSING = 4;

    private static String lastText = "";
    private static String lastDelay = "2.0";

    @Nullable
    private final Screen parent;

    private MultiLineEditBox ids;
    private EditBox delay;
    private Button start;
    private QuestBook.Resolved resolved = new QuestBook.Resolved(List.of(), List.of(), 0);
    private int left;
    private int boxTop;
    private int boxWidth;
    private int boxHeight;

    ReviewMenuScreen(@Nullable Screen parent) {
        super(Component.translatable("questaddons.review.menu"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        boxWidth = Math.min(320, width - 40);
        boxHeight = Math.max(60, Math.min(150, height - 120));
        left = (width - boxWidth) / 2;
        boxTop = 34;
        ids = new MultiLineEditBox(
                font,
                left,
                boxTop,
                boxWidth,
                boxHeight,
                Component.translatable("questaddons.review.menu_placeholder"),
                Component.translatable("questaddons.review.menu_ids"));
        ids.setCharacterLimit(50_000);
        ids.setValue(lastText);
        ids.setValueListener(this::changed);
        addRenderableWidget(ids);

        int row = boxTop + boxHeight + 22;
        Component delayLabel = Component.translatable("questaddons.review.menu_delay");
        int labelWidth = font.width(delayLabel) + 6;
        delay = new EditBox(font, left + labelWidth, row, 40, 18, delayLabel);
        delay.setFilter(text -> text.matches("\\d{0,3}(\\.\\d?)?"));
        delay.setValue(lastDelay);
        delay.setResponder(text -> {
            lastDelay = text;
            refreshStart();
        });
        addRenderableWidget(delay);

        int buttonWidth = 80;
        addRenderableWidget(Button.builder(Component.translatable("questaddons.review.confirm_cancel"), b -> onClose())
                .bounds(left + boxWidth - buttonWidth, row, buttonWidth, 18)
                .build());
        start = addRenderableWidget(
                Button.builder(Component.translatable("questaddons.review.menu_start"), b -> start())
                        .bounds(left + boxWidth - 2 * buttonWidth - 4, row, buttonWidth, 18)
                        .build());
        setInitialFocus(ids);
        changed(ids.getValue());
    }

    private void changed(String text) {
        lastText = text;
        resolved = QuestBook.resolve(text);
        refreshStart();
    }

    private void refreshStart() {
        if (start != null) {
            start.active = !resolved.quests().isEmpty() && seconds() > 0.0;
        }
    }

    private double seconds() {
        try {
            return Double.parseDouble(delay.getValue());
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }

    private void start() {
        double seconds = seconds();
        if (resolved.quests().isEmpty() || seconds <= 0.0) {
            return;
        }
        onClose();
        ReviewController.startLocal(resolved.quests(), seconds);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, width / 2, 10, TEXT);
        graphics.drawString(
                font, Component.translatable("questaddons.review.menu_paste"), left, boxTop - 11, DIM, false);
        graphics.drawString(font, delay.getMessage(), left, delay.getY() + (delay.getHeight() - 8) / 2, TEXT, false);

        int status = boxTop + boxHeight + 5;
        Component found = resolved.ids() == 0
                ? Component.translatable("questaddons.review.menu_none")
                : Component.translatable(
                        "questaddons.review.menu_found", resolved.quests().size());
        graphics.drawString(font, found, left, status, resolved.quests().isEmpty() ? DIM : TEXT, false);
        if (!resolved.missing().isEmpty()) {
            List<String> shown = resolved.missing()
                    .subList(0, Math.min(MAX_MISSING, resolved.missing().size()));
            String more = resolved.missing().size() > MAX_MISSING
                    ? " +" + (resolved.missing().size() - MAX_MISSING)
                    : "";
            Component missing = Component.translatable(
                    "questaddons.review.menu_missing", String.join(", ", shown).toUpperCase(Locale.ROOT) + more);
            graphics.drawString(font, missing, left, status + 41, WARN, false);
        }
        ReviewTimeline timeline = ReviewController.timeline();
        if (ReviewController.active() && timeline != null) {
            graphics.drawString(
                    font,
                    Component.translatable("questaddons.review.menu_replace", timeline.index() + 1, timeline.size()),
                    left,
                    status + 53,
                    DIM,
                    false);
        }
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return parent != null && parent.isPauseScreen();
    }
}
