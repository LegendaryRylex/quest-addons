package dev.rylex.questaddons.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ftb.mods.ftblibrary.client.gui.input.MouseButton;
import dev.ftb.mods.ftblibrary.client.gui.widget.Widget;
import dev.ftb.mods.ftblibrary.icon.Icon;
import dev.ftb.mods.ftblibrary.icon.WebPIcon;
import dev.ftb.mods.ftbquests.client.ClientQuestFile;
import dev.ftb.mods.ftbquests.client.gui.quests.ChapterImageButton;
import dev.ftb.mods.ftbquests.client.gui.quests.QuestScreen;
import dev.ftb.mods.ftbquests.quest.ChapterImage;
import dev.rylex.questaddons.client.AnimatedImage;
import dev.rylex.questaddons.client.ClickGestureGuard;
import dev.rylex.questaddons.client.MoveSelectionHold;
import dev.rylex.questaddons.client.QuestAddonsKeys;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ChapterImageButton.class, remap = false)
public abstract class ChapterImageButtonMixin {
    @Shadow
    @Final
    private QuestScreen questScreen;

    @Shadow
    @Final
    private ChapterImage chapterImage;

    @Unique
    private boolean questaddons$consumedClick;

    @Unique
    private final AnimatedImage questaddons$animated = new AnimatedImage();

    @SuppressWarnings({"unchecked", "rawtypes"})
    @WrapOperation(
            method = "draw",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Ldev/ftb/mods/ftblibrary/client/icon/IconHelper;renderIcon(Ldev/ftb/mods/ftblibrary/icon/Icon;Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIII)V"))
    private void questaddons$animateWebP(
            Icon icon, GuiGraphicsExtractor graphics, int x, int y, int width, int height, Operation<Void> original) {
        if (!(icon instanceof WebPIcon)) {
            original.call(icon, graphics, x, y, width, height);
            return;
        }
        questaddons$animated.draw(((Widget) (Object) this).getParent(), graphics, icon, x, y, width, height);
    }

    @Inject(method = "onClicked", at = @At("HEAD"), cancellable = true)
    private void questaddons$grabSelection(MouseButton button, CallbackInfo ci) {
        if (!button.isLeft() || !QuestAddonsKeys.isMoveSelectionHeld()) {
            return;
        }

        ClientQuestFile file = ClientQuestFile.getInstance();
        if (file == null || !file.canEdit()) {
            return;
        }

        if (chapterImage.isPositionLocked()) {
            QuestScreen.displayError(Component.translatable("questaddons.gui.image_locked"));
            return;
        }

        QuestScreenAccessor accessor = (QuestScreenAccessor) questScreen;
        if (!accessor.questaddons$selectedObjects().contains(chapterImage)) {
            questScreen.toggleSelected(chapterImage);
        }

        ((Widget) (Object) this).playClickSound();
        accessor.questaddons$setMovingObjects(true);
        MoveSelectionHold.begin(questScreen);
        ClickGestureGuard.arm(QuestAddonsKeys.MOVE_SELECTION);
        questaddons$consumedClick = true;
        ci.cancel();
    }

    @ModifyReturnValue(method = "mousePressed", at = @At("RETURN"))
    private boolean questaddons$consumeGestureClick(boolean original) {
        boolean consumed = questaddons$consumedClick;
        questaddons$consumedClick = false;
        return consumed || original;
    }
}
