package com.mx.viewboard.client.tooltip;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PopupViewportTest {
    private static final int TEXT_WIDTH = Math.min(280, PopupViewport.wrapWidth(320));
    @Test
    void staysInsideScaledViewportAtEveryPointerEdge() {
        for (int width : new int[] {240, 320, 480, 640, 960, 1920}) {
            for (int height : new int[] {180, 240, 480, 1080}) {
                for (int x : new int[] {0, width / 2, width - 1}) {
                    for (int y : new int[] {0, height / 2, height - 1}) {
                        for (int rows : new int[] {1, 12, 100}) {
                            var plan = PopupViewport.fit(width, height, x, y,
                                Math.min(280, PopupViewport.wrapWidth(width)), 1, rows, 10).orElseThrow();
                            var box = plan.bounds();
                            assertTrue(box.x() >= 8 && box.x() + box.width() <= width - 8);
                            assertTrue(box.y() >= 8 && box.y() + box.height() <= height - 8);
                            assertTrue(plan.bodyTop() >= box.y() + PopupViewport.PADDING);
                            assertTrue(plan.bodyBottom() <= box.y() + box.height() - PopupViewport.PADDING);
                            assertEquals(rows, plan.maxScroll() + plan.visibleLines());
                        }
                    }
                }
            }
        }
    }

    @Test
    void scrollsTallContentAndClampsAfterResize() {
        var small = PopupViewport.fit(320, 180, 319, 179, TEXT_WIDTH, 1, 100, 10).orElseThrow();
        assertTrue(small.maxScroll() > 0);
        assertEquals(0, small.clampScroll(-99));
        assertEquals(small.maxScroll(), small.clampScroll(999));
        var large = PopupViewport.fit(960, 1400, 400, 400, TEXT_WIDTH, 1, 100, 10).orElseThrow();
        assertEquals(0, large.maxScroll());
        assertEquals(0, large.clampScroll(small.maxScroll()));
    }

    @Test
    void hidesWhenThereIsNoRoomForAReadableTitleAndBody() {
        assertTrue(PopupViewport.fit(120, 300, 60, 150, 80, 1, 1, 10).isEmpty());
        assertTrue(PopupViewport.fit(320, 65, 160, 20, TEXT_WIDTH, 1, 100, 10).isEmpty());
        assertTrue(PopupViewport.fit(320, 180, 160, 20, TEXT_WIDTH, 15, 100, 10).isEmpty());
        assertTrue(PopupViewport.fit(320, 180, 160, 20, 400, 1, 1, 10).isEmpty());
        assertTrue(PopupViewport.fit(320, 180, 160, 20, TEXT_WIDTH, 1, 0, 10).isEmpty());
    }

    @Test
    void addsBlankRowOnlyWhenTheEntireTooltipStillFits() {
        for (int lineHeight : new int[] {9, 10, 12, 18}) {
            int titleLines = 2;
            int bodyLines = 7;
            int exactHeight = 2 * PopupViewport.MARGIN + 2 * PopupViewport.PADDING
                + (titleLines + bodyLines + 1) * lineHeight + PopupViewport.GAP;
            var spaced = PopupViewport.fit(320, exactHeight, 319, exactHeight - 1,
                TEXT_WIDTH, titleLines, bodyLines, lineHeight, true).orElseThrow();
            var tight = PopupViewport.fit(320, exactHeight - 1, 319, exactHeight - 2,
                TEXT_WIDTH, titleLines, bodyLines, lineHeight, true).orElseThrow();
            var plain = PopupViewport.fit(320, exactHeight, 319, exactHeight - 1,
                TEXT_WIDTH, titleLines, bodyLines, lineHeight).orElseThrow();
            assertEquals(PopupViewport.PADDING + titleLines * lineHeight + PopupViewport.GAP + lineHeight,
                spaced.bodyTop() - spaced.bounds().y());
            assertEquals(PopupViewport.PADDING + titleLines * lineHeight + PopupViewport.GAP,
                tight.bodyTop() - tight.bounds().y());
            assertEquals(plain.bounds().height() + lineHeight, spaced.bounds().height());
            assertEquals(bodyLines, spaced.visibleLines());
            assertEquals(bodyLines, tight.visibleLines());
            assertEquals(0, spaced.maxScroll());
            assertEquals(0, tight.maxScroll());
            assertEquals(PopupViewport.MARGIN, spaced.bounds().y());
            assertEquals(exactHeight - PopupViewport.MARGIN, spaced.bounds().y() + spaced.bounds().height());
        }
    }

    @Test
    void omitsBlankRowOnScrollablePopupsWithoutReducingVisibleContent() {
        var plain = PopupViewport.fit(320, 180, 319, 179, TEXT_WIDTH, 1, 100, 10).orElseThrow();
        var requested = PopupViewport.fit(320, 180, 319, 179, TEXT_WIDTH, 1, 100, 10, true).orElseThrow();
        assertEquals(plain, requested);
    }

    @Test
    void followsTheNativeCursorOffsetAndUsesTheMeasuredTextWidth() {
        var first = PopupViewport.fit(960, 480, 200, 200, 30, 1, 1, 10).orElseThrow();
        var moved = PopupViewport.fit(960, 480, 213, 207, 30, 1, 1, 10).orElseThrow();
        assertEquals(212, first.bounds().x() + PopupViewport.PADDING);
        assertEquals(188, first.bounds().y() + PopupViewport.PADDING);
        assertEquals(13, moved.bounds().x() - first.bounds().x());
        assertEquals(7, moved.bounds().y() - first.bounds().y());
        assertEquals(30, first.textWidth());
        assertEquals(30 + 2 * PopupViewport.PADDING, first.bounds().width());
    }

    @Test
    void tallTooltipStillFollowsTheCursorWhenItsBoundsCoverTheCursor() {
        var first = PopupViewport.fit(960, 180, 200, 90, 280, 1, 100, 10).orElseThrow();
        assertTrue(first.maxScroll() > 0);
        assertTrue(first.bounds().contains(220, 95));
        var moved = PopupViewport.fit(960, 180, 220, 95, 280, 1, 100, 10).orElseThrow();
        assertEquals(20, moved.bounds().x() - first.bounds().x());
        assertEquals(first.visibleLines(), moved.visibleLines());
        assertEquals(first.maxScroll(), moved.maxScroll());
        assertTrue(moved.bounds().y() >= PopupViewport.MARGIN);
        assertTrue(moved.bounds().y() + moved.bounds().height() <= 180 - PopupViewport.MARGIN);
    }

}
