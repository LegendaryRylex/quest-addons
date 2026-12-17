package dev.rylex.questaddons.client.theme;

import dev.rylex.questaddons.client.SmoothImage;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddPackFindersEvent;

public final class ThemeEvents {
    private ThemeEvents() {}

    public static void init(IEventBus modBus) {
        modBus.addListener(FMLClientSetupEvent.class, event -> ThemeSession.init());
        modBus.addListener(AddPackFindersEvent.class, ThemeImages::addPackFinder);
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, event -> {
            LiveTheme.update();
            ThemeTextures.update();
            SmoothImage.releaseIdle();
        });
    }
}
