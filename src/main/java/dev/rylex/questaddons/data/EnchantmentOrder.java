package dev.rylex.questaddons.data;

import de.marhali.json5.Json5Array;
import de.marhali.json5.Json5Element;
import de.marhali.json5.Json5Object;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

public final class EnchantmentOrder {
    private static final Set<String> COMPONENTS = Set.of("minecraft:enchantments", "minecraft:stored_enchantments");

    private EnchantmentOrder() {}

    public static void sort(Json5Element element) {
        if (element instanceof Json5Array array) {
            array.forEach(EnchantmentOrder::sort);
        } else if (element instanceof Json5Object object) {
            for (Map.Entry<String, Json5Element> entry : object.entrySet()) {
                if (COMPONENTS.contains(entry.getKey()) && entry.getValue() instanceof Json5Object levels) {
                    sortKeys(levels);
                } else {
                    sort(entry.getValue());
                }
            }
        }
    }

    private static void sortKeys(Json5Object object) {
        for (String key : new TreeSet<>(object.keySet())) {
            object.add(key, object.remove(key));
        }
    }
}
