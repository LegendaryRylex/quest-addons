package dev.rylex.questaddons.mixin;

import dev.ftb.mods.ftbquests.client.gui.quests.DepSidePanel;
import dev.ftb.mods.ftbquests.client.gui.quests.ViewQuestPanel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = ViewQuestPanel.class, remap = false)
public interface ViewQuestPanelAccessor {
    @Accessor("dependencySidePanel")
    DepSidePanel questaddons$dependencySidePanel();

    @Accessor("dependentSidePanel")
    DepSidePanel questaddons$dependentSidePanel();
}
