package dev.rylex.questaddons.client;

import dev.ftb.mods.ftblibrary.client.gui.widget.ContextMenuItem;
import dev.ftb.mods.ftblibrary.client.gui.widget.Widget;
import dev.ftb.mods.ftblibrary.icon.Icon;
import dev.ftb.mods.ftblibrary.icon.Icons;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;

public final class CustomSnippetMenu {
    private CustomSnippetMenu() {}

    public static void open(Widget anchor, DescriptionEditor editor) {
        List<CustomSnippet> entries = CustomSnippetStore.entries();
        List<ContextMenuItem> items = new ArrayList<>();
        for (CustomSnippet snippet : entries) {
            items.add(new ContextMenuItem(
                    label(snippet), Icon.empty(), button -> editor.questaddons$addSnippet(snippet.text())));
        }
        if (!entries.isEmpty()) {
            items.add(ContextMenuItem.SEPARATOR);
        }
        items.add(new ContextMenuItem(
                Component.translatable("questaddons.gui.custom.add"),
                Icons.ADD,
                button -> editor.questaddons$newSnippet()));
        if (!entries.isEmpty()) {
            items.add(new ContextMenuItem(
                    Component.translatable("questaddons.gui.custom.remove"),
                    Icons.REMOVE,
                    button -> openRemoval(anchor)));
        }
        OptionMenu.openBelow(anchor, items);
    }

    private static void openRemoval(Widget anchor) {
        OptionMenu.openBelow(
                anchor,
                CustomSnippetStore.entries().stream()
                        .map(snippet -> new ContextMenuItem(
                                label(snippet), Icons.REMOVE, button -> CustomSnippetStore.remove(snippet)))
                        .toList());
    }

    private static Component label(CustomSnippet snippet) {
        SnippetBind bind = snippet.bind();
        return bind == null
                ? Component.literal(snippet.name())
                : Component.translatable(
                        "questaddons.gui.custom.entry_bound", snippet.name(), CustomSnippetStore.describe(bind));
    }
}
