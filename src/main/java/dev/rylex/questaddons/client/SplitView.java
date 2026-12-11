package dev.rylex.questaddons.client;

import dev.ftb.mods.ftblibrary.client.gui.GuiHelper;
import dev.ftb.mods.ftblibrary.client.gui.WidgetType;
import dev.ftb.mods.ftblibrary.client.gui.input.Key;
import dev.ftb.mods.ftblibrary.client.gui.input.MouseButton;
import dev.ftb.mods.ftblibrary.client.gui.theme.Theme;
import dev.ftb.mods.ftblibrary.client.gui.widget.BaseScreen;
import dev.ftb.mods.ftblibrary.client.gui.widget.Panel;
import dev.ftb.mods.ftblibrary.client.icon.IconHelper;
import dev.ftb.mods.ftblibrary.client.util.PositionedIngredient;
import dev.ftb.mods.ftblibrary.icon.Color4I;
import dev.ftb.mods.ftblibrary.util.TooltipList;
import dev.ftb.mods.ftbquests.client.ClientQuestFile;
import dev.ftb.mods.ftbquests.client.gui.quests.QuestPanel;
import dev.ftb.mods.ftbquests.client.gui.quests.QuestScreen;
import dev.ftb.mods.ftbquests.quest.Chapter;
import dev.ftb.mods.ftbquests.quest.QuestObjectBase;
import dev.ftb.mods.ftbquests.quest.theme.QuestTheme;
import dev.ftb.mods.ftbquests.quest.theme.property.ThemeProperties;
import dev.rylex.questaddons.client.theme.ui.ThemeEditor;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

public final class SplitView {
    private static final int DIVIDER_WIDTH = 4;
    private static final int SIDEBAR = 20;
    private static final int MIN_SIDE = 60;
    private static final double MIN_FRACTION = 0.2;
    private static final double MAX_FRACTION = 0.8;

    @Nullable
    private static QuestScreen root;

    @Nullable
    private static SplitViewPane pane;

    private static SplitOrientation orientation = SplitOrientation.SIDE_BY_SIDE;
    private static double sideBySideFraction = 0.5;
    private static double stackedFraction = 0.5;
    private static double dragFraction = 0.5;
    private static boolean draggingDivider;
    private static boolean paneFocused;

    private SplitView() {}

    public static boolean isOpen() {
        return pane != null;
    }

    public static boolean isRoot(BaseScreen screen) {
        return pane != null && root == screen;
    }

    public static boolean isSplitHalf(BaseScreen screen) {
        return pane != null && (root == screen || pane == screen);
    }

    @Nullable
    public static SplitOrientation requested(Key key) {
        if (key.matches(QuestAddonsKeys.SPLIT_VIEW_STACKED)) {
            return SplitOrientation.STACKED;
        }

        return key.matches(QuestAddonsKeys.SPLIT_VIEW) ? SplitOrientation.SIDE_BY_SIDE : null;
    }

    public static void toggle(QuestScreen screen, SplitOrientation requested) {
        if (screen instanceof SplitViewPane) {
            return;
        }

        if (pane == null) {
            if (!hasOtherChapter(screen)) {
                QuestScreen.displayError(Component.translatable("questaddons.gui.split_view.no_other_chapter"));
                return;
            }
            orientation = requested;
            open(screen);
        } else if (orientation == requested) {
            close();
        } else {
            orientation = requested;
        }

        screen.initGui();
    }

    public static void close() {
        SplitViewPane closed = pane;
        root = null;
        pane = null;
        paneFocused = false;
        draggingDivider = false;
        if (closed != null) {
            QuestWindows.forget(closed);
        }
    }

    public static void detach(QuestScreen screen) {
        if (root == screen) {
            root = null;
            paneFocused = false;
            draggingDivider = false;
        }
    }

    private static boolean hasOtherChapter(QuestScreen screen) {
        ClientQuestFile file = ClientQuestFile.getInstance();
        if (file == null) {
            return false;
        }
        Chapter current = selectedChapter(screen);
        return file.getVisibleChapters(file.selfTeamData).stream().anyMatch(chapter -> chapter != current);
    }

    private static void open(QuestScreen screen) {
        ClientQuestFile file = ClientQuestFile.getInstance();
        if (file == null) {
            return;
        }

        SplitViewPane created = new SplitViewPane(file);
        pane = created;
        attach(screen, created);

        Chapter chapter = otherChapter(file, selectedChapter(screen));
        if (chapter != null) {
            created.selectChapter(chapter);
        }
    }

    public static void applyRootBounds(QuestScreen screen) {
        SplitViewPane current = pane;
        if (current == null || screen instanceof SplitViewPane) {
            return;
        }

        if (root != screen) {
            current = adopt(screen, current);
        }

        if (orientation == SplitOrientation.SIDE_BY_SIDE) {
            screen.setWidth(splitPos(screen));
        } else {
            screen.setHeight(splitPos(screen));
        }

        applyPaneBounds(current, screen);
    }

    private static SplitViewPane adopt(QuestScreen screen, SplitViewPane current) {
        ClientQuestFile file = ClientQuestFile.getInstance();
        if (file != null && !current.isBackedBy(file)) {
            QuestWindows.forget(current);
            current = rebuild(current, file);
            pane = current;
        }

        attach(screen, current);
        return current;
    }

    private static void attach(QuestScreen screen, SplitViewPane target) {
        root = screen;
        paneFocused = false;
        draggingDivider = false;
        applyPaneBounds(target, screen);
        target.initGui();
    }

    private static SplitViewPane rebuild(SplitViewPane previous, ClientQuestFile file) {
        SplitViewPane created = new SplitViewPane(file);
        Chapter shown = selectedChapter(previous);
        Chapter chapter = shown == null ? null : file.getChapter(shown.id);
        if (chapter != null) {
            created.selectChapter(chapter);
        }

        return created;
    }

    @Nullable
    private static Chapter selectedChapter(QuestScreen screen) {
        return screen.getSelectedChapter().orElse(null);
    }

    public static boolean clipsQuestPanel(Panel panel) {
        return pane != null && panel instanceof QuestPanel && isSplitHalf(panel.getGui());
    }

    public static int rightInset(QuestScreen screen) {
        if (screen instanceof SplitViewPane || (isRoot(screen) && orientation == SplitOrientation.SIDE_BY_SIDE)) {
            return 1;
        }

        return SIDEBAR;
    }

    public static int questPanelWidth(QuestScreen screen, int original) {
        return original + SIDEBAR - rightInset(screen);
    }

    public static boolean hasSidebar(QuestScreen screen) {
        return !(screen instanceof SplitViewPane);
    }

    public static int sidebarShift(QuestScreen screen) {
        return isRoot(screen) ? windowWidth(screen) - screen.getX() - screen.width : 0;
    }

    public static int sidebarHeight(QuestScreen screen, int original) {
        return isRoot(screen) ? windowHeight(screen) - screen.getY() - 2 : original;
    }

    public static int frameWidth(QuestScreen screen, int original) {
        return isRoot(screen) ? Math.min(original, windowWidth(screen) - screen.getX() - SIDEBAR + 1) : original;
    }

    public static void placeSidebarPanel(Panel panel, boolean bottom) {
        if (!(panel.getGui() instanceof QuestScreen screen) || !isRoot(screen)) {
            return;
        }

        int x = windowWidth(screen) - screen.getX() - panel.width;
        int y = bottom ? windowHeight(screen) - screen.getY() - panel.height - 1 : panel.posY;
        panel.setPos(x, y);
    }

    public static void drawSidebarBackdrop(QuestScreen screen, GuiGraphicsExtractor graphics, Theme theme) {
        if (!isRoot(screen)) {
            return;
        }

        int x = windowWidth(screen) - SIDEBAR;
        int height = windowHeight(screen);
        if (orientation == SplitOrientation.SIDE_BY_SIDE) {
            theme.drawGui(graphics, x, 0, SIDEBAR, height, WidgetType.NORMAL);
        } else {
            int top = screen.getY() + screen.height;
            theme.drawGui(graphics, x, top, SIDEBAR, height - top, WidgetType.NORMAL);
        }
    }

    private static void drawSidebarFrame(QuestScreen screen, GuiGraphicsExtractor graphics) {
        Color4I border = ThemeProperties.WIDGET_BORDER.get(selectedChapter(screen));
        GuiHelper.drawHollowRect(
                graphics, windowWidth(screen) - SIDEBAR, 0, SIDEBAR, windowHeight(screen), border, false);
    }

    public static int rootX(BaseScreen screen, int original) {
        return isRoot(screen) ? 0 : original;
    }

    public static int rootY(BaseScreen screen, int original) {
        return isRoot(screen) ? 0 : original;
    }

    public static void draw(QuestScreen screen, GuiGraphicsExtractor graphics) {
        SplitViewPane current = pane;
        if (current == null || root != screen) {
            return;
        }

        applyPaneBounds(current, screen);
        current.updateGui(screen.getMouseX(), screen.getMouseY(), screen.getPartialTicks());

        Theme theme = current.getTheme();
        QuestObjectBase previous = QuestTheme.setFallbackQuestObject(selectedChapter(current));
        current.draw(graphics, theme, current.getX(), current.getY(), current.width, current.height);
        current.drawForeground(graphics, theme, current.getX(), current.getY(), current.width, current.height);
        drawDivider(screen, graphics);
        drawSidebarFrame(screen, graphics);
        current.drawModalPanels(graphics, theme);
        QuestTheme.setFallbackQuestObject(previous);
    }

    private static void drawDivider(QuestScreen screen, GuiGraphicsExtractor graphics) {
        int position = draggingDivider ? clampedSplit(screen, dragFraction) : splitPos(screen);
        boolean highlight = draggingDivider || overDivider(screen, screen.getMouseX(), screen.getMouseY());
        Color4I color = highlight ? Color4I.WHITE : Color4I.DARK_GRAY;
        if (orientation == SplitOrientation.SIDE_BY_SIDE) {
            IconHelper.renderIcon(color, graphics, position, 0, DIVIDER_WIDTH, windowHeight(screen));
        } else {
            IconHelper.renderIcon(color, graphics, 0, position, windowWidth(screen) - SIDEBAR, DIVIDER_WIDTH);
        }
    }

    private static boolean hasPopup(BaseScreen screen) {
        return screen.getContextMenu().isPresent();
    }

    public static boolean routesToPane(BaseScreen screen) {
        SplitViewPane current = pane;
        if (current == null || root != screen || hasPopup(screen)) {
            return false;
        }

        return hasPopup(current) || current.checkMouseOver(screen.getMouseX(), screen.getMouseY());
    }

    public static void addPaneTooltip(TooltipList list) {
        SplitViewPane current = pane;
        if (current != null) {
            current.addMouseOverText(list);
        }
    }

    public static void tick(QuestScreen screen) {
        SplitViewPane current = pane;
        if (current != null && root == screen) {
            current.tick();
        }
    }

    public static boolean mouseClicked(BaseScreen screen, double x, double y, int button) {
        SplitViewPane current = pane;
        if (current == null || root != screen || ThemeEditor.covers(screen, (int) x, (int) y)) {
            return false;
        }

        if (hasPopup(screen)) {
            paneFocused = false;
            return false;
        }

        boolean panePopup = hasPopup(current);
        if (!panePopup && overDivider(screen, x, y)) {
            draggingDivider = true;
            dragFraction = fraction();
            return true;
        }

        if (!panePopup && !current.checkMouseOver((int) x, (int) y)) {
            if (paneFocused) {
                paneFocused = false;
                FocusedFields.blur(current);
            }
            return false;
        }

        if (!paneFocused) {
            paneFocused = true;
            FocusedFields.blur(screen);
        }

        if (button == MouseButton.BACK.id) {
            goBack(current);
        } else {
            current.updateMouseOver((int) x, (int) y);
            current.mousePressed(MouseButton.get(button));
        }

        return true;
    }

    public static boolean mouseReleased(BaseScreen screen, double x, double y, int button) {
        SplitViewPane current = pane;
        QuestScreen owner = root;
        if (current == null || owner != screen) {
            return false;
        }

        if (draggingDivider) {
            draggingDivider = false;
            setFraction(dragFraction);
            owner.initGui();
            return true;
        }

        if (!ownsInput(screen)) {
            return false;
        }

        current.updateMouseOver((int) x, (int) y);
        current.mouseReleased(MouseButton.get(button));
        return true;
    }

    public static boolean mouseScrolled(BaseScreen screen, double x, double y, double dirX, double dirY) {
        SplitViewPane current = pane;
        if (current == null || root != screen || hasPopup(screen) || ThemeEditor.covers(screen, (int) x, (int) y)) {
            return false;
        }

        boolean panePopup = hasPopup(current);
        if (!panePopup && !current.checkMouseOver((int) x, (int) y)) {
            return false;
        }

        return current.mouseScrolled(x, y, dirX, dirY) || panePopup;
    }

    public static boolean mouseDragged(BaseScreen screen, double x, double y, int button, double dragX, double dragY) {
        SplitViewPane current = pane;
        if (current == null || root != screen) {
            return false;
        }

        if (draggingDivider) {
            dragFraction = clampFraction(along(x, y) / axisLength(screen));
            return true;
        }

        return ownsInput(screen) && current.mouseDragged(button, dragX, dragY);
    }

    public static boolean ownsInput(BaseScreen screen) {
        SplitViewPane current = pane;
        if (current == null || root != screen || hasPopup(screen) || ThemeEditor.typing()) {
            return false;
        }

        return paneFocused || hasPopup(current);
    }

    public static BaseScreen keyTarget(BaseScreen screen) {
        SplitViewPane current = pane;
        return current != null && ownsInput(screen) ? current : screen;
    }

    public static BaseScreen hoverTarget(BaseScreen screen) {
        SplitViewPane current = pane;
        return current != null && routesToPane(screen) ? current : screen;
    }

    public static boolean ownsKey(BaseScreen screen, Key key) {
        SplitViewPane current = pane;
        if (current == null || !ownsInput(screen)) {
            return false;
        }

        return requested(key) == null || FocusedFields.any(current);
    }

    public static boolean paneCharTyped(CharacterEvent event) {
        SplitViewPane current = pane;
        return current != null && current.charTyped(event);
    }

    public static boolean paneKeyPressed(Key key) {
        SplitViewPane current = pane;
        if (current == null) {
            return false;
        }

        if (current.keyPressed(key)) {
            return true;
        }

        if (key.backspace()) {
            goBack(current);
            return true;
        }

        return false;
    }

    public static Optional<PositionedIngredient> ingredientUnderMouse(
            BaseScreen screen, Optional<PositionedIngredient> original) {
        SplitViewPane current = pane;
        return current != null && routesToPane(screen) ? current.getIngredientUnderMouse() : original;
    }

    public static boolean keyReleased(QuestScreen screen, Key key) {
        SplitViewPane current = pane;
        if (current == null || !ownsInput(screen)) {
            return false;
        }

        current.keyReleased(key);
        return true;
    }

    public static void mirrorRefresh(QuestScreen source, Consumer<QuestScreen> refresh) {
        SplitViewPane current = pane;
        if (current != null && root == source) {
            refresh.accept(current);
        }
    }

    public static void refreshPaneQuests() {
        SplitViewPane current = pane;
        if (current != null) {
            current.questPanel.withPreservedPos(Panel::refreshWidgets);
        }
    }

    public static boolean reopenRoot(BaseScreen screen) {
        if (!(screen instanceof SplitViewPane)) {
            return false;
        }

        ClientQuestFile file = ClientQuestFile.getInstance();
        if (file != null) {
            file.getQuestScreen().ifPresent(BaseScreen::openGui);
        }

        return true;
    }

    public static boolean closeRoot(BaseScreen screen, boolean openPrevScreen) {
        if (!(screen instanceof SplitViewPane)) {
            return false;
        }

        QuestScreen owner = root;
        if (owner != null) {
            owner.closeGui(openPrevScreen);
            return true;
        }

        ClientQuestFile file = ClientQuestFile.getInstance();
        if (file != null) {
            file.getQuestScreen()
                    .filter(found -> !(found instanceof SplitViewPane))
                    .ifPresent(found -> found.closeGui(openPrevScreen));
        }

        return true;
    }

    private static boolean goBack(SplitViewPane target) {
        if (!target.isViewingQuest()) {
            return false;
        }

        target.onBack();
        return true;
    }

    private static void applyPaneBounds(SplitViewPane target, BaseScreen reference) {
        int start = splitPos(reference) + DIVIDER_WIDTH;
        int right = windowWidth(reference) - SIDEBAR + 1;
        if (orientation == SplitOrientation.SIDE_BY_SIDE) {
            target.setBounds(start, 0, right - start, windowHeight(reference));
        } else {
            target.setBounds(0, start, right, windowHeight(reference) - start);
        }
    }

    private static double along(double x, double y) {
        return orientation == SplitOrientation.SIDE_BY_SIDE ? x : y;
    }

    private static boolean overDivider(BaseScreen screen, double x, double y) {
        if (orientation == SplitOrientation.STACKED && x >= windowWidth(screen) - SIDEBAR) {
            return false;
        }

        int position = splitPos(screen);
        double along = along(x, y);
        return along >= position - 1 && along < position + DIVIDER_WIDTH + 1;
    }

    private static double fraction() {
        return orientation == SplitOrientation.SIDE_BY_SIDE ? sideBySideFraction : stackedFraction;
    }

    private static void setFraction(double value) {
        if (orientation == SplitOrientation.SIDE_BY_SIDE) {
            sideBySideFraction = clampFraction(value);
        } else {
            stackedFraction = clampFraction(value);
        }
    }

    private static int splitPos(BaseScreen screen) {
        return clampedSplit(screen, fraction());
    }

    private static int clampedSplit(BaseScreen screen, double value) {
        int axis = axisLength(screen);
        return SplitBounds.clamp(axis, (int) Math.round(axis * value), MIN_SIDE, DIVIDER_WIDTH);
    }

    private static int axisLength(BaseScreen screen) {
        return orientation == SplitOrientation.SIDE_BY_SIDE ? windowWidth(screen) - SIDEBAR : windowHeight(screen);
    }

    private static double clampFraction(double value) {
        return Mth.clamp(value, MIN_FRACTION, MAX_FRACTION);
    }

    private static int windowWidth(BaseScreen screen) {
        return screen.getWindow().getGuiScaledWidth();
    }

    private static int windowHeight(BaseScreen screen) {
        return screen.getWindow().getGuiScaledHeight();
    }

    @Nullable
    private static Chapter otherChapter(ClientQuestFile file, @Nullable Chapter current) {
        List<Chapter> chapters = file.getVisibleChapters(file.selfTeamData);
        if (chapters.isEmpty()) {
            return null;
        }

        for (Chapter chapter : chapters) {
            if (chapter != current) {
                return chapter;
            }
        }

        return chapters.get(0);
    }
}
