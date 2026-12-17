package dev.rylex.questaddons.client;

final class SmoothPixels {
    private static final int MAX_MIP_LEVEL = 4;

    private SmoothPixels() {}

    static int mipLevels(int width, int height) {
        return Math.min(MAX_MIP_LEVEL, 31 - Integer.numberOfLeadingZeros(Math.min(width, height)));
    }

    static int premultipliedAbgr(int argb) {
        int alpha = argb >>> 24;
        int red = scale(argb >> 16 & 0xFF, alpha);
        int green = scale(argb >> 8 & 0xFF, alpha);
        int blue = scale(argb & 0xFF, alpha);
        return alpha << 24 | blue << 16 | green << 8 | red;
    }

    static int premultiplied(int argb) {
        int abgr = premultipliedAbgr(argb);
        return abgr & 0xFF00FF00 | (abgr & 0xFF) << 16 | abgr >> 16 & 0xFF;
    }

    private static int scale(int channel, int alpha) {
        return (channel * alpha + 127) / 255;
    }

    static void halve(int[] source, int sourceWidth, int[] target, int targetWidth) {
        for (int i = 0; i < target.length; i++) {
            int corner = i / targetWidth * 2 * sourceWidth + i % targetWidth * 2;
            target[i] = average(
                    source[corner], source[corner + 1], source[corner + sourceWidth], source[corner + sourceWidth + 1]);
        }
    }

    private static int average(int a, int b, int c, int d) {
        int result = 0;
        for (int shift = 0; shift < 32; shift += 8) {
            int sum = (a >>> shift & 0xFF) + (b >>> shift & 0xFF) + (c >>> shift & 0xFF) + (d >>> shift & 0xFF);
            result |= (sum + 2) / 4 << shift;
        }
        return result;
    }
}
