package dev.rylex.questaddons.client;

import dev.ftb.mods.ftblibrary.client.config.editable.EditableColor;
import dev.ftb.mods.ftblibrary.client.config.editable.EditableImageResource;
import dev.ftb.mods.ftblibrary.client.gui.WidgetType;
import dev.ftb.mods.ftblibrary.client.gui.input.Key;
import dev.ftb.mods.ftblibrary.client.gui.input.MouseButton;
import dev.ftb.mods.ftblibrary.client.gui.theme.Theme;
import dev.ftb.mods.ftblibrary.client.gui.widget.BaseScreen;
import dev.ftb.mods.ftblibrary.client.gui.widget.Button;
import dev.ftb.mods.ftblibrary.client.gui.widget.ColorSelectorPanel;
import dev.ftb.mods.ftblibrary.client.gui.widget.ContextMenuItem;
import dev.ftb.mods.ftblibrary.client.gui.widget.ModalPanel;
import dev.ftb.mods.ftblibrary.client.gui.widget.SimpleTextButton;
import dev.ftb.mods.ftblibrary.client.gui.widget.TextBox;
import dev.ftb.mods.ftblibrary.client.icon.IconHelper;
import dev.ftb.mods.ftblibrary.icon.Color4I;
import dev.ftb.mods.ftblibrary.icon.Icon;
import dev.ftb.mods.ftblibrary.icon.Icons;
import dev.ftb.mods.ftblibrary.icon.RainbowIcon;
import dev.ftb.mods.ftblibrary.util.TooltipList;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntFunction;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public final class DividerMenu extends ModalPanel {
    private static final String KEY = "questaddons.gui.insert_divider";
    private static final int WIDTH = 280;
    private static final int PAD = 4;
    private static final int TITLE = 14;
    private static final int ROW = 12;
    private static final int LABEL_WIDTH = 80;
    private static final int PREVIEW_MAX = 48;
    private static final int BUTTON_HEIGHT = 16;
    private static final int Z = 800;
    private static final Color4I PREVIEW_BACK = Color4I.BLACK.withAlpha(60);
    private static final Color4I HOVER = Color4I.WHITE.withAlpha(33);
    private static final Color4I VALUE = Color4I.rgb(0x55AAFF);
    private static final Color4I SIDE_TAG = Color4I.rgb(0x7A7A7A);
    private static final Color4I CAPPED = Color4I.rgb(0xFF5555);
    private static final int WIDTH_BOX = 60;
    private static final Color4I FIELD = Color4I.BLACK.withAlpha(90);
    private static final Color4I FIELD_FOCUSED = Color4I.BLACK.withAlpha(150);
    private static final long CAPPED_MILLIS = 4000;

    private static final String[] FLIPS = {"off", "h", "v", "hv"};

    private static DividerTag chosen = DividerTag.DEFAULT;

    private final InsertContext context;
    private final List<Row> rows;
    private final Button accept;
    private final Button cancel;
    private final WidthBox widthBox;
    private final OptionalInt maxWidth;
    private long cappedUntil;
    private DividerTag value;
    private boolean split;
    private final boolean editing;
    private boolean finished;

    private DividerMenu(BaseScreen screen, InsertContext context, DividerTag start, boolean editing) {
        super(screen);
        this.editing = editing;
        this.context = context;
        this.value = start;
        this.maxWidth = context.questWidth();
        this.widthBox = new WidthBox(this);
        this.split = !start.left().equals(DividerTag.Side.SAME_AS_BOTH)
                || !start.right().equals(DividerTag.Side.SAME_AS_BOTH);
        setExtraZlevel(Z);
        rows = List.of(
                new Row(
                        this,
                        "design",
                        () -> DividerDesigns.byId(value.design()).name(),
                        (row, button) -> pickDesign(
                                row, value.design(), false, false, design -> true, value::withDesign, false)),
                new Row(
                        this,
                        "align",
                        () -> Component.translatable(
                                KEY + ".align." + value.align().id()),
                        (row, button) -> pickEnum(
                                row,
                                DividerLayout.Align.values(),
                                value.align(),
                                "align",
                                DividerLayout.Align::id,
                                picked -> set(value.withAlign(picked)))),
                new Row(
                                this,
                                "width",
                                () -> Component.empty(),
                                (row, button) -> setWidth(
                                        (value.width() == DividerLayout.DEFAULT_WIDTH
                                                        ? maxWidth.orElse(DividerLayout.MAX_WIDTH)
                                                        : value.width())
                                                + step(button)
                                                        * (Minecraft.getInstance()
                                                                        .hasShiftDown()
                                                                ? 10
                                                                : 1),
                                        true))
                        .wheel(),
                new Row(
                                this,
                                "spacing",
                                () -> Component.literal(String.valueOf(value.spacing())),
                                (row, button) -> set(value.withSpacing(value.spacing() + step(button))))
                        .wheel(),
                new Row(
                        this,
                        "color",
                        () -> colorName(value.color(), false),
                        (row, button) -> pickColor(row, value.color(), value::withColor, false)),
                new Row(this, "split", () -> onOff(split), (row, button) -> {
                    split = !split;
                    if (!split) {
                        value = value.withSide(true, current -> DividerTag.Side.SAME_AS_BOTH)
                                .withSide(false, current -> DividerTag.Side.SAME_AS_BOTH);
                    }
                    refreshWidgets();
                }),
                new Row(
                        this,
                        "ruler",
                        this::rulerCell,
                        (row, button, scope) -> pickDesign(
                                row,
                                scope == 0
                                        ? value.ruler()
                                        : value.side(scope == 1).ruler(),
                                true,
                                false,
                                design -> design.stretchable().isPresent(),
                                id -> scope == 0
                                        ? value.withRuler(id)
                                        : value.withSide(scope == 1, current -> current.withRuler(id)),
                                scope != 0)),
                new Row(
                        this,
                        "ruler_color",
                        this::rulerColorCell,
                        (row, button, scope) -> pickColor(
                                row,
                                scope == 0
                                        ? value.rulerColor()
                                        : value.side(scope == 1).color(),
                                color -> scope == 0
                                        ? value.withRulerColor(color)
                                        : value.withSide(scope == 1, current -> current.withColor(color)),
                                scope != 0)),
                new Row(
                                this,
                                "sections",
                                this::sectionsCell,
                                (row, button, scope) -> set(
                                        scope == 0
                                                ? value.withSections(value.sections() + step(button))
                                                : value.withSide(
                                                        scope == 1,
                                                        current -> current.withSections(
                                                                (current.sections() == DividerTag.SAME
                                                                                ? value.sections()
                                                                                : current.sections())
                                                                        + step(button)))))
                        .wheel(),
                new Row(
                                this,
                                "side_flip",
                                this::sideFlipCell,
                                (row, button, scope) -> set(value.withSide(
                                        scope == 1,
                                        current -> current.withFlip(
                                                nextFlip(value.rulerFlip(scope == 1), button) ^ value.flip()))))
                        .when(() -> split),
                new Row(
                                this,
                                "ruler_animate",
                                () -> onOff(value.rulerAnimate()),
                                (row, button) -> set(value.withRulerAnimate(!value.rulerAnimate())))
                        .when(() -> render().rulerAnimated()),
                new Row(
                        this,
                        "middle",
                        () -> sourceName(value.middle(), false),
                        (row, button) -> pickDesign(
                                row,
                                value.middle(),
                                true,
                                true,
                                design -> design.middle().isPresent(),
                                value::withMiddle,
                                false)),
                new Row(
                        this,
                        "middle_color",
                        () -> colorName(value.middleColor(), false),
                        (row, button) -> pickColor(row, value.middleColor(), value::withMiddleColor, false)),
                new Row(
                                this,
                                "middle_animate",
                                () -> onOff(value.middleAnimate()),
                                (row, button) -> set(value.withMiddleAnimate(!value.middleAnimate())))
                        .when(() -> render().middleAnimated()),
                new Row(
                        this,
                        "flip",
                        () -> Component.translatable(KEY + ".flip." + FLIPS[value.flip()]),
                        (row, button) -> set(value.withFlip(nextFlip(value.flip(), button)))),
                new Row(
                                this,
                                "scale",
                                () -> Component.literal(value.scale() + "x"),
                                (row, button) -> set(value.withScale(value.scale() + step(button))))
                        .wheel());
        accept = SimpleTextButton.accept(this, mouse -> finish(true));
        cancel = SimpleTextButton.cancel(this, mouse -> finish(false));
    }

    public static void open(InsertContext context, Optional<DividerTag> existing) {
        BaseScreen screen = context.screen();
        DividerTag start = existing.orElseGet(
                () -> DividerDesigns.has(chosen.design()) ? chosen : chosen.withDesign(DividerTag.LINE));
        DividerMenu menu = new DividerMenu(screen, context, start, existing.isPresent());
        context.overlay(menu);
        menu.alignWidgets();
    }

    private static Component onOff(boolean on) {
        return on ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF;
    }

    private static int nextFlip(int flip, MouseButton button) {
        return Math.floorMod(flip + step(button), FLIPS.length);
    }

    private static int step(MouseButton button) {
        return button.isRight() ? -1 : 1;
    }

    private DividerRender render() {
        return DividerRender.of(value);
    }

    private void set(DividerTag next) {
        List<Row> before = visibleRows();
        DividerRender shown = DividerRender.of(next);
        value = next.withRulerAnimate(next.rulerAnimate() || !shown.rulerAnimated())
                .withMiddleAnimate(next.middleAnimate() || !shown.middleAnimated());
        if (before.equals(visibleRows())) {
            alignWidgets();
        } else {
            refreshWidgets();
        }
    }

    private void finish(boolean accepted) {
        if (finished) {
            return;
        }
        finished = true;
        getGui().closeModalPanel(this);
        if (accepted) {
            chosen = value;
            if (editing) {
                context.replaceLine(value.text());
            } else {
                context.putLine(value.text());
            }
        } else {
            context.cancel();
        }
    }

    @Override
    public void onClosed() {
        super.onClosed();
        context.overlayClosed(this);
        if (!finished) {
            finished = true;
            context.cancel();
        }
    }

    @Override
    public boolean checkMouseOver(int mouseX, int mouseY) {
        return true;
    }

    @Override
    public boolean keyPressed(Key key) {
        if (key.is(GLFW.GLFW_KEY_ENTER) || key.is(GLFW.GLFW_KEY_KP_ENTER)) {
            finish(true);
            return true;
        }
        return super.keyPressed(key);
    }

    @Override
    public void addWidgets() {
        visibleRows().forEach(this::add);
        add(widthBox);
        add(accept);
        add(cancel);
    }

    private int previewHeight() {
        return Math.min(PREVIEW_MAX, render().height());
    }

    @Override
    public void alignWidgets() {
        int y = TITLE + PAD;
        for (Row row : visibleRows()) {
            row.setPosAndSize(PAD, y, WIDTH - PAD * 2, ROW);
            if (row.key.equals("width")) {
                widthBox.setPosAndSize(PAD + LABEL_WIDTH - 2, y, WIDTH_BOX, ROW);
            }
            y += ROW;
        }
        y += PAD * 2 + previewHeight() + PAD;
        int buttonWidth = Math.max(accept.width, cancel.width);
        cancel.setPosAndSize(WIDTH - PAD - buttonWidth, y, buttonWidth, BUTTON_HEIGHT);
        accept.setPosAndSize(cancel.posX - 2 - buttonWidth, y, buttonWidth, BUTTON_HEIGHT);
        setSize(WIDTH, y + BUTTON_HEIGHT + PAD);
        BaseScreen screen = getGui();
        setPos((screen.width - width) / 2, (screen.height - height) / 2);
    }

    @Override
    public void drawBackground(GuiGraphicsExtractor graphics, Theme theme, int x, int y, int w, int h) {
        theme.drawContextMenuBackground(graphics, x, y, w, h);
        theme.drawString(graphics, Component.translatable(editing ? KEY + ".edit" : KEY), x + PAD, y + 4, Theme.SHADOW);
        IconHelper.renderIcon(Color4I.WHITE.withAlpha(60), graphics, x + 1, y + TITLE, w - 2, 1);
        int previewY = y + TITLE + PAD + visibleRows().size() * ROW + PAD;
        int previewH = previewHeight();
        IconHelper.renderIcon(PREVIEW_BACK, graphics, x + PAD, previewY, w - PAD * 2, previewH + PAD * 2);
        render().draw(graphics, x + PAD * 2, previewY + PAD, w - PAD * 4, previewH);
        if (maxWidth.isPresent() && System.currentTimeMillis() < cappedUntil) {
            int noticeX = widthBox.getX() + widthBox.width + PAD;
            Component notice = Component.translatable(KEY + ".width.capped", maxWidth.getAsInt());
            FormattedText shown = theme.trimStringToWidth(notice, x + w - PAD - noticeX);
            theme.drawString(graphics, shown, noticeX, widthBox.getY() + 2, CAPPED, 0);
        }
    }

    private void setWidth(int requested, boolean syncBox) {
        int width = Math.max(1, requested);
        if (maxWidth.isPresent() && width > maxWidth.getAsInt()) {
            width = maxWidth.getAsInt();
            cappedUntil = System.currentTimeMillis() + CAPPED_MILLIS;
            syncBox = true;
        }
        set(value.withWidth(width));
        if (syncBox) {
            widthBox.show(width);
        }
    }

    private static final class WidthBox extends TextBox {
        private final DividerMenu menu;
        private boolean syncing;

        private WidthBox(DividerMenu menu) {
            super(menu);
            this.menu = menu;
            ghostText = Component.translatable(KEY + ".width.default").getString();
            setMaxLength(4);
            setFilter(text -> text.chars().allMatch(Character::isDigit));
            show(menu.value.width());
        }

        private void show(int width) {
            syncing = true;
            setText(width == DividerLayout.DEFAULT_WIDTH ? "" : String.valueOf(width), false);
            syncing = false;
        }

        @Override
        public void onTextChanged() {
            if (syncing) {
                return;
            }
            String text = getText();
            if (text.isEmpty()) {
                menu.set(menu.value.withWidth(DividerLayout.DEFAULT_WIDTH));
                return;
            }
            try {
                int width = Integer.parseInt(text);
                if (width > 0) {
                    menu.setWidth(width, false);
                }
            } catch (NumberFormatException ignored) {
                show(menu.value.width());
            }
        }

        @Override
        public void drawTextBox(GuiGraphicsExtractor graphics, Theme theme, int x, int y, int w, int h) {
            IconHelper.renderIcon((isFocused() ? FIELD_FOCUSED : FIELD), graphics, x, y, w, h);
        }

        @Override
        public void addMouseOverText(TooltipList list) {
            list.add(Component.translatable(KEY + ".width"));
            list.add(Component.translatable(KEY + ".width.tooltip").withStyle(ChatFormatting.GRAY));
            menu.maxWidth.ifPresent(max ->
                    list.add(Component.translatable(KEY + ".width.max", max).withStyle(ChatFormatting.DARK_GRAY)));
        }
    }

    private List<Row> visibleRows() {
        return rows.stream().filter(row -> row.visible.getAsBoolean()).toList();
    }

    private static Component inherited(Component shown) {
        return shown.copy().withStyle(ChatFormatting.GRAY);
    }

    private Component rulerCell(int scope) {
        if (scope == 0) {
            return sourceName(value.ruler(), false);
        }
        String own = value.side(scope == 1).ruler();
        return own.equals(DividerTag.OWN) ? inherited(sourceName(value.ruler(), false)) : sourceName(own, false);
    }

    private Component rulerColorCell(int scope) {
        if (scope == 0) {
            return colorName(value.rulerColor(), false);
        }
        int own = value.side(scope == 1).color();
        return own == DividerColors.NONE ? inherited(colorName(value.rulerColor(), false)) : colorName(own, false);
    }

    private Component sectionsCell(int scope) {
        if (scope == 0) {
            return sectionsName(value.sections());
        }
        int own = value.side(scope == 1).sections();
        return own == DividerTag.SAME ? inherited(sectionsName(value.sections())) : sectionsName(own);
    }

    private Component sideFlipCell(int scope) {
        Component shown =
                Component.translatable(KEY + ".flip." + FLIPS[scope == 0 ? value.flip() : value.rulerFlip(scope == 1)]);
        return scope != 0 && value.side(scope == 1).flip() == 0 ? inherited(shown) : shown;
    }

    private static Component sectionsName(int sections) {
        if (sections == DividerTag.SAME) {
            return Component.translatable(KEY + ".side.same");
        }
        return sections == 0
                ? Component.translatable(KEY + ".sections.tile")
                : Component.literal(String.valueOf(sections));
    }

    private static Component colorName(int color, boolean sided) {
        if (color == DividerColors.NONE) {
            return Component.translatable(sided ? KEY + ".side.same" : KEY + ".color.none");
        }
        return DividerColors.name(color)
                .<Component>map(name -> Component.translatable(KEY + ".color." + name))
                .orElseGet(() -> Component.literal(DividerColors.text(color)));
    }

    private static Component sourceName(String source, boolean sided) {
        if (source.equals(DividerTag.OWN)) {
            return Component.translatable(sided ? KEY + ".side.same" : KEY + ".source.own");
        }
        if (source.equals(DividerTag.NONE)) {
            return Component.translatable(KEY + ".source.none");
        }
        return DividerDesigns.byId(source).name();
    }

    private void pickColor(Row row, int current, IntFunction<DividerTag> apply, boolean sided) {
        List<ContextMenuItem> items = new ArrayList<>();
        items.add(new ContextMenuItem(
                colorName(DividerColors.NONE, sided),
                current == DividerColors.NONE ? Icons.CHECK : Icon.empty(),
                button -> set(apply.apply(DividerColors.NONE))));
        items.add(new ContextMenuItem(
                Component.translatable(KEY + ".color.rainbow"),
                RainbowIcon.RAINBOW,
                button -> set(apply.apply(DividerColors.RAINBOW))));
        DividerColors.named()
                .forEach((name, rgb) -> items.add(new ContextMenuItem(
                        Component.translatable(KEY + ".color." + name),
                        Color4I.rgb(rgb),
                        button -> set(apply.apply(rgb)))));
        boolean custom = current >= 0 && DividerColors.name(current).isEmpty();
        items.add(new ContextMenuItem(
                custom
                        ? Component.translatable(KEY + ".color.custom_value", DividerColors.text(current))
                        : Component.translatable(KEY + ".color.custom"),
                custom ? Color4I.rgb(current) : Icons.COLOR_RGB,
                button -> pickCustomColor(current, apply)));
        OptionMenu.openBelow(row, items);
    }

    private void pickCustomColor(int current, IntFunction<DividerTag> apply) {
        EditableColor config = new EditableColor();
        config.setValue(Color4I.rgb(current >= 0 ? current : 0xFFFFFF));
        ColorSelectorPanel panel = ColorSelectorPanel.popupAtMouse(getGui(), config, accepted -> {
            if (accepted && config.getValue() != null) {
                set(apply.apply(config.getValue().rgb() & 0xFFFFFF));
            }
        });
        panel.setExtraZlevel(Z + 100);
    }

    private void pickTexture(String current, Function<String, DividerTag> apply) {
        EditableImageResource config = new EditableImageResource();
        if (DividerTag.isTexture(current)) {
            int hash = current.indexOf('#');
            Identifier texture = Identifier.tryParse(hash < 0 ? current : current.substring(0, hash));
            if (texture != null) {
                config.setValue(texture);
            }
        }
        BaseScreen screen = getGui();
        config.onClicked(this, MouseButton.LEFT, accepted -> {
            screen.openGui();
            Identifier picked = config.getValue();
            if (accepted && picked != null && !picked.equals(EditableImageResource.NONE)) {
                set(apply.apply(DividerTag.designId(picked.toString())));
            }
        });
    }

    private void pickDesign(
            Row row,
            String current,
            boolean own,
            boolean none,
            Predicate<DividerDesign> usable,
            Function<String, DividerTag> apply,
            boolean sided) {
        List<DesignPicker.Entry> entries = new ArrayList<>();
        if (own) {
            entries.add(new DesignPicker.Entry(
                    sourceName(DividerTag.OWN, sided),
                    "",
                    Icon.empty(),
                    null,
                    current.equals(DividerTag.OWN),
                    () -> set(apply.apply(DividerTag.OWN))));
            entries.add(new DesignPicker.Entry(
                    Component.translatable(KEY + ".texture"),
                    DividerTag.isTexture(current) ? current : "",
                    Icons.ART,
                    null,
                    DividerTag.isTexture(current),
                    () -> pickTexture(current, apply)));
        }
        if (none) {
            entries.add(new DesignPicker.Entry(
                    Component.translatable(KEY + ".source.none"),
                    "",
                    Icon.empty(),
                    null,
                    current.equals(DividerTag.NONE),
                    () -> set(apply.apply(DividerTag.NONE))));
        }
        DividerDesigns.all().stream().filter(usable).forEach(design -> {
            String id = design.id().toString();
            entries.add(new DesignPicker.Entry(
                    design.name(),
                    id,
                    Icon.empty(),
                    DesignPicker.divider(() -> apply.apply(id)),
                    current.equals(id),
                    () -> set(apply.apply(id))));
        });
        DesignPicker.open(row, entries, DesignPicker.Style.DIVIDERS, Z + 100);
    }

    private <E> void pickEnum(Row row, E[] values, E current, String key, Function<E, String> id, Consumer<E> picked) {
        OptionMenu.openBelow(
                row,
                Arrays.stream(values)
                        .map(option -> new ContextMenuItem(
                                Component.translatable(KEY + "." + key + "." + id.apply(option)),
                                option.equals(current) ? Icons.CHECK : Icon.empty(),
                                button -> picked.accept(option)))
                        .toList());
    }

    @FunctionalInterface
    private interface SideClick {
        void click(Row row, MouseButton button, int scope);
    }

    private final class Row extends Button {
        private final Component label;
        private final IntFunction<Component> shown;
        private final SideClick click;
        private final String key;
        private final boolean sideAware;
        private BooleanSupplier visible = () -> true;
        private boolean wheel;

        private Row(DividerMenu panel, String key, Supplier<Component> shown, BiConsumer<Row, MouseButton> click) {
            this(panel, key, scope -> shown.get(), (row, button, scope) -> click.accept(row, button), false);
        }

        private Row(DividerMenu panel, String key, IntFunction<Component> shown, SideClick click) {
            this(panel, key, shown, click, true);
        }

        private Row(DividerMenu panel, String key, IntFunction<Component> shown, SideClick click, boolean sideAware) {
            super(panel, Component.translatable(KEY + "." + key), Icon.empty());
            this.key = key;
            this.label = Component.translatable(KEY + "." + key);
            this.shown = shown;
            this.click = click;
            this.sideAware = sideAware;
        }

        private Row wheel() {
            wheel = true;
            return this;
        }

        private Row when(BooleanSupplier condition) {
            visible = condition;
            return this;
        }

        private boolean splitHere() {
            return sideAware && split;
        }

        private int cellWidth() {
            return (width - LABEL_WIDTH) / 2;
        }

        private int hoveredScope() {
            if (!splitHere()) {
                return 0;
            }
            return getMouseX() < getX() + LABEL_WIDTH + cellWidth() ? 1 : 2;
        }

        @Override
        public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
            if (wheel && scrollY != 0 && isMouseOver()) {
                click.click(this, scrollY > 0 ? MouseButton.LEFT : MouseButton.RIGHT, hoveredScope());
                return true;
            }
            return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
        }

        @Override
        public void draw(GuiGraphicsExtractor graphics, Theme theme, int x, int y, int w, int h) {
            theme.drawString(graphics, label, x + 2, y + 2, theme.getContentColor(WidgetType.NORMAL), 0);
            if (!splitHere()) {
                if (isMouseOver()) {
                    IconHelper.renderIcon(HOVER, graphics, x, y, w, h);
                }
                theme.drawString(graphics, shown.apply(0), x + LABEL_WIDTH, y + 2, VALUE, 0);
                return;
            }
            int cell = cellWidth();
            for (int scope = 1; scope <= 2; scope++) {
                int cellX = x + LABEL_WIDTH - 2 + (scope - 1) * cell;
                if (isMouseOver() && hoveredScope() == scope) {
                    IconHelper.renderIcon(HOVER, graphics, cellX, y, cell, h);
                }
                Component side = Component.translatable(KEY + (scope == 1 ? ".side.left_short" : ".side.right_short"));
                theme.drawString(graphics, side, cellX + 2, y + 2, SIDE_TAG, 0);
                int textX = cellX + 4 + theme.getStringWidth(side);
                FormattedText text = theme.trimStringToWidth(shown.apply(scope), cellX + cell - textX - 2);
                theme.drawString(graphics, text, textX, y + 2, VALUE, 0);
            }
        }

        @Override
        public void onClicked(MouseButton button) {
            playClickSound();
            click.click(this, button, hoveredScope());
        }

        @Override
        public void addMouseOverText(TooltipList list) {
            list.add(label);
            if (splitHere()) {
                list.add(Component.translatable(KEY + (hoveredScope() == 1 ? ".side.left" : ".side.right"))
                        .withStyle(ChatFormatting.AQUA));
            }
            list.add(Component.translatable(KEY + "." + key + ".tooltip").withStyle(ChatFormatting.GRAY));
        }
    }
}
