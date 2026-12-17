package dev.rylex.questaddons.client;

import dev.rylex.questaddons.client.DividerDesign.Part;
import dev.rylex.questaddons.client.DividerDesign.Section;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public record DividerRender(
        DividerTag tag, DividerDesign leftRuler, DividerDesign rightRuler, Optional<DividerDesign> middleSource) {
    public static DividerRender of(DividerTag tag) {
        return new DividerRender(
                tag,
                DividerDesigns.byId(tag.rulerDesign(true), tag.rulerAnimate()),
                DividerDesigns.byId(tag.rulerDesign(false), tag.rulerAnimate()),
                tag.middleDesign()
                        .map(id -> DividerDesigns.byId(id, tag.middleAnimate()))
                        .filter(design -> design.middle().isPresent()));
    }

    public boolean rulerAnimated() {
        return leftRuler.animation().isPresent() || rightRuler.animation().isPresent();
    }

    public boolean middleAnimated() {
        return middleSource.flatMap(DividerDesign::animation).isPresent();
    }

    private Optional<Part> middlePart() {
        return middleSource.flatMap(DividerDesign::middle);
    }

    private DividerDesign source(boolean isLeft) {
        return isLeft ? leftRuler : rightRuler;
    }

    private boolean sectioned(boolean isLeft) {
        int own = tag.side(isLeft).sections();
        return own == DividerTag.SAME ? tag.sections() > 0 : own > 0;
    }

    private int rulerHeight(boolean isLeft) {
        DividerDesign source = source(isLeft);
        if (sectioned(isLeft)) {
            return source.stretchable().map(section -> section.part().height()).orElse(0);
        }
        return source.ruler().map(Part::height).orElse(0);
    }

    public int partHeight() {
        return Math.max(
                Math.max(rulerHeight(true), rulerHeight(false)),
                middlePart().map(part -> part.height() * tag.scale()).orElse(0));
    }

    public int height() {
        return DividerLayout.height(tag.spacing(), partHeight());
    }

    public void draw(GuiGraphicsExtractor graphics, int x, int y, int w, int h) {
        int scale = tag.scale();
        Optional<Part> middle = middlePart();
        DividerLayout.Placement placement = DividerLayout.place(
                w,
                tag.align(),
                tag.width(),
                middle.map(part -> part.width() * scale).orElse(0));
        List<DividerLayout.Segment> segments = placement.ruler();
        int[] shared = DividerLayout.sectionCounts(segments, tag.sections());
        for (int i = 0; i < segments.size(); i++) {
            DividerLayout.Segment segment = segments.get(i);
            boolean isLeft = segment.fromEnd();
            int own = tag.side(isLeft).sections();
            int count = own == DividerTag.SAME ? shared[i] : own;
            drawSide(graphics, segment, isLeft, count, x, y, h);
        }
        middle.ifPresent(part -> middleSource
                .get()
                .paint(
                        graphics,
                        part,
                        0,
                        part.width(),
                        x + placement.middle().x(),
                        y + (h - part.height() * scale) / 2,
                        part.width() * scale,
                        part.height() * scale,
                        tag.flip(),
                        tag.middleTint()));
    }

    private void drawSide(
            GuiGraphicsExtractor graphics,
            DividerLayout.Segment segment,
            boolean isLeft,
            int count,
            int x,
            int y,
            int h) {
        DividerDesign source = source(isLeft);
        int tint = tag.rulerTint(isLeft);
        int flip = tag.rulerFlip(isLeft);
        boolean mirrored = (flip & DividerTag.FLIP_H) != 0;
        if (count > 0) {
            source.stretchable().ifPresent(section -> {
                int top = y + (h - section.part().height()) / 2;
                for (DividerLayout.Segment slice : DividerLayout.slices(segment, count)) {
                    drawSection(graphics, source, section, x + slice.x(), top, slice.width(), flip, tint);
                }
            });
            return;
        }
        source.ruler().ifPresent(part -> {
            int top = y + (h - part.height()) / 2;
            for (DividerLayout.Tile tile : DividerLayout.tiles(segment, part.width())) {
                source.paint(
                        graphics,
                        part,
                        mirrored ? part.width() - tile.offset() - tile.width() : tile.offset(),
                        tile.width(),
                        x + tile.x(),
                        top,
                        tile.width(),
                        part.height(),
                        flip,
                        tint);
            }
        });
    }

    private static void drawSection(
            GuiGraphicsExtractor graphics,
            DividerDesign source,
            Section section,
            int x,
            int y,
            int w,
            int flip,
            int tint) {
        boolean mirrored = (flip & DividerTag.FLIP_H) != 0;
        Part part = section.part();
        int left = section.left();
        int right = section.right();
        int body = part.width() - left - right;
        if ((left > 0 || right > 0) && w > left + right) {
            int first = mirrored ? right : left;
            int last = mirrored ? left : right;
            source.paint(
                    graphics, part, mirrored ? part.width() - right : 0, first, x, y, first, part.height(), flip, tint);
            source.paint(graphics, part, left, body, x + first, y, w - left - right, part.height(), flip, tint);
            source.paint(
                    graphics,
                    part,
                    mirrored ? 0 : part.width() - right,
                    last,
                    x + w - last,
                    y,
                    last,
                    part.height(),
                    flip,
                    tint);
        } else {
            source.paint(graphics, part, 0, part.width(), x, y, w, part.height(), flip, tint);
        }
    }
}
