package dev.saturnclient.renderer;

import net.minecraft.client.gui.GuiGraphics;

/**
 * 1.21.11 compat renderer. The 26.x version submitted custom GPU pipelines; this one draws with plain
 * GuiGraphics calls, so shapes are approximations (no SDF anti-aliasing, no blur).
 */
public final class Renderer2D implements AutoCloseable {
    private static final float PACKED_LIMIT = 2047;
    final GuiGraphics graphics;
    public final SdfPipeline sdf;
    public final TexturePipeline textures;
    public final TextRenderer text;
    public final ClipStack clips;
    public final BlurRenderer blur = BlurRenderer.INSTANCE;
    private boolean closed;
    private float opacity = 1;

    public Renderer2D(GuiGraphics graphics) {
        this(graphics, TextRenderer.Font.INTER);
    }

    public Renderer2D(GuiGraphics graphics, TextRenderer.Font font) {
        this.graphics = graphics;
        sdf = new SdfPipeline(this);
        textures = new TexturePipeline(this);
        text = new TextRenderer(this, font);
        clips = new ClipStack(graphics);
    }

    public GuiGraphics graphics() {
        return graphics;
    }

    public void opacity(float value) {
        opacity = Math.clamp(value, 0, 1);
    }

    public float opacity() {
        return opacity;
    }

    public OpacityScope pushOpacity(float factor) {
        float previous = opacity;
        opacity(previous * factor);
        return () -> opacity = previous;
    }

    @FunctionalInterface
    public interface OpacityScope extends AutoCloseable {
        @Override
        void close();
    }

    /** Applies the current opacity to an ARGB colour. */
    int tint(int color) {
        if (opacity >= 1) return color;
        int alpha = Math.round((color >>> 24) * opacity);
        return (alpha << 24) | (color & 0xFFFFFF);
    }

    void box(float x, float y, float width, float height, int color) {
        int c = tint(color);
        if ((c >>> 24) == 0) return;
        int x1 = Math.round(x), y1 = Math.round(y), x2 = Math.round(x + width), y2 = Math.round(y + height);
        if (x2 <= x1 || y2 <= y1) return;
        graphics.fill(x1, y1, x2, y2, c);
    }

    public void fill(float x, float y, float width, float height, int color) {
        box(x, y, width, height, color);
    }

    public void fill(float x, float y, float width, float height, int color, boolean pixelAligned) {
        box(x, y, width, height, color);
    }

    public void gradient(float x, float y, float width, float height, int topLeft, int bottomLeft, int bottomRight, int topRight) {
        gradient(x, y, width, height, topLeft, bottomLeft, bottomRight, topRight, true);
    }

    public void gradient(float x, float y, float width, float height, int topLeft, int bottomLeft,
                         int bottomRight, int topRight, boolean pixelAligned) {
        int x1 = Math.round(x), y1 = Math.round(y), x2 = Math.round(x + width), y2 = Math.round(y + height);
        if (x2 <= x1 || y2 <= y1) return;
        // Vertical gradient only (left edge colours); horizontal blending is not reproduced.
        graphics.fillGradient(x1, y1, x2, y2, tint(topLeft), tint(bottomLeft));
    }

    public void area(float[] xs, float[] ys, int count, float bottom, int color) {
        for (int i = 0; i + 1 < count; i++) {
            float top = Math.min(ys[i], ys[i + 1]);
            box(xs[i], top, xs[i + 1] - xs[i], bottom - top, color);
        }
    }

    public float pixelSize() {
        var current = graphics.pose();
        float scale = (float) Math.sqrt(Math.abs(current.m00() * current.m11() - current.m01() * current.m10()));
        return 1 / Math.max(net.minecraft.client.Minecraft.getInstance().getWindow().getGuiScale() * scale, 0.0001f);
    }

    public void hueBar(float x, float y, float width, float height) {
        int steps = Math.max(1, Math.round(width));
        for (int i = 0; i < steps; i++) {
            int rgb = java.awt.Color.HSBtoRGB(i / (float) steps, 1, 1);
            box(x + width * i / steps, y, width / steps + 1, height, 0xFF000000 | rgb);
        }
    }

    public void colorField(float x, float y, float width, float height, float radius, int hue) {
        int steps = Math.max(1, Math.round(width / 3));
        for (int i = 0; i < steps; i++) {
            float s = i / (float) steps;
            int top = java.awt.Color.HSBtoRGB(java.awt.Color.RGBtoHSB(hue >> 16 & 255, hue >> 8 & 255, hue & 255, null)[0], s, 1);
            int bottom = 0xFF000000;
            int x1 = Math.round(x + width * i / steps), x2 = Math.round(x + width * (i + 1) / steps);
            graphics.fillGradient(x1, Math.round(y), x2, Math.round(y + height), tint(0xFF000000 | top), tint(bottom));
        }
    }

    static boolean drawable(float x, float y, float width, float height) {
        return width > 0 && height > 0 && Float.isFinite(x + y + width + height);
    }

    static boolean packable(float x, float y, float width, float height) {
        return drawable(x, y, width, height) && width <= PACKED_LIMIT && height <= PACKED_LIMIT;
    }

    @Override
    public void close() {
        if (!closed) {
            clips.close();
            closed = true;
        }
    }
}
