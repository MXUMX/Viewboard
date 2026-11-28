package com.mx.viewboard.client.layout;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ManagementScreenLayoutTest {
    @Test void groupPanelEndsAtTheFooterAndKeepsItsControlsReachableInShortWindows() {
        for (int width : new int[] {320, 480, 960}) {
            for (int height : new int[] {240, 270, 480, 1080}) {
                var frame = ManagementScreenLayout.fit(height, 9, 2, width < 380 ? 2 : 1);
                var panel = ManagementScreenLayout.panel(width, frame);
                assertTrue(panel.x() >= 12);
                assertTrue(panel.x() + panel.width() <= width - 12);
                assertEquals(frame.footerTop(), panel.y() + panel.height());
                assertTrue(panel.height() >= 184);
            }
        }
    }

    @Test void headerTextAndToolbarNeverCrossTheListSeparator() {
        for (int height : new int[] {240, 270, 480, 1080}) {
            for (int lines : new int[] {0, 1, 2}) {
                for (int rows : new int[] {1, 2}) {
                    var plan = ManagementScreenLayout.fit(height, 9, lines, rows);
                    assertTrue(plan.titleY() + 9 < plan.subtitleY());
                    assertTrue(plan.subtitleY() + lines * 10 <= plan.toolbarTop());
                    assertTrue(plan.toolbarTop() + (rows - 1) * 24 + 20 < plan.listTop());
                    assertTrue(plan.footerTop() - plan.listTop() >= 40);
                    assertEquals(height - 34, plan.footerTop());
                }
            }
        }
    }
}
