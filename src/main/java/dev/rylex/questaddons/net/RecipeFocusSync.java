package dev.rylex.questaddons.net;

import dev.ftb.mods.ftbquests.api.FTBQuestsAPI;
import dev.ftb.mods.ftbquests.quest.BaseQuestFile;
import dev.ftb.mods.ftbquests.quest.task.Task;
import dev.rylex.questaddons.QuestAddons;
import dev.rylex.questaddons.data.RecipeFocusTask;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Kept out of the task's own net data, so clients and servers on different Quest Addons versions still read the same quest sync. */
public record RecipeFocusSync(Map<Long, ItemStack> focuses) implements CustomPacketPayload {
    public static final Type<RecipeFocusSync> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(QuestAddons.MOD_ID, "recipe_focus_sync"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RecipeFocusSync> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.map(HashMap::new, ByteBufCodecs.VAR_LONG, ItemStack.STREAM_CODEC),
            RecipeFocusSync::focuses,
            RecipeFocusSync::new);

    @Override
    public Type<RecipeFocusSync> type() {
        return TYPE;
    }

    public static void send(BaseQuestFile file, Collection<ServerPlayer> players) {
        Map<Long, ItemStack> focuses = new HashMap<>();
        for (Task task : file.getAllTasks()) {
            ItemStack focus = RecipeFocusTask.focusOf(task);
            if (!focus.isEmpty()) {
                focuses.put(task.id, focus);
            }
        }
        if (focuses.isEmpty()) {
            return;
        }
        RecipeFocusSync payload = new RecipeFocusSync(focuses);
        for (ServerPlayer player : players) {
            if (player.connection.hasChannel(TYPE)) {
                PacketDistributor.sendToPlayer(player, payload);
            }
        }
    }

    static void handle(RecipeFocusSync payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            BaseQuestFile file = FTBQuestsAPI.api().getQuestFile(true);
            if (file == null) {
                return;
            }
            payload.focuses().forEach((id, focus) -> {
                if (file.getTask(id) instanceof RecipeFocusTask task) {
                    task.questaddons$setRecipeFocus(focus);
                }
            });
            file.clearCachedData();
        });
    }
}
