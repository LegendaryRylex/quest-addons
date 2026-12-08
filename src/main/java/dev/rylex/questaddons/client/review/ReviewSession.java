package dev.rylex.questaddons.client.review;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public record ReviewSession(String id, double delay, boolean done, boolean local, List<Entry> quests) {
    public static final String CLIENT = "client";
    private static final Pattern ID = Pattern.compile("(?<![0-9A-Fa-f])#?([0-9A-Fa-f]{16})(?![0-9A-Fa-f])");

    public static final int PROTOCOL = 1;

    public record Entry(String quest, String chapter, String title) {}

    public static Optional<ReviewSession> parse(String json) {
        try {
            JsonElement root = JsonParser.parseString(json);
            if (!root.isJsonObject()) {
                return Optional.empty();
            }
            JsonObject object = root.getAsJsonObject();
            JsonElement protocol = object.get("protocol");
            JsonElement id = object.get("id");
            if (protocol == null || protocol.getAsInt() != PROTOCOL || id == null || id.isJsonNull()) {
                return Optional.empty();
            }
            List<Entry> entries = new ArrayList<>();
            JsonArray quests = object.getAsJsonArray("quests");
            if (quests != null) {
                for (JsonElement element : quests) {
                    JsonObject quest = element.getAsJsonObject();
                    entries.add(new Entry(text(quest, "quest"), text(quest, "chapter"), text(quest, "title")));
                }
            }
            JsonElement delay = object.get("delay");
            JsonElement done = object.get("done");
            return Optional.of(new ReviewSession(
                    id.getAsString(),
                    delay == null ? 2.0 : Math.max(0.0, delay.getAsDouble()),
                    done != null && done.getAsBoolean(),
                    CLIENT.equals(text(object, "source")),
                    List.copyOf(entries)));
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

    public static List<String> ids(String text) {
        List<String> ids = new ArrayList<>();
        Matcher matcher = ID.matcher(text);
        while (matcher.find()) {
            ids.add(matcher.group(1).toUpperCase(Locale.ROOT));
        }
        return ids;
    }

    private static String text(JsonObject object, String key) {
        JsonElement value = object.get(key);
        return value == null || value.isJsonNull() ? "" : value.getAsString();
    }
}
