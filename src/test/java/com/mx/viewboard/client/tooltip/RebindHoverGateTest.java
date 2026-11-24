package com.mx.viewboard.client.tooltip;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RebindHoverGateTest {
    @Test
    void finishingOrCancellingDoesNotRestorePopupUntilPointerReentry() {
        var gate = new RebindHoverGate();
        gate.block("jump", new PopupViewport.Rect(10, 20, 60, 20));
        gate.update(30, 25, true);
        assertFalse(gate.allows("jump"));
        gate.update(30, 25, false);
        assertFalse(gate.allows("jump"));
        assertTrue(gate.allows("inventory"));
        gate.update(71, 25, false);
        gate.update(30, 25, false);
        assertTrue(gate.allows("jump"));
    }

    @Test
    void movingOrResizingTheButtonWhileBindingKeepsSuppression() {
        var gate = new RebindHoverGate();
        gate.block("jump", new PopupViewport.Rect(10, 20, 60, 20));
        gate.update(200, 200, true);
        assertFalse(gate.allows("jump"));
        gate.moveSource("jump", new PopupViewport.Rect(180, 190, 60, 20));
        gate.update(200, 200, false);
        assertFalse(gate.allows("jump"));
        gate.update(0, 0, false);
        assertTrue(gate.allows("jump"));
    }
}
