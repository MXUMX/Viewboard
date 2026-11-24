package com.mx.viewboard.client.layout;

import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KeyboardGeometryTest {
    @Test
    void includesOutlinesAboveAndLeftOfTheFirstKey() {
        var bounds = KeyboardGeometry.bounds(List.of(
            new VisualSection("keyboard", -0.25F, -0.25F, 26.9F, 8.9F),
            new VisualSection("mouse", 8.05F, 8.55F, 10.3F, 1.5F)
        ));
        assertEquals(-0.25F, bounds.minX());
        assertEquals(-0.25F, bounds.minY());
        assertEquals(26.9F, bounds.width(), 0.001F);
        assertEquals(10.3F, bounds.height(), 0.001F);
    }

    @Test
    void centersVisibleEdgesAndFitsAtDifferentWindowSizesAndCustomRowCounts() {
        for (int width : new int[] {320, 640, 960, 1920}) {
            for (float bottom : new float[] {10.05F, 13.65F, 20.85F}) {
                var bounds = new KeyboardGeometry.Bounds(-0.25F, -0.25F, 26.65F, bottom);
                var placement = KeyboardGeometry.fit(bounds, width, 90, 450);
                float left = placement.originX() + bounds.minX() * placement.unitSize();
                float right = placement.originX() + bounds.maxX() * placement.unitSize();
                float top = placement.originY() + bounds.minY() * placement.unitSize();
                float end = placement.originY() + bounds.maxY() * placement.unitSize();
                assertEquals(width / 2.0F, (left + right) / 2, 0.5F);
                assertEquals(270.0F, (top + end) / 2, 0.5F);
                assertTrue(left >= 23.5F && right <= width - 23.5F);
                assertTrue(top >= 89.5F && end <= 450.5F);
            }
        }
    }

    @Test
    void declinesToRenderWhenEvenOneLayoutUnitCannotFit() {
        var bounds = new KeyboardGeometry.Bounds(-0.2F, -0.2F, 27.6F, 15.6F);
        assertEquals(0, KeyboardGeometry.fit(bounds, 70, 90, 95).unitSize());
    }
}
