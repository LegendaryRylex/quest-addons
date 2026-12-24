package dev.rylex.questaddons.client;

import dev.ftb.mods.ftblibrary.client.gui.WidgetType;
import dev.ftb.mods.ftblibrary.client.gui.input.Key;
import dev.ftb.mods.ftblibrary.client.gui.input.MouseButton;
import dev.ftb.mods.ftblibrary.client.gui.widget.Panel;
import dev.ftb.mods.ftblibrary.client.gui.widget.SimpleTextButton;
import dev.ftb.mods.ftblibrary.icon.Icon;
import dev.ftb.mods.ftblibrary.util.TooltipList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

public final class EditorButton extends SimpleTextButton {
    private final BiConsumer<EditorButton, MouseButton> action;
    private final @Nullable KeyMapping hotkey;
    private final Supplier<List<Component>> tooltip;
    private final boolean enabled;

    public EditorButton(
            Panel panel,
            Icon<?> icon,
            Consumer<EditorButton> action,
            @Nullable KeyMapping hotkey,
            Component... tooltip) {
        this(panel, icon, true, action, hotkey, tooltip);
    }

    public EditorButton(
            Panel panel,
            Icon<?> icon,
            boolean enabled,
            Consumer<EditorButton> action,
            @Nullable KeyMapping hotkey,
            Component... tooltip) {
        this(panel, icon, enabled, (button, mouse) -> action.accept(button), hotkey, () -> List.of(tooltip));
    }

    public EditorButton(
            Panel panel,
            Icon<?> icon,
            boolean enabled,
            BiConsumer<EditorButton, MouseButton> action,
            @Nullable KeyMapping hotkey,
            Supplier<List<Component>> tooltip) {
        super(panel, Component.empty(), icon);
        this.action = action;
        this.hotkey = hotkey;
        this.tooltip = tooltip;
        this.enabled = enabled;
    }

    public boolean pressedBy(Key key) {
        return hotkey != null && key.matches(hotkey);
    }

    @Override
    public boolean renderTitleInCenter() {
        return true;
    }

    @Override
    public WidgetType getWidgetType() {
        return enabled ? super.getWidgetType() : WidgetType.DISABLED;
    }

    @Override
    public void onClicked(MouseButton button) {
        if (enabled) {
            action.accept(this, button);
        }
    }

    @Override
    public void addMouseOverText(TooltipList list) {
        tooltip.get().forEach(list::add);
        if (hotkey != null) {
            QuestAddonsKeys.hint(hotkey).ifPresent(list::add);
        }
    }
}
