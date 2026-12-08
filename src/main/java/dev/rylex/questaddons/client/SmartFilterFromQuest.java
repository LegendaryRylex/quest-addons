package dev.rylex.questaddons.client;

import dev.ftb.mods.ftblibrary.icon.Icons;
import dev.ftb.mods.ftblibrary.ui.ContextMenuItem;
import dev.ftb.mods.ftblibrary.util.TooltipList;
import dev.ftb.mods.ftbquests.quest.Quest;
import dev.ftb.mods.ftbquests.quest.task.ItemTask;
import dev.ftb.mods.ftbquests.quest.task.Task;
import dev.rylex.questaddons.compat.ftbfiltersystem.FilterSyntax;
import dev.rylex.questaddons.compat.ftbfiltersystem.FilterSystemCompat;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public final class SmartFilterFromQuest {
    private SmartFilterFromQuest() {}

    public static boolean give(Quest quest) {
        return SmartFilter.give(taskTerms(quest), "questaddons.smart_filter.no_items");
    }

    public static ContextMenuItem menuItem(Quest quest) {
        List<Component> reasons = new ArrayList<>();
        if (!SmartFilter.canGive()) {
            reasons.add(Component.translatable("questaddons.smart_filter.needs_editor"));
        }
        if (!FilterSystemCompat.isLoaded()) {
            reasons.add(Component.translatable("questaddons.smart_filter.needs_mod"));
        }
        Component title = Component.translatable("questaddons.gui.give_smart_filter");
        ContextMenuItem item = new ContextMenuItem(title, Icons.ADD, button -> give(quest)) {
            @Override
            public void addMouseOverText(TooltipList list) {
                reasons.forEach(reason -> list.add(reason.copy().withStyle(ChatFormatting.RED)));
            }
        };
        return item.setEnabled(reasons.isEmpty());
    }

    private static Set<String> taskTerms(Quest quest) {
        Set<String> terms = new LinkedHashSet<>();
        for (Task task : quest.getTasks()) {
            if (task instanceof ItemTask itemTask) {
                addTerms(terms, itemTask);
            }
        }
        return terms;
    }

    private static void addTerms(Set<String> terms, ItemTask task) {
        Optional<String> taskFilter = FilterSystemCompat.filterOf(task.getItemStack());
        if (taskFilter.isPresent()) {
            terms.add(taskFilter.get());
            return;
        }
        for (ItemStack stack : task.getValidDisplayItems()) {
            if (!stack.isEmpty() && !FilterSystemCompat.isSmartFilter(stack)) {
                terms.add(FilterSyntax.item(
                        BuiltInRegistries.ITEM.getKey(stack.getItem()).toString()));
            }
        }
    }
}
