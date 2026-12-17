package dev.rylex.questaddons.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.ftb.mods.ftblibrary.icon.Color4I;
import dev.ftb.mods.ftblibrary.util.text.RainbowTextColor;
import dev.ftb.mods.ftbquests.quest.theme.property.ThemeProperties;
import java.util.Optional;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

public record DividerDesign(
        ResourceLocation id,
        @Nullable ResourceLocation texture,
        int textureWidth,
        int textureHeight,
        Optional<Part> ruler,
        Optional<Part> middle,
        Optional<Section> section,
        Optional<ResourceLocation> animation) {

    public record Part(int x, int y, int width, int height) {
        public static final Codec<Part> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                        Codec.INT.optionalFieldOf("x", 0).forGetter(Part::x),
                        Codec.INT.optionalFieldOf("y", 0).forGetter(Part::y),
                        Codec.intRange(1, 1024).fieldOf("width").forGetter(Part::width),
                        Codec.intRange(1, 1024).fieldOf("height").forGetter(Part::height))
                .apply(instance, Part::new));

        boolean fits(int textureWidth, int textureHeight) {
            return x >= 0 && y >= 0 && x + width <= textureWidth && y + height <= textureHeight;
        }
    }

    public record Section(Part part, int left, int right) {
        public static final Codec<Section> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                        Codec.INT.optionalFieldOf("x", 0).forGetter(section -> section.part.x()),
                        Codec.INT.optionalFieldOf("y", 0).forGetter(section -> section.part.y()),
                        Codec.intRange(1, 1024).fieldOf("width").forGetter(section -> section.part.width()),
                        Codec.intRange(1, 1024).fieldOf("height").forGetter(section -> section.part.height()),
                        Codec.intRange(0, 1024).optionalFieldOf("left", 0).forGetter(Section::left),
                        Codec.intRange(0, 1024).optionalFieldOf("right", 0).forGetter(Section::right))
                .apply(
                        instance,
                        (x, y, width, height, left, right) -> new Section(new Part(x, y, width, height), left, right)));

        public static Section of(Part part) {
            return new Section(part, 0, 0);
        }

        boolean fits(int textureWidth, int textureHeight) {
            return part.fits(textureWidth, textureHeight) && left + right < part.width();
        }
    }

    public record Definition(
            Optional<ResourceLocation> texture,
            Optional<Part> ruler,
            Optional<Part> middle,
            Optional<Section> section) {
        public static final Codec<Definition> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                        ResourceLocation.CODEC.optionalFieldOf("texture").forGetter(Definition::texture),
                        Part.CODEC.optionalFieldOf("ruler").forGetter(Definition::ruler),
                        Part.CODEC.optionalFieldOf("middle").forGetter(Definition::middle),
                        Section.CODEC.optionalFieldOf("section").forGetter(Definition::section))
                .apply(instance, Definition::new));
    }

    public Component name() {
        String path = id.getPath();
        StringBuilder pretty = new StringBuilder();
        for (String word : path.substring(path.lastIndexOf('/') + 1).split("_")) {
            if (!word.isEmpty()) {
                pretty.append(pretty.isEmpty() ? "" : " ")
                        .append(Character.toUpperCase(word.charAt(0)))
                        .append(word.substring(1));
            }
        }
        return Component.translatableWithFallback(
                "questaddons.divider." + id.getNamespace() + "." + path.replace('/', '.'), pretty.toString());
    }

    public Optional<Section> stretchable() {
        return section.or(() -> ruler.map(Section::of));
    }

    public void paint(
            GuiGraphics graphics, Part part, int u, int uWidth, int x, int y, int w, int h, int flip, int tint) {
        if (tint == DividerColors.RAINBOW) {
            tint = RainbowTextColor.INSTANCE.getValue() & 0xFFFFFF;
        }
        if (w <= 0 || h <= 0 || uWidth <= 0) {
            return;
        }
        if (texture == null) {
            if (tint != DividerColors.NONE) {
                Color4I.rgb(tint).draw(graphics, x, y, w, h);
            } else {
                ThemeProperties.QUEST_VIEW_BORDER.get().draw(graphics, x, y, w, h);
            }
            return;
        }
        float u0 = (part.x() + u) / (float) textureWidth;
        float u1 = (part.x() + u + uWidth) / (float) textureWidth;
        float v0 = part.y() / (float) textureHeight;
        float v1 = (part.y() + part.height()) / (float) textureHeight;
        if ((flip & DividerTag.FLIP_H) != 0) {
            float swap = u0;
            u0 = u1;
            u1 = swap;
        }
        if ((flip & DividerTag.FLIP_V) != 0) {
            float swap = v0;
            v0 = v1;
            v1 = swap;
        }
        RenderSystem.setShaderTexture(0, texture);
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.enableBlend();
        if (tint != DividerColors.NONE) {
            RenderSystem.setShaderColor(
                    ((tint >> 16) & 0xFF) / 255F, ((tint >> 8) & 0xFF) / 255F, (tint & 0xFF) / 255F, 1F);
        }
        Matrix4f pose = graphics.pose().last().pose();
        BufferBuilder buffer =
                Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        buffer.addVertex(pose, x, y, 0).setUv(u0, v0);
        buffer.addVertex(pose, x, y + h, 0).setUv(u0, v1);
        buffer.addVertex(pose, x + w, y + h, 0).setUv(u1, v1);
        buffer.addVertex(pose, x + w, y, 0).setUv(u1, v0);
        BufferUploader.drawWithShader(buffer.buildOrThrow());
        RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
    }
}
