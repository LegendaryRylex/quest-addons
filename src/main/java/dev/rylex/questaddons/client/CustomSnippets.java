package dev.rylex.questaddons.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;
import org.jetbrains.annotations.Nullable;

public final class CustomSnippets {
    public static final int NAME_LENGTH = 24;

    public static final List<CustomSnippet> SEEDED = List.of(
            new CustomSnippet("Note", "&eNote&r: ", new SnippetBind("key.keyboard.n", false, false, true)),
            new CustomSnippet("Tip", "&7&o", new SnippetBind("key.keyboard.period", false, false, true)));

    private static final Gson GSON =
            new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final Pattern FORMAT_CODE = Pattern.compile("(?<!\\\\)&(#[0-9a-fA-F]{6}|[0-9a-fk-orA-FK-OR])");

    private static final String ENTRIES = "entries";
    private static final String NAME = "name";
    private static final String TEXT = "text";
    private static final String KEY = "key";
    private static final String MODIFIERS = "modifiers";
    private static final String CTRL = "ctrl";
    private static final String SHIFT = "shift";
    private static final String ALT = "alt";

    public enum BindProblem {
        NEEDS_MODIFIER,
        RESERVED,
        TAKEN
    }

    public record Loaded(
            List<CustomSnippet> entries, @Nullable Exception failure) {
        public boolean unreadable() {
            return failure != null;
        }
    }

    private CustomSnippets() {}

    public static Loaded load(Path file) {
        try {
            if (Files.notExists(file)) {
                save(file, SEEDED);
                return new Loaded(SEEDED, null);
            }
            return new Loaded(parse(Files.readString(file)), null);
        } catch (IOException | JsonParseException e) {
            return new Loaded(List.of(), e);
        }
    }

    public static void save(Path file, List<CustomSnippet> entries) throws IOException {
        Files.createDirectories(file.getParent());
        Files.writeString(file, toJson(entries));
    }

    public static List<CustomSnippet> parse(String json) {
        JsonElement root = JsonParser.parseString(json);
        if (!root.isJsonObject()) {
            throw new JsonParseException("not a JSON object");
        }
        JsonElement list = root.getAsJsonObject().get(ENTRIES);
        if (list == null || !list.isJsonArray()) {
            throw new JsonParseException(ENTRIES + " must be a list");
        }
        List<CustomSnippet> out = new ArrayList<>();
        for (JsonElement element : list.getAsJsonArray()) {
            out.add(entry(element));
        }
        return List.copyOf(out);
    }

    public static String toJson(List<CustomSnippet> entries) {
        JsonArray list = new JsonArray();
        for (CustomSnippet snippet : entries) {
            JsonObject entry = new JsonObject();
            entry.addProperty(NAME, snippet.name());
            entry.addProperty(TEXT, snippet.text());
            SnippetBind bind = snippet.bind();
            if (bind != null) {
                entry.addProperty(KEY, bind.key());
                JsonArray modifiers = new JsonArray();
                if (bind.ctrl()) {
                    modifiers.add(CTRL);
                }
                if (bind.shift()) {
                    modifiers.add(SHIFT);
                }
                if (bind.alt()) {
                    modifiers.add(ALT);
                }
                if (!modifiers.isEmpty()) {
                    entry.add(MODIFIERS, modifiers);
                }
            }
            list.add(entry);
        }
        JsonObject root = new JsonObject();
        root.add(ENTRIES, list);
        return GSON.toJson(root) + "\n";
    }

    public static List<ReservedBind> editorShortcuts(boolean mac) {
        List<ReservedBind> out = new ArrayList<>();
        for (char letter : "acvxzy".toCharArray()) {
            out.add(ReservedBind.exactly(letterKey(letter), true, false, false));
        }
        out.add(ReservedBind.exactly(letterKey('z'), true, true, false));
        for (char letter : "biusrpmtflhqj".toCharArray()) {
            out.add(ReservedBind.atLeast(letterKey(letter), mac, false, !mac));
        }
        out.add(ReservedBind.atLeast(letterKey('z'), true, false, false));
        out.add(ReservedBind.atLeast("key.keyboard.enter", false, true, false));
        out.add(ReservedBind.atLeast("key.keyboard.escape", false, false, false));
        return List.copyOf(out);
    }

    public static boolean reserved(List<ReservedBind> reserved, SnippetBind bind) {
        return reserved.stream().anyMatch(taken -> taken.covers(bind));
    }

    public static Optional<CustomSnippet> match(
            List<CustomSnippet> entries, List<ReservedBind> reserved, SnippetBind pressed) {
        if (reserved(reserved, pressed)) {
            return Optional.empty();
        }
        return entries.stream()
                .filter(snippet -> snippet.bind() != null && snippet.bind().matches(pressed))
                .findFirst();
    }

    public static Optional<CustomSnippet> holder(List<CustomSnippet> entries, SnippetBind bind) {
        return entries.stream().filter(snippet -> bind.equals(snippet.bind())).findFirst();
    }

    public static Optional<BindProblem> bindProblem(
            List<CustomSnippet> entries, List<ReservedBind> reserved, @Nullable SnippetBind bind) {
        if (bind == null) {
            return Optional.empty();
        }
        if (!bind.allowed()) {
            return Optional.of(BindProblem.NEEDS_MODIFIER);
        }
        if (reserved(reserved, bind)) {
            return Optional.of(BindProblem.RESERVED);
        }
        return holder(entries, bind).map(taken -> BindProblem.TAKEN);
    }

    public static String defaultName(String text) {
        String plain =
                FORMAT_CODE.matcher(text).replaceAll("").replaceAll("\\s+", " ").strip();
        if (plain.length() <= NAME_LENGTH) {
            return plain;
        }
        int end = Character.isHighSurrogate(plain.charAt(NAME_LENGTH - 1)) ? NAME_LENGTH - 1 : NAME_LENGTH;
        return plain.substring(0, end).strip();
    }

    private static String letterKey(char letter) {
        return "key.keyboard." + letter;
    }

    private static CustomSnippet entry(JsonElement element) {
        if (!element.isJsonObject()) {
            throw new JsonParseException("an entry must be an object");
        }
        JsonObject entry = element.getAsJsonObject();
        String name = string(entry.get(NAME), NAME);
        String text = string(entry.get(TEXT), TEXT);
        if (name.isBlank() || text.isEmpty()) {
            throw new JsonParseException("an entry needs a name and a text");
        }
        return new CustomSnippet(name, text, bind(entry));
    }

    private static @Nullable SnippetBind bind(JsonObject entry) {
        boolean ctrl = false;
        boolean shift = false;
        boolean alt = false;
        JsonElement modifiers = entry.get(MODIFIERS);
        if (modifiers != null) {
            if (!modifiers.isJsonArray()) {
                throw new JsonParseException(MODIFIERS + " must be a list");
            }
            for (JsonElement modifier : modifiers.getAsJsonArray()) {
                switch (string(modifier, MODIFIERS)) {
                    case CTRL -> ctrl = true;
                    case SHIFT -> shift = true;
                    case ALT -> alt = true;
                    default -> throw new JsonParseException("unknown modifier " + modifier);
                }
            }
        }
        JsonElement key = entry.get(KEY);
        return key == null ? null : new SnippetBind(string(key, KEY), ctrl, shift, alt);
    }

    private static String string(@Nullable JsonElement element, String what) {
        if (element == null
                || !element.isJsonPrimitive()
                || !element.getAsJsonPrimitive().isString()) {
            throw new JsonParseException(what + " must be text");
        }
        return element.getAsString();
    }
}
