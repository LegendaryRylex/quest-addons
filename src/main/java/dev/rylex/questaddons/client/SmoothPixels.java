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

    private static int scale(int channel, int alpha) {
        return (channel * alpha + 127) / 255;
    }
}
