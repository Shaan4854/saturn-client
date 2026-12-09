package dev.saturnclient.renderer;

/** 1.21.11 compat: rounded shapes drawn as scanline fills (no anti-aliasing, no blurred shadows). */
public final class SdfPipeline {
    private static final float ROUNDNESS = 0.95f;
    private static final float MIN_CORNER = 5;

    private final Renderer2D renderer;

    SdfPipeline(Renderer2D renderer) {
        this.renderer = renderer;
    }

    public static float corner(float radius, float width, float height) {
        if (!(radius > 0)) return 0;
        float limit = Math.max(0, Math.min(width, height) / 2);
        return Math.min(radius < MIN_CORNER || radius >= limit ? radius : radius * ROUNDNESS, limit);
    }

    public static float corner(float radius) {
        return corner(radius, Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY);
    }

    public void rect(float x, float y, float width, float height, int color) {
        renderer.box(x, y, width, height, color);
    }

    private static float inset(float radius, float row) {
        float dy = radius - row;
        return radius - (float) Math.sqrt(Math.max(0, radius * radius - dy * dy));
    }

    public void roundedRect(float x, float y, float width, float height, float radius, int color) {
        if (!Renderer2D.drawable(x, y, width, height)) return;
        float r = corner(radius, width, height);
        if (r < 1) {
            renderer.box(x, y, width, height, color);
            return;
        }
        int rows = (int) Math.ceil(r);
        renderer.box(x, y + rows, width, height - rows * 2, color);
        for (int i = 0; i < rows; i++) {
            float in = inset(r, i + 0.5f);
            renderer.box(x + in, y + i, width - in * 2, 1, color);
            renderer.box(x + in, y + height - i - 1, width - in * 2, 1, color);
        }
    }

    public void border(float x, float y, float width, float height, float radius, float borderWidth, int color) {
        if (!(borderWidth > 0) || !Renderer2D.drawable(x, y, width, height)) return;
        float r = corner(radius, width, height) * 0.5f;
        renderer.box(x + r, y, width - r * 2, borderWidth, color);
        renderer.box(x + r, y + height - borderWidth, width - r * 2, borderWidth, color);
        renderer.box(x, y + r, borderWidth, height - r * 2, color);
        renderer.box(x + width - borderWidth, y + r, borderWidth, height - r * 2, color);
    }

    public void dockedBorder(float x, float y, float width, float height, float radius, float borderWidth, int color,
                             int edges) {
        border(x, y, width, height, radius, borderWidth, color);
    }

    public void dockedArea(float x, float y, float width, float height, float radius, int color, int edges,
                           float[] xs, float[] tops, float[] bottoms, int from, int to) {
        for (int i = from; i + 1 < to; i++) {
            renderer.box(xs[i], Math.min(tops[i], tops[i + 1]), xs[i + 1] - xs[i],
                    Math.max(bottoms[i], bottoms[i + 1]) - Math.min(tops[i], tops[i + 1]), color);
        }
    }

    public void dockedPolyline(float x, float y, float width, float height, float radius, int color, int edges,
                               float[] xs, float[] ys, int count, float thickness) {
        for (int i = 0; i + 1 < count; i++) {
            roundLine(xs[i], ys[i], xs[i + 1], ys[i + 1], thickness, color);
        }
    }

    public void circle(float centerX, float centerY, float radius, int color) {
        roundedRect(centerX - radius, centerY - radius, radius * 2, radius * 2, radius, color);
    }

    public void clippedRoundedRect(float x, float y, float width, float height, float radius, int color,
                                   float left, float top, float right, float bottom) {
        float x1 = Math.max(x, left), y1 = Math.max(y, top), x2 = Math.min(x + width, right), y2 = Math.min(y + height, bottom);
        if (x2 > x1 && y2 > y1) {
            renderer.box(x1, y1, x2 - x1, y2 - y1, color);
        }
    }

    public void roundLine(float x1, float y1, float x2, float y2, float thickness, int color) {
        float length = (float) Math.hypot(x2 - x1, y2 - y1);
        if (!(length > 0 && thickness > 0) || !Float.isFinite(length + thickness)) return;
        if (y1 == y2) {
            renderer.box(Math.min(x1, x2), y1 - thickness / 2, Math.abs(x2 - x1), thickness, color);
            return;
        }
        if (x1 == x2) {
            renderer.box(x1 - thickness / 2, Math.min(y1, y2), thickness, Math.abs(y2 - y1), color);
            return;
        }
        int steps = Math.max(1, (int) Math.ceil(length));
        for (int i = 0; i <= steps; i++) {
            float t = i / (float) steps;
            renderer.box(x1 + (x2 - x1) * t - thickness / 2, y1 + (y2 - y1) * t - thickness / 2, thickness, thickness, color);
        }
    }

    public void shadow(float x, float y, float width, float height, float radius, float sigma, int color) {
        // Blurred shadows are not reproduced on 1.21.11.
    }

    public void clippedBackdropShadow(float x, float y, float width, float height, float radius, float sigma, int color,
                                      float left, float top, float right, float bottom) {
    }

    public void gradientRoundedRect(float x, float y, float width, float height, float radius,
                                    int topLeft, int bottomLeft, int bottomRight, int topRight) {
        renderer.gradient(x, y, width, height, topLeft, bottomLeft, bottomRight, topRight);
    }

    public void gradientBorder(float x, float y, float width, float height, float radius, float borderWidth,
                               int topLeft, int bottomLeft, int bottomRight, int topRight) {
        border(x, y, width, height, radius, borderWidth, topLeft);
    }
}
