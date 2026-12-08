package dev.rylex.questaddons.mixin;

import dev.ftb.mods.ftblibrary.icon.Color4I;
import dev.ftb.mods.ftblibrary.math.Bits;
import dev.ftb.mods.ftblibrary.ui.Panel;
import dev.ftb.mods.ftblibrary.ui.TextField;
import dev.ftb.mods.ftblibrary.ui.Theme;
import dev.ftb.mods.ftblibrary.ui.WidgetType;
import dev.ftb.mods.ftbquests.client.gui.quests.QuestDescriptionTextField;
import dev.rylex.questaddons.client.AnimatedImage;
import dev.rylex.questaddons.client.BucketRecipes;
import dev.rylex.questaddons.client.InlineImages;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = QuestDescriptionTextField.class, remap = false)
public abstract class QuestDescriptionFieldMixin extends TextField {
    @Unique
    private @Nullable Component questaddons$text;

    @Unique
    private InlineImages.@Nullable Layout questaddons$inline;

    @Unique
    private final List<AnimatedImage> questaddons$animated = new ArrayList<>();

    private QuestDescriptionFieldMixin(Panel panel) {
        super(panel);
    }

    @Override
    public TextField setText(Component text) {
        questaddons$text = InlineImages.hasImages(text) ? text : null;
        questaddons$inline = null;
        questaddons$releaseAnimated();
        TextField result = super.setText(text);
        questaddons$layOut();
        return result;
    }

    @Override
    public TextField reflow() {
        TextField result = super.reflow();
        questaddons$layOut();
        return result;
    }

    @Override
    public TextField resize(Theme theme) {
        TextField result = super.resize(theme);
        if (questaddons$inline != null) {
            setHeight(questaddons$inline.height());
        }
        return result;
    }

    @Unique
    private void questaddons$layOut() {
        if (questaddons$text == null) {
            return;
        }
        questaddons$inline =
                InlineImages.layout(questaddons$text, getGui().getTheme().getFont(), maxWidth, textSpacing);
        setHeight(questaddons$inline.height());
    }

    @Override
    public Optional<Style> getComponentStyleAt(Theme theme, int mouseX, int mouseY) {
        if (questaddons$inline != null) {
            return questaddons$inline.styleAt(mouseX - getX(), mouseY - getY());
        }
        return super.getComponentStyleAt(theme, mouseX, mouseY);
    }

    @Inject(
            method = "draw",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Ldev/ftb/mods/ftblibrary/ui/TextField;draw(Lnet/minecraft/client/gui/GuiGraphics;Ldev/ftb/mods/ftblibrary/ui/Theme;IIII)V"),
            cancellable = true)
    private void questaddons$drawInline(
            GuiGraphics graphics, Theme theme, int x, int y, int w, int h, CallbackInfo ci) {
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
    private void questaddons$runImageClick(Style style, CallbackInfoReturnable<Boolean> cir) {
        if (InlineImages.click(style) || BucketRecipes.click(style)) {
            cir.setReturnValue(true);
        }
    }
}
