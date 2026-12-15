package dev.rylex.questaddons.client;

import dev.ftb.mods.ftblibrary.client.config.editable.EditableConfigValue;
import dev.ftb.mods.ftblibrary.client.config.editable.EditableDouble;
import dev.ftb.mods.ftblibrary.client.config.gui.EditStringConfigOverlay;
import dev.ftb.mods.ftblibrary.client.gui.widget.ContextMenuItem;
import dev.ftb.mods.ftbquests.client.gui.quests.QuestScreen;
import dev.ftb.mods.ftbquests.quest.QuestObject;
import java.util.List;
import net.minecraft.network.chat.Component;

public final class ResizeForAll {
    private static final String ANCHOR_KEY = "ftbquests.gui.bulk_change_size";
    private static final String SIZE = "appearance.size";
    private static final double MIN_SIZE = 0.0625;
    private static final double MAX_SIZE = 8.0;
    private static final int OVERLAY_Z = 600;

    private ResizeForAll() {}

    public static void replaceIn(
            List<ContextMenuItem> menu, QuestObject clicked, List<QuestObject> targets, QuestScreen screen) {
        int anchor = MenuAnchors.indexOf(menu, ANCHOR_KEY);
        if (anchor >= 0 && !targets.isEmpty()) {
            ContextMenuItem original = menu.get(anchor);
            menu.set(
                    anchor,
                    new ContextMenuItem(
                            original.getTitle(), original.getIcon(), button -> open(clicked, targets, screen)));
        }
    }

    private static void open(QuestObject clicked, List<QuestObject> targets, QuestScreen screen) {
        EditableDouble config = new EditableDouble(MIN_SIZE, MAX_SIZE);
        EditableConfigValue<?> current =
                SelectionTargets.value(targets.contains(clicked) ? clicked : targets.getFirst(), SIZE);
        config.setValue(current != null && current.getValue() instanceof Double size ? size : 1.0);
        EditStringConfigOverlay<Double> overlay = new EditStringConfigOverlay<>(
                        screen,
                        config,
                        accepted -> {
                            if (accepted) {
                                List<QuestObject> changed = targets.stream()
                                        .filter(target -> SelectionTargets.set(target, SIZE, config.getValue()))
                                        .toList();
                                SelectionTargets.send(changed);
                            }
                            screen.run();
                        },
                        Component.translatable("ftbquests.quest.appearance.size"))
                .atMousePosition();
        overlay.setExtraZlevel(OVERLAY_Z);
        screen.pushModalPanel(overlay);
    }
}
