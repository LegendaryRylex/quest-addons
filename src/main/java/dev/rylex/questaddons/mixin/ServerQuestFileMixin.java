package dev.rylex.questaddons.mixin;

import dev.ftb.mods.ftbquests.quest.ServerQuestFile;
import dev.ftb.mods.ftbteams.api.event.PlayerLoggedInAfterTeamEvent;
import dev.rylex.questaddons.net.RecipeFocusSync;
import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ServerQuestFile.class, remap = false)
public abstract class ServerQuestFileMixin {
    @Inject(method = "playerLoggedIn", at = @At("TAIL"))
    private void questaddons$syncRecipeFocus(PlayerLoggedInAfterTeamEvent event, CallbackInfo ci) {
        RecipeFocusSync.send((ServerQuestFile) (Object) this, List.of(event.getPlayer()));
    }
}
