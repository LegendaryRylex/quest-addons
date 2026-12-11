package dev.rylex.questaddons.client.theme.ui;

import dev.ftb.mods.ftblibrary.client.gui.input.Key;
import dev.ftb.mods.ftblibrary.client.gui.theme.Theme;
import dev.ftb.mods.ftblibrary.client.gui.widget.Panel;
import dev.ftb.mods.ftblibrary.client.gui.widget.TextBox;
import dev.ftb.mods.ftblibrary.icon.Color4I;
import dev.ftb.mods.ftblibrary.util.TooltipList;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

public class FlatField extends TextBox {
    private Consumer<String> onChange = text -> {};
    private Runnable onEnter = () -> {};
    private BooleanSupplier invalid = () -> false;

    @Nullable
    private Component tooltipTitle;

    @Nullable
    private Component tooltipBody;

    private boolean syncing;
    private String lastText = "";

    public FlatField(Panel parent) {
        super(parent);
        textColor = Color4I.rgba(Ui.TEXT);
        setMaxLength(1024);
    }

    public FlatField onChange(Consumer<String> onChange) {
        this.onChange = onChange;
        return this;
    }

    public FlatField onEnter(Runnable onEnter) {
        this.onEnter = onEnter;
        return this;
    }

    public FlatField invalidWhen(BooleanSupplier invalid) {
        this.invalid = invalid;
        return this;
    }

    public FlatField hint(String ghost) {
        ghostText = ghost;
        return this;
    }

    public FlatField describe(Component title, @Nullable Component body) {
        tooltipTitle = title;
        tooltipBody = body;
        return this;
    }

    public void show(String text) {
        if (isFocused() || getText().equals(text)) {
            return;
        }
        force(text);
    }

    public void force(String text) {
        syncing = true;
        setText(text, false);
        syncing = false;
        if (!isFocused()) {
            moveCursorToStart(false);
        }
    }

    @Override
    public void onTextChanged() {
        String text = getText();
        if (!syncing && !text.equals(lastText)) {
            lastText = text;
            onChange.accept(text);
        } else if (syncing) {
            lastText = text;
        }
    }

    @Override
    public void onEnterPressed() {
        onEnter.run();
    }

    @Override
    public boolean keyPressed(Key key) {
        if (isFocused() && key.is(GLFW.GLFW_KEY_ESCAPE)) {
            setFocused(false);
            return true;
        }
        return super.keyPressed(key);
    }

    @Override
    public void drawTextBox(GuiGraphicsExtractor graphics, Theme theme, int x, int y, int w, int h) {
        Ui.fill(graphics, x, y, w, h, Ui.FIELD);
        int border = invalid.getAsBoolean() ? Ui.WARN : isFocused() ? Ui.ACCENT : isMouseOver() ? 0xFF4A505A : Ui.LINE;
        Ui.outline(graphics, x, y, w, h, border);
    }

    @Override
    public void addMouseOverText(TooltipList list) {
        if (tooltipTitle != null) {
            list.add(tooltipTitle);
        }
        if (tooltipBody != null) {
            list.add(tooltipBody.copy().withStyle(net.minecraft.ChatFormatting.GRAY));
        }
    }
}
