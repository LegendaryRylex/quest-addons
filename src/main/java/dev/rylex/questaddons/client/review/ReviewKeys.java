package dev.rylex.questaddons.client.review;

import com.mojang.blaze3d.platform.InputConstants;
import dev.rylex.questaddons.client.QuestAddonsKeys;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

public final class ReviewKeys {
    public static final KeyMapping PAUSE = key("review_pause", GLFW.GLFW_KEY_P);
    public static final KeyMapping RESUME = key("review_resume", GLFW.GLFW_KEY_R);
    public static final KeyMapping NEXT = key("review_next", GLFW.GLFW_KEY_N);
    public static final KeyMapping PREVIOUS = key("review_previous", InputConstants.UNKNOWN.getValue());

    static final List<KeyMapping> ALL = List.of(PAUSE, RESUME, NEXT, PREVIOUS);

    private ReviewKeys() {}

    private static KeyMapping key(String name, int key) {
        return new KeyMapping(
                "key.questaddons.keys." + name,
                KeyConflictContext.UNIVERSAL,
                InputConstants.Type.KEYSYM,
                key,
                QuestAddonsKeys.CATEGORY);
    }

    public static void register(RegisterKeyMappingsEvent event) {
        ALL.forEach(event::register);
    }
}
