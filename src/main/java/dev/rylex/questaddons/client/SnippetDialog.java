package dev.rylex.questaddons.client;

import dev.ftb.mods.ftblibrary.client.gui.input.Key;
import dev.ftb.mods.ftblibrary.client.gui.theme.Theme;
import dev.ftb.mods.ftblibrary.client.gui.widget.BaseScreen;
import dev.ftb.mods.ftblibrary.client.gui.widget.ModalPanel;
import dev.rylex.questaddons.client.theme.ui.FlatButton;
import dev.rylex.questaddons.client.theme.ui.FlatField;
import dev.rylex.questaddons.client.theme.ui.Ui;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

public final class SnippetDialog extends ModalPanel {
    private static final int PAD = 8;
    private static final int WIDTH = 220;
    private static final int LINE = 10;
    private static final int PREVIEW_LINES = 4;
    private static final int Z = 900;

    private final String text;
    private final Runnable closed;
    private final FlatField name;
    private final FlatButton keybind;
    private final FlatButton save;
    private final FlatButton cancel;

    private @Nullable SnippetBind bind;
    private boolean listening;
    private @Nullable Component problem;
    private List<FormattedCharSequence> problemLines = List.of();
    private List<FormattedCharSequence> preview = List.of();

    public SnippetDialog(BaseScreen screen, String text, Runnable closed) {
        super(screen);
        this.text = text;
        this.closed = closed;
        setExtraZlevel(Z);
        name = new FlatField(this).onChange(changed -> validate());
        name.force(CustomSnippets.defaultName(text));
        keybind = FlatButton.of(this, Component.empty(), this::listen).label(this::keybindLabel);
        save = FlatButton.of(this, Component.translatable("questaddons.gui.custom.save"), this::accept)
                .style(FlatButton.Style.PRIMARY)
                .enabledWhen(() -> problem == null);
        cancel = FlatButton.of(this, Component.translatable("gui.cancel"), this::dismiss);
    }

    public void open() {
        BaseScreen gui = getGui();
        int w = Math.min(gui.width - 16, WIDTH);
        List<FormattedCharSequence> lines = gui.getTheme().getFont().split(Component.literal(text), w - PAD * 2 - 8);
        preview = lines.subList(0, Math.min(lines.size(), PREVIEW_LINES));
        setSize(w, buttonTop() + 16 + PAD);
        validate();
        gui.pushModalPanel(this);
        setPos((gui.width - w) / 2, Math.max(PAD, (gui.height - height) / 3));
        name.setFocused(true);
        name.moveCursorToEnd(false);
    }

    public boolean editorKeyPressed(Key key) {
        if (listening) {
            capture(key);
        } else if (key.esc()) {
            dismiss();
        } else if (key.enter() || key.is(GLFW.GLFW_KEY_KP_ENTER)) {
            accept();
        } else {
            super.keyPressed(key);
        }
        return true;
    }

    private void listen() {
        listening = true;
        name.setFocused(false);
    }

    private void capture(Key key) {
        int code = key.event().key();
        if (code >= GLFW.GLFW_KEY_LEFT_SHIFT && code <= GLFW.GLFW_KEY_RIGHT_SUPER) {
            return;
        }
        bind = key.esc() ? null : CustomSnippetStore.pressed(key);
        listening = false;
        TypedCharGuard.swallowNextChar();
        validate();
    }

    private void validate() {
        if (name.getText().isBlank()) {
            problem = Component.translatable("questaddons.gui.custom.no_name");
        } else {
            List<CustomSnippet> entries = CustomSnippetStore.entries();
            problem = CustomSnippets.bindProblem(entries, CustomSnippetStore.reserved(), bind)
                    .map(found -> switch (found) {
                        case NEEDS_MODIFIER -> Component.translatable("questaddons.gui.custom.needs_modifier");
                        case RESERVED -> Component.translatable("questaddons.gui.custom.reserved");
                        case TAKEN ->
                            Component.translatable(
                                    "questaddons.gui.custom.taken",
                                    CustomSnippets.holder(entries, bind)
                                            .orElseThrow()
                                            .name());
                    })
                    .orElse(null);
        }
        problemLines = problem == null
                ? List.of()
                : getGui().getTheme().getFont().split(problem, Math.min(getGui().width - 16, WIDTH) - PAD * 2);
    }

    private Component keybindLabel() {
        if (listening) {
            return Component.translatable("questaddons.gui.custom.keybind.listening");
        }
        return Component.translatable(
                "questaddons.gui.custom.keybind",
                bind == null
                        ? Component.translatable("questaddons.gui.custom.keybind.none")
                        : CustomSnippetStore.describe(bind));
    }

    private void accept() {
        if (problem != null) {
            return;
        }
        dismiss();
        CustomSnippetStore.add(new CustomSnippet(name.getText().strip(), text, bind));
    }

    private void dismiss() {
        getGui().closeModalPanel(this);
        closed.run();
    }

    private int previewHeight() {
        return preview.size() * LINE + 4;
    }

    private int nameTop() {
        return PAD + 12 + LINE + previewHeight() + 4 + LINE;
    }

    private int keybindTop() {
        return nameTop() + 18;
    }

    private int problemTop() {
        return keybindTop() + 18;
    }

    private int buttonTop() {
        return problemTop() + 2 * LINE + 2;
    }

    @Override
    public void addWidgets() {
        add(name);
        add(keybind);
        add(cancel);
        add(save);
    }

    @Override
    public void alignWidgets() {
        name.setPosAndSize(PAD, nameTop(), width - PAD * 2, 14);
        keybind.setPosAndSize(PAD, keybindTop(), width - PAD * 2, 14);
        int saveWidth = Math.max(56, save.preferredWidth(getGui().getTheme()));
        int cancelWidth = Math.max(50, cancel.preferredWidth(getGui().getTheme()));
        save.setPosAndSize(width - PAD - saveWidth, buttonTop(), saveWidth, 16);
        cancel.setPosAndSize(save.posX - 4 - cancelWidth, buttonTop(), cancelWidth, 16);
    }

    @Override
    public boolean checkMouseOver(int x, int y) {
        return true;
    }

    @Override
    public boolean clickingOutsideDismisses() {
        return false;
    }

    @Override
    public void drawBackground(GuiGraphicsExtractor graphics, Theme theme, int x, int y, int w, int h) {
        BaseScreen gui = getGui();
        Ui.fill(graphics, gui.getX(), gui.getY(), gui.width, gui.height, 0x90000000);
        Ui.fill(graphics, x, y, w, h, Ui.SURFACE);
        Ui.outline(graphics, x, y, w, h, Ui.ACCENT_DARK);
        Ui.text(graphics, theme, Component.translatable("questaddons.gui.custom.title"), x + PAD, y + PAD, Ui.TEXT);
        Ui.text(
                graphics,
                theme,
                Component.translatable("questaddons.gui.custom.text"),
                x + PAD,
                y + PAD + 12,
                Ui.MUTED);
        int boxY = y + PAD + 12 + LINE;
        Ui.fill(graphics, x + PAD, boxY, w - PAD * 2, previewHeight(), Ui.FIELD);
        for (int i = 0; i < preview.size(); i++) {
            graphics.text(theme.getFont(), preview.get(i), x + PAD + 4, boxY + 3 + i * LINE, Ui.TEXT, false);
        }
        Ui.text(
                graphics,
                theme,
                Component.translatable("questaddons.gui.custom.name"),
                x + PAD,
                y + nameTop() - LINE,
                Ui.MUTED);
        for (int i = 0; i < Math.min(2, problemLines.size()); i++) {
            graphics.text(theme.getFont(), problemLines.get(i), x + PAD, y + problemTop() + i * LINE, Ui.WARN, false);
        }
    }
}
