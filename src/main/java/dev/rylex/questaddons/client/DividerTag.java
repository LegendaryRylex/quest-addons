package dev.rylex.questaddons.client;

import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.function.UnaryOperator;
import java.util.regex.Pattern;

public record DividerTag(
        String design,
        DividerLayout.Align align,
        int width,
        int spacing,
        int color,
        String ruler,
        int rulerColor,
        String middle,
        int middleColor,
        int flip,
        int scale,
        int sections,
        boolean rulerAnimate,
        boolean middleAnimate,
        Side left,
        Side right) {
    public static final String NAMESPACE = "questaddons";
    public static final String LINE = NAMESPACE + ":line";
    public static final String OWN = "";
    public static final String NONE = "none";
    public static final int SAME = -1;
    public static final int FLIP_H = 1;
    public static final int FLIP_V = 2;
    public static final DividerTag DEFAULT = new DividerTag(
            LINE,
            DividerLayout.Align.CENTER,
            DividerLayout.DEFAULT_WIDTH,
            DividerLayout.DEFAULT_SPACING,
            DividerColors.NONE,
            OWN,
            DividerColors.NONE,
            OWN,
            DividerColors.NONE,
            0,
            1,
            0,
            true,
            true,
            Side.SAME_AS_BOTH,
            Side.SAME_AS_BOTH);

    public record Side(String ruler, int color, int sections, int flip) {
        public static final Side SAME_AS_BOTH = new Side(OWN, DividerColors.NONE, SAME, 0);

        public Side withRuler(String next) {
            return new Side(next, color, sections, flip);
        }

        public Side withColor(int next) {
            return new Side(ruler, next, sections, flip);
        }

        public Side withSections(int next) {
            return new Side(ruler, color, next < 0 ? SAME : DividerLayout.clampSections(next), flip);
        }

        public Side withFlip(int next) {
            return new Side(ruler, color, sections, next);
        }
    }

    private static final String TAG = "@divider";
    private static final Set<String> OFF = Set.of("false", "no", "off");
    private static final Pattern ID = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");
    private static final Pattern TEXTURE =
            Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+\\.png(#\\d{1,4},\\d{1,4},\\d{1,4},\\d{1,4})?");

    public static Optional<DividerTag> parse(String raw) {
        String line = raw.trim();
        if (!line.startsWith("{") || !line.endsWith("}")) {
            return Optional.empty();
        }
        String[] tokens = line.substring(1, line.length() - 1).trim().split("\\s+");
        String head = tokens[0];
        if (!head.equals(TAG) && !head.startsWith(TAG + ":")) {
            return Optional.empty();
        }
        String design = head.length() > TAG.length() + 1 ? designId(head.substring(TAG.length() + 1)) : LINE;
        DividerTag tag = DEFAULT.withDesign(design);
        for (int i = 1; i < tokens.length; i++) {
            String token = tokens[i].toLowerCase(Locale.ROOT);
            int colon = token.indexOf(':');
            String key = colon < 0 ? token : token.substring(0, colon);
            String value = colon < 0 ? "" : token.substring(colon + 1);
            tag = tag.with(key, value);
        }
        return Optional.of(tag);
    }

    private DividerTag with(String key, String value) {
        if (key.startsWith("left_")) {
            return withSide(true, side -> sideWith(side, key.substring(5), value));
        }
        if (key.startsWith("right_")) {
            return withSide(false, side -> sideWith(side, key.substring(6), value));
        }
        return switch (key) {
            case "align" -> DividerLayout.Align.byId(value).map(this::withAlign).orElse(this);
            case "width" ->
                parseInt(value).filter(width -> width > 0).map(this::withWidth).orElse(this);
            case "spacing" -> parseInt(value).map(this::withSpacing).orElse(this);
            case "color", "colour" -> withColor(DividerColors.parse(value).orElse(color));
            case "ruler_color", "ruler_colour" ->
                withRulerColor(DividerColors.parse(value).orElse(rulerColor));
            case "middle_color", "middle_colour" ->
                withMiddleColor(DividerColors.parse(value).orElse(middleColor));
            case "ruler" -> value.isEmpty() ? this : withRuler(designId(value));
            case "middle" -> value.isEmpty() ? this : withMiddle(value.equals(NONE) ? NONE : designId(value));
            case "flip" -> withFlip(parseFlip(value));
            case "scale" -> parseInt(value).map(this::withScale).orElse(this);
            case "sections" -> parseInt(value).map(this::withSections).orElse(this);
            case "animate" -> withAnimate(!OFF.contains(value));
            case "ruler_animate" -> withRulerAnimate(!OFF.contains(value));
            case "middle_animate" -> withMiddleAnimate(!OFF.contains(value));
            default -> this;
        };
    }

    private static Side sideWith(Side side, String key, String value) {
        return switch (key) {
            case "ruler" -> value.isEmpty() ? side : side.withRuler(designId(value));
            case "color", "colour" -> side.withColor(DividerColors.parse(value).orElse(side.color()));
            case "sections" -> parseInt(value).map(side::withSections).orElse(side);
            case "flip" -> side.withFlip(parseFlip(value));
            default -> side;
        };
    }

    private static int parseFlip(String value) {
        return switch (value) {
            case "", "h", "x", "horizontal", "true", "yes" -> FLIP_H;
            case "v", "y", "vertical" -> FLIP_V;
            case "hv", "vh", "xy", "both" -> FLIP_H | FLIP_V;
            default -> 0;
        };
    }

    private static String flipText(String key, int flip) {
        return switch (flip) {
            case FLIP_H -> key;
            case FLIP_V -> key + ":v";
            default -> key + ":hv";
        };
    }

    public static String designId(String raw) {
        String id = raw.trim().toLowerCase(Locale.ROOT);
        if (isTexture(id)) {
            String full = id.indexOf(':') < 0 ? "minecraft:" + id : id;
            return TEXTURE.matcher(full).matches() ? full : LINE;
        }
        String full = id.indexOf(':') < 0 ? NAMESPACE + ":" + id : id;
        return ID.matcher(full).matches() ? full : LINE;
    }

    public static boolean isTexture(String id) {
        int hash = id.indexOf('#');
        return (hash < 0 ? id : id.substring(0, hash)).endsWith(".png");
    }

    public static Optional<int[]> textureRegion(String id) {
        int hash = id.indexOf('#');
        if (hash < 0) {
            return Optional.empty();
        }
        String[] numbers = id.substring(hash + 1).split(",");
        if (numbers.length != 4) {
            return Optional.empty();
        }
        int[] region = new int[4];
        for (int i = 0; i < 4; i++) {
            Optional<Integer> value = parseInt(numbers[i]);
            if (value.isEmpty()) {
                return Optional.empty();
            }
            region[i] = value.get();
        }
        return region[2] > 0 && region[3] > 0 ? Optional.of(region) : Optional.empty();
    }

    private static Optional<Integer> parseInt(String value) {
        try {
            return Optional.of(Integer.parseInt(value));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    private static String shortId(String id) {
        return id.startsWith(NAMESPACE + ":") ? id.substring(NAMESPACE.length() + 1) : id;
    }

    private DividerTag copy(
            String design,
            DividerLayout.Align align,
            int width,
            int spacing,
            int color,
            String ruler,
            int rulerColor,
            String middle,
            int middleColor,
            int flip,
            int scale,
            int sections) {
        return new DividerTag(
                design,
                align,
                width,
                spacing,
                color,
                ruler,
                rulerColor,
                middle,
                middleColor,
                flip,
                scale,
                sections,
                rulerAnimate,
                middleAnimate,
                left,
                right);
    }

    public DividerTag withDesign(String next) {
        return copy(next, align, width, spacing, color, ruler, rulerColor, middle, middleColor, flip, scale, sections);
    }

    public DividerTag withAlign(DividerLayout.Align next) {
        return copy(design, next, width, spacing, color, ruler, rulerColor, middle, middleColor, flip, scale, sections);
    }

    public DividerTag withWidth(int next) {
        return copy(
                design,
                align,
                DividerLayout.clampWidth(next),
                spacing,
                color,
                ruler,
                rulerColor,
                middle,
                middleColor,
                flip,
                scale,
                sections);
    }

    public DividerTag withSpacing(int next) {
        return copy(
                design,
                align,
                width,
                DividerLayout.clampSpacing(next),
                color,
                ruler,
                rulerColor,
                middle,
                middleColor,
                flip,
                scale,
                sections);
    }

    public DividerTag withColor(int next) {
        return copy(design, align, width, spacing, next, ruler, rulerColor, middle, middleColor, flip, scale, sections);
    }

    public DividerTag withRuler(String next) {
        return copy(design, align, width, spacing, color, next, rulerColor, middle, middleColor, flip, scale, sections);
    }

    public DividerTag withRulerColor(int next) {
        return copy(design, align, width, spacing, color, ruler, next, middle, middleColor, flip, scale, sections);
    }

    public DividerTag withMiddle(String next) {
        return copy(design, align, width, spacing, color, ruler, rulerColor, next, middleColor, flip, scale, sections);
    }

    public DividerTag withMiddleColor(int next) {
        return copy(design, align, width, spacing, color, ruler, rulerColor, middle, next, flip, scale, sections);
    }

    public DividerTag withFlip(int next) {
        return copy(
                design, align, width, spacing, color, ruler, rulerColor, middle, middleColor, next, scale, sections);
    }

    public DividerTag withScale(int next) {
        return copy(
                design,
                align,
                width,
                spacing,
                color,
                ruler,
                rulerColor,
                middle,
                middleColor,
                flip,
                DividerLayout.clampScale(next),
                sections);
    }

    public DividerTag withSections(int next) {
        return copy(
                design,
                align,
                width,
                spacing,
                color,
                ruler,
                rulerColor,
                middle,
                middleColor,
                flip,
                scale,
                DividerLayout.clampSections(next));
    }

    public DividerTag withAnimate(boolean next) {
        return withAnimate(next, next);
    }

    public DividerTag withRulerAnimate(boolean next) {
        return withAnimate(next, middleAnimate);
    }

    public DividerTag withMiddleAnimate(boolean next) {
        return withAnimate(rulerAnimate, next);
    }

    private DividerTag withAnimate(boolean nextRuler, boolean nextMiddle) {
        return new DividerTag(
                design,
                align,
                width,
                spacing,
                color,
                ruler,
                rulerColor,
                middle,
                middleColor,
                flip,
                scale,
                sections,
                nextRuler,
                nextMiddle,
                left,
                right);
    }

    public DividerTag withSide(boolean isLeft, UnaryOperator<Side> change) {
        return new DividerTag(
                design,
                align,
                width,
                spacing,
                color,
                ruler,
                rulerColor,
                middle,
                middleColor,
                flip,
                scale,
                sections,
                rulerAnimate,
                middleAnimate,
                isLeft ? change.apply(left) : left,
                isLeft ? right : change.apply(right));
    }

    public Side side(boolean isLeft) {
        return isLeft ? left : right;
    }

    public String rulerDesign() {
        return ruler.isEmpty() ? design : ruler;
    }

    public String rulerDesign(boolean isLeft) {
        String own = side(isLeft).ruler();
        return own.isEmpty() ? rulerDesign() : own;
    }

    public Optional<String> middleDesign() {
        if (middle.equals(NONE)) {
            return Optional.empty();
        }
        return Optional.of(middle.isEmpty() ? design : middle);
    }

    public int rulerTint() {
        return rulerColor != DividerColors.NONE ? rulerColor : color;
    }

    public int rulerTint(boolean isLeft) {
        int own = side(isLeft).color();
        return own != DividerColors.NONE ? own : rulerTint();
    }

    public int middleTint() {
        return middleColor != DividerColors.NONE ? middleColor : color;
    }

    public int rulerFlip(boolean isLeft) {
        return flip ^ side(isLeft).flip();
    }

    public String text() {
        StringBuilder out = new StringBuilder("{").append(TAG);
        if (!design.equals(LINE)) {
            out.append(':').append(shortId(design));
        }
        if (align != DEFAULT.align) {
            out.append(" align:").append(align.id());
        }
        if (width != DEFAULT.width) {
            out.append(" width:").append(width);
        }
        if (spacing != DEFAULT.spacing) {
            out.append(" spacing:").append(spacing);
        }
        if (color != DividerColors.NONE) {
            out.append(" color:").append(DividerColors.text(color));
        }
        if (!ruler.isEmpty()) {
            out.append(" ruler:").append(shortId(ruler));
        }
        if (rulerColor != DividerColors.NONE) {
            out.append(" ruler_color:").append(DividerColors.text(rulerColor));
        }
        if (!middle.isEmpty()) {
            out.append(" middle:").append(shortId(middle));
        }
        if (middleColor != DividerColors.NONE) {
            out.append(" middle_color:").append(DividerColors.text(middleColor));
        }
        if (flip != 0) {
            out.append(' ').append(flipText("flip", flip));
        }
        if (scale != DEFAULT.scale) {
            out.append(" scale:").append(scale);
        }
        if (sections != DEFAULT.sections) {
            out.append(" sections:").append(sections);
        }
        if (!rulerAnimate && !middleAnimate) {
            out.append(" animate:false");
        } else if (!rulerAnimate) {
            out.append(" ruler_animate:false");
        } else if (!middleAnimate) {
            out.append(" middle_animate:false");
        }
        appendSide(out, "left_", left);
        appendSide(out, "right_", right);
        return out.append('}').toString();
    }

    private static void appendSide(StringBuilder out, String prefix, Side side) {
        if (!side.ruler().isEmpty()) {
            out.append(' ').append(prefix).append("ruler:").append(shortId(side.ruler()));
        }
        if (side.color() != DividerColors.NONE) {
            out.append(' ').append(prefix).append("color:").append(DividerColors.text(side.color()));
        }
        if (side.sections() != SAME) {
            out.append(' ').append(prefix).append("sections:").append(side.sections());
        }
        if (side.flip() != 0) {
            out.append(' ').append(flipText(prefix + "flip", side.flip()));
        }
    }
}
