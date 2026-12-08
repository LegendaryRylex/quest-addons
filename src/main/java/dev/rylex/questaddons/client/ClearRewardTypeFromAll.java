package dev.rylex.questaddons.client;

import dev.architectury.networking.NetworkManager;
import dev.ftb.mods.ftblibrary.icon.Icons;
import dev.ftb.mods.ftblibrary.ui.ContextMenuItem;
import dev.ftb.mods.ftbquests.client.gui.CustomToast;
import dev.ftb.mods.ftbquests.net.DeleteObjectMessage;
import dev.ftb.mods.ftbquests.quest.Quest;
import dev.ftb.mods.ftbquests.quest.reward.Reward;
import dev.ftb.mods.ftbquests.quest.reward.RewardType;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public final class ClearRewardTypeFromAll {
    private static final String ANCHOR_KEY = "ftbquests.gui.clear_reward_all";

    private ClearRewardTypeFromAll() {}

    public static void insertInto(List<ContextMenuItem> menu, List<Quest> selected) {
        int anchor = MenuAnchors.indexOf(menu, ANCHOR_KEY);
        Map<RewardType, List<Reward>> byType = group(selected);
        if (anchor < 0 || byType.isEmpty()) {
            return;
        }
        List<Reward> every = byType.values().stream().flatMap(List::stream).toList();
        List<ContextMenuItem> options = new ArrayList<>();
        options.add(new ContextMenuItem(
                Component.translatable("questaddons.gui.clear_reward_every_type", every.size()),
                Icons.CANCEL,
                button -> clear(
                        every,
                        Component.translatable(
                                "questaddons.gui.clear_reward_every_done", every.size(), selected.size()))));
        byType.forEach((type, rewards) -> options.add(new ContextMenuItem(
                Component.translatable("questaddons.gui.clear_reward_type", type.getDisplayName(), rewards.size()),
                type.getIconSupplier(),
                button -> clear(
                        rewards,
                        Component.translatable(
                                "questaddons.gui.clear_reward_type_done",
                                rewards.size(),
                                type.getDisplayName(),
                                selected.size())))));
        ContextMenuItem original = menu.get(anchor);
        menu.set(
                anchor,
                new ContextMenuItem(original.getTitle(), original.getIcon(), button -> OptionMenu.open(button, options))
                        .setCloseMenu(false));
    }

    static Map<RewardType, List<Reward>> group(List<Quest> quests) {
        Map<RewardType, List<Reward>> byType = new LinkedHashMap<>();
        for (Quest quest : quests) {
            for (Reward reward : quest.getRewards()) {
                byType.computeIfAbsent(reward.getType(), type -> new ArrayList<>())
                        .add(reward);
            }
        }
        return byType;
    }

    private static void clear(List<Reward> rewards, Component message) {
        NetworkManager.sendToServer(
                new DeleteObjectMessage(rewards.stream().map(Reward::getId).toList()));
        Minecraft.getInstance()
                .getToasts()
                .addToast(new CustomToast(Component.translatable("ftbquests.questaddons"), Icons.CHECK, message));
    }
}
