package com.mx.viewboard.client.tooltip;

import com.mx.viewboard.client.KeybindTooltips;
import com.mx.viewboard.client.KeyboardViewScreen;
import java.lang.ref.WeakReference;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/** A screen-level final pass, outside list scissors, with a sticky title and scrollable body. */
public final class ViewBoardPopup {
    private static final Map<Screen, State> STATES = new WeakHashMap<>();
    private static WeakReference<Screen> lastScreen = new WeakReference<>(null);
    private static final long CROSSING_GRACE_NANOS = 180_000_000L;
    private ViewBoardPopup() {}

    public static boolean supports(Screen screen) {
        return screen instanceof KeyBindsScreen || screen instanceof KeyboardViewScreen;
    }

    public static PopupViewport.Rect bounds(Button button) {
        return new PopupViewport.Rect(button.getX(), button.getY(), button.getWidth(), button.getHeight());
    }

    public static void noteBinding(Screen screen, String id, Button button) {
        State state = STATES.computeIfAbsent(screen, unused -> new State());
        state.gate.block(id, bounds(button));
        state.blockedButton = new WeakReference<>(button);
        state.blockedId = id;
        state.clear();
    }

    public static void noteCapture(Screen screen) {
        if (!(screen instanceof KeyBindsScreen controls) || controls.selectedKey == null) return;
        State state = STATES.get(screen);
        if (state == null) return;
        var reference = state.sources.get(controls.selectedKey.getName());
        Button button = reference == null ? null : reference.get();
        if (button != null) noteBinding(screen, controls.selectedKey.getName(), button);
        else state.clear();
    }

    public static void updateSource(Screen screen, String id, Button button) {
        State state = STATES.computeIfAbsent(screen, unused -> new State());
        state.sources.put(id, new WeakReference<>(button));
        if (id.equals(state.blockedId)) {
            state.blockedButton = new WeakReference<>(button);
            state.gate.moveSource(id, bounds(button));
        }
    }

    public static void beginFrame(Screen screen, int mouseX, int mouseY) {
        Screen current = Minecraft.getInstance().screen;
        if (current != lastScreen.get()) {
            lastScreen = new WeakReference<>(current);
            State previous = STATES.get(current);
            if (previous != null) previous.clear();
        }
        if (!supports(screen) || current != screen) return;
        State state = STATES.computeIfAbsent(screen, unused -> new State());
        state.mouseX = mouseX;
        state.mouseY = mouseY;
        state.pending = null;
        boolean binding = screen instanceof KeyBindsScreen controls && controls.selectedKey != null;
        if (binding) noteCapture(screen);
        Button blocked = state.blockedButton.get();
        if (blocked != null) state.gate.moveSource(state.blockedId, bounds(blocked));
        state.gate.update(mouseX, mouseY, binding);
    }

    public static void offer(Screen screen, String id, KeybindTooltips.Content content, PopupViewport.Rect source) {
        if (Minecraft.getInstance().screen != screen) return;
        State state = STATES.get(screen);
        if (state == null || !source.contains(state.mouseX, state.mouseY) || !state.gate.allows(id)) return;
        if (screen instanceof KeyBindsScreen controls && controls.selectedKey != null) return;
        state.pending = new Candidate(id, content, source);
    }

    public static boolean scroll(Screen screen, double mouseX, double mouseY, double delta) {
        State state = STATES.get(screen);
        if (state == null || state.active == null || state.plan == null || state.plan.maxScroll() == 0
            || delta == 0 || (screen instanceof KeyBindsScreen controls && controls.selectedKey != null)) return false;
        if (!state.plan.bounds().contains(mouseX, mouseY) && !state.active.source().contains(mouseX, mouseY)) return false;
        int step = Math.max(1, (int) Math.ceil(Math.abs(delta) * 3));
        state.offset = state.plan.clampScroll(state.offset + (delta > 0 ? -step : step));
        state.lastHover = System.nanoTime();
        return true;
    }

    public static void render(Screen screen, GuiGraphics graphics, int mouseX, int mouseY) {
        if (!supports(screen) || Minecraft.getInstance().screen != screen) return;
        State state = STATES.get(screen);
        if (state == null || (screen instanceof KeyBindsScreen controls && controls.selectedKey != null)) return;
        long now = System.nanoTime();
        boolean overPopup = state.plan != null && state.plan.bounds().contains(mouseX, mouseY);
        if (state.pending != null && (!overPopup || state.active == null || state.active.id().equals(state.pending.id()))) {
            if (state.active == null || !state.active.id().equals(state.pending.id())
                || !state.active.content().equals(state.pending.content())) {
                state.offset = 0;
                state.anchorX = mouseX;
                state.anchorY = mouseY;
            }
            state.active = state.pending;
            state.lastHover = now;
        } else if (overPopup) {
            state.lastHover = now;
        } else if (now - state.lastHover > CROSSING_GRACE_NANOS) {
            state.clear();
        }
        if (state.active == null) return;
        Font font = Minecraft.getInstance().font;
        int wrapWidth = PopupViewport.wrapWidth(screen.width);
        if (wrapWidth < 96) { state.plan = null; return; }
        List<FormattedCharSequence> title = font.split(state.active.content().title(), wrapWidth);
        List<FormattedCharSequence> body = state.active.content().body().stream()
            .flatMap(line -> font.split(line, wrapWidth).stream()).toList();
        int naturalWidth = Math.max(96, Math.max(title.stream().mapToInt(font::width).max().orElse(0),
            body.stream().mapToInt(font::width).max().orElse(0)));
        state.plan = PopupViewport.fit(screen.width, screen.height, state.anchorX, state.anchorY,
            naturalWidth, title.size(), body.size(), font.lineHeight + 1,
            state.active.content().body().size() > 1).orElse(null);
        if (state.plan == null) return;
        if (state.plan.maxScroll() > 0) {
            int footerWidth = font.width(Component.translatable("viewboard.tooltip.scroll", body.size(), body.size(), body.size()));
            int width = Math.max(naturalWidth, Math.min(wrapWidth, footerWidth));
            state.plan = PopupViewport.fit(screen.width, screen.height, state.anchorX, state.anchorY,
                width, title.size(), body.size(), font.lineHeight + 1,
                state.active.content().body().size() > 1).orElseThrow();
        }
        state.offset = state.plan.clampScroll(state.offset);
        draw(graphics, font, title, body, state);
    }

    private static void draw(GuiGraphics graphics, Font font, List<FormattedCharSequence> title,
                             List<FormattedCharSequence> body, State state) {
        var plan = state.plan;
        var box = plan.bounds();
        graphics.flush();
        graphics.pose().pushPose();
        graphics.pose().translate(0.0F, 0.0F, 1000.0F);
        try {
            graphics.fill(box.x(), box.y(), box.x() + box.width(), box.y() + box.height(), 0xFA100A18);
            graphics.fill(box.x(), box.y(), box.x() + box.width(), box.y() + 1, 0xFF65507D);
            graphics.fill(box.x(), box.y() + box.height() - 1, box.x() + box.width(), box.y() + box.height(), 0xFF453456);
            graphics.fill(box.x(), box.y(), box.x() + 1, box.y() + box.height(), 0xFF554068);
            graphics.fill(box.x() + box.width() - 1, box.y(), box.x() + box.width(), box.y() + box.height(), 0xFF554068);
            int x = box.x() + PopupViewport.PADDING;
            int y = box.y() + PopupViewport.PADDING;
            for (var line : title) {
                graphics.drawString(font, line, x, y, 0xFFE6E8EC, false);
                y += plan.lineHeight();
            }
            // Draw whole wrapped rows only: no text crosses the viewport and no list scissor can leak.
            y = plan.bodyTop();
            for (int index = state.offset; index < state.offset + plan.visibleLines(); index++) {
                graphics.drawString(font, body.get(index), x, y, 0xFFE6E8EC, false);
                y += plan.lineHeight();
            }
            if (plan.maxScroll() > 0) {
                int trackX = box.x() + box.width() - PopupViewport.PADDING - 2;
                int trackHeight = plan.bodyBottom() - plan.bodyTop();
                int thumbHeight = Math.max(4, trackHeight * plan.visibleLines() / body.size());
                int thumbTop = plan.bodyTop() + (trackHeight - thumbHeight) * state.offset / plan.maxScroll();
                graphics.fill(trackX, plan.bodyTop(), trackX + 2, plan.bodyBottom(), 0xFF38303F);
                graphics.fill(trackX, thumbTop, trackX + 2, thumbTop + thumbHeight, 0xFFB7A6C8);
                var footer = Component.translatable("viewboard.tooltip.scroll", state.offset + 1,
                    state.offset + plan.visibleLines(), body.size());
                var footerLines = font.split(footer, plan.textWidth());
                if (!footerLines.isEmpty()) graphics.drawString(font, footerLines.get(0), x,
                    plan.bodyBottom() + PopupViewport.GAP, 0xFFADB4BF, false);
            }
        } finally {
            graphics.flush();
            graphics.pose().popPose();
        }
    }

    private record Candidate(String id, KeybindTooltips.Content content, PopupViewport.Rect source) {}
    private static final class State {
        private final RebindHoverGate gate = new RebindHoverGate();
        private final Map<String, WeakReference<Button>> sources = new HashMap<>();
        private WeakReference<Button> blockedButton = new WeakReference<>(null);
        private String blockedId;
        private Candidate pending;
        private Candidate active;
        private PopupViewport.Plan plan;
        private int mouseX, mouseY, anchorX, anchorY, offset;
        private long lastHover;
        private void clear() { active = null; pending = null; plan = null; offset = 0; }
    }
}
