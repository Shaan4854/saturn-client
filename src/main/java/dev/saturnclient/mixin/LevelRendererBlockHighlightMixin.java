package dev.saturnclient.mixin;

import dev.saturnclient.systems.modules.render.PostProcessingModule;
import dev.saturnclient.SaturnClient;
import dev.saturnclient.systems.modules.render.BlockHighlightModule;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public abstract class LevelRendererBlockHighlightMixin {
    @Inject(method = "submitBlockOutline", at = @At("HEAD"), cancellable = true)
    private void saturn$hideBlockOutline(CallbackInfo ci) {
        if (SaturnClient.MODULES.get(BlockHighlightModule.class).active() && PostProcessingModule.active()) ci.cancel();
    }
}
