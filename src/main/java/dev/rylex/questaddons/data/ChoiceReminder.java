package dev.rylex.questaddons.data;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;

public final class ChoiceReminder {
    public static final String REOPEN_COMMAND = "/ftbquests choose_reward";

    private ChoiceReminder() {}

    public static Component message() {
        Component link = Component.translatable("questaddons.reward_choice.choose")
                .withStyle(style -> style.withColor(ChatFormatting.GREEN)
                        .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, REOPEN_COMMAND))
                        .withHoverEvent(
                                new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal(REOPEN_COMMAND))));
        return Component.translatable("questaddons.reward_choice.reminder", link);
    }
}
