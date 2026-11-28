package com.mx.viewboard.client.tooltip;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TooltipHandoffTest {
    private static final PopupViewport.Rect BUTTON = new PopupViewport.Rect(200, 100, 75, 20);
    @Test void bridgesTheGapBetweenAdjacentRowsWithoutWaitingForAnotherHoverDelay() {
        assertTrue(TooltipHandoff.bridge(BUTTON, 230, 121, 16_000_000L));
        assertTrue(TooltipHandoff.bridge(BUTTON, 230, 98, 16_000_000L));
    }
    @Test void doesNotKeepAnOldPopupWhenThePointerLeavesTheColumnOrStopsInTheGap() {
        assertFalse(TooltipHandoff.bridge(BUTTON, 190, 121, 16_000_000L));
        assertFalse(TooltipHandoff.bridge(BUTTON, 230, 130, 16_000_000L));
        assertFalse(TooltipHandoff.bridge(BUTTON, 230, 121, 121_000_000L));
    }
    @Test void neverUsesPopupBoundsOrRevivesAnInactiveSource() {
        assertFalse(TooltipHandoff.bridge(null, 230, 121, 1));
        assertFalse(TooltipHandoff.bridge(BUTTON, 350, 160, 1));
        assertFalse(TooltipHandoff.bridge(BUTTON, 230, 121, -1));
    }
}
