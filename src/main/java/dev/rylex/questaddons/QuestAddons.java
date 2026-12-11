package dev.rylex.questaddons;

import dev.rylex.questaddons.client.DividerDesigns;
import dev.rylex.questaddons.client.ExtendedImage;
import dev.rylex.questaddons.client.FixerRules;
import dev.rylex.questaddons.client.QuestAddonsConfig;
import dev.rylex.questaddons.client.QuestAddonsKeys;
import dev.rylex.questaddons.client.RewardChoiceClient;
import dev.rylex.questaddons.client.ServerSupport;
import dev.rylex.questaddons.client.review.ReviewEvents;
import dev.rylex.questaddons.client.theme.ThemeEvents;
import dev.rylex.questaddons.config.PackConfig;
import dev.rylex.questaddons.data.PendingRewardChoices;
import dev.rylex.questaddons.throughput.ThroughputTask;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;

@Mod(QuestAddons.MOD_ID)
public final class QuestAddons {
    public static final String MOD_ID = "questaddons";

    public QuestAddons(IEventBus modBus, ModContainer container, Dist dist) {
        PendingRewardChoices.register(modBus);
        modBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(ThroughputTask::register));
        if (dist.isClient()) {
            QuestAddonsKeys.init(modBus);
            ReviewEvents.init(modBus);
            QuestAddonsConfig.init();
            ServerSupport.init(modBus);
            RewardChoiceClient.init();
            ExtendedImage.register();
            DividerDesigns.register(modBus);
            container.registerConfig(ModConfig.Type.CLIENT, PackConfig.SPEC);
            FixerRules.ensureFile();
            ThemeEvents.init(modBus);
        }
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }
}
