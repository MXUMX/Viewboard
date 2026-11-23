package com.mx.viewboard.client.compat.controlling;

import java.util.Optional;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ControllingDropdownTest {
    @Test
    void clipsOnlyTheVisibleSuggestionsInsteadOfTheFullWidgetHeight() {
        var bounds = ControllingDropdown.visibleBounds(338, 73, 339, 77, offset -> offset < 33).orElseThrow();
        assertEquals(106, bounds.bottom());
        assertTrue(bounds.contains(598, 105), "a click on the dropdown must not reach the G button");
        assertFalse(bounds.contains(598, 106), "the rest of the G button must remain clickable");
        assertTrue(ControllingDropdown.visibleBounds(338, 73, 339, 77, offset -> false).isEmpty());
        assertEquals(150, ControllingDropdown.visibleBounds(338, 73, 339, 77, offset -> true).orElseThrow().bottom());
    }

    @Test
    void preservesEveryListPixelOutsideTheDropdownWithoutDrawingInsideIt() {
        var list = new ControllingDropdown.Bounds(250, 80, 780, 488);
        var dropdown = new ControllingDropdown.Bounds(338, 73, 677, 106);
        var regions = list.uncovered(Optional.of(dropdown));
        for (int x = list.left(); x < list.right(); x++) {
            for (int y = list.top(); y < list.bottom(); y++) {
                final int px = x, py = y;
                long coveringRegions = regions.stream().filter(region -> region.contains(px, py)).count();
                assertEquals(dropdown.contains(x, y) ? 0 : 1, coveringRegions, "incorrect coverage at " + x + "," + y);
            }
        }
    }

    @Test
    void leavesTheListIntactWithoutOverlapAndHandlesCompleteOcclusion() {
        var list = new ControllingDropdown.Bounds(10, 10, 20, 20);
        assertEquals(java.util.List.of(list), list.uncovered(Optional.empty()));
        assertEquals(java.util.List.of(list), list.uncovered(Optional.of(new ControllingDropdown.Bounds(20, 10, 30, 20))));
        assertTrue(list.uncovered(Optional.of(new ControllingDropdown.Bounds(0, 0, 30, 30))).isEmpty());
    }
}
