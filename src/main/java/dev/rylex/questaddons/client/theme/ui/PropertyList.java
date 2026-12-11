package dev.rylex.questaddons.client.theme.ui;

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
import dev.ftb.mods.ftbquests.quest.theme.selector.AllSelector;
import dev.rylex.questaddons.client.OptionMenu;
import dev.rylex.questaddons.client.theme.IconSpec;
import dev.rylex.questaddons.client.theme.LiveTheme;
import dev.rylex.questaddons.client.theme.ThemeCatalog;
import dev.rylex.questaddons.client.theme.ThemeSession;
import dev.rylex.questaddons.client.theme.ThemeValues;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

public final class PropertyList extends Panel {
    public enum Filter {
        ALL("all"),
        CHANGED("changed"),
        PROBLEMS("problems");

        private final String id;

        Filter(String id) {
            this.id = id;
        }

        public Component title() {
            return Component.translatable("questaddons.theme.filter." + id);
        }

        public Component tooltip() {
            return Component.translatable("questaddons.theme.filter." + id + ".tooltip");
        }
    }

    private static final String KEY = "questaddons.theme.";
    private static final String PREVIEW = "preview";
    private static final int ROW = 18;
    private static final int HEADER = 17;
    private static final int BAR = 4;
    private static final Set<String> COLLAPSED = new HashSet<>();

    @Nullable
    private static String expanded;

    private final ThemeEditorScreen editor;
    private final Map<String, PropertyRow> rows = new HashMap<>();
    private final Map<String, ValueEditor> editors = new HashMap<>();
    private final Map<String, Header> headers = new HashMap<>();
    private final Specimen specimen;
    private final Empty empty;
    private final List<Widget> order = new ArrayList<>();
    private boolean layoutPending;
    private double scroll;
    private int contentHeight;
    private boolean draggingBar;

    @Nullable
    private String revealKey;

    public PropertyList(ThemeEditorScreen editor) {
        super(editor);
        this.editor = editor;
        specimen = new Specimen(this, editor);
        empty = new Empty(this);
        setOnlyRenderWidgetsInside(true);
        setOnlyInteractWithWidgetsInside(true);
    }

    public void requestLayout() {
        layoutPending = true;
    }

    public void rebuild() {
        refreshWidgets();
    }

    public boolean isExpanded(String key) {
        return key.equals(expanded);
    }

    public void toggle(String key) {
        expanded = key.equals(expanded) ? null : key;
        if (expanded != null) {
            revealKey = expanded;
        }
        rebuild();
    }

    public void scrollToTop() {
        scroll = 0;
        setScrollY(0);
    }

    public void reveal(String key) {
        ThemeCatalog.Entry entry = ThemeCatalog.getOrOther(key);
        COLLAPSED.remove(entry.section().id());
        expanded = key;
        revealKey = key;
        if (!editor.matches(entry)) {
            editor.clearSearch();
        }
        rebuild();
    }

    private boolean collapsed(String id) {
        return COLLAPSED.contains(id) && editor.query().isEmpty() && editor.focus() == null;
    }

    private void toggleSection(String id) {
        if (!COLLAPSED.remove(id)) {
            COLLAPSED.add(id);
        }
        rebuild();
    }

    private PropertyRow row(ThemeCatalog.Entry entry) {
        return rows.computeIfAbsent(entry.key(), key -> new PropertyRow(this, entry));
    }

    private Header header(String id, Component title, Component tooltip, @Nullable ThemeCatalog.Section section) {
        return headers.computeIfAbsent(id, key -> new Header(this, id, title, tooltip, section));
    }

    private boolean passes(ThemeCatalog.Entry entry) {
        if (!editor.matches(entry)) {
            return false;
        }
        return switch (editor.filter()) {
            case ALL -> true;
            case CHANGED -> editor.scope().hasDraft(entry.key());
            case PROBLEMS -> problem(entry).isPresent();
        };
    }

    static Optional<Component> problem(ThemeCatalog.Entry entry) {
        Optional<String> rejected = LiveTheme.rejected(entry.key());
        if (rejected.isPresent()) {
            return Optional.of(Component.translatable(KEY + "problem.unreadable", rejected.get()));
        }
        return LiveTheme.resolve(entry.key(), ThemeEditor.valueContext(), true)
                .flatMap(resolved -> ThemeValues.problem(entry, resolved.raw(), ThemeEditor.valueContext()));
    }

    @Override
    public void addWidgets() {
        order.clear();
        if (editor.query().isEmpty() && editor.filter() == Filter.ALL && editor.focus() == null) {
            Header previewHeader = header(
                    PREVIEW,
                    Component.translatable(KEY + "section.preview"),
                    Component.translatable(KEY + "section.preview.tooltip"),
                    null);
            order.add(previewHeader);
            if (!collapsed(PREVIEW)) {
                order.add(specimen);
            }
        }
        Set<String> known = LiveTheme.knownKeys();
        for (ThemeCatalog.Section section : ThemeCatalog.Section.values()) {
            List<ThemeCatalog.Entry> entries = new ArrayList<>();
            for (ThemeCatalog.Entry entry : ThemeCatalog.in(section, known)) {
                if (passes(entry)) {
                    entries.add(entry);
                }
            }
            if (entries.isEmpty()) {
                continue;
            }
            Header header = header(section.id(), section.title(), section.tooltip(), section);
            header.count = entries.size();
            order.add(header);
            if (collapsed(section.id())) {
                continue;
            }
            for (ThemeCatalog.Entry entry : entries) {
                order.add(row(entry));
                if (entry.key().equals(expanded)) {
                    ValueEditor valueEditor =
                            editors.computeIfAbsent(entry.key(), key -> Editors.create(this, editor, entry));
                    order.add(valueEditor);
                }
            }
        }
        if (order.stream().noneMatch(widget -> widget instanceof PropertyRow)) {
            order.add(empty);
        }
        order.forEach(this::add);
    }

    @Override
    public void alignWidgets() {
        int w = width - BAR - 2;
        int y = 0;
        for (Widget widget : order) {
            int h;
            if (widget instanceof ValueEditor valueEditor) {
                h = valueEditor.preferredHeight(w);
            } else if (widget instanceof Specimen) {
                h = specimen.preferredHeight(w);
            } else if (widget instanceof Header) {
                h = HEADER;
            } else if (widget instanceof Empty) {
                h = 40;
            } else {
                h = ROW;
            }
            widget.setPosAndSize(0, y, w, h);
            if (widget instanceof Panel panel) {
                panel.alignWidgets();
            }
            y += h + (widget instanceof ValueEditor ? 3 : widget instanceof Specimen ? 4 : 0);
        }
        contentHeight = y;
        if (revealKey != null) {
            PropertyRow row = rows.get(revealKey);
            revealKey = null;
            if (row != null && order.contains(row)) {
                int index = order.indexOf(row);
                int bottom = row.posY + ROW;
                if (index + 1 < order.size() && order.get(index + 1) instanceof ValueEditor next) {
                    bottom = next.posY + next.height;
                }
                if (row.posY < scroll) {
                    scroll = row.posY - HEADER;
                } else if (bottom > scroll + height) {
                    scroll = Math.min(row.posY - HEADER, bottom - height + 4);
                }
            }
        }
        clampScroll();
    }

    private void clampScroll() {
        scroll = Mth.clamp(scroll, 0, Math.max(0, contentHeight - height));
        setScrollY(scroll);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (!isMouseOver()) {
            return false;
        }
        if (super.mouseScrolled(mouseX, mouseY, scrollX, scrollY)) {
            return true;
        }
        scroll -= scrollY * 26;
        clampScroll();
        return true;
    }

    @Override
    public boolean scrollPanel(double scrollX, double scrollY) {
        return false;
    }

    private boolean overBar() {
        return contentHeight > height && isMouseOver() && getMouseX() >= getX() + width - BAR - 1;
    }

    @Override
    public boolean mousePressed(MouseButton button) {
        if (button.isLeft() && overBar()) {
            draggingBar = true;
            dragBar();
            return true;
        }
        return super.mousePressed(button);
    }

    private void dragBar() {
        int thumb = thumbHeight();
        double t = (getMouseY() - getY() - thumb / 2.0) / Math.max(1, height - thumb);
        scroll = Mth.clamp(t, 0, 1) * (contentHeight - height);
        clampScroll();
    }

    private int thumbHeight() {
        return Math.max(18, height * height / Math.max(1, contentHeight));
    }

    @Override
    public void draw(GuiGraphicsExtractor graphics, Theme theme, int x, int y, int w, int h) {
        if (layoutPending) {
            layoutPending = false;
            alignWidgets();
        }
        if (draggingBar) {
            if (isMouseButtonDown(MouseButton.LEFT)) {
                dragBar();
            } else {
                draggingBar = false;
            }
        }
        setScrollY(scroll);
        super.draw(graphics, theme, x, y, w, h);
        if (contentHeight > h) {
            int thumb = thumbHeight();
            int top = y + (int) Math.round(scroll / Math.max(1, contentHeight - h) * (h - thumb));
            Ui.fill(graphics, x + w - BAR, y, BAR, h, 0x40000000);
            Ui.fill(graphics, x + w - BAR, top, BAR, thumb, draggingBar || overBar() ? Ui.MUTED : Ui.LINE);
        }
    }

    public static Component summary(ThemeCatalog.Entry entry, String raw) {
        if (raw.isEmpty()) {
            return Component.translatable(KEY + "value.unset");
        }
        Set<String> variables = LiveTheme.variables(raw);
        if (raw.matches("\\{\\{\\w+}}")) {
            return Component.translatable(
                    KEY + "value.linked",
                    ThemeCatalog.getOrOther(variables.iterator().next()).name());
        }
        return switch (entry.kind()) {
            case COLOR ->
                Component.literal(raw.toUpperCase(Locale.ROOT).startsWith("#") ? raw.toUpperCase(Locale.ROOT) : raw);
            case NUMBER, TEXT -> Component.literal(raw);
            case TOGGLE -> Component.translatable(raw.trim().equals("1") ? "options.on" : "options.off");
            case ICON -> {
                IconSpec spec = IconSpec.parse(raw);
                if (spec.layers().size() > 1) {
                    yield Component.translatable(
                            KEY + "value.layers", spec.layers().size());
                }
                if (spec.layers().isEmpty()) {
                    yield Component.translatable(KEY + "value.unset");
                }
                String base = spec.layers().getFirst().base();
                IconEditor.Kind kind = IconEditor.Kind.of(base);
                yield kind == IconEditor.Kind.THEME
                        ? Component.translatable(
                                KEY + "value.linked",
                                ThemeCatalog.getOrOther(base.replace("{", "").replace("}", ""))
                                        .name())
                        : kind.title();
            }
        };
    }

    private final class PropertyRow extends Widget {
        private final ThemeCatalog.Entry entry;

        PropertyRow(Panel parent, ThemeCatalog.Entry entry) {
            super(parent);
            this.entry = entry;
        }

        private boolean overReset() {
            return editor.scope().hasDraft(entry.key()) && isMouseOver() && getMouseX() >= getX() + width - 14;
        }

        @Override
        public boolean mousePressed(MouseButton button) {
            if (!isMouseOver()) {
                return false;
            }
            playClickSound();
            if (button.isRight()) {
                openMenu();
            } else if (overReset()) {
                editor.scope().reset(entry.key());
            } else {
                toggle(entry.key());
            }
            return true;
        }

        private String effective() {
            return LiveTheme.resolve(entry.key(), ThemeEditor.valueContext(), true)
                    .map(LiveTheme.Resolved::raw)
                    .orElse("");
        }

        private void openMenu() {
            List<ContextMenuItem> items = new ArrayList<>();
            items.add(new ContextMenuItem(
                    Component.translatable(KEY + "row.copy"), Icons.NOTES, button -> setClipboardString(effective())));
            String clip = getClipboardString().trim();
            ContextMenuItem paste =
                    new ContextMenuItem(Component.translatable(KEY + "row.paste"), Icons.DOWN, button -> editor.scope()
                            .write(entry.key(), clip));
            items.add(clip.isEmpty() || clip.contains("\n") ? paste.setEnabled(false) : paste);
            items.add(new ContextMenuItem(
                    Component.translatable(KEY + "row.copy_key"),
                    Icons.INFO,
                    button -> setClipboardString(entry.key())));
            ContextMenuItem reset = new ContextMenuItem(
                    Component.translatable(KEY + "row.reset"), Icons.REFRESH, button -> editor.scope()
                            .reset(entry.key()));
            items.add(editor.scope().hasDraft(entry.key()) ? reset : reset.setEnabled(false));
            OptionMenu.openBelow(this, items);
        }

        @Override
        public void draw(GuiGraphicsExtractor graphics, Theme theme, int x, int y, int w, int h) {
            boolean open = isExpanded(entry.key());
            boolean edited = editor.scope().hasDraft(entry.key());
            if (open) {
                Ui.fill(graphics, x, y, w, h, Ui.SELECTED);
            } else if (isMouseOver()) {
                Ui.fill(graphics, x, y, w, h, Ui.HOVER);
            }
            if (edited) {
                Ui.fill(graphics, x, y + 2, 2, h - 4, Ui.ACCENT);
            }
            String raw = effective();
            drawPreview(graphics, theme, x + 5, y + 3, 12, raw);
            int nameX = x + 22;
            Component name = entry.name();
            Component value = summary(entry, raw);
            int right = x + w - (edited ? 16 : 4);
            int valueWidth = Math.min(theme.getStringWidth(value), (w - 30) * 2 / 5);
            int nameWidth = right - valueWidth - 6 - nameX;
            boolean unsaved = editor.scope().unsaved(entry.key());
            if (unsaved) {
                nameWidth -= 7;
            }
            Optional<Component> problem = problem(entry);
            if (problem.isPresent()) {
                nameWidth -= 9;
            }
            Ui.textFit(graphics, theme, name, nameX, y + 5, nameWidth, open || isMouseOver() ? 0xFFFFFFFF : Ui.TEXT);
            int markX = nameX + Math.min(theme.getStringWidth(name), nameWidth) + 3;
            if (unsaved) {
                Ui.fill(graphics, markX, y + 7, 4, 4, Ui.CHANGED);
                markX += 7;
            }
            if (problem.isPresent()) {
                Ui.text(graphics, theme, "!", markX + 2, y + 5, Ui.WARN);
            }
            Ui.textFit(graphics, theme, value, right - valueWidth, y + 5, valueWidth, edited ? Ui.ACCENT : Ui.FAINT);
            if (edited) {
                boolean hover = overReset();
                if (hover) {
                    Ui.fill(graphics, x + w - 14, y + 2, 13, h - 4, Ui.HOVER);
                }
                IconHelper.renderIcon(Icons.REFRESH, graphics, x + w - 12, y + 5, 8, 8);
            }
        }

        private void drawPreview(GuiGraphicsExtractor graphics, Theme theme, int x, int y, int size, String raw) {
            switch (entry.kind()) {
                case COLOR -> {
                    Color4I color = LiveTheme.color(entry.key(), ThemeEditor.valueContext());
                    Ui.swatch(graphics, x, y, size, size, color.isEmpty() ? 0 : color.rgba());
                }
                case ICON -> {
                    Ui.checker(graphics, x, y, size, size);
                    Icon icon = LiveTheme.icon(entry.key(), ThemeEditor.valueContext());
                    if (!icon.isEmpty()) {
                        IconHelper.renderIcon(icon, graphics, x, y, size, size);
                    }
                    Ui.outline(graphics, x, y, size, size, 0x80000000);
                }
                case NUMBER -> {
                    double value = LiveTheme.number(entry.key(), ThemeEditor.valueContext(), entry.min());
                    double max = entry.max() > 20 ? Math.min(entry.max(), 50) : entry.max();
                    float t = (float) Mth.clamp((value - entry.min()) / Math.max(0.0001, max - entry.min()), 0, 1);
                    Ui.fill(graphics, x, y + 4, size, 4, Ui.FIELD);
                    Ui.fill(graphics, x, y + 4, Math.max(1, Math.round(size * t)), 4, Ui.ACCENT);
                }
                case TOGGLE -> {
                    boolean on = raw.trim().equals("1");
                    Ui.fill(graphics, x, y + 3, size, 6, on ? Ui.ACCENT_DARK : Ui.FIELD);
                    Ui.fill(graphics, on ? x + size - 5 : x, y + 2, 5, 8, Ui.TEXT);
                }
                case TEXT -> IconHelper.renderIcon(Icons.NOTES, graphics, x + 2, y + 2, 8, 8);
            }
        }

        @Override
        public void addMouseOverText(TooltipList list) {
            if (overReset()) {
                list.add(Component.translatable(KEY + "row.reset"));
                list.add(Component.translatable(KEY + "row.reset.tooltip").withStyle(ChatFormatting.GRAY));
                return;
            }
            list.add(entry.name());
            list.add(Component.literal(entry.key()).withStyle(ChatFormatting.DARK_GRAY));
            entry.tooltip().ifPresent(tip -> list.add(tip.copy().withStyle(ChatFormatting.GRAY)));
            Optional<LiveTheme.Resolved> resolved = LiveTheme.resolve(entry.key(), ThemeEditor.valueContext(), true);
            if (resolved.isPresent()) {
                String source = resolved.get().source() == AllSelector.INSTANCE
                        ? "[*]"
                        : "[" + resolved.get().source() + "]";
                boolean mine = editor.scope().hasDraft(entry.key());
                list.add(Component.translatable(KEY + (mine ? "row.from_you" : "row.from_pack"), source)
                        .withStyle(ChatFormatting.GRAY));
                Optional<String> pack = LiveTheme.resolve(entry.key(), ThemeEditor.valueContext(), false)
                        .map(LiveTheme.Resolved::raw);
                if (mine && pack.isPresent()) {
                    list.add(Component.translatable(KEY + "row.pack_value", pack.get())
                            .withStyle(ChatFormatting.DARK_GRAY));
                }
            } else {
                list.add(Component.translatable(KEY + "row.not_set").withStyle(ChatFormatting.GRAY));
            }
            problem(entry).ifPresent(problem -> list.add(problem.copy().withStyle(ChatFormatting.RED)));
            list.add(Component.translatable(KEY + "row.hint").withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    private final class Header extends Widget {
        private final String id;
        private final Component title;
        private final Component tooltip;

        @Nullable
        private final ThemeCatalog.Section section;

        private int count;

        Header(Panel parent, String id, Component title, Component tooltip, @Nullable ThemeCatalog.Section section) {
            super(parent);
            this.id = id;
            this.title = title;
            this.tooltip = tooltip;
            this.section = section;
        }

        private List<String> editedKeys() {
            List<String> keys = new ArrayList<>();
            if (section != null) {
                for (ThemeCatalog.Entry entry : ThemeCatalog.in(section, LiveTheme.knownKeys())) {
                    if (editor.scope().hasDraft(entry.key())) {
                        keys.add(entry.key());
                    }
                }
            }
            return keys;
        }

        private boolean overReset() {
            return isMouseOver()
                    && getMouseX() >= getX() + width - 14
                    && !editedKeys().isEmpty();
        }

        @Override
        public boolean mousePressed(MouseButton button) {
            if (!isMouseOver()) {
                return false;
            }
            playClickSound();
            if (overReset()) {
                List<String> keys = editedKeys();
                ThemeSession.batch(() -> keys.forEach(key -> editor.scope().reset(key)));
            } else {
                toggleSection(id);
            }
            return true;
        }

        @Override
        public void draw(GuiGraphicsExtractor graphics, Theme theme, int x, int y, int w, int h) {
            Ui.fill(graphics, x, y + 1, w, h - 2, isMouseOver() ? 0xFF2B3038 : Ui.RAISED);
            Ui.chevron(graphics, x + 5, y + 6, !collapsed(id), Ui.MUTED);
            Ui.text(graphics, theme, title, x + 14, y + 5, Ui.TEXT);
            int edited = editedKeys().size();
            int right = x + w - 4;
            if (edited > 0) {
                if (overReset()) {
                    Ui.fill(graphics, x + w - 14, y + 2, 13, h - 4, Ui.HOVER);
                }
                IconHelper.renderIcon(Icons.REFRESH, graphics, x + w - 12, y + 5, 8, 8);
                right -= 14;
                Component badge = Component.translatable(KEY + "section.edited", edited);
                Ui.textRight(graphics, theme, badge, right, y + 5, Ui.ACCENT);
                right -= theme.getStringWidth(badge) + 6;
            }
            if (section != null) {
                Ui.textRight(graphics, theme, String.valueOf(count), right, y + 5, Ui.FAINT);
            }
        }

        @Override
        public void addMouseOverText(TooltipList list) {
            if (overReset()) {
                list.add(Component.translatable(KEY + "section.reset"));
                list.add(Component.translatable(KEY + "section.reset.tooltip").withStyle(ChatFormatting.GRAY));
                return;
            }
            list.add(title);
            list.add(tooltip.copy().withStyle(ChatFormatting.GRAY));
        }
    }

    private final class Empty extends Widget {
        Empty(Panel parent) {
            super(parent);
        }

        @Override
        public void draw(GuiGraphicsExtractor graphics, Theme theme, int x, int y, int w, int h) {
            String id = !editor.query().isEmpty() ? "search" : editor.focus() != null ? "focus" : editor.filter().id;
            Ui.textCentered(graphics, theme, Component.translatable(KEY + "empty." + id), x, y + 14, w, Ui.MUTED);
        }
    }
}
