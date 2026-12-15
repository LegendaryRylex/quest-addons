package dev.rylex.questaddons.client;

import dev.ftb.mods.ftblibrary.icon.Color4I;
import dev.ftb.mods.ftblibrary.icon.Icon;
import dev.ftb.mods.ftblibrary.icon.Icons;
import dev.ftb.mods.ftblibrary.ui.Panel;
import dev.ftb.mods.ftblibrary.ui.SpacerWidget;
import dev.ftb.mods.ftblibrary.ui.Widget;
import dev.ftb.mods.ftblibrary.ui.input.Key;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

public final class EditorButtonRow extends Panel {
    public static final int BUTTON_SIZE = 16;
    private static final int GAP = 4;

    private final DescriptionEditor editor;

    public EditorButtonRow(Panel parent, DescriptionEditor editor) {
        super(parent);
        this.editor = editor;
    }

    @Override
    public void addWidgets() {
        add(new EditorButton(
                this,
                Icons.CHECK.withPadding(2),
                button -> editor.questaddons$fixJson(),
                QuestAddonsKeys.FIX_JSON,
                Component.translatable("questaddons.gui.fix_json"),
                Component.translatable("questaddons.gui.fix_json.tooltip"),
                Component.translatable("questaddons.gui.fix_json.tooltip.extra").withStyle(ChatFormatting.GRAY)));
        add(new EditorButton(
                this,
                Icons.REMOVE.withPadding(2),
                button -> editor.questaddons$removeJson(),
                QuestAddonsKeys.REMOVE_JSON,
                Component.translatable("questaddons.gui.remove_json"),
                Component.translatable("questaddons.gui.remove_json.tooltip"),
                Component.translatable("questaddons.gui.remove_json.tooltip.extra")
                        .withStyle(ChatFormatting.GRAY)));
        Arrays.stream(DescriptionInsert.values()).forEach(this::addInsert);
        Arrays.stream(DescriptionSnippet.values())
                .forEach(snippet -> add(new EditorButton(
                        this,
                        snippet.icon().withPadding(2),
                        button -> editor.questaddons$addSnippet(snippet),
                        QuestAddonsKeys.snippet(snippet),
                        snippet.title(),
                        snippet.tooltip())));
    }

    private void addInsert(DescriptionInsert insert) {
        Optional<Component> reason = insert.unusableReason();
        Icon icon = insert.icon();
        add(new EditorButton(
                this,
                (reason.isPresent() ? icon.withColor(Color4I.GRAY) : icon).withPadding(2),
                reason.isEmpty(),
                (button, mouse) -> editor.questaddons$insert(
                        insert, button.getX(), button.getY() + button.height, mouse.isRight()),
                QuestAddonsKeys.insert(insert),
                () -> {
                    boolean editing = editor.questaddons$cursorLine()
                            .filter(insert::edits)
                            .isPresent();
                    return Stream.concat(Stream.of(insert.title(editing), insert.tooltip(editing)), reason.stream())
                            .toList();
                }));
    }

    @Override
    public void alignWidgets() {
        int x = 0;
        for (Widget widget : getWidgets()) {
            widget.setPosAndSize(x, 0, BUTTON_SIZE, BUTTON_SIZE);
            x += BUTTON_SIZE;
        }
    }

    public int rowWidth() {
        return Math.max(1, getWidgets().size()) * BUTTON_SIZE;
    }

    public Optional<EditorButton> pressedBy(Key key) {
        return getWidgets().stream()
                .filter(EditorButton.class::isInstance)
                .map(EditorButton.class::cast)
                .filter(button -> button.pressedBy(key))
                .findFirst();
    }

    /** Returns how far the editor content under the toolbar has to move down to fit the row. */
    public int place(Panel toolbar) {
        if (getWidgets().isEmpty()) {
            refreshWidgets();
        }
        List<Widget> tools = toolbar.getWidgets();
        int width = rowWidth();
        int buttonY = tools.isEmpty() ? 1 : tools.getFirst().posY;
        Widget gap = tools.size() < 2 ? null : tools.get(tools.size() - 2);
        if (gap instanceof SpacerWidget && gap.width >= width + 2 * GAP) {
            setPosAndSize(toolbar.posX + gap.posX + GAP, toolbar.posY + buttonY, width, BUTTON_SIZE);
            alignWidgets();
            return 0;
        }
        int shift = BUTTON_SIZE + 2;
        setPosAndSize(toolbar.posX + 1, toolbar.posY + toolbar.height + 1, width, BUTTON_SIZE);
        alignWidgets();
        return shift;
    }
}
