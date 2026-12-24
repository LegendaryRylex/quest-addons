package dev.rylex.questaddons.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.logging.LogUtils;
import dev.ftb.mods.ftblibrary.client.gui.input.Key;
import dev.ftb.mods.ftblibrary.icon.Icons;
import dev.ftb.mods.ftbquests.client.gui.CustomToast;
import dev.rylex.questaddons.QuestAddons;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.InputQuirks;
import net.minecraft.network.chat.Component;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.settings.KeyModifier;
import org.slf4j.Logger;

public final class CustomSnippetStore {
    private static final Logger LOGGER = LogUtils.getLogger();

    private static List<CustomSnippet> entries = List.of();
    private static boolean unreadable;

    private CustomSnippetStore() {}

    public static void load() {
        CustomSnippets.Loaded loaded = CustomSnippets.load(file());
        entries = loaded.entries();
        unreadable = loaded.unreadable();
        if (unreadable) {
            LOGGER.warn("Could not read the custom entries file {}, leaving it as it is", file(), loaded.failure());
        }
    }

    public static List<CustomSnippet> entries() {
        return entries;
    }

    public static boolean writable() {
        if (unreadable) {
            warn("questaddons.gui.custom.unreadable");
        }
        return !unreadable;
    }

    public static void add(CustomSnippet snippet) {
        List<CustomSnippet> changed = new ArrayList<>(entries);
        changed.add(snippet);
        replace(changed);
    }

    public static void remove(CustomSnippet snippet) {
        List<CustomSnippet> changed = new ArrayList<>(entries);
        changed.remove(snippet);
        replace(changed);
    }

    public static SnippetBind pressed(Key key) {
        Minecraft minecraft = Minecraft.getInstance();
        return new SnippetBind(
                key.getInputMapping().getName(),
                minecraft.hasControlDown(),
                minecraft.hasShiftDown(),
                minecraft.hasAltDown());
    }

    public static List<ReservedBind> reserved() {
        List<ReservedBind> out = new ArrayList<>(CustomSnippets.editorShortcuts(InputQuirks.ON_OSX));
        QuestAddonsKeys.editorKeys()
                .filter(mapping -> !mapping.isUnbound())
                .forEach(mapping -> out.add(reservedBy(mapping)));
        return out;
    }

    public static Optional<CustomSnippet> match(Key key) {
        return CustomSnippets.match(entries, reserved(), pressed(key));
    }

    public static Component describe(SnippetBind bind) {
        InputConstants.Key key;
        try {
            key = InputConstants.getKey(bind.key());
        } catch (IllegalArgumentException e) {
            return Component.literal(bind.key());
        }
        Component name = key.getDisplayName();
        if (bind.alt()) {
            name = combined(KeyModifier.ALT, key, name);
        }
        if (bind.shift()) {
            name = combined(KeyModifier.SHIFT, key, name);
        }
        if (bind.ctrl()) {
            name = combined(KeyModifier.CONTROL, key, name);
        }
        return name;
    }

    private static ReservedBind reservedBy(KeyMapping mapping) {
        String key = mapping.getKey().getName();
        return switch (mapping.getKeyModifier()) {
            case CONTROL, CONTROL_OR_COMMAND -> ReservedBind.atLeast(key, true, false, false);
            case SHIFT -> ReservedBind.atLeast(key, false, true, false);
            case ALT -> ReservedBind.atLeast(key, false, false, true);
            case NONE -> ReservedBind.exactly(key, false, false, false);
        };
    }

    private static Component combined(KeyModifier modifier, InputConstants.Key key, Component name) {
        return modifier.getCombinedName(key, () -> name);
    }

    private static Path file() {
        return FMLPaths.CONFIGDIR.get().resolve(QuestAddons.MOD_ID).resolve("custom_snippets.json");
    }

    private static void replace(List<CustomSnippet> changed) {
        if (!writable()) {
            return;
        }
        entries = List.copyOf(changed);
        try {
            CustomSnippets.save(file(), entries);
        } catch (IOException e) {
            LOGGER.warn("Could not write the custom entries file {}", file(), e);
            warn("questaddons.gui.custom.save_failed");
        }
    }

    private static void warn(String message) {
        Minecraft.getInstance()
                .getToastManager()
                .addToast(new CustomToast(
                        Component.translatable("questaddons.gui.custom"),
                        Icons.BARRIER,
                        Component.translatable(message)));
    }
}
