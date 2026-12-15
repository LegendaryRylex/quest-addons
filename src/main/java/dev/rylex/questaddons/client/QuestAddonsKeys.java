package dev.rylex.questaddons.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import dev.rylex.questaddons.QuestAddons;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.client.settings.KeyModifier;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

public final class QuestAddonsKeys {
    public static final KeyMapping.Category CATEGORY = new KeyMapping.Category(QuestAddons.id("keys"));

    public static final KeyMapping BOX_SELECT = bound("box_select", GLFW.GLFW_KEY_LEFT_SHIFT, KeyModifier.NONE);

    public static final KeyMapping MOVE_SELECTION = bound("move_selection", GLFW.GLFW_KEY_LEFT_SHIFT, KeyModifier.NONE);

    public static final KeyMapping TOGGLE_OPTIONAL = bound("toggle_optional", GLFW.GLFW_KEY_O, KeyModifier.NONE);

    public static final KeyMapping SMART_FILTER = bound("smart_filter", GLFW.GLFW_KEY_KP_ADD, KeyModifier.NONE);

    public static final KeyMapping SPLIT_VIEW = bound("split_view", GLFW.GLFW_KEY_KP_DIVIDE, KeyModifier.NONE);

    public static final KeyMapping SPLIT_VIEW_STACKED =
            bound("split_view_stacked", GLFW.GLFW_KEY_KP_DIVIDE, KeyModifier.ALT);

    public static final KeyMapping FIX_JSON = bound("fix_json", GLFW.GLFW_KEY_GRAVE_ACCENT, KeyModifier.NONE);

    public static final KeyMapping REMOVE_JSON = unbound("remove_json");

    public static final KeyMapping THEME_EDITOR = unbound("theme_editor");

    public static final KeyMapping TOGGLE_PREVIEW = unbound("toggle_preview");

    private static final Map<DescriptionInsert, KeyMapping> INSERTS = new EnumMap<>(DescriptionInsert.class);

    private static final Map<String, Integer> INSERT_DEFAULTS = Map.of(
            "keybind", GLFW.GLFW_KEY_K,
            "command", GLFW.GLFW_KEY_C,
            "copy", GLFW.GLFW_KEY_L,
            "guideme", GLFW.GLFW_KEY_G,
            "patchouli", GLFW.GLFW_KEY_P);

    private static final Map<DescriptionSnippet, KeyMapping> SNIPPETS = new EnumMap<>(DescriptionSnippet.class);

    private static final Map<String, Integer> SNIPPET_DEFAULTS = Map.of(
            "note", GLFW.GLFW_KEY_N,
            "tip", GLFW.GLFW_KEY_PERIOD);

    private QuestAddonsKeys() {}

    private static KeyMapping unbound(String name) {
        return new KeyMapping(
                "key.questaddons.keys." + name,
                KeyConflictContext.GUI,
                KeyModifier.NONE,
                InputConstants.Type.KEYSYM,
                InputConstants.UNKNOWN.getValue(),
                CATEGORY);
    }

    private static KeyMapping bound(String name, int key, KeyModifier modifier) {
        return new KeyMapping(
                "key.questaddons.keys." + name,
                KeyConflictContext.GUI,
                modifier,
                InputConstants.Type.KEYSYM,
                key,
                CATEGORY);
    }

    private static KeyMapping insertKey(DescriptionInsert insert) {
        Integer key = INSERT_DEFAULTS.get(insert.id());
        String name = "insert_" + insert.id();
        return key == null ? unbound(name) : bound(name, key, KeyModifier.ALT);
    }

    private static KeyMapping snippetKey(DescriptionSnippet snippet) {
        Integer key = SNIPPET_DEFAULTS.get(snippet.id());
        String name = "add_" + snippet.id();
        return key == null ? unbound(name) : bound(name, key, KeyModifier.ALT);
    }

    public static void init(IEventBus modBus) {
        modBus.addListener(RegisterKeyMappingsEvent.class, event -> {
            event.registerCategory(CATEGORY);
            event.register(BOX_SELECT);
            event.register(MOVE_SELECTION);
            event.register(TOGGLE_OPTIONAL);
            event.register(SMART_FILTER);
            event.register(SPLIT_VIEW);
            event.register(SPLIT_VIEW_STACKED);
            event.register(FIX_JSON);
            event.register(REMOVE_JSON);
            event.register(THEME_EDITOR);
            event.register(TOGGLE_PREVIEW);
            Arrays.stream(DescriptionInsert.values())
                    .forEach(insert ->
                            event.register(INSERTS.computeIfAbsent(insert, available -> insertKey(available))));
            Arrays.stream(DescriptionSnippet.values())
                    .forEach(snippet ->
                            event.register(SNIPPETS.computeIfAbsent(snippet, available -> snippetKey(available))));
        });
    }

    public static @Nullable KeyMapping insert(DescriptionInsert insert) {
        return INSERTS.get(insert);
    }

    public static @Nullable KeyMapping snippet(DescriptionSnippet snippet) {
        return SNIPPETS.get(snippet);
    }

    public static Optional<Component> hint(KeyMapping mapping) {
        if (mapping.isUnbound()) {
            return mapping.getCategory() == CATEGORY
                    ? Optional.of(
                            Component.translatable("questaddons.gui.unbound").withStyle(ChatFormatting.GRAY))
                    : Optional.empty();
        }
        return Optional.of(Component.translatable("questaddons.gui.hotkey", mapping.getTranslatedKeyMessage())
                .withStyle(ChatFormatting.DARK_GRAY));
    }

    public static boolean isBoxSelectHeld() {
        return isHeld(BOX_SELECT);
    }

    public static boolean isMoveSelectionHeld() {
        return isHeld(MOVE_SELECTION);
    }

    public static boolean isToggleOptionalHeld() {
        return isHeld(TOGGLE_OPTIONAL);
    }

    public static boolean matches(KeyMapping mapping, KeyEvent keyEvent) {
        InputConstants.Key key = mapping.getKey();
        return key.getValue() != InputConstants.UNKNOWN.getValue() && key.equals(InputConstants.getKey(keyEvent));
    }

    private static boolean isHeld(KeyMapping mapping) {
        InputConstants.Key key = mapping.getKey();
        if (key.getValue() == InputConstants.UNKNOWN.getValue()) {
            return false;
        }

        Window window = Minecraft.getInstance().getWindow();
        return switch (key.getType()) {
            case KEYSYM -> InputConstants.isKeyDown(window, key.getValue());
            case MOUSE -> GLFW.glfwGetMouseButton(window.handle(), key.getValue()) == GLFW.GLFW_PRESS;
            case SCANCODE -> false;
        };
    }
}
