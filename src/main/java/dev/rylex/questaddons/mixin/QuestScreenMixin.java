package dev.rylex.questaddons.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.ftb.mods.ftblibrary.icon.Color4I;
import dev.ftb.mods.ftblibrary.ui.BaseScreen;
import dev.ftb.mods.ftblibrary.ui.GuiHelper;
import dev.ftb.mods.ftblibrary.ui.Theme;
import dev.ftb.mods.ftblibrary.ui.Widget;
import dev.ftb.mods.ftblibrary.ui.input.Key;
import dev.ftb.mods.ftbquests.client.ClientQuestFile;
import dev.ftb.mods.ftbquests.client.gui.quests.QuestButton;
import dev.ftb.mods.ftbquests.client.gui.quests.QuestScreen;
import dev.ftb.mods.ftbquests.net.EditObjectMessage;
import dev.ftb.mods.ftbquests.quest.ChapterImage;
import dev.ftb.mods.ftbquests.quest.Movable;
import dev.ftb.mods.ftbquests.quest.Quest;
import dev.rylex.questaddons.client.BoxSelectState;
import dev.rylex.questaddons.client.EditModeHint;
import dev.rylex.questaddons.client.QuestAddonsKeys;
import dev.rylex.questaddons.client.QuestWindows;
import java.util.Optional;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = QuestScreen.class, remap = false)
public abstract class QuestScreenMixin {
    @Shadow
    abstract Optional<Movable> getHoveredObject();

    @ModifyReturnValue(method = "getHoveredObject", at = @At("RETURN"))
    private Optional<Movable> questaddons$questOverImage(Optional<Movable> original) {
        if (original.isEmpty() || !(original.get() instanceof ChapterImage)) {
            return original;
        }
        for (Widget widget : ((QuestScreen) (Object) this).questPanel.getWidgets()) {
            if (widget instanceof QuestButton button && widget.isMouseOver()) {
                return Optional.of(button.moveAndDeleteFocus());
            }
        }
        return original;
    }

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void questaddons$toggleHoveredQuestOptional(Key key, CallbackInfoReturnable<Boolean> cir) {
        if (!key.matches(QuestAddonsKeys.TOGGLE_OPTIONAL)
                || !(getHoveredObject().orElse(null) instanceof Quest quest)) {
            return;
        }

        ClientQuestFile file = ClientQuestFile.INSTANCE;
        if (file == null || !file.canEdit()) {
            EditModeHint.show(QuestAddonsKeys.TOGGLE_OPTIONAL);
            return;
        }

        ((QuestAccessor) (Object) quest).questaddons$setOptional(!quest.isOptional());
        ((Widget) (Object) this).playClickSound();
        EditObjectMessage.sendToServer(quest);
        cir.setReturnValue(true);
    }

    @ModifyExpressionValue(
            method = "drawBackground",
            at = @At(value = "INVOKE", target = "Ldev/ftb/mods/ftblibrary/ui/input/MouseButton;isLeft()Z"))
    private boolean questaddons$suppressPan(boolean original) {
        return original && !BoxSelectState.isActive((BaseScreen) (Object) this);
    }

    @Inject(method = "drawBackground", at = @At("TAIL"))
    private void questaddons$drawSelectionBox(
            GuiGraphics graphics, Theme theme, int x, int y, int w, int h, CallbackInfo ci) {
        QuestScreenAccessor accessor = (QuestScreenAccessor) this;
        BaseScreen self = (BaseScreen) (Object) this;
        if (accessor.questaddons$grabbed() == null) {
            if (BoxSelectState.isActive(self)) {
                BoxSelectState.end();
            }
            return;
        }
        if (!BoxSelectState.isActive(self)) {
            return;
        }

        int mouseX = self.getMouseX();
        int mouseY = self.getMouseY();
        int prevX = accessor.questaddons$prevMouseX();
        int prevY = accessor.questaddons$prevMouseY();

        int boxX = Math.min(prevX, mouseX);
        int boxY = Math.min(prevY, mouseY);
        int boxW = Math.abs(mouseX - prevX);
        int boxH = Math.abs(mouseY - prevY);

        GuiHelper.drawHollowRect(graphics, boxX, boxY, boxW, boxH, Color4I.DARK_GRAY, false);
        Color4I.DARK_GRAY.withAlpha(40).draw(graphics, boxX, boxY, boxW, boxH);
    }

    @Inject(method = "drawBackground", at = @At("HEAD"))
    private void questaddons$updateQuestWindows(
            GuiGraphics graphics, Theme theme, int x, int y, int w, int h, CallbackInfo ci) {
        QuestWindows.update((QuestScreen) (Object) this);
    }

    @Inject(method = "addWidgets", at = @At("TAIL"))
    private void questaddons$addFloatingWindows(CallbackInfo ci) {
        QuestWindows.addTo((QuestScreen) (Object) this);
    }

    @Inject(method = "onClosed", at = @At("HEAD"))
    private void questaddons$saveFloatingWindows(CallbackInfo ci) {
        QuestWindows.save((QuestScreen) (Object) this);
    }

    @Inject(
            method = {"refreshViewQuestPanel", "selectChapter"},
            at = @At("TAIL"))
    private void questaddons$refreshFloatingWindows(CallbackInfo ci) {
        QuestWindows.refresh((QuestScreen) (Object) this);
    }
}
