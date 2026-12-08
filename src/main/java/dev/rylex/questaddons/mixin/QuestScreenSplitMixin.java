package dev.rylex.questaddons.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ftb.mods.ftblibrary.icon.Color4I;
import dev.ftb.mods.ftblibrary.ui.Theme;
import dev.ftb.mods.ftblibrary.ui.input.Key;
import dev.ftb.mods.ftbquests.client.gui.quests.QuestScreen;
import dev.ftb.mods.ftbquests.quest.QuestObject;
import dev.rylex.questaddons.client.SplitOrientation;
import dev.rylex.questaddons.client.SplitView;
import dev.rylex.questaddons.client.SplitViewPane;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = QuestScreen.class, remap = false)
public abstract class QuestScreenSplitMixin {
    @Unique
    private static final String COLOR_DRAW =
            "Ldev/ftb/mods/ftblibrary/icon/Color4I;draw(Lnet/minecraft/client/gui/GuiGraphics;IIII)V";

    @Inject(method = "onInit", at = @At("RETURN"))
    private void questaddons$shrinkRoot(CallbackInfoReturnable<Boolean> cir) {
        SplitView.applyRootBounds((QuestScreen) (Object) this);
    }

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void questaddons$routeKeyPressed(Key key, CallbackInfoReturnable<Boolean> cir) {
        if (SplitView.ownsKey((QuestScreen) (Object) this, key)) {
            cir.setReturnValue(SplitView.paneKeyPressed(key));
        }
    }

    @Inject(method = "keyPressed", at = @At("RETURN"), cancellable = true)
    private void questaddons$toggleSplitView(Key key, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) {
            return;
        }

        SplitOrientation requested = SplitView.requested(key);
        if (requested == null) {
            return;
        }

        SplitView.toggle((QuestScreen) (Object) this, requested);
        cir.setReturnValue(true);
    }

    @Inject(method = "keyReleased", at = @At("HEAD"), cancellable = true)
    private void questaddons$routeKeyReleased(Key key, CallbackInfo ci) {
        if (SplitView.keyReleased((QuestScreen) (Object) this, key)) {
            ci.cancel();
        }
    }

    @Inject(method = "refreshChapterPanel", at = @At("TAIL"))
    private void questaddons$mirrorChapterPanelRefresh(CallbackInfo ci) {
        SplitView.mirrorRefresh((QuestScreen) (Object) this, QuestScreen::refreshChapterPanel);
    }

    @Inject(method = "refreshQuestPanel", at = @At("TAIL"))
    private void questaddons$mirrorQuestPanelRefresh(CallbackInfo ci) {
        SplitView.mirrorRefresh((QuestScreen) (Object) this, QuestScreen::refreshQuestPanel);
    }

    @Inject(method = "refreshViewQuestPanel", at = @At("TAIL"))
    private void questaddons$mirrorViewQuestPanelRefresh(CallbackInfo ci) {
        SplitView.mirrorRefresh((QuestScreen) (Object) this, QuestScreen::refreshViewQuestPanel);
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void questaddons$tickPane(CallbackInfo ci) {
        SplitView.tick((QuestScreen) (Object) this);
    }

    @Inject(
            method = "drawBackground",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Ldev/ftb/mods/ftblibrary/ui/BaseScreen;drawBackground(Lnet/minecraft/client/gui/GuiGraphics;Ldev/ftb/mods/ftblibrary/ui/Theme;IIII)V",
                            shift = At.Shift.AFTER))
    private void questaddons$drawSidebarBackdrop(
            GuiGraphics graphics, Theme theme, int x, int y, int w, int h, CallbackInfo ci) {
        SplitView.drawSidebarBackdrop((QuestScreen) (Object) this, graphics, theme);
    }

    @WrapOperation(
            method = "drawBackground",
            at = {
                @At(value = "INVOKE", target = COLOR_DRAW, ordinal = 2),
                @At(value = "INVOKE", target = COLOR_DRAW, ordinal = 3)
            })
    private void questaddons$placeSidebarStrip(
            Color4I color, GuiGraphics graphics, int x, int y, int w, int h, Operation<Void> original) {
        QuestScreen self = (QuestScreen) (Object) this;
        if (SplitView.hasSidebar(self)) {
            original.call(color, graphics, x + SplitView.sidebarShift(self), y, w, SplitView.sidebarHeight(self, h));
        }
    }

    @WrapOperation(
            method = "drawForeground",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Ldev/ftb/mods/ftblibrary/ui/GuiHelper;drawHollowRect(Lnet/minecraft/client/gui/GuiGraphics;IIIILdev/ftb/mods/ftblibrary/icon/Color4I;Z)V"))
    private void questaddons$frameBesideSidebar(
            GuiGraphics graphics,
            int x,
            int y,
            int w,
            int h,
            Color4I color,
            boolean roundEdges,
            Operation<Void> original) {
        original.call(graphics, x, y, SplitView.frameWidth((QuestScreen) (Object) this, w), h, color, roundEdges);
    }

    @Inject(method = "drawForeground", at = @At("TAIL"))
    private void questaddons$drawSplitView(
            GuiGraphics graphics, Theme theme, int x, int y, int w, int h, CallbackInfo ci) {
        SplitView.draw((QuestScreen) (Object) this, graphics);
    }

    @Inject(
            method = "open",
            at = @At(value = "INVOKE", target = "Ldev/ftb/mods/ftbquests/client/gui/quests/QuestScreen;openGui()V"),
            cancellable = true)
    private void questaddons$keepPaneOutOfTheScreenStack(QuestObject object, boolean focus, CallbackInfo ci) {
        if ((Object) this instanceof SplitViewPane) {
            ci.cancel();
        }
    }

    @Inject(method = "onClosed", at = @At("HEAD"))
    private void questaddons$detachSplitView(CallbackInfo ci) {
        SplitView.detach((QuestScreen) (Object) this);
    }
}
