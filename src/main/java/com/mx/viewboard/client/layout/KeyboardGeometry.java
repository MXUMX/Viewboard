package com.mx.viewboard.client.layout;

import java.util.List;

/** Measures and centers the actual visible section outlines, including negative offsets. */
public final class KeyboardGeometry {
    private KeyboardGeometry() {}

    public static Bounds bounds(List<VisualSection> sections) {
        float minX = Float.POSITIVE_INFINITY, minY = Float.POSITIVE_INFINITY;
        float maxX = Float.NEGATIVE_INFINITY, maxY = Float.NEGATIVE_INFINITY;
        for (VisualSection section : sections) {
            minX = Math.min(minX, section.xUnits());
            minY = Math.min(minY, section.yUnits());
            maxX = Math.max(maxX, section.xUnits() + section.widthUnits());
            maxY = Math.max(maxY, section.yUnits() + section.heightUnits());
        }
        return sections.isEmpty() ? new Bounds(0, 0, 0, 0) : new Bounds(minX, minY, maxX, maxY);
    }

    public static Placement fit(Bounds bounds, int screenWidth, int contentTop, int contentBottom) {
        float availableWidth = Math.max(1, screenWidth - 48.0F);
        float availableHeight = Math.max(1, contentBottom - contentTop);
        int unitSize = Math.max(0, (int) Math.floor(Math.min(
            availableWidth / bounds.width(), availableHeight / bounds.height())));
        float originX = (screenWidth - bounds.width() * unitSize) / 2.0F - bounds.minX() * unitSize;
        float originY = contentTop + (contentBottom - contentTop - bounds.height() * unitSize) / 2.0F
            - bounds.minY() * unitSize;
        return new Placement(unitSize, Math.round(originX), Math.round(originY));
    }

    /** Preserve readable keys when height is scarce; the caller clips and scrolls the viewport. */
    public static ScrollPlacement fitScrollable(Bounds bounds, int screenWidth, int top, int bottom, int offset) {
        var fitted = fit(bounds, screenWidth, top, bottom);
        int widthFit = Math.max(0, (int) Math.floor(Math.max(0, screenWidth - 48) / bounds.width()));
        int unit = Math.min(widthFit, Math.max(18, fitted.unitSize()));
        int maxScroll = Math.max(0, (int) Math.ceil(bounds.height() * unit) - Math.max(0, bottom - top));
        int scroll = Math.max(0, Math.min(offset, maxScroll));
        int x = Math.round((screenWidth - bounds.width() * unit) / 2 - bounds.minX() * unit);
        int y = maxScroll == 0 ? fitted.originY() : Math.round(top - bounds.minY() * unit) - scroll;
        return new ScrollPlacement(unit, x, y, scroll, maxScroll);
    }

    public record ScrollPlacement(int unitSize, int originX, int originY, int offset, int maxScroll) {}

    public record Bounds(float minX, float minY, float maxX, float maxY) {
        public float width() { return maxX - minX; }
        public float height() { return maxY - minY; }
    }

    public record Placement(int unitSize, int originX, int originY) {}
}
