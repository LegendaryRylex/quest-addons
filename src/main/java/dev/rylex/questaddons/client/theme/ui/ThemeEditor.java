package dev.rylex.questaddons.client.theme.ui;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.ftb.mods.ftblibrary.client.gui.input.Key;
import dev.ftb.mods.ftblibrary.client.gui.input.MouseButton;
import dev.ftb.mods.ftblibrary.client.gui.widget.BaseScreen;
import dev.ftb.mods.ftblibrary.util.TooltipList;
import dev.ftb.mods.ftbquests.client.ClientQuestFile;
import dev.ftb.mods.ftbquests.client.gui.quests.QuestScreen;
import dev.ftb.mods.ftbquests.quest.Chapter;
import dev.ftb.mods.ftbquests.quest.QuestObjectBase;
import dev.ftb.mods.ftbquests.quest.theme.selector.IDSelector;
import dev.rylex.questaddons.client.FocusedFields;
import dev.rylex.questaddons.client.QuestAddonsKeys;
import dev.rylex.questaddons.client.SplitViewPane;
import dev.rylex.questaddons.client.theme.ColorMath;
import dev.rylex.questaddons.client.theme.LiveTheme;
import dev.rylex.questaddons.client.theme.ThemeSession;
import dev.rylex.questaddons.mixin.QuestScreenAccessor;
import java.nio.ByteBuffer;
import java.util.function.IntConsumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

public final class ThemeEditor {
    private static final int OFFSCREEN = -10000;
    private static final long REFRESH_DELAY = 350;

    @Nullable
    private static ThemeEditorScreen screen;

    @Nullable
    private static QuestScreen host;

    private static boolean dockLeft;

    @Nullable
    private static IntConsumer picking;

    private static int sampled = 0xFF000000;

    private static boolean choosing;
    private static boolean swallowRelease;

    @Nullable
    private static ThemeElements.Hit hovered;

    @Nullable
    private static GpuBuffer pixel;

    private static boolean reading;

    private static int seenGeneration = -1;
    private static long refreshAt;
    private static int realX;
    private static int realY;

    private ThemeEditor() {}

    public static boolean isOpen() {
        return screen != null;
    }

    public static boolean dockLeft() {
        return dockLeft;
    }

    public static void toggleDock() {
        dockLeft = !dockLeft;
        if (screen != null) {
            screen.relayout();
        }
    }

    public static void toggle(QuestScreen questScreen) {
        if (screen != null) {
            close();
        } else {
            open(questScreen);
        }
    }

    public static void open(QuestScreen questScreen) {
        host = questScreen;
        ThemeSession.begin();
        ThemeEditorScreen created = new ThemeEditorScreen();
        screen = created;
        created.initGui();
        if (ThemeSession.takeRestoredDraft()) {
            created.toast(Component.translatable("questaddons.theme.draft_restored"));
        }
    }

    public static void close() {
        if (screen == null) {
            return;
        }
        picking = null;
        stopChoosing();
        ThemeEditorScreen.clearFocus();
        screen = null;
        ThemeSession.end(true);
        requestRefresh();
    }

    public static void closeAfterSave() {
        close();
    }

    @Nullable
    public static ThemeEditorScreen screen() {
        return screen;
    }

    public static boolean hosts(@Nullable BaseScreen gui) {
        return screen != null && gui instanceof QuestScreen && !(gui instanceof SplitViewPane);
    }

    @Nullable
    public static QuestScreen host() {
        return host;
    }

    public static QuestObjectBase valueContext() {
        ThemeEditorScreen current = screen;
        if (current != null
                && current.scopeSelector() instanceof IDSelector id
                && ClientQuestFile.getInstance() != null) {
            QuestObjectBase scoped = ClientQuestFile.getInstance().getBase(id.id);
            if (scoped != null) {
                return scoped;
            }
        }
        return context();
    }

    public static QuestObjectBase context() {
        QuestScreen current = host;
        if (current != null) {
            if (current.getViewedQuest() != null) {
                return current.getViewedQuest();
            }
            Chapter chapter = ((QuestScreenAccessor) current).questaddons$selectedChapter();
            if (chapter != null) {
                return chapter;
            }
        }
        return ClientQuestFile.getInstance();
    }

    public static int width(int windowWidth) {
        return Math.max(200, Math.min(270, Math.round(windowWidth * 0.34F)));
    }

    public static int left(int windowWidth) {
        return dockLeft ? 0 : windowWidth - 20 - width(windowWidth);
    }

    public static int rightInset(BaseScreen gui) {
        return hosts(gui) && !dockLeft ? width(gui.getWindow().getGuiScaledWidth()) : 0;
    }

    public static boolean isPicking() {
        return picking != null;
    }

    public static void pickColor(IntConsumer callback) {
        stopChoosing();
        picking = callback;
    }

    public static boolean isChoosing() {
        return choosing;
    }

    public static void toggleChoosing() {
        if (choosing) {
            stopChoosing();
        } else {
            choosing = true;
            if (screen != null) {
                screen.relayout();
            }
        }
    }

    private static void stopChoosing() {
        if (!choosing) {
            return;
        }
        choosing = false;
        hovered = null;
        if (screen != null) {
            screen.relayout();
        }
    }

    private static boolean busy() {
        return screen != null && (screen.anyModalPanelOpen() || picking != null);
    }

    public static boolean covers(BaseScreen gui, int mouseX, int mouseY) {
        ThemeEditorScreen current = screen;
        if (!hosts(gui) || current == null) {
            return false;
        }
        return busy() || current.contains(mouseX, mouseY);
    }

    public static void beforeFrame(BaseScreen gui, int mouseX, int mouseY) {
        realX = mouseX;
        realY = mouseY;
        if (gui instanceof QuestScreen questScreen && hosts(gui)) {
            host = questScreen;
        }
        LiveTheme.update();
        int generation = LiveTheme.generation();
        if (generation != seenGeneration) {
            seenGeneration = generation;
            refreshAt = Util.getMillis() + REFRESH_DELAY;
        }
        if (refreshAt != 0 && Util.getMillis() >= refreshAt && gui instanceof QuestScreen questScreen) {
            refreshAt = 0;
            questScreen.refreshWidgets();
        }
    }

    public static void requestRefresh() {
        refreshAt = Util.getMillis();
    }

    public static int maskX(BaseScreen gui, int mouseX, int mouseY) {
        return covers(gui, mouseX, mouseY) ? OFFSCREEN : mouseX;
    }

    public static int maskY(BaseScreen gui, int mouseX, int mouseY) {
        return covers(gui, mouseX, mouseY) ? OFFSCREEN : mouseY;
    }

    public static void render(
            BaseScreen gui, GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
        ThemeEditorScreen current = screen;
        if (!hosts(gui) || current == null) {
            return;
        }
        realX = mouseX;
        realY = mouseY;
        if (picking != null) {
            sample(graphics, mouseX, mouseY);
        }
        ThemeSession.tick();
        current.place(gui.getWindow().getGuiScaledWidth(), gui.getWindow().getGuiScaledHeight());
        current.updateGui(picking != null ? OFFSCREEN : mouseX, picking != null ? OFFSCREEN : mouseY, partialTicks);
        hovered = choosing && !current.contains(mouseX, mouseY)
                ? ThemeElements.find(gui, mouseX, mouseY).orElse(null)
                : null;
        graphics.nextStratum();
        if (hovered != null) {
            drawHovered(graphics, hovered);
        }
        current.draw(graphics, current.getTheme(), current.getX(), current.getY(), current.width, current.height);
        current.drawForeground(
                graphics, current.getTheme(), current.getX(), current.getY(), current.width, current.height);
        current.drawModalPanels(graphics, current.getTheme());
        if (picking != null) {
            drawLoupe(graphics, current, mouseX, mouseY);
        }
    }

    private static void drawHovered(GuiGraphicsExtractor graphics, ThemeElements.Hit hit) {
        Ui.fill(graphics, hit.x(), hit.y(), hit.width(), hit.height(), 0x305AA9FF);
        Ui.outline(graphics, hit.x() - 1, hit.y() - 1, hit.width() + 2, hit.height() + 2, Ui.ACCENT);
    }

    private static void sample(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        Minecraft mc = Minecraft.getInstance();
        RenderTarget target = mc.getMainRenderTarget();
        double scale = mc.getWindow().getGuiScale();
        int px = (int) Math.floor((mouseX + 0.5) * scale);
        int py = target.height - 1 - (int) Math.floor((mouseY + 0.5) * scale);
        if (px < 0 || py < 0 || px >= target.width || py >= target.height) {
            return;
        }
        if (reading) {
            return;
        }
        GpuDevice device = RenderSystem.getDevice();
        if (pixel == null) {
            pixel = device.createBuffer(
                    () -> "questaddons eyedropper", GpuBuffer.USAGE_MAP_READ | GpuBuffer.USAGE_COPY_DST, 4L);
        }
        reading = true;
        CommandEncoder encoder = device.createCommandEncoder();
        encoder.copyTextureToBuffer(
                target.getColorTexture(),
                pixel,
                0L,
                () -> {
                    try (GpuBuffer.MappedView view = encoder.mapBuffer(pixel, true, false)) {
                        ByteBuffer data = view.data();
                        int r = data.get(0) & 0xFF;
                        int g = data.get(1) & 0xFF;
                        int b = data.get(2) & 0xFF;
                        sampled = 0xFF000000 | (r << 16) | (g << 8) | b;
                    } finally {
                        reading = false;
                    }
                },
                0,
                px,
                py,
                1,
                1);
    }

    private static void drawLoupe(GuiGraphicsExtractor graphics, ThemeEditorScreen current, int mouseX, int mouseY) {
        int size = 22;
        int x = mouseX + 10;
        int y = mouseY + 10;
        int windowWidth = current.getWindow().getGuiScaledWidth();
        int windowHeight = current.getWindow().getGuiScaledHeight();
        if (x + size + 60 > windowWidth) {
            x = mouseX - size - 70;
        }
        if (y + size > windowHeight) {
            y = mouseY - size - 10;
        }
        Ui.fill(graphics, x - 2, y - 2, size + 66, size + 4, Ui.BACKGROUND);
        Ui.outline(graphics, x - 2, y - 2, size + 66, size + 4, Ui.LINE);
        Ui.fill(graphics, x, y, size, size, sampled);
        Ui.outline(graphics, x, y, size, size, 0xFF000000);
        Ui.text(graphics, current.getTheme(), ColorMath.hex(sampled), x + size + 4, y + 2, Ui.TEXT);
        Ui.text(
                graphics,
                current.getTheme(),
                Component.translatable("questaddons.theme.color.dropper.hint"),
                x + size + 4,
                y + 12,
                Ui.MUTED);
        Ui.fill(graphics, mouseX - 4, mouseY, 3, 1, 0xFFFFFFFF);
        Ui.fill(graphics, mouseX + 2, mouseY, 3, 1, 0xFFFFFFFF);
        Ui.fill(graphics, mouseX, mouseY - 4, 1, 3, 0xFFFFFFFF);
        Ui.fill(graphics, mouseX, mouseY + 2, 1, 3, 0xFFFFFFFF);
    }

    public static boolean addMouseOverText(BaseScreen gui, TooltipList list) {
        ThemeEditorScreen current = screen;
        if (current == null) {
            return false;
        }
        if (hovered != null) {
            list.add(hovered.element().title());
            list.add(Component.translatable("questaddons.theme.picker.click").withStyle(ChatFormatting.GRAY));
            return true;
        }
        if (!covers(gui, realX, realY)) {
            return false;
        }
        if (picking == null && current.shouldAddMouseOverText()) {
            current.addMouseOverText(list);
        }
        return true;
    }

    public static boolean mouseClicked(BaseScreen gui, double x, double y, int button) {
        ThemeEditorScreen current = screen;
        if (!hosts(gui) || current == null) {
            return false;
        }
        if (picking != null) {
            IntConsumer callback = picking;
            picking = null;
            if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
                callback.accept(sampled);
            }
            return true;
        }
        if (choosing && !current.contains((int) x, (int) y)) {
            ThemeElements.Hit hit = ThemeElements.find(gui, (int) x, (int) y).orElse(null);
            stopChoosing();
            swallowRelease = true;
            if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT && hit != null) {
                current.focus(hit.element());
            }
            return true;
        }
        if (!busy() && !current.contains((int) x, (int) y)) {
            FocusedFields.blur(current);
            return false;
        }
        if (button == MouseButton.BACK.id) {
            gui.getContextMenu().ifPresent(menu -> gui.closeContextMenu());
            return true;
        }
        current.updateMouseOver((int) x, (int) y);
        if (!current.anyModalPanelOpen()) {
            blurUnlessHovered(current);
        }
        current.mousePressed(MouseButton.get(button));
        if (!choosing) {
            gui.getContextMenu().ifPresent(menu -> gui.closeContextMenu());
        }
        return true;
    }

    private static void blurUnlessHovered(ThemeEditorScreen current) {
        Holder holder = new Holder();
        visitFocused(current, holder);
        if (holder.focused != null && !holder.focused.isMouseOver()) {
            holder.focused.setFocused(false);
        }
    }

    private static final class Holder {
        @Nullable
        private dev.ftb.mods.ftblibrary.client.gui.widget.TextBox focused;
    }

    private static void visitFocused(dev.ftb.mods.ftblibrary.client.gui.widget.Panel panel, Holder holder) {
        for (dev.ftb.mods.ftblibrary.client.gui.widget.Widget widget : panel.getWidgets()) {
            if (widget instanceof dev.ftb.mods.ftblibrary.client.gui.widget.TextBox box && box.isFocused()) {
                holder.focused = box;
            } else if (widget instanceof dev.ftb.mods.ftblibrary.client.gui.widget.Panel child) {
                visitFocused(child, holder);
            }
        }
    }

    public static boolean mouseReleased(BaseScreen gui, double x, double y, int button) {
        ThemeEditorScreen current = screen;
        if (!hosts(gui) || current == null) {
            return false;
        }
        if (swallowRelease) {
            swallowRelease = false;
            return true;
        }
        current.updateMouseOver((int) x, (int) y);
        current.mouseReleased(MouseButton.get(button));
        return busy() || current.contains((int) x, (int) y);
    }

    public static boolean mouseScrolled(BaseScreen gui, double x, double y, double dirX, double dirY) {
        ThemeEditorScreen current = screen;
        if (!covers(gui, (int) x, (int) y) || current == null) {
            return false;
        }
        current.updateMouseOver((int) x, (int) y);
        current.mouseScrolled(x, y, dirX, dirY);
        return true;
    }

    public static boolean mouseDragged(BaseScreen gui, double x, double y, int button, double dragX, double dragY) {
        ThemeEditorScreen current = screen;
        if (!hosts(gui) || current == null) {
            return false;
        }
        current.mouseDragged(button, dragX, dragY);
        return covers(gui, (int) x, (int) y);
    }

    public static boolean typing() {
        ThemeEditorScreen current = screen;
        return current != null && FocusedFields.any(current);
    }

    public static boolean keyPressed(BaseScreen gui, KeyEvent event) {
        if (!(gui instanceof QuestScreen questScreen) || gui instanceof SplitViewPane) {
            return false;
        }
        ThemeEditorScreen current = screen;
        boolean toggleKey = QuestAddonsKeys.matches(QuestAddonsKeys.THEME_EDITOR, event);
        if (current == null) {
            if (toggleKey && !FocusedFields.any(questScreen)) {
                open(questScreen);
                return true;
            }
            return false;
        }
        Key key = new Key(event);
        if (picking != null) {
            if (key.esc()) {
                picking = null;
            }
            return true;
        }
        if (choosing && key.esc()) {
            stopChoosing();
            return true;
        }
        if (typing() || current.anyModalPanelOpen()) {
            current.keyPressed(key);
            return true;
        }
        if (key.esc()
                && ThemeSession.isDirty()
                && !questScreen.anyModalPanelOpen()
                && !questScreen.isViewingQuest()
                && !FocusedFields.any(questScreen)) {
            current.confirmClose(questScreen);
            return true;
        }
        if (toggleKey && !FocusedFields.any(questScreen)) {
            close();
            return true;
        }
        boolean over = current.contains(realX, realY);
        if (over) {
            return current.keyPressed(key) || !key.esc();
        }
        if (event.hasControlDown() && !FocusedFields.any(questScreen)) {
            return current.shortcut(event.key());
        }
        return false;
    }

    public static boolean keyReleased(BaseScreen gui, KeyEvent event) {
        ThemeEditorScreen current = screen;
        if (!hosts(gui) || current == null) {
            return false;
        }
        current.keyReleased(new Key(event));
        return typing();
    }

    public static boolean charTyped(BaseScreen gui, CharacterEvent event) {
        ThemeEditorScreen current = screen;
        if (!hosts(gui) || current == null || !(typing() || current.anyModalPanelOpen())) {
            return false;
        }
        current.charTyped(event);
        return true;
    }

    public static boolean isShiftDown() {
        return InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), GLFW.GLFW_KEY_LEFT_SHIFT)
                || InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), GLFW.GLFW_KEY_RIGHT_SHIFT);
    }

    public static void onLoggingOut() {
        picking = null;
        choosing = false;
        hovered = null;
        screen = null;
        host = null;
        ThemeSession.end(true);
    }
}
