package dev.rylex.questaddons.client.theme;

import dev.ftb.mods.ftblibrary.icon.Icon;
import dev.ftb.mods.ftblibrary.icon.ImageIcon;
import dev.rylex.questaddons.QuestAddons;
import java.io.IOException;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection;
import net.minecraft.resources.ResourceLocation;

final class ThemeTextures {
    private static final String LINE = "dependency_line_texture";
    private static final String LINES = "textures/gui/lines";
    private static final Set<ResourceLocation> HELD = new HashSet<>();
    private static int seen = -1;

    private ThemeTextures() {}

    static void update() {
        if (seen == LiveTheme.generation()) {
            return;
        }
        if (seen < 0) {
            Minecraft.getInstance()
                    .getResourceManager()
                    .listResources(LINES, id -> id.getNamespace().equals(QuestAddons.MOD_ID))
                    .keySet()
                    .forEach(ThemeTextures::register);
        }
        seen = LiveTheme.generation();
        Set<ResourceLocation> used = new HashSet<>(LiveTheme.textures());
        LiveTheme.liveValues(LINE).forEach(value -> {
            if (Icon.getIcon(value) instanceof ImageIcon image) {
                used.add(image.texture);
            }
        });
        HELD.removeIf(texture -> {
            if (used.contains(texture)) {
                return false;
            }
            Minecraft.getInstance().getTextureManager().release(texture);
            return true;
        });
        used.stream()
                .filter(ThemeTextures::register)
                .filter(texture -> !texture.getPath().startsWith(LINES))
                .forEach(HELD::add);
    }

    static boolean register(ResourceLocation texture) {
        if (!hasFrames(texture)) {
            return false;
        }
        TextureManager textures = Minecraft.getInstance().getTextureManager();
        if (!(textures.getTexture(texture, null) instanceof AnimatedThemeTexture)) {
            textures.register(texture, new AnimatedThemeTexture(texture));
        }
        return true;
    }

    private static boolean hasFrames(ResourceLocation texture) {
        return Minecraft.getInstance()
                .getResourceManager()
                .getResource(texture)
                .flatMap(resource -> {
                    try {
                        return resource.metadata().getSection(AnimationMetadataSection.SERIALIZER);
                    } catch (IOException | RuntimeException broken) {
                        return Optional.empty();
                    }
                })
                .isPresent();
    }
}
