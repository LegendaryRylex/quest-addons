package dev.rylex.questaddons.client.theme.ui;

import dev.ftb.mods.ftblibrary.client.gui.input.MouseButton;
import dev.ftb.mods.ftblibrary.client.gui.theme.Theme;
import dev.ftb.mods.ftblibrary.client.gui.widget.ContextMenuItem;
import dev.ftb.mods.ftblibrary.client.gui.widget.Panel;
import dev.ftb.mods.ftblibrary.client.gui.widget.Widget;
import dev.ftb.mods.ftblibrary.icon.Color4I;
import dev.ftb.mods.ftblibrary.icon.Icons;
import dev.ftb.mods.ftblibrary.util.TooltipList;
import dev.rylex.questaddons.client.OptionMenu;
import dev.rylex.questaddons.client.theme.ColorMath;
import dev.rylex.questaddons.client.theme.LiveTheme;
import dev.rylex.questaddons.client.theme.ThemeCatalog;
import dev.rylex.questaddons.client.theme.ThemeValues;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

public final class Editors {
    private static final String KEY = "questaddons.theme.editor.";

    private Editors() {}

    public static ValueEditor create(Panel parent, ThemeEditorScreen editor, ThemeCatalog.Entry entry) {
        return switch (entry.kind()) {
            case COLOR -> new ColorEditor(parent, editor, entry);
            case NUMBER -> new NumberEditor(parent, editor, entry);
            case TOGGLE -> new ToggleEditor(parent, editor, entry);
            case TEXT -> new TextEditor(parent, editor, entry);
            case ICON -> new IconEditor(parent, editor, entry);
        };
    }

    static List<ContextMenuItem> linkMenu(ThemeCatalog.Kind kind, String self, Consumer<String> pick) {
        List<ContextMenuItem> items = new ArrayList<>();
        for (ThemeCatalog.Entry other : ThemeCatalog.all()) {
            if (other.key().equals(self) || (other.kind() != kind && other.kind() != ThemeCatalog.Kind.COLOR)) {
                continue;
            }
            if (kind == ThemeCatalog.Kind.COLOR && other.kind() != ThemeCatalog.Kind.COLOR) {
                continue;
            }
            Color4I swatch = other.kind() == ThemeCatalog.Kind.COLOR
                    ? LiveTheme.color(other.key(), ThemeEditor.valueContext())
                    : Color4I.empty();
            items.add(new ContextMenuItem(
                    other.name(),
                    swatch.isEmpty() ? LiveTheme.icon(other.key(), ThemeEditor.valueContext()) : swatch,
                    button -> pick.accept("{{" + other.key() + "}}")));
        }
        return items;
    }

    static final class ColorEditor extends ValueEditor {
        private final ColorPicker picker;
        private final FlatButton link;
        private final FlatButton unlink;

        ColorEditor(Panel parent, ThemeEditorScreen editor, ThemeCatalog.Entry entry) {
            super(parent, editor, entry);
            picker = new ColorPicker(
                    this,
                    () -> {
                        Color4I color = LiveTheme.color(key(), ThemeEditor.valueContext());
                        return color.isEmpty() ? 0xFFFFFFFF : color.rgba();
                    },
                    color -> write(ColorMath.hex(color)),
                    entry.isTextColor() ? key() : null);
            link = new FlatButton(
                            this,
                            Component.translatable(KEY + "link"),
                            (button, mouse) ->
                                    OptionMenu.openBelow(button, linkMenu(ThemeCatalog.Kind.COLOR, key(), this::write)))
                    .icon(Icons.COMPASS)
                    .style(FlatButton.Style.GHOST)
                    .tooltip(
                            Component.translatable(KEY + "link"),
                            Component.translatable(KEY + "link.tooltip").withStyle(ChatFormatting.GRAY));
            unlink = FlatButton.of(this, Component.translatable(KEY + "unlink"), () -> {
                        Color4I color = LiveTheme.color(key(), ThemeEditor.valueContext());
                        write(color.isEmpty() ? null : ColorMath.hex(color.rgba()));
                    })
                    .style(FlatButton.Style.GHOST);
        }

        private boolean linked() {
            return !LiveTheme.variables(raw()).isEmpty();
        }

        @Override
        protected int bodyHeight(int width) {
            return picker.preferredHeight(width) + 16;
        }

        @Override
        protected void addBody() {
            add(picker);
            add(link);
            add(unlink);
        }

        @Override
        protected void alignBody(int x, int y, int width) {
            picker.setPosAndSize(x, y, width, picker.preferredHeight(width));
            picker.alignWidgets();
            int row = y + picker.height + 2;
            link.setPosAndSize(x, row, Math.min(link.preferredWidth(getGui().getTheme()), width - 64), 13);
            unlink.setPosAndSize(x + width - 60, row, 60, 13);
        }

        @Override
        public void drawBackground(GuiGraphicsExtractor graphics, Theme theme, int x, int y, int w, int h) {
            super.drawBackground(graphics, theme, x, y, w, h);
            boolean linked = linked();
            unlink.setWidth(linked ? 60 : 0);
            if (linked) {
                String names = String.join(", ", LiveTheme.variables(raw()));
                Ui.textFit(
                        graphics,
                        theme,
                        Component.translatable(KEY + "linked", names),
                        unlink.getX() - 120,
                        unlink.getY() + 3,
                        116,
                        Ui.ACCENT);
            }
        }
    }

    static final class NumberEditor extends ValueEditor {
        private final Slider slider;
        private final FlatField field;

        NumberEditor(Panel parent, ThemeEditorScreen editor, ThemeCatalog.Entry entry) {
            super(parent, editor, entry);
            slider = new Slider(this);
            field = new FlatField(this)
                    .onChange(text -> {
                        try {
                            double value = Double.parseDouble(text.trim());
                            if (value >= entry.min() && value <= entry.max()) {
                                write(ThemeValues.format(value));
                            }
                        } catch (NumberFormatException ignored) {
                            return;
                        }
                    })
                    .onEnter(() -> {
                        try {
                            set(Double.parseDouble(field().getText().trim()));
                        } catch (NumberFormatException broken) {
                            field().force(ThemeValues.format(value()));
                        }
                    })
                    .invalidWhen(() -> !validNumber(field().getText()));
            field.setMaxLength(16);
        }

        private FlatField field() {
            return field;
        }

        private boolean validNumber(String text) {
            try {
                double value = Double.parseDouble(text.trim());
                return value >= entry.min() && value <= entry.max();
            } catch (NumberFormatException broken) {
                return false;
            }
        }

        private double value() {
            return LiveTheme.number(key(), ThemeEditor.valueContext(), entry.min());
        }

        private double sliderMax() {
            return entry.max() > 20 ? Math.min(entry.max(), 50) : entry.max();
        }

        private void set(double value) {
            double step = entry.step() <= 0 ? 0.01 : entry.step();
            double snapped = Math.round(value / step) * step;
            double clamped = Mth.clamp(snapped, entry.min(), entry.max());
            write(ThemeValues.format(clamped));
            field.force(ThemeValues.format(clamped));
        }

        @Override
        protected int bodyHeight(int width) {
            return 26;
        }

        @Override
        protected void addBody() {
            add(slider);
            add(field);
        }

        @Override
        protected void alignBody(int x, int y, int width) {
            slider.setPosAndSize(x + 2, y + 3, width - 54, 12);
            field.setPosAndSize(x + width - 46, y + 2, 46, 14);
        }

        @Override
        public void drawBackground(GuiGraphicsExtractor graphics, Theme theme, int x, int y, int w, int h) {
            super.drawBackground(graphics, theme, x, y, w, h);
            field.show(ThemeValues.format(value()));
            Ui.text(
                    graphics,
                    theme,
                    Component.translatable(
                            KEY + "range", ThemeValues.format(entry.min()), ThemeValues.format(entry.max())),
                    slider.getX(),
                    slider.getY() + 14,
                    Ui.FAINT);
        }

        private final class Slider extends Widget {
            private boolean dragging;

            Slider(Panel parent) {
                super(parent);
            }

            @Override
            public boolean mousePressed(MouseButton button) {
                if (!isMouseOver() || !button.isLeft()) {
                    return false;
                }
                dragging = true;
                update();
                return true;
            }

            private void update() {
                float t = Mth.clamp((getMouseX() - getX()) / (float) Math.max(1, width - 1), 0, 1);
                set(entry.min() + (sliderMax() - entry.min()) * t);
            }

            @Override
            public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
                if (!isMouseOver() || scrollY == 0) {
                    return false;
                }
                double step = entry.step() <= 0 ? 0.01 : entry.step();
                set(value() + Math.signum(scrollY) * step * (isShiftKeyDown() ? 10 : 1));
                return true;
            }

            @Override
            public void draw(GuiGraphicsExtractor graphics, Theme theme, int x, int y, int w, int h) {
                if (dragging) {
                    if (isMouseButtonDown(MouseButton.LEFT)) {
                        update();
                    } else {
                        dragging = false;
                    }
                }
                double max = sliderMax();
                float t = (float) Mth.clamp((value() - entry.min()) / Math.max(0.0001, max - entry.min()), 0, 1);
                Ui.fill(graphics, x, y + h / 2 - 1, w, 3, Ui.FIELD);
                Ui.fill(graphics, x, y + h / 2 - 1, Math.round(w * t), 3, Ui.ACCENT_DARK);
                int knob = x + Math.round((w - 6) * t);
                Ui.fill(graphics, knob, y + 1, 6, h - 2, isMouseOver() || dragging ? 0xFFFFFFFF : Ui.TEXT);
                Ui.outline(graphics, knob, y + 1, 6, h - 2, 0xFF000000);
            }

            @Override
            public void addMouseOverText(TooltipList list) {
                list.add(Component.translatable(KEY + "slider.tooltip").withStyle(ChatFormatting.GRAY));
            }
        }
    }

    static final class ToggleEditor extends ValueEditor {
        private final FlatButton off;
        private final FlatButton on;

        ToggleEditor(Panel parent, ThemeEditorScreen editor, ThemeCatalog.Entry entry) {
            super(parent, editor, entry);
            off = FlatButton.of(this, Component.translatable("options.off"), () -> write("0"))
                    .activeWhen(() -> !isOn());
            on = FlatButton.of(this, Component.translatable("options.on"), () -> write("1"))
                    .activeWhen(this::isOn);
        }

        private boolean isOn() {
            return LiveTheme.expand(raw(), ThemeEditor.valueContext()).trim().equals("1");
        }

        @Override
        protected int bodyHeight(int width) {
            return 16;
        }

        @Override
        protected void addBody() {
            add(off);
            add(on);
        }

        @Override
        protected void alignBody(int x, int y, int width) {
            int half = Math.min(60, width / 2);
            off.setPosAndSize(x, y, half, 16);
            on.setPosAndSize(x + half, y, half, 16);
        }
    }

    static final class TextEditor extends ValueEditor {
        private final FlatField field;

        TextEditor(Panel parent, ThemeEditorScreen editor, ThemeCatalog.Entry entry) {
            super(parent, editor, entry);
            field = new FlatField(this).onChange(this::write);
        }

        @Override
        protected int bodyHeight(int width) {
            return 16;
        }

        @Override
        protected void addBody() {
            add(field);
        }

        @Override
        protected void alignBody(int x, int y, int width) {
            field.setPosAndSize(x, y + 1, width, 14);
        }

        @Override
        public void drawBackground(GuiGraphicsExtractor graphics, Theme theme, int x, int y, int w, int h) {
            super.drawBackground(graphics, theme, x, y, w, h);
            field.show(raw());
        }
    }

    public static final class ColorField extends Panel {
        private final Supplier<String> read;
        private final Consumer<String> write;
        private final Swatch swatch;
        private final FlatField field;

        public ColorField(Panel parent, Supplier<String> read, Consumer<String> write) {
            super(parent);
            this.read = read;
            this.write = write;
            swatch = new Swatch(this);
            field = new FlatField(this)
                    .onChange(text -> {
                        String trimmed = text.trim().toLowerCase(Locale.ROOT);
                        if (trimmed.isEmpty() || !ColorMath.parse(trimmed).isEmpty() || trimmed.startsWith("{{")) {
                            write.accept(trimmed);
                        }
                    })
                    .invalidWhen(() -> {
                        String text = fieldText().trim().toLowerCase(Locale.ROOT);
                        return !text.isEmpty()
                                && !text.startsWith("{{")
                                && ColorMath.parse(text).isEmpty();
                    })
                    .hint("#RRGGBB");
            field.setMaxLength(40);
        }

        private String fieldText() {
            return field.getText();
        }

        private int current() {
            String value = LiveTheme.expand(read.get(), ThemeEditor.valueContext());
            Color4I color = ColorMath.parse(value.toLowerCase(Locale.ROOT));
            return color.isEmpty() ? 0 : color.rgba();
        }

        @Override
        public void addWidgets() {
            add(swatch);
            add(field);
        }

        @Override
        public void alignWidgets() {
            swatch.setPosAndSize(0, 0, height, height);
            field.setPosAndSize(height + 3, 0, width - height - 3, height);
        }

        @Override
        public void drawBackground(GuiGraphicsExtractor graphics, Theme theme, int x, int y, int w, int h) {
            field.show(read.get());
        }

        private final class Swatch extends Widget {
            Swatch(Panel parent) {
                super(parent);
            }

            @Override
            public boolean mousePressed(MouseButton button) {
                if (!isMouseOver()) {
                    return false;
                }
                playClickSound();
                ColorPopup.open(this, ColorField.this::current, color -> write.accept(ColorMath.hex(color)));
                return true;
            }

            @Override
            public void draw(GuiGraphicsExtractor graphics, Theme theme, int x, int y, int w, int h) {
                Ui.swatch(graphics, x, y, w, h, current());
                if (isMouseOver()) {
                    Ui.outline(graphics, x, y, w, h, 0xFFFFFFFF);
                }
            }

            @Override
            public void addMouseOverText(TooltipList list) {
                list.add(Component.translatable(KEY + "pick_color"));
            }
        }
    }
}
