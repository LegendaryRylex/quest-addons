package dev.rylex.questaddons.client.theme;

import dev.ftb.mods.ftblibrary.icon.Icon;
import dev.ftb.mods.ftblibrary.icon.ImageIcon;
import dev.rylex.questaddons.QuestAddons;
import dev.rylex.questaddons.client.TextureSize;
import java.io.IOException;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;

public final class ThemeTextures {
    private static final String LINE = "dependency_line_texture";
    private static final String LINES = "textures/gui/lines";
    private static final Set<Identifier> HELD = new HashSet<>();
    private static final Set<Identifier> FRAMES = new HashSet<>();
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
        Set<Identifier> used = new HashSet<>(LiveTheme.textures());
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

    static boolean register(Identifier texture) {
        if (animation(Minecraft.getInstance().getResourceManager(), texture, problem -> {})
                .isEmpty()) {
            return false;
        }
        TextureManager textures = Minecraft.getInstance().getTextureManager();
        if (!(textures.getTexture(texture) instanceof AnimatedThemeTexture)) {
            textures.registerAndLoad(texture, new AnimatedThemeTexture(texture, true));
        }
        return true;
    }

    public static void registerFrames(Identifier id, Identifier texture) {
        register(id, texture, true);
    }

    public static void registerStill(Identifier id, Identifier texture) {
        register(id, texture, false);
    }

    private static void register(Identifier id, Identifier texture, boolean moving) {
        if (FRAMES.add(id)) {
            Minecraft.getInstance().getTextureManager().registerAndLoad(id, new AnimatedThemeTexture(texture, moving));
        }
    }

    public static Optional<int[]> frameSize(ResourceManager manager, Identifier texture, Consumer<String> problem) {
        return animation(manager, texture, problem)
                .flatMap(animation -> TextureSize.png(manager, texture).flatMap(sheet -> {
                    FrameSize frame = animation.calculateFrameSize(sheet[0], sheet[1]);
                    if (frame.width() <= sheet[0] && frame.height() <= sheet[1]) {
                        return Optional.of(new int[] {frame.width(), frame.height()});
                    }
                    problem.accept("its %dx%d frame is larger than the %dx%d texture"
                            .formatted(frame.width(), frame.height(), sheet[0], sheet[1]));
                    return Optional.empty();
                }));
    }

    private static Optional<AnimationMetadataSection> animation(
            ResourceManager manager, Identifier texture, Consumer<String> problem) {
        return manager.getResource(texture).flatMap(resource -> {
            try {
                return resource.metadata().getSection(AnimationMetadataSection.TYPE);
            } catch (IOException | RuntimeException broken) {
                problem.accept("its .mcmeta can't be read: " + broken.getMessage());
                return Optional.empty();
            }
        });
    }
}
