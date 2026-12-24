package dev.rylex.questaddons.mixin;

import dev.ftb.mods.ftbquests.quest.ImageClickAction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(value = ImageClickAction.class, remap = false)
public abstract class ImageClickActionMixin {
    @ModifyArg(
            method = "lambda$openQuest$1",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Ldev/ftb/mods/ftbquests/client/gui/quests/QuestScreen;open(Ldev/ftb/mods/ftbquests/quest/QuestObject;Z)V"),
            index = 1)
    private static boolean questaddons$focusOpenedQuest(boolean focus) {
        return true;
    }
}
