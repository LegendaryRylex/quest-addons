package dev.rylex.questaddons.client;

import dev.ftb.mods.ftbquests.client.gui.quests.QuestScreen;
import dev.ftb.mods.ftbquests.quest.task.TaskType;
import dev.rylex.questaddons.config.PackConfig;
import dev.rylex.questaddons.net.GiveSmartFilter;
import dev.rylex.questaddons.net.ServerChannel;
import dev.rylex.questaddons.throughput.ThroughputTask;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

public final class ServerSupport {
    private ServerSupport() {}

    public static void init(IEventBus modBus) {
        ServerChannel.setProbe(() -> serverHas(GiveSmartFilter.TYPE.id()));
        modBus.addListener(FMLClientSetupEvent.class, event -> event.enqueueWork(ServerSupport::gateThroughput));
    }

    public static boolean hasMod() {
        return !PackConfig.CLIENT_ONLY.get() && serverHas(GiveSmartFilter.TYPE.id());
    }

    public static Component missingReason() {
        return Component.translatable(
                PackConfig.CLIENT_ONLY.get() ? "questaddons.server.client_only" : "questaddons.server.missing");
    }

    public static boolean serverHas(ResourceLocation channel) {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        return connection == null || connection.hasChannel(channel);
    }

    private static void gateThroughput() {
        TaskType type = ThroughputTask.type();
        TaskType.GuiProvider creation = type.getGuiProvider();
        type.setGuiProvider((panel, quest, callback) -> {
            if (hasMod()) {
                creation.openCreationGui(panel, quest, callback);
            } else {
                QuestScreen.displayError(missingReason());
            }
        });
    }
}
