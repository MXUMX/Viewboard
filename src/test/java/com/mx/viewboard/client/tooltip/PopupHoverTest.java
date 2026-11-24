package com.mx.viewboard.client.tooltip;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PopupHoverTest {
    private static final PopupViewport.Rect SOURCE = new PopupViewport.Rect(100, 150, 100, 40);
    private static final PopupViewport.Rect POPUP = new PopupViewport.Rect(125, 130, 150, 100);

    @Test
    void followsEveryPointerMovementWithinTheSameSourceEvenWhenPopupOverlapsIt() {
        for (boolean scrollable : new boolean[] {false, true}) {
            var hover = new PopupHover();
            assertEquals(PopupHover.Action.FOLLOW, hover.update(110, 160, SOURCE, null, scrollable, true, 0));
            assertEquals(PopupHover.Action.FOLLOW, hover.update(140, 175, SOURCE, POPUP, scrollable, true, 1));
            assertEquals(140, hover.anchorX());
            assertEquals(175, hover.anchorY());
        }
    }

    @Test
    void ordinaryTooltipsDoNotPinOrLingerWhenThePointerLeavesTheSource() {
        var hover = new PopupHover();
        hover.update(110, 160, SOURCE, null, false, true, 0);
        assertEquals(PopupHover.Action.FOLLOW, hover.update(230, 160, SOURCE, POPUP, false, true, 1));
        assertEquals(230, hover.anchorX());
        assertEquals(PopupHover.Action.HIDE, hover.update(250, 180, SOURCE, POPUP, false, false, 2));
    }

    @Test
    void scrollableTooltipStaysPutWhileEnteredAndFollowsAgainOnReturningToSource() {
        var hover = new PopupHover();
        hover.update(110, 160, SOURCE, null, true, true, 0);
        // Another key can be behind the popup: it must not replace the popup being scrolled.
        assertEquals(PopupHover.Action.HOLD, hover.update(230, 160, SOURCE, POPUP, true, true, 1));
        assertEquals(110, hover.anchorX());
        assertEquals(160, hover.anchorY());
        assertEquals(PopupHover.Action.HOLD, hover.update(240, 200, SOURCE, POPUP, true, false, 2));
        assertEquals(PopupHover.Action.FOLLOW, hover.update(140, 175, SOURCE, POPUP, true, true, 3));
        assertEquals(140, hover.anchorX());
        assertEquals(175, hover.anchorY());
    }

    @Test
    void onlyScrollableTooltipsAllowTimeToCrossTheGap() {
        var hover = new PopupHover();
        hover.update(110, 160, SOURCE, null, true, true, 0);
        assertEquals(PopupHover.Action.HOLD, hover.update(210, 120, SOURCE, POPUP, true, false, 100_000_000L));
        assertEquals(PopupHover.Action.HIDE, hover.update(210, 120, SOURCE, POPUP, true, false, 181_000_000L));
        hover.update(110, 160, SOURCE, null, true, true, 200_000_000L);
        hover.reset();
        assertEquals(PopupHover.Action.HIDE, hover.update(230, 160, SOURCE, POPUP, true, false, 200_000_001L));
    }
}
