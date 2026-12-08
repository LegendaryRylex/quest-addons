package dev.rylex.questaddons;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.rylex.questaddons.client.TextureSize;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class WebPSizeTest {
    private static ByteBuffer header(String chunk) {
        ByteBuffer buffer = ByteBuffer.allocate(30).order(ByteOrder.LITTLE_ENDIAN);
        buffer.put(0, "RIFF".getBytes(StandardCharsets.US_ASCII));
        buffer.put(8, "WEBP".getBytes(StandardCharsets.US_ASCII));
        buffer.put(12, chunk.getBytes(StandardCharsets.US_ASCII));
        return buffer;
    }

    private static void putUint24(ByteBuffer buffer, int offset, int value) {
        buffer.put(offset, (byte) value);
        buffer.put(offset + 1, (byte) (value >> 8));
        buffer.put(offset + 2, (byte) (value >> 16));
    }

    @Test
    void readsExtendedCanvas() {
        ByteBuffer buffer = header("VP8X");
        putUint24(buffer, 24, 639);
        putUint24(buffer, 27, 159);
        assertArrayEquals(
                new int[] {640, 160}, TextureSize.webPSize(buffer.array()).orElseThrow());
    }

    @Test
    void readsLossless() {
        ByteBuffer buffer = header("VP8L");
        buffer.put(20, (byte) 0x2F);
        buffer.putInt(21, (255) | (63 << 14));
        assertArrayEquals(
                new int[] {256, 64}, TextureSize.webPSize(buffer.array()).orElseThrow());
    }

    @Test
    void readsLossy() {
        ByteBuffer buffer = header("VP8 ");
        buffer.putShort(26, (short) 320);
        buffer.putShort(28, (short) 80);
        assertArrayEquals(
                new int[] {320, 80}, TextureSize.webPSize(buffer.array()).orElseThrow());
    }

    @Test
    void rejectsPng() {
        byte[] png = new byte[30];
        png[1] = 'P';
        png[2] = 'N';
        png[3] = 'G';
        assertTrue(TextureSize.webPSize(png).isEmpty());
    }
}
