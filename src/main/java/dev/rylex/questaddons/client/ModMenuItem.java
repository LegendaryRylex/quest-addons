package dev.rylex.questaddons.client;

import dev.ftb.mods.ftblibrary.client.gui.widget.Button;
import dev.ftb.mods.ftblibrary.client.gui.widget.ContextMenuItem;
import dev.ftb.mods.ftblibrary.icon.Icon;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.minecraft.network.chat.Component;
import net.neoforged.fml.ModList;

public class ModMenuItem extends ContextMenuItem {
    private final List<String> modKeys;

    public ModMenuItem(Component title, Icon<?> icon, Consumer<Button> callback, List<String> modIds) {
        super(title, icon, callback);
        this.modKeys = modIds.stream().flatMap(ModMenuItem::keys).distinct().toList();
    }

    public ModMenuItem(Component title, Icon<?> icon, Consumer<Button> callback, String modId) {
        this(title, icon, callback, List.of(modId));
    }

    public List<String> modKeys() {
        return modKeys;
    }

    private static Stream<String> keys(String modId) {
        String name = ModList.get()
                .getModContainerById(modId)
                .map(container -> container.getModInfo().getDisplayName())
                .orElse(modId);
        return Stream.of(modId.toLowerCase(Locale.ROOT), MenuSearch.squash(name));
    }
}
