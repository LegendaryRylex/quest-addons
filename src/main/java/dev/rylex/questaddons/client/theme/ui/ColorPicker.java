package dev.rylex.questaddons.client.theme.ui;

import dev.ftb.mods.ftblibrary.client.gui.input.MouseButton;
import dev.ftb.mods.ftblibrary.client.gui.theme.Theme;
import dev.ftb.mods.ftblibrary.client.gui.widget.Panel;
import dev.ftb.mods.ftblibrary.client.gui.widget.Widget;
import dev.ftb.mods.ftblibrary.icon.Color4I;
import dev.ftb.mods.ftblibrary.icon.Icons;
import dev.ftb.mods.ftblibrary.util.TooltipList;
import dev.rylex.questaddons.client.theme.ColorMath;
import dev.rylex.questaddons.client.theme.LiveTheme;
import dev.rylex.questaddons.client.theme.ThemeCatalog;
import dev.rylex.questaddons.client.theme.ThemeValues;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

public final class ColorPicker extends Panel {
    private static final String KEY = "questaddons.theme.color.";
    private static final int SV_HEIGHT = 56;
    private static final int BAR = 10;
    private static final int CELL = 11;
    private static final int[] BASICS = {
        0xFFFFFFFF,
        0xFFAAAAAA,
        0xFF555555,
        0xFF1B1D1E,
        0xFF000000,
        0x00FFFFFF,
        0xFFFF5555,
        0xFFFFAA00,
        0xFFFFFF55,
        0xFF55FF55,
        0xFF55FFFF,
        0xFF5555FF,
        0xFFFF55FF,
        0xFFE69F00,
        0xFF56B4E9,
        0xFF009E73,
        0xFFF0E442,
        0xFF0072B2,
        0xFFD55E00,
        0xFFCC79A7
    };
    private static final Deque<Integer> RECENT = new ArrayDeque<>();

    private final IntSupplier read;
    private final IntConsumer write;

    @Nullable
    private final String contrastKey;

    private final FlatField hex;
    private final FlatButton dropper;
    private final Area area;
    private final Bar hue;
    private final Bar alpha;
    private final Swatches swatches;
    private float h;
    private float s;
    private float v;
    private int a = 255;
    private int lastSeen = 0x01000000;
    private boolean hexInvalid;

    public ColorPicker(Panel parent, IntSupplier read, IntConsumer write, @Nullable String contrastKey) {
        super(parent);
        this.read = read;
        this.write = write;
        this.contrastKey = contrastKey;
        hex = new FlatField(this)
                .onChange(this::typed)
                .onEnter(this::remember)
                .invalidWhen(() -> hexInvalid)
                .describe(Component.translatable(KEY + "hex"), Component.translatable(KEY + "hex.tooltip"));
        hex.setMaxLength(32);
        dropper = new FlatButton(
                        this,
                        Component.empty(),
                        (button, mouse) -> ThemeEditor.pickColor(picked -> {
                            load(ColorMath.withAlpha(picked, a));
                            commit();
                            remember();
                        }))
                .icon(Icons.COLOR_HSB)
                .tooltip(
                        Component.translatable(KEY + "dropper"),
                        Component.translatable(KEY + "dropper.tooltip").withStyle(ChatFormatting.GRAY));
        area = new Area(this);
        hue = new Bar(this, true);
        alpha = new Bar(this, false);
        swatches = new Swatches(this);
        sync(true);
    }

    public int preferredHeight(int width) {
        int perRow = Math.max(1, width / CELL);
        int rows = (palette().size() + perRow - 1) / perRow;
        return SV_HEIGHT + 4 + 14 + 4 + rows * CELL + (contrastKey != null ? 13 : 0) + 2;
    }

    @Override
    public void addWidgets() {
        add(area);
        add(hue);
        add(alpha);
        add(hex);
        add(dropper);
        add(swatches);
    }

    @Override
    public void alignWidgets() {
        int w = width;
        area.setPosAndSize(0, 0, w - BAR * 2 - 8, SV_HEIGHT);
        hue.setPosAndSize(w - BAR * 2 - 4, 0, BAR, SV_HEIGHT);
        alpha.setPosAndSize(w - BAR, 0, BAR, SV_HEIGHT);
        hex.setPosAndSize(0, SV_HEIGHT + 4, Math.min(84, w - 20), 14);
        dropper.setPosAndSize(hex.posX + hex.width + 3, SV_HEIGHT + 4, 14, 14);
        int perRow = Math.max(1, w / CELL);
        int rows = (palette().size() + perRow - 1) / perRow;
        swatches.setPosAndSize(0, SV_HEIGHT + 22, w, rows * CELL);
    }

    private int argb() {
        return ColorMath.fromHsv(h, s, v, a);
    }

    private void load(int color) {
        float[] hsv = ColorMath.toHsv(color);
        if (hsv[1] > 0 && hsv[2] > 0) {
            h = hsv[0];
        }
        if (hsv[2] > 0) {
            s = hsv[1];
        }
        v = hsv[2];
        a = ColorMath.alpha(color);
    }

    private void sync(boolean force) {
        int current = read.getAsInt();
        if (force || (current != lastSeen && !area.dragging && !hue.dragging && !alpha.dragging)) {
            load(current);
            lastSeen = current;
            hex.show(ColorMath.hex(current));
            hexInvalid = false;
        }
    }

    private void commit() {
        int color = argb();
        lastSeen = color;
        write.accept(color);
        hex.force(ColorMath.hex(color));
        hexInvalid = false;
    }

    private void remember() {
        int color = argb();
        RECENT.remove(color);
        RECENT.addFirst(color);
        while (RECENT.size() > 8) {
            RECENT.removeLast();
        }
    }

    private void typed(String text) {
        String trimmed = text.trim();
        if (!trimmed.isEmpty() && !trimmed.startsWith("#") && trimmed.matches("[0-9a-fA-F]{6}([0-9a-fA-F]{2})?")) {
            trimmed = "#" + trimmed;
        }
        Color4I parsed = ColorMath.parse(trimmed.toLowerCase(Locale.ROOT));
        hexInvalid = parsed.isEmpty();
        if (!hexInvalid) {
            int color = parsed.rgba();
            load(color);
            lastSeen = color;
            write.accept(color);
        }
    }

    private List<Integer> palette() {
        Set<Integer> colors = new LinkedHashSet<>(RECENT);
        for (int basic : BASICS) {
            colors.add(basic);
        }
        int themed = 0;
        for (ThemeCatalog.Entry entry : ThemeCatalog.colors()) {
            Color4I color = LiveTheme.color(entry.key(), ThemeEditor.valueContext());
            if (!color.isEmpty() && colors.add(color.rgba()) && ++themed >= 12) {
                break;
            }
        }
        return new ArrayList<>(colors);
    }

    @Override
    public void drawBackground(GuiGraphicsExtractor graphics, Theme theme, int x, int y, int w, int h) {
        sync(false);
        if (contrastKey == null) {
            return;
        }
        ThemeValues.OptionalDoubleRatio contrast = ThemeValues.contrast(contrastKey, ThemeEditor.valueContext());
        int lineY = y + h - 11;
        if (!contrast.present()) {
            Ui.textFit(graphics, theme, Component.translatable(KEY + "contrast.unknown"), x, lineY, w, Ui.FAINT);
            return;
        }
        double ratio = contrast.ratio();
        String grade = ratio >= 7 ? "aaa" : ratio >= 4.5 ? "aa" : ratio >= 3 ? "large" : "low";
        int color = ratio >= 4.5 ? Ui.GOOD : ratio >= 3 ? Ui.CHANGED : Ui.WARN;
        Component line = Component.translatable(
                KEY + "contrast",
                String.format(Locale.ROOT, "%.1f", ratio),
                Component.translatable(KEY + "contrast." + grade));
        Ui.textFit(graphics, theme, line, x, lineY, w, color);
    }

    @Override
    public void addMouseOverText(TooltipList list) {
        super.addMouseOverText(list);
        if (contrastKey != null && isMouseOver() && getMouseY() >= getY() + height - 12) {
            list.add(Component.translatable(KEY + "contrast.title"));
            ThemeCatalog.get(ThemeValues.contrastBackground(contrastKey))
                    .ifPresent(entry -> list.add(Component.translatable(KEY + "contrast.against", entry.name())
                            .withStyle(ChatFormatting.GRAY)));
            list.add(Component.translatable(KEY + "contrast.tooltip").withStyle(ChatFormatting.GRAY));
        }
    }

    private final class Area extends Widget {
        private boolean dragging;

        private Area(Panel parent) {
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

        @Override
        public void mouseReleased(MouseButton button) {
            if (dragging && button.isLeft()) {
                dragging = false;
                update();
                remember();
            }
        }

        private void update() {
            s = Mth.clamp((getMouseX() - getX()) / (float) Math.max(1, width - 1), 0, 1);
            v = 1 - Mth.clamp((getMouseY() - getY()) / (float) Math.max(1, height - 1), 0, 1);
            commit();
        }

        @Override
        public void draw(GuiGraphicsExtractor graphics, Theme theme, int x, int y, int w, int h) {
            if (dragging) {
                update();
            }
            int pure = ColorMath.fromHsv(ColorPicker.this.h, 1, 1, 255);
            Ui.gradient(graphics, x, y, w, h, 0xFFFFFFFF, pure, 0xFFFFFFFF, pure);
            Ui.gradient(graphics, x, y, w, h, 0x00000000, 0x00000000, 0xFF000000, 0xFF000000);
            Ui.outline(graphics, x - 1, y - 1, w + 2, h + 2, Ui.LINE);
            int mx = x + Math.round(s * (w - 1));
            int my = y + Math.round((1 - v) * (h - 1));
            Ui.outline(graphics, mx - 2, my - 2, 5, 5, v > 0.5F ? 0xFF000000 : 0xFFFFFFFF);
        }

        @Override
        public void addMouseOverText(TooltipList list) {
            list.add(Component.translatable(KEY + "area"));
            list.add(Component.translatable(KEY + "area.tooltip").withStyle(ChatFormatting.GRAY));
        }
    }

    private final class Bar extends Widget {
        private final boolean isHue;
        private boolean dragging;

        private Bar(Panel parent, boolean isHue) {
            super(parent);
            this.isHue = isHue;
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

        @Override
        public void mouseReleased(MouseButton button) {
            if (dragging && button.isLeft()) {
                dragging = false;
                update();
                remember();
            }
        }

        @Override
        public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
            if (!isMouseOver() || scrollY == 0) {
                return false;
            }
            float step = (isShiftKeyDown() ? 10 : 1) * (float) Math.signum(scrollY);
            if (isHue) {
                h = (h - step / 360F + 1) % 1;
            } else {
                a = Mth.clamp(a + Math.round(step * 255 / 100F), 0, 255);
            }
            commit();
            return true;
        }

        private void update() {
            float t = Mth.clamp((getMouseY() - getY()) / (float) Math.max(1, height - 1), 0, 1);
            if (isHue) {
                h = Math.min(t, 0.9999F);
            } else {
                a = Math.round((1 - t) * 255);
            }
            commit();
        }

        @Override
        public void draw(GuiGraphicsExtractor graphics, Theme theme, int x, int y, int w, int h) {
            if (dragging) {
                update();
            }
            if (isHue) {
                for (int i = 0; i < 6; i++) {
                    int top = y + h * i / 6;
                    int bottom = y + h * (i + 1) / 6;
                    graphics.fillGradient(
                            x,
                            top,
                            x + w,
                            bottom,
                            ColorMath.fromHsv(i / 6F, 1, 1, 255),
                            ColorMath.fromHsv((i + 1) / 6F, 1, 1, 255));
                }
            } else {
                Ui.checker(graphics, x, y, w, h);
                int opaque = ColorMath.fromHsv(ColorPicker.this.h, s, v, 255);
                graphics.fillGradient(x, y, x + w, y + h, opaque, opaque & 0x00FFFFFF);
            }
            Ui.outline(graphics, x - 1, y - 1, w + 2, h + 2, Ui.LINE);
            float t = isHue ? ColorPicker.this.h : 1 - a / 255F;
            int my = y + Math.round(t * (h - 1));
            Ui.fill(graphics, x - 2, my - 1, w + 4, 3, 0xFF000000);
            Ui.fill(graphics, x - 1, my, w + 2, 1, 0xFFFFFFFF);
        }

        @Override
        public void addMouseOverText(TooltipList list) {
            String id = isHue ? "hue" : "alpha";
            list.add(Component.translatable(
                    KEY + id, isHue ? Math.round(ColorPicker.this.h * 360) : Math.round(a / 2.55F)));
            list.add(Component.translatable(KEY + id + ".tooltip").withStyle(ChatFormatting.GRAY));
        }
    }

    private final class Swatches extends Widget {
        private List<Integer> shown = List.of();

        private Swatches(Panel parent) {
            super(parent);
        }

        @Nullable
        private Integer hovered() {
            if (!isMouseOver()) {
                return null;
            }
            int perRow = Math.max(1, width / CELL);
            int index = (getMouseY() - getY()) / CELL * perRow + (getMouseX() - getX()) / CELL;
            return index >= 0 && index < shown.size() && (getMouseX() - getX()) / CELL < perRow
                    ? shown.get(index)
                    : null;
        }

        @Override
        public boolean mousePressed(MouseButton button) {
            Integer color = hovered();
            if (color == null || !button.isLeft()) {
                return false;
            }
            playClickSound();
            load(color);
            commit();
            remember();
            return true;
        }

        @Override
        public void draw(GuiGraphicsExtractor graphics, Theme theme, int x, int y, int w, int h) {
            shown = palette();
            int perRow = Math.max(1, w / CELL);
            int current = argb();
            for (int i = 0; i < shown.size(); i++) {
                int cx = x + (i % perRow) * CELL;
                int cy = y + (i / perRow) * CELL;
                Ui.swatch(graphics, cx, cy, CELL - 1, CELL - 1, shown.get(i));
                if (shown.get(i) == current) {
                    Ui.outline(graphics, cx - 1, cy - 1, CELL + 1, CELL + 1, Ui.ACCENT);
                }
            }
            Integer hovered = hovered();
            if (hovered != null) {
                int index = shown.indexOf(hovered);
                Ui.outline(
                        graphics,
                        x + (index % perRow) * CELL - 1,
                        y + (index / perRow) * CELL - 1,
                        CELL + 1,
                        CELL + 1,
                        0xFFFFFFFF);
            }
        }

        @Override
        public void addMouseOverText(TooltipList list) {
            Integer color = hovered();
            if (color != null) {
                list.add(Component.literal(ColorMath.hex(color)));
                if (RECENT.contains(color)) {
                    list.add(Component.translatable(KEY + "recent").withStyle(ChatFormatting.GRAY));
                }
            }
        }
    }
}
