package dev.saturnclient.mixin;

import dev.saturnclient.renderer.MenuBackdrop;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.TitleScreen;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TitleScreen.class)
public abstract class TitleScreenMixin {
    private static final String EXTRACT =
            "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V";

    /** Cover the vanilla panorama, but stay behind the menu widgets. */
    @Inject(method = EXTRACT,
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/screens/TitleScreen;extractPanorama(Lnet/minecraft/client/gui/GuiGraphicsExtractor;F)V",
                    shift = At.Shift.AFTER))
    private void saturn$backdrop(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick,
                                  CallbackInfo ci) {
        MenuBackdrop.render(graphics, true);
    }

    /** The vanilla Mojang logo would sit on top of the Saturn Client mark. */
    @ModifyArg(method = EXTRACT,
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/components/LogoRenderer;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IF)V"),
            index = 2)
    private float saturn$hideLogo(float fade) {
        return MenuBackdrop.active() ? 0 : fade;
    }

    @ModifyArg(method = EXTRACT,
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/components/SplashRenderer;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;ILnet/minecraft/client/gui/Font;F)V"),
            index = 3)
    private float saturn$hideSplash(float fade) {
        return MenuBackdrop.active() ? 0 : fade;
    }

    @Inject(method = "removed", at = @At("HEAD"))
    private void saturn$reset(CallbackInfo ci) {
        MenuBackdrop.reset();
    }
}
