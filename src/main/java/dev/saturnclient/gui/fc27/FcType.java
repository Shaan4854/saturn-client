package dev.saturnclient.gui.fc27;

import com.google.gson.JsonObject;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;

import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

/** FC27 atlas typography rendered through the adapted Saturn Client glyph pipelines. */
final class FcType {
    private final FcInk ink;
    private final JsonObject glyphs;
    private final Identifier texture;
    private final RenderPipeline pipeline;

    FcType(FcInk ink, String role) {
        this.ink = ink;
        glyphs = FcAssets.glyphs(role);
        texture = FcAssets.texture("font_" + role);
        pipeline = role.equals("label") || role.equals("tab") ? FcPipelines.HAIRLINE : FcPipelines.GLYPH;
    }

    private JsonObject glyph(char c) {
        String key = String.valueOf(c);
        return glyphs.getAsJsonObject(glyphs.has(key) ? key : "?");
    }

    private float capHeight() {
        var cap = glyphs.get("capHeight");
        return cap == null ? 70 : cap.getAsFloat();
    }

    float width(String text, float size) {
        return width(text, size, 0);
    }

    float width(String text, float size, float tracking) {
        float scale = size / 96;
        float result = 0;
        for (char ch : text.toCharArray()) {
            result += glyph(ch).get("advance").getAsFloat() * scale + tracking;
        }
        return Math.max(0, result - tracking);
    }

    void draw(float x, float y, String text, float size, int color) {
        draw(x, y, text, size, 0, color);
    }

    void draw(float x, float y, String text, float size, float tracking, int color) {
        float scale = size / 96;
        float cursor = x;
        float top = y + (capHeight() - 112) * scale;
        for (char ch : text.toCharArray()) {
            JsonObject glyph = glyph(ch);
            if (ch != ' ') {
                ink.glyph(pipeline, texture, cursor - 12 * scale, top, 128 * scale, 160 * scale,
                        glyph.get("u").getAsInt(), glyph.get("v").getAsInt(), 128, 160, 2048, 4096, color);
            }
            cursor += glyph.get("advance").getAsFloat() * scale + tracking;
        }
    }

    void fit(float x, float y, String text, float size, float limit, int color) {
        draw(x, y, text, Math.min(size, size * limit / Math.max(1, width(text, size))), color);
    }

    float wrap(float x, float y, String text, float size, float limit, int color) {
        for (String line : lines(text, size, limit)) {
            draw(x, y, line, size, color);
            y += size * 1.3f;
        }
        return y;
    }

    List<String> lines(String text, float size, float limit) {
        List<String> result = new ArrayList<>();
        String rest = text.strip();
        while (!rest.isEmpty()) {
            int end = 0;
            int boundary = 0;
            while (end < rest.length() && width(rest.substring(0, end + 1), size) <= limit) {
                char ch = rest.charAt(end++);
                if (ch == ' ' || ch == '-' || ch == '.') {
                    boundary = end;
                }
            }
            if (end == rest.length()) {
                result.add(rest);
                break;
            }
            end = boundary > 0 ? boundary : Math.max(1, end);
            result.add(rest.substring(0, end).stripTrailing());
            rest = rest.substring(end).stripLeading();
        }
        return result;
    }
}
