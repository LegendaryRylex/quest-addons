package dev.rylex.questaddons.client.theme;

import com.mojang.logging.LogUtils;
import dev.ftb.mods.ftblibrary.icon.Color4I;
import dev.ftb.mods.ftblibrary.icon.Icon;
import dev.ftb.mods.ftbquests.api.FTBQuestsAPI;
import dev.ftb.mods.ftbquests.quest.QuestObjectBase;
import dev.ftb.mods.ftbquests.quest.theme.QuestTheme;
import dev.ftb.mods.ftbquests.quest.theme.SelectorProperties;
import dev.ftb.mods.ftbquests.quest.theme.ThemeLoader;
import dev.ftb.mods.ftbquests.quest.theme.property.ColorProperty;
import dev.ftb.mods.ftbquests.quest.theme.property.DoubleProperty;
import dev.ftb.mods.ftbquests.quest.theme.property.IconProperty;
import dev.ftb.mods.ftbquests.quest.theme.property.IntProperty;
import dev.ftb.mods.ftbquests.quest.theme.property.StringProperty;
import dev.ftb.mods.ftbquests.quest.theme.property.ThemeProperties;
import dev.ftb.mods.ftbquests.quest.theme.property.ThemeProperty;
import dev.ftb.mods.ftbquests.quest.theme.selector.AllSelector;
import dev.ftb.mods.ftbquests.quest.theme.selector.ThemeSelector;
import dev.rylex.questaddons.mixin.QuestThemeAccessor;
import dev.rylex.questaddons.mixin.ThemeLoaderInvoker;
import java.io.BufferedReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

public final class LiveTheme {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Pattern VARIABLE = Pattern.compile("\\{\\{(\\w+)}}");
    private static final Map<String, ThemeProperty<?>> PROPERTIES = new HashMap<>();

    private static List<List<String>> baseFiles = List.of();
    private static Map<ThemeSelector, SelectorProperties> baseMap = Map.of();
    private static Map<ThemeSelector, SelectorProperties> liveMap = Map.of();
    private static final Map<String, String> rejected = new HashMap<>();
    private static List<SelectorProperties> baseSorted = List.of();
    private static List<SelectorProperties> liveSorted = List.of();
    private static ThemeDocument active = new ThemeDocument();

    @Nullable
    private static QuestTheme tracked;

    private static boolean pending;
    private static int generation;

    public record Resolved(String raw, ThemeSelector source, SelectorProperties properties) {}

    private LiveTheme() {}

    public static void setActive(ThemeDocument document) {
        active = document;
        pending = true;
    }

    public static void markDirty() {
        pending = true;
    }

    public static int generation() {
        return generation;
    }

    @Nullable
    private static QuestTheme current() {
        try {
            return QuestTheme.getInstance();
        } catch (NullPointerException missing) {
            return null;
        }
    }

    public static void update() {
        QuestTheme current = current();
        if (current == null) {
            return;
        }
        if (current != tracked) {
            tracked = current;
            loadBase();
            if (active.isEmpty()) {
                liveMap = baseMap;
                liveSorted = baseSorted;
                generation++;
            } else {
                pending = true;
            }
        }
        if (pending) {
            apply(current);
        }
    }

    private static void loadBase() {
        List<List<String>> files = new ArrayList<>();
        try {
            List<Resource> stack = new ArrayList<>(Minecraft.getInstance()
                    .getResourceManager()
                    .getResourceStack(FTBQuestsAPI.rl(ThemeLoader.THEME_TXT)));
            stack.sort(ThemeLoaderInvoker::questaddons$resourceSorter);
            for (Resource resource : stack) {
                try (BufferedReader reader = resource.openAsReader()) {
                    files.add(reader.lines().toList());
                } catch (Exception failed) {
                    LOGGER.warn("Theme editor could not read a theme file from {}", resource.sourcePackId());
                }
            }
        } catch (Exception failed) {
            LOGGER.warn("Theme editor could not list the theme files", failed);
        }
        baseFiles = files;
        baseMap = parse(List.of());
        baseSorted = sorted(baseMap);
    }

    private static Map<ThemeSelector, SelectorProperties> parse(List<String> extra) {
        Map<ThemeSelector, SelectorProperties> map = new LinkedHashMap<>();
        for (List<String> file : baseFiles) {
            ThemeLoaderInvoker.questaddons$parse(map, file);
        }
        if (!extra.isEmpty()) {
            ThemeLoaderInvoker.questaddons$parse(map, extra);
        }
        return map;
    }

    private static List<SelectorProperties> sorted(Map<ThemeSelector, SelectorProperties> map) {
        List<SelectorProperties> list = new ArrayList<>();
        map.forEach((selector, properties) -> {
            if (selector != AllSelector.INSTANCE) {
                list.add(properties);
            }
        });
        list.sort(null);
        return list;
    }

    private static void apply(QuestTheme theme) {
        pending = false;
        Map<ThemeSelector, SelectorProperties> map = parse(active.lines());
        liveMap = map;
        liveSorted = sorted(map);
        rejected.clear();
        QuestThemeAccessor accessor = (QuestThemeAccessor) theme;
        Map<String, String> defaults = accessor.questaddons$defaults().properties;
        defaults.clear();
        SelectorProperties all = map.get(AllSelector.INSTANCE);
        if (all != null) {
            defaults.putAll(readableOnly(all).properties);
        }
        accessor.questaddons$selectors().clear();
        liveSorted.forEach(properties -> accessor.questaddons$selectors().add(readableOnly(properties)));
        Set<String> known = accessor.questaddons$knownReplacements();
        known.clear();
        map.values().forEach(properties -> properties.properties.values().forEach(value -> {
            Matcher matcher = VARIABLE.matcher(value);
            while (matcher.find()) {
                known.add(matcher.group(1));
            }
        }));
        theme.clearCache();
        generation++;
    }

    private static SelectorProperties readableOnly(SelectorProperties properties) {
        SelectorProperties copy = new SelectorProperties(properties.selector);
        properties.properties.forEach((key, value) -> {
            if (ThemeCatalog.get(key).map(entry -> readable(entry, value)).orElse(true)) {
                copy.properties.put(key, ThemeImages.preview(value));
            } else {
                rejected.put(key, value);
            }
        });
        return copy;
    }

    public static boolean readable(ThemeCatalog.Entry entry, String raw) {
        String value = expand(raw, null);
        if (value.contains("{{")) {
            return true;
        }
        try {
            property(entry).parse(value);
            return true;
        } catch (RuntimeException broken) {
            return false;
        }
    }

    public static Optional<String> rejected(String key) {
        return Optional.ofNullable(rejected.get(key));
    }

    @Nullable
    public static ThemeSelector selector(String text) {
        if (text.isBlank()) {
            return null;
        }
        Map<ThemeSelector, SelectorProperties> map = new LinkedHashMap<>();
        try {
            ThemeLoaderInvoker.questaddons$parse(map, List.of("[" + text + "]"));
        } catch (Exception invalid) {
            return null;
        }
        return map.size() == 1 ? map.keySet().iterator().next() : null;
    }

    public static Optional<Resolved> resolve(String key, @Nullable QuestObjectBase object, boolean withEdits) {
        Map<ThemeSelector, SelectorProperties> map = withEdits ? liveMap : baseMap;
        List<SelectorProperties> sorted = withEdits ? liveSorted : baseSorted;
        QuestObjectBase target = object;
        while (target != null) {
            for (SelectorProperties properties : sorted) {
                String value = properties.properties.get(key);
                if (value != null && properties.selector.matches(target)) {
                    return Optional.of(new Resolved(value, properties.selector, properties));
                }
            }
            target = target.getQuestFile().getBase(target.getParentID());
        }
        SelectorProperties all = map.get(AllSelector.INSTANCE);
        if (all != null && all.properties.containsKey(key)) {
            return Optional.of(new Resolved(all.properties.get(key), AllSelector.INSTANCE, all));
        }
        return Optional.empty();
    }

    public static String expand(String raw, @Nullable QuestObjectBase object) {
        String value = raw;
        for (int pass = 0; pass < 30 && value.contains("{{"); pass++) {
            Matcher matcher = VARIABLE.matcher(value);
            StringBuilder out = new StringBuilder();
            boolean changed = false;
            while (matcher.find()) {
                Optional<Resolved> resolved = resolve(matcher.group(1), object, true);
                if (resolved.isPresent()) {
                    matcher.appendReplacement(
                            out, Matcher.quoteReplacement(resolved.get().raw()));
                    changed = true;
                } else {
                    matcher.appendReplacement(out, Matcher.quoteReplacement(matcher.group()));
                }
            }
            matcher.appendTail(out);
            value = out.toString();
            if (!changed) {
                break;
            }
        }
        return value;
    }

    public static List<String> liveValues(String key) {
        return liveMap.values().stream()
                .map(properties -> properties.properties.get(key))
                .filter(Objects::nonNull)
                .map(raw -> ThemeImages.preview(expand(raw, null)))
                .distinct()
                .toList();
    }

    public static Set<ResourceLocation> textures() {
        Set<ResourceLocation> found = new LinkedHashSet<>();
        liveMap.values().forEach(properties -> properties.properties.values().stream()
                .map(ThemeImages::preview)
                .flatMap(value -> ThemeValues.textures(value).stream())
                .map(ResourceLocation::tryParse)
                .filter(Objects::nonNull)
                .forEach(found::add));
        return found;
    }

    public static Set<String> variables(String raw) {
        Set<String> names = new LinkedHashSet<>();
        Matcher matcher = VARIABLE.matcher(raw);
        while (matcher.find()) {
            names.add(matcher.group(1));
        }
        return names;
    }

    public static Set<String> knownKeys() {
        Set<String> keys = new LinkedHashSet<>();
        liveMap.values().forEach(properties -> keys.addAll(properties.properties.keySet()));
        return keys;
    }

    public static List<String> packSelectorsDefining(String key) {
        List<String> found = new ArrayList<>();
        baseMap.forEach((selector, properties) -> {
            if (selector != AllSelector.INSTANCE && properties.properties.containsKey(key)) {
                found.add(selector.toString());
            }
        });
        return found;
    }

    public static Optional<String> packValue(String selector, String key) {
        ThemeSelector parsed = selector(selector);
        if (parsed == null) {
            return Optional.empty();
        }
        SelectorProperties properties = baseMap.get(parsed);
        return properties == null ? Optional.empty() : Optional.ofNullable(properties.properties.get(key));
    }

    public static List<ThemeSelector> packSelectors() {
        return new ArrayList<>(baseMap.keySet());
    }

    @SuppressWarnings("unchecked")
    public static <T> ThemeProperty<T> property(ThemeCatalog.Entry entry) {
        return (ThemeProperty<T>)
                PROPERTIES.computeIfAbsent(entry.kind() + ":" + entry.key(), id -> switch (entry.kind()) {
                    case COLOR -> new ColorProperty(entry.key());
                    case ICON ->
                        switch (entry.key()) {
                            case "check_icon" -> ThemeProperties.CHECK_ICON;
                            case "add_icon" -> ThemeProperties.ADD_ICON;
                            default -> new IconProperty(entry.key());
                        };
                    case NUMBER -> new DoubleProperty(entry.key(), entry.min(), entry.max());
                    case TOGGLE -> new IntProperty(entry.key(), 0, 1);
                    case TEXT -> new StringProperty(entry.key());
                });
    }

    public static Color4I color(String key, @Nullable QuestObjectBase object) {
        QuestTheme theme = current();
        if (theme == null) {
            return Color4I.empty();
        }
        return safe(
                () -> theme.get(LiveTheme.<Color4I>property(ThemeCatalog.getOrOther(key)), object), Color4I.empty());
    }

    public static Icon icon(String key, @Nullable QuestObjectBase object) {
        QuestTheme theme = current();
        if (theme == null) {
            return Icon.empty();
        }
        ThemeCatalog.Entry entry = ThemeCatalog.get(key)
                .filter(found -> found.kind() == ThemeCatalog.Kind.ICON)
                .orElse(new ThemeCatalog.Entry(
                        key, ThemeCatalog.Kind.ICON, ThemeCatalog.Section.OTHER, 0, 0, 0, false));
        return safe(() -> theme.get(LiveTheme.<Icon>property(entry), object), Icon.empty());
    }

    public static double number(String key, @Nullable QuestObjectBase object, double fallback) {
        QuestTheme theme = current();
        Optional<ThemeCatalog.Entry> entry = ThemeCatalog.get(key);
        if (theme == null || entry.isEmpty() || entry.get().kind() != ThemeCatalog.Kind.NUMBER) {
            return fallback;
        }
        Double value = safe(() -> theme.get(LiveTheme.<Double>property(entry.get()), object), fallback);
        return value == null ? fallback : value;
    }

    private static <T> T safe(Supplier<T> read, T fallback) {
        try {
            T value = read.get();
            return value == null ? fallback : value;
        } catch (RuntimeException broken) {
            return fallback;
        }
    }
}
