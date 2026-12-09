package dev.rylex.questaddons.data;

import com.mojang.serialization.Codec;
import dev.ftb.mods.ftbquests.quest.QuestObjectBase;
import dev.ftb.mods.ftbquests.quest.ServerQuestFile;
import dev.ftb.mods.ftbquests.quest.loot.RewardTable;
import dev.ftb.mods.ftbquests.quest.loot.WeightedReward;
import dev.ftb.mods.ftbquests.quest.reward.ChoiceReward;
import dev.ftb.mods.ftbquests.quest.reward.Reward;
import dev.rylex.questaddons.QuestAddons;
import dev.rylex.questaddons.net.OpenRewardChoice;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

@EventBusSubscriber(modid = QuestAddons.MOD_ID)
public final class PendingRewardChoices {
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, QuestAddons.MOD_ID);
    private static final DeferredHolder<AttachmentType<?>, AttachmentType<List<Long>>> PENDING =
            ATTACHMENTS.register("pending_reward_choices", () -> AttachmentType.<List<Long>>builder(() -> List.of())
                    .serialize(Codec.LONG.listOf())
                    .copyOnDeath()
                    .build());

    private PendingRewardChoices() {}

    public static void register(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
    }

    public static boolean canChoose(ServerPlayer player) {
        return player.connection.hasChannel(OpenRewardChoice.TYPE);
    }

    public static void grant(ServerPlayer player, RewardTable table) {
        add(player, table);
        int pending = validPending(player).size();
        if (pending == 1) {
            open(player);
        } else if (pending > 1) {
            player.sendSystemMessage(ChoiceReminder.message());
        }
    }

    public static boolean give(ServerPlayer player, Reward reward) {
        RewardTable table = choiceTable(player, reward);
        if (table != null) {
            grant(player, table);
            return true;
        }
        return !(reward instanceof ChoiceReward) && reward.tryClaim(player, true);
    }

    public static boolean hasPending(ServerPlayer player) {
        return !validPending(player).isEmpty();
    }

    public static boolean open(ServerPlayer player) {
        List<Long> pending = validPending(player);
        if (pending.isEmpty() || !canChoose(player)) {
            return false;
        }
        PacketDistributor.sendToPlayer(player, new OpenRewardChoice(pending.getFirst()));
        return true;
    }

    public static void choose(ServerPlayer player, long tableId, long rewardId) {
        List<Long> pending = new ArrayList<>(validPending(player));
        if (!pending.contains(tableId)) {
            return;
        }
        Optional<Reward> picked = ServerQuestFile.INSTANCE.getRewardTable(tableId).getWeightedRewards().stream()
                .map(WeightedReward::getReward)
                .filter(reward -> reward.id == rewardId)
                .findFirst();
        if (picked.isEmpty()) {
            open(player);
            return;
        }
        int slot = pending.indexOf(tableId);
        pending.remove(slot);
        player.setData(PENDING, List.copyOf(pending));
        RewardTable next = choiceTable(player, picked.get());
        if (next != null) {
            add(player, next);
        } else if (picked.get() instanceof ChoiceReward || !picked.get().tryClaim(player, true)) {
            List<Long> restored = new ArrayList<>(player.getData(PENDING));
            restored.add(Math.min(slot, restored.size()), tableId);
            player.setData(PENDING, List.copyOf(restored));
        }
        open(player);
    }

    private static RewardTable choiceTable(ServerPlayer player, Reward reward) {
        if (reward instanceof ChoiceReward choice
                && choice.getTable() != null
                && !choice.getTable().getWeightedRewards().isEmpty()
                && canChoose(player)) {
            return choice.getTable();
        }
        return null;
    }

    private static void add(ServerPlayer player, RewardTable table) {
        List<Long> pending = new ArrayList<>(player.getData(PENDING));
        pending.add(table.id);
        player.setData(PENDING, List.copyOf(pending));
    }

    private static List<Long> validPending(ServerPlayer player) {
        ServerQuestFile file = ServerQuestFile.INSTANCE;
        if (QuestObjectBase.isNull(file)) {
            return List.of();
        }
        List<Long> pending = player.getData(PENDING);
        List<Long> valid = pending.stream()
                .filter(id -> {
                    RewardTable table = file.getRewardTable(id);
                    return table != null && !table.getWeightedRewards().isEmpty();
                })
                .toList();
        if (valid.size() != pending.size()) {
            player.setData(PENDING, valid);
        }
        return valid;
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !(player instanceof FakePlayer)) {
            open(player);
        }
    }
}
