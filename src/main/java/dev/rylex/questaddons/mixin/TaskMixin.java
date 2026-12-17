package dev.rylex.questaddons.mixin;

import dev.ftb.mods.ftblibrary.config.ConfigGroup;
import dev.ftb.mods.ftblibrary.icon.Icon;
import dev.ftb.mods.ftblibrary.icon.ItemIcon;
import dev.ftb.mods.ftbquests.quest.task.CustomTask;
import dev.ftb.mods.ftbquests.quest.task.Task;
import dev.rylex.questaddons.client.ServerSupport;
import dev.rylex.questaddons.data.RecipeFocusTask;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = Task.class, remap = false)
public abstract class TaskMixin {
    @Inject(method = "getAltIcon", at = @At("HEAD"), cancellable = true)
    private void questaddons$recipeFocusIcon(CallbackInfoReturnable<Icon> cir) {
        ItemStack focus = RecipeFocusTask.focusOf((Task) (Object) this);
        if (!focus.isEmpty()) {
            cir.setReturnValue(ItemIcon.getItemIcon(focus));
        }
    }

    @Inject(method = "fillConfigGroup", at = @At("TAIL"))
    private void questaddons$recipeFocusConfig(ConfigGroup config, CallbackInfo ci) {
        if ((Object) this instanceof CustomTask || !ServerSupport.hasMod()) {
            return;
        }
        RecipeFocusTask task = (RecipeFocusTask) this;
        config.addItemStack(
                        RecipeFocusTask.KEY,
                        task.questaddons$recipeFocus(),
                        task::questaddons$setRecipeFocus,
                        ItemStack.EMPTY,
                        true,
                        true)
                .setNameKey("questaddons.task.recipe_focus");
    }
}
