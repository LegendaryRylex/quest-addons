package dev.rylex.questaddons.client.theme;

import dev.ftb.mods.ftblibrary.icon.Color4I;
import dev.ftb.mods.ftblibrary.icon.Icon;
import dev.ftb.mods.ftblibrary.icon.ImageIcon;
import dev.ftb.mods.ftbquests.quest.QuestObjectBase;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

public final class ThemeValues {
    private static final Pattern TEXTURE = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+\\.png");
    private static final String KEY = "questaddons.theme.problem.";
    private static final Map<String, Boolean> TEXTURES = new HashMap<>();
    private static int texturesGeneration = -1;

    private ThemeValues() {}

    public static Optional<Component> problem(ThemeCatalog.Entry entry, String raw, @Nullable QuestObjectBase object) {
        for (String variable : LiveTheme.variables(raw)) {
            if (LiveTheme.resolve(variable, object, true).isEmpty()) {
                return Optional.of(Component.translatable(KEY + "variable", variable));
            }
        }
        String value = LiveTheme.expand(raw, object);
        return switch (entry.kind()) {
            case COLOR ->
                ColorMath.parse(value).isEmpty()
                        ? Optional.of(Component.translatable(KEY + "color", value))
                        : Optional.empty();
            case NUMBER -> number(entry, value);
            case TOGGLE ->
                value.equals("0") || value.equals("1")
                        ? Optional.empty()
                        : Optional.of(Component.translatable(KEY + "toggle", value));
            case ICON -> icon(entry, value);
            case TEXT -> Optional.empty();
        };
    }

    public static boolean usable(ThemeCatalog.Entry entry, String raw, @Nullable QuestObjectBase object) {
        String value = LiveTheme.expand(raw, object);
        try {
            return switch (entry.kind()) {
                case NUMBER -> !Double.isNaN(Double.parseDouble(value));
                case TOGGLE -> {
                    Integer.parseInt(value);
                    yield true;
                }
                case ICON -> value.equals("builtin") && entry.builtin() || Icon.getIcon(value) != null;
                case COLOR, TEXT -> true;
            };
        } catch (RuntimeException broken) {
            return false;
        }
    }

    private static Optional<Component> number(ThemeCatalog.Entry entry, String value) {
        try {
            double parsed = Double.parseDouble(value);
            if (parsed < entry.min() || parsed > entry.max()) {
                return Optional.of(
                        Component.translatable(KEY + "range", value, format(entry.min()), format(entry.max())));
            }
            return Optional.empty();
        } catch (NumberFormatException broken) {
            return Optional.of(Component.translatable(KEY + "number", value));
        }
    }

    private static Optional<Component> icon(ThemeCatalog.Entry entry, String value) {
        if (value.equals("builtin")) {
            return entry.builtin() ? Optional.empty() : Optional.of(Component.translatable(KEY + "builtin"));
        }
        Icon parsed;
        try {
            parsed = Icon.getIcon(value);
        } catch (RuntimeException broken) {
            return Optional.of(Component.translatable(KEY + "icon", value));
        }
        if (needsTextureFile(entry) && !parsed.isEmpty() && !(parsed instanceof ImageIcon)) {
            return Optional.of(Component.translatable(KEY + "texture_file"));
        }
        if (texturesGeneration != LiveTheme.generation() && TEXTURES.size() > 512) {
            TEXTURES.clear();
        }
        texturesGeneration = LiveTheme.generation();
        for (IconSpec.Layer layer : IconSpec.parse(value).layers()) {
            String base = layer.base();
            if (base.startsWith("part:")) {
                base = base.substring(5);
            }
            if (ThemeImages.isLocal(base)) {
                if (!ThemeImages.localExists(base)) {
                    return Optional.of(Component.translatable(KEY + "texture", base));
                }
                continue;
            }
            boolean sprite = !isTexturePath(base) && base.matches("[a-z0-9_.-]+:[a-z0-9_./-]+");
            if (!isTexturePath(base) && !sprite) {
                continue;
            }
            String path = base;
            boolean exists =
                    TEXTURES.computeIfAbsent(path, sprite ? ThemeValues::spriteExists : ThemeValues::textureExists);
            if (!exists) {
                return Optional.of(Component.translatable(KEY + "texture", path));
            }
        }
        return Optional.empty();
    }

    public static boolean needsTextureFile(ThemeCatalog.Entry entry) {
        return entry.key().equals("dependency_line_texture");
    }

    public static String textureFile(ResourceLocation picked) {
        String path = picked.getPath();
        if (isTexturePath(path)) {
            return picked.toString();
        }
        for (String candidate : List.of("textures/" + path + ".png", "textures/gui/sprites/" + path + ".png")) {
            ResourceLocation file = ResourceLocation.fromNamespaceAndPath(picked.getNamespace(), candidate);
            if (Minecraft.getInstance().getResourceManager().getResource(file).isPresent()) {
                return file.toString();
            }
        }
        return picked.toString();
    }

    public static boolean isTexturePath(String base) {
        String lower = base.toLowerCase(Locale.ROOT);
        return (lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".webp"))
                && !lower.startsWith("http")
                && !lower.startsWith("file:");
    }

    private static boolean spriteExists(String id) {
        ResourceLocation sprite = ResourceLocation.tryParse(id);
        return sprite == null || !textureFile(sprite).equals(sprite.toString());
    }

    private static boolean textureExists(String path) {
        ResourceLocation id = ResourceLocation.tryParse(path);
        return id != null
                && (ThemeImages.isOwn(id)
                        || Minecraft.getInstance()
                                .getResourceManager()
                                .getResource(id)
                                .isPresent());
    }

    public static OptionalInt solidColor(String raw, @Nullable QuestObjectBase object) {
        String value = LiveTheme.expand(raw, object);
        OptionalInt found = OptionalInt.empty();
        for (IconSpec.Layer layer : IconSpec.parse(value).layers()) {
            String base = layer.base();
            Color4I color = ColorMath.parse(base.startsWith("color:") ? base.substring(6) : base);
            if (!color.isEmpty() && !base.startsWith("hollow_rectangle:")) {
                found = OptionalInt.of(color.rgba());
            }
        }
        return found;
    }

    public static String contrastBackground(String textKey) {
        return switch (textKey) {
            case "quest_view_title", "tasks_text_color", "rewards_text_color" -> "quest_view_background";
            default -> "context_menu";
        };
    }

    public static OptionalDoubleRatio contrast(String textKey, @Nullable QuestObjectBase object) {
        String backgroundKey = contrastBackground(textKey);
        Optional<LiveTheme.Resolved> background = LiveTheme.resolve(backgroundKey, object, true);
        if (background.isEmpty()) {
            return OptionalDoubleRatio.NONE;
        }
        OptionalInt fill = solidColor(background.get().raw(), object);
        if (fill.isEmpty()) {
            return OptionalDoubleRatio.NONE;
        }
        Color4I text = LiveTheme.color(textKey, object);
        if (text.isEmpty()) {
            return OptionalDoubleRatio.NONE;
        }
        int back = ColorMath.over(fill.getAsInt(), 0xFF000000);
        int front = ColorMath.over(text.rgba(), back);
        return new OptionalDoubleRatio(true, ColorMath.contrast(front, back), backgroundKey);
    }

    public record OptionalDoubleRatio(boolean present, double ratio, String backgroundKey) {
        public static final OptionalDoubleRatio NONE = new OptionalDoubleRatio(false, 0, "");
    }

    public static String format(double value) {
        String text = String.format(Locale.ROOT, "%.2f", value);
        while (text.contains(".") && (text.endsWith("0") || text.endsWith("."))) {
            text = text.substring(0, text.length() - 1);
        }
        return text;
    }

    public static List<String> textures(String value) {
        return TEXTURE.matcher(value)
                .results()
                .map(MatchResult::group)
                .distinct()
                .toList();
    }
}
