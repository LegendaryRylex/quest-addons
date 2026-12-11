package dev.rylex.questaddons.mixin;

import dev.ftb.mods.ftbquests.quest.theme.QuestTheme;
import dev.ftb.mods.ftbquests.quest.theme.SelectorProperties;
import java.util.List;
import java.util.Set;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = QuestTheme.class, remap = false)
public interface QuestThemeAccessor {
    @Accessor("defaults")
    SelectorProperties questaddons$defaults();

    @Accessor("selectors")
    List<SelectorProperties> questaddons$selectors();

    @Accessor("knownReplacements")
    Set<String> questaddons$knownReplacements();
}
