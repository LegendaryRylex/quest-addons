package dev.rylex.questaddons;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import dev.rylex.questaddons.client.ComponentJsonRepair;
import dev.rylex.questaddons.client.ElementInsertion;
import dev.rylex.questaddons.client.LegacyLinks;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class LegacyLinksTest {
    private static final LegacyLinks.RecipeLookup LOOKUP =
            (category, recipe) -> recipe.equals("minecraft:diamond_block")
                    ? Optional.of(new LegacyLinks.Output("item", "minecraft:diamond_block"))
                    : Optional.empty();

    private static String migrate(String line, boolean expectOk) {
        JsonElement json = JsonParser.parseString(line);
        assertEquals(expectOk, LegacyLinks.migrate(json, LOOKUP));
        return json.toString();
    }

    @Test
    void itemHoverGainsARecipeClick() {
        assertEquals(
                "{\"translate\":\"item.minecraft.diamond\",\"hoverEvent\":{\"action\":\"show_item\",\"contents\":{\"id\":\"minecraft:diamond\",\"count\":1}},\"clickEvent\":{\"action\":\"open_url\",\"value\":\"recipe:id=minecraft:diamond&type=item\"}}",
                migrate(
                        "{\"translate\":\"item.minecraft.diamond\",\"hoverEvent\":{\"action\":\"show_item\",\"contents\":{\"id\":\"minecraft:diamond\",\"count\":1}}}",
                        true));
    }

    @Test
    void itemHoverWithAClickKeepsIt() {
        String line =
                "{\"text\":\"a\",\"hoverEvent\":{\"action\":\"show_item\",\"contents\":{\"id\":\"minecraft:diamond\"}},\"clickEvent\":{\"action\":\"run_command\",\"value\":\"/x\"}}";
        assertEquals(line, migrate(line, true));
    }

    @Test
    void fluidInsertionBecomesARecipeClick() {
        assertEquals(
                "[\"\",{\"translate\":\"fluid_type.minecraft.water\",\"clickEvent\":{\"action\":\"open_url\",\"value\":\"recipe:id=minecraft:water&type=fluid\"}}]",
                migrate(
                        "[\"\",{\"translate\":\"fluid_type.minecraft.water\",\"insertion\":\"questaddons:fluid/minecraft:water\"}]",
                        true));
    }

    @Test
    void jeiRecipeLinkUsesTheRecipeOutput() {
        assertEquals(
                "{\"text\":\"a\",\"clickEvent\":{\"action\":\"open_url\",\"value\":\"recipe:id=minecraft:diamond_block&type=item&recipe_type=minecraft:crafting&recipe_id=minecraft:diamond_block\"}}",
                migrate(
                        "{\"text\":\"a\",\"clickEvent\":{\"action\":\"open_url\",\"value\":\"jei:minecraft:crafting?recipe=minecraft:diamond_block\"}}",
                        true));
    }

    @Test
    void jeiOutputLinksNeedNoLookup() {
        assertEquals(
                "{\"text\":\"a\",\"clickEvent\":{\"action\":\"open_url\",\"value\":\"recipe:id=minecraft:lava&type=fluid&recipe_type=x:melting\"}}",
                migrate(
                        "{\"text\":\"a\",\"clickEvent\":{\"action\":\"open_url\",\"value\":\"jei:x:melting?output_fluid=minecraft:lava\"}}",
                        true));
    }

    @Test
    void unknownJeiRecipeIsReported() {
        migrate(
                "{\"text\":\"a\",\"clickEvent\":{\"action\":\"open_url\",\"value\":\"jei:minecraft:crafting?recipe=x:gone\"}}",
                false);
    }

    @Test
    void ftbCustomLinesAreNotTextComponents() {
        String item = "{\"ftb:custom\":\"item\",\"stack\":{\"id\":\"minecraft:diamond\",\"count\":1}}";
        assertTrue(ComponentJsonRepair.isCustomLine(item));
        assertTrue(ComponentJsonRepair.isCustomLine("{\"ftb:custom\":\"pagebreak\"}"));
        assertFalse(ComponentJsonRepair.looksLikeComponent(item));
        assertFalse(ComponentJsonRepair.isCustomLine("{\"text\":\"ftb:custom\"}"));
    }

    @Test
    void insertingOnACustomLineAddsANewLine() {
        String line = "{\"ftb:custom\":\"pagebreak\"}";
        assertEquals(
                line + "\n{\"text\": \"x\"}",
                ElementInsertion.insert(line, 3, 3, "{\"text\": \"x\"}", plain -> "PLAIN")
                        .text());
    }
}
