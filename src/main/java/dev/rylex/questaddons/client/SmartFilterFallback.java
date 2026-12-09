package dev.rylex.questaddons.client;

import dev.rylex.questaddons.compat.ftbfiltersystem.FilterSystemCompat;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

public final class SmartFilterFallback {
    private static final int HOTBAR_MENU_OFFSET = 36;

    private SmartFilterFallback() {}

    public static Optional<Component> give(ItemStack filter) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.gameMode == null || minecraft.getConnection() == null) {
            return Optional.empty();
        }
        if (!ServerSupport.serverHas(FilterSystemCompat.SERVER_CHANNEL)) {
            return Optional.of(Component.translatable("questaddons.smart_filter.server_needs_mod"));
        }

        Inventory inventory = player.getInventory();
        int slot = inventory.getFreeSlot();
        if (player.isCreative() && slot >= 0) {
            inventory.setItem(slot, filter.copy());
            minecraft.gameMode.handleCreativeModeItemAdd(
                    filter.copy(), Inventory.isHotbarSlot(slot) ? HOTBAR_MENU_OFFSET + slot : slot);
            return Optional.empty();
        }

        String filterText = FilterSystemCompat.filterOf(filter).orElse("");
        if (player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)) {
            minecraft
                    .getConnection()
                    .sendCommand("give @s " + FilterSystemCompat.ITEM_ID + "[" + FilterSystemCompat.FILTER_COMPONENT_ID
                            + "=" + StringTag.quoteAndEscape(filterText) + "]");
            return Optional.empty();
        }

        minecraft.keyboardHandler.setClipboard(filterText);
        return Optional.of(Component.translatable("questaddons.smart_filter.copied"));
    }
}
