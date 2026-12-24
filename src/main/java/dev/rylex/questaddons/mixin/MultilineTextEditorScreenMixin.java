package dev.rylex.questaddons.mixin;

import dev.ftb.mods.ftblibrary.config.ConfigCallback;
import dev.ftb.mods.ftblibrary.config.ListConfig;
import dev.ftb.mods.ftblibrary.config.StringConfig;
import dev.ftb.mods.ftblibrary.icon.Icons;
import dev.ftb.mods.ftblibrary.ui.BaseScreen;
import dev.ftb.mods.ftblibrary.ui.MultilineTextBox;
import dev.ftb.mods.ftblibrary.ui.Panel;
import dev.ftb.mods.ftblibrary.ui.PanelScrollBar;
import dev.ftb.mods.ftblibrary.ui.Widget;
import dev.ftb.mods.ftblibrary.ui.input.Key;
import dev.ftb.mods.ftblibrary.ui.input.MouseButton;
import dev.ftb.mods.ftbquests.client.FTBQuestsClient;
import dev.ftb.mods.ftbquests.client.gui.CustomToast;
import dev.ftb.mods.ftbquests.client.gui.MultilineTextEditorScreen;
import dev.ftb.mods.ftbquests.quest.Quest;
import dev.rylex.questaddons.client.ComponentJson;
import dev.rylex.questaddons.client.CustomSnippet;
import dev.rylex.questaddons.client.CustomSnippetStore;
import dev.rylex.questaddons.client.DescriptionEditor;
import dev.rylex.questaddons.client.DescriptionInsert;
import dev.rylex.questaddons.client.DescriptionJsonFixer;
import dev.rylex.questaddons.client.DescriptionPreviewTheme;
import dev.rylex.questaddons.client.EditorButton;
import dev.rylex.questaddons.client.EditorButtonRow;
import dev.rylex.questaddons.client.ElementInsertion;
import dev.rylex.questaddons.client.FixerRules;
import dev.rylex.questaddons.client.ImageInsertion;
import dev.rylex.questaddons.client.InsertContext;
import dev.rylex.questaddons.client.JsonRemover;
import dev.rylex.questaddons.client.LineInsertion;
import dev.rylex.questaddons.client.LinkHover;
import dev.rylex.questaddons.client.PerLineWrap;
import dev.rylex.questaddons.client.QuestWidth;
import dev.rylex.questaddons.client.SnippetCapturePrompt;
import dev.rylex.questaddons.client.SnippetDialog;
import dev.rylex.questaddons.client.ToolbarElements;
import dev.rylex.questaddons.client.TypedCharGuard;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Whence;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = MultilineTextEditorScreen.class, remap = false)
public abstract class MultilineTextEditorScreenMixin implements DescriptionEditor {
    @Shadow
    @Final
    private MultilineTextBox textBox;

    @Shadow
    @Final
    private Panel outerPanel;

    @Shadow
    @Final
    private Panel toolbarPanel;

    @Shadow
    @Final
    private Panel textBoxPanel;

    @Shadow
    @Final
    private PanelScrollBar scrollBar;

    @Shadow
    @Final
    private PanelScrollBar previewScrollBar;

    @Unique
    private static final int LINE_HEIGHT = 9;

    @Unique
    private static final int TEXT_PADDING = 4;

    @Unique
    private InsertContext questaddons$insertContext;

    @Unique
    private EditorButtonRow questaddons$buttonRow;

    @Unique
    private Quest questaddons$previewQuest;

    @Unique
    private SnippetCapturePrompt questaddons$capturePrompt;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void questaddons$onOpen(
            Component title,
            int previewWidth,
            ListConfig<String, StringConfig> config,
            ConfigCallback callback,
            CallbackInfo ci) {
        questaddons$previewQuest = DescriptionPreviewTheme.take();
        CustomSnippetStore.load();
    }

    @Override
    public Quest questaddons$previewQuest() {
        return questaddons$previewQuest;
    }

    @Override
    public EditorButtonRow questaddons$buttonRow() {
        if (questaddons$buttonRow == null) {
            questaddons$buttonRow = new EditorButtonRow(outerPanel, this);
        }
        return questaddons$buttonRow;
    }

    @Override
    public SnippetCapturePrompt questaddons$capturePrompt() {
        if (questaddons$capturePrompt == null) {
            questaddons$capturePrompt = new SnippetCapturePrompt(outerPanel);
        }
        return questaddons$capturePrompt;
    }

    @Inject(method = "alignWidgets", at = @At("TAIL"))
    private void questaddons$placeButtonRow(CallbackInfo ci) {
        int shift = questaddons$buttonRow().place(toolbarPanel);
        questaddons$capturePrompt()
                .setPosAndSize(toolbarPanel.posX, toolbarPanel.posY, toolbarPanel.width, toolbarPanel.height);
        if (shift == 0) {
            return;
        }
        for (Widget widget : List.of(textBoxPanel, scrollBar, previewScrollBar.getPanel(), previewScrollBar)) {
            widget.setPosAndSize(widget.posX, widget.posY + shift, widget.width, Math.max(0, widget.height - shift));
            if (widget instanceof Panel panel) {
                panel.alignWidgets();
            }
        }
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void questaddons$refreshTextHeight(CallbackInfo ci) {
        ((PanelAccessor) textBoxPanel).questaddons$setContentHeight(-1);
    }

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void questaddons$handleKeys(Key key, CallbackInfoReturnable<Boolean> cir) {
        BaseScreen screen = (BaseScreen) (Object) this;
        if (screen.getTopModalPanel().orElse(null) instanceof SnippetDialog dialog) {
            cir.setReturnValue(dialog.editorKeyPressed(key));
            return;
        }
        if (key.esc() && questaddons$insertContext != null && questaddons$insertContext.dismissPrompt()) {
            cir.setReturnValue(true);
            return;
        }
        if (questaddons$insertContext != null && questaddons$insertContext.overlayOpen()) {
            return;
        }
        boolean capturing = questaddons$capturePrompt().waiting();
        boolean enter = key.enter() || key.is(GLFW.GLFW_KEY_KP_ENTER);
        if (capturing && !screen.anyModalPanelOpen() && (key.esc() || enter)) {
            if (key.esc()) {
                questaddons$capturePrompt().stop();
            } else if (textBox.hasSelection()) {
                questaddons$openSnippetDialog(textBox.getSelectedText());
            }
            cir.setReturnValue(true);
            return;
        }
        Optional<EditorButton> pressed = questaddons$buttonRow().pressedBy(key);
        if (pressed.isPresent()) {
            pressed.get().onClicked(MouseButton.LEFT);
            TypedCharGuard.swallowNextChar();
            cir.setReturnValue(true);
            return;
        }
        if (capturing || screen.anyModalPanelOpen()) {
            return;
        }
        CustomSnippetStore.match(key).map(CustomSnippet::text).ifPresent(text -> {
            questaddons$addSnippet(text);
            TypedCharGuard.swallowNextChar();
            cir.setReturnValue(true);
        });
    }

    @Unique
    private void questaddons$openSnippetDialog(String text) {
        questaddons$capturePrompt().stop();
        textBox.setFocused(false);
        new SnippetDialog((BaseScreen) (Object) this, text, () -> textBox.setFocused(true)).open();
    }

    @Override
    public void questaddons$fixJson() {
        String text = textBox.getText();
        DescriptionJsonFixer.Result result = DescriptionJsonFixer.fix(text, FTBQuestsClient.holderLookup());
        if (!result.unfixable().isEmpty()) {
            if (result.fixed() > 0) {
                questaddons$setText(result.text());
            }
            int from = lineStart(result.text(), result.unfixable().getFirst());
            int to = result.text().indexOf('\n', from);
            textBox.setSelecting(false);
            textBox.seekCursor(Whence.ABSOLUTE, from);
            textBox.setSelecting(true);
            textBox.seekCursor(Whence.ABSOLUTE, to < 0 ? result.text().length() : to);
            textBox.setSelecting(false);
        } else if (result.fixed() > 0) {
            questaddons$replaceKeepingView(text, result.text());
        }
        textBox.setFocused(true);
        toast(result);
    }

    @Override
    public void questaddons$removeJson() {
        String text = textBox.getText();
        MultilineTextBox.StringExtents selected = textBox.getSelected();
        JsonRemover.Result result = JsonRemover.remove(
                text,
                selected.start(),
                selected.end(),
                new JsonRemover.Names(
                        key -> Language.getInstance().has(key)
                                ? Optional.of(Language.getInstance().getOrDefault(key))
                                : Optional.empty(),
                        key -> KeyMapping.createNameSupplier(key).get().getString()));
        if (result.removed() > 0) {
            textBox.setSelecting(false);
            questaddons$replaceKeepingView(text, result.text());
        }
        textBox.setFocused(true);
        Component message;
        if (!result.unreadable().isEmpty()) {
            message = Component.translatable(
                    "questaddons.gui.remove_json.unreadable",
                    result.removed(),
                    result.unreadable().stream().map(String::valueOf).collect(Collectors.joining(", ")));
        } else if (result.removed() == 1) {
            message = Component.translatable("questaddons.gui.remove_json.done.one");
        } else if (result.removed() > 0) {
            message = Component.translatable("questaddons.gui.remove_json.done", result.removed());
        } else {
            message = Component.translatable("questaddons.gui.remove_json.nothing");
        }
        Minecraft.getInstance()
                .getToasts()
                .addToast(new CustomToast(
                        Component.translatable("questaddons.gui.remove_json"),
                        result.unreadable().isEmpty() ? Icons.CHECK : Icons.BARRIER,
                        message));
    }

    @Override
    public void questaddons$addSnippet(String text) {
        textBox.insertText(text + (textBox.hasSelection() ? textBox.getSelectedText() : ""));
        textBox.setFocused(true);
    }

    @Override
    public void questaddons$newSnippet() {
        if (!CustomSnippetStore.writable()) {
            return;
        }
        if (textBox.hasSelection()) {
            questaddons$openSnippetDialog(textBox.getSelectedText());
        } else {
            questaddons$capturePrompt().start();
            textBox.setFocused(true);
        }
    }

    @Override
    public Optional<String> questaddons$cursorLine() {
        MultilineTextBox.StringExtents selected = textBox.getSelected();
        String text = textBox.getText();
        if (text.substring(selected.start(), selected.end()).indexOf('\n') >= 0) {
            return Optional.empty();
        }
        int[] line = LineInsertion.bounds(text, selected.start());
        return Optional.of(text.substring(line[0], line[1]));
    }

    @Override
    public void questaddons$insert(DescriptionInsert insert, int anchorX, int anchorY, boolean fresh) {
        MultilineTextBox.StringExtents selected = textBox.getSelected();
        int start = selected.start();
        int end = selected.end();
        String selection = textBox.getText().substring(start, end);
        Optional<String> cursorLine = questaddons$cursorLine();
        int[] lineBounds = LineInsertion.bounds(textBox.getText(), start);
        textBox.setFocused(false);
        questaddons$insertContext = new InsertContext(
                (BaseScreen) (Object) this,
                anchorX,
                anchorY,
                selection.indexOf('\n') >= 0 ? "" : selection,
                element -> questaddons$put(start, end, element),
                (tag, atLineStart, placeholder) -> questaddons$putImage(start, tag, atLineStart, placeholder),
                line -> questaddons$putLine(start, line),
                () -> textBox.setFocused(true));
        questaddons$insertContext.questWidth(QuestWidth.description(questaddons$previewQuest));
        if (!fresh) {
            cursorLine.ifPresent(line -> questaddons$insertContext.editLine(
                    line, replacement -> questaddons$replaceLine(lineBounds[0], lineBounds[1], replacement)));
        }
        insert.open(questaddons$insertContext);
    }

    @ModifyVariable(method = "doTextInsertion", at = @At("HEAD"), argsOnly = true)
    private Function<String, String> questaddons$linkHover(Function<String, String> template) {
        return text -> LinkHover.withHover(template.apply(text), I18n::get);
    }

    @Inject(method = "doTextInsertion", at = @At("HEAD"), cancellable = true)
    private void questaddons$wrapSelection(Function<String, String> original, CallbackInfo ci) {
        Function<String, String> template = text -> LinkHover.withHover(original.apply(text), I18n::get);
        MultilineTextBox.StringExtents selected = textBox.getSelected();
        String text = textBox.getText();
        if (!ToolbarElements.singleLine(text, selected.start(), selected.end())) {
            PerLineWrap.apply(
                            text,
                            selected.start(),
                            selected.end(),
                            template::apply,
                            (marked, element) ->
                                    ComponentJson.plainLineToJson(marked, element, FTBQuestsClient.holderLookup()))
                    .ifPresent(result -> {
                        textBox.setSelecting(false);
                        questaddons$setText(result.text());
                        textBox.seekCursor(Whence.ABSOLUTE, result.cursor());
                        textBox.setFocused(true);
                        ci.cancel();
                    });
            return;
        }
        ToolbarElements.fromTemplate(template::apply, text.substring(selected.start(), selected.end()))
                .ifPresent(element -> {
                    questaddons$put(selected.start(), selected.end(), element);
                    ci.cancel();
                });
    }

    @Inject(method = "insertFormatting(Ljava/lang/String;)V", at = @At("HEAD"), cancellable = true)
    private void questaddons$styleComponentSelection(String formatting, CallbackInfo ci) {
        MultilineTextBox.StringExtents selected = textBox.getSelected();
        String text = textBox.getText();
        if (ToolbarElements.onComponentLine(text, selected.start(), selected.end())) {
            ToolbarElements.styled(text.substring(selected.start(), selected.end()), formatting)
                    .ifPresent(element -> {
                        questaddons$put(selected.start(), selected.end(), element);
                        ci.cancel();
                    });
        }
    }

    private void questaddons$put(int start, int end, String element) {
        String text = textBox.getText();
        int from = Math.min(start, text.length());
        ElementInsertion.Result result = ElementInsertion.insert(
                text,
                from,
                Math.max(from, Math.min(end, text.length())),
                element,
                marked -> ComponentJson.plainLineToJson(marked, element, FTBQuestsClient.holderLookup()));
        textBox.setSelecting(false);
        questaddons$setText(result.text());
        textBox.seekCursor(Whence.ABSOLUTE, result.cursor());
        textBox.setFocused(true);
    }

    private void questaddons$putImage(int start, String tag, boolean atLineStart, String placeholder) {
        String text = textBox.getText();
        ElementInsertion.Result result = ImageInsertion.insert(
                text, Math.min(start, text.length()), tag, atLineStart, placeholder, line -> DescriptionJsonFixer.fix(
                                line,
                                FTBQuestsClient.holderLookup(),
                                FixerRules.load().withoutReplacements())
                        .text());
        textBox.setSelecting(false);
        questaddons$setText(result.text());
        textBox.seekCursor(Whence.ABSOLUTE, result.cursor());
        textBox.setFocused(true);
    }

    private void questaddons$replaceLine(int start, int end, String line) {
        String text = textBox.getText();
        ElementInsertion.Result result =
                LineInsertion.replace(text, Math.min(start, text.length()), Math.min(end, text.length()), line);
        textBox.setSelecting(false);
        questaddons$setText(result.text());
        textBox.seekCursor(Whence.ABSOLUTE, result.cursor());
        textBox.setFocused(true);
    }

    @Unique
    private void questaddons$putLine(int start, String line) {
        String text = textBox.getText();
        ElementInsertion.Result result = LineInsertion.insert(text, start, line);
        textBox.setSelecting(false);
        questaddons$setText(result.text());
        textBox.seekCursor(Whence.ABSOLUTE, result.cursor());
        textBox.setFocused(true);
    }

    @Unique
    private void questaddons$setText(String text) {
        textBox.setText(text);
        ((PanelAccessor) textBoxPanel).questaddons$setContentHeight(-1);
    }

    @Unique
    private void questaddons$replaceKeepingView(String before, String after) {
        int cursor = textBox.cursorPos();
        double scroll = textBoxPanel.getScrollY();
        int row = questaddons$visualLine(cursor) * LINE_HEIGHT - (int) scroll;
        boolean cursorShown = row >= 0 && row < textBoxPanel.height;
        questaddons$setText(after);
        int moved = questaddons$sameSpot(before, after, cursor);
        textBox.seekCursor(Whence.ABSOLUTE, moved);
        double target = cursorShown ? questaddons$visualLine(moved) * LINE_HEIGHT - row : scroll;
        double clamped = Mth.clamp(target, 0, Math.max(0, textBox.height - textBoxPanel.height));
        textBoxPanel.setScrollY(clamped);
        scrollBar.setValue(clamped);
    }

    @Unique
    private int questaddons$visualLine(int cursor) {
        int lines = (textBox.height - 2 * TEXT_PADDING) / LINE_HEIGHT;
        for (int i = 0; i < lines; i++) {
            MultilineTextBox.StringExtents view = textBox.getLineView(i);
            if (cursor >= view.start() && cursor <= view.end()) {
                return i;
            }
        }
        return 0;
    }

    @Unique
    private static int questaddons$sameSpot(String before, String after, int cursor) {
        int lineFrom = before.lastIndexOf('\n', cursor - 1) + 1;
        int lineTo = before.indexOf('\n', cursor);
        boolean atEnd = lineTo < 0 ? cursor == before.length() : cursor == lineTo;
        int line = (int)
                before.substring(0, lineFrom).chars().filter(c -> c == '\n').count();
        int start = lineStart(after, line + 1);
        int end = after.indexOf('\n', start);
        if (end < 0) {
            end = after.length();
        }
        return atEnd ? end : Math.min(start + cursor - lineFrom, end);
    }

    private static void toast(DescriptionJsonFixer.Result result) {
        Component title = Component.translatable("questaddons.gui.fix_json");
        Component message;
        if (!result.unfixable().isEmpty()) {
            message = Component.translatable("questaddons.gui.fix_json.unfixable", result.fixed(), quotes(result));
        } else if (result.fixed() == 1) {
            message = Component.translatable("questaddons.gui.fix_json.fixed.one");
        } else if (result.fixed() > 0) {
            message = Component.translatable("questaddons.gui.fix_json.fixed", result.fixed());
        } else {
            message = Component.translatable("questaddons.gui.fix_json.nothing");
        }
        Minecraft.getInstance()
                .getToasts()
                .addToast(new CustomToast(title, result.unfixable().isEmpty() ? Icons.CHECK : Icons.BARRIER, message));
        details(result).forEach(Minecraft.getInstance().gui.getChat()::addMessage);
    }

    private static List<Component> details(DescriptionJsonFixer.Result result) {
        List<Component> extra = new ArrayList<>();
        if (result.droppedEvents() > 0) {
            extra.add(Component.translatable(
                    result.droppedEvents() == 1
                            ? "questaddons.gui.fix_json.removed.one"
                            : "questaddons.gui.fix_json.removed",
                    result.droppedEvents()));
        }
        if (result.mergedTexts() > 0) {
            extra.add(Component.translatable(
                    result.mergedTexts() == 1
                            ? "questaddons.gui.fix_json.merged.one"
                            : "questaddons.gui.fix_json.merged",
                    result.mergedTexts()));
        }
        result.ruleProblems().stream()
                .limit(3)
                .forEach(problem -> extra.add(Component.translatable("questaddons.gui.fix_json.rule_problem", problem)
                        .withStyle(ChatFormatting.RED)));
        result.missingRecipes().stream()
                .distinct()
                .limit(3)
                .forEach(id -> extra.add(Component.translatable("questaddons.gui.fix_json.missing_recipe", id)));
        if (!result.kinds().isEmpty()) {
            extra.add(Component.translatable(
                    "questaddons.gui.fix_json.kinds",
                    result.kinds().stream()
                            .limit(3)
                            .map(kind -> Component.translatable("questaddons.gui.fix_json.kind." + kind)
                                    .getString())
                            .collect(Collectors.joining(", "))));
        }
        return extra;
    }

    private static Component quotes(DescriptionJsonFixer.Result result) {
        String[] lines = result.text().split("\n", -1);
        List<String> shown = result.unfixable().stream()
                .limit(3)
                .map(line -> lines[line - 1].strip())
                .map(text -> "\"" + (text.length() > 20 ? text.substring(0, 20) + "..." : text) + "\"")
                .toList();
        String joined = String.join(", ", shown);
        int more = result.unfixable().size() - shown.size();
        return more > 0
                ? Component.literal(joined + " ")
                        .append(Component.translatable("questaddons.gui.fix_json.and_more", more))
                : Component.literal(joined);
    }

    private static int lineStart(String text, int line) {
        int pos = 0;
        for (int i = 1; i < line; i++) {
            pos = text.indexOf('\n', pos) + 1;
        }
        return pos;
    }
}
