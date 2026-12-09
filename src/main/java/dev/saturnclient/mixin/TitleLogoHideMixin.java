package dev.saturnclient.mixin;

import dev.saturnclient.renderer.MenuBackdrop;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.LogoRenderer;
import net.minecraft.client.gui.screens.TitleScreen;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The vanilla logo keeps full opacity through the title fade ({@code keepLogoThroughFade}),
 * so zeroing its fade is not enough: skip drawing it entirely while the custom menu owns
 * the title screen.
 */
@Mixin(LogoRenderer.class)
public abstract class TitleLogoHideMixin {
    @Inject(method = "render(Lnet/minecraft/client/gui/GuiGraphics;IF)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void saturn$hide(GuiGraphics graphics, int width, float fade, CallbackInfo ci) {
        if (TitleLogoHideMixin.hidden()) ci.cancel();
    }

    @Inject(method = "render(Lnet/minecraft/client/gui/GuiGraphics;IFI)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void saturn$hideOffset(GuiGraphics graphics, int width, float fade, int offset, CallbackInfo ci) {
        if (TitleLogoHideMixin.hidden()) ci.cancel();
    }

    @org.spongepowered.asm.mixin.Unique
    private static boolean hidden() {
        try {
            return Minecraft.getInstance().screen instanceof TitleScreen && MenuBackdrop.active();
        } catch (RuntimeException error) {
            return false;
        }
    }
}
