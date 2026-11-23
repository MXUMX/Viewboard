package com.mx.viewboard.client.compat.controlling;

import com.mx.viewboard.client.ControlsScreenBridge;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.IntPredicate;
import net.minecraft.client.gui.components.AbstractWidget;

/** Keeps row overlays and their clicks out of Controlling's visible search suggestions. */
public final class ControllingDropdown {
    private ControllingDropdown() {}

    public static Optional<Bounds> bounds(Object screen) {
        Class<?> type = screen.getClass();
        while (type != null && !type.getName().equals("com.blamejared.controlling.client.NewKeyBindsScreen")) {
            type = type.getSuperclass();
        }
        if (type == null) {
            return Optional.empty();
        }
        try {
            var field = ControlsScreenBridge.field(type, "search");
            field.setAccessible(true);
            Object search = field.get(screen);
            if (!(search instanceof AbstractWidget editBox) || !editBox.visible || !editBox.isFocused()) {
                return Optional.empty();
            }
            Object completion = search.getClass().getMethod("autoComplete").invoke(search);
            if (!(completion instanceof AbstractWidget dropdown) || !dropdown.visible) {
                return Optional.empty();
            }
            // The widget's full height includes unused suggestion slots. Its own hit test
            // reflects only displayed suggestions, including scrolling and an empty result.
            return visibleBounds(dropdown.getX(), dropdown.getY(), dropdown.getWidth(), dropdown.getHeight(),
                offset -> dropdown.isMouseOver(dropdown.getX(), dropdown.getY() + offset));
        } catch (ReflectiveOperationException ignored) {
            // Controlling/Searchables are optional and may change their integration API.
            return Optional.empty();
        }
    }

    static Optional<Bounds> visibleBounds(int x, int y, int width, int maximumHeight, IntPredicate hitsRow) {
        if (width <= 0 || maximumHeight <= 0 || !hitsRow.test(0)) {
            return Optional.empty();
        }
        int low = 0;
        int high = maximumHeight;
        while (low < high) {
            int middle = (low + high) >>> 1;
            if (hitsRow.test(middle)) {
                low = middle + 1;
            } else {
                high = middle;
            }
        }
        return Optional.of(new Bounds(x, y, x + width, y + low));
    }

    public record Bounds(int left, int top, int right, int bottom) {
        public boolean contains(double x, double y) {
            return x >= left && x < right && y >= top && y < bottom;
        }

        public List<Bounds> uncovered(Optional<Bounds> overlay) {
            if (overlay.isEmpty()) {
                return List.of(this);
            }
            Bounds other = overlay.get();
            int x1 = Math.max(left, other.left);
            int y1 = Math.max(top, other.top);
            int x2 = Math.min(right, other.right);
            int y2 = Math.min(bottom, other.bottom);
            if (x1 >= x2 || y1 >= y2) {
                return List.of(this);
            }
            List<Bounds> regions = new ArrayList<>();
            if (top < y1) regions.add(new Bounds(left, top, right, y1));
            if (y2 < bottom) regions.add(new Bounds(left, y2, right, bottom));
            if (left < x1) regions.add(new Bounds(left, y1, x1, y2));
            if (x2 < right) regions.add(new Bounds(x2, y1, right, y2));
            return regions;
        }
    }
}
