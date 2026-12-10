package dev.rylex.questaddons.mixin;

import dev.ftb.mods.ftbquests.util.TextUtils;
import dev.rylex.questaddons.client.DescriptionDivider;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = TextUtils.class, remap = false)
public abstract class TextUtilsDividerMixin {
    @Inject(method = "parseRawText", at = @At("HEAD"), cancellable = true)
    private static void questaddons$parseDivider(
            String str, HolderLookup.Provider provider, CallbackInfoReturnable<Component> cir) {
        DescriptionDivider.parse(str).ifPresent(divider -> cir.setReturnValue(Component.literal(str)));
    }
}
