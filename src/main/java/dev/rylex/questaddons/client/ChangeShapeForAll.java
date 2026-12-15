package dev.rylex.questaddons.client;

import dev.ftb.mods.ftblibrary.config.ConfigValue;
import dev.ftb.mods.ftblibrary.icon.Icon;
import dev.ftb.mods.ftblibrary.icon.Icons;
import dev.ftb.mods.ftblibrary.ui.ContextMenuItem;
import dev.ftb.mods.ftbquests.client.gui.CustomToast;
import dev.ftb.mods.ftbquests.quest.QuestObject;
import dev.ftb.mods.ftbquests.quest.QuestShape;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public final class ChangeShapeForAll {
    private static final String DEFAULT_SHAPE = "default";
    private static final String SHAPE = "appearance.shape";
    private static final String ANCHOR_KEY = "ftbquests.gui.bulk_change_size";

    private ChangeShapeForAll() {}

    public static void insertInto(List<ContextMenuItem> menu, QuestObject clicked, List<QuestObject> targets) {
        int anchor = MenuAnchors.indexOf(menu, ANCHOR_KEY);
        if (anchor >= 0 && !targets.isEmpty()) {
            menu.add(
                    anchor + 1,
                    subMenu(targets, currentShape(targets.contains(clicked) ? clicked : targets.getFirst())));
        }
    }

    private static String currentShape(QuestObject object) {
        ConfigValue<?> value = SelectionTargets.value(object, SHAPE);
        return value != null && value.getValue() instanceof String shape && !shape.isEmpty() ? shape : DEFAULT_SHAPE;
    }

    private static ContextMenuItem subMenu(List<QuestObject> targets, String current) {
        List<ContextMenuItem> options = new ArrayList<>();
        for (String shape : QuestShape.idMapWithDefault) {
            options.add(new ContextMenuItem(
                    QuestShape.idMapWithDefault.getDisplayName(shape),
                    shape.equals(current) ? Icons.CHECK : Icon.empty(),
                    button -> apply(targets, shape)));
        }
        Component title = Component.translatable("questaddons.gui.change_shape_all", targets.size());
        return new ContextMenuItem(title, Icons.SETTINGS, button -> OptionMenu.open(button, options))
                .setCloseMenu(false);
    }

    private static void apply(List<QuestObject> targets, String shape) {
        List<QuestObject> changed = targets.stream()
                .filter(target -> SelectionTargets.set(target, SHAPE, shape))
                .toList();
        SelectionTargets.send(changed);
        Minecraft.getInstance()
                .getToasts()
                .addToast(new CustomToast(
                        Component.translatable("ftbquests.questaddons"),
                        Icons.CHECK,
                        Component.translatable(
                                "questaddons.gui.change_shape_done",
                                changed.size(),
                                QuestShape.idMapWithDefault.getDisplayName(shape))));
    }
}
