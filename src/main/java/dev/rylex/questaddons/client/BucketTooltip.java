package dev.rylex.questaddons.client;

import dev.ftb.mods.ftblibrary.ui.Panel;
import dev.ftb.mods.ftblibrary.ui.ScreenWrapper;
import dev.ftb.mods.ftblibrary.ui.Widget;
import dev.ftb.mods.ftbquests.client.gui.quests.QuestDescriptionTextField;
import dev.ftb.mods.ftbquests.client.gui.quests.QuestScreen;
import dev.ftb.mods.ftbquests.client.gui.quests.TaskButton;
import dev.ftb.mods.ftbquests.client.gui.quests.embedded.ItemContentsWidget;
import dev.ftb.mods.ftbquests.quest.task.ItemTask;
import dev.rylex.questaddons.QuestAddons;
import dev.rylex.questaddons.config.PackConfig;
import dev.rylex.questaddons.mixin.TaskButtonAccessor;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

@EventBusSubscriber(modid = QuestAddons.MOD_ID, value = Dist.CLIENT)
public final class BucketTooltip {
    private BucketTooltip() {}

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        if (!(Minecraft.getInstance().screen instanceof ScreenWrapper wrapper
                && wrapper.getGui() instanceof QuestScreen screen)) {
            return;
        }
        Widget hovered = hovered(screen);
        if (ItemRecipeClick.bucketFluid(event.getItemStack(), enabledFor(hovered))
                        .isEmpty()
                || !opensFluidRecipes(screen, hovered)) {
            return;
        }
        event.getToolTip()
                .add(Component.translatable("questaddons.gui.bucket_recipes").withStyle(ChatFormatting.GRAY));
    }

    private static boolean enabledFor(Widget hovered) {
        if (hovered instanceof TaskButton button
                && ((TaskButtonAccessor) button).questaddons$task() instanceof ItemTask task) {
            return ItemRecipeClick.opensFluidRecipes(task);
        }
        return PackConfig.BUCKET_OPENS_FLUID_RECIPES.get();
    }

    private static boolean opensFluidRecipes(QuestScreen screen, Widget hovered) {
        if (hovered instanceof ItemContentsWidget || hovered instanceof TaskButton) {
            return true;
        }
        return hovered instanceof QuestDescriptionTextField field
                && field.getComponentStyleAt(screen.getTheme(), screen.getMouseX(), screen.getMouseY())
                        .filter(BucketRecipes::isItemRecipeLink)
                        .isPresent();
    }

    private static Widget hovered(Widget widget) {
        if (widget instanceof Panel panel) {
            for (Widget child : panel.getWidgets()) {
                if (child.isMouseOver()) {
                    return hovered(child);
                }
            }
        }
        return widget;
    }
}
