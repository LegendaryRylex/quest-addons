package dev.rylex.questaddons.client;

import dev.architectury.networking.NetworkManager;
import dev.ftb.mods.ftblibrary.icon.Icon;
import dev.ftb.mods.ftblibrary.icon.Icons;
import dev.ftb.mods.ftblibrary.ui.ContextMenuItem;
import dev.ftb.mods.ftbquests.client.gui.CustomToast;
import dev.ftb.mods.ftbquests.net.EditObjectMessage;
import dev.ftb.mods.ftbquests.quest.Quest;
import dev.ftb.mods.ftbquests.quest.QuestShape;
import dev.rylex.questaddons.mixin.QuestAccessor;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public final class ChangeShapeForAll {
    private static final String DEFAULT_SHAPE = "default";
    private static final String ANCHOR_KEY = "ftbquests.gui.bulk_change_size";

    private ChangeShapeForAll() {}

    public static void insertInto(List<ContextMenuItem> menu, Quest clicked, List<Quest> selected) {
        int anchor = MenuAnchors.indexOf(menu, ANCHOR_KEY);
        if (anchor >= 0) {
            String shape = ((QuestAccessor) (Object) clicked).questaddons$getShape();
            menu.add(anchor + 1, subMenu(selected, shape.isEmpty() ? DEFAULT_SHAPE : shape));
        }
    }

    private static ContextMenuItem subMenu(List<Quest> quests, String current) {
        List<ContextMenuItem> options = new ArrayList<>();
        for (String shape : QuestShape.idMapWithDefault) {
            options.add(new ContextMenuItem(
                    QuestShape.idMapWithDefault.getDisplayName(shape),
                    shape.equals(current) ? Icons.CHECK : Icon.empty(),
                    button -> apply(quests, shape)));
        }
        Component title = Component.translatable("questaddons.gui.change_shape_all", quests.size());
        return new ContextMenuItem(title, Icons.SETTINGS, button -> OptionMenu.open(button, options))
                .setCloseMenu(false);
    }

    private static void apply(List<Quest> quests, String shape) {
        String stored = shape.equals(DEFAULT_SHAPE) ? "" : shape;
        quests.forEach(quest -> ((QuestAccessor) (Object) quest).questaddons$setShape(stored));
        NetworkManager.sendToServer(EditObjectMessage.forQuestObjects(quests));
        Minecraft.getInstance()
                .getToasts()
                .addToast(new CustomToast(
                        Component.translatable("ftbquests.questaddons"),
                        Icons.CHECK,
                        Component.translatable(
                                "questaddons.gui.change_shape_done",
                                quests.size(),
                                QuestShape.idMapWithDefault.getDisplayName(shape))));
    }
}
