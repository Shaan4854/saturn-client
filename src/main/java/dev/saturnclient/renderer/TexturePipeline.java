package dev.saturnclient.renderer;

import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/** 1.21.11 compat: textured quads via GuiGraphics#blit (UV regions are mapped to whole-pixel regions). */
public final class TexturePipeline {
    private static final int ASSUMED = 256;
    private final Renderer2D renderer;

    TexturePipeline(Renderer2D renderer) {
        this.renderer = renderer;
    }

    public void image(Identifier texture, float x, float y, float width, float height, int tint) {
        region(texture, x, y, width, height, 0, 0, 1, 1, tint);
    }

    public void icon(Identifier texture, float x, float y, float size, int tint) {
        region(texture, x, y, size, size, 0, 0, 1, 1, tint);
    }

    public void icon(Identifier texture, float x, float y, float size, TextRenderer.ColorFunction colors) {
        icon(texture, x, y, size, colors.color(x + size / 2, y + size / 2));
    }

    public void iconRegion(Identifier texture, float x, float y, float width, float height, float u0, float v0, float u1, float v1,
                           TextRenderer.ColorFunction colors) {
        region(texture, x, y, width, height, u0, v0, u1, v1, colors.color(x + width / 2, y + height / 2));
    }

    public void iconRegion(Identifier texture, float x, float y, float width, float height, float u0, float v0, float u1, float v1, int tint) {
        region(texture, x, y, width, height, u0, v0, u1, v1, tint);
    }

    public void region(Identifier texture, float x, float y, float width, float height, float u0, float v0, float u1, float v1, int tint) {
        int c = renderer.tint(tint);
        if ((c >>> 24) == 0 || !Renderer2D.drawable(x, y, width, height)) return;
        int w = Math.max(1, Math.round(width)), h = Math.max(1, Math.round(height));
        int regionW = Math.max(1, Math.round((u1 - u0) * ASSUMED)), regionH = Math.max(1, Math.round((v1 - v0) * ASSUMED));
        renderer.graphics.blit(RenderPipelines.GUI_TEXTURED, texture, Math.round(x), Math.round(y),
                u0 * ASSUMED, v0 * ASSUMED, w, h, regionW, regionH, ASSUMED, ASSUMED, c);
    }

    public void roundedRegion(Identifier texture, float x, float y, float width, float height, float radius,
                              float u0, float v0, float u1, float v1, int tint) {
        region(texture, x, y, width, height, u0, v0, u1, v1, tint);
    }
}
