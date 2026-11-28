package dev.saturnclient.mixin;

import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.state.gui.GuiTextRenderState;
import net.minecraft.util.FormattedCharSequence;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(GuiTextRenderState.class)
public interface GuiTextRenderStateAccessor {
    @Accessor("font")
    Font saturn$font();

    @Accessor("text")
    FormattedCharSequence saturn$text();

    @Accessor("x")
    int saturn$x();

    @Accessor("y")
    int saturn$y();

    @Accessor("color")
    int saturn$color();

    @Accessor("backgroundColor")
    int saturn$backgroundColor();
}
