package dev.rylex.questaddons;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.rylex.questaddons.client.LinkHover;
import org.junit.jupiter.api.Test;

class LinkHoverTest {
    private static final String LINK =
            "{ \"text\": \"%s\", \"underlined\": true, \"clickEvent\": { \"action\": \"%s\", \"value\": \"%s\" } }";

    private static JsonObject hovered(String action, String value) {
        return JsonParser.parseString(
                        LinkHover.withHover(LINK.formatted("&2Matter Drive&r", action, value), key -> key))
                .getAsJsonObject();
    }

    private static String hoverText(JsonObject element) {
        return element.getAsJsonObject("hoverEvent").get("contents").getAsString();
    }

    @Test
    void questLinkGetsGoToQuest() {
        JsonObject element = hovered("change_page", "0123456789ABCDEF");
        assertEquals(
                "show_text", element.getAsJsonObject("hoverEvent").get("action").getAsString());
        assertEquals("questaddons.gui.go_to_quest", hoverText(element));
        assertEquals("&2Matter Drive&r", element.get("text").getAsString());
    }

    @Test
    void docsLinksGetTheirOwnHover() {
        assertEquals("questaddons.gui.go_to_guideme", hoverText(hovered("open_url", "docs:guideme,a:b,a:c")));
        assertEquals("questaddons.gui.go_to_patchouli", hoverText(hovered("open_url", "docs:patchouli,a:b,a:c")));
    }

    @Test
    void plainUrlAndExistingHoverAreLeftAlone() {
        assertFalse(hovered("open_url", "https://example.com").has("hoverEvent"));
        String withHover = "{\"text\":\"a\",\"clickEvent\":{\"action\":\"change_page\",\"value\":\"1\"},"
                + "\"hoverEvent\":{\"action\":\"show_text\",\"contents\":\"Mine\"}}";
        assertEquals(withHover, LinkHover.withHover(withHover, key -> key));
        assertTrue(LinkHover.withHover("not json {", key -> key).equals("not json {"));
    }
}
