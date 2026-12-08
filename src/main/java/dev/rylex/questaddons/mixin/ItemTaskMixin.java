package dev.rylex.questaddons.mixin;

import dev.ftb.mods.ftblibrary.config.ConfigGroup;
import dev.ftb.mods.ftblibrary.config.Tristate;
import dev.ftb.mods.ftblibrary.ui.Button;
import dev.ftb.mods.ftblibrary.util.TooltipList;
import dev.ftb.mods.ftbquests.quest.TeamData;
import dev.ftb.mods.ftbquests.quest.task.ItemTask;
import dev.rylex.questaddons.client.ItemRecipeClick;
import dev.rylex.questaddons.client.ServerSupport;
import dev.rylex.questaddons.data.BucketRecipesTask;
import java.util.List;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ItemTask.class, remap = false)
public abstract class ItemTaskMixin {
    @Unique
    private static final String CLICK_RECIPE_KEY = "ftbquests.task.ftbquests.item.click_recipe";

    @Inject(method = "onButtonClicked", at = @At("HEAD"), cancellable = true)
    private void questaddons$showBucketFluid(Button button, boolean canClick, CallbackInfo ci) {
        Optional<ItemStack> stack = questaddons$bucket();
        Optional<FluidStack> fluid = questaddons$bucketFluid(stack);
        if (fluid.isEmpty()) {
            return;
        }
        button.playClickSound();
        ItemRecipeClick.showFluidOrItem(fluid.get(), stack.get());
        ci.cancel();
    }

    @Inject(method = "addMouseOverText", at = @At("TAIL"))
    private void questaddons$bucketTooltip(TooltipList list, TeamData teamData, CallbackInfo ci) {
        if (questaddons$bucketFluid(questaddons$bucket()).isEmpty()) {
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
    private void questaddons$bucketRecipesConfig(ConfigGroup config, CallbackInfo ci) {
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

    @Unique
    private Optional<FluidStack> questaddons$bucketFluid(Optional<ItemStack> stack) {
        boolean enabled = ItemRecipeClick.opensFluidRecipes((ItemTask) (Object) this);
        return stack.flatMap(found -> ItemRecipeClick.bucketFluid(found, enabled));
    }

    @Unique
    private Optional<ItemStack> questaddons$bucket() {
        ItemTask self = (ItemTask) (Object) this;
        if (self.consumesResources()) {
            return Optional.empty();
        }
        List<ItemStack> items = self.getValidDisplayItems();
        return items.size() == 1 ? Optional.of(items.getFirst()) : Optional.empty();
    }
}
