package dev.rylex.questaddons.throughput;

import dev.rylex.questaddons.QuestAddons;
import io.netty.buffer.ByteBuf;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ThroughputSync(UUID teamId, long taskId, long currentRate) implements CustomPacketPayload {
    public static final Type<ThroughputSync> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(QuestAddons.MOD_ID, "throughput_sync"));
    public static final StreamCodec<ByteBuf, ThroughputSync> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC,
            ThroughputSync::teamId,
            ByteBufCodecs.VAR_LONG,
            ThroughputSync::taskId,
            ByteBufCodecs.VAR_LONG,
            ThroughputSync::currentRate,
            ThroughputSync::new);

    @Override
    public Type<ThroughputSync> type() {
        return TYPE;
    }

    public static void handle(ThroughputSync payload, IPayloadContext context) {
        context.enqueueWork(
                () -> ThroughputTelemetry.update(payload.teamId(), payload.taskId(), payload.currentRate()));
    }
}
