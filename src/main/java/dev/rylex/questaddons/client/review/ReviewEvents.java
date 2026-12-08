package dev.rylex.questaddons.client.review;

import com.mojang.blaze3d.platform.InputConstants;
import dev.rylex.questaddons.QuestAddons;
import dev.rylex.questaddons.client.TypedCharGuard;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid = QuestAddons.MOD_ID, value = Dist.CLIENT)
public final class ReviewEvents {
    private static final Set<Integer> SWALLOWED = new HashSet<>();

    private ReviewEvents() {}

    public static void init(IEventBus modBus) {
        if (!ReviewController.enabled()) {
            return;
        }
        modBus.addListener(RegisterKeyMappingsEvent.class, ReviewKeys::register);
        modBus.addListener(
                RegisterGuiLayersEvent.class,
                event -> event.registerAboveAll(
                        ResourceLocation.fromNamespaceAndPath(QuestAddons.MOD_ID, "quest_review"), ReviewHud::render));
        modBus.addListener(FMLClientSetupEvent.class, event -> ReviewFiles.writeController(ReviewController.NAME));
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        if (ReviewController.enabled()) {
            ReviewController.tick(Minecraft.getInstance());
        }
    }

    @SubscribeEvent
    public static void onRenderPre(ScreenEvent.Render.Pre event) {
        if (ReviewController.enabled()) {
            ReviewSideButton.ensure(event.getScreen());
        }
    }

    @SubscribeEvent
    public static void onRender(ScreenEvent.Render.Post event) {
        if (ReviewController.active() && QuestBook.isOpen(event.getScreen())) {
            ReviewOverlay.render(event.getGuiGraphics(), event.getScreen(), event.getMouseX(), event.getMouseY());
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onMousePressed(ScreenEvent.MouseButtonPressed.Pre event) {
        if (QuestBook.isOpen(event.getScreen())
                && ReviewOverlay.mouseClicked(
                        event.getScreen(), event.getMouseX(), event.getMouseY(), event.getButton())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onMouseReleased(ScreenEvent.MouseButtonReleased.Pre event) {
        if (ReviewOverlay.mouseReleased()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onMouseScrolled(ScreenEvent.MouseScrolled.Pre event) {
        if (QuestBook.isOpen(event.getScreen())
                && ReviewOverlay.mouseScrolled(
                        event.getScreen(), event.getMouseX(), event.getMouseY(), event.getScrollDeltaY())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onKeyPressed(ScreenEvent.KeyPressed.Pre event) {
        Screen screen = event.getScreen();
        if (!ReviewController.active() || !QuestBook.isOpen(screen) || QuestBook.typing(screen)) {
            return;
        }
        InputConstants.Key key = InputConstants.getKey(event.getKeyCode(), event.getScanCode());
        if (ReviewController.confirmStop && event.getKeyCode() == GLFW.GLFW_KEY_ESCAPE) {
            ReviewController.confirmStop = false;
            event.setCanceled(true);
            return;
        }
        Runnable action = null;
        if (matches(ReviewKeys.PAUSE, key)) {
            action = ReviewController::pause;
        } else if (matches(ReviewKeys.RESUME, key)) {
            action = ReviewController::resume;
        } else if (matches(ReviewKeys.NEXT, key)) {
            action = ReviewController::next;
        } else if (matches(ReviewKeys.PREVIOUS, key)) {
            action = ReviewController::previous;
        }
        if (action != null) {
            action.run();
            SWALLOWED.add(event.getKeyCode());
            TypedCharGuard.swallowNextChar();
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onKeyReleased(ScreenEvent.KeyReleased.Pre event) {
        if (SWALLOWED.remove(event.getKeyCode())) {
            event.setCanceled(true);
        }
    }

    private static boolean matches(KeyMapping mapping, InputConstants.Key key) {
        return !mapping.isUnbound() && mapping.isActiveAndMatches(key);
    }
}
