package dev.rylex.questaddons.client.theme;

import dev.ftb.mods.ftblibrary.icon.Color4I;
import java.util.Locale;

public final class ColorMath {
    private ColorMath() {}

    public static Color4I parse(String text) {
        try {
            return Color4I.fromString(text);
        } catch (RuntimeException broken) {
            return Color4I.empty();
        }
    }

    public static int alpha(int argb) {
        return argb >>> 24;
    }

    public static int withAlpha(int argb, int alpha) {
        return (argb & 0xFFFFFF) | (Math.clamp(alpha, 0, 255) << 24);
    }

    public static String hex(int argb) {
        if (alpha(argb) == 255) {
            return String.format(Locale.ROOT, "#%06X", argb & 0xFFFFFF);
        }
        return String.format(Locale.ROOT, "#%08X", argb);
    }

    public static float[] toHsv(int argb) {
        float r = ((argb >> 16) & 0xFF) / 255F;
        float g = ((argb >> 8) & 0xFF) / 255F;
        float b = (argb & 0xFF) / 255F;
        float max = Math.max(r, Math.max(g, b));
        float min = Math.min(r, Math.min(g, b));
        float delta = max - min;
        float hue;
        if (delta == 0) {
            hue = 0;
        } else if (max == r) {
            hue = ((g - b) / delta) % 6;
        } else if (max == g) {
            hue = (b - r) / delta + 2;
        } else {
            hue = (r - g) / delta + 4;
        }
        hue /= 6F;
        if (hue < 0) {
            hue += 1;
        }
        return new float[] {hue, max == 0 ? 0 : delta / max, max};
    }

    public static int fromHsv(float hue, float saturation, float value, int alpha) {
        float h = (hue - (float) Math.floor(hue)) * 6F;
        float c = value * saturation;
        float x = c * (1 - Math.abs(h % 2 - 1));
        float m = value - c;
        float r;
        float g;
        float b;
        switch ((int) h) {
            case 0 -> {
                r = c;
                g = x;
                b = 0;
            }
            case 1 -> {
                r = x;
                g = c;
                b = 0;
            }
            case 2 -> {
                r = 0;
                g = c;
                b = x;
            }
            case 3 -> {
                r = 0;
                g = x;
                b = c;
            }
            case 4 -> {
                r = x;
                g = 0;
                b = c;
            }
            default -> {
                r = c;
                g = 0;
                b = x;
            }
        }
        int ri = Math.round((r + m) * 255);
        int gi = Math.round((g + m) * 255);
        int bi = Math.round((b + m) * 255);
        return (Math.clamp(alpha, 0, 255) << 24) | (ri << 16) | (gi << 8) | bi;
    }

    public static int over(int top, int bottom) {
        float a = alpha(top) / 255F;
        int r = Math.round(((top >> 16) & 0xFF) * a + ((bottom >> 16) & 0xFF) * (1 - a));
        int g = Math.round(((top >> 8) & 0xFF) * a + ((bottom >> 8) & 0xFF) * (1 - a));
        int b = Math.round((top & 0xFF) * a + (bottom & 0xFF) * (1 - a));
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    public static double luminance(int rgb) {
        return 0.2126 * channel((rgb >> 16) & 0xFF)
                + 0.7152 * channel((rgb >> 8) & 0xFF)
                + 0.0722 * channel(rgb & 0xFF);
    }

    private static double channel(int value) {
        double c = value / 255D;
        return c <= 0.03928 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
    }

    public static double contrast(int foreground, int background) {
        double a = luminance(foreground);
        double b = luminance(background);
        return (Math.max(a, b) + 0.05) / (Math.min(a, b) + 0.05);
    }
}
