package com.mx.viewboard.client.tooltip;

/** Bridge only the tiny vertical gap between key buttons, never the popup's own bounds. */
public final class TooltipHandoff {
    private TooltipHandoff() {}
    public static boolean bridge(PopupViewport.Rect previous, int mouseX, int mouseY, long elapsedNanos) {
        if (previous == null || elapsedNanos < 0 || elapsedNanos > 120_000_000L) return false;
        return mouseX >= previous.x() && mouseX < previous.x() + previous.width()
            && mouseY >= previous.y() - 4 && mouseY < previous.y() + previous.height() + 4;
    }
}
