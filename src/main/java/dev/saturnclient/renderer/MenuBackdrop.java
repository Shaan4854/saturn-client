package dev.saturnclient.renderer;

import dev.saturnclient.SaturnClient;
import dev.saturnclient.systems.modules.client.ClickGuiModule;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;

/**
 * The Saturn Client menu backdrop: a flat black field with the white Saturn mark
 * floating over it. Shared by the title screen and the level loading screen so
 * both animate as one continuous visual.
 */
public final class MenuBackdrop {
    private static final Identifier LOGO = SaturnClient.id("icons/saturn-mark.png");
    private static final FrameClock CLOCK = new FrameClock();
    private static final SpringAnimation REVEAL = new SpringAnimation();
    private static float elapsed;

    private MenuBackdrop() {
    }

    public static boolean active() {
        return SaturnClient.MODULES.get(ClickGuiModule.class).menuBackground().get();
    }

    public static void render(GuiGraphicsExtractor graphics, boolean title) {
        if (!active()) {
            reset();
            return;
        }

        float delta = CLOCK.nextDelta();
        elapsed += delta;
        float reveal = REVEAL.update(1, 5.5f, 0.9f, delta);

        float width = graphics.guiWidth();
        float height = graphics.guiHeight();
        float scale = 1 + 0.018f * (float) Math.sin(elapsed * 1.25f);
        float size = Math.min(width * (title ? 0.46f : 0.55f), height * (title ? 0.26f : 0.38f))
                * scale * (0.96f + 0.04f * reveal);
        float centerY = height * (title ? 0.2f : 0.46f) + 2.5f * (float) Math.sin(elapsed * 0.55f);
        int alpha = Math.round(255 * Math.clamp(reveal, 0, 1));

        try (Renderer2D renderer = new Renderer2D(graphics)) {
            renderer.fill(0, 0, width, height, 0xFF000000);
            renderer.textures.icon(LOGO, (width - size) / 2f, centerY - size / 2f, size,
                    ARGB.color(alpha, 0xFFFFFF));
        }
    }

    public static void reset() {
        CLOCK.reset();
        REVEAL.reset(0);
        elapsed = 0;
    }
}
