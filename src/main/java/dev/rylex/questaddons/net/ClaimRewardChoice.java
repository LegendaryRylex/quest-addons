package dev.rylex.questaddons.net;

import dev.rylex.questaddons.QuestAddons;
import dev.rylex.questaddons.data.PendingRewardChoices;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ClaimRewardChoice(long tableId, long rewardId) implements CustomPacketPayload {
    public static final Type<ClaimRewardChoice> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(QuestAddons.MOD_ID, "claim_reward_choice"));
    static final StreamCodec<ByteBuf, ClaimRewardChoice> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_LONG,
            ClaimRewardChoice::tableId,
            ByteBufCodecs.VAR_LONG,
            ClaimRewardChoice::rewardId,
            ClaimRewardChoice::new);

    @Override
    public Type<ClaimRewardChoice> type() {
        return TYPE;
    }

    static void handle(ClaimRewardChoice payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player && !(player instanceof FakePlayer)) {
                PendingRewardChoices.choose(player, payload.tableId(), payload.rewardId());
            }
        });
    }
}
