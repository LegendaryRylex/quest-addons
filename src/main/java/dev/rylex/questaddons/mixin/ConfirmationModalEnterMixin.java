package dev.rylex.questaddons.mixin;

import dev.ftb.mods.ftblibrary.ui.ModalPanel;
import dev.ftb.mods.ftblibrary.ui.input.Key;
import dev.rylex.questaddons.client.ConfirmationAccept;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(targets = "dev.ftb.mods.ftblibrary.ui.misc.ConfirmationModal", remap = false)
public abstract class ConfirmationModalEnterMixin extends ModalPanel implements ConfirmationAccept {
    protected ConfirmationModalEnterMixin() {
        super(null);
    }

    @Shadow
    private void clicked(boolean accepted) {}

    @Override
    public void questaddons$accept() {
        clicked(true);
    }

    @Override
    public boolean keyPressed(Key key) {
        if (key.enter()) {
            clicked(true);
            return true;
        }
        return super.keyPressed(key);
    }
}
