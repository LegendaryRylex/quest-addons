package dev.rylex.questaddons.mixin;

import dev.ftb.mods.ftblibrary.client.config.EditableConfigGroup;
import dev.ftb.mods.ftblibrary.client.config.Tristate;
import dev.ftb.mods.ftblibrary.util.TooltipList;
import dev.ftb.mods.ftbquests.quest.TeamData;
import dev.ftb.mods.ftbquests.quest.task.ItemTask;
import dev.rylex.questaddons.client.ItemRecipeClick;
import dev.rylex.questaddons.client.ServerSupport;
import dev.rylex.questaddons.data.BucketRecipesTask;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ItemTask.class, remap = false)
public abstract class ItemTaskMixin {
    @Unique
    private static final String CLICK_RECIPE_KEY = "ftbquests.task.ftbquests.item.click_recipe";

    @Inject(method = "addMouseOverText", at = @At("TAIL"))
    private void questaddons$bucketTooltip(TooltipList list, TeamData teamData, CallbackInfo ci) {
        ItemTask self = (ItemTask) (Object) this;
        if (self.consumesResources()) {
            return;
        }
        List<ItemStack> items = self.getValidDisplayItems();
        if (items.size() != 1
                || ItemRecipeClick.bucketFluid(items.getFirst(), ItemRecipeClick.opensFluidRecipes(self))
                        .isEmpty()) {
            return;
        }
        List<Component> lines = list.getLines();
        for (int i = 0; i < lines.size(); i++) {
            Component line = lines.get(i);
            if (line.getContents() instanceof TranslatableContents contents
                    && contents.getKey().equals(CLICK_RECIPE_KEY)) {
                lines.set(
                        i,
                        Component.translatable("questaddons.gui.bucket_recipes").withStyle(line.getStyle()));
                return;
            }
        }
    }

    @Inject(method = "fillConfigGroup", at = @At("TAIL"))
    private void questaddons$bucketRecipesConfig(EditableConfigGroup config, CallbackInfo ci) {
        if (!ServerSupport.hasMod()) {
            return;
        }
        BucketRecipesTask task = (BucketRecipesTask) this;
        config.addEnum(
                BucketRecipesTask.KEY,
                task.questaddons$bucketRecipes(),
                task::questaddons$setBucketRecipes,
                Tristate.NAME_MAP);
    }
}
