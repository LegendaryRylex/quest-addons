package dev.rylex.questaddons.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.ftb.mods.ftblibrary.client.gui.input.Key;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = Key.class, remap = false)
public abstract class KeyMixin {
    @Shadow
    @Final
    private KeyEvent event;

    @ModifyReturnValue(method = "is", at = @At("RETURN"))
    private boolean questaddons$numpadEnterCountsAsEnter(boolean original, int k) {
        return original || (k == GLFW.GLFW_KEY_ENTER && event.key() == GLFW.GLFW_KEY_KP_ENTER);
    }
}
