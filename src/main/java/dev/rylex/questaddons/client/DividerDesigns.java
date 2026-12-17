package dev.rylex.questaddons.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.JsonOps;
import dev.rylex.questaddons.QuestAddons;
import dev.rylex.questaddons.client.theme.ThemeTextures;
import java.io.Reader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import org.slf4j.Logger;

public final class DividerDesigns extends SimplePreparableReloadListener<DividerDesigns.Prepared> {
    public static final String FOLDER = "questaddons/dividers";
    public static final ResourceLocation LINE_ID = ResourceLocation.parse(DividerTag.LINE);
    public static final DividerDesign LINE = new DividerDesign(
            LINE_ID,
            null,
            1,
            1,
            Optional.of(new DividerDesign.Part(0, 0, 1, 1)),
            Optional.empty(),
            Optional.empty(),
            Optional.empty());

    private static final Map<String, DividerDesign> TEXTURES = new ConcurrentHashMap<>();
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String JSON = ".json";
    private static final DividerDesigns INSTANCE = new DividerDesigns();

    private static volatile Map<ResourceLocation, DividerDesign> designs = Map.of(LINE_ID, LINE);

    private DividerDesigns() {}

    protected record Prepared(
            Map<ResourceLocation, DividerDesign> designs, Map<ResourceLocation, ResourceLocation> animated) {}

    private record Sheet(ResourceLocation texture, int width, int height, boolean animated) {
        static Optional<int[]> frame(ResourceManager manager, ResourceLocation texture) {
            return ThemeTextures.frameSize(
                    manager, texture, problem -> LOGGER.warn("Divider texture {} won't animate: {}", texture, problem));
        }

        static Sheet of(ResourceLocation texture, int[] size, Optional<int[]> fitting) {
            return fitting.map(frame -> new Sheet(ownId("divider_frames/", texture), frame[0], frame[1], true))
                    .orElseGet(() -> new Sheet(texture, size[0], size[1], false));
        }

        /** A theme releases its own animated textures, so a divider's frames need an id no theme can name. */
        private static ResourceLocation ownId(String folder, ResourceLocation texture) {
            return ResourceLocation.fromNamespaceAndPath(
                    QuestAddons.MOD_ID, folder + texture.getNamespace() + "/" + texture.getPath());
        }
    }

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterClientReloadListenersEvent event) -> event.registerReloadListener(INSTANCE));
    }

    public static DividerDesign get(ResourceLocation id) {
        return designs.getOrDefault(id, LINE);
    }

    public static DividerDesign byId(String id) {
        if (DividerTag.isTexture(id)) {
            return TEXTURES.computeIfAbsent(id, DividerDesigns::fromTexture);
        }
        ResourceLocation parsed = ResourceLocation.tryParse(id);
        return parsed == null ? LINE : get(parsed);
    }

    public static boolean has(String id) {
        ResourceLocation parsed = ResourceLocation.tryParse(id);
        return parsed != null && designs.containsKey(parsed);
    }

    public static List<DividerDesign> all() {
        return List.copyOf(designs.values());
    }

    @Override
    protected Prepared prepare(ResourceManager manager, ProfilerFiller profiler) {
        List<DividerDesign> loaded = new ArrayList<>();
        Map<ResourceLocation, ResourceLocation> animated = new HashMap<>();
        manager.listResources(FOLDER, file -> file.getPath().endsWith(JSON))
                .forEach((file, resource) ->
                        load(manager, file, resource, animated).ifPresent(loaded::add));
        loaded.sort(Comparator.comparing(DividerDesign::id));
        Map<ResourceLocation, DividerDesign> out = new LinkedHashMap<>();
        out.put(LINE_ID, LINE);
        loaded.forEach(design -> out.putIfAbsent(design.id(), design));
        return new Prepared(Collections.unmodifiableMap(out), animated);
    }

    @Override
    protected void apply(Prepared prepared, ResourceManager manager, ProfilerFiller profiler) {
        prepared.animated().forEach(ThemeTextures::registerFrames);
        designs = prepared.designs();
        TEXTURES.clear();
    }

    public static DividerDesign byId(String id, boolean animate) {
        DividerDesign design = byId(id);
        if (animate || design.animation().isEmpty()) {
            return design;
        }
        ResourceLocation source = design.animation().get();
        ResourceLocation still = Sheet.ownId("divider_stills/", source);
        ThemeTextures.registerStill(still, source);
        return new DividerDesign(
                design.id(),
                still,
                design.textureWidth(),
                design.textureHeight(),
                design.ruler(),
                design.middle(),
                design.section(),
                design.animation());
    }

    private static DividerDesign fromTexture(String raw) {
        int hash = raw.indexOf('#');
        ResourceLocation texture = ResourceLocation.tryParse(hash < 0 ? raw : raw.substring(0, hash));
        if (texture == null) {
            return LINE;
        }
        ResourceManager manager = Minecraft.getInstance().getResourceManager();
        Optional<int[]> size = TextureSize.png(manager, texture);
        if (size.isEmpty()) {
            LOGGER.warn("Divider texture {} is missing or not a PNG", texture);
            return LINE;
        }
        Optional<DividerDesign.Part> region = DividerTag.textureRegion(raw)
                .map(corner -> new DividerDesign.Part(corner[0], corner[1], corner[2], corner[3]));
        Optional<int[]> fitting = Sheet.frame(manager, texture)
                .filter(frame ->
                        region.map(part -> part.fits(frame[0], frame[1])).orElse(true));
        Sheet sheet = Sheet.of(texture, size.get(), fitting);
        DividerDesign.Part part = region.orElse(new DividerDesign.Part(0, 0, sheet.width(), sheet.height()));
        if (!part.fits(sheet.width(), sheet.height())) {
            LOGGER.warn(
                    "Divider texture region {} reaches outside its {}x{} texture", raw, sheet.width(), sheet.height());
            return LINE;
        }
        if (sheet.animated()) {
            ThemeTextures.registerFrames(sheet.texture(), texture);
        }
        return new DividerDesign(
                texture,
                sheet.texture(),
                sheet.width(),
                sheet.height(),
                Optional.of(part),
                Optional.of(part),
                Optional.of(DividerDesign.Section.of(part)),
                sheet.animated() ? Optional.of(texture) : Optional.empty());
    }

    private static Optional<DividerDesign> load(
            ResourceManager manager,
            ResourceLocation file,
            Resource resource,
            Map<ResourceLocation, ResourceLocation> animated) {
        String path = file.getPath();
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                file.getNamespace(), path.substring(FOLDER.length() + 1, path.length() - JSON.length()));
        DividerDesign.Definition parsed;
        try (Reader reader = resource.openAsReader()) {
            JsonElement json = JsonParser.parseReader(reader);
            parsed = DividerDesign.Definition.CODEC
                    .parse(JsonOps.INSTANCE, json)
                    .getOrThrow(IllegalArgumentException::new);
        } catch (Exception e) {
            LOGGER.warn("Skipping divider design {}: {}", id, e.getMessage());
            return Optional.empty();
        }
        DividerDesign.Definition definition = parsed;
        if (definition.ruler().isEmpty()
                && definition.middle().isEmpty()
                && definition.section().isEmpty()) {
            LOGGER.warn("Skipping divider design {}: it needs a ruler, a section, a middle or a mix", id);
            return Optional.empty();
        }
        ResourceLocation texture = definition
                .texture()
                .orElse(ResourceLocation.fromNamespaceAndPath(
                        id.getNamespace(), "textures/gui/dividers/" + id.getPath() + ".png"));
        Optional<int[]> size = TextureSize.png(manager, texture);
        if (size.isEmpty()) {
            LOGGER.warn("Skipping divider design {}: texture {} is missing or not a PNG", id, texture);
            return Optional.empty();
        }
        Optional<int[]> frames = Sheet.frame(manager, texture);
        Sheet sheet = Sheet.of(texture, size.get(), frames.filter(frame -> fits(definition, frame[0], frame[1])));
        int width = sheet.width();
        int height = sheet.height();
        if (!fits(definition, width, height)) {
            LOGGER.warn(
                    "Skipping divider design {}: a part reaches outside its {}x{} texture, or a section's caps fill it",
                    id,
                    width,
                    height);
            return Optional.empty();
        }
        if (sheet.animated()) {
            animated.put(sheet.texture(), texture);
        } else if (frames.isPresent()) {
            LOGGER.warn("Divider design {} stays still: a part reaches outside one frame of {}", id, texture);
        }
        return Optional.of(new DividerDesign(
                id,
                sheet.texture(),
                width,
                height,
                definition.ruler(),
                definition.middle(),
                definition.section(),
                sheet.animated() ? Optional.of(texture) : Optional.empty()));
    }

    private static boolean fits(DividerDesign.Definition definition, int width, int height) {
        return definition.ruler().map(part -> part.fits(width, height)).orElse(true)
                && definition.middle().map(part -> part.fits(width, height)).orElse(true)
                && definition
                        .section()
                        .map(section -> section.fits(width, height))
                        .orElse(true);
    }
}
