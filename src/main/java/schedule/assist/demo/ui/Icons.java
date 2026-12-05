package schedule.assist.demo.ui;

import javafx.scene.Node;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;

/**
 * Crisp resolution-independent SVG vector icons (Lucide-inspired) for the UI.
 */
public final class Icons {

    private Icons() {}

    public static Node calendar(double scale, String colorHex) {
        return create("M8 2v4M16 2v4M3 10h18M5 4h14a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z",
                scale, colorHex, 2.0);
    }

    public static Node edit(double scale, String colorHex) {
        return create("M17 3a2.85 2.83 0 1 1 4 4L7.5 20.5 2 22l1.5-5.5Z",
                scale, colorHex, 1.8);
    }

    public static Node copy(double scale, String colorHex) {
        return create("M8 8h12a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2H8a2 2 0 0 1-2-2V10a2 2 0 0 1 2-2zM4 16H3a1 1 0 0 1-1-1V4a2 2 0 0 1 2-2h11a1 1 0 0 1 1 1v1",
                scale, colorHex, 1.8);
    }

    public static Node trash(double scale, String colorHex) {
        return create("M3 6h18M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2",
                scale, colorHex, 1.8);
    }

    public static Node clock(double scale, String colorHex) {
        return create("M12 2a10 10 0 1 0 0 20 10 10 0 0 0 0-20zm0 5v5l3 2",
                scale, colorHex, 1.9);
    }

    public static Node mapPin(double scale, String colorHex) {
        return create("M20 10c0 6-8 12-8 12s-8-6-8-12a8 8 0 0 1 16 0zM12 7a3 3 0 1 0 0 6 3 3 0 0 0 0-6z",
                scale, colorHex, 1.8);
    }

    public static Node home(double scale, String colorHex) {
        return create("M3 10.5L12 3l9 7.5V20a1 1 0 0 1-1 1h-5v-6h-6v6H4a1 1 0 0 1-1-1z",
                scale, colorHex, 1.8);
    }

    public static Node alertTriangle(double scale, String colorHex) {
        return create("M10.29 3.86L1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0zM12 9v4M12 17h.01",
                scale, colorHex, 2.0);
    }

    public static Node search(double scale, String colorHex) {
        return create("M11 3a8 8 0 1 0 0 16 8 8 0 0 0 0-16zm10 18l-4.35-4.35",
                scale, colorHex, 2.0);
    }

    public static Node sidebar(double scale, String colorHex) {
        return create("M4 4h16a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2zm11 0v16",
                scale, colorHex, 1.9);
    }

    public static Node note(double scale, String colorHex) {
        return create("M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8zM14 2v6h6M8 13h8M8 17h5",
                scale, colorHex, 1.8);
    }

    private static SVGPath create(String pathData, double scale, String colorHex, double strokeWidth) {
        SVGPath svg = new SVGPath();
        svg.setContent(pathData);
        svg.setFill(Color.TRANSPARENT);
        svg.setStroke(Color.web(colorHex));
        svg.setStrokeWidth(strokeWidth);
        svg.setScaleX(scale);
        svg.setScaleY(scale);
        svg.setPickOnBounds(false);
        return svg;
    }
}
