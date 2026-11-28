package dev.saturnclient.gui.fc27;

import dev.saturnclient.SaturnClient;

import com.google.gson.Gson;
import com.google.gson.JsonObject;

import net.minecraft.resources.Identifier;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

/** Loads the FC27 visual atlas data without loading its demo catalog. */
final class FcAssets {
    private static final Gson GSON = new Gson();
    private static final String ROOT = "/assets/saturnclient/fc27/";

    private FcAssets() {
    }

    static Identifier texture(String name) {
        return SaturnClient.id("fc27/textures/gui/" + name + ".png");
    }

    static <T> T read(String file, Class<T> type) {
        try (var stream = Objects.requireNonNull(FcAssets.class.getResourceAsStream(ROOT + file), file);
             var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            return GSON.fromJson(reader, type);
        } catch (Exception exception) {
            throw new IllegalStateException("Cannot load Saturn Client GUI asset " + file, exception);
        }
    }

    static JsonObject glyphs(String role) {
        return read("font_" + role + ".json", JsonObject.class);
    }
}
