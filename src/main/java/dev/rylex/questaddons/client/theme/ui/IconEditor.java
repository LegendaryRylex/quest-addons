package dev.rylex.questaddons.client.theme.ui;

import dev.ftb.mods.ftblibrary.client.config.editable.EditableImageResource;
import dev.ftb.mods.ftblibrary.client.gui.input.MouseButton;
import dev.ftb.mods.ftblibrary.client.gui.theme.Theme;
import dev.ftb.mods.ftblibrary.client.gui.widget.ContextMenuItem;
import dev.ftb.mods.ftblibrary.client.gui.widget.Panel;
import dev.ftb.mods.ftblibrary.client.gui.widget.Widget;
import dev.ftb.mods.ftblibrary.client.icon.IconHelper;
import dev.ftb.mods.ftblibrary.icon.Color4I;
import dev.ftb.mods.ftblibrary.icon.Icon;
import dev.ftb.mods.ftblibrary.icon.Icons;
import dev.ftb.mods.ftblibrary.util.TooltipList;
import dev.rylex.questaddons.client.DesignPicker;
import dev.rylex.questaddons.client.OptionMenu;
import dev.rylex.questaddons.client.theme.ColorMath;
import dev.rylex.questaddons.client.theme.IconSpec;
import dev.rylex.questaddons.client.theme.LineDesigns;
import dev.rylex.questaddons.client.theme.LiveTheme;
import dev.rylex.questaddons.client.theme.ThemeCatalog;
import dev.rylex.questaddons.client.theme.ThemeImages;
import dev.rylex.questaddons.client.theme.ThemeValues;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

public final class IconEditor extends ValueEditor {
    private static final String KEY = "questaddons.theme.icon.";
    private static final int PREVIEW = 34;
    private static final int LAYER = 15;
    private static final int LINE = 18;
    private static final int PICKER_Z = 300;

    public enum Kind {
        NONE("none", Icons.CANCEL),
        COLOR("color", Icons.COLOR_RGB),
        TEXTURE("texture", Icons.ART),
        ITEM("item", Icons.DIAMOND),
        OUTLINE("outline", Icons.MARKER),
        THEME("theme", Icons.COMPASS),
        BUILTIN("builtin", Icons.CHECK),
        CUSTOM("custom", Icons.NOTES);

        private final String id;
        private final Icon icon;

        Kind(String id, Icon icon) {
            this.id = id;
            this.icon = icon;
        }

        public Component title() {
            return Component.translatable(KEY + "kind." + id);
        }

        public Component tooltip() {
            return Component.translatable(KEY + "kind." + id + ".tooltip");
        }

        public static Kind of(String base) {
            String lower = base.toLowerCase(Locale.ROOT);
            if (lower.isEmpty() || lower.equals("none")) {
                return NONE;
            }
            if (lower.equals("builtin")) {
                return BUILTIN;
            }
            if (lower.startsWith("hollow_rectangle:")) {
                return OUTLINE;
            }
            if (lower.startsWith("item:")) {
                return ITEM;
            }
            if (lower.matches("\\{\\{\\w+}}")) {
                return THEME;
            }
            if (lower.startsWith("color:") || !ColorMath.parse(lower).isEmpty()) {
                return COLOR;
            }
            if (ThemeImages.isLocal(lower) && lower.endsWith(".png")) {
                return TEXTURE;
            }
            if (ThemeValues.isTexturePath(lower.startsWith("part:") ? lower.substring(5) : lower)
                    || lower.matches("[a-z0-9_.-]+:[a-z0-9_./-]+")) {
                return TEXTURE;
            }
            return CUSTOM;
        }

        public String defaultBase() {
            return switch (this) {
                case NONE -> "none";
                case COLOR -> "color:#FF202020";
                case TEXTURE -> "ftblibrary:textures/gui/background_squares.png";
                case ITEM -> "item:minecraft:book";
                case OUTLINE -> "hollow_rectangle:#FFFFFFFF";
                case THEME -> "{{widget_background}}";
                case BUILTIN -> "builtin";
                case CUSTOM -> "";
            };
        }
    }

    private IconSpec spec = IconSpec.of(new ArrayList<>());
    private String seen = "\u0000";
    private String structure = "";
    private int selected;
    private int custom = -1;
    private final FlatField rawField;
    private final Preview preview;
    private final List<LayerRow> rows = new ArrayList<>();
    private final FlatButton addLayer;
    private final List<Row> detail = new ArrayList<>();

    public IconEditor(Panel parent, ThemeEditorScreen editor, ThemeCatalog.Entry entry) {
        super(parent, editor, entry);
        rawField = new FlatField(this)
                .onChange(text -> {
                    write(text);
                    load(text, false);
                })
                .describe(Component.translatable(KEY + "raw"), Component.translatable(KEY + "raw.tooltip"));
        rawField.setMaxLength(1000);
        preview = new Preview(this);
        addLayer = new FlatButton(this, Component.translatable(KEY + "add_layer"), (button, mouse) -> addLayer(button))
                .icon(Icons.ADD)
                .style(FlatButton.Style.GHOST);
        load(raw(), true);
    }

    private void load(String raw, boolean force) {
        seen = raw;
        spec = IconSpec.parse(raw);
        if (spec.layers().isEmpty()) {
            spec = IconSpec.of(new ArrayList<>(List.of(IconSpec.Layer.parse("none"))));
        }
        selected = Math.min(selected, spec.layers().size() - 1);
        String shape = shape();
        if (force || !shape.equals(structure)) {
            structure = shape;
            refreshWidgets();
            editor.list().requestLayout();
        }
    }

    private String shape() {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < spec.layers().size(); i++) {
            out.append(kindAt(i).id).append(',');
        }
        return out.append(selected).toString();
    }

    private void commit() {
        String text = spec.text();
        seen = text;
        write(text);
        rawField.force(text);
        String shape = shape();
        if (!shape.equals(structure)) {
            structure = shape;
            refreshWidgets();
            editor.list().requestLayout();
        }
    }

    private IconSpec.Layer layer() {
        return spec.layers().get(selected);
    }

    private void addLayer(Widget anchor) {
        List<ContextMenuItem> items = new ArrayList<>();
        for (Kind kind : Kind.values()) {
            if (kind == Kind.NONE || (kind == Kind.BUILTIN && !entry.builtin())) {
                continue;
            }
            items.add(new ContextMenuItem(kind.title(), kind.icon, button -> {
                if (kind == Kind.TEXTURE) {
                    browse(anchor, null, picked -> {
                        spec.layers().add(IconSpec.Layer.parse(picked));
                        selected = spec.layers().size() - 1;
                        commit();
                    });
                    return;
                }
                spec.layers().add(IconSpec.Layer.parse(kind.defaultBase()));
                selected = spec.layers().size() - 1;
                custom = kind == Kind.CUSTOM ? selected : -1;
                commit();
            }));
        }
        OptionMenu.openBelow(anchor, items);
    }

    private Kind kindAt(int index) {
        return index == custom ? Kind.CUSTOM : Kind.of(spec.layers().get(index).base());
    }

    private void pickKind(Widget anchor) {
        List<ContextMenuItem> items = new ArrayList<>();
        Kind current = kindAt(selected);
        for (Kind kind : Kind.values()) {
            if (kind == Kind.BUILTIN && !entry.builtin()) {
                continue;
            }
            items.add(new ContextMenuItem(kind.title(), kind == current ? Icons.CHECK : kind.icon, button -> {
                if (kind == kindAt(selected)) {
                    return;
                }
                custom = -1;
                if (kind == Kind.CUSTOM) {
                    custom = selected;
                    structure = "";
                    load(seen, false);
                    return;
                }
                if (kind == Kind.TEXTURE) {
                    int index = selected;
                    browse(anchor, null, picked -> {
                        if (index < spec.layers().size()) {
                            spec.layers().get(index).setBase(picked);
                            commit();
                        }
                    });
                    return;
                }
                layer().setBase(kind.defaultBase());
                commit();
            }));
        }
        OptionMenu.openBelow(anchor, items);
    }

    @Override
    protected int bodyHeight(int width) {
        int height = Math.max(PREVIEW, 14 + 4 + 13) + 4;
        height += spec.layers().size() * LAYER + 14 + 4;
        height += detail.size() * LINE;
        return height + 2;
    }

    @Override
    protected void addBody() {
        add(preview);
        add(rawField);
        rows.clear();
        for (int i = 0; i < spec.layers().size(); i++) {
            LayerRow row = new LayerRow(this, i);
            rows.add(row);
            add(row);
        }
        add(addLayer);
        buildDetail();
        detail.forEach(row -> row.parts.forEach(this::add));
    }

    private void buildDetail() {
        detail.clear();
        if (ThemeValues.needsTextureFile(entry)) {
            line(new FlatButton(this, Component.translatable(KEY + "line_designs"), (button, mouse) -> pickLine(button))
                    .icon(Icons.ART)
                    .tooltip(Component.translatable(KEY + "line_designs.tooltip")));
        }
        if (spec.layers().isEmpty()) {
            return;
        }
        Kind kind = kindAt(selected);
        line(new FlatButton(this, Component.empty(), (button, mouse) -> pickKind(button))
                .label(() ->
                        Component.translatable(KEY + "kind", kindAt(selected).title()))
                .icon(kind.icon)
                .tooltip(list -> {
                    list.add(Component.translatable(KEY + "kind.choose"));
                    list.add(kindAt(selected).tooltip().copy().withStyle(ChatFormatting.GRAY));
                }));
        switch (kind) {
            case COLOR ->
                line(labelled(
                        "fill", new Editors.ColorField(this, () -> stripPrefix(layer().base(), "color:"), value -> {
                            layer().setBase(value.isEmpty() ? "none" : "color:" + value);
                            commitLight();
                        })));
            case OUTLINE -> {
                line(labelled(
                        "outline",
                        new Editors.ColorField(this, () -> stripPrefix(layer().base(), "hollow_rectangle:"), value -> {
                            layer().setBase("hollow_rectangle:" + (value.isEmpty() ? "#FFFFFFFF" : value));
                            commitLight();
                        })));
                line(flag("round_edges", "rounded"));
            }
            case TEXTURE -> {
                FlatField path = new FlatField(this)
                        .onChange(text -> {
                            layer().setBase(text.trim());
                            commitLight();
                        })
                        .invalidWhen(() -> ThemeValues.problem(entry, layer().base(), ThemeEditor.valueContext())
                                .isPresent())
                        .describe(
                                Component.translatable(KEY + "texture"),
                                Component.translatable(KEY + "texture.tooltip"));
                line(new Row(
                        List.of(
                                path,
                                new FlatButton(
                                        this,
                                        Component.translatable(KEY + "browse"),
                                        (button, mouse) -> browse(button))),
                        56,
                        () -> path.show(layer().base())));
                line(number("tile_size", "tile_size"));
            }
            case ITEM -> {
                FlatField item = new FlatField(this)
                        .onChange(text -> {
                            layer().setBase("item:" + text.trim());
                            commitLight();
                        })
                        .invalidWhen(this::badItem)
                        .hint("minecraft:book");
                line(labelled("item", item, () -> item.show(stripPrefix(layer().base(), "item:"))));
            }
            case THEME ->
                line(new FlatButton(
                                this,
                                Component.empty(),
                                (button, mouse) -> OptionMenu.openBelow(
                                        button, Editors.linkMenu(ThemeCatalog.Kind.ICON, key(), value -> {
                                            layer().setBase(value);
                                            commit();
                                        })))
                        .label(() -> Component.translatable(
                                KEY + "theme_value",
                                ThemeCatalog.getOrOther(
                                                layer().base().replace("{", "").replace("}", ""))
                                        .name()))
                        .icon(Icons.COMPASS));
            case CUSTOM -> {
                FlatField base = new FlatField(this).onChange(text -> {
                    layer().setBase(text.trim());
                    commitLight();
                });
                line(labelled("base", base, () -> base.show(layer().base())));
            }
            case NONE, BUILTIN -> {}
        }
        if (kind != Kind.NONE && kind != Kind.BUILTIN) {
            line(labelled("tint", new Editors.ColorField(this, () -> nonNull(layer().prop("color")), value -> {
                layer().setProp("color", value.isEmpty() ? null : value);
                commitLight();
            })));
            if (kind != Kind.OUTLINE) {
                line(labelled("border", new Editors.ColorField(this, () -> nonNull(layer().prop("border")), value -> {
                    layer().setProp("border", value.isEmpty() ? null : value);
                    commitLight();
                })));
            }
            line(number("padding", "padding"));
        }
    }

    private boolean badItem() {
        String id = stripPrefix(layer().base(), "item:");
        Identifier parsed = Identifier.tryParse(id);
        return parsed == null || !BuiltInRegistries.ITEM.containsKey(parsed);
    }

    private static String nonNull(@Nullable String value) {
        return value == null ? "" : value;
    }

    private static String stripPrefix(String value, String prefix) {
        return value.toLowerCase(Locale.ROOT).startsWith(prefix) ? value.substring(prefix.length()) : value;
    }

    private void commitLight() {
        String text = spec.text();
        seen = text;
        write(text);
        rawField.force(text);
    }

    private void pickLine(Widget anchor) {
        String current = spec.layers().isEmpty() ? "" : layer().base().toLowerCase(Locale.ROOT);
        List<DesignPicker.Entry> entries = new ArrayList<>();
        for (LineDesigns.Design design : LineDesigns.all()) {
            String texture = design.texture().toString();
            entries.add(new DesignPicker.Entry(
                    design.name(),
                    texture,
                    Icon.empty(),
                    new LinePreview(design.texture()),
                    current.equals(texture),
                    () -> {
                        spec = IconSpec.of(new ArrayList<>(List.of(IconSpec.Layer.parse(texture))));
                        selected = 0;
                        custom = -1;
                        commit();
                    },
                    design.fullColour() ? Component.translatable(KEY + "line_full_colour") : null));
        }
        DesignPicker.open(anchor, entries, DesignPicker.Style.LINES, PICKER_Z);
    }

    private void browse(Widget anchor) {
        int index = selected;
        browse(anchor, layer().base(), picked -> {
            if (index < spec.layers().size()) {
                spec.layers().get(index).setBase(picked);
                commit();
            }
        });
    }

    private void browse(Widget anchor, @Nullable String current, Consumer<String> onPick) {
        OptionMenu.openBelow(
                anchor,
                List.of(
                        new ContextMenuItem(
                                Component.translatable(KEY + "browse.game"),
                                Icons.ART,
                                button -> browseGame(current, onPick)),
                        new ContextMenuItem(
                                Component.translatable(KEY + "browse.file"),
                                Icons.DOWN,
                                button -> ThemeImages.pick(onPick, editor::toast))));
    }

    private void browseGame(@Nullable String current, Consumer<String> onPick) {
        EditableImageResource config = new EditableImageResource();
        Identifier location = current == null ? null : Identifier.tryParse(current);
        if (location != null) {
            config.setValue(location);
        }
        Screen previous = Minecraft.getInstance().screen;
        config.onClicked(this, MouseButton.LEFT, accepted -> {
            Minecraft.getInstance().setScreen(previous);
            Identifier picked = config.getValue();
            if (accepted && picked != null && !picked.equals(EditableImageResource.NONE)) {
                onPick.accept(
                        ThemeValues.needsTextureFile(entry) ? ThemeValues.textureFile(picked) : picked.toString());
            }
        });
    }

    private void line(Widget widget) {
        line(new Row(List.of(widget), 0, () -> {}));
    }

    private void line(Row row) {
        detail.add(row);
    }

    private Row labelled(String label, Widget field) {
        return labelled(label, field, () -> {});
    }

    private Row labelled(String label, Widget field, Runnable sync) {
        return new Row(List.of(field), 0, sync).label(Component.translatable(KEY + "prop." + label));
    }

    private Widget flag(String prop, String label) {
        return new FlatButton(this, Component.empty(), (button, mouse) -> {
                    layer().setFlag(prop, !layer().flag(prop));
                    commitLight();
                })
                .label(() -> Component.translatable(KEY + "prop." + label))
                .activeWhen(() -> layer().flag(prop));
    }

    private Row number(String prop, String label) {
        FlatField field = new FlatField(this)
                .onChange(text -> {
                    String trimmed = text.trim();
                    if (trimmed.isEmpty()) {
                        layer().setProp(prop, null);
                    } else {
                        try {
                            Double.parseDouble(trimmed);
                            layer().setProp(prop, trimmed);
                        } catch (NumberFormatException broken) {
                            return;
                        }
                    }
                    commitLight();
                })
                .hint("-");
        field.setMaxLength(8);
        return new Row(List.of(field), 0, () -> field.show(nonNull(layer().prop(prop))))
                .label(Component.translatable(KEY + "prop." + label))
                .fixed(40);
    }

    @Override
    protected void alignBody(int x, int y, int width) {
        preview.setPosAndSize(x, y, PREVIEW, PREVIEW);
        rawField.setPosAndSize(x + PREVIEW + 5, y + 18, width - PREVIEW - 5, 14);
        int rowY = y + Math.max(PREVIEW, 31) + 4;
        for (LayerRow row : rows) {
            row.setPosAndSize(x, rowY, width, LAYER - 1);
            rowY += LAYER;
        }
        addLayer.setPosAndSize(x, rowY, Math.min(width, addLayer.preferredWidth(editor.getTheme()) + 4), 13);
        rowY += 18;
        for (Row row : detail) {
            row.align(x + 4, rowY, width - 4, LINE - 3);
            rowY += LINE;
        }
    }

    @Override
    public void drawBackground(GuiGraphicsExtractor graphics, Theme theme, int x, int y, int w, int h) {
        super.drawBackground(graphics, theme, x, y, w, h);
        String current = raw();
        if (!current.equals(seen) && !rawField.isFocused()) {
            load(current, false);
            rawField.force(current);
        } else {
            rawField.show(current);
        }
        Ui.text(graphics, theme, Component.translatable(KEY + "raw"), rawField.getX(), preview.getY() + 4, Ui.MUTED);
        if (!rows.isEmpty()) {
            Ui.fill(graphics, x + PAD, addLayer.getY() + 16, w - PAD * 2, 1, Ui.LINE);
        }
        for (Row row : detail) {
            row.drawLabel(graphics, theme, x, y);
        }
    }

    private final class Preview extends Widget {
        @Nullable
        private Icon cached;

        private String cachedFor = "";

        Preview(Panel parent) {
            super(parent);
        }

        @Override
        public void draw(GuiGraphicsExtractor graphics, Theme theme, int x, int y, int w, int h) {
            Ui.checker(graphics, x, y, w, h);
            Icon icon = LiveTheme.icon(key(), ThemeEditor.valueContext());
            String id = icon.toString();
            if (cached == null || !id.equals(cachedFor)) {
                cached = icon;
                cachedFor = id;
            }
            if (!cached.isEmpty()) {
                IconHelper.renderIcon(cached, graphics, x + 1, y + 1, w - 2, h - 2);
            }
            Ui.outline(graphics, x, y, w, h, Ui.LINE);
        }

        @Override
        public void addMouseOverText(TooltipList list) {
            list.add(Component.translatable(KEY + "preview"));
        }
    }

    private static final int BUTTON = 14;

    private final class LayerRow extends Widget {
        private final int index;

        LayerRow(Panel parent, int index) {
            super(parent);
            this.index = index;
        }

        private int buttonAt() {
            int fromRight = getX() + width - getMouseX();
            if (fromRight < 0 || !isMouseOver()) {
                return -1;
            }
            return fromRight / BUTTON;
        }

        @Override
        public boolean mousePressed(MouseButton button) {
            if (!isMouseOver() || index >= spec.layers().size()) {
                return false;
            }
            playClickSound();
            int action = buttonAt();
            if (action == 0) {
                spec.layers().remove(index);
                if (spec.layers().isEmpty()) {
                    spec.layers().add(IconSpec.Layer.parse("none"));
                }
                selected = Math.max(0, Math.min(selected, spec.layers().size() - 1));
                custom = -1;
                commit();
            } else if (action == 1 && spec.layers().size() > 1) {
                if (index >= spec.layers().size() - 1) {
                    return true;
                }
                spec.move(index, 1);
                selected = Math.min(spec.layers().size() - 1, index + 1);
                custom = -1;
                commit();
            } else if (action == 2 && spec.layers().size() > 1) {
                if (index == 0) {
                    return true;
                }
                spec.move(index, -1);
                selected = Math.max(0, index - 1);
                custom = -1;
                commit();
            } else if (selected != index) {
                selected = index;
                custom = -1;
                structure = "";
                load(seen, false);
            }
            return true;
        }

        @Override
        public void draw(GuiGraphicsExtractor graphics, Theme theme, int x, int y, int w, int h) {
            if (index >= spec.layers().size()) {
                return;
            }
            IconSpec.Layer layer = spec.layers().get(index);
            Kind kind = kindAt(index);
            boolean active = index == selected;
            Ui.fill(graphics, x, y, w, h, active ? Ui.SELECTED : isMouseOver() ? Ui.HOVER : 0);
            if (active) {
                Ui.fill(graphics, x, y, 2, h, Ui.ACCENT);
            }
            IconHelper.renderIcon(kind.icon, graphics, x + 4, y + (h - 8) / 2, 8, 8);
            Component label = Component.translatable(KEY + "layer", index + 1, kind.title());
            String summary =
                    switch (kind) {
                        case COLOR -> stripPrefix(layer.base(), "color:");
                        case OUTLINE -> stripPrefix(layer.base(), "hollow_rectangle:");
                        case TEXTURE, CUSTOM -> ThemeImages.displayName(layer.base());
                        case ITEM -> stripPrefix(layer.base(), "item:");
                        case THEME -> layer.base();
                        case NONE, BUILTIN -> "";
                    };
            int textX = x + 15;
            int buttons = spec.layers().size() > 1 ? BUTTON * 3 : BUTTON;
            int room = w - 15 - buttons - 4;
            int labelWidth = Math.min(theme.getFont().width(label), room);
            Ui.textFit(graphics, theme, label, textX, y + (h - 8) / 2, labelWidth, active ? Ui.TEXT : Ui.MUTED);
            Ui.textFit(
                    graphics,
                    theme,
                    Component.literal(summary),
                    textX + labelWidth + 6,
                    y + (h - 8) / 2,
                    room - labelWidth - 6,
                    Ui.FAINT);
            int hovered = buttonAt();
            drawButton(graphics, Icons.BIN, x + w - BUTTON, y, h, hovered == 0, true);
            if (spec.layers().size() > 1) {
                int last = spec.layers().size() - 1;
                drawButton(graphics, Icons.DOWN, x + w - BUTTON * 2, y, h, hovered == 1, index < last);
                drawButton(graphics, Icons.UP, x + w - BUTTON * 3, y, h, hovered == 2, index > 0);
            }
        }

        private void drawButton(
                GuiGraphicsExtractor graphics, Icon icon, int x, int y, int h, boolean hovered, boolean usable) {
            if (hovered && usable) {
                Ui.fill(graphics, x, y, BUTTON, h, Ui.HOVER);
            }
            int size = 9;
            Icon drawn = usable ? icon : icon.withColor(Color4I.rgba(0xFF555555));
            IconHelper.renderIcon(drawn, graphics, x + (BUTTON - size) / 2, y + (h - size) / 2, size, size);
        }

        @Override
        public void addMouseOverText(TooltipList list) {
            int action = buttonAt();
            if (action == 0) {
                list.add(Component.translatable(KEY + "remove_layer"));
            } else if (action == 1 && spec.layers().size() > 1) {
                list.add(Component.translatable(KEY + "move_down"));
            } else if (action == 2 && spec.layers().size() > 1) {
                list.add(Component.translatable(KEY + "move_up"));
            } else {
                list.add(Component.translatable(KEY + "layer.tooltip").withStyle(ChatFormatting.GRAY));
            }
        }
    }

    private static final class Row {
        private final List<Widget> parts;
        private final int trailing;
        private final Runnable sync;

        @Nullable
        private Component label;

        private int fixed;
        private int rowX;
        private int rowY;
        private int rowHeight;

        Row(List<Widget> parts, int trailing, Runnable sync) {
            this.parts = parts;
            this.trailing = trailing;
            this.sync = sync;
        }

        Row label(Component label) {
            this.label = label;
            return this;
        }

        Row fixed(int width) {
            this.fixed = width;
            return this;
        }

        void align(int x, int y, int width, int height) {
            rowX = x;
            rowY = y;
            rowHeight = height;
            int left = x + (label == null ? 0 : 52);
            int room = x + width - left;
            if (parts.size() == 1) {
                parts.getFirst().setPosAndSize(left, y, fixed > 0 ? fixed : room, height);
            } else {
                parts.getFirst().setPosAndSize(left, y, room - trailing - 3, height);
                parts.get(1).setPosAndSize(x + width - trailing, y, trailing, height);
            }
            for (Widget part : parts) {
                if (part instanceof Panel panel) {
                    panel.alignWidgets();
                }
            }
        }

        void drawLabel(GuiGraphicsExtractor graphics, Theme theme, int originX, int originY) {
            sync.run();
            if (label != null) {
                Ui.textFit(graphics, theme, label, originX + rowX, originY + rowY + (rowHeight - 8) / 2, 50, Ui.MUTED);
            }
        }
    }
}
