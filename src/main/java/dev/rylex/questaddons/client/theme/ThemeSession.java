package dev.rylex.questaddons.client.theme;

import com.mojang.logging.LogUtils;
import dev.rylex.questaddons.QuestAddons;
import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

public final class ThemeSession {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String THEME_FILE = "ftb_quests_theme.txt";
    private static final int UNDO_LIMIT = 200;
    private static final long COALESCE_MILLIS = 700;
    private static final long DRAFT_DELAY_MILLIS = 1500;

    private static ThemeDocument saved = new ThemeDocument();
    private static ThemeDocument draft = new ThemeDocument();
    private static final Deque<ThemeDocument> UNDO = new ArrayDeque<>();
    private static final Deque<ThemeDocument> REDO = new ArrayDeque<>();
    private static boolean editing;
    private static boolean restoredDraft;
    private static String lastEdit = "";
    private static long lastEditTime;
    private static long draftWriteAt;
    private static boolean batching;

    public record Preset(
            String id,
            Component name,
            boolean user,
            @Nullable ResourceLocation resource,
            @Nullable Path file) {}

    private ThemeSession() {}

    public static Path folder() {
        return FMLPaths.CONFIGDIR.get().resolve(QuestAddons.MOD_ID).resolve("theme");
    }

    public static Path personalFile() {
        return folder().resolve(THEME_FILE);
    }

    private static Path draftFile() {
        return folder().resolve("draft.txt");
    }

    public static Path presetFolder() {
        return folder().resolve("presets");
    }

    public static Path gameFolder() {
        return FMLPaths.GAMEDIR.get();
    }

    public static Path packThemeFile() {
        return gameFolder()
                .resolve("kubejs")
                .resolve("assets")
                .resolve("ftbquests")
                .resolve(THEME_FILE);
    }

    public static boolean canWriteToPack() {
        return ModList.get().isLoaded("kubejs")
                && Files.isDirectory(gameFolder().resolve("kubejs"));
    }

    public static void init() {
        saved = read(personalFile());
        draft = saved.copy();
        LiveTheme.setActive(saved);
    }

    public static void begin() {
        if (editing) {
            return;
        }
        editing = true;
        restoredDraft = false;
        Path file = draftFile();
        if (Files.isRegularFile(file)) {
            ThemeDocument stored = read(file);
            restoredDraft = !stored.equals(saved);
            draft = stored;
        } else {
            draft = saved.copy();
        }
        UNDO.clear();
        REDO.clear();
        LiveTheme.setActive(draft);
    }

    public static void end(boolean keepDraft) {
        if (!editing) {
            return;
        }
        editing = false;
        if (keepDraft && isDirty()) {
            writeDraftNow();
        } else {
            deleteQuietly(draftFile());
            draft = saved.copy();
        }
        draftWriteAt = 0;
        LiveTheme.setActive(saved);
    }

    public static boolean isEditing() {
        return editing;
    }

    public static boolean takeRestoredDraft() {
        boolean restored = restoredDraft;
        restoredDraft = false;
        return restored;
    }

    public static ThemeDocument draft() {
        return draft;
    }

    public static ThemeDocument saved() {
        return saved;
    }

    public static boolean isDirty() {
        return !draft.equals(saved);
    }

    public static int changedCount() {
        int count = 0;
        for (String selector : draft.selectors()) {
            for (Map.Entry<String, String> entry : draft.section(selector).entrySet()) {
                if (!entry.getValue().equals(saved.get(selector, entry.getKey()))) {
                    count++;
                }
            }
        }
        for (String selector : saved.selectors()) {
            for (String key : saved.section(selector).keySet()) {
                if (!draft.has(selector, key)) {
                    count++;
                }
            }
        }
        return count;
    }

    public static void edit(String selector, String key, @Nullable String value) {
        String current = draft.get(selector, key);
        String next = value == null || value.isBlank() ? null : value.trim();
        if (current == null ? next == null : current.equals(next)) {
            return;
        }
        String editId = selector + "\u0000" + key;
        long now = Util.getMillis();
        if (!editId.equals(lastEdit) || now - lastEditTime > COALESCE_MILLIS) {
            pushUndo();
        }
        lastEdit = editId;
        lastEditTime = now;
        draft.set(selector, key, next);
        changed();
    }

    public static void editMany(List<String> selectors, String key, @Nullable String value) {
        String next = value == null || value.isBlank() ? null : value.trim();
        boolean differs = false;
        for (String selector : selectors) {
            String current = draft.get(selector, key);
            if (current == null ? next != null : !current.equals(next)) {
                differs = true;
            }
        }
        if (!differs) {
            return;
        }
        String editId = "\u0001" + String.join("|", selectors) + "\u0000" + key;
        long now = Util.getMillis();
        if (!editId.equals(lastEdit) || now - lastEditTime > COALESCE_MILLIS) {
            pushUndo();
        }
        lastEdit = editId;
        lastEditTime = now;
        for (String selector : selectors) {
            draft.set(selector, key, next);
        }
        changed();
    }

    public static void replace(ThemeDocument next) {
        pushUndo();
        draft = next.copy();
        lastEdit = "";
        LiveTheme.setActive(draft);
        changed();
    }

    public static void merge(ThemeDocument extra) {
        pushUndo();
        draft.putAll(extra);
        lastEdit = "";
        changed();
    }

    public static void clearScope(String selector) {
        if (draft.size(selector) == 0) {
            return;
        }
        pushUndo();
        draft.clearSelector(selector);
        lastEdit = "";
        changed();
    }

    public static void batch(Runnable edits) {
        if (batching) {
            edits.run();
            return;
        }
        pushUndo();
        batching = true;
        try {
            edits.run();
        } finally {
            batching = false;
            lastEdit = "";
        }
    }

    private static void pushUndo() {
        if (batching) {
            return;
        }
        UNDO.push(draft.copy());
        while (UNDO.size() > UNDO_LIMIT) {
            UNDO.removeLast();
        }
        REDO.clear();
    }

    public static boolean canUndo() {
        return !UNDO.isEmpty();
    }

    public static boolean canRedo() {
        return !REDO.isEmpty();
    }

    public static boolean undo() {
        if (UNDO.isEmpty()) {
            return false;
        }
        REDO.push(draft.copy());
        draft = UNDO.pop();
        lastEdit = "";
        LiveTheme.setActive(draft);
        changed();
        return true;
    }

    public static boolean redo() {
        if (REDO.isEmpty()) {
            return false;
        }
        UNDO.push(draft.copy());
        draft = REDO.pop();
        lastEdit = "";
        LiveTheme.setActive(draft);
        changed();
        return true;
    }

    private static void changed() {
        LiveTheme.markDirty();
        draftWriteAt = Util.getMillis() + DRAFT_DELAY_MILLIS;
    }

    public static void tick() {
        if (editing && draftWriteAt != 0 && Util.getMillis() >= draftWriteAt) {
            draftWriteAt = 0;
            String text = draft.text();
            boolean dirty = isDirty();
            Path file = draftFile();
            CompletableFuture.runAsync(
                    () -> {
                        if (dirty) {
                            write(file, text);
                        } else {
                            deleteQuietly(file);
                        }
                    },
                    Util.ioPool());
        }
    }

    private static void writeDraftNow() {
        write(draftFile(), draft.text());
    }

    public static boolean save() {
        adoptImages();
        if (!write(personalFile(), draft.text())) {
            return false;
        }
        saved = draft.copy();
        deleteQuietly(draftFile());
        draftWriteAt = 0;
        return true;
    }

    public static void discard() {
        if (!isDirty()) {
            return;
        }
        replace(saved);
    }

    private static void adoptImages() {
        ThemeDocument adopted = ThemeImages.adopt(draft);
        if (!adopted.equals(draft)) {
            draft = adopted;
            LiveTheme.setActive(draft);
            changed();
        }
    }

    public static Optional<Path> writeToPack() {
        adoptImages();
        Path target = packThemeFile();
        try {
            String original = Files.isRegularFile(target) ? Files.readString(target, StandardCharsets.UTF_8) : "";
            ThemeImages.copyInto(draft, gameFolder().resolve("kubejs").resolve("assets"));
            Files.createDirectories(target.getParent());
            Files.writeString(target, ThemeFileMerge.merge(original, draft), StandardCharsets.UTF_8);
        } catch (IOException failed) {
            LOGGER.warn("Could not write the theme into {}", target, failed);
            return Optional.empty();
        }
        pushUndo();
        draft = new ThemeDocument();
        saved = new ThemeDocument();
        deleteQuietly(personalFile());
        deleteQuietly(draftFile());
        LiveTheme.setActive(draft);
        return Optional.of(target);
    }

    public static List<Preset> presets() {
        List<Preset> presets = new ArrayList<>();
        Map<ResourceLocation, Resource> found = Minecraft.getInstance()
                .getResourceManager()
                .listResources("theme_presets", id -> id.getPath().endsWith(".txt"));
        found.keySet().stream().sorted().forEach(id -> {
            String name = id.getPath()
                    .substring("theme_presets/".length(), id.getPath().length() - 4);
            presets.add(new Preset(
                    id.toString(),
                    Component.translatableWithFallback("questaddons.theme.preset." + name, ThemeCatalog.pretty(name)),
                    false,
                    id,
                    null));
        });
        Path folder = presetFolder();
        if (Files.isDirectory(folder)) {
            try (Stream<Path> files = Files.list(folder)) {
                files.filter(file -> file.getFileName().toString().endsWith(".txt"))
                        .sorted()
                        .forEach(file -> {
                            String name = file.getFileName().toString();
                            presets.add(new Preset(
                                    file.toString(),
                                    Component.literal(name.substring(0, name.length() - 4)),
                                    true,
                                    null,
                                    file));
                        });
            } catch (IOException failed) {
                LOGGER.warn("Could not list theme presets in {}", folder, failed);
            }
        }
        return presets;
    }

    public static ThemeDocument load(Preset preset) {
        if (preset.file() != null) {
            return read(preset.file());
        }
        if (preset.resource() != null) {
            Optional<Resource> resource =
                    Minecraft.getInstance().getResourceManager().getResource(preset.resource());
            if (resource.isPresent()) {
                try (BufferedReader reader = resource.get().openAsReader()) {
                    return ThemeDocument.parse(reader.lines().toList());
                } catch (IOException failed) {
                    LOGGER.warn("Could not read theme preset {}", preset.resource(), failed);
                }
            }
        }
        return new ThemeDocument();
    }

    public static Optional<Path> savePreset(String name) {
        String slug = name.trim().replaceAll("[\\\\/:*?\"<>|]", "").replaceAll("\\s+", " ");
        if (slug.isEmpty()) {
            return Optional.empty();
        }
        Path file = presetFolder().resolve(slug + ".txt");
        return write(file, draft.text()) ? Optional.of(file) : Optional.empty();
    }

    public static boolean deletePreset(Preset preset) {
        if (preset.file() == null) {
            return false;
        }
        return deleteQuietly(preset.file());
    }

    public static String suggestPresetName() {
        for (int i = 1; i < 1000; i++) {
            String name = String.format(Locale.ROOT, "My theme %d", i);
            if (!Files.exists(presetFolder().resolve(name + ".txt"))) {
                return name;
            }
        }
        return "My theme";
    }

    private static ThemeDocument read(Path file) {
        if (!Files.isRegularFile(file)) {
            return new ThemeDocument();
        }
        try {
            return ThemeDocument.parse(Files.readAllLines(file, StandardCharsets.UTF_8));
        } catch (IOException failed) {
            LOGGER.warn("Could not read the theme file {}", file, failed);
            return new ThemeDocument();
        }
    }

    private static boolean write(Path file, String text) {
        try {
            Files.createDirectories(file.getParent());
            if (text.isEmpty()) {
                Files.deleteIfExists(file);
            } else {
                Files.writeString(file, text, StandardCharsets.UTF_8);
            }
            return true;
        } catch (IOException failed) {
            LOGGER.warn("Could not write the theme file {}", file, failed);
            return false;
        }
    }

    private static boolean deleteQuietly(Path file) {
        try {
            return Files.deleteIfExists(file);
        } catch (IOException failed) {
            return false;
        }
    }
}
