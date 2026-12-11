package dev.rylex.questaddons.client.theme;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import dev.rylex.questaddons.QuestAddons;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.util.tinyfd.TinyFileDialogs;
import org.slf4j.Logger;

public final class ThemeImages {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String FOLDER = "textures/theme/";
    private static final Pattern LOCAL = Pattern.compile("file:/[^\\s;+]+?\\.png", Pattern.CASE_INSENSITIVE);
    private static final Pattern OWN = Pattern.compile(QuestAddons.MOD_ID + ":" + FOLDER + "[a-z0-9_.-]+\\.png");
    private static volatile boolean picking;
    private static final Map<String, String> PREVIEWS = new HashMap<>();

    private ThemeImages() {}

    public static Path packRoot() {
        return ThemeSession.folder().resolve("images");
    }

    private static Path textures(Path assets) {
        return assets.resolve(QuestAddons.MOD_ID).resolve("textures").resolve("theme");
    }

    private static Path ownTextures() {
        return textures(packRoot().resolve("assets"));
    }

    public static void addPackFinder(AddPackFindersEvent event) {
        if (event.getPackType() != PackType.CLIENT_RESOURCES) {
            return;
        }
        Path root = packRoot();
        try {
            Files.createDirectories(ownTextures());
            Path meta = root.resolve("pack.mcmeta");
            if (!Files.isRegularFile(meta)) {
                Files.writeString(
                        meta,
                        "{\"pack\":{\"description\":\"Images for your quest book theme\",\"min_format\":"
                                + SharedConstants.RESOURCE_PACK_FORMAT_MAJOR + ",\"max_format\":"
                                + SharedConstants.RESOURCE_PACK_FORMAT_MAJOR + "}}\n",
                        StandardCharsets.UTF_8);
            }
        } catch (IOException failed) {
            LOGGER.warn("Could not set up the theme image folder {}", root, failed);
            return;
        }
        PackLocationInfo info = new PackLocationInfo(
                QuestAddons.MOD_ID + "_theme_images",
                Component.translatable("questaddons.theme.images.pack"),
                PackSource.BUILT_IN,
                Optional.empty());
        Pack pack = Pack.readMetaAndCreate(
                info,
                new PathPackResources.PathResourcesSupplier(root),
                PackType.CLIENT_RESOURCES,
                new PackSelectionConfig(true, Pack.Position.TOP, false));
        if (pack != null) {
            event.addRepositorySource(consumer -> consumer.accept(pack));
        }
    }

    public static boolean isLocal(String base) {
        return base.regionMatches(true, 0, "file:", 0, 5);
    }

    public static boolean localExists(String base) {
        try {
            return Files.isRegularFile(Path.of(URI.create(base)));
        } catch (RuntimeException broken) {
            return false;
        }
    }

    public static String preview(String value) {
        if (!value.regionMatches(true, 0, "file:", 0, 5) && !value.contains("file:")) {
            return value;
        }
        Matcher matcher = LOCAL.matcher(value);
        StringBuilder out = new StringBuilder();
        while (matcher.find()) {
            String uri = matcher.group();
            String id = PREVIEWS.computeIfAbsent(uri, ThemeImages::registerPreview);
            matcher.appendReplacement(out, Matcher.quoteReplacement(id.isEmpty() ? uri : id));
        }
        matcher.appendTail(out);
        return out.toString();
    }

    private static String registerPreview(String uri) {
        Path file;
        try {
            file = Path.of(URI.create(uri));
        } catch (RuntimeException broken) {
            return "";
        }
        if (!Files.isRegularFile(file)) {
            return "";
        }
        Identifier id = Identifier.fromNamespaceAndPath(
                QuestAddons.MOD_ID, "textures/theme_preview/" + Integer.toHexString(uri.hashCode()) + ".png");
        return register(id, file) ? id.toString() : "";
    }

    public static String displayName(String base) {
        String name = base.substring(base.lastIndexOf('/') + 1);
        if (!isLocal(base)) {
            return name;
        }
        try {
            return URLDecoder.decode(name, StandardCharsets.UTF_8);
        } catch (IllegalArgumentException broken) {
            return name;
        }
    }

    public static boolean isOwn(Identifier id) {
        return id.getNamespace().equals(QuestAddons.MOD_ID)
                && id.getPath().startsWith(FOLDER)
                && Files.isRegularFile(ownTextures().resolve(id.getPath().substring(FOLDER.length())));
    }

    public static void pick(Consumer<String> onPick, Consumer<Component> onProblem) {
        if (picking) {
            return;
        }
        picking = true;
        String title = Component.translatable("questaddons.theme.icon.browse.file.title")
                .getString();
        Thread thread = new Thread(
                () -> {
                    try {
                        String chosen = openDialog(title);
                        if (chosen == null) {
                            return;
                        }
                        Path file = Path.of(chosen);
                        boolean readable = readable(file);
                        Minecraft.getInstance().execute(() -> {
                            if (readable) {
                                onPick.accept(file.toUri().toString());
                            } else {
                                onProblem.accept(Component.translatable(
                                        "questaddons.theme.icon.browse.file.unreadable",
                                        file.getFileName().toString()));
                            }
                        });
                    } finally {
                        picking = false;
                    }
                },
                "Quest Addons image picker");
        thread.setDaemon(true);
        thread.start();
    }

    private static String openDialog(String title) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            PointerBuffer filters = stack.mallocPointer(1);
            filters.put(stack.UTF8("*.png"));
            filters.flip();
            return TinyFileDialogs.tinyfd_openFileDialog(title, null, filters, "PNG image", false);
        }
    }

    private static boolean readable(Path file) {
        try (InputStream in = Files.newInputStream(file);
                NativeImage image = NativeImage.read(in)) {
            return image.getWidth() > 0 && image.getHeight() > 0;
        } catch (IOException | RuntimeException broken) {
            return false;
        }
    }

    public static ThemeDocument adopt(ThemeDocument document) {
        ThemeDocument out = document.copy();
        Map<String, String> copied = new LinkedHashMap<>();
        for (String selector : document.selectors()) {
            for (Map.Entry<String, String> entry : document.section(selector).entrySet()) {
                String value = entry.getValue();
                Matcher matcher = LOCAL.matcher(value);
                StringBuilder rewritten = new StringBuilder();
                boolean changed = false;
                while (matcher.find()) {
                    String uri = matcher.group();
                    String id = copied.computeIfAbsent(uri, ThemeImages::copyIn);
                    if (id != null) {
                        matcher.appendReplacement(rewritten, Matcher.quoteReplacement(id));
                        changed = true;
                    } else {
                        matcher.appendReplacement(rewritten, Matcher.quoteReplacement(uri));
                    }
                }
                matcher.appendTail(rewritten);
                if (changed) {
                    out.set(selector, entry.getKey(), rewritten.toString());
                }
            }
        }
        return out;
    }

    private static String copyIn(String uri) {
        Path source;
        try {
            source = Path.of(URI.create(uri));
        } catch (RuntimeException broken) {
            return null;
        }
        if (!Files.isRegularFile(source)) {
            return null;
        }
        try {
            Path folder = ownTextures();
            Files.createDirectories(folder);
            String stem = stem(source.getFileName().toString());
            Path target = folder.resolve(stem + ".png");
            for (int n = 2; Files.exists(target) && Files.mismatch(source, target) != -1; n++) {
                target = folder.resolve(stem + "_" + n + ".png");
            }
            if (!Files.exists(target)) {
                Files.copy(source, target, StandardCopyOption.COPY_ATTRIBUTES);
            }
            Identifier id = Identifier.fromNamespaceAndPath(
                    QuestAddons.MOD_ID, FOLDER + target.getFileName().toString());
            register(id, target);
            return id.toString();
        } catch (IOException failed) {
            LOGGER.warn("Could not copy the theme image {}", source, failed);
            return null;
        }
    }

    private static boolean register(Identifier id, Path file) {
        try (InputStream in = Files.newInputStream(file)) {
            NativeImage image = NativeImage.read(in);
            Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(id::toString, image));
            return true;
        } catch (IOException | RuntimeException failed) {
            LOGGER.warn("Could not load the theme image {}", file, failed);
            return false;
        }
    }

    private static String stem(String fileName) {
        String base = fileName.toLowerCase(Locale.ROOT);
        if (base.endsWith(".png")) {
            base = base.substring(0, base.length() - 4);
        }
        String cleaned = base.replaceAll("[^a-z0-9_.-]+", "_").replaceAll("^[_.]+|[_.]+$", "");
        return cleaned.isEmpty() ? "image" : cleaned;
    }

    public static int copyInto(ThemeDocument document, Path assets) throws IOException {
        Set<String> used = new LinkedHashSet<>();
        for (String selector : document.selectors()) {
            for (String value : document.section(selector).values()) {
                Matcher matcher = OWN.matcher(value);
                while (matcher.find()) {
                    used.add(matcher.group());
                }
            }
        }
        int count = 0;
        Path target = textures(assets);
        for (String id : used) {
            Path source = ownTextures().resolve(id.substring(id.lastIndexOf('/') + 1));
            if (!Files.isRegularFile(source)) {
                continue;
            }
            Files.createDirectories(target);
            Files.copy(source, target.resolve(source.getFileName().toString()), StandardCopyOption.REPLACE_EXISTING);
            count++;
        }
        return count;
    }
}
