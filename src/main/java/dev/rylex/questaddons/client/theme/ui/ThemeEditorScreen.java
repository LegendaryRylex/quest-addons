package dev.rylex.questaddons.client.theme.ui;

import dev.ftb.mods.ftblibrary.client.gui.input.Key;
import dev.ftb.mods.ftblibrary.client.gui.theme.Theme;
import dev.ftb.mods.ftblibrary.client.gui.widget.BaseScreen;
import dev.ftb.mods.ftblibrary.client.gui.widget.ContextMenuItem;
import dev.ftb.mods.ftblibrary.client.gui.widget.Widget;
import dev.ftb.mods.ftblibrary.icon.Icons;
import dev.ftb.mods.ftbquests.client.ClientQuestFile;
import dev.ftb.mods.ftbquests.quest.Chapter;
import dev.ftb.mods.ftbquests.quest.Quest;
import dev.ftb.mods.ftbquests.quest.QuestObjectBase;
import dev.ftb.mods.ftbquests.quest.theme.selector.AllSelector;
import dev.ftb.mods.ftbquests.quest.theme.selector.ThemeSelector;
import dev.rylex.questaddons.client.OptionMenu;
import dev.rylex.questaddons.client.theme.LiveTheme;
import dev.rylex.questaddons.client.theme.ThemeCatalog;
import dev.rylex.questaddons.client.theme.ThemeDocument;
import dev.rylex.questaddons.client.theme.ThemeSession;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

public final class ThemeEditorScreen extends BaseScreen {
    private static final String KEY = "questaddons.theme.";
    private static final int PAD = 6;
    private static final int LIST_TOP = 80;
    private static final int BAR = 18;
    private static final int FOOTER = 26;
    private static final long TOAST_MILLIS = 3500;
    private static final long REBUILD_DELAY = 250;

    private static ThemeScope scope = ThemeScope.EVERYWHERE;
    private static PropertyList.Filter filter = PropertyList.Filter.ALL;

    @Nullable
    private static ThemeElements.Element focus;

    private final FlatButton picker;
    private final FlatButton showAll;
    private final FlatButton dock;
    private final FlatButton close;
    private final FlatButton scopeButton;
    private final FlatField search;
    private final FlatButton filterButton;
    private final FlatButton undo;
    private final FlatButton redo;
    private final FlatButton presets;
    private final FlatButton file;
    private final PropertyList list;
    private final FlatButton discard;
    private final FlatButton save;
    private String query = "";

    @Nullable
    private Component toast;

    private long toastUntil;
    private int left;
    private int seenGeneration = -1;
    private int seenKeys = -1;
    private long rebuildAt;

    @Nullable
    private ThemeSelector cachedSelector;

    private String cachedSelectorText = "";

    public ThemeEditorScreen() {
        super(null);
        picker = new FlatButton(
                        this, Component.translatable(KEY + "picker"), (button, mouse) -> ThemeEditor.toggleChoosing())
                .icon(Icons.MARKER)
                .activeWhen(ThemeEditor::isChoosing)
                .tooltip(list -> {
                    list.add(Component.translatable(KEY + "picker"));
                    list.add(Component.translatable(KEY + "picker.tooltip").withStyle(ChatFormatting.GRAY));
                });
        showAll = new FlatButton(this, Component.translatable(KEY + "focus.all"), (button, mouse) -> focus(null))
                .icon(Icons.CANCEL)
                .style(FlatButton.Style.GHOST)
                .tooltip(Component.translatable(KEY + "focus.all.tooltip"));
        dock = new FlatButton(this, Component.empty(), (button, mouse) -> ThemeEditor.toggleDock())
                .style(FlatButton.Style.GHOST)
                .tooltip(list ->
                        list.add(Component.translatable(KEY + (ThemeEditor.dockLeft() ? "dock.right" : "dock.left"))));
        close = new FlatButton(this, Component.empty(), (button, mouse) -> ThemeEditor.close())
                .icon(Icons.CANCEL)
                .style(FlatButton.Style.GHOST)
                .tooltip(list -> {
                    list.add(Component.translatable(KEY + "close"));
                    list.add(Component.translatable(KEY + "close.tooltip").withStyle(ChatFormatting.GRAY));
                });
        scopeButton = new FlatButton(this, Component.empty(), (button, mouse) -> openScopeMenu(button))
                .label(() -> Component.translatable(KEY + "scope", scope.label()))
                .icon(Icons.COMPASS)
                .tooltip(list -> {
                    list.add(Component.translatable(KEY + "scope.title"));
                    list.add(Component.translatable(KEY + "scope.tooltip").withStyle(ChatFormatting.GRAY));
                    if (!scope.everywhere()) {
                        list.add(Component.literal("[" + scope.selector() + "]").withStyle(ChatFormatting.DARK_GRAY));
                    }
                });
        search = new FlatField(this)
                .onChange(text -> {
                    query = text.trim().toLowerCase(Locale.ROOT);
                    list().rebuild();
                })
                .hint(Component.translatable(KEY + "search").getString())
                .describe(Component.translatable(KEY + "search"), Component.translatable(KEY + "search.tooltip"));
        filterButton = new FlatButton(this, Component.empty(), (button, mouse) -> openFilterMenu(button))
                .label(() -> filter.title())
                .activeWhen(() -> filter != PropertyList.Filter.ALL)
                .tooltip(list -> {
                    list.add(Component.translatable(KEY + "filter"));
                    list.add(filter.tooltip().copy().withStyle(ChatFormatting.GRAY));
                });
        undo = FlatButton.of(this, Component.empty(), ThemeSession::undo)
                .icon(Icons.UNDO)
                .enabledWhen(ThemeSession::canUndo)
                .tooltip(list -> {
                    list.add(Component.translatable(KEY + "undo"));
                    list.add(Component.translatable(KEY + "shortcut", "Ctrl+Z").withStyle(ChatFormatting.DARK_GRAY));
                });
        redo = FlatButton.of(this, Component.empty(), ThemeSession::redo)
                .icon(Icons.REDO)
                .enabledWhen(ThemeSession::canRedo)
                .tooltip(list -> {
                    list.add(Component.translatable(KEY + "redo"));
                    list.add(Component.translatable(KEY + "shortcut", "Ctrl+Y").withStyle(ChatFormatting.DARK_GRAY));
                });
        presets = new FlatButton(
                        this, Component.translatable(KEY + "presets"), (button, mouse) -> openPresetMenu(button))
                .icon(Icons.ART)
                .tooltip(
                        Component.translatable(KEY + "presets"),
                        Component.translatable(KEY + "presets.tooltip").withStyle(ChatFormatting.GRAY));
        file = new FlatButton(this, Component.translatable(KEY + "file"), (button, mouse) -> openFileMenu(button))
                .icon(Icons.SETTINGS)
                .tooltip(
                        Component.translatable(KEY + "file"),
                        Component.translatable(KEY + "file.tooltip").withStyle(ChatFormatting.GRAY));
        list = new PropertyList(this);
        discard = FlatButton.of(this, Component.translatable(KEY + "discard"), this::confirmDiscard)
                .enabledWhen(ThemeSession::isDirty)
                .tooltip(
                        Component.translatable(KEY + "discard"),
                        Component.translatable(KEY + "discard.tooltip").withStyle(ChatFormatting.GRAY));
        save = FlatButton.of(this, Component.translatable(KEY + "save"), this::save)
                .style(FlatButton.Style.PRIMARY)
                .enabledWhen(ThemeSession::isDirty)
                .tooltip(list -> {
                    list.add(Component.translatable(KEY + "save"));
                    list.add(Component.translatable(KEY + "save.tooltip").withStyle(ChatFormatting.GRAY));
                    list.add(Component.translatable(KEY + "shortcut", "Ctrl+S").withStyle(ChatFormatting.DARK_GRAY));
                });
        setRenderBlur(false);
    }

    public PropertyList list() {
        return list;
    }

    public ThemeScope scope() {
        return scope;
    }

    public PropertyList.Filter filter() {
        return filter;
    }

    public String query() {
        return query;
    }

    public void clearSearch() {
        search.force("");
        query = "";
    }

    @Nullable
    public ThemeElements.Element focus() {
        return focus;
    }

    public static void clearFocus() {
        focus = null;
    }

    public void focus(@Nullable ThemeElements.Element element) {
        focus = element;
        if (element != null) {
            clearSearch();
        }
        relayout();
        list.scrollToTop();
        list.rebuild();
    }

    private boolean barShown() {
        return focus != null || ThemeEditor.isChoosing();
    }

    private int listTop() {
        return LIST_TOP + (barShown() ? BAR : 0);
    }

    public boolean matches(ThemeCatalog.Entry entry) {
        if (focus != null && !focus.keys().contains(entry.key())) {
            return false;
        }
        if (query.isEmpty()) {
            return true;
        }
        if (entry.key().contains(query.replace(' ', '_'))
                || entry.name().getString().toLowerCase(Locale.ROOT).contains(query)) {
            return true;
        }
        return entry.tooltip()
                .map(tip -> tip.getString().toLowerCase(Locale.ROOT).contains(query))
                .orElse(false);
    }

    public ThemeSelector scopeSelector() {
        if (cachedSelector == null || !cachedSelectorText.equals(scope.selector())) {
            cachedSelectorText = scope.selector();
            ThemeSelector parsed = LiveTheme.selector(scope.selector());
            cachedSelector = parsed == null ? AllSelector.INSTANCE : parsed;
        }
        return cachedSelector;
    }

    public void useSelector(String selector) {
        setScope(
                selector.equals(ThemeDocument.ALL)
                        ? ThemeScope.BASE
                        : new ThemeScope(selector, Component.literal("[" + selector + "]"), false));
    }

    private void setScope(ThemeScope next) {
        scope = next;
        list.rebuild();
    }

    public void relayout() {
        refreshWidgets();
    }

    public void place(int windowWidth, int windowHeight) {
        int w = ThemeEditor.width(windowWidth);
        left = ThemeEditor.left(windowWidth);
        if (w != width || windowHeight != height) {
            setSize(w, windowHeight);
            refreshWidgets();
        }
    }

    @Override
    public int getX() {
        return left;
    }

    @Override
    public int getY() {
        return 0;
    }

    public boolean contains(int mouseX, int mouseY) {
        return mouseX >= left && mouseX < left + width && mouseY >= 0 && mouseY < height;
    }

    @Override
    public boolean onInit() {
        return true;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public void onBack() {}

    public void toast(Component message) {
        toast = message;
        toastUntil = Util.getMillis() + TOAST_MILLIS;
    }

    @Override
    public void addWidgets() {
        dock.icon(ThemeEditor.dockLeft() ? Icons.RIGHT : Icons.LEFT);
        addAll(picker, dock, close, scopeButton, search, filterButton, undo, redo, presets, file, list, discard, save);
        if (focus != null && !ThemeEditor.isChoosing()) {
            add(showAll);
        }
    }

    @Override
    public void alignWidgets() {
        int inner = width - PAD * 2;
        close.setPosAndSize(width - PAD - 14, 4, 14, 14);
        dock.setPosAndSize(close.posX - 16, 4, 14, 14);
        int pickerWidth = Math.max(40, picker.preferredWidth(getTheme()));
        picker.setPosAndSize(dock.posX - 4 - pickerWidth, 3, pickerWidth, 16);
        int showAllWidth = Math.max(48, showAll.preferredWidth(getTheme()));
        showAll.setPosAndSize(width - PAD - showAllWidth, LIST_TOP, showAllWidth, 14);
        scopeButton.setPosAndSize(PAD, 22, inner, 16);
        int filterWidth = 62;
        search.setPosAndSize(PAD, 42, inner - filterWidth - 4, 15);
        filterButton.setPosAndSize(width - PAD - filterWidth, 42, filterWidth, 15);
        undo.setPosAndSize(PAD, 61, 16, 15);
        redo.setPosAndSize(PAD + 18, 61, 16, 15);
        int rest = inner - 38;
        presets.setPosAndSize(PAD + 38, 61, rest / 2 - 2, 15);
        file.setPosAndSize(PAD + 38 + rest / 2 + 2, 61, rest - rest / 2 - 2, 15);
        list.setPosAndSize(PAD - 2, listTop(), inner + 4, height - listTop() - FOOTER - 2);
        int saveWidth = Math.max(44, save.preferredWidth(getTheme()));
        int discardWidth = Math.max(48, discard.preferredWidth(getTheme()));
        save.setPosAndSize(width - PAD - saveWidth, height - FOOTER + 5, saveWidth, 16);
        discard.setPosAndSize(save.posX - 4 - discardWidth, height - FOOTER + 5, discardWidth, 16);
        list.alignWidgets();
    }

    @Override
    public void drawBackground(GuiGraphicsExtractor graphics, Theme theme, int x, int y, int w, int h) {
        watchChanges();
        Ui.fill(graphics, x, y, w, h, Ui.BACKGROUND);
        Ui.fill(graphics, ThemeEditor.dockLeft() ? x + w - 1 : x, y, 1, h, Ui.LINE);
        Ui.text(
                graphics,
                theme,
                Component.translatable(KEY + "title").withStyle(ChatFormatting.BOLD),
                x + PAD,
                y + 7,
                Ui.TEXT);
        Ui.fill(graphics, x + PAD, y + LIST_TOP - 3, w - PAD * 2, 1, Ui.LINE);
        if (ThemeEditor.isChoosing()) {
            Ui.fill(graphics, x + PAD, y + LIST_TOP, w - PAD * 2, 14, Ui.ACCENT_DARK);
            Ui.textFit(
                    graphics,
                    theme,
                    Component.translatable(KEY + "picker.hint"),
                    x + PAD + 4,
                    y + LIST_TOP + 3,
                    w - PAD * 2 - 8,
                    Ui.TEXT);
            Ui.fill(graphics, x + PAD, y + LIST_TOP + BAR - 3, w - PAD * 2, 1, Ui.LINE);
        } else if (focus != null) {
            Ui.textFit(
                    graphics,
                    theme,
                    Component.translatable(KEY + "focus", focus.title().copy().withStyle(ChatFormatting.BOLD)),
                    x + PAD + 2,
                    y + LIST_TOP + 3,
                    showAll.getX() - x - PAD - 6,
                    Ui.ACCENT);
            Ui.fill(graphics, x + PAD, y + LIST_TOP + BAR - 3, w - PAD * 2, 1, Ui.LINE);
        }
        Ui.fill(graphics, x, y + h - FOOTER, w, FOOTER, Ui.SURFACE);
        Ui.fill(graphics, x, y + h - FOOTER, w, 1, Ui.LINE);
    }

    private void watchChanges() {
        int generation = LiveTheme.generation();
        if (generation != seenGeneration) {
            seenGeneration = generation;
            int keys = LiveTheme.knownKeys().size();
            if (filter != PropertyList.Filter.ALL || keys != seenKeys) {
                seenKeys = keys;
                rebuildAt = Util.getMillis() + REBUILD_DELAY;
            }
        }
        if (rebuildAt != 0 && Util.getMillis() >= rebuildAt) {
            rebuildAt = 0;
            list.rebuild();
        }
    }

    @Override
    public void drawForeground(GuiGraphicsExtractor graphics, Theme theme, int x, int y, int w, int h) {
        int footerY = y + h - FOOTER;
        Component status;
        int color;
        if (ThemeSession.isDirty()) {
            int count = ThemeSession.changedCount();
            status = Component.translatable(KEY + (count == 1 ? "status.unsaved_one" : "status.unsaved"), count);
            color = Ui.CHANGED;
        } else if (!ThemeSession.saved().isEmpty()) {
            status = Component.translatable(KEY + "status.saved");
            color = Ui.GOOD;
        } else {
            status = Component.translatable(KEY + "status.clean");
            color = Ui.MUTED;
        }
        Ui.textFit(graphics, theme, status, x + PAD, footerY + 9, discard.getX() - x - PAD - 4, color);
        if (toast != null && Util.getMillis() < toastUntil) {
            int toastWidth = Math.min(w - PAD * 2, theme.getStringWidth(toast) + 12);
            int toastX = x + (w - toastWidth) / 2;
            int toastY = footerY - 20;
            Ui.fill(graphics, toastX, toastY, toastWidth, 16, 0xF02F6FB8);
            Ui.textFit(graphics, theme, toast, toastX + 6, toastY + 4, toastWidth - 10, 0xFFFFFFFF);
        }
    }

    @Override
    public boolean keyPressed(Key key) {
        if (super.keyPressed(key)) {
            return true;
        }
        return key.modifiers().control() && shortcut(key.event().key());
    }

    public boolean shortcut(int keyCode) {
        switch (keyCode) {
            case GLFW.GLFW_KEY_Z -> {
                if (ThemeEditor.isShiftDown()) {
                    ThemeSession.redo();
                } else {
                    ThemeSession.undo();
                }
                return true;
            }
            case GLFW.GLFW_KEY_Y -> {
                ThemeSession.redo();
                return true;
            }
            case GLFW.GLFW_KEY_S -> {
                save();
                return true;
            }
            case GLFW.GLFW_KEY_F -> {
                search.setFocused(true);
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    private void save() {
        if (!ThemeSession.isDirty()) {
            return;
        }
        toast(Component.translatable(KEY + (ThemeSession.save() ? "saved" : "save_failed")));
    }

    private void openScopeMenu(Widget anchor) {
        List<ContextMenuItem> items = new ArrayList<>();
        items.add(scopeItem(ThemeScope.EVERYWHERE, Icons.GLOBE));
        QuestObjectBase context = ThemeEditor.context();
        Chapter chapter = context instanceof Quest quest ? quest.getChapter() : context instanceof Chapter c ? c : null;
        if (chapter != null) {
            items.add(scopeItem(
                    new ThemeScope(
                            chapter.getCodeString(),
                            Component.translatable(KEY + "scope.chapter", chapter.getTitle()),
                            false),
                    Icons.BOOK));
        }
        if (context instanceof Quest quest) {
            items.add(scopeItem(
                    new ThemeScope(
                            quest.getCodeString(),
                            Component.translatable(KEY + "scope.quest", quest.getTitle()),
                            false),
                    Icons.NOTES));
        }
        Set<String> sections = new LinkedHashSet<>();
        LiveTheme.packSelectors().forEach(selector -> {
            if (selector != AllSelector.INSTANCE) {
                sections.add(selector.toString());
            }
        });
        if (!sections.isEmpty()) {
            items.add(ContextMenuItem.SEPARATOR);
            items.add(ContextMenuItem.title(Component.translatable(KEY + "scope.pack")));
            for (String selector : sections) {
                items.add(scopeItem(
                        new ThemeScope(selector, Component.literal("[" + selector + "]"), false), Icons.MARKER));
            }
        }
        Set<String> mine = new LinkedHashSet<>(ThemeSession.draft().selectors());
        mine.removeAll(sections);
        mine.remove(ThemeDocument.ALL);
        if (chapter != null) {
            mine.remove(chapter.getCodeString());
        }
        if (context instanceof Quest quest) {
            mine.remove(quest.getCodeString());
        }
        if (!mine.isEmpty()) {
            items.add(ContextMenuItem.SEPARATOR);
            items.add(ContextMenuItem.title(Component.translatable(KEY + "scope.yours")));
            for (String selector : mine) {
                items.add(scopeItem(
                        new ThemeScope(selector, Component.literal("[" + selector + "]"), false), Icons.FEATHER));
            }
        }
        items.add(ContextMenuItem.SEPARATOR);
        items.add(scopeItem(ThemeScope.BASE, Icons.INFO));
        items.add(
                new ContextMenuItem(Component.translatable(KEY + "scope.custom"), Icons.ADD, button -> askSelector()));
        OptionMenu.openBelow(anchor, items);
    }

    private ContextMenuItem scopeItem(ThemeScope option, dev.ftb.mods.ftblibrary.icon.Icon icon) {
        return new ContextMenuItem(
                option.label(), scope.sameAs(option) ? Icons.CHECK : icon, button -> setScope(option));
    }

    private void askSelector() {
        EditorDialog.ask(
                this,
                Component.translatable(KEY + "scope.custom.title"),
                Component.translatable(KEY + "scope.custom.message"),
                Component.translatable(KEY + "scope.custom.use"),
                scope.everywhere() ? "" : scope.selector(),
                text -> !text.isBlank() && LiveTheme.selector(text.trim()) != null,
                text -> matchesNothing(text)
                        ? Optional.of(Component.translatable(KEY + "scope.custom.unmatched"))
                        : Optional.empty(),
                text -> useSelector(ThemeDocument.normalizeSelector(text)));
    }

    private static boolean matchesNothing(String text) {
        ThemeSelector selector = LiveTheme.selector(text);
        ClientQuestFile file = ClientQuestFile.getInstance();
        if (selector == null || file == null || selector.matches(file)) {
            return false;
        }
        for (QuestObjectBase object : file.getAllObjects()) {
            if (selector.matches(object)) {
                return false;
            }
        }
        return true;
    }

    private void openFilterMenu(Widget anchor) {
        List<ContextMenuItem> items = new ArrayList<>();
        for (PropertyList.Filter option : PropertyList.Filter.values()) {
            items.add(new ContextMenuItem(
                    option.title(),
                    option == filter ? Icons.CHECK : dev.ftb.mods.ftblibrary.icon.Icon.empty(),
                    button -> {
                        filter = option;
                        list.rebuild();
                    }));
        }
        OptionMenu.openBelow(anchor, items);
    }

    private void openPresetMenu(Widget anchor) {
        List<ContextMenuItem> items = new ArrayList<>();
        List<ThemeSession.Preset> all = ThemeSession.presets();
        List<ContextMenuItem> deletable = new ArrayList<>();
        boolean userHeader = false;
        for (ThemeSession.Preset preset : all) {
            if (preset.user() && !userHeader) {
                userHeader = true;
                items.add(ContextMenuItem.SEPARATOR);
                items.add(ContextMenuItem.title(Component.translatable(KEY + "presets.yours")));
            }
            items.add(new ContextMenuItem(
                    preset.name(), preset.user() ? Icons.FEATHER : Icons.ART, button -> applyPreset(preset)));
            if (preset.user()) {
                deletable.add(new ContextMenuItem(
                        preset.name(),
                        Icons.BIN,
                        button -> EditorDialog.confirm(
                                this,
                                Component.translatable(KEY + "presets.delete.title"),
                                Component.translatable(KEY + "presets.delete.message", preset.name()),
                                Component.translatable(KEY + "presets.delete.confirm"),
                                true,
                                () -> {
                                    ThemeSession.deletePreset(preset);
                                    toast(Component.translatable(KEY + "presets.deleted", preset.name()));
                                })));
            }
        }
        items.add(ContextMenuItem.SEPARATOR);
        items.add(new ContextMenuItem(
                Component.translatable(KEY + "presets.save"),
                Icons.ADD,
                button -> EditorDialog.ask(
                        this,
                        Component.translatable(KEY + "presets.save.title"),
                        Component.translatable(KEY + "presets.save.message"),
                        Component.translatable(KEY + "presets.save.confirm"),
                        ThemeSession.suggestPresetName(),
                        text -> !text.isBlank() && !text.matches(".*[\\\\/:*?\"<>|].*"),
                        text -> toast(
                                ThemeSession.savePreset(text).isPresent()
                                        ? Component.translatable(KEY + "presets.saved", text)
                                        : Component.translatable(KEY + "save_failed")))));
        if (!deletable.isEmpty()) {
            items.add(ContextMenuItem.subMenu(Component.translatable(KEY + "presets.delete"), Icons.BIN, deletable));
        }
        OptionMenu.openBelow(anchor, items);
    }

    private void applyPreset(ThemeSession.Preset preset) {
        ThemeDocument document = ThemeSession.load(preset);
        if (document.isEmpty()) {
            toast(Component.translatable(KEY + "presets.empty"));
            return;
        }
        applyDocument(document);
        toast(Component.translatable(KEY + "presets.applied", preset.name()));
    }

    private void applyDocument(ThemeDocument document) {
        ThemeSession.batch(() -> {
            for (String selector : document.selectors()) {
                for (Map.Entry<String, String> entry :
                        document.section(selector).entrySet()) {
                    if (selector.equals(ThemeDocument.ALL)) {
                        scope.write(entry.getKey(), entry.getValue());
                    } else {
                        ThemeSession.edit(selector, entry.getKey(), entry.getValue());
                    }
                }
            }
        });
    }

    private void openFileMenu(Widget anchor) {
        List<ContextMenuItem> items = new ArrayList<>();
        items.add(new ContextMenuItem(Component.translatable(KEY + "file.copy"), Icons.NOTES, button -> {
            setClipboardString(ThemeSession.draft().text());
            toast(Component.translatable(KEY + "file.copied"));
        }));
        items.add(new ContextMenuItem(Component.translatable(KEY + "file.paste"), Icons.DOWN, button -> {
            ThemeDocument pasted = ThemeDocument.parse(getClipboardString());
            if (pasted.isEmpty()) {
                toast(Component.translatable(KEY + "file.paste_empty"));
            } else {
                applyDocument(pasted);
                toast(Component.translatable(KEY + "file.pasted", pasted.size()));
            }
        }));
        items.add(new ContextMenuItem(Component.translatable(KEY + "file.folder"), Icons.SETTINGS, button -> {
            Path folder = ThemeSession.folder();
            folder.toFile().mkdirs();
            Util.getPlatform().openFile(folder.toFile());
        }));
        ClientQuestFile questFile = ClientQuestFile.getInstance();
        boolean canWrite = ThemeSession.canWriteToPack() && questFile != null && questFile.canEdit();
        ContextMenuItem write = new ContextMenuItem(
                Component.translatable(KEY + "file.pack"), Icons.BOOK_RED, button -> confirmWriteToPack());
        items.add(canWrite ? write : write.setEnabled(false));
        items.add(ContextMenuItem.SEPARATOR);
        ContextMenuItem reset = new ContextMenuItem(
                Component.translatable(KEY + "file.reset"),
                Icons.BIN,
                button -> EditorDialog.confirm(
                        this,
                        Component.translatable(KEY + "file.reset.title"),
                        Component.translatable(KEY + "file.reset.message"),
                        Component.translatable(KEY + "file.reset.confirm"),
                        true,
                        () -> {
                            ThemeSession.replace(new ThemeDocument());
                            toast(Component.translatable(KEY + "file.reset_done"));
                        }));
        items.add(ThemeSession.draft().isEmpty() ? reset.setEnabled(false) : reset);
        OptionMenu.openBelow(anchor, items);
    }

    private void confirmDiscard() {
        EditorDialog.confirm(
                this,
                Component.translatable(KEY + "discard.title"),
                Component.translatable(KEY + "discard.message"),
                Component.translatable(KEY + "discard"),
                true,
                () -> {
                    ThemeSession.discard();
                    toast(Component.translatable(KEY + "discarded"));
                });
    }

    public void confirmClose(BaseScreen book) {
        EditorDialog.choose(
                this,
                Component.translatable(KEY + "close.title"),
                Component.translatable(KEY + "close.message"),
                Component.translatable(KEY + "close.save"),
                () -> {
                    if (ThemeSession.save()) {
                        book.closeGui(true);
                    } else {
                        toast(Component.translatable(KEY + "save_failed"));
                    }
                },
                Component.translatable(KEY + "close.discard"),
                () -> {
                    ThemeSession.discard();
                    book.closeGui(true);
                });
    }

    private void confirmWriteToPack() {
        if (ThemeSession.draft().isEmpty()) {
            toast(Component.translatable(KEY + "file.pack_empty"));
            return;
        }
        Path target = ThemeSession.gameFolder().relativize(ThemeSession.packThemeFile());
        EditorDialog.confirm(
                this,
                Component.translatable(KEY + "file.pack.title"),
                Component.translatable(
                        KEY + "file.pack.message", target.toString().replace('\\', '/')),
                Component.translatable(KEY + "file.pack.confirm"),
                false,
                () -> {
                    Optional<Path> written = ThemeSession.writeToPack();
                    if (written.isPresent()) {
                        toast(Component.translatable(KEY + "file.pack.done"));
                        net.minecraft.client.Minecraft.getInstance().reloadResourcePacks();
                    } else {
                        toast(Component.translatable(KEY + "save_failed"));
                    }
                });
    }
}
