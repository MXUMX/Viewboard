package com.mx.viewboard.client.tooltip;

import java.util.Optional;

/** All dimensions are logical GUI pixels, after Minecraft applies its GUI scale. */
public final class PopupViewport {
    public static final int MARGIN = 8;
    // Reserve the native sprite's 3px padding plus its 9px shadow margin.
    public static final int PADDING = 12;
    public static final int GAP = 2;
    private PopupViewport() {}

    public static int wrapWidth(int screenWidth) {
        return Math.min(320, screenWidth - 2 * MARGIN - 2 * PADDING - 8);
    }

    public static Optional<Plan> fit(int screenWidth, int screenHeight, int mouseX, int mouseY,
                                    int naturalWidth, int titleLines, int bodyLines, int lineHeight) {
        return fit(screenWidth, screenHeight, mouseX, mouseY, naturalWidth, titleLines, bodyLines, lineHeight, false);
    }

    public static Optional<Plan> fit(int screenWidth, int screenHeight, int mouseX, int mouseY,
                                    int naturalWidth, int titleLines, int bodyLines, int lineHeight, boolean separateSections) {
        int cap = wrapWidth(screenWidth);
        if (cap < 96 || naturalWidth > cap || titleLines < 1 || bodyLines < 1 || lineHeight < 1) {
            return Optional.empty();
        }
        int available = screenHeight - 2 * MARGIN - 2 * PADDING - titleLines * lineHeight - GAP;
        // A decorative blank row must never introduce scrolling or displace a binding.
        int sectionGap = separateSections && (long) bodyLines * lineHeight + lineHeight <= available ? lineHeight : 0;
        int gap = GAP + sectionGap;
        available -= sectionGap;
        boolean scrollable = (long) bodyLines * lineHeight > available;
        int footer = scrollable ? lineHeight + GAP : 0;
        int rows = Math.min(bodyLines, Math.max(0, (available - footer) / lineHeight));
        if (rows < (scrollable ? 2 : 1)) return Optional.empty();
        int textWidth = Math.max(1, naturalWidth);
        int width = textWidth + 2 * PADDING + (scrollable ? 8 : 0);
        int height = 2 * PADDING + titleLines * lineHeight + gap + rows * lineHeight + footer;
        // Native Minecraft positions the text 12px right and 12px above the pointer.
        // Bounds also include the native frame/shadow so screen-edge clamping stays safe.
        int x = mouseX + 12 - PADDING;
        if (x + width > screenWidth - MARGIN) x = mouseX - 12 - width + PADDING;
        x = Math.max(MARGIN, Math.min(x, screenWidth - MARGIN - width));
        int y = mouseY - 12 - PADDING;
        y = Math.max(MARGIN, Math.min(y, screenHeight - MARGIN - height));
        return Optional.of(new Plan(new Rect(x, y, width, height), y + PADDING + titleLines * lineHeight + gap,
            rows, bodyLines - rows, textWidth, lineHeight));
    }

    public record Rect(int x, int y, int width, int height) {
        public boolean contains(double px, double py) {
            return px >= x && px < x + width && py >= y && py < y + height;
        }
    }

    public record Plan(Rect bounds, int bodyTop, int visibleLines, int maxScroll, int textWidth, int lineHeight) {
        public int bodyBottom() { return bodyTop + visibleLines * lineHeight; }
        public int clampScroll(int offset) { return Math.max(0, Math.min(offset, maxScroll)); }
    }
}
