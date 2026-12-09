package dev.rylex.questaddons;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.rylex.questaddons.client.LinkHover;
import org.junit.jupiter.api.Test;

class LinkHoverTest {
    private static final String LINK = "{ \"text\": \"&2Matter Drive&r\", \"underlined\": true, \"click_event\": "
            + "{ \"action\": \"custom\", \"id\": \"%s\", \"payload\": %s } }";

    private static JsonObject hovered(String id, String payload) {
        return JsonParser.parseString(LinkHover.withHover(LINK.formatted(id, payload), key -> key))
                .getAsJsonObject();
    }

    private static String hoverText(JsonObject element) {
        return element.getAsJsonObject("hover_event").get("value").getAsString();
    }

    @Test
    void questLinkGetsGoToQuest() {
        JsonObject element = hovered("ftbquests:link", "{\"quest_id\":\"0123456789ABCDEF\",\"page\":1}");
        assertEquals(
                "show_text",
                element.getAsJsonObject("hover_event").get("action").getAsString());
        assertEquals("questaddons.gui.go_to_quest", hoverText(element));
        assertEquals("&2Matter Drive&r", element.get("text").getAsString());
    }

    @Test
    void docsLinksGetTheirOwnHover() {
        assertEquals(
                "questaddons.gui.go_to_guideme",
                hoverText(hovered("ftbquests:docs", "{\"location\":\"guideme,a:b,a:c\"}")));
        assertEquals(
                "questaddons.gui.go_to_patchouli",
                hoverText(hovered("ftbquests:docs", "{\"location\":\"patchouli,a:b,a:c\"}")));
    }

    @Test
    void otherLinksAndExistingHoverAreLeftAlone() {
        assertFalse(
                hovered("ftbquests:docs", "{\"location\":\"ftbquests/intro\"}").has("hover_event"));
        String withHover = "{\"text\":\"a\",\"click_event\":{\"action\":\"custom\",\"id\":\"ftbquests:link\","
                + "\"payload\":{\"quest_id\":\"1\",\"page\":1}},"
                + "\"hover_event\":{\"action\":\"show_text\",\"value\":\"Mine\"}}";
        assertEquals(withHover, LinkHover.withHover(withHover, key -> key));
        assertEquals("not json {", LinkHover.withHover("not json {", key -> key));
    }
}
