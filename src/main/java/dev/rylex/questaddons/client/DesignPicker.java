package dev.rylex.questaddons.client;

import dev.ftb.mods.ftblibrary.client.gui.WidgetType;
import dev.ftb.mods.ftblibrary.client.gui.input.Key;
import dev.ftb.mods.ftblibrary.client.gui.input.MouseButton;
import dev.ftb.mods.ftblibrary.client.gui.theme.Theme;
import dev.ftb.mods.ftblibrary.client.gui.widget.BaseScreen;
import dev.ftb.mods.ftblibrary.client.gui.widget.Button;
import dev.ftb.mods.ftblibrary.client.gui.widget.ModalPanel;
import dev.ftb.mods.ftblibrary.client.gui.widget.Panel;
import dev.ftb.mods.ftblibrary.client.gui.widget.PanelScrollBar;
import dev.ftb.mods.ftblibrary.client.gui.widget.SimpleButton;
import dev.ftb.mods.ftblibrary.client.gui.widget.TextBox;
import dev.ftb.mods.ftblibrary.client.gui.widget.Widget;
import dev.ftb.mods.ftblibrary.client.icon.IconHelper;
import dev.ftb.mods.ftblibrary.icon.Color4I;
import dev.ftb.mods.ftblibrary.icon.Icon;
import dev.ftb.mods.ftblibrary.icon.Icons;
import dev.ftb.mods.ftblibrary.util.TooltipList;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

public final class DesignPicker extends ModalPanel {
    private static final String KEY = "questaddons.gui.insert_divider.picker";
    private static final String SHAPE_KEY = "questaddons.gui.shape_picker";
    private static final int PAD = 4;
    private static final int HEADER = 14;
    private static final int SCROLL_WIDTH = 6;
    private static final int COMPACT_HEIGHT = 150;
    private static final int COMPACT_PREVIEW = 100;
    private static final int ROW_MIN = 12;
    private static final int ROW_PREVIEW_MAX = 16;
    private static final int TILE_GAP = 4;
    private static final int SWATCH_NAME = 37;
    private static final int SWATCH_HEIGHT = 47;
    private static final int MARGIN = 10;
    private static final Color4I PREVIEW_BACK = Color4I.BLACK.withAlpha(60);
    private static final Color4I HOVER = Color4I.WHITE.withAlpha(33);
    private static final Color4I CURRENT = Color4I.rgb(0x55AAFF).withAlpha(60);
    private static final Color4I GHOST = Color4I.rgb(0x8A8A8A);

    private final List<Entry> entries;
    private final Widget anchor;
    private final Style style;
    private final SearchBox box;
    private final SimpleButton toggle;
    private final Results results;
    private final PanelScrollBar scrollBar;
    private final List<Entry> shown = new ArrayList<>();

    public enum Style {
        DIVIDERS(KEY, 230, 160, 20, false),
        LINES(KEY, 230, 190, 32, true),
        SHAPES(SHAPE_KEY, 458, 84, 32, false);

        private final String key;
        private final int width;
        private final int tileWidth;
        private final int tilePreview;
        private boolean expanded;

        Style(String key, int width, int tileWidth, int tilePreview, boolean expanded) {
            this.key = key;
            this.width = width;
            this.tileWidth = tileWidth;
            this.tilePreview = tilePreview;
            this.expanded = expanded;
        }
    }

    public interface Preview {
        int height();

        void draw(GuiGraphicsExtractor graphics, int x, int y, int w, int h);
    }

    private record DividerPreview(Supplier<DividerTag> tag) implements Preview {
        @Override
        public int height() {
            return DividerRender.of(tag.get()).partHeight();
        }

        @Override
        public void draw(GuiGraphicsExtractor graphics, int x, int y, int w, int h) {
            DividerRender.of(tag.get()).draw(graphics, x, y, w, h);
        }
    }

    public static Preview divider(Supplier<DividerTag> tag) {
        return new DividerPreview(tag);
    }

    public record Entry(
            Component name,
            String id,
            Icon icon,
            @Nullable Preview preview,
            boolean current,
            Runnable picked,
            @Nullable Component note) {
        public Entry(
                Component name, String id, Icon icon, @Nullable Preview preview, boolean current, Runnable picked) {
            this(name, id, icon, preview, current, picked, null);
        }

        boolean matches(String query) {
            if (query.isEmpty()) {
                return true;
            }
            String haystack = (name.getString() + " " + id).toLowerCase(Locale.ROOT);
            for (String term : query.toLowerCase(Locale.ROOT).trim().split("\\s+")) {
                if (!haystack.contains(term)) {
                    return false;
                }
            }
            return true;
        }
    }

    private DesignPicker(BaseScreen screen, Widget anchor, List<Entry> entries, Style style, int z) {
        super(screen);
        this.anchor = anchor;
        this.style = style;
        this.entries = entries;
        this.box = new SearchBox();
        this.toggle =
                new SimpleButton(this, Component.empty(), Icons.EXPAND, (button, mouse) -> {
                    style.expanded = !style.expanded;
                    layout();
                }) {
                    @Override
                    public void addMouseOverText(TooltipList list) {
                        list.add(Component.translatable(KEY + (style.expanded ? ".collapse" : ".expand")));
                    }
                };
        this.results = new Results();
        this.scrollBar = new PanelScrollBar(this, results);
        scrollBar.setCanAlwaysScroll(true);
        scrollBar.setScrollStep(ROW_MIN * 2);
        setExtraZlevel(z);
        filter();
    }

    public static void open(Widget anchor, List<Entry> entries, Style style, int z) {
        BaseScreen screen = anchor.getGui();
        DesignPicker picker = new DesignPicker(screen, anchor, entries, style, z);
        screen.pushModalPanel(picker);
        picker.layout();
        picker.box.setFocused(true);
    }

    private void filter() {
        shown.clear();
        entries.stream().filter(entry -> entry.matches(box.getText())).forEach(shown::add);
    }

    private void layout() {
        BaseScreen screen = getGui();
        toggle.setIcon(style.expanded ? Icons.COLLAPSE : Icons.EXPAND);
        int screenW = Minecraft.getInstance().getWindow().getGuiScaledWidth();
        int screenH = Minecraft.getInstance().getWindow().getGuiScaledHeight();
        int w;
        int h;
        int x;
        int y;
        if (style.expanded) {
            w = screenW - MARGIN * 2;
            h = Math.min(gridHeight(w), screenH - MARGIN * 2);
            x = MARGIN;
            y = (screenH - h) / 2;
        } else {
            w = Math.min(style.width, screenW - MARGIN * 2);
            h = Math.min(style == Style.SHAPES ? gridHeight(w) : COMPACT_HEIGHT, screenH - MARGIN * 2);
            x = Mth.clamp(anchor.getX(), MARGIN, screenW - MARGIN - w);
            int below = anchor.getY() + anchor.height;
            y = below + h <= screenH - MARGIN ? below : Math.max(MARGIN, anchor.getY() - h);
        }
        x -= screen.getX();
        y -= screen.getY();
        setPosAndSize(x, y, w, h);
        int boxWidth = style == Style.SHAPES ? w - PAD * 2 : w - PAD * 3 - HEADER;
        box.setPosAndSize(PAD, PAD, boxWidth, HEADER);
        toggle.setPosAndSize(w - PAD - HEADER, PAD, HEADER, HEADER);
        int listTop = PAD * 2 + HEADER;
        int listHeight = h - listTop - PAD;
        results.setPosAndSize(PAD, listTop, w - PAD * 3 - SCROLL_WIDTH, listHeight);
        scrollBar.setPosAndSize(w - PAD - SCROLL_WIDTH, listTop, SCROLL_WIDTH, listHeight);
        results.refreshWidgets();
        results.setScrollY(0);
    }

    private int columns(int listWidth) {
        return Math.max(1, (listWidth + TILE_GAP) / (style.tileWidth + TILE_GAP));
    }

    private int tileHeight(Entry entry) {
        if (style == Style.SHAPES) {
            return SWATCH_HEIGHT;
        }
        return ROW_MIN + (entry.preview() == null ? 0 : Math.max(ROW_MIN, previewHeight(entry, style.tilePreview)) + 4);
    }

    private int gridHeight(int panelWidth) {
        int columns = columns(panelWidth - PAD * 3 - SCROLL_WIDTH);
        int total = HEADER + PAD * 3 - TILE_GAP;
        for (int start = 0; start < entries.size(); start += columns) {
            total += TILE_GAP
                    + entries.subList(start, Math.min(entries.size(), start + columns)).stream()
                            .mapToInt(this::tileHeight)
                            .max()
                            .orElse(0);
        }
        return total;
    }

    private void pick(Entry entry) {
        getGui().closeModalPanel(this);
        entry.picked().run();
    }

    @Override
    public void addWidgets() {
        add(results);
        add(scrollBar);
        add(box);
        if (style != Style.SHAPES) {
            add(toggle);
        }
    }

    @Override
    public void alignWidgets() {}

    @Override
    public boolean keyPressed(Key key) {
        box.setFocused(true);
        return box.keyPressed(key);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        box.setFocused(true);
        return box.charTyped(event);
    }

    @Override
    public void drawBackground(GuiGraphicsExtractor graphics, Theme theme, int x, int y, int w, int h) {
        theme.drawContextMenuBackground(graphics, x, y, w, h);
        if (shown.isEmpty()) {
            theme.drawString(
                    graphics,
                    Component.translatable(style.key + ".none"),
                    results.getX() + results.width / 2,
                    results.getY() + PAD,
                    GHOST,
                    Theme.CENTERED);
        }
    }

    private static int previewHeight(Entry entry, int max) {
        return entry.preview() == null ? 0 : Math.min(max, entry.preview().height());
    }

    private static void drawPreview(GuiGraphicsExtractor graphics, Entry entry, int x, int y, int w, int h) {
        IconHelper.renderIcon(PREVIEW_BACK, graphics, x, y, w, h);
        if (entry.preview() != null) {
            entry.preview().draw(graphics, x + 2, y, w - 4, h);
        }
    }

    private final class SearchBox extends TextBox {
        private SearchBox() {
            super(DesignPicker.this);
        }

        @Override
        public void onTextChanged() {
            filter();
            results.refreshWidgets();
            results.setScrollY(0);
        }

        @Override
        public boolean mousePressed(MouseButton button) {
            return isMouseOver() && super.mousePressed(button);
        }

        @Override
        public boolean keyPressed(Key key) {
            if (key.esc()) {
                getGui().closeModalPanel(DesignPicker.this);
                return true;
            }
            if (key.enter()) {
                if (!shown.isEmpty()) {
                    pick(shown.getFirst());
                }
                return true;
            }
            return super.keyPressed(key);
        }

        @Override
        public void draw(GuiGraphicsExtractor graphics, Theme theme, int x, int y, int w, int h) {
            super.draw(graphics, theme, x, y, w, h);
            if (getText().isEmpty()) {
                theme.drawString(
                        graphics,
                        Component.translatable(style.key + ".search").withStyle(ChatFormatting.ITALIC),
                        x + 4,
                        y + (h - 8) / 2,
                        GHOST,
                        0);
            }
        }
    }

    private final class Results extends Panel {
        private Results() {
            super(DesignPicker.this);
        }

        @Override
        public void addWidgets() {
            shown.forEach(entry -> add(
                    style == Style.SHAPES
                            ? new Swatch(this, entry)
                            : style.expanded ? new Tile(this, entry) : new Row(this, entry)));
        }

        @Override
        public void alignWidgets() {
            if (style != Style.SHAPES && !style.expanded) {
                int y = 0;
                for (Widget widget : widgets) {
                    widget.setPosAndSize(0, y, width, widget.height);
                    y += widget.height;
                }
                return;
            }
            int columns = columns(width);
            int tileWidth = (width - TILE_GAP * (columns - 1)) / columns;
            int x = 0;
            int y = 0;
            int rowHeight = 0;
            for (int i = 0; i < widgets.size(); i++) {
                Widget widget = widgets.get(i);
                if (i > 0 && i % columns == 0) {
                    x = 0;
                    y += rowHeight + TILE_GAP;
                    rowHeight = 0;
                }
                widget.setPosAndSize(x, y, tileWidth, widget.height);
                rowHeight = Math.max(rowHeight, widget.height);
                x += tileWidth + TILE_GAP;
            }
        }
    }

    private abstract class Choice extends Button {
        protected final Entry entry;

        private Choice(Panel panel, Entry entry) {
            super(panel, entry.name(), entry.icon());
            this.entry = entry;
        }

        protected void drawBack(GuiGraphicsExtractor graphics, int x, int y, int w, int h) {
            if (entry.current()) {
                IconHelper.renderIcon(CURRENT, graphics, x, y, w, h);
            }
            if (isMouseOver()) {
                IconHelper.renderIcon(HOVER, graphics, x, y, w, h);
            }
        }

        protected Color4I textColor(Theme theme) {
            return theme.getContentColor(isMouseOver() ? WidgetType.MOUSE_OVER : WidgetType.NORMAL);
        }

        @Override
        public void onClicked(MouseButton button) {
            playClickSound();
            pick(entry);
        }

        @Override
        public void addMouseOverText(TooltipList list) {
            list.add(entry.name());
            if (!entry.id().isEmpty()) {
                list.add(Component.literal(entry.id()).withStyle(ChatFormatting.GRAY));
            }
            if (entry.note() != null) {
                list.add(entry.note());
            }
        }
    }

    private final class Row extends Choice {
        private Row(Panel panel, Entry entry) {
            super(panel, entry);
            setHeight(Math.max(ROW_MIN, previewHeight(entry, ROW_PREVIEW_MAX) + 2));
        }

        @Override
        public void draw(GuiGraphicsExtractor graphics, Theme theme, int x, int y, int w, int h) {
            drawBack(graphics, x, y, w, h);
            int textX = x + 2;
            if (!entry.icon().isEmpty()) {
                IconHelper.renderIcon(entry.icon(), graphics, x + 2, y + (h - 8) / 2, 8, 8);
                textX += 10;
            }
            int textY = y + (h - theme.getFontHeight() + 1) / 2;
            int previewWidth = entry.preview() == null ? 0 : COMPACT_PREVIEW;
            FormattedText name = theme.trimStringToWidth(entry.name(), w - (textX - x) - previewWidth - 4);
            theme.drawString(graphics, name, textX, textY, textColor(theme), 0);
            if (entry.preview() != null) {
                drawPreview(graphics, entry, x + w - previewWidth, y + 1, previewWidth, h - 2);
            }
        }
    }

    private final class Swatch extends Choice {
        private Swatch(Panel panel, Entry entry) {
            super(panel, entry);
            setHeight(tileHeight(entry));
        }

        @Override
        public void draw(GuiGraphicsExtractor graphics, Theme theme, int x, int y, int w, int h) {
            drawBack(graphics, x, y, w, h);
            if (entry.preview() != null) {
                int size = entry.preview().height();
                entry.preview().draw(graphics, x + (w - size) / 2, y + 3, size, size);
            }
            FormattedText name = theme.trimStringToWidth(entry.name(), w - 2);
            theme.drawString(graphics, name, x + w / 2, y + SWATCH_NAME, textColor(theme), Theme.CENTERED);
        }
    }

    private final class Tile extends Choice {
        private Tile(Panel panel, Entry entry) {
            super(panel, entry);
            setHeight(tileHeight(entry));
        }

        @Override
        public void draw(GuiGraphicsExtractor graphics, Theme theme, int x, int y, int w, int h) {
            drawBack(graphics, x, y, w, h);
            int textX = x + 2;
            if (!entry.icon().isEmpty()) {
                IconHelper.renderIcon(entry.icon(), graphics, x + 2, y + 2, 8, 8);
                textX += 10;
            }
            FormattedText name = theme.trimStringToWidth(entry.name(), w - (textX - x) - 2);
            theme.drawString(graphics, name, textX, y + 2, textColor(theme), 0);
            if (entry.preview() != null) {
                drawPreview(graphics, entry, x + 2, y + ROW_MIN, w - 4, h - ROW_MIN - 2);
            }
        }
    }
}
