package dev.rylex.questaddons.client;

import dev.ftb.mods.ftblibrary.ui.Button;
import dev.ftb.mods.ftblibrary.util.TooltipList;
import dev.ftb.mods.ftbquests.FTBQuests;
import dev.ftb.mods.ftbquests.quest.task.EnergyTask;
import dev.ftb.mods.ftbquests.quest.task.FluidTask;
import dev.ftb.mods.ftbquests.quest.task.InteractionTask;
import dev.ftb.mods.ftbquests.quest.task.ItemTask;
import dev.ftb.mods.ftbquests.quest.task.KillTask;
import dev.ftb.mods.ftbquests.quest.task.ObservationTask;
import dev.ftb.mods.ftbquests.quest.task.Task;
import dev.rylex.questaddons.data.RecipeFocusTask;
import dev.rylex.questaddons.throughput.ThroughputTask;
import java.util.List;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

public final class RecipeFocusClick {
    private static final String CLICK_RECIPE = "ftbquests.task.ftbquests.item.click_recipe";
    private static final Set<String> REPLACED_HINTS =
            Set.of(CLICK_RECIPE, "ftbquests.task.ftbquests.item.view_items", "ftbquests.task.click_to_submit");

    private RecipeFocusClick() {}

    public static boolean open(Task task, Button button, boolean canClick) {
        if (!opens(task, canClick)) {
            return false;
        }
        button.playClickSound();
        FTBQuests.getRecipeModHelper().showRecipes(RecipeFocusTask.focusOf(task));
        return true;
    }

    public static void addHint(Task task, TooltipList list, boolean canClick) {
        if (!opens(task, canClick)) {
            return;
        }
        Component hint =
                Component.translatable(CLICK_RECIPE).withStyle(ChatFormatting.YELLOW, ChatFormatting.UNDERLINE);
        List<Component> lines = list.getLines();
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).getContents() instanceof TranslatableContents contents
                    && REPLACED_HINTS.contains(contents.getKey())) {
                lines.set(i, hint);
                return;
            }
        }
        list.blankLine();
        list.add(hint);
    }

    private static boolean opens(Task task, boolean canClick) {
        return !RecipeFocusTask.focusOf(task).isEmpty()
                && FTBQuests.getRecipeModHelper().isRecipeModAvailable()
                && !(canClick && submitsOnClick(task));
    }

    private static boolean submitsOnClick(Task task) {
        return switch (task) {
            case ItemTask item -> item.consumesResources() && !item.isTaskScreenOnly();
            case FluidTask fluid -> false;
            case EnergyTask energy -> false;
            case ThroughputTask throughput -> false;
            case KillTask kill -> false;
            case InteractionTask interaction -> false;
            case ObservationTask observation -> false;
            default -> task.autoSubmitOnPlayerTick() <= 0;
        };
    }
}
