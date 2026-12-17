package dev.rylex.questaddons.client;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.ftb.mods.ftblibrary.client.icon.IconHelper;
import dev.ftb.mods.ftblibrary.icon.Color4I;
import dev.ftb.mods.ftblibrary.util.text.RainbowTextColor;
import dev.ftb.mods.ftbquests.quest.theme.property.ThemeProperties;
import java.util.Optional;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

public record DividerDesign(
        Identifier id,
        @Nullable Identifier texture,
        int textureWidth,
        int textureHeight,
        Optional<Part> ruler,
        Optional<Part> middle,
        Optional<Section> section,
        Optional<Identifier> animation) {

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
            Optional<Identifier> texture, Optional<Part> ruler, Optional<Part> middle, Optional<Section> section) {
        public static final Codec<Definition> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                        Identifier.CODEC.optionalFieldOf("texture").forGetter(Definition::texture),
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
            GuiGraphicsExtractor graphics,
            Part part,
            int u,
            int uWidth,
            int x,
            int y,
            int w,
            int h,
            int flip,
            int tint) {
        if (tint == DividerColors.RAINBOW) {
            tint = RainbowTextColor.INSTANCE.getValue() & 0xFFFFFF;
        }
        if (w <= 0 || h <= 0 || uWidth <= 0) {
            return;
        }
        if (texture == null) {
            if (tint != DividerColors.NONE) {
                IconHelper.renderIcon(Color4I.rgb(tint), graphics, x, y, w, h);
            } else {
                IconHelper.renderIcon(ThemeProperties.QUEST_VIEW_BORDER.get(), graphics, x, y, w, h);
            }
            return;
        }
        int srcU = part.x() + u;
        int srcWidth = uWidth;
        if ((flip & DividerTag.FLIP_H) != 0) {
            srcU += uWidth;
            srcWidth = -uWidth;
        }
        int srcV = part.y();
        int srcHeight = part.height();
        if ((flip & DividerTag.FLIP_V) != 0) {
            srcV += part.height();
            srcHeight = -part.height();
        }
        int color = tint == DividerColors.NONE ? 0xFFFFFFFF : 0xFF000000 | tint;
        graphics.blit(
                RenderPipelines.GUI_TEXTURED,
                texture,
                x,
                y,
                srcU,
                srcV,
                w,
                h,
                srcWidth,
                srcHeight,
                textureWidth,
                textureHeight,
                color);
    }
}
