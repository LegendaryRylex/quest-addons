package dev.rylex.questaddons.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ftb.mods.ftblibrary.client.config.editable.EditableList;
import dev.ftb.mods.ftblibrary.client.config.editable.EditableString;
import dev.ftb.mods.ftblibrary.client.gui.input.Key;
import dev.ftb.mods.ftblibrary.client.gui.input.MouseButton;
import dev.ftb.mods.ftblibrary.client.gui.widget.BlankPanel;
import dev.ftb.mods.ftblibrary.client.gui.widget.Button;
import dev.ftb.mods.ftblibrary.client.gui.widget.ContextMenuItem;
import dev.ftb.mods.ftblibrary.client.gui.widget.SimpleButton;
import dev.ftb.mods.ftblibrary.client.gui.widget.TextField;
import dev.ftb.mods.ftblibrary.client.gui.widget.Widget;
import dev.ftb.mods.ftblibrary.client.util.ImageComponent;
import dev.ftb.mods.ftblibrary.icon.Color4I;
import dev.ftb.mods.ftblibrary.icon.Icon;
import dev.ftb.mods.ftblibrary.icon.Icons;
import dev.ftb.mods.ftblibrary.util.TooltipList;
import dev.ftb.mods.ftbquests.client.gui.quests.QuestScreen;
import dev.ftb.mods.ftbquests.client.gui.quests.ViewQuestPanel;
import dev.ftb.mods.ftbquests.quest.Quest;
import dev.ftb.mods.ftbquests.quest.theme.property.ThemeProperties;
import dev.rylex.questaddons.client.ClickGestureGuard;
import dev.rylex.questaddons.client.DependencyHighlight;
import dev.rylex.questaddons.client.DependencyPanels;
import dev.rylex.questaddons.client.DescriptionDivider;
import dev.rylex.questaddons.client.FloatingQuestPanel;
import dev.rylex.questaddons.client.InlineImages;
import dev.rylex.questaddons.client.InlineTextField;
import dev.rylex.questaddons.client.PreviewTargets;
import dev.rylex.questaddons.client.QuestWindows;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ViewQuestPanel.class, remap = false)
public abstract class ViewQuestPanelMixin {
    @Shadow
    private Quest quest;

    @Shadow
    private Button buttonOpenDependencies;

    @Shadow
    private BlankPanel panelContent;

    @Shadow
    private BlankPanel panelTasks;

    @Unique
    private DescriptionDivider questaddons$divider;

    @Inject(method = "getItemTaskItems", at = @At("HEAD"), cancellable = true)
    private void questaddons$noTasksBeforeLayout(CallbackInfoReturnable<List<ItemStack>> cir) {
        if (panelTasks == null) {
            cir.setReturnValue(List.of());
        }
    }

    @WrapOperation(
            method = "addDescriptionText",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Ldev/ftb/mods/ftbquests/client/gui/quests/ViewQuestPanel;findImageComponent(Lnet/minecraft/network/chat/Component;)Ldev/ftb/mods/ftblibrary/client/util/ImageComponent;"))
    private ImageComponent questaddons$onlyImageLines(
            ViewQuestPanel self, Component line, Operation<ImageComponent> original) {
        ImageComponent image = original.call(self, line);
        return image != null && InlineImages.isImageOnly(line) ? image : null;
    }

    @WrapOperation(
            method = "addDescriptionText",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Ldev/ftb/mods/ftblibrary/client/gui/widget/TextField;setText(Lnet/minecraft/network/chat/Component;)Ldev/ftb/mods/ftblibrary/client/gui/widget/TextField;"))
    private TextField questaddons$layOutInlineImages(TextField field, Component text, Operation<TextField> original) {
        questaddons$divider = DescriptionDivider.parse(text).orElse(null);
        TextField result = original.call(field, text);
        if (InlineImages.hasImages(text)) {
            ((InlineTextField) field)
                    .questaddons$setInline(InlineImages.layout(
                            text, field.getGui().getTheme().getFont(), field.maxWidth, field.textSpacing));
        }
        return result;
    }

    @WrapOperation(
            method = "addDescriptionText",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Ldev/ftb/mods/ftblibrary/client/gui/widget/BlankPanel;add(Ldev/ftb/mods/ftblibrary/client/gui/widget/Widget;)V"))
    private void questaddons$addDivider(BlankPanel panel, Widget widget, Operation<Void> original) {
        if (widget instanceof TextField && questaddons$divider != null) {
            DescriptionDivider divider = questaddons$divider;
            questaddons$divider = null;
            original.call(panel, divider.createWidget(panel));
            return;
        }
        original.call(panel, widget);
    }

    @ModifyVariable(method = "editDescription", at = @At("STORE"), ordinal = 0)
    private EditableList<String, EditableString> questaddons$trackDescription(
            EditableList<String, EditableString> config) {
        PreviewTargets.register(config, quest, ((Widget) (Object) this).width);
        return config;
    }

    @Inject(method = "keyReleased", at = @At("HEAD"), cancellable = true)
    private void questaddons$swallowGestureRelease(Key key, CallbackInfoReturnable<Boolean> cir) {
        if (!ClickGestureGuard.isArmed() || !key.is(ClickGestureGuard.armedKey())) {
            return;
        }

        ClickGestureGuard.disarm();
        cir.setReturnValue(true);
    }

    @Inject(method = "mousePressed", at = @At("HEAD"), cancellable = true)
    private void questaddons$grabTitleBar(MouseButton button, CallbackInfoReturnable<Boolean> cir) {
        ViewQuestPanel self = (ViewQuestPanel) (Object) this;
        if (quest == null || panelContent == null || !self.isMouseOver()) {
            return;
        }

        if (!button.isLeft()
                || self.getMouseY() >= panelContent.getY()
                || DependencyPanels.isOver(self, self.getMouseX(), self.getMouseY())) {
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
            questaddons$replaceDependenciesButton(self);
            questaddons$replaceDependantsButton(self);
        }
        DependencyPanels.attach(self);
    }

    @Inject(method = "checkMouseOver", at = @At("RETURN"), cancellable = true)
    private void questaddons$includeDependencyPanel(int mouseX, int mouseY, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValue() && quest != null) {
            ViewQuestPanel self = (ViewQuestPanel) (Object) this;
            if (DependencyPanels.isOver(self, mouseX, mouseY)) {
                cir.setReturnValue(true);
            }
        }
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void questaddons$tickDependencyPanel(CallbackInfo ci) {
        DependencyPanels.tick((ViewQuestPanel) (Object) this);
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

    private void questaddons$replaceDependantsButton(ViewQuestPanel self) {
        if (quest.getDependants().isEmpty()) {
            return;
        }

        List<Widget> widgets = self.getWidgets();
        for (int index = 0; index < widgets.size(); index++) {
            if (widgets.get(index) instanceof Button original
                    && original.getTitle().getContents() instanceof TranslatableContents contents
                    && contents.getKey().equals("ftbquests.gui.view_dependants")) {
                Icon<?> icon = Icon.getIcon("ftbquests:textures/gui/arrow_right.png")
                        .withTint((Color4I) ThemeProperties.QUEST_VIEW_TITLE.get(quest));
                SimpleButton replacement = questaddons$sideButton(
                        self, original.getTitle(), icon, DependencyPanels.Side.DEPENDANTS, "view_dependants");
                replacement.setPosAndSize(original.posX, original.posY, original.width, original.height);
                widgets.set(index, replacement);
                return;
            }
        }
    }

    private static SimpleButton questaddons$sideButton(
            ViewQuestPanel self, Component title, Icon<?> icon, DependencyPanels.Side side, String keyPrefix) {
        return new SimpleButton(self, title, icon, (button, mouse) -> {
            if (mouse.isRight()) {
                DependencyHighlight.toggle(self, side);
            } else {
                DependencyPanels.toggle(self, side);
            }
        }) {
            @Override
            public void addMouseOverText(TooltipList list) {
                super.addMouseOverText(list);
                String panel = DependencyPanels.isOpen(self, side) ? ".hide_panel" : ".show_panel";
                list.add(Component.translatable("questaddons.gui." + keyPrefix + panel)
                        .withStyle(ChatFormatting.GRAY));
                String hint = DependencyHighlight.isActive(self, side) ? ".unhighlight" : ".highlight";
                list.add(Component.translatable("questaddons.gui." + keyPrefix + hint)
                        .withStyle(ChatFormatting.GRAY));
            }
        };
    }

    private void questaddons$replaceDependenciesButton(ViewQuestPanel self) {
        Button original = buttonOpenDependencies;
        if (original == null || !quest.hasDependencies()) {
            return;
        }

        List<Widget> widgets = self.getWidgets();
        int index = widgets.indexOf(original);
        if (index < 0) {
            return;
        }

        Quest viewed = quest;
        Icon<?> icon = Icon.getIcon("ftbquests:textures/gui/arrow_left.png")
                .withTint((Color4I) ThemeProperties.QUEST_VIEW_TITLE.get(viewed));
        SimpleButton replacement = questaddons$sideButton(
                self, original.getTitle(), icon, DependencyPanels.Side.DEPENDENCIES, "view_dependencies");
        replacement.setPosAndSize(original.posX, original.posY, original.width, original.height);
        widgets.set(index, replacement);
        buttonOpenDependencies = replacement;
    }
}
