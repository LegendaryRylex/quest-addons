package dev.rylex.questaddons.client.theme.ui;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3x2f;

public final class QuadRender {
    private QuadRender() {}

    public static void gradient(
            GuiGraphicsExtractor graphics, int x, int y, int w, int h, int tl, int tr, int bl, int br) {
        submit(graphics, RenderPipelines.GUI, TextureSetup.noTexture(), x, y, w, h, 0, 0, 0, 0, tl, tr, bl, br);
    }

    public static void scrolling(
            GuiGraphicsExtractor graphics,
            Identifier texture,
            int x,
            int y,
            int w,
            int h,
            float u0,
            float u1,
            int argb) {
        GpuTextureView view =
                Minecraft.getInstance().getTextureManager().getTexture(texture).getTextureView();
        TextureSetup setup =
                TextureSetup.singleTexture(view, RenderSystem.getSamplerCache().getRepeat(FilterMode.NEAREST));
        submit(graphics, RenderPipelines.GUI_TEXTURED, setup, x, y, w, h, u0, u1, 0, 1, argb, argb, argb, argb);
    }

    private static void submit(
            GuiGraphicsExtractor graphics,
            RenderPipeline pipeline,
            TextureSetup setup,
            int x,
            int y,
            int w,
            int h,
            float u0,
            float u1,
            float v0,
            float v1,
            int tl,
            int tr,
            int bl,
            int br) {
        Matrix3x2f pose = new Matrix3x2f(graphics.pose());
        ScreenRectangle bounds = new ScreenRectangle(x, y, w, h).transformMaxBounds(pose);
        graphics.submitGuiElementRenderState(new Quad(
                pipeline,
                setup,
                pose,
                x,
                y,
                w,
                h,
                u0,
                u1,
                v0,
                v1,
                tl,
                tr,
                bl,
                br,
                graphics.peekScissorStack(),
                bounds));
    }

    private record Quad(
            RenderPipeline pipeline,
            TextureSetup textureSetup,
            Matrix3x2f pose,
            int x,
            int y,
            int w,
            int h,
            float u0,
            float u1,
            float v0,
            float v1,
            int tl,
            int tr,
            int bl,
            int br,
            @Nullable ScreenRectangle scissorArea,
            ScreenRectangle bounds)
            implements GuiElementRenderState {
        @Override
        public void buildVertices(VertexConsumer consumer) {
            consumer.addVertexWith2DPose(pose, x, y).setUv(u0, v0).setColor(tl);
            consumer.addVertexWith2DPose(pose, x, y + h).setUv(u0, v1).setColor(bl);
            consumer.addVertexWith2DPose(pose, x + w, y + h).setUv(u1, v1).setColor(br);
            consumer.addVertexWith2DPose(pose, x + w, y).setUv(u1, v0).setColor(tr);
        }
    }
}
