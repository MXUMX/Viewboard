package com.mx.viewboard.client.tooltip;

/** Normal tooltips follow the pointer; only scrollable bodies can be entered and held still. */
public final class PopupHover {
    private static final long CROSSING_GRACE_NANOS = 180_000_000L;
    private int anchorX, anchorY;
    private long lastHover;
    private boolean visible;

    public enum Action { FOLLOW, HOLD, HIDE }

    public Action update(int mouseX, int mouseY, PopupViewport.Rect source, PopupViewport.Rect popup,
                         boolean scrollable, boolean offeredSource, long now) {
        boolean overSource = source != null && source.contains(mouseX, mouseY);
        if (visible && scrollable && popup != null && popup.contains(mouseX, mouseY) && !overSource) {
            touch(now);
            return Action.HOLD;
        }
        if (offeredSource) {
            anchorX = mouseX;
            anchorY = mouseY;
            visible = true;
            touch(now);
            return Action.FOLLOW;
        }
        if (visible && scrollable && now - lastHover <= CROSSING_GRACE_NANOS) return Action.HOLD;
        reset();
        return Action.HIDE;
    }

    public void touch(long now) { lastHover = now; }
    public int anchorX() { return anchorX; }
    public int anchorY() { return anchorY; }
    public void reset() { visible = false; }
}
