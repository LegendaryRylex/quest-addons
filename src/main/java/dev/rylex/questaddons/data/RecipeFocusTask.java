package dev.rylex.questaddons.data;

import dev.ftb.mods.ftbquests.quest.task.Task;
import net.minecraft.world.item.ItemStack;

public interface RecipeFocusTask {
    String KEY = "recipe_focus";

    ItemStack questaddons$recipeFocus();

    void questaddons$setRecipeFocus(ItemStack stack);

    static ItemStack focusOf(Task task) {
        return ((RecipeFocusTask) task).questaddons$recipeFocus();
    }
}
