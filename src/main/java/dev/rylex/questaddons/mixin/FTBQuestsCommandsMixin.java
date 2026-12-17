package dev.rylex.questaddons.mixin;

import dev.ftb.mods.ftbquests.command.FTBQuestsCommands;
import dev.ftb.mods.ftbquests.quest.ServerQuestFile;
import dev.rylex.questaddons.net.RecipeFocusSync;
import net.minecraft.commands.CommandSourceStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = FTBQuestsCommands.class, remap = false)
public abstract class FTBQuestsCommandsMixin {
    @Inject(
            method = "doReload",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Ldev/ftb/mods/ftblibrary/util/NetworkHelper;sendToAll(Lnet/minecraft/server/MinecraftServer;Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload;)V",
                            shift = At.Shift.AFTER))
    private static void questaddons$syncRecipeFocus(
            CommandSourceStack source, boolean quests, boolean progression, CallbackInfoReturnable<Integer> cir) {
        RecipeFocusSync.send(
                ServerQuestFile.INSTANCE, source.getServer().getPlayerList().getPlayers());
    }
}
