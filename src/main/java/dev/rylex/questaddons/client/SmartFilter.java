package dev.rylex.questaddons.client;

import dev.ftb.mods.ftblibrary.icon.ItemIcon;
import dev.ftb.mods.ftbquests.client.ClientQuestFile;
import dev.ftb.mods.ftbquests.client.gui.CustomToast;
import dev.ftb.mods.ftbquests.client.gui.quests.QuestScreen;
import dev.rylex.questaddons.compat.ftbfiltersystem.FilterSystemCompat;
import dev.rylex.questaddons.net.GiveSmartFilter;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

public final class SmartFilter {
    private SmartFilter() {}

    public static Optional<Component> unavailableReason() {
        if (!FilterSystemCompat.isLoaded()) {
            return Optional.of(Component.translatable("questaddons.gui.needs", "FTB Filter System"));
        }
        if (!canGive()) {
            return Optional.of(Component.translatable("questaddons.smart_filter.needs_editor"));
        }
        return Optional.empty();
    }

    public static boolean give(Collection<String> terms) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.getConnection() == null) {
            return false;
        }

        if (!FilterSystemCompat.isLoaded()) {
            return failed("questaddons.smart_filter.mod_missing");
        }
        if (!canGive()) {
            return failed("questaddons.smart_filter.needs_editor");
        }
        if (terms.isEmpty()) {
            return failed("questaddons.smart_filter.no_items");
        }

        Optional<ItemStack> filter = FilterSystemCompat.orFilterOf(terms);
        if (filter.isEmpty() || !fits(terms)) {
            return failed("questaddons.smart_filter.empty");
        }

        if (ServerSupport.hasMod()) {
            ClientPacketDistributor.sendToServer(new GiveSmartFilter(List.copyOf(terms)));
        } else {
            Optional<Component> problem = SmartFilterFallback.give(filter.get());
            if (problem.isPresent()) {
                QuestScreen.displayError(problem.get());
                return true;
            }
        }

        minecraft
                .getToastManager()
                .addToast(new CustomToast(
                        Component.translatable("questaddons.smart_filter.given"),
                        ItemIcon.ofItemStack(filter.get()),
                        Component.translatable("questaddons.smart_filter.given_detail", terms.size())));
        return true;
    }

    public static boolean canGive() {
        ClientQuestFile file = ClientQuestFile.getInstance();
        return file != null && file.hasEditorPermission();
    }

    private static boolean fits(Collection<String> terms) {
        return terms.size() <= GiveSmartFilter.MAX_TERMS
                && terms.stream().allMatch(term -> term.length() <= GiveSmartFilter.MAX_TERM_LENGTH);
    }

    private static boolean failed(String messageKey) {
        QuestScreen.displayError(Component.translatable(messageKey));
        return true;
    }
}
