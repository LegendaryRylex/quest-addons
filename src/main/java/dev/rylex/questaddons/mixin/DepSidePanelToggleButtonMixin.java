package dev.rylex.questaddons.mixin;

import dev.ftb.mods.ftblibrary.ui.Widget;
import dev.ftb.mods.ftblibrary.ui.input.MouseButton;
import dev.ftb.mods.ftblibrary.util.TooltipList;
import dev.ftb.mods.ftbquests.client.gui.quests.ViewQuestPanel;
import dev.ftb.mods.ftbquests.quest.Quest;
import dev.rylex.questaddons.client.DependencyHighlight;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "dev.ftb.mods.ftbquests.client.gui.quests.ViewQuestPanel$DepSidePanelToggleButton", remap = false)
public abstract class DepSidePanelToggleButtonMixin {
    @Shadow
    @Final
    private boolean leftSide;

    @Inject(method = "onClicked", at = @At("HEAD"), cancellable = true)
    private void questaddons$rightClickHighlights(MouseButton button, CallbackInfo ci) {
        if (!button.isRight()) {
            return;
        }

        ci.cancel();
        ViewQuestPanel panel = questaddons$panel();
        if (leftSide && panel != null && questaddons$hasDependencies(panel)) {
            DependencyHighlight.toggle(panel);
        }
    }

    @Inject(method = "addMouseOverText", at = @At("TAIL"))
    private void questaddons$highlightHint(TooltipList list, CallbackInfo ci) {
        ViewQuestPanel panel = questaddons$panel();
        if (!leftSide || panel == null || !questaddons$hasDependencies(panel)) {
            return;
        }

        String hint = DependencyHighlight.isActive(panel)
                ? "questaddons.gui.view_dependencies.unhighlight"
                : "questaddons.gui.view_dependencies.highlight";
        list.add(Component.translatable(hint).withStyle(ChatFormatting.GRAY));
    }

    private ViewQuestPanel questaddons$panel() {
        return ((Widget) (Object) this).getParent() instanceof ViewQuestPanel panel ? panel : null;
    }

    private static boolean questaddons$hasDependencies(ViewQuestPanel panel) {
        Quest quest = panel.getViewedQuest();
        return quest != null && quest.hasDependencies();
    }
}
