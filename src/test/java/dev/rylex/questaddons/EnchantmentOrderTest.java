package dev.rylex.questaddons;

import static org.junit.jupiter.api.Assertions.assertEquals;

import de.marhali.json5.Json5Array;
import de.marhali.json5.Json5Object;
import dev.rylex.questaddons.data.EnchantmentOrder;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class EnchantmentOrderTest {

    @ParameterizedTest
    @ValueSource(strings = {"minecraft:enchantments", "minecraft:stored_enchantments"})
    void sortsLevelsById(String component) {
        Json5Object components = components(component);
        EnchantmentOrder.sort(components);
        Json5Object levels = components.get(component).getAsJson5Object();
        assertEquals(List.of("minecraft:mending", "minecraft:sharpness", "minecraft:unbreaking"), keys(levels));
        assertEquals(1, levels.get("minecraft:mending").getAsInt());
        assertEquals(5, levels.get("minecraft:sharpness").getAsInt());
        assertEquals(3, levels.get("minecraft:unbreaking").getAsInt());
    }

    @Test
    void reachesItemsInsideArraysAndObjects() {
        Json5Object components = components("minecraft:enchantments");
        Json5Object item = new Json5Object();
        item.add("components", components);
        Json5Array tasks = new Json5Array();
        tasks.add(item);
        Json5Object quest = new Json5Object();
        quest.add("tasks", tasks);
        EnchantmentOrder.sort(quest);
        assertEquals(
                List.of("minecraft:mending", "minecraft:sharpness", "minecraft:unbreaking"),
                keys(components.get("minecraft:enchantments").getAsJson5Object()));
    }

    @Test
    void leavesEveryOtherKeyInPlace() {
        Json5Object components = components("minecraft:enchantments");
        components.addProperty("minecraft:custom_name", "Kept");
        components.add("example:levels", levels());
        EnchantmentOrder.sort(components);
        assertEquals(
                List.of("minecraft:repair_cost", "minecraft:enchantments", "minecraft:custom_name", "example:levels"),
                keys(components));
        assertEquals(
                List.of("minecraft:unbreaking", "minecraft:sharpness", "minecraft:mending"),
                keys(components.get("example:levels").getAsJson5Object()));
    }

    private static Json5Object components(String component) {
        Json5Object components = new Json5Object();
        components.addProperty("minecraft:repair_cost", 3);
        components.add(component, levels());
        return components;
    }

    private static Json5Object levels() {
        Json5Object levels = new Json5Object();
        levels.addProperty("minecraft:unbreaking", 3);
        levels.addProperty("minecraft:sharpness", 5);
        levels.addProperty("minecraft:mending", 1);
        return levels;
    }

    private static List<String> keys(Json5Object object) {
        return List.copyOf(object.keySet());
    }
}
