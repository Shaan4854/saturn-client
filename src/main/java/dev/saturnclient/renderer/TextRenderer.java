package dev.saturnclient.renderer;

import net.minecraft.client.Minecraft;

/** 1.21.11 compat: draws with the vanilla font scaled to the requested size (no MSDF Inter atlas). */
public final class TextRenderer {
    public enum Font {
        INTER, INTER_MEDIUM, INTER_SEMIBOLD, HITMARKER
    }

    private static final float CAP_HEIGHT = 0.727f;
    private static final float VANILLA_HEIGHT = 9f;
    private final Renderer2D renderer;
    private final Font font;

    TextRenderer(Renderer2D renderer) {
        this(renderer, Font.INTER);
    }

    TextRenderer(Renderer2D renderer, Font font) {
        this.renderer = renderer;
        this.font = font;
    }

    public TextRenderer withFont(Font font) {
        return this.font == font ? this : new TextRenderer(renderer, font);
    }

    public record Metrics(float width, float height) {
    }

    @FunctionalInterface
    public interface ColorFunction {
        int color(float x, float y);
    }

    private static boolean validSize(float size) {
        return size > 0 && Float.isFinite(size);
    }

    private static net.minecraft.client.gui.Font vanilla() {
        return Minecraft.getInstance().font;
    }

    public float lineHeight(float size) {
        return validSize(size) ? size * 1.21f : 0;
    }

    public float ascent(float size) {
        return validSize(size) ? size * 0.97f : 0;
    }

    public static boolean canDisplay(Font font, int codepoint) {
        return true;
    }

    public Metrics measure(String text, float size) {
        if (text == null || !validSize(size)) return new Metrics(0, 0);
        return new Metrics(vanilla().width(text) * size / VANILLA_HEIGHT, lineHeight(size));
    }

    public Metrics measureWrapped(String text, float size, float maxWidth) {
        if (text == null || !validSize(size)) return new Metrics(0, 0);
        float scale = size / VANILLA_HEIGHT;
        var lines = vanilla().split(net.minecraft.network.chat.Component.literal(text), Math.max(1, (int) (maxWidth / scale)));
        float width = 0;
        for (var line : lines) width = Math.max(width, vanilla().width(line) * scale);
        return new Metrics(width, lines.size() * lineHeight(size));
    }

    public void draw(String text, float x, float y, float size, int color) {
        draw(text, x, y, size, color, false);
    }

    public void draw(String text, float x, float y, float size, int color, boolean shadow) {
        if (text == null || text.isEmpty() || !validSize(size)) return;
        int c = renderer.tint(color);
        if ((c >>> 24) == 0) return;
        var pose = renderer.graphics.pose();
        pose.pushMatrix();
        pose.translate(x, y);
        float scale = size / VANILLA_HEIGHT;
        pose.scale(scale, scale);
        renderer.graphics.drawString(vanilla(), text, 0, 0, c, shadow);
        pose.popMatrix();
    }

    public void drawColored(String text, float x, float y, float size, ColorFunction colors) {
        draw(text, x, y, size, colors.color(x, y));
    }

    public void drawWrapped(String text, float x, float y, float size, float maxWidth, int color) {
        if (text == null || text.isEmpty() || !validSize(size)) return;
        float scale = size / VANILLA_HEIGHT;
        var lines = vanilla().split(net.minecraft.network.chat.Component.literal(text), Math.max(1, (int) (maxWidth / scale)));
        int c = renderer.tint(color);
        var pose = renderer.graphics.pose();
        pose.pushMatrix();
        pose.translate(x, y);
        pose.scale(scale, scale);
        int row = 0;
        for (var line : lines) {
            renderer.graphics.drawString(vanilla(), line, 0, row * 10, c, false);
            row++;
        }
        pose.popMatrix();
    }

    public void centered(String text, float centerX, float y, float size, int color) {
        draw(text, centerX - measure(text, size).width() * 0.5f, y, size, color);
    }

    public void centeredInBox(String text, float x, float y, float width, float height, float size, int color) {
        draw(text, x + (width - measure(text, size).width()) * .5f, topInBox(y, height, size), size, color);
    }

    public void centeredColoredInBox(String text, float x, float y, float width, float height, float size, ColorFunction colors) {
        drawColored(text, x + (width - measure(text, size).width()) * .5f, topInBox(y, height, size), size, colors);
    }

    public float topInBox(float y, float height, float size) {
        return y + (height + size * CAP_HEIGHT) * .5f - ascent(size);
    }

    public static synchronized void shutdown() {
    }
}
