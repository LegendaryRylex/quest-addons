package dev.rylex.questaddons.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.Optional;
import java.util.function.UnaryOperator;

public final class LinkHover {
    private static final String CLICK_EVENT = "clickEvent";
    private static final String HOVER_EVENT = "hoverEvent";
    private static final String CHANGE_PAGE = "change_page";
    private static final String OPEN_URL = "open_url";
    private static final String GUIDEME_PREFIX = "docs:guideme,";
    private static final String PATCHOULI_PREFIX = "docs:patchouli,";

    private LinkHover() {}

    public static Optional<String> key(String action, String value) {
        if (CHANGE_PAGE.equals(action)) {
            return Optional.of("questaddons.gui.go_to_quest");
        }
        if (OPEN_URL.equals(action) && value.startsWith(GUIDEME_PREFIX)) {
            return Optional.of("questaddons.gui.go_to_guideme");
        }
        if (OPEN_URL.equals(action) && value.startsWith(PATCHOULI_PREFIX)) {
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
                    || !click.has("value")) {
                return element;
            }
            return key(click.get("action").getAsString(), click.get("value").getAsString())
                    .map(key -> {
                        JsonObject hover = new JsonObject();
                        hover.addProperty("action", "show_text");
                        hover.addProperty("contents", translate.apply(key));
                        object.add(HOVER_EVENT, hover);
                        return JsonSpacing.spaced(object.toString());
                    })
                    .orElse(element);
        } catch (RuntimeException e) {
            return element;
        }
    }
}
