package dev.rylex.questaddons.mixin;

import dev.ftb.mods.ftblibrary.client.config.editable.EditableList;
import dev.ftb.mods.ftblibrary.client.config.editable.EditableString;
import dev.ftb.mods.ftblibrary.client.gui.input.Key;
import dev.ftb.mods.ftblibrary.client.gui.input.MouseButton;
import dev.ftb.mods.ftblibrary.client.gui.widget.BaseScreen;
import dev.ftb.mods.ftblibrary.client.gui.widget.MultilineTextBox;
import dev.ftb.mods.ftblibrary.client.gui.widget.Panel;
import dev.ftb.mods.ftblibrary.client.gui.widget.PanelScrollBar;
import dev.ftb.mods.ftblibrary.client.gui.widget.Widget;
import dev.ftb.mods.ftblibrary.icon.Icons;
import dev.ftb.mods.ftbquests.client.FTBQuestsClient;
import dev.ftb.mods.ftbquests.client.gui.CustomToast;
import dev.ftb.mods.ftbquests.client.gui.MultilineTextEditorScreen;
import dev.rylex.questaddons.client.ComponentJson;
import dev.rylex.questaddons.client.CustomSnippet;
import dev.rylex.questaddons.client.CustomSnippetStore;
import dev.rylex.questaddons.client.DescriptionEditor;
import dev.rylex.questaddons.client.DescriptionInsert;
import dev.rylex.questaddons.client.DescriptionJsonFixer;
import dev.rylex.questaddons.client.DescriptionPreview;
import dev.rylex.questaddons.client.EditorButton;
import dev.rylex.questaddons.client.ElementInsertion;
import dev.rylex.questaddons.client.FixerRules;
import dev.rylex.questaddons.client.ImageInsertion;
import dev.rylex.questaddons.client.InsertContext;
import dev.rylex.questaddons.client.JsonRemover;
import dev.rylex.questaddons.client.LineInsertion;
import dev.rylex.questaddons.client.LinkHover;
import dev.rylex.questaddons.client.PerLineWrap;
import dev.rylex.questaddons.client.PreviewLayout;
import dev.rylex.questaddons.client.PreviewTargets;
import dev.rylex.questaddons.client.QuestWidth;
import dev.rylex.questaddons.client.SnippetCapturePrompt;
import dev.rylex.questaddons.client.SnippetDialog;
import dev.rylex.questaddons.client.ToolbarElements;
import dev.rylex.questaddons.client.TypedCharGuard;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Whence;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.MutableComponent;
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
    private EditableList<String, EditableString> config;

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

    @Unique
    private static final int SCROLL_ROOM = 14;

    @Unique
    private InsertContext questaddons$insertContext;

    @Unique
    private DescriptionPreview questaddons$preview;

    @Unique
    private int questaddons$savedCursor;

    @Unique
    private double questaddons$savedScroll;

    @Unique
    private SnippetCapturePrompt questaddons$capturePrompt;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void questaddons$onOpen(CallbackInfo ci) {
        CustomSnippetStore.load();
        PreviewTargets.Target target = PreviewTargets.find(config);
        if (target == null) {
            return;
        }
        questaddons$preview = new DescriptionPreview(outerPanel, target.quest(), target.viewWidth(), textBox);
        PreviewLayout.resetToSetting();
    }

    @Inject(method = "alignWidgets", at = @At("HEAD"))
    private void questaddons$saveTextView(CallbackInfo ci) {
        questaddons$savedCursor = textBox.cursorPos();
        questaddons$savedScroll = textBoxPanel.getScrollY();
    }

    @Inject(method = "alignWidgets", at = @At("TAIL"))
    private void questaddons$splitForPreview(CallbackInfo ci) {
        if (questaddons$previewShown()) {
            int top = textBoxPanel.posY;
            int height = textBoxPanel.height;
            int area = questaddons$previewArea();
            int previewWidth = PreviewLayout.previewWidth(questaddons$preview.fixedWidth(), area);
            int textWidth = area - previewWidth;
            textBoxPanel.setPosAndSize(2, top, textWidth, height);
            textBoxPanel.alignWidgets();
            scrollBar.setX(2 + textWidth + 2);
            questaddons$preview.setPosAndSize(
                    2 + textWidth + SCROLL_ROOM + PreviewLayout.GAP, top, previewWidth, height);
        }
        questaddons$capturePrompt()
                .setPosAndSize(toolbarPanel.posX, toolbarPanel.posY, toolbarPanel.width, toolbarPanel.height);
        ((PanelAccessor) textBoxPanel).questaddons$setContentHeight(-1);
        textBox.seekCursor(
                Whence.ABSOLUTE,
                Math.min(questaddons$savedCursor, textBox.getText().length()));
        textBoxPanel.setScrollY(Math.max(0, Math.min(questaddons$savedScroll, textBox.height - textBoxPanel.height)));
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void questaddons$refreshTextHeight(CallbackInfo ci) {
        ((PanelAccessor) textBoxPanel).questaddons$setContentHeight(-1);
    }

    @Unique
    private boolean questaddons$previewShown() {
        return questaddons$preview != null && PreviewLayout.shown() && PreviewLayout.fits(questaddons$previewArea());
    }

    @Unique
    private int questaddons$previewArea() {
        return ((Widget) (Object) this).width - 4 - SCROLL_ROOM - PreviewLayout.GAP;
    }

    @Override
    public boolean questaddons$hasPreview() {
        return questaddons$preview != null;
    }

    @Override
    public boolean questaddons$previewFits() {
        return questaddons$preview != null && PreviewLayout.fits(questaddons$previewArea());
    }

    @Override
    public void questaddons$togglePreview() {
        if (questaddons$preview == null || !PreviewLayout.fits(questaddons$previewArea())) {
            return;
        }
        PreviewLayout.toggle();
        ((BaseScreen) (Object) this).refreshWidgets();
    }

    @Override
    public List<Widget> questaddons$previewWidgets() {
        return questaddons$previewShown() ? List.of(questaddons$preview) : List.of();
    }

    @Override
    public SnippetCapturePrompt questaddons$capturePrompt() {
        if (questaddons$capturePrompt == null) {
            questaddons$capturePrompt = new SnippetCapturePrompt(outerPanel);
        }
        return questaddons$capturePrompt;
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
        Optional<EditorButton> pressed = toolbarPanel.getWidgets().stream()
                .filter(EditorButton.class::isInstance)
                .map(EditorButton.class::cast)
                .filter(button -> button.pressedBy(key))
                .findFirst();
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
        int cursor = textBox.cursorPos();
        if (result.fixed() > 0) {
            textBox.setText(result.text());
            cursor = Math.min(cursor, result.text().length());
        }
        int selectEnd = -1;
        if (!result.unfixable().isEmpty()) {
            int line = result.unfixable().getFirst().line();
            cursor = lineStart(result.text(), line);
            selectEnd = lineStart(result.text(), line + 1) - 1;
            if (selectEnd < cursor) {
                selectEnd = result.text().length();
            }
        }
        textBox.seekCursor(Whence.ABSOLUTE, cursor);
        if (selectEnd > cursor) {
            textBox.setSelecting(true);
            textBox.seekCursor(Whence.ABSOLUTE, selectEnd);
            textBox.setSelecting(false);
        }
        textBox.setFocused(true);
        toast(result);
        report(result);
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
            int cursor = textBox.cursorPos();
            textBox.setSelecting(false);
            textBox.setText(result.text());
            textBox.seekCursor(Whence.ABSOLUTE, Math.min(cursor, result.text().length()));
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
                .getToastManager()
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
        questaddons$insertContext.questWidth(QuestWidth.description());
        if (!fresh) {
            cursorLine.ifPresent(line -> questaddons$insertContext.editLine(
                    line, replacement -> questaddons$replaceLine(lineBounds[0], lineBounds[1], replacement)));
        }
        insert.open(questaddons$insertContext);
    }

    @ModifyVariable(method = "doTextInsertion", at = @At("HEAD"), argsOnly = true)
    private Consumer<StringBuilder> questaddons$linkHover(Consumer<StringBuilder> writer) {
        return questaddons$withHover(writer);
    }

    @Unique
    private static Consumer<StringBuilder> questaddons$withHover(Consumer<StringBuilder> writer) {
        return target -> {
            StringBuilder element = new StringBuilder();
            writer.accept(element);
            target.append(LinkHover.withHover(element.toString(), I18n::get));
        };
    }

    @Inject(method = "doTextInsertion", at = @At("HEAD"), cancellable = true)
    private void questaddons$insertElement(Consumer<StringBuilder> original, CallbackInfo ci) {
        Consumer<StringBuilder> writer = questaddons$withHover(original);
        MultilineTextBox.StringExtents selected = textBox.getSelected();
        String text = textBox.getText();
        if (ToolbarElements.singleLine(text, selected.start(), selected.end())) {
            String selection = text.substring(selected.start(), selected.end());
            StringBuilder element = new StringBuilder();
            writer.accept(element);
            ToolbarElements.retext(element.toString(), selection).ifPresent(json -> {
                questaddons$put(selected.start(), selected.end(), json);
                ci.cancel();
            });
        } else {
            String selection = text.substring(selected.start(), Math.min(selected.end(), text.length()));
            PerLineWrap.apply(
                            text,
                            selected.start(),
                            selected.end(),
                            line -> {
                                StringBuilder element = new StringBuilder();
                                writer.accept(element);
                                return ToolbarElements.retext(element.toString(), selection, line);
                            },
                            (marked, element) ->
                                    ComponentJson.plainLineToJson(marked, element, FTBQuestsClient.holderLookup()))
                    .ifPresent(result -> {
                        textBox.setSelecting(false);
                        textBox.setText(result.text());
                        textBox.seekCursor(Whence.ABSOLUTE, result.cursor());
                        textBox.setFocused(true);
                        ci.cancel();
                    });
        }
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
        textBox.setText(result.text());
        textBox.seekCursor(Whence.ABSOLUTE, result.cursor());
        textBox.setFocused(true);
    }

    private void questaddons$replaceLine(int start, int end, String line) {
        String text = textBox.getText();
        ElementInsertion.Result result =
                LineInsertion.replace(text, Math.min(start, text.length()), Math.min(end, text.length()), line);
        textBox.setSelecting(false);
        textBox.setText(result.text());
        textBox.seekCursor(Whence.ABSOLUTE, result.cursor());
        textBox.setFocused(true);
    }

    @Unique
    private void questaddons$putLine(int start, String line) {
        String text = textBox.getText();
        ElementInsertion.Result result = LineInsertion.insert(text, start, line);
        textBox.setSelecting(false);
        textBox.setText(result.text());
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
        textBox.setText(result.text());
        textBox.seekCursor(Whence.ABSOLUTE, result.cursor());
        textBox.setFocused(true);
    }

    private static void toast(DescriptionJsonFixer.Result result) {
        Component title = Component.translatable("questaddons.gui.fix_json");
        Component message;
        if (!result.unfixable().isEmpty()) {
            message =
                    Component.translatable("questaddons.gui.fix_json.unfixable", result.fixed(), unfixableList(result));
        } else if (result.fixed() > 0) {
            message = result.fixed() == 1
                    ? Component.translatable("questaddons.gui.fix_json.fixed.one")
                    : Component.translatable("questaddons.gui.fix_json.fixed", result.fixed());
        } else {
            message = Component.translatable("questaddons.gui.fix_json.nothing");
        }
        Minecraft.getInstance()
                .getToastManager()
                .addToast(new CustomToast(title, result.unfixable().isEmpty() ? Icons.CHECK : Icons.BARRIER, message));
    }

    private static Component unfixableList(DescriptionJsonFixer.Result result) {
        List<DescriptionJsonFixer.Unfixable> shown =
                result.unfixable().stream().limit(3).toList();
        MutableComponent list = Component.literal(
                shown.stream().map(line -> "\"" + line.excerpt() + "\"").collect(Collectors.joining(", ")));
        int more = result.unfixable().size() - shown.size();
        if (more > 0) {
            list.append(", ").append(Component.translatable("questaddons.gui.fix_json.more", more));
        }
        return list;
    }

    private static void report(DescriptionJsonFixer.Result result) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!result.categories().isEmpty()) {
            Component names = ComponentUtils.formatList(
                    result.categories().stream()
                            .limit(3)
                            .map(key -> (Component) Component.translatable("questaddons.gui.fix_json.category." + key))
                            .toList(),
                    Component.literal(", "));
            minecraft
                    .gui
                    .getChat()
                    .addClientSystemMessage(Component.translatable("questaddons.gui.fix_json.repaired", names));
        }
        if (result.droppedEvents() > 0) {
            minecraft
                    .gui
                    .getChat()
                    .addClientSystemMessage(Component.translatable(
                            result.droppedEvents() == 1
                                    ? "questaddons.gui.fix_json.dropped.one"
                                    : "questaddons.gui.fix_json.dropped",
                            result.droppedEvents()));
        }
        if (result.mergedTexts() > 0) {
            minecraft
                    .gui
                    .getChat()
                    .addClientSystemMessage(Component.translatable(
                            result.mergedTexts() == 1
                                    ? "questaddons.gui.fix_json.merged.one"
                                    : "questaddons.gui.fix_json.merged",
                            result.mergedTexts()));
        }
        result.ruleProblems().stream().limit(3).forEach(problem -> minecraft
                .gui
                .getChat()
                .addClientSystemMessage(Component.translatable("questaddons.gui.fix_json.rule_problem", problem)
                        .withStyle(ChatFormatting.RED)));
    }

    private static int lineStart(String text, int line) {
        int pos = 0;
        for (int i = 1; i < line; i++) {
            pos = text.indexOf('\n', pos) + 1;
        }
        return pos;
    }
}
