package dev.rylex.questaddons.client;

import dev.ftb.mods.ftblibrary.icon.AtlasSpriteIcon;
import dev.ftb.mods.ftblibrary.icon.Icon;
import dev.ftb.mods.ftblibrary.icon.ImageIcon;
import dev.ftb.mods.ftblibrary.icon.ItemIcon;
import dev.ftb.mods.ftblibrary.icon.WebPIcon;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

public final class TextureSize {
    private static final int PNG_HEADER = 24;
    private static final int WEBP_HEADER = 30;
    private static final int VP8_SIZE_MASK = 0x3FFF;
    private static final int[] SQUARE = {1, 1};
    private static final Map<Identifier, Optional<int[]>> PNG_SIZES = new ConcurrentHashMap<>();
    private static final Map<Identifier, Optional<int[]>> WEBP_SIZES = new ConcurrentHashMap<>();

    private TextureSize() {}

    public static Optional<int[]> of(Icon<?> icon) {
        if (icon instanceof ItemIcon) {
            return Optional.of(SQUARE);
        }
        if (icon instanceof WebPIcon webp) {
            return WEBP_SIZES.computeIfAbsent(webp.texture, TextureSize::readWebP);
        }
        if (icon instanceof ImageIcon image) {
            return PNG_SIZES.computeIfAbsent(image.texture, TextureSize::readPng);
        }
        if (icon instanceof AtlasSpriteIcon sprite) {
            SpriteContents contents = Minecraft.getInstance()
                    .getAtlasManager()
                    .getAtlasOrThrow(AtlasIds.BLOCKS)
                    .getSprite(sprite.getSpriteId())
                    .contents();
            if (!contents.name().equals(MissingTextureAtlasSprite.getLocation())) {
                return Optional.of(new int[] {contents.width(), contents.height()});
            }
            Identifier png = sprite.getSpriteId().withPath(path -> "textures/" + path + ".png");
            return PNG_SIZES.computeIfAbsent(png, TextureSize::readPng);
        }
        return Optional.empty();
    }

    public static int[] fit(Icon<?> icon, int width, int height) {
        Optional<int[]> size = of(icon);
        if (size.isEmpty() || size.get()[0] <= 0 || size.get()[1] <= 0) {
            return new int[] {width, height};
        }
        int[] pixels = size.get();
        double scale = Math.min((double) width / pixels[0], (double) height / pixels[1]);
        return new int[] {
            Math.max(1, (int) Math.round(pixels[0] * scale)), Math.max(1, (int) Math.round(pixels[1] * scale))
        };
    }

    public static Optional<int[]> png(ResourceManager manager, Identifier texture) {
        return readHeader(manager, texture, PNG_HEADER).flatMap(header -> {
            ByteBuffer buffer = ByteBuffer.wrap(header);
            return positive(buffer.getInt(16), buffer.getInt(20));
        });
    }

    private static Optional<int[]> readPng(Identifier texture) {
        return png(Minecraft.getInstance().getResourceManager(), texture);
    }

    private static Optional<int[]> readWebP(Identifier texture) {
        return readHeader(Minecraft.getInstance().getResourceManager(), texture, WEBP_HEADER)
                .flatMap(TextureSize::webPSize);
    }

    public static Optional<int[]> webPSize(byte[] header) {
        if (header.length < WEBP_HEADER || !"RIFF".equals(ascii(header, 0)) || !"WEBP".equals(ascii(header, 8))) {
            return Optional.empty();
        }
        ByteBuffer buffer = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN);
        return switch (ascii(header, 12)) {
            case "VP8X" -> positive(uint24(header, 24) + 1, uint24(header, 27) + 1);
            case "VP8L" -> {
                int bits = buffer.getInt(21);
                yield positive((bits & VP8_SIZE_MASK) + 1, ((bits >>> 14) & VP8_SIZE_MASK) + 1);
            }
            case "VP8 " -> positive(buffer.getShort(26) & VP8_SIZE_MASK, buffer.getShort(28) & VP8_SIZE_MASK);
            default -> Optional.empty();
        };
    }

    private static Optional<byte[]> readHeader(ResourceManager manager, Identifier texture, int length) {
        Optional<Resource> resource = manager.getResource(texture);
        if (resource.isEmpty()) {
            return Optional.empty();
        }
        try (InputStream stream = resource.get().open()) {
            byte[] header = stream.readNBytes(length);
            return header.length < length ? Optional.empty() : Optional.of(header);
        } catch (IOException e) {
            return Optional.empty();
        }
    }

    private static Optional<int[]> positive(int width, int height) {
        return width > 0 && height > 0 ? Optional.of(new int[] {width, height}) : Optional.empty();
    }

    private static String ascii(byte[] bytes, int offset) {
        return new String(bytes, offset, 4, StandardCharsets.US_ASCII);
    }

    private static int uint24(byte[] bytes, int offset) {
        return (bytes[offset] & 0xFF) | (bytes[offset + 1] & 0xFF) << 8 | (bytes[offset + 2] & 0xFF) << 16;
    }
}
