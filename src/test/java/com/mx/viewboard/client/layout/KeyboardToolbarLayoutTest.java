package com.mx.viewboard.client.layout;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class KeyboardToolbarLayoutTest {
    @Test void visibleControlsFitWithoutOverlapAtDifferentGuiScalesAndLabelLengths() {
        for (int width : new int[] {320, 400, 480, 640, 960, 1920}) {
            for (int labelWidth : new int[] {120, 160, 240}) {
                for (int count : new int[] {2, 3, 4}) {
                    var boxes = KeyboardToolbarLayout.fit(width, 36, labelWidth, count);
                    assertEquals(count, boxes.size());
                    for (int i = 0; i < count; i++) {
                        var box = boxes.get(i);
                        assertTrue(box.x() >= 18 && box.x() + box.width() <= width - 18);
                        assertTrue(box.width() >= labelWidth);
                        for (int j = i + 1; j < count; j++) {
                            var other = boxes.get(j);
                            assertTrue(box.y() + box.height() <= other.y()
                                || other.y() + other.height() <= box.y()
                                || box.x() + box.width() <= other.x()
                                || other.x() + other.width() <= box.x());
                        }
                    }
                }
            }
        }
    }

    @Test void highGuiScaleUsesTwoRowsAndWideScreensUseOne() {
        var narrow = KeyboardToolbarLayout.fit(480, 36, 120, 4);
        assertEquals(36, narrow.get(1).y());
        assertEquals(60, narrow.get(2).y());
        var wide = KeyboardToolbarLayout.fit(960, 36, 120, 4);
        assertTrue(wide.stream().allMatch(b -> b.y() == 36));
    }

    @Test void readableKeyboardCanScrollToEveryRowWithoutShrinkingToDots() {
        var bounds = new KeyboardGeometry.Bounds(-0.2F, -0.2F, 27.6F, 11.4F);
        var first = KeyboardGeometry.fitScrollable(bounds, 480, 110, 220, 0);
        assertTrue(first.unitSize() >= 15);
        assertTrue(first.maxScroll() > 0);
        var last = KeyboardGeometry.fitScrollable(bounds, 480, 110, 220, Integer.MAX_VALUE);
        assertEquals(last.maxScroll(), last.offset());
        assertEquals(110, first.originY() + bounds.minY() * first.unitSize(), 0.6F);
        assertEquals(220, last.originY() + bounds.maxY() * last.unitSize(), 1.1F);
        assertEquals(first.maxScroll(), first.originY() - last.originY());
    }
}
