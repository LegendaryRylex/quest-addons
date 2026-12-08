package dev.rylex.questaddons.client;

import dev.ftb.mods.ftbquests.client.ClientQuestFile;
import dev.ftb.mods.ftbquests.quest.Quest;
import dev.ftb.mods.ftbquests.quest.TeamData;
import dev.ftb.mods.ftbquests.quest.task.ItemTask;
import dev.ftb.mods.ftbquests.quest.task.Task;
import dev.rylex.questaddons.QuestAddons;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ContainerScreenEvent;

@EventBusSubscriber(modid = QuestAddons.MOD_ID, value = Dist.CLIENT)
public final class PinnedItemHighlight {
    private static final int SLOT_HIGHLIGHT = 0x8060C0FF;
    private static final int REFRESH_TICKS = 20;

    private static final BitSet SLOTS = new BitSet();
    private static final List<ItemTask> WANTED = new ArrayList<>();
    private static int refreshIn;

    private PinnedItemHighlight() {}

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        SLOTS.clear();
        Minecraft minecraft = Minecraft.getInstance();
        if (!(minecraft.screen instanceof AbstractContainerScreen<?> screen)
                || !ClientQuestFile.exists()
                || minecraft.player == null) {
            WANTED.clear();
            refreshIn = 0;
            return;
        }

        if (--refreshIn <= 0) {
            refreshIn = REFRESH_TICKS;
            collectWanted(ClientQuestFile.INSTANCE, minecraft.player);
        }
        if (WANTED.isEmpty()) {
            return;
        }

        List<Slot> slots = screen.getMenu().slots;
        for (int i = 0; i < slots.size(); i++) {
            ItemStack stack = slots.get(i).getItem();
            if (!stack.isEmpty() && isWanted(stack)) {
                SLOTS.set(i);
            }
        }
    }

    @SubscribeEvent
    public static void onForeground(ContainerScreenEvent.Render.Foreground event) {
        AbstractContainerScreen<?> screen = event.getContainerScreen();
        GuiGraphics graphics = event.getGuiGraphics();
        List<Slot> slots = screen.getMenu().slots;
        for (int i = SLOTS.nextSetBit(0); i >= 0 && i < slots.size(); i = SLOTS.nextSetBit(i + 1)) {
            Slot slot = slots.get(i);
            if (slot.isActive()) {
                graphics.fill(RenderType.guiOverlay(), slot.x, slot.y, slot.x + 16, slot.y + 16, SLOT_HIGHLIGHT);
            }
        }
    }

    private static void collectWanted(ClientQuestFile file, LocalPlayer player) {
        WANTED.clear();
        TeamData data = file.selfTeamData;
        if (data == null) {
            return;
        }

        LongSet pinned = data.getPinnedQuestIds(player);
        if (pinned.contains(TeamData.AUTO_PIN_ID)) {
            file.forAllQuests(quest -> {
                if (data.canStartTasks(quest)) {
                    addTasks(quest, data);
                }
            });
        } else {
            for (long id : pinned) {
                if (file.getQuest(id) instanceof Quest quest) {
                    addTasks(quest, data);
                }
            }
        }
    }

    private static void addTasks(Quest quest, TeamData data) {
        if (data.isCompleted(quest)) {
            return;
        }
        for (Task task : quest.getTasksAsList()) {
            if (task instanceof ItemTask item && !data.isCompleted(item)) {
                WANTED.add(item);
            }
        }
    }

    private static boolean isWanted(ItemStack stack) {
        for (ItemTask task : WANTED) {
            if (task.test(stack)) {
                return true;
            }
        }
        return false;
    }
}
