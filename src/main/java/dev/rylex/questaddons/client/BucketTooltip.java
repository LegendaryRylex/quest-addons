package dev.rylex.questaddons.client;

import dev.ftb.mods.ftblibrary.client.gui.widget.Panel;
import dev.ftb.mods.ftblibrary.client.gui.widget.ScreenWrapper;
import dev.ftb.mods.ftblibrary.client.gui.widget.Widget;
import dev.ftb.mods.ftbquests.client.gui.quests.QuestScreen;
import dev.rylex.questaddons.QuestAddons;
import dev.rylex.questaddons.config.PackConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

@EventBusSubscriber(modid = QuestAddons.MOD_ID, value = Dist.CLIENT)
public final class BucketTooltip {
    private static final String DESCRIPTION_FIELD = "QuestDescriptionField";

    private BucketTooltip() {}

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        if (!(Minecraft.getInstance().screen instanceof ScreenWrapper wrapper
                && wrapper.getGui() instanceof QuestScreen screen)) {
            return;
        }
        Widget hovered = hovered(screen);
        if (!opensFluidRecipes(hovered)
                || ItemRecipeClick.bucketFluid(event.getItemStack(), PackConfig.BUCKET_OPENS_FLUID_RECIPES.get())
                        .isEmpty()) {
            return;
        }
        event.getToolTip()
                .add(Component.translatable("questaddons.gui.bucket_recipes").withStyle(ChatFormatting.GRAY));
    }

    private static boolean opensFluidRecipes(Widget hovered) {
        return hovered.getClass().getName().endsWith(DESCRIPTION_FIELD);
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
