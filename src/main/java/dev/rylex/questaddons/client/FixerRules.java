package dev.rylex.questaddons.client;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import dev.rylex.questaddons.QuestAddons;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.UnaryOperator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;
import net.neoforged.fml.loading.FMLPaths;
import org.slf4j.Logger;

public record FixerRules(
        List<Replacement> replacements, List<String> clickValueKeys, Set<String> recipeActions, List<String> problems) {

    private static final String REPLACEMENTS = "replacements";
    private static final String CLICK_VALUE_KEYS = "click_value_keys";
    private static final String RECIPE_ACTIONS = "recipe_actions";
    private static final String ADD = "add";
    private static final String REMOVE = "remove";
    private static final List<String> SHIPPED_CLICK_VALUE_KEYS =
            List.of("url", "command", "page", "path", "item", "id");
    private static final Set<String> SHIPPED_RECIPE_ACTIONS = Set.of("show_recipe", "show_recipes", "recipe");

    public static final FixerRules SHIPPED =
            new FixerRules(List.of(), SHIPPED_CLICK_VALUE_KEYS, SHIPPED_RECIPE_ACTIONS, List.of());

    public record Replacement(Pattern find, String replace) {
        String apply(String line) {
            return find.matcher(line).replaceAll(replace);
        }
    }

    public String replace(String line) {
        String out = line;
        for (Replacement replacement : replacements) {
            out = replacement.apply(out);
        }
        return out;
    }

    public FixerRules withoutReplacements() {
        return new FixerRules(List.of(), clickValueKeys, recipeActions, problems);
    }

    public static Path file() {
        return FMLPaths.CONFIGDIR.get().resolve(QuestAddons.MOD_ID).resolve("json_fixer.json");
    }

    public static void ensureFile() {
        Path file = file();
        if (Files.exists(file)) {
            return;
        }
        JsonObject root = new JsonObject();
        root.add(REPLACEMENTS, new JsonArray());
        root.add(CLICK_VALUE_KEYS, addRemove());
        root.add(RECIPE_ACTIONS, addRemove());
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(
                    file, new GsonBuilder().setPrettyPrinting().create().toJson(root) + "\n");
        } catch (IOException e) {
            Log.LOGGER.warn("Could not write the JSON Fixer rules file {}", file, e);
        }
    }

    public static FixerRules load() {
        Path file = file();
        if (!Files.isRegularFile(file)) {
            ensureFile();
            return SHIPPED;
        }
        try {
            return parse(Files.readString(file));
        } catch (IOException e) {
            return withProblems(List.of(e.getMessage()));
        }
    }

    public static FixerRules parse(String json) {
        JsonObject root;
        try {
            JsonElement parsed = JsonParser.parseString(json);
            if (parsed.isJsonNull()) {
                return SHIPPED;
            }
            root = parsed.getAsJsonObject();
        } catch (RuntimeException e) {
            return withProblems(List.of("not a JSON object: " + e.getMessage()));
        }
        List<String> problems = new ArrayList<>();
        List<Replacement> replacements = replacements(root, problems);
        List<String> keys =
                new ArrayList<>(adjusted(root, CLICK_VALUE_KEYS, SHIPPED_CLICK_VALUE_KEYS, s -> s, problems));
        Set<String> actions = new LinkedHashSet<>(
                adjusted(root, RECIPE_ACTIONS, SHIPPED_RECIPE_ACTIONS, s -> s.toLowerCase(Locale.ROOT), problems));
        return new FixerRules(List.copyOf(replacements), List.copyOf(keys), Set.copyOf(actions), List.copyOf(problems));
    }

    private static FixerRules withProblems(List<String> problems) {
        return new FixerRules(List.of(), SHIPPED_CLICK_VALUE_KEYS, SHIPPED_RECIPE_ACTIONS, problems);
    }

    private static JsonObject addRemove() {
        JsonObject out = new JsonObject();
        out.add(ADD, new JsonArray());
        out.add(REMOVE, new JsonArray());
        return out;
    }

    private static List<Replacement> replacements(JsonObject root, List<String> problems) {
        List<Replacement> out = new ArrayList<>();
        if (!root.has(REPLACEMENTS)) {
            return out;
        }
        if (!root.get(REPLACEMENTS).isJsonArray()) {
            problems.add(REPLACEMENTS + " must be a list");
            return out;
        }
        JsonArray list = root.getAsJsonArray(REPLACEMENTS);
        for (int i = 0; i < list.size(); i++) {
            String where = REPLACEMENTS + " #" + (i + 1);
            if (!list.get(i).isJsonObject()) {
                problems.add(where + " must be an object with find and replace");
                continue;
            }
            JsonObject rule = list.get(i).getAsJsonObject();
            String find = string(rule, "find");
            String replace = string(rule, "replace");
            if (find == null || find.isEmpty() || replace == null) {
                problems.add(where + " needs a non-empty find and a replace");
                continue;
            }
            boolean regex = rule.has("regex")
                    && rule.get("regex").isJsonPrimitive()
                    && rule.get("regex").getAsBoolean();
            try {
                out.add(
                        regex
                                ? new Replacement(Pattern.compile(find), replace)
                                : new Replacement(
                                        Pattern.compile(Pattern.quote(find)), Matcher.quoteReplacement(replace)));
            } catch (PatternSyntaxException e) {
                problems.add(where + " has a bad regex: " + e.getDescription());
            }
        }
        return out;
    }

    private static List<String> adjusted(
            JsonObject root,
            String section,
            Iterable<String> shipped,
            UnaryOperator<String> normal,
            List<String> problems) {
        Set<String> out = new LinkedHashSet<>();
        shipped.forEach(out::add);
        if (!root.has(section)) {
            return List.copyOf(out);
        }
        if (!root.get(section).isJsonObject()) {
            problems.add(section + " must be an object with add and remove lists");
            return List.copyOf(out);
        }
        JsonObject lists = root.getAsJsonObject(section);
        strings(lists, section, REMOVE, problems).stream().map(normal).forEach(out::remove);
        strings(lists, section, ADD, problems).stream().map(normal).forEach(out::add);
        return List.copyOf(out);
    }

    private static List<String> strings(JsonObject lists, String section, String key, List<String> problems) {
        if (!lists.has(key)) {
            return List.of();
        }
        if (!lists.get(key).isJsonArray()) {
            problems.add(section + "." + key + " must be a list");
            return List.of();
        }
        List<String> out = new ArrayList<>();
        lists.getAsJsonArray(key).forEach(element -> {
            if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()) {
                out.add(element.getAsString());
            } else {
                problems.add(section + "." + key + " holds a non-text entry " + element);
            }
        });
        return out;
    }

    private static String string(JsonObject rule, String key) {
        return rule.has(key) && rule.get(key).isJsonPrimitive() ? rule.get(key).getAsString() : null;
    }

    private static final class Log {
        private static final Logger LOGGER = LogUtils.getLogger();
    }
}
