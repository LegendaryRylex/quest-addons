package dev.rylex.questaddons.mixin;

import dev.ftb.mods.ftbquests.quest.theme.SelectorProperties;
import dev.ftb.mods.ftbquests.quest.theme.ThemeLoader;
import dev.ftb.mods.ftbquests.quest.theme.selector.ThemeSelector;
import java.util.List;
import java.util.Map;
import net.minecraft.server.packs.resources.Resource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(value = ThemeLoader.class, remap = false)
public interface ThemeLoaderInvoker {
    @Invoker("parse")
    static void questaddons$parse(Map<ThemeSelector, SelectorProperties> map, List<String> lines) {
        throw new AssertionError();
    }

    @Invoker("resourceSorter")
    static int questaddons$resourceSorter(Resource first, Resource second) {
        throw new AssertionError();
    }
}
