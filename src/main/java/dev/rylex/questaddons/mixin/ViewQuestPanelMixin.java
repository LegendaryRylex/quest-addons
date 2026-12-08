package dev.rylex.questaddons.mixin;

import dev.ftb.mods.ftblibrary.icon.Color4I;
import dev.ftb.mods.ftblibrary.icon.Icons;
import dev.ftb.mods.ftblibrary.ui.BlankPanel;
import dev.ftb.mods.ftblibrary.ui.Button;
import dev.ftb.mods.ftblibrary.ui.ContextMenuItem;
import dev.ftb.mods.ftblibrary.ui.ModalPanel;
import dev.ftb.mods.ftblibrary.ui.Panel;
import dev.ftb.mods.ftblibrary.ui.SimpleButton;
import dev.ftb.mods.ftblibrary.ui.Widget;
import dev.ftb.mods.ftblibrary.ui.input.Key;
import dev.ftb.mods.ftblibrary.ui.input.MouseButton;
import dev.ftb.mods.ftblibrary.util.TooltipList;
import dev.ftb.mods.ftbquests.client.gui.quests.DepSidePanel;
import dev.ftb.mods.ftbquests.client.gui.quests.QuestScreen;
import dev.ftb.mods.ftbquests.client.gui.quests.ViewQuestPanel;
import dev.ftb.mods.ftbquests.quest.Quest;
import dev.ftb.mods.ftbquests.quest.theme.property.ThemeProperties;
import dev.rylex.questaddons.client.ClickGestureGuard;
import dev.rylex.questaddons.client.DescriptionPreviewTheme;
import dev.rylex.questaddons.client.FloatingQuestPanel;
import dev.rylex.questaddons.client.QuestWindows;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ViewQuestPanel.class, remap = false)
public abstract class ViewQuestPanelMixin extends ModalPanel {
    @Shadow
    private Quest quest;

    @Shadow
    private BlankPanel panelContent;

    private ViewQuestPanelMixin(Panel panel) {
        super(panel);
    }

    @Inject(method = "keyReleased", at = @At("HEAD"), cancellable = true)
    private void questaddons$swallowGestureRelease(Key key, CallbackInfo ci) {
        if (!ClickGestureGuard.isArmed() || !key.is(ClickGestureGuard.armedKey())) {
            return;
        }

        ClickGestureGuard.disarm();
        ci.cancel();
    }

    @Inject(method = "editDescription", at = @At("HEAD"))
    private void questaddons$offerPreviewQuest(CallbackInfo ci) {
        DescriptionPreviewTheme.offer(quest);
    }

    @Override
    public boolean scrollPanel(double xDelta, double yDelta) {
        return false;
    }

    @Inject(method = "mousePressed", at = @At("HEAD"), cancellable = true)
    private void questaddons$grabTitleBar(MouseButton button, CallbackInfoReturnable<Boolean> cir) {
        ViewQuestPanel self = (ViewQuestPanel) (Object) this;
        if (quest == null || panelContent == null || !self.isMouseOver()) {
            return;
        }

        if (!button.isLeft() || self.getMouseY() >= panelContent.getY() || questaddons$overSidePanel(self)) {
            return;
        }

        for (Widget widget : self.getWidgets()) {
            if (widget instanceof Button && widget.isMouseOver()) {
                return;
            }
        }

        QuestWindows.beginDrag(self, self.getMouseX(), self.getMouseY());
        cir.setReturnValue(true);
    }

    @Inject(method = "addWidgets", at = @At("TAIL"))
    private void questaddons$afterWidgets(CallbackInfo ci) {
        ViewQuestPanel self = (ViewQuestPanel) (Object) this;
        if (quest != null && panelContent != null) {
            questaddons$addKeepButton(self);
        }
    }

    private static boolean questaddons$overSidePanel(ViewQuestPanel self) {
        for (Widget widget : self.getWidgets()) {
            if (widget instanceof DepSidePanel side && side.shouldDraw() && side.isMouseOver()) {
                return true;
            }
        }
        return false;
    }

    private static int questaddons$headerLeft(ViewQuestPanel self) {
        int left = self.width;
        for (Widget widget : self.getWidgets()) {
            if (widget instanceof Button
                    && widget.shouldDraw()
                    && widget.posY == 4
                    && widget.posX > self.width / 2
                    && widget.posX < left) {
                left = widget.posX;
            }
        }
        return left;
    }

    private static int questaddons$headerSize(ViewQuestPanel self) {
        for (Widget widget : self.getWidgets()) {
            if (widget instanceof Button && widget.shouldDraw() && widget.posY == 4 && widget.posX > self.width / 2) {
                return widget.width;
            }
        }
        return 0;
    }

    private void questaddons$addKeepButton(ViewQuestPanel self) {
        int size = questaddons$headerSize(self);
        if (size == 0 || ThemeProperties.FULL_SCREEN_QUEST.get(quest) == 1) {
            return;
        }

        boolean floating = self instanceof FloatingQuestPanel;
        String key = floating ? "questaddons.gui.release_window" : "questaddons.gui.keep_window";
        SimpleButton keep =
                new SimpleButton(
                        self, Component.translatable(key), floating ? Icons.LOCK : Icons.LOCK_OPEN, (button, mouse) -> {
                            if (mouse.isRight() && self.getGui() instanceof QuestScreen screen) {
                                self.getGui()
                                        .openContextMenu(List.of(new ContextMenuItem(
                                                Component.translatable("questaddons.gui.close_all_windows"),
                                                Color4I.empty(),
                                                menuButton -> QuestWindows.closeAll(screen))));
                                return;
                            }
                            if (!mouse.isLeft()) {
                                return;
                            }
                            if (self instanceof FloatingQuestPanel panel) {
                                QuestWindows.release(panel);
                            } else {
                                QuestWindows.keep(self);
                            }
                        }) {
                    @Override
                    public void addMouseOverText(TooltipList list) {
                        super.addMouseOverText(list);
                        list.add(Component.translatable(key + ".tooltip").withStyle(ChatFormatting.GRAY));
                        if (!floating) {
                            list.add(Component.translatable(key + ".tooltip.drag")
                                    .withStyle(ChatFormatting.GRAY));
                        }
                    }
                };
        keep.setPosAndSize(questaddons$headerLeft(self) - size - 2, 4, size, size);
        self.add(keep);
    }
}
