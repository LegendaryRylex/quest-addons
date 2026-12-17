package dev.rylex.questaddons.net;

import dev.rylex.questaddons.QuestAddons;
import dev.rylex.questaddons.throughput.ThroughputSync;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@EventBusSubscriber(modid = QuestAddons.MOD_ID)
public final class QuestAddonsNetwork {
    private QuestAddonsNetwork() {}

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1").optional();
        registrar.playToServer(GiveSmartFilter.TYPE, GiveSmartFilter.STREAM_CODEC, GiveSmartFilter::handle);
        registrar.playToServer(ClaimRewardChoice.TYPE, ClaimRewardChoice.STREAM_CODEC, ClaimRewardChoice::handle);
        registrar.playToClient(OpenRewardChoice.TYPE, OpenRewardChoice.STREAM_CODEC, OpenRewardChoice::handle);
        registrar.playToClient(ThroughputSync.TYPE, ThroughputSync.STREAM_CODEC, ThroughputSync::handle);
        registrar.playToClient(RecipeFocusSync.TYPE, RecipeFocusSync.STREAM_CODEC, RecipeFocusSync::handle);
    }
}
