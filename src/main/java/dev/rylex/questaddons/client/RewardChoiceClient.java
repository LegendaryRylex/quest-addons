package dev.rylex.questaddons.client;

import dev.ftb.mods.ftbquests.client.ClientQuestFile;
import dev.ftb.mods.ftbquests.quest.QuestObjectBase;
import dev.ftb.mods.ftbquests.quest.loot.RewardTable;
import dev.rylex.questaddons.QuestAddons;
import dev.rylex.questaddons.data.ChoiceReminder;
import dev.rylex.questaddons.net.OpenRewardChoice;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid = QuestAddons.MOD_ID, value = Dist.CLIENT)
public final class RewardChoiceClient {
    private static final int MISSING_TABLE_TICKS = 100;

    private static long waitingTable;
    private static int missingTicks;

    private RewardChoiceClient() {}

    public static void init() {
        OpenRewardChoice.setHandler(RewardChoiceClient::request);
    }

    private static void request(long tableId) {
        waitingTable = tableId;
        missingTicks = 0;
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (waitingTable == 0L || mc.player == null || mc.screen != null) {
            return;
        }
        ClientQuestFile file = ClientQuestFile.INSTANCE;
        RewardTable table = QuestObjectBase.isNull(file) ? null : file.getRewardTable(waitingTable);
        if (table == null) {
            if (++missingTicks >= MISSING_TABLE_TICKS) {
                waitingTable = 0L;
                remind();
            }
            return;
        }
        waitingTable = 0L;
        new RewardChoiceScreen(table).openGui();
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        waitingTable = 0L;
    }

    static void remind() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.player.displayClientMessage(ChoiceReminder.message(), false);
        }
    }
}
