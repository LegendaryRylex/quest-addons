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
    private static final int PAD = 4;
    private static final int HEADER = 14;
    private static final int SCROLL_WIDTH = 6;
    private static final int COMPACT_WIDTH = 230;
    private static final int COMPACT_HEIGHT = 150;
    private static final int COMPACT_PREVIEW = 100;
    private static final int ROW_MIN = 12;
    private static final int ROW_PREVIEW_MAX = 16;
    private static final int TILE_WIDTH = 160;
    private static final int TILE_PREVIEW = 20;
    private static final int TILE_GAP = 4;
    private static final int MARGIN = 10;
    private static final Color4I PREVIEW_BACK = Color4I.BLACK.withAlpha(60);
    private static final Color4I HOVER = Color4I.WHITE.withAlpha(33);
    private static final Color4I CURRENT = Color4I.rgb(0x55AAFF).withAlpha(60);
    private static final Color4I GHOST = Color4I.rgb(0x8A8A8A);

    private static boolean expanded;

    private final List<Entry> entries;
    private final Widget anchor;
    private final SearchBox box;
    private final SimpleButton toggle;
    private final Results results;
    private final PanelScrollBar scrollBar;
    private final List<Entry> shown = new ArrayList<>();

    public record Entry(
            Component name,
            String id,
            Icon icon,
            @Nullable Supplier<DividerTag> preview,
            boolean current,
            Runnable picked) {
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

    private DesignPicker(BaseScreen screen, Widget anchor, List<Entry> entries, int z) {
        super(screen);
        this.anchor = anchor;
        this.entries = entries;
        this.box = new SearchBox();
        this.toggle =
                new SimpleButton(this, Component.empty(), Icons.EXPAND, (button, mouse) -> {
                    expanded = !expanded;
                    layout();
                }) {
                    @Override
                    public void addMouseOverText(TooltipList list) {
                        list.add(Component.translatable(KEY + (expanded ? ".collapse" : ".expand")));
                    }
                };
        this.results = new Results();
        this.scrollBar = new PanelScrollBar(this, results);
        scrollBar.setCanAlwaysScroll(true);
        scrollBar.setScrollStep(ROW_MIN * 2);
        setExtraZlevel(z);
        filter();
    }

    public static void open(Widget anchor, List<Entry> entries, int z) {
        BaseScreen screen = anchor.getGui();
        DesignPicker picker = new DesignPicker(screen, anchor, entries, z);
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
        toggle.setIcon(expanded ? Icons.COLLAPSE : Icons.EXPAND);
        int screenW = Minecraft.getInstance().getWindow().getGuiScaledWidth();
        int screenH = Minecraft.getInstance().getWindow().getGuiScaledHeight();
        int w;
        int h;
        int x;
        int y;
        if (expanded) {
            w = screenW - MARGIN * 2;
            h = screenH - MARGIN * 2;
            x = MARGIN;
            y = MARGIN;
        } else {
            w = Math.min(COMPACT_WIDTH, screenW - MARGIN * 2);
            h = Math.min(COMPACT_HEIGHT, screenH - MARGIN * 2);
            x = Mth.clamp(anchor.getX(), MARGIN, screenW - MARGIN - w);
            int below = anchor.getY() + anchor.height;
            y = below + h <= screenH - MARGIN ? below : Math.max(MARGIN, anchor.getY() - h);
        }
        x -= screen.getX();
        y -= screen.getY();
        setPosAndSize(x, y, w, h);
        int boxWidth = w - PAD * 3 - HEADER;
        box.setPosAndSize(PAD, PAD, boxWidth, HEADER);
        toggle.setPosAndSize(w - PAD - HEADER, PAD, HEADER, HEADER);
        int listTop = PAD * 2 + HEADER;
        int listHeight = h - listTop - PAD;
        results.setPosAndSize(PAD, listTop, w - PAD * 3 - SCROLL_WIDTH, listHeight);
        scrollBar.setPosAndSize(w - PAD - SCROLL_WIDTH, listTop, SCROLL_WIDTH, listHeight);
        results.refreshWidgets();
        results.setScrollY(0);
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
        add(toggle);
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
                    Component.translatable(KEY + ".none"),
                    results.getX() + results.width / 2,
                    results.getY() + PAD,
                    GHOST,
                    Theme.CENTERED);
        }
    }

    private static int previewHeight(Entry entry, int max) {
        return entry.preview() == null
                ? 0
                : Math.min(max, DividerRender.of(entry.preview().get()).partHeight());
    }

    private static void drawPreview(GuiGraphicsExtractor graphics, Entry entry, int x, int y, int w, int h) {
        IconHelper.renderIcon(PREVIEW_BACK, graphics, x, y, w, h);
        if (entry.preview() != null) {
            DividerRender.of(entry.preview().get()).draw(graphics, x + 2, y, w - 4, h);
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
                        Component.translatable(KEY + ".search").withStyle(ChatFormatting.ITALIC),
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
            shown.forEach(entry -> add(expanded ? new Tile(this, entry) : new Row(this, entry)));
        }

        @Override
        public void alignWidgets() {
            if (!expanded) {
                int y = 0;
                for (Widget widget : widgets) {
                    widget.setPosAndSize(0, y, width, widget.height);
                    y += widget.height;
                }
                return;
            }
            int columns = Math.max(1, (width + TILE_GAP) / (TILE_WIDTH + TILE_GAP));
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

    private final class Tile extends Choice {
        private Tile(Panel panel, Entry entry) {
            super(panel, entry);
            setHeight(ROW_MIN
                    + (entry.preview() == null ? 0 : Math.max(ROW_MIN, previewHeight(entry, TILE_PREVIEW)) + 4));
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
