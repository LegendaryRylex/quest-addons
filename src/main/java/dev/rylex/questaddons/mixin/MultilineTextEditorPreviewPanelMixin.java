package dev.rylex.questaddons.mixin;

import dev.ftb.mods.ftblibrary.ui.Panel;
import dev.ftb.mods.ftblibrary.ui.Theme;
import dev.ftb.mods.ftbquests.quest.QuestObjectBase;
import dev.ftb.mods.ftbquests.quest.theme.QuestTheme;
import dev.ftb.mods.ftbquests.quest.theme.property.ThemeProperties;
import dev.rylex.questaddons.client.DescriptionEditor;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "dev.ftb.mods.ftbquests.client.gui.MultilineTextEditorScreen$PreviewPanel", remap = false)
public abstract class MultilineTextEditorPreviewPanelMixin extends Panel {
    private MultilineTextEditorPreviewPanelMixin(Panel panel) {
        super(panel);
    }

    @Override
    public void draw(GuiGraphics graphics, Theme theme, int x, int y, int w, int h) {
        QuestObjectBase previous =
                QuestTheme.setFallbackQuestObject(((DescriptionEditor) getGui()).questaddons$previewQuest());
        try {
            super.draw(graphics, theme, x, y, w, h);
        } finally {
            QuestTheme.setFallbackQuestObject(previous);
        }
    }

    @Inject(method = "drawBackground", at = @At("HEAD"), cancellable = true)
    private void questaddons$drawQuestViewBackground(
            GuiGraphics graphics, Theme theme, int x, int y, int w, int h, CallbackInfo ci) {
        ThemeProperties.QUEST_VIEW_BACKGROUND.get().draw(graphics, x - 2, y - 2, w + 4, h + 4);
        ci.cancel();
    }
}
