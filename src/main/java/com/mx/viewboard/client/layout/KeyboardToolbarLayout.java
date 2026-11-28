package com.mx.viewboard.client.layout;

import java.util.ArrayList;
import java.util.List;

/** Lay out only visible controls, using the current scaled GUI width and measured labels. */
public final class KeyboardToolbarLayout {
    private KeyboardToolbarLayout() {}
    public static List<Box> fit(int screenWidth, int top, int preferredWidth, int count) {
        if (count == 0) return List.of();
        int available = Math.max(1, screenWidth - 36);
        int width = Math.min(available, Math.max(120, preferredWidth));
        int maxColumns = Math.max(1, Math.min(count, (available + 8) / (width + 8)));
        int rows = (count + maxColumns - 1) / maxColumns;
        int columns = (count + rows - 1) / rows;
        List<Box> boxes = new ArrayList<>();
        for (int index = 0; index < count; index++) {
            int column = index % columns;
            int rowCount = Math.min(columns, count - index + column);
            int gap = rowCount > 1 ? (available - rowCount * width) / (rowCount - 1) : 0;
            int left = rowCount == 1 ? (screenWidth - width) / 2 : 18 + column * (width + gap);
            boxes.add(new Box(left, top + index / columns * 24, width, 20));
        }
        return List.copyOf(boxes);
    }
    public record Box(int x, int y, int width, int height) {}
}
