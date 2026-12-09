package dev.rylex.questaddons.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.Optional;
import java.util.function.UnaryOperator;

public final class LinkHover {
    private static final String CLICK_EVENT = "click_event";
    private static final String HOVER_EVENT = "hover_event";
    private static final String CUSTOM = "custom";
    private static final String QUEST_LINK = "ftbquests:link";
    private static final String OPEN_DOCS = "ftbquests:docs";
    private static final String LOCATION = "location";
    private static final String GUIDEME_PREFIX = "guideme,";
    private static final String PATCHOULI_PREFIX = "patchouli,";

    private LinkHover() {}

    public static Optional<String> key(String id, String location) {
        if (QUEST_LINK.equals(id)) {
            return Optional.of("questaddons.gui.go_to_quest");
        }
        if (OPEN_DOCS.equals(id) && location.startsWith(GUIDEME_PREFIX)) {
            return Optional.of("questaddons.gui.go_to_guideme");
        }
        if (OPEN_DOCS.equals(id) && location.startsWith(PATCHOULI_PREFIX)) {
            return Optional.of("questaddons.gui.go_to_patchouli");
        }
        return Optional.empty();
    }

    public static String withHover(String element, UnaryOperator<String> translate) {
        try {
            JsonElement parsed = JsonParser.parseString(element);
            if (!(parsed instanceof JsonObject object)
                    || object.has(HOVER_EVENT)
                    || !(object.get(CLICK_EVENT) instanceof JsonObject click)
                    || !click.has("action")
                    || !click.has("id")
                    || !CUSTOM.equals(click.get("action").getAsString())) {
                return element;
            }
            String location = click.get("payload") instanceof JsonObject payload && payload.has(LOCATION)
                    ? payload.get(LOCATION).getAsString()
                    : "";
            return key(click.get("id").getAsString(), location)
                    .map(key -> {
                        JsonObject hover = new JsonObject();
                        hover.addProperty("action", "show_text");
                        hover.addProperty("value", translate.apply(key));
                        object.add(HOVER_EVENT, hover);
                        return JsonSpacing.spaced(object.toString());
                    })
                    .orElse(element);
        } catch (RuntimeException e) {
            return element;
        }
    }
}
