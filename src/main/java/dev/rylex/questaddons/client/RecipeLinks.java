package dev.rylex.questaddons.client;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

public final class RecipeLinks {
    public static final String SCHEME = "recipe:";
    public static final String ITEM = "item";
    public static final String FLUID = "fluid";
    public static final String ID = "id";
    public static final String TYPE = "type";
    public static final String RECIPE_TYPE = "recipe_type";
    public static final String RECIPE_ID = "recipe_id";
    private static final Pattern RESOURCE_ID = Pattern.compile("([a-z0-9_.-]+:)?[a-z0-9_./-]+");
    private static final Map<String, String> KEYS = Map.of(
            "id", ID,
            "type", TYPE,
            "recipetype", RECIPE_TYPE,
            "category", RECIPE_TYPE,
            "recipeid", RECIPE_ID,
            "recipe", RECIPE_ID);

    private RecipeLinks() {}

    public static boolean isRecipeLink(String value) {
        return value.strip().regionMatches(true, 0, SCHEME, 0, SCHEME.length());
    }

    public static String link(String type, String id) {
        return SCHEME + ID + "=" + id + "&" + TYPE + "=" + type;
    }

    public static String link(String type, String id, String recipeType, String recipeId) {
        StringBuilder out = new StringBuilder(link(type, id));
        if (!recipeType.isEmpty()) {
            out.append('&').append(RECIPE_TYPE).append('=').append(recipeType);
        }
        if (!recipeId.isEmpty()) {
            out.append('&').append(RECIPE_ID).append('=').append(recipeId);
        }
        return out.toString();
    }

    /** Parses as FTB Quests' {@code ImageClickAction.showRecipes} does, empty where its Guava splitter throws. */
    public static Optional<Map<String, String>> read(String value) {
        if (!value.startsWith(SCHEME)) {
            return Optional.empty();
        }
        String body = value.substring(SCHEME.length());
        if (body.indexOf('&') < 0) {
            body = ID + "=" + body;
        }
        Map<String, String> params = new LinkedHashMap<>();
        for (String chunk : body.split("&", -1)) {
            String[] pair = chunk.split("=", -1);
            if (pair.length != 2 || params.putIfAbsent(pair[0], pair[1]) != null) {
                return Optional.empty();
            }
        }
        return Optional.of(params);
    }

    public static Optional<String> canonical(String value, Optional<String> hoverItem) {
        String body = value.strip().substring(SCHEME.length()).strip();
        Map<String, String> params = new LinkedHashMap<>();
        for (String chunk : body.split("&")) {
            String piece = chunk.strip();
            if (piece.isEmpty()) {
                continue;
            }
            int separator = piece.indexOf('=');
            if (separator < 0) {
                if (params.putIfAbsent(ID, piece) != null) {
                    return Optional.empty();
                }
                continue;
            }
            String key = piece.substring(0, separator)
                    .strip()
                    .toLowerCase(Locale.ROOT)
                    .replace("_", "")
                    .replace("-", "");
            String found = piece.substring(separator + 1).strip();
            if (key.equals(ITEM) || key.equals(FLUID)) {
                params.putIfAbsent(TYPE, key);
                params.putIfAbsent(ID, found);
            } else if (KEYS.containsKey(key)) {
                params.putIfAbsent(KEYS.get(key), found);
            }
        }
        Optional<String> type = type(params.getOrDefault(TYPE, ITEM));
        if (type.isEmpty()) {
            return Optional.empty();
        }
        Optional<String> id = Optional.ofNullable(params.get(ID))
                .map(RecipeLinks::lower)
                .filter(found -> !found.isEmpty())
                .or(() -> type.get().equals(ITEM) ? hoverItem.map(RecipeLinks::lower) : Optional.empty());
        String recipeType = lower(params.getOrDefault(RECIPE_TYPE, ""));
        String recipeId = lower(params.getOrDefault(RECIPE_ID, ""));
        if (id.isEmpty()
                || !RESOURCE_ID.matcher(id.get()).matches()
                || !(recipeType.isEmpty() || RESOURCE_ID.matcher(recipeType).matches())
                || !(recipeId.isEmpty() || RESOURCE_ID.matcher(recipeId).matches())) {
            return Optional.empty();
        }
        return Optional.of(link(type.get(), id.get(), recipeType, recipeId));
    }

    private static Optional<String> type(String raw) {
        String type = lower(raw);
        if (type.endsWith("s")) {
            type = type.substring(0, type.length() - 1);
        }
        return type.equals(ITEM) || type.equals(FLUID) ? Optional.of(type) : Optional.empty();
    }

    private static String lower(String value) {
        return value.strip().toLowerCase(Locale.ROOT);
    }
}
