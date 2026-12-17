package dev.rylex.questaddons.client.theme;

import dev.rylex.questaddons.QuestAddons;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public final class LineDesigns {
    private static final String KEY = "questaddons.theme.line.";
    private static final ResourceLocation DEFAULT =
            ResourceLocation.fromNamespaceAndPath("ftbquests", "textures/gui/dependency.png");

    private LineDesigns() {}

    public record Design(ResourceLocation texture, Component name, boolean fullColour) {}

    public static List<Design> all() {
        List<Design> designs = new ArrayList<>();
        Minecraft.getInstance()
                .getResourceManager()
                .listResources(
                        LineNames.FOLDER,
                        id -> id.getNamespace().equals(QuestAddons.MOD_ID)
                                && id.getPath().endsWith(".png"))
                .keySet()
                .forEach(texture -> {
                    ThemeTextures.register(texture);
                    String id = LineNames.id(texture.getPath());
                    designs.add(new Design(
                            texture,
                            Component.translatableWithFallback(KEY + id, LineNames.title(id)),
                            LineNames.FULL_COLOUR.contains(id)));
                });
        designs.sort(Comparator.comparing((Design design) -> !design.fullColour())
                .thenComparing(design -> design.name().getString()));
        designs.addFirst(new Design(DEFAULT, Component.translatable(KEY + "default"), false));
        return designs;
    }
}
