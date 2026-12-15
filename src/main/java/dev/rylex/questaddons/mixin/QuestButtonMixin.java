package dev.rylex.questaddons.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.ftb.mods.ftblibrary.client.gui.input.MouseButton;
import dev.ftb.mods.ftblibrary.client.gui.theme.Theme;
import dev.ftb.mods.ftblibrary.client.gui.widget.ContextMenuItem;
import dev.ftb.mods.ftblibrary.client.gui.widget.Widget;
import dev.ftb.mods.ftbquests.client.ClientQuestFile;
import dev.ftb.mods.ftbquests.client.gui.ContextMenuBuilder;
import dev.ftb.mods.ftbquests.client.gui.quests.QuestButton;
import dev.ftb.mods.ftbquests.client.gui.quests.QuestScreen;
import dev.ftb.mods.ftbquests.quest.Movable;
import dev.ftb.mods.ftbquests.quest.Quest;
import dev.ftb.mods.ftbquests.quest.QuestObject;
import dev.rylex.questaddons.client.ChangeShapeForAll;
import dev.rylex.questaddons.client.ClearRewardTypeFromAll;
import dev.rylex.questaddons.client.ClickGestureGuard;
import dev.rylex.questaddons.client.DependencyHighlight;
import dev.rylex.questaddons.client.QuestAddonsKeys;
import dev.rylex.questaddons.client.QuickEditProperties;
import dev.rylex.questaddons.client.ResizeForAll;
import dev.rylex.questaddons.client.SelectionTargets;
import dev.rylex.questaddons.client.SmartFilterFromQuest;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = QuestButton.class, remap = false)
public abstract class QuestButtonMixin {
    @Shadow
    @Final
    protected QuestScreen questScreen;

    @Shadow
    @Final
    Quest quest;

    @Shadow
    public abstract Movable moveAndDeleteFocus();

    @Inject(method = "onClicked", at = @At("HEAD"), cancellable = true)
    private void questaddons$grabSelection(MouseButton button, CallbackInfo ci) {
        if (!button.isLeft() || !QuestAddonsKeys.isMoveSelectionHeld()) {
            return;
        }

        ClientQuestFile file = ClientQuestFile.getInstance();
        if (file == null || !file.canEdit()) {
            return;
        }

        Movable focus = moveAndDeleteFocus();
        QuestScreenAccessor accessor = (QuestScreenAccessor) questScreen;
        if (!accessor.questaddons$selectedObjects().contains(focus)) {
            questScreen.toggleSelected(focus);
        }

        ((Widget) (Object) this).playClickSound();
        ClickGestureGuard.arm(QuestAddonsKeys.MOVE_SELECTION);
        accessor.questaddons$setMovingObjects(true);
        ci.cancel();
    }

    @ModifyArg(
            method = "onClicked",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Ldev/ftb/mods/ftblibrary/client/gui/widget/BaseScreen;openContextMenu(Ljava/util/List;)Ldev/ftb/mods/ftblibrary/client/gui/widget/ContextMenu;"))
    private List<ContextMenuItem> questaddons$addChangeShapeForAll(List<ContextMenuItem> menu) {
        QuestObject clicked = (QuestObject) moveAndDeleteFocus();
        List<QuestObject> targets =
                SelectionTargets.drawn(((QuestScreenAccessor) questScreen).questaddons$selectedObjects());
        QuickEditProperties.insertInto(menu, clicked, targets, questScreen);
        ChangeShapeForAll.insertInto(menu, clicked, targets);
        ClearRewardTypeFromAll.insertInto(menu, List.copyOf(questScreen.getSelectedQuests()));
        ResizeForAll.replaceIn(menu, clicked, targets, questScreen);
        SmartFilterFromQuest.insertInto(menu, quest);
        return menu;
    }

    @ModifyExpressionValue(
            method = "onClicked",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Ldev/ftb/mods/ftbquests/client/gui/ContextMenuBuilder;withDeletionFocus(Ldev/ftb/mods/ftbquests/quest/Movable;)Ldev/ftb/mods/ftbquests/client/gui/ContextMenuBuilder;"))
    private ContextMenuBuilder questaddons$addGiveSmartFilter(ContextMenuBuilder builder) {
        List<ContextMenuItem> items = new ArrayList<>();
        SmartFilterFromQuest.insertInto(items, quest);
        return builder.insertAtBottom(items);
    }

    @Inject(method = "draw", at = @At("TAIL"))
    private void questaddons$outlineDependency(
            GuiGraphicsExtractor graphics, Theme theme, int x, int y, int w, int h, CallbackInfo ci) {
        if (DependencyHighlight.isQuest(questScreen, quest)) {
            DependencyHighlight.outlineQuest(graphics, quest, x, y, w, h);
        }
    }
}
