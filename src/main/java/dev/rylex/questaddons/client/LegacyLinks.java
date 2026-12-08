package dev.rylex.questaddons.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

public final class LegacyLinks {
    private static final String FLUID_INSERTION = "questaddons:fluid/";
    private static final String JEI = "jei:";
    private static final String CLICK_EVENT = "clickEvent";
    private static final String HOVER_EVENT = "hoverEvent";
    private static final String INSERTION = "insertion";
    private static final String ACTION = "action";
    private static final String VALUE = "value";
    private static final String OPEN_URL = "open_url";
    private static final String ITEM = "item";
    private static final String FLUID = "fluid";

    private LegacyLinks() {}

    public record Output(String type, String id) {}

    @FunctionalInterface
    public interface RecipeLookup {
        Optional<Output> output(String category, String recipeId);
    }

    /** Returns false when a JEI recipe link is left that FTB Quests cannot open. */
    public static boolean migrate(JsonElement json, RecipeLookup lookup) {
        boolean ok = true;
        if (json.isJsonArray()) {
            for (JsonElement element : json.getAsJsonArray()) {
                ok &= migrate(element, lookup);
            }
        } else if (json.isJsonObject()) {
            JsonObject object = json.getAsJsonObject();
            ok = migrateObject(object, lookup);
            for (Map.Entry<String, JsonElement> entry : object.entrySet()) {
                ok &= migrate(entry.getValue(), lookup);
            }
        }
        return ok;
    }

    private static boolean migrateObject(JsonObject object, RecipeLookup lookup) {
        string(object, INSERTION)
                .filter(insertion -> insertion.startsWith(FLUID_INSERTION))
                .ifPresent(insertion -> {
                    object.remove(INSERTION);
                    if (!object.has(CLICK_EVENT)) {
                        object.add(
                                CLICK_EVENT,
                                click(RecipeLinks.link(
                                        RecipeLinks.FLUID, insertion.substring(FLUID_INSERTION.length()))));
                    }
                });
        if (!object.has(CLICK_EVENT)) {
            itemHover(object).ifPresent(id -> object.add(CLICK_EVENT, click(RecipeLinks.link(RecipeLinks.ITEM, id))));
            return true;
        }
        if (!(object.get(CLICK_EVENT) instanceof JsonObject event)
                || !string(event, ACTION).filter(OPEN_URL::equals).isPresent()) {
            return true;
        }
        Optional<String> value = string(event, VALUE);
        if (value.isEmpty()) {
            return true;
        }
        Optional<String> converted;
        if (value.get().startsWith(JEI)) {
            converted = jei(value.get(), lookup);
        } else if (RecipeLinks.isRecipeLink(value.get())) {
            converted = RecipeLinks.canonical(value.get(), itemHover(object));
        } else {
            return true;
        }
        converted.ifPresent(link -> event.addProperty(VALUE, link));
        return converted.isPresent();
    }

    static Optional<String> jei(String link, RecipeLookup lookup) {
        String body = link.substring(JEI.length());
        int query = body.indexOf('?');
        if (query < 0) {
            return Optional.empty();
        }
        String category = body.substring(0, query);
        Map<String, String> params = Arrays.stream(body.substring(query + 1).split("&"))
                .map(pair -> pair.split("=", 2))
                .filter(pair -> pair.length == 2)
                .collect(Collectors.toMap(pair -> pair[0], pair -> pair[1], (first, second) -> first));
        String recipe = params.get("recipe");
        Optional<Output> output = recipe != null
                ? lookup.output(category, recipe)
                : Optional.ofNullable(params.get("output"))
                        .map(id -> new Output(ITEM, id))
                        .or(() ->
                                Optional.ofNullable(params.get("output_fluid")).map(id -> new Output(FLUID, id)));
        return output.map(found -> RecipeLinks.link(found.type(), found.id(), category, recipe != null ? recipe : ""));
    }

    private static Optional<String> itemHover(JsonObject object) {
        if (!(object.get(HOVER_EVENT) instanceof JsonObject hover)
                || !string(hover, ACTION).filter("show_item"::equals).isPresent()) {
            return Optional.empty();
        }
        JsonElement contents = hover.get("contents");
        if (contents instanceof JsonObject stack) {
            return string(stack, "id");
        }
        return contents != null
                        && contents.isJsonPrimitive()
                        && contents.getAsJsonPrimitive().isString()
                ? Optional.of(contents.getAsString())
                : Optional.empty();
    }

    private static JsonObject click(String value) {
        JsonObject click = new JsonObject();
        click.addProperty(ACTION, OPEN_URL);
        click.addProperty(VALUE, value);
        return click;
    }

    private static Optional<String> string(JsonObject object, String key) {
        JsonElement value = object.get(key);
        return value != null
                        && value.isJsonPrimitive()
                        && value.getAsJsonPrimitive().isString()
                ? Optional.of(value.getAsString())
                : Optional.empty();
    }
}
