package dev.rylex.questaddons.client.theme.ui;

import dev.ftb.mods.ftblibrary.client.gui.input.Key;
import dev.ftb.mods.ftblibrary.client.gui.theme.Theme;
import dev.ftb.mods.ftblibrary.client.gui.widget.BaseScreen;
import dev.ftb.mods.ftblibrary.client.gui.widget.ModalPanel;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

public final class EditorDialog extends ModalPanel {
    private static final int PAD = 8;

    private final Component title;
    private final Component message;

    @Nullable
    private final FlatField field;

    private final FlatButton confirm;
    private final FlatButton cancel;

    @Nullable
    private FlatButton alternate;

    private final Consumer<String> onConfirm;
    private Predicate<String> valid = text -> true;
    private Function<String, Optional<Component>> note = text -> Optional.empty();
    private boolean hasNote;
    private String notedText = "";
    private List<FormattedCharSequence> noted = List.of();
    private List<FormattedCharSequence> lines = List.of();

    private EditorDialog(
            BaseScreen screen,
            Component title,
            Component message,
            Component confirmLabel,
            boolean danger,
            @Nullable String initial,
            Consumer<String> onConfirm) {
        super(screen);
        this.title = title;
        this.message = message;
        this.onConfirm = onConfirm;
        setExtraZlevel(400);
        if (initial != null) {
            field = new FlatField(this).onEnter(this::accept).invalidWhen(() -> !valid.test(currentText()));
            field.force(initial);
        } else {
            field = null;
        }
        confirm = FlatButton.of(this, confirmLabel, this::accept)
                .style(danger ? FlatButton.Style.DANGER : FlatButton.Style.PRIMARY)
                .enabledWhen(() -> valid.test(currentText()));
        cancel = FlatButton.of(this, Component.translatable("gui.cancel"), this::dismiss);
    }

    public static EditorDialog confirm(
            BaseScreen screen,
            Component title,
            Component message,
            Component confirmLabel,
            boolean danger,
            Runnable then) {
        EditorDialog dialog = new EditorDialog(screen, title, message, confirmLabel, danger, null, text -> then.run());
        dialog.open();
        return dialog;
    }

    public static EditorDialog choose(
            BaseScreen screen,
            Component title,
            Component message,
            Component confirmLabel,
            Runnable then,
            Component alternateLabel,
            Runnable otherwise) {
        EditorDialog dialog = new EditorDialog(screen, title, message, confirmLabel, false, null, text -> then.run());
        dialog.alternate = FlatButton.of(dialog, alternateLabel, () -> {
                    dialog.dismiss();
                    otherwise.run();
                })
                .style(FlatButton.Style.DANGER);
        dialog.open();
        return dialog;
    }

    public static EditorDialog ask(
            BaseScreen screen,
            Component title,
            Component message,
            Component confirmLabel,
            String initial,
            Predicate<String> valid,
            Consumer<String> then) {
        return ask(screen, title, message, confirmLabel, initial, valid, null, then);
    }

    public static EditorDialog ask(
            BaseScreen screen,
            Component title,
            Component message,
            Component confirmLabel,
            String initial,
            Predicate<String> valid,
            @Nullable Function<String, Optional<Component>> note,
            Consumer<String> then) {
        EditorDialog dialog = new EditorDialog(screen, title, message, confirmLabel, false, initial, then);
        dialog.valid = valid;
        if (note != null) {
            dialog.note = note;
            dialog.hasNote = true;
        }
        dialog.open();
        if (dialog.field != null) {
            dialog.field.setFocused(true);
        }
        return dialog;
    }

    private String currentText() {
        return field == null ? "" : field.getText();
    }

    private void open() {
        BaseScreen gui = getGui();
        int w = Math.min(gui.width - 16, 220);
        lines = gui.getTheme().getFont().split(message, w - PAD * 2);
        int h = PAD + 12 + lines.size() * 10 + (field != null ? 20 : 0) + (hasNote ? 20 : 0) + 6 + 16 + PAD;
        setSize(w, h);
        gui.pushModalPanel(this);
        setPos((gui.width - w) / 2, Math.max(30, (gui.height - h) / 3));
    }

    private void accept() {
        if (!valid.test(currentText())) {
            return;
        }
        dismiss();
        onConfirm.accept(currentText().trim());
    }

    private void dismiss() {
        getGui().closeModalPanel(this);
    }

    @Override
    public void addWidgets() {
        if (field != null) {
            add(field);
        }
        add(cancel);
        if (alternate != null) {
            add(alternate);
        }
        add(confirm);
    }

    @Override
    public void alignWidgets() {
        int y = PAD + 12 + lines.size() * 10;
        if (field != null) {
            field.setPosAndSize(PAD, y + 2, width - PAD * 2, 14);
            y += 20;
        }
        if (hasNote) {
            y += 20;
        }
        y += 6;
        int confirmWidth = Math.max(56, confirm.preferredWidth(getGui().getTheme()));
        int cancelWidth = Math.max(50, cancel.preferredWidth(getGui().getTheme()));
        confirm.setPosAndSize(width - PAD - confirmWidth, y, confirmWidth, 16);
        int left = confirm.posX;
        if (alternate != null) {
            int alternateWidth = Math.max(56, alternate.preferredWidth(getGui().getTheme()));
            alternate.setPosAndSize(left - 4 - alternateWidth, y, alternateWidth, 16);
            left = alternate.posX;
        }
        cancel.setPosAndSize(left - 4 - cancelWidth, y, cancelWidth, 16);
    }

    @Override
    public boolean checkMouseOver(int x, int y) {
        return true;
    }

    @Override
    public boolean keyPressed(Key key) {
        if (key.is(GLFW.GLFW_KEY_ENTER) || key.is(GLFW.GLFW_KEY_KP_ENTER)) {
            accept();
            return true;
        }
        if (key.esc()) {
            dismiss();
            return true;
        }
        return super.keyPressed(key);
    }

    @Override
    public void drawBackground(GuiGraphicsExtractor graphics, Theme theme, int x, int y, int w, int h) {
        BaseScreen gui = getGui();
        Ui.fill(graphics, gui.getX(), gui.getY(), gui.width, gui.height, 0x90000000);
        Ui.fill(graphics, x, y, w, h, Ui.SURFACE);
        Ui.outline(graphics, x, y, w, h, Ui.ACCENT_DARK);
        Ui.text(graphics, theme, title, x + PAD, y + PAD, Ui.TEXT);
        int lineY = y + PAD + 12;
        for (FormattedCharSequence line : lines) {
            graphics.text(theme.getFont(), line, x + PAD, lineY, Ui.MUTED, false);
            lineY += 10;
        }
        if (hasNote) {
            String text = currentText();
            if (!text.equals(notedText)) {
                notedText = text;
                noted = (valid.test(text) ? note.apply(text.trim()) : Optional.<Component>empty())
                        .map(component -> theme.getFont().split(component, w - PAD * 2))
                        .orElse(List.of());
            }
            int noteY = lineY + (field != null ? 20 : 0) + 1;
            for (int i = 0; i < Math.min(2, noted.size()); i++) {
                graphics.text(theme.getFont(), noted.get(i), x + PAD, noteY + i * 10, Ui.WARN, false);
            }
        }
    }
}
