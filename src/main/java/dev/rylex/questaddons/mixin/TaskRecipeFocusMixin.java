package dev.rylex.questaddons.mixin;

import dev.ftb.mods.ftbquests.quest.QuestObject;
import dev.ftb.mods.ftbquests.quest.task.CustomTask;
import dev.ftb.mods.ftbquests.quest.task.Task;
import dev.rylex.questaddons.data.RecipeFocusTask;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Task.class, remap = false)
public abstract class TaskRecipeFocusMixin extends QuestObject implements RecipeFocusTask {
    @Unique
    private ItemStack questaddons$recipeFocus = ItemStack.EMPTY;

    private TaskRecipeFocusMixin(long id) {
        super(id);
    }

    @Override
    public ItemStack questaddons$recipeFocus() {
        return questaddons$recipeFocus;
    }

    @Override
    public void questaddons$setRecipeFocus(ItemStack stack) {
        questaddons$recipeFocus = stack;
    }

    @Inject(method = "writeData", at = @At("TAIL"))
    private void questaddons$writeRecipeFocus(CompoundTag nbt, HolderLookup.Provider provider, CallbackInfo ci) {
        if (!questaddons$recipeFocus.isEmpty()) {
            nbt.put(KEY, saveItemSingleLine(questaddons$recipeFocus));
        }
    }

    @Inject(method = "readData", at = @At("TAIL"))
    private void questaddons$readRecipeFocus(CompoundTag nbt, HolderLookup.Provider provider, CallbackInfo ci) {
        boolean present = nbt.contains(KEY) && !((Object) this instanceof CustomTask);
        questaddons$recipeFocus = present ? itemOrMissingFromNBT(nbt.get(KEY), provider) : ItemStack.EMPTY;
    }
}
