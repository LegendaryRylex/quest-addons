package dev.rylex.questaddons.net;

import dev.rylex.questaddons.QuestAddons;
import io.netty.buffer.ByteBuf;
import java.util.function.LongConsumer;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record OpenRewardChoice(long tableId) implements CustomPacketPayload {
    public static final Type<OpenRewardChoice> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(QuestAddons.MOD_ID, "open_reward_choice"));
    static final StreamCodec<ByteBuf, OpenRewardChoice> STREAM_CODEC =
            ByteBufCodecs.VAR_LONG.map(OpenRewardChoice::new, OpenRewardChoice::tableId);

    private static LongConsumer handler = tableId -> {};

    public static void setHandler(LongConsumer openChoice) {
        handler = openChoice;
    }

    @Override
    public Type<OpenRewardChoice> type() {
        return TYPE;
    }

    static void handle(OpenRewardChoice payload, IPayloadContext context) {
        context.enqueueWork(() -> handler.accept(payload.tableId()));
    }
}
