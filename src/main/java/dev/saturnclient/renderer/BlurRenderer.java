package dev.saturnclient.renderer;

import net.minecraft.client.gui.GuiGraphics;

/** 1.21.11 compat: no real backdrop blur. "Glass" is drawn as a translucent tinted rounded panel. */
public final class BlurRenderer implements AutoCloseable {
    public static final int LEFT = 1;
    public static final int TOP = 2;
    public static final int RIGHT = 4;
    public static final int BOTTOM = 8;
    public static final BlurRenderer INSTANCE = new BlurRenderer();
    public static final BlurRenderer FROSTED_HUD = new BlurRenderer();

    private void panel(Renderer2D renderer, float x, float y, float width, float height, float radius, int tint) {
        renderer.sdf.roundedRect(x, y, width, height, radius, tint);
    }

    public synchronized void frostedGlass(Renderer2D renderer, Glass glass, float x, float y, float width, float height,
                                          float radius, int tint) {
        panel(renderer, x, y, width, height, radius, tint);
    }

    public synchronized void frostedGlass(Renderer2D renderer, Glass glass, float x, float y, float width, float height,
                                          float radius, int tint, int edges) {
        panel(renderer, x, y, width, height, radius, tint);
    }

    public synchronized void frostedGlass(Renderer2D renderer, Glass glass, float x, float y, float width, float height,
                                          float radius, int tint, float solidWidth, int solidColor, int edges) {
        panel(renderer, x, y, width, height, radius, tint);
    }

    public synchronized void liquidGlass(Renderer2D renderer, float x, float y, float width, float height,
                                         float radius, int tint, float hover, float tintStrength, float refraction) {
        panel(renderer, x, y, width, height, radius, tint);
    }

    public synchronized void hudGlass(Renderer2D renderer, float x, float y, float width, float height,
                                      float radius, int tint) {
        panel(renderer, x, y, width, height, radius, tint);
        drawGlassFinish(renderer, x, y, width, height, radius, ThemeColors.primary());
    }

    public synchronized void frostedGlassShape(Renderer2D renderer, float x, float y, float width, float height, int tint,
                                               float[] corners, float[] fillets, int verticalFillets) {
        panel(renderer, x, y, width, height, corners != null && corners.length > 0 ? corners[0] : 0, tint);
    }

    public synchronized void frostedGlassWithHeader(Renderer2D renderer, Glass glass, float x, float y, float width,
                                                    float height, float radius, int tint, float headerHeight,
                                                    int headerColor) {
        frostedGlassWithHeader(renderer, glass, x, y, width, height, radius, tint, headerHeight, headerColor, 0);
    }

    public synchronized void frostedGlassWithHeader(Renderer2D renderer, Glass glass, float x, float y, float width,
                                                    float height, float radius, int tint, float headerHeight,
                                                    int headerColor, int edges) {
        panel(renderer, x, y, width, height, radius, tint);
        float hh = Math.clamp(Math.abs(headerHeight), 0, height);
        if (hh > 0) {
            renderer.sdf.roundedRect(x + 1, y + 1, width - 2, hh, Math.max(0, radius - 1), headerColor);
        }
        drawGlassFinish(renderer, x, y, width, height, radius, ThemeColors.primary());
    }

    public static void drawGlassFinish(Renderer2D renderer, float x, float y, float width, float height,
                                       float radius, int accent) {
        if (width <= 6 || height <= 6) return;
        float corner = SdfPipeline.corner(radius, width, height);
        float innerR = Math.max(1f, corner - 1f);
        float sheenH = Math.clamp(height * 0.28f, 2.5f, 8f);
        renderer.sdf.roundedRect(x + 1.2f, y + 0.9f, width - 2.4f, sheenH, innerR, SaturnStyle.alpha(0xFFFFFFFF, 0x10));
        if (height > 12) {
            float causticH = Math.clamp(height * 0.18f, 2f, 5f);
            renderer.sdf.roundedRect(x + 2.5f, y + height - causticH - 1f, width - 5f, causticH, innerR,
                    SaturnStyle.alpha(accent, 0x16));
        }
        renderer.sdf.border(x + 0.8f, y + 0.8f, width - 1.6f, height - 1.6f, innerR, 0.7f,
                SaturnStyle.alpha(0xFFFFFFFF, 0x14));
        renderer.sdf.gradientBorder(x, y, width, height, corner, 0.8f,
                SaturnStyle.alpha(SaturnStyle.mix(0xFFFFFFFF, accent, 0.45f), 0x42),
                SaturnStyle.alpha(0xFFFFFFFF, 0x14),
                SaturnStyle.alpha(accent, 0x26),
                SaturnStyle.alpha(0xFFFFFFFF, 0x22));
    }

    public synchronized void backdrop(Renderer2D renderer, float x, float y, float width, float height, int downsample, int passes, int tint) {
        renderer.fill(x, y, width, height, tint);
    }

    public synchronized void backdropSaturated(Renderer2D renderer, float x, float y, float width, float height, int downsample, int passes, int tint) {
        renderer.fill(x, y, width, height, tint);
    }

    public static synchronized void group(Renderer2D renderer) {
    }

    public static synchronized void endGroup(Renderer2D renderer) {
    }

    public static synchronized void endGroup(GuiGraphics graphics) {
    }

    @Override
    public void close() {
    }

    public static synchronized void shutdown() {
    }
}
