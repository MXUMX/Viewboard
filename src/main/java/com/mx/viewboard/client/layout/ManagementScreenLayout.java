package com.mx.viewboard.client.layout;

/** One set of boundaries for the header text, toolbar, scrolling list, and footer background. */
public final class ManagementScreenLayout {
    private ManagementScreenLayout() {}
    public static Plan fit(int height, int lineHeight, int subtitleLines, int toolbarRows) {
        int toolbar = subtitleLines == 0 ? 28 : 24 + subtitleLines * (lineHeight + 1) + 8;
        return new Plan(10, 24, toolbar, toolbar + toolbarRows * 24 + 8, height - 34);
    }
    public static Panel panel(int screenWidth, Plan frame) {
        boolean compact = frame.footerTop() - frame.listTop() < 200;
        boolean modal = screenWidth < 560 || compact;
        int width = modal ? Math.min(420, Math.max(220, screenWidth - 48))
            : Math.min(340, Math.max(260, screenWidth / 3));
        int top = compact ? 8 : frame.listTop();
        return new Panel(modal, modal ? (screenWidth - width) / 2 : screenWidth - 12 - width,
            top, width, Math.max(1, frame.footerTop() - top));
    }
    public record Plan(int titleY, int subtitleY, int toolbarTop, int listTop, int footerTop) {}
    public record Panel(boolean modal, int x, int y, int width, int height) {}
}
