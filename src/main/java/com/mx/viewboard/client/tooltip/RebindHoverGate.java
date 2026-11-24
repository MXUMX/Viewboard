package com.mx.viewboard.client.tooltip;

import java.util.Objects;

/** A completed/cancelled rebind needs a fresh pointer entry before showing its popup. */
public final class RebindHoverGate {
    private String blocked;
    private PopupViewport.Rect source;

    public void block(String id, PopupViewport.Rect bounds) {
        blocked = id;
        source = bounds;
    }

    public void update(double mouseX, double mouseY, boolean binding) {
        if (!binding && source != null && !source.contains(mouseX, mouseY)) {
            blocked = null;
            source = null;
        }
    }

    public void moveSource(String id, PopupViewport.Rect bounds) {
        if (Objects.equals(blocked, id)) source = bounds;
    }

    public boolean allows(String id) { return !Objects.equals(blocked, id); }
}
