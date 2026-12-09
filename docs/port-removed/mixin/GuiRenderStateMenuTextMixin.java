package dev.saturnclient.mixin;

import dev.saturnclient.gui.screens.MenuText;

import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.state.gui.GuiTextRenderState;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiRenderState.class)
public abstract class GuiRenderStateMenuTextMixin {
    @Inject(method = "addText", at = @At("HEAD"), cancellable = true)
    private void saturn$menuText(GuiTextRenderState state, CallbackInfo ci) {
        var text = (GuiTextRenderStateAccessor) (Object) state;
        if (text.saturn$backgroundColor() != 0) return;
        if (MenuText.draw(text.saturn$font(), text.saturn$text(), state.pose, state.scissor,
                text.saturn$x(), text.saturn$y(), text.saturn$color())) {
            ci.cancel();
        }
    }
}
