package dev.rylex.questaddons.client.theme.ui;

import dev.ftb.mods.ftblibrary.client.gui.input.MouseButton;
import dev.ftb.mods.ftblibrary.client.gui.theme.Theme;
import dev.ftb.mods.ftblibrary.client.gui.widget.Panel;
import dev.ftb.mods.ftblibrary.client.gui.widget.Widget;
import dev.ftb.mods.ftblibrary.client.icon.IconHelper;
import dev.ftb.mods.ftblibrary.icon.Color4I;
import dev.ftb.mods.ftblibrary.icon.Icon;
import dev.ftb.mods.ftblibrary.icon.ImageIcon;
import dev.ftb.mods.ftblibrary.util.TooltipList;
import dev.ftb.mods.ftbquests.quest.QuestObjectBase;
import dev.ftb.mods.ftbquests.quest.QuestShape;
import dev.rylex.questaddons.client.theme.LiveTheme;
import dev.rylex.questaddons.client.theme.ThemeCatalog;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

public final class Specimen extends Widget {
    private static final String KEY = "questaddons.theme.preview.";
    private static final int BOOK = 96;
    private static final int WIDGETS = 70;
    private static final int ICON = 13;

    private record Hit(int x, int y, int w, int h, String key) {}

    private final ThemeEditorScreen editor;
    private final List<Hit> hits = new ArrayList<>();
    private final List<Hit> drawing = new ArrayList<>();

    public Specimen(Panel parent, ThemeEditorScreen editor) {
        super(parent);
        this.editor = editor;
    }

    private List<ThemeCatalog.Entry> icons() {
        List<ThemeCatalog.Entry> icons = new ArrayList<>();
        for (ThemeCatalog.Entry entry : ThemeCatalog.in(ThemeCatalog.Section.ICONS, List.of())) {
            if (entry.kind() == ThemeCatalog.Kind.ICON) {
                icons.add(entry);
            }
        }
        return icons;
    }

    public int preferredHeight(int width) {
        int perRow = Math.max(1, (width - 8) / ICON);
        int rows = (icons().size() + perRow - 1) / perRow;
        return BOOK + 4 + WIDGETS + 4 + rows * ICON + 6;
    }

    private void hit(int x, int y, int w, int h, String key) {
        drawing.add(new Hit(x, y, w, h, key));
    }

    @Nullable
    private Hit hovered() {
        if (!isMouseOver()) {
            return null;
        }
        int mx = getMouseX();
        int my = getMouseY();
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit hit = hits.get(i);
            if (mx >= hit.x && my >= hit.y && mx < hit.x + hit.w && my < hit.y + hit.h) {
                return hit;
            }
        }
        return null;
    }

    @Override
    public boolean mousePressed(MouseButton button) {
        Hit hit = hovered();
        if (hit == null || !button.isLeft()) {
            return false;
        }
        playClickSound();
        editor.list().reveal(hit.key);
        return true;
    }

    private static Color4I color(String key, QuestObjectBase context) {
        Color4I color = LiveTheme.color(key, context);
        return color.isEmpty() ? Color4I.WHITE : color;
    }

    private static void icon(
            GuiGraphicsExtractor graphics, String key, QuestObjectBase context, int x, int y, int w, int h) {
        Icon icon = LiveTheme.icon(key, context);
        if (!icon.isEmpty()) {
            IconHelper.renderIcon(icon, graphics, x, y, w, h);
        }
    }

    @Override
    public void draw(GuiGraphicsExtractor graphics, Theme theme, int x, int y, int w, int h) {
        drawing.clear();
        QuestObjectBase context = ThemeEditor.valueContext();
        drawBook(graphics, theme, context, x, y, w);
        drawWidgets(graphics, theme, context, x, y + BOOK + 4, w);
        drawIcons(graphics, context, x, y + BOOK + 4 + WIDGETS + 4, w);
        hits.clear();
        hits.addAll(drawing);
        Hit hover = hovered();
        if (hover != null) {
            Ui.outline(graphics, hover.x - 1, hover.y - 1, hover.w + 2, hover.h + 2, Ui.ACCENT);
        }
    }

    private void drawBook(GuiGraphicsExtractor graphics, Theme theme, QuestObjectBase context, int x, int y, int w) {
        Ui.fill(graphics, x, y, w, BOOK, 0xFF000000);
        icon(graphics, "background", context, x, y, w, BOOK);
        hit(x, y, w, BOOK, "background");
        int chapterWidth = Math.min(72, w / 3);
        icon(graphics, "chapter_panel_background", context, x, y, chapterWidth, BOOK);
        hit(x, y, chapterWidth, BOOK, "chapter_panel_background");
        int entryY = y + 6;
        Color4I first = color("selected_chapter_highlight_1", context);
        Color4I second = color("selected_chapter_highlight_2", context);
        graphics.fillGradient(x + 2, entryY - 2, x + chapterWidth - 2, entryY + 10, first.rgba(), second.rgba());
        hit(x + 2, entryY - 2, chapterWidth - 4, 12, "selected_chapter_highlight_1");
        Ui.textFit(
                graphics,
                theme,
                Component.translatable(KEY + "chapter"),
                x + 5,
                entryY,
                chapterWidth - 8,
                color("text_color", context).rgba());
        hit(x + 5, entryY + 13, chapterWidth - 10, 10, "text_color");
        Ui.textFit(
                graphics,
                theme,
                Component.translatable(KEY + "chapter_other"),
                x + 5,
                entryY + 14,
                chapterWidth - 8,
                color("text_color", context).rgba());
        Ui.textFit(
                graphics,
                theme,
                Component.translatable(KEY + "chapter_hover"),
                x + 5,
                entryY + 28,
                chapterWidth - 8,
                color("hover_text_color", context).rgba());
        hit(x + 5, entryY + 27, chapterWidth - 10, 10, "hover_text_color");

        int areaX = x + chapterWidth + 6;
        int areaW = w - chapterWidth - 10;
        int node = 16;
        int gap = Math.max(4, (areaW - node * 4) / 3);
        int nodeY = y + 10;
        String[] states = {
            "quest_completed_color", "quest_started_color", "quest_not_started_color", "quest_locked_color"
        };
        String[] lines = {
            "dependency_line_completed_color", "dependency_line_uncompleted_color", "dependency_line_unavailable_color"
        };
        double thickness = LiveTheme.number("dependency_line_thickness", context, 0.25);
        double unselected = LiveTheme.number("dependency_line_unselected_speed", context, 1);
        for (int i = 0; i < 3; i++) {
            int fromX = areaX + i * (node + gap) + node;
            int toX = areaX + (i + 1) * (node + gap);
            int lineH = Math.max(1, (int) Math.round(thickness * 10));
            line(
                    graphics,
                    context,
                    fromX,
                    nodeY + node / 2 - lineH / 2,
                    toX - fromX,
                    lineH,
                    color(lines[i], context),
                    unselected);
            hit(fromX, nodeY + node / 2 - 3, toX - fromX, 6, lines[i]);
        }
        QuestShape shape = QuestShape.get("circle");
        for (int i = 0; i < 4; i++) {
            int nodeX = areaX + i * (node + gap);
            Color4I state = color(states[i], context);
            IconHelper.renderIcon(
                    shape.getShape().withColor(Color4I.WHITE.withAlpha(100)), graphics, nodeX, nodeY, node, node);
            IconHelper.renderIcon(
                    shape.getBackground().withColor(Color4I.WHITE.withAlpha(150)), graphics, nodeX, nodeY, node, node);
            IconHelper.renderIcon(shape.getOutline().withColor(state), graphics, nodeX, nodeY, node, node);
            hit(nodeX, nodeY, node, node, states[i]);
        }

        double selected = LiveTheme.number("dependency_line_selected_speed", context, 1);
        int selY = nodeY + node + 6;
        int lineH = Math.max(1, (int) Math.round(thickness * 10));
        int half = (areaW - 6) / 2;
        line(graphics, context, areaX, selY, half, lineH, color("dependency_line_requires_color", context), selected);
        hit(areaX, selY - 2, half, lineH + 4, "dependency_line_requires_color");
        line(
                graphics,
                context,
                areaX + half + 6,
                selY,
                half,
                lineH,
                color("dependency_line_required_for_color", context),
                selected);
        hit(areaX + half + 6, selY - 2, half, lineH + 4, "dependency_line_required_for_color");

        int viewY = selY + 8;
        int viewH = y + BOOK - 4 - viewY;
        icon(graphics, "quest_view_background", context, areaX, viewY, areaW, viewH);
        hit(areaX, viewY, areaW, viewH, "quest_view_background");
        Color4I border = color("quest_view_border", context);
        int titleY = viewY + 4;
        Ui.textCentered(
                graphics,
                theme,
                Component.translatable(KEY + "quest_title"),
                areaX,
                titleY,
                areaW,
                color("quest_view_title", context).rgba());
        hit(areaX + 10, titleY - 1, areaW - 20, 10, "quest_view_title");
        IconHelper.renderIcon(border, graphics, areaX + 4, titleY + 11, areaW - 8, 1);
        hit(areaX + 4, titleY + 10, areaW - 8, 3, "quest_view_border");
        int colW = (areaW - 12) / 2;
        IconHelper.renderIcon(border, graphics, areaX + 6 + colW, titleY + 14, 1, viewH - 20);
        Ui.textFit(
                graphics,
                theme,
                Component.translatable(KEY + "tasks"),
                areaX + 5,
                titleY + 16,
                colW,
                color("tasks_text_color", context).rgba());
        hit(areaX + 4, titleY + 15, colW, 10, "tasks_text_color");
        Ui.textFit(
                graphics,
                theme,
                Component.translatable(KEY + "rewards"),
                areaX + colW + 10,
                titleY + 16,
                colW,
                color("rewards_text_color", context).rgba());
        hit(areaX + colW + 9, titleY + 15, colW, 10, "rewards_text_color");
    }

    private void line(
            GuiGraphicsExtractor graphics,
            QuestObjectBase context,
            int x,
            int y,
            int w,
            int h,
            Color4I color,
            double speed) {
        Icon texture = LiveTheme.icon("dependency_line_texture", context);
        if (!(texture instanceof ImageIcon image) || w <= 0) {
            IconHelper.renderIcon(color, graphics, x, y, w, h);
            return;
        }
        LinePreview.draw(graphics, image.texture, x, y, w, h, color.rgba(), speed);
    }

    private void drawWidgets(GuiGraphicsExtractor graphics, Theme theme, QuestObjectBase context, int x, int y, int w) {
        Ui.fill(graphics, x, y, w, WIDGETS, 0xFF000000);
        icon(graphics, "panel", context, x, y, w, WIDGETS);
        hit(x, y, w, WIDGETS, "panel");
        int buttonW = (w - 16) / 3;
        String[][] buttons = {
            {"button", "text_color", "normal"},
            {"hover_button", "hover_text_color", "hover"},
            {"disabled_button", "disabled_text_color", "disabled"}
        };
        for (int i = 0; i < 3; i++) {
            int bx = x + 4 + i * (buttonW + 4);
            icon(graphics, buttons[i][0], context, bx, y + 4, buttonW, 16);
            hit(bx, y + 4, buttonW, 16, buttons[i][0]);
            Ui.textCentered(
                    graphics,
                    theme,
                    Component.translatable(KEY + "button." + buttons[i][2]),
                    bx,
                    y + 8,
                    buttonW,
                    color(buttons[i][1], context).rgba());
        }
        int rowY = y + 26;
        int boxW = w / 2 - 6;
        icon(graphics, "text_box", context, x + 4, rowY, boxW, 14);
        hit(x + 4, rowY, boxW, 14, "text_box");
        Ui.textFit(
                graphics,
                theme,
                Component.translatable(KEY + "text_box"),
                x + 7,
                rowY + 3,
                boxW - 6,
                color("text_color", context).rgba());
        int menuX = x + boxW + 8;
        int menuW = w - boxW - 22;
        icon(graphics, "context_menu", context, menuX, rowY - 2, menuW, 20);
        hit(menuX, rowY - 2, menuW, 20, "context_menu");
        Ui.textFit(
                graphics,
                theme,
                Component.translatable(KEY + "menu"),
                menuX + 4,
                rowY + 4,
                menuW - 8,
                color("text_color", context).rgba());
        int keyY = rowY + 22;
        int keyW = w - 21;
        icon(graphics, "key_reference_background", context, x + 4, keyY, keyW, 18);
        hit(x + 4, keyY, keyW, 18, "key_reference_background");
        int keyHalf = (keyW - 12) / 2;
        Ui.textFit(
                graphics,
                theme,
                Component.translatable(KEY + "key_reference"),
                x + 8,
                keyY + 5,
                keyHalf,
                0xFF000000 | ChatFormatting.YELLOW.getColor());
        Ui.textFit(
                graphics,
                theme,
                Component.translatable(KEY + "key_reference_line"),
                x + 12 + keyHalf,
                keyY + 5,
                keyHalf,
                0xFF000000 | ChatFormatting.GRAY.getColor());
        int barX = x + w - 9;
        icon(graphics, "scroll_bar_background", context, barX, y + 4, 6, WIDGETS - 8);
        hit(barX, y + 4, 6, WIDGETS - 8, "scroll_bar_background");
        icon(graphics, "scroll_bar", context, barX, y + 10, 6, 14);
        hit(barX, y + 10, 6, 14, "scroll_bar");
    }

    private void drawIcons(GuiGraphicsExtractor graphics, QuestObjectBase context, int x, int y, int w) {
        List<ThemeCatalog.Entry> icons = icons();
        int perRow = Math.max(1, (w - 8) / ICON);
        int rows = (icons.size() + perRow - 1) / perRow;
        Ui.fill(graphics, x, y, w, rows * ICON + 6, Ui.FIELD);
        for (int i = 0; i < icons.size(); i++) {
            int ix = x + 4 + (i % perRow) * ICON;
            int iy = y + 3 + (i / perRow) * ICON;
            icon(graphics, icons.get(i).key(), context, ix + 1, iy + 1, ICON - 3, ICON - 3);
            hit(ix, iy, ICON - 1, ICON - 1, icons.get(i).key());
        }
    }

    @Override
    public void addMouseOverText(TooltipList list) {
        Hit hit = hovered();
        if (hit != null) {
            list.add(ThemeCatalog.getOrOther(hit.key).name());
            list.add(Component.translatable(KEY + "click").withStyle(ChatFormatting.GRAY));
        }
    }
}
