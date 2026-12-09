package dev.rylex.questaddons.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.ftb.mods.ftblibrary.client.gui.WidgetType;
import dev.ftb.mods.ftblibrary.client.gui.theme.Theme;
import dev.ftb.mods.ftblibrary.client.gui.widget.Panel;
import dev.ftb.mods.ftblibrary.client.gui.widget.TextField;
import dev.ftb.mods.ftblibrary.icon.Color4I;
import dev.ftb.mods.ftblibrary.math.Bits;
import dev.rylex.questaddons.client.AnimatedImage;
import dev.rylex.questaddons.client.InlineImages;
import dev.rylex.questaddons.client.InlineTextField;
import dev.rylex.questaddons.client.ItemLinkTooltip;
import dev.rylex.questaddons.client.ItemRecipeClick;
import dev.rylex.questaddons.client.RecipeLinkClick;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "dev.ftb.mods.ftbquests.client.gui.quests.ViewQuestPanel$QuestDescriptionField", remap = false)
public abstract class QuestDescriptionFieldMixin extends TextField implements InlineTextField {
    @Unique
    private InlineImages.@Nullable Layout questaddons$inline;

    @Unique
    private final List<AnimatedImage> questaddons$animated = new ArrayList<>();

    private QuestDescriptionFieldMixin(Panel panel) {
        super(panel);
    }

    @Override
    public void questaddons$setInline(InlineImages.@Nullable Layout layout) {
        questaddons$inline = layout;
        questaddons$releaseAnimated();
        if (layout != null) {
            setHeight(layout.height());
        }
    }

    @Override
    public TextField setText(Component text) {
        questaddons$inline = null;
        questaddons$releaseAnimated();
        return super.setText(text);
    }

    @Override
    public TextField resize(Theme theme) {
        TextField result = super.resize(theme);
        if (questaddons$inline != null) {
            setHeight(questaddons$inline.height());
        }
        return result;
    }

    @Override
    public Optional<Style> getClickableStyleAt(Theme theme, int mouseX, int mouseY) {
        if (questaddons$inline != null) {
            return questaddons$inline.styleAt(mouseX - getX(), mouseY - getY());
        }
        return super.getClickableStyleAt(theme, mouseX, mouseY);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    @Inject(
            method = "draw",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Ldev/ftb/mods/ftblibrary/client/gui/widget/TextField;draw(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Ldev/ftb/mods/ftblibrary/client/gui/theme/Theme;IIII)V"),
            cancellable = true)
    private void questaddons$drawInline(
            GuiGraphicsExtractor graphics, Theme theme, int x, int y, int w, int h, CallbackInfo ci) {
        InlineImages.Layout layout = questaddons$inline;
        if (layout == null) {
            return;
        }
        ci.cancel();
        drawBackground(graphics, theme, x, y, w, h);
        Color4I color = textColor.isEmpty()
                ? theme.getContentColor(WidgetType.mouseOver(Bits.getFlag(textFlags, Theme.MOUSE_OVER)))
                : textColor;
        int flags = textFlags & ~(Theme.CENTERED | Theme.CENTERED_V);
        for (InlineImages.Line line : layout.lines()) {
            int textY = y + line.y() + line.textY();
            for (InlineImages.Run run : line.runs()) {
                theme.drawString(graphics, run.text(), x + run.x(), textY, color, flags);
            }
        }
        List<InlineImages.Placed> images = layout.images();
        while (questaddons$animated.size() < images.size()) {
            questaddons$animated.add(new AnimatedImage());
        }
        for (int i = 0; i < images.size(); i++) {
            InlineImages.Placed image = images.get(i);
            questaddons$animated
                    .get(i)
                    .draw(
                            getParent(),
                            graphics,
                            image.icon(),
                            x + image.x(),
                            y + image.y(),
                            image.width(),
                            image.height());
        }
    }

    @Unique
    private void questaddons$releaseAnimated() {
        questaddons$animated.forEach(AnimatedImage::release);
        questaddons$animated.clear();
    }

    @Inject(method = "handleCustomClickEvent", at = @At("HEAD"), cancellable = true)
    private void questaddons$runVanillaClicks(Style style, CallbackInfoReturnable<Boolean> cir) {
        if (ItemRecipeClick.show(style) || questaddons$run(style.getClickEvent())) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "handleCustomClickEvent", at = @At("HEAD"), cancellable = true)
    private void questaddons$runImageClick(Style style, CallbackInfoReturnable<Boolean> cir) {
        if (InlineImages.click(style)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "handleCustomClickEvent", at = @At("HEAD"), cancellable = true)
    private void questaddons$openRecipeLink(Style style, CallbackInfoReturnable<Boolean> cir) {
        if (RecipeLinkClick.open(style)) {
            cir.setReturnValue(true);
        }
    }

    @ModifyExpressionValue(
            method = "addMouseOverText",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Ldev/ftb/mods/ftbquests/client/gui/quests/ViewQuestPanel$QuestDescriptionField;getClickableStyleAt(Ldev/ftb/mods/ftblibrary/client/gui/theme/Theme;II)Ljava/util/Optional;"))
    private Optional<Style> questaddons$markItemTooltip(Optional<Style> style) {
        ItemLinkTooltip.hover(style);
        return style;
    }

    @Unique
    private static boolean questaddons$run(ClickEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (event instanceof ClickEvent.RunCommand(String command) && player != null) {
            player.connection.sendUnattendedCommand(Commands.trimOptionalPrefix(command), minecraft.screen);
            return true;
        }
        if (event instanceof ClickEvent.CopyToClipboard(String value)) {
            minecraft.keyboardHandler.setClipboard(value);
            return true;
        }
        return false;
    }
}
