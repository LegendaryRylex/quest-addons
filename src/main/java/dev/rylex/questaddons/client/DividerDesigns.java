package dev.rylex.questaddons.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.JsonOps;
import java.io.Reader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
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

public final class DividerDesigns extends SimplePreparableReloadListener<Map<ResourceLocation, DividerDesign>> {
    public static final String FOLDER = "questaddons/dividers";
    public static final ResourceLocation LINE_ID = ResourceLocation.parse(DividerTag.LINE);
    public static final DividerDesign LINE = new DividerDesign(
            LINE_ID, null, 1, 1, Optional.of(new DividerDesign.Part(0, 0, 1, 1)), Optional.empty(), Optional.empty());

    private static final Map<String, DividerDesign> TEXTURES = new ConcurrentHashMap<>();
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String JSON = ".json";
    private static final DividerDesigns INSTANCE = new DividerDesigns();

    private static volatile Map<ResourceLocation, DividerDesign> designs = Map.of(LINE_ID, LINE);

    private DividerDesigns() {}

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
    protected Map<ResourceLocation, DividerDesign> prepare(ResourceManager manager, ProfilerFiller profiler) {
        List<DividerDesign> loaded = new ArrayList<>();
        manager.listResources(FOLDER, file -> file.getPath().endsWith(JSON))
                .forEach((file, resource) -> load(manager, file, resource).ifPresent(loaded::add));
        loaded.sort(Comparator.comparing(DividerDesign::id));
        Map<ResourceLocation, DividerDesign> out = new LinkedHashMap<>();
        out.put(LINE_ID, LINE);
        loaded.forEach(design -> out.putIfAbsent(design.id(), design));
        return Collections.unmodifiableMap(out);
    }

    @Override
    protected void apply(
            Map<ResourceLocation, DividerDesign> prepared, ResourceManager manager, ProfilerFiller profiler) {
        designs = prepared;
        TEXTURES.clear();
    }

    private static DividerDesign fromTexture(String raw) {
        int hash = raw.indexOf('#');
        ResourceLocation texture = ResourceLocation.tryParse(hash < 0 ? raw : raw.substring(0, hash));
        if (texture == null) {
            return LINE;
        }
        Optional<int[]> size = TextureSize.png(Minecraft.getInstance().getResourceManager(), texture);
        if (size.isEmpty()) {
            LOGGER.warn("Divider texture {} is missing or not a PNG", texture);
            return LINE;
        }
        int width = size.get()[0];
        int height = size.get()[1];
        DividerDesign.Part part = DividerTag.textureRegion(raw)
                .map(region -> new DividerDesign.Part(region[0], region[1], region[2], region[3]))
                .orElse(new DividerDesign.Part(0, 0, width, height));
        if (!part.fits(width, height)) {
            LOGGER.warn("Divider texture region {} reaches outside its {}x{} texture", raw, width, height);
            return LINE;
        }
        return new DividerDesign(
                texture,
                texture,
                width,
                height,
                Optional.of(part),
                Optional.of(part),
                Optional.of(DividerDesign.Section.of(part)));
    }

    private static Optional<DividerDesign> load(ResourceManager manager, ResourceLocation file, Resource resource) {
        String path = file.getPath();
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                file.getNamespace(), path.substring(FOLDER.length() + 1, path.length() - JSON.length()));
        DividerDesign.Definition definition;
        try (Reader reader = resource.openAsReader()) {
            JsonElement json = JsonParser.parseReader(reader);
            definition = DividerDesign.Definition.CODEC
                    .parse(JsonOps.INSTANCE, json)
                    .getOrThrow(IllegalArgumentException::new);
        } catch (Exception e) {
            LOGGER.warn("Skipping divider design {}: {}", id, e.getMessage());
            return Optional.empty();
        }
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
        int width = size.get()[0];
        int height = size.get()[1];
        boolean fits = definition.ruler().map(part -> part.fits(width, height)).orElse(true)
                && definition.middle().map(part -> part.fits(width, height)).orElse(true)
                && definition
                        .section()
                        .map(section -> section.fits(width, height))
                        .orElse(true);
        if (!fits) {
            LOGGER.warn(
                    "Skipping divider design {}: a part reaches outside its {}x{} texture, or a section's caps fill it",
                    id,
                    width,
                    height);
            return Optional.empty();
        }
        return Optional.of(new DividerDesign(
                id, texture, width, height, definition.ruler(), definition.middle(), definition.section()));
    }
}
