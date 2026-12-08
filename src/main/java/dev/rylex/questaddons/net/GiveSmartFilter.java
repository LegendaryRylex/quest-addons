package dev.rylex.questaddons.net;

import dev.ftb.mods.ftbquests.integration.PermissionsHelper;
import dev.rylex.questaddons.QuestAddons;
import dev.rylex.questaddons.compat.ftbfiltersystem.FilterSystemCompat;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record GiveSmartFilter(List<String> terms) implements CustomPacketPayload {
    public static final int MAX_TERMS = 512;
    public static final int MAX_TERM_LENGTH = 1024;
    public static final Type<GiveSmartFilter> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(QuestAddons.MOD_ID, "give_smart_filter"));
    static final StreamCodec<ByteBuf, GiveSmartFilter> STREAM_CODEC = ByteBufCodecs.stringUtf8(MAX_TERM_LENGTH)
            .apply(ByteBufCodecs.list(MAX_TERMS))
            .map(GiveSmartFilter::new, GiveSmartFilter::terms);

    @Override
    public Type<GiveSmartFilter> type() {
        return TYPE;
    }

    static void handle(GiveSmartFilter payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player) || player instanceof FakePlayer) {
                return;
            }
            if (!PermissionsHelper.hasEditorPermission(player)) {
                player.displayClientMessage(
                        Component.translatable("questaddons.smart_filter.needs_editor")
                                .withStyle(ChatFormatting.RED),
                        true);
                return;
            }
            if (FilterSystemCompat.isLoaded()) {
                FilterSystemCompat.orFilterOf(payload.terms())
                        .ifPresent(stack -> ItemHandlerHelper.giveItemToPlayer(player, stack));
            }
        });
    }
}
