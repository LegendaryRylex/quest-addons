package dev.rylex.questaddons.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.ftb.mods.ftblibrary.ui.GuiHelper;
import dev.ftb.mods.ftblibrary.ui.Panel;
import dev.ftb.mods.ftblibrary.ui.Theme;
import dev.ftb.mods.ftblibrary.ui.input.MouseButton;
import dev.ftb.mods.ftbquests.client.ClientQuestFile;
import dev.ftb.mods.ftbquests.client.gui.quests.QuestPanel;
import dev.ftb.mods.ftbquests.client.gui.quests.QuestScreen;
import dev.rylex.questaddons.client.BoxSelectState;
import dev.rylex.questaddons.client.QuestAddonsKeys;
import dev.rylex.questaddons.client.QuestWindows;
import dev.rylex.questaddons.client.SplitView;
import dev.rylex.questaddons.client.SplitViewPane;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = QuestPanel.class, remap = false)
public abstract class QuestPanelMixin {
    @Unique
    private static final int STATUS_GAP = 25;

    @Unique
    private static final int STATUS_MARGIN = 6;

    @Shadow
    @Final
    private QuestScreen questScreen;

    @Shadow
    double centerQuestX;

    @Shadow
    double centerQuestY;

    @Unique
    private int questaddons$statusWidth = Integer.MAX_VALUE / 4;

    @ModifyArg(
            method = "alignWidgets",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Ldev/ftb/mods/ftbquests/client/gui/quests/QuestPanel;setPosAndSize(IIII)Ldev/ftb/mods/ftblibrary/ui/Widget;"),
            index = 2)
    private int questaddons$fitSplitSidebar(int width) {
        return SplitView.questPanelWidth(questScreen, width);
    }

    @Inject(method = "mousePressed", at = @At("RETURN"))
    private void questaddons$beginBoxSelect(MouseButton button, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() || !button.isLeft() || !QuestAddonsKeys.isBoxSelectHeld()) {
            return;
        }
        QuestScreenAccessor accessor = (QuestScreenAccessor) questScreen;
        if (accessor.questaddons$grabbed() != button || accessor.questaddons$movingObjects()) {
            return;
        }
        ClientQuestFile file = ClientQuestFile.INSTANCE;
        if (file != null && file.canEdit()) {
            BoxSelectState.begin(questScreen);
        }
    }

    @Inject(method = "mouseReleased", at = @At("RETURN"))
    private void questaddons$endBoxSelect(MouseButton button, CallbackInfo ci) {
        if (!BoxSelectState.isActive(questScreen) || !button.isLeft()) {
            return;
        }
        BoxSelectState.end();

        Panel self = (Panel) (Object) this;
        ((QuestScreenAccessor) questScreen)
                .questaddons$selectAllQuestsInBox(
                        self.getMouseX(), self.getMouseY(), self.getScrollX(), self.getScrollY());
    }

    @Inject(
            method = "drawStatusBar",
            at =
                    @At(
                            value = "INVOKE",
                            target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V",
                            shift = At.Shift.AFTER))
    private void questaddons$placeStatusBarOnPane(GuiGraphics graphics, Theme theme, PoseStack pose, CallbackInfo ci) {
        if (questScreen instanceof SplitViewPane) {
            pose.translate(questScreen.getX(), questScreen.getY(), 0);
        }
    }

    @ModifyArg(
            method = "drawStatusBar",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Ldev/ftb/mods/ftblibrary/icon/Color4I;draw(Lnet/minecraft/client/gui/GuiGraphics;IIII)V",
                            ordinal = 0),
            index = 3)
    private int questaddons$measureStatusBar(int barWidth) {
        questaddons$statusWidth = barWidth;
        return barWidth;
    }

    @WrapOperation(
            method = "drawStatusBar",
            at = {
                @At(
                        value = "INVOKE",
                        target =
                                "Ldev/ftb/mods/ftblibrary/ui/Theme;drawString(Lnet/minecraft/client/gui/GuiGraphics;Ljava/lang/Object;III)I",
                        ordinal = 0),
                @At(
                        value = "INVOKE",
                        target =
                                "Ldev/ftb/mods/ftblibrary/ui/Theme;drawString(Lnet/minecraft/client/gui/GuiGraphics;Ljava/lang/Object;III)I",
                        ordinal = 1),
                @At(
                        value = "INVOKE",
                        target =
                                "Ldev/ftb/mods/ftblibrary/ui/Theme;drawString(Lnet/minecraft/client/gui/GuiGraphics;Ljava/lang/Object;III)I",
                        ordinal = 2)
            })
    private int questaddons$dropCrowdedStatusLabel(
            Theme theme, GuiGraphics graphics, Object text, int x, int y, int flags, Operation<Integer> original) {
        String center = String.format("Center: [%.2f, %.2f]", centerQuestX, centerQuestY);
        int limit = questaddons$statusWidth * 2 - theme.getStringWidth(center) - STATUS_MARGIN - STATUS_GAP;
        if (x + theme.getStringWidth(String.valueOf(text)) > limit) {
            return x - STATUS_GAP;
        }
        return original.call(theme, graphics, text, x, y, flags);
    }

    @Inject(method = "drawOffsetBackground", at = @At("HEAD"))
    private void questaddons$clipToSplitHalf(
            GuiGraphics graphics, Theme theme, int x, int y, int w, int h, CallbackInfo ci) {
        if (SplitView.isSplitHalf(questScreen)) {
            int left = questScreen.getX();
            int top = questScreen.getY();
            GuiHelper.pushScissor(
                    Minecraft.getInstance().getWindow(), left, top, questScreen.width, questScreen.height);
        }
    }

    @Inject(method = "drawOffsetBackground", at = @At("RETURN"))
    private void questaddons$endSplitHalfClip(
            GuiGraphics graphics, Theme theme, int x, int y, int w, int h, CallbackInfo ci) {
        if (SplitView.isSplitHalf(questScreen)) {
            GuiHelper.popScissor(Minecraft.getInstance().getWindow());
        }
    }

    @ModifyExpressionValue(
            method = "draw",
            at =
                    @At(
                            value = "FIELD",
                            target = "Ldev/ftb/mods/ftbquests/client/gui/quests/QuestScreen;width:I",
                            opcode = Opcodes.GETFIELD))
    private int questaddons$centreOnOwningScreenX(int original) {
        return original + 2 * questScreen.getX();
    }

    @ModifyExpressionValue(
            method = "draw",
            at =
                    @At(
                            value = "FIELD",
                            target = "Ldev/ftb/mods/ftbquests/client/gui/quests/QuestScreen;height:I",
                            opcode = Opcodes.GETFIELD))
    private int questaddons$centreOnOwningScreenY(int original) {
        return original + 2 * questScreen.getY();
    }

    @ModifyVariable(method = "draw", at = @At("STORE"), name = "minSize")
    private double questaddons$snapToGridScale(double original) {
        return 1D;
    }

    @Inject(method = "checkMouseOver", at = @At("HEAD"), cancellable = true)
    private void questaddons$coveredByFloatingWindow(int mouseX, int mouseY, CallbackInfoReturnable<Boolean> cir) {
        if (QuestWindows.isOverFloating(questScreen, mouseX, mouseY)) {
            cir.setReturnValue(false);
        }
    }
}
