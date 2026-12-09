package dev.rylex.questaddons.client;

import dev.ftb.mods.ftblibrary.icon.Icon;
import dev.ftb.mods.ftblibrary.icon.Icons;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;

public enum DescriptionSnippet {
    NOTE("note", "&eNote&r: ", () -> Icons.INFO),
    TIP("tip", "&7&o", () -> Icons.CHAT);

    private final String name;
    private final String text;
    private final Supplier<Icon<?>> icon;

    DescriptionSnippet(String name, String text, Supplier<Icon<?>> icon) {
        this.name = name;
        this.text = text;
        this.icon = icon;
    }

    public String id() {
        return name;
    }

    public String text() {
        return text;
    }

    public Icon<?> icon() {
        return icon.get();
    }

    public Component title() {
        return Component.translatable(key());
    }

    public Component tooltip() {
        return Component.translatable(key() + ".tooltip");
    }

    private String key() {
        return "questaddons.gui.add_" + name;
    }
}
