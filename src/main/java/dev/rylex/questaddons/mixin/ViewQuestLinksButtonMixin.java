package dev.rylex.questaddons.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ftb.mods.ftbquests.quest.QuestLink;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "dev.ftb.mods.ftbquests.client.gui.quests.ViewQuestPanel$ViewQuestLinksButton", remap = false)
public abstract class ViewQuestLinksButtonMixin {
    @WrapOperation(
            method = "gotoLink",
            at = @At(value = "INVOKE", target = "Ldev/ftb/mods/ftbquests/quest/QuestLink;getX()D", ordinal = 1),
            require = 0)
    private double questaddons$scrollToLinkY(QuestLink link, Operation<Double> original) {
        return link.getY();
    }
}
