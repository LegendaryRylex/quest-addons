package dev.rylex.questaddons.mixin;

import dev.ftb.mods.ftblibrary.client.gui.input.Key;
import dev.ftb.mods.ftblibrary.client.gui.screens.ConfirmationModal;
import dev.ftb.mods.ftblibrary.client.gui.widget.ModalPanel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(value = ConfirmationModal.class, remap = false)
public abstract class ConfirmationModalEnterMixin extends ModalPanel {
    protected ConfirmationModalEnterMixin() {
        super(null);
    }

    @Shadow
    private void clicked(boolean accepted) {}

    @Override
    public boolean keyPressed(Key key) {
        if (key.enter()) {
            clicked(true);
            return true;
        }
        return super.keyPressed(key);
    }
}
