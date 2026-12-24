package dev.rylex.questaddons.mixin;

import dev.ftb.mods.ftblibrary.client.gui.widget.Panel;
import dev.ftb.mods.ftblibrary.client.gui.widget.SimpleTextButton;
import dev.ftb.mods.ftblibrary.client.gui.widget.Widget;
import dev.ftb.mods.ftblibrary.icon.Color4I;
import dev.ftb.mods.ftblibrary.icon.Icon;
import dev.ftb.mods.ftblibrary.icon.Icons;
import dev.rylex.questaddons.client.CustomSnippetMenu;
import dev.rylex.questaddons.client.DescriptionEditor;
import dev.rylex.questaddons.client.DescriptionInsert;
import dev.rylex.questaddons.client.EditorButton;
import dev.rylex.questaddons.client.PreviewLayout;
import dev.rylex.questaddons.client.QuestAddonsKeys;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "dev.ftb.mods.ftbquests.client.gui.MultilineTextEditorScreen$ToolbarPanel", remap = false)
public abstract class MultilineTextEditorToolbarMixin extends Panel {
    @Unique
    private static final int SECOND_ROW_X = 27;

    @Unique
    private static final int BUTTON_SIZE = 16;

    @Unique
    private static final int ROW_HEIGHT = 18;

    @Unique
    private static final int CANCEL_ROOM = 21;

    @Unique
    private static final int PREVIEW_ROOM = 18;

    @Unique
    private static final int LABEL_PADDING = 8;

    @Unique
    private final List<SimpleTextButton> questaddons$buttons = new ArrayList<>();

    @Unique
    private SimpleTextButton questaddons$previewButton;

    private MultilineTextEditorToolbarMixin(Panel panel) {
        super(panel);
    }

    @Inject(method = "addWidgets", at = @At("TAIL"))
    private void questaddons$addButtons(CallbackInfo ci) {
        questaddons$buttons.clear();
        questaddons$buttons.add(new EditorButton(
                this,
                Icons.CHECK.withPadding(2),
                button -> ((DescriptionEditor) getGui()).questaddons$fixJson(),
                QuestAddonsKeys.FIX_JSON,
                Component.translatable("questaddons.gui.fix_json"),
                Component.translatable("questaddons.gui.fix_json.tooltip"),
                Component.translatable("questaddons.gui.fix_json.tooltip.extra")));
        questaddons$buttons.add(new EditorButton(
                this,
                Icons.REMOVE.withPadding(2),
                button -> ((DescriptionEditor) getGui()).questaddons$removeJson(),
                QuestAddonsKeys.REMOVE_JSON,
                Component.translatable("questaddons.gui.remove_json"),
                Component.translatable("questaddons.gui.remove_json.tooltip"),
                Component.translatable("questaddons.gui.remove_json.tooltip.extra")));
        Arrays.stream(DescriptionInsert.values())
                .forEach(insert -> questaddons$buttons.add(questaddons$insertButton(insert)));
        questaddons$buttons.add(questaddons$customButton());
        questaddons$buttons.forEach(this::add);
        DescriptionEditor editor = (DescriptionEditor) getGui();
        questaddons$previewButton = null;
        if (editor.questaddons$hasPreview()) {
            boolean fits = editor.questaddons$previewFits();
            Icon<?> previewIcon = PreviewLayout.shown() ? Icons.VISIBILITY_HIDE : Icons.VISIBILITY_SHOW;
            questaddons$previewButton = new EditorButton(
                    this,
                    (fits ? previewIcon : previewIcon.withColor(Color4I.GRAY)).withPadding(2),
                    fits,
                    button -> editor.questaddons$togglePreview(),
                    QuestAddonsKeys.TOGGLE_PREVIEW,
                    fits
                            ? questaddons$tooltip("questaddons.gui.preview")
                            : new Component[] {
                                Component.translatable("questaddons.gui.preview"),
                                Component.translatable("questaddons.gui.preview.too_narrow")
                                        .withStyle(ChatFormatting.RED)
                            });
            add(questaddons$previewButton);
        }
    }

    @Unique
    private EditorButton questaddons$insertButton(DescriptionInsert insert) {
        Optional<Component> reason = insert.unusableReason();
        Icon<?> icon = insert.icon();
        return new EditorButton(
                this,
                (reason.isPresent() ? icon.withColor(Color4I.GRAY) : icon).withPadding(2),
                reason.isEmpty(),
                (button, mouse) -> ((DescriptionEditor) getGui())
                        .questaddons$insert(insert, button.getX(), button.getY() + button.height, mouse.isRight()),
                QuestAddonsKeys.insert(insert),
                () -> {
                    boolean editing = ((DescriptionEditor) getGui())
                            .questaddons$cursorLine()
                            .filter(insert::edits)
                            .isPresent();
                    return Stream.concat(Stream.of(insert.title(editing), insert.tooltip(editing)), reason.stream())
                            .toList();
                });
    }

    @Unique
    private EditorButton questaddons$customButton() {
        EditorButton custom = new EditorButton(
                this,
                Icon.empty(),
                button -> CustomSnippetMenu.open(button, (DescriptionEditor) getGui()),
                null,
                Component.translatable("questaddons.gui.custom"),
                Component.translatable("questaddons.gui.custom.tooltip"));
        custom.setTitle(Component.translatable("questaddons.gui.custom"));
        return custom;
    }

    @Unique
    private int questaddons$widthOf(SimpleTextButton button) {
        return button.getTitle().getString().isEmpty()
                ? BUTTON_SIZE
                : getGui().getTheme().getStringWidth(button.getTitle()) + LABEL_PADDING;
    }

    /** Finds convert and undo by position, the last two left-aligned buttons, since FTB Quests moves them between releases. */
    @Inject(method = "alignWidgets", at = @At("TAIL"))
    private void questaddons$placeButtons(CallbackInfo ci) {
        List<Widget> leftAligned = getWidgets().stream()
                .filter(widget -> !questaddons$buttons.contains(widget)
                        && widget != questaddons$previewButton
                        && widget.getPosX() < width - 17)
                .sorted(Comparator.comparingInt(Widget::getPosX))
                .toList();
        if (questaddons$buttons.isEmpty() || leftAligned.size() < 2) {
            return;
        }

        Widget convert = leftAligned.get(leftAligned.size() - 2);
        Widget undo = leftAligned.getLast();
        int shift =
                questaddons$buttons.stream().mapToInt(this::questaddons$widthOf).sum();
        int previewRoom = questaddons$previewButton != null ? PREVIEW_ROOM : 0;
        boolean oneRow = undo.getPosX() + shift + BUTTON_SIZE + CANCEL_ROOM + previewRoom <= width;
        int x = oneRow ? convert.getPosX() + BUTTON_SIZE : SECOND_ROW_X;
        int y = oneRow ? 1 : ROW_HEIGHT + 1;
        for (SimpleTextButton button : questaddons$buttons) {
            int buttonWidth = questaddons$widthOf(button);
            button.setPosAndSize(x, y, buttonWidth, BUTTON_SIZE);
            x += buttonWidth;
        }
        if (oneRow) {
            undo.setPos(undo.getPosX() + shift, undo.getPosY());
        } else {
            setHeight(ROW_HEIGHT * 2);
        }
        if (questaddons$previewButton != null) {
            questaddons$previewButton.setPosAndSize(width - CANCEL_ROOM - BUTTON_SIZE + 2, 1, BUTTON_SIZE, BUTTON_SIZE);
        }
    }

    @Unique
    private static Component[] questaddons$tooltip(String key) {
        return new Component[] {Component.translatable(key), Component.translatable(key + ".tooltip")};
    }
}
