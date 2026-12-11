package dev.rylex.questaddons.client.theme.ui;

import dev.ftb.mods.ftblibrary.client.gui.theme.Theme;
import dev.ftb.mods.ftblibrary.client.gui.widget.Panel;
import dev.ftb.mods.ftbquests.quest.QuestObjectBase;
import dev.ftb.mods.ftbquests.quest.theme.selector.AllSelector;
import dev.ftb.mods.ftbquests.quest.theme.selector.ThemeSelector;
import dev.rylex.questaddons.client.theme.LiveTheme;
import dev.rylex.questaddons.client.theme.ThemeCatalog;
import java.util.Optional;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

public abstract class ValueEditor extends Panel {
    protected static final int PAD = 5;
    private static final int NOTICE = 24;
    private static final String KEY = "questaddons.theme.notice.";

    protected final ThemeEditorScreen editor;
    protected final ThemeCatalog.Entry entry;
    private final FlatButton jump;

    @Nullable
    private Component notice;

    private boolean noticeWarn;
    private String noticeSelector = "";
    private boolean hadNotice;

    protected ValueEditor(Panel parent, ThemeEditorScreen editor, ThemeCatalog.Entry entry) {
        super(parent);
        this.editor = editor;
        this.entry = entry;
        jump = FlatButton.of(this, Component.translatable(KEY + "edit_there"), () -> editor.useSelector(noticeSelector))
                .style(FlatButton.Style.GHOST);
    }

    protected abstract int bodyHeight(int width);

    protected abstract void addBody();

    protected abstract void alignBody(int x, int y, int width);

    protected String key() {
        return entry.key();
    }

    protected String raw() {
        String draft = editor.scope().draftValue(key());
        if (draft != null) {
            return draft;
        }
        return LiveTheme.resolve(key(), ThemeEditor.valueContext(), true)
                .map(LiveTheme.Resolved::raw)
                .orElse("");
    }

    protected void write(@Nullable String value) {
        editor.scope().write(key(), value);
    }

    private void updateNotice() {
        notice = null;
        ThemeScope scope = editor.scope();
        if (scope.everywhere()) {
            return;
        }
        ThemeSelector mine = editor.scopeSelector();
        QuestObjectBase target = ThemeEditor.valueContext();
        if (target == null || !mine.matches(target)) {
            return;
        }
        Optional<LiveTheme.Resolved> resolved = LiveTheme.resolve(key(), target, true);
        if (resolved.isEmpty()) {
            return;
        }
        ThemeSelector source = resolved.get().source();
        if (source.equals(mine)) {
            return;
        }
        noticeSelector = source.toString();
        if (scope.hasDraft(key())) {
            notice = Component.translatable(KEY + "overridden", "[" + noticeSelector + "]");
            noticeWarn = true;
        } else if (source != AllSelector.INSTANCE) {
            notice = Component.translatable(KEY + "set_by", "[" + noticeSelector + "]");
            noticeWarn = false;
        }
    }

    public final int preferredHeight(int width) {
        updateNotice();
        hadNotice = notice != null;
        return PAD + (hadNotice ? NOTICE : 0) + bodyHeight(width - PAD * 2) + PAD;
    }

    @Override
    public final void addWidgets() {
        addBody();
        add(jump);
    }

    @Override
    public final void alignWidgets() {
        int top = PAD + (hadNotice ? NOTICE : 0);
        jump.setPosAndSize(width - PAD - 70, PAD + 1, 70, 12);
        alignBody(PAD, top, width - PAD * 2);
    }

    @Override
    public boolean shouldDraw() {
        return true;
    }

    @Override
    public void drawBackground(GuiGraphicsExtractor graphics, Theme theme, int x, int y, int w, int h) {
        updateNotice();
        if ((notice != null) != hadNotice) {
            editor.list().requestLayout();
        }
        Ui.fill(graphics, x, y, w, h, Ui.SURFACE);
        Ui.fill(graphics, x, y, 2, h, Ui.ACCENT_DARK);
        jump.setWidth(notice != null ? 70 : 0);
        if (notice != null && hadNotice) {
            int color = noticeWarn ? Ui.WARN : Ui.MUTED;
            Ui.fill(graphics, x + PAD, y + PAD - 1, w - PAD * 2, NOTICE - 4, noticeWarn ? 0x26FF7A7A : 0x14FFFFFF);
            graphics.textWithWordWrap(theme.getFont(), notice, x + PAD + 3, y + PAD + 1, w - PAD * 2 - 80, color);
        }
    }
}
