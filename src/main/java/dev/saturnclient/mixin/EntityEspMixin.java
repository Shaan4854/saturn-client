package dev.saturnclient.mixin;

import dev.saturnclient.SaturnClient;
import dev.saturnclient.systems.modules.render.esp.EspModule;

import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderer.class)
public abstract class EntityEspMixin {
    @Inject(method = "affectedByCulling", at = @At("HEAD"), cancellable = true)
    private void saturn$keepEspModel(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (SaturnClient.MODULES.get(EspModule.class).glowActive() && SaturnClient.MODULES.get(EspModule.class).shouldRender(entity)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "extractRenderState", at = @At("RETURN"))
    private void saturn$espColor(Entity entity, EntityRenderState state, float tick, CallbackInfo ci) {
        if (SaturnClient.MODULES.get(EspModule.class).glowActive() && SaturnClient.MODULES.get(EspModule.class).shouldRender(entity)) {
            state.outlineColor = SaturnClient.MODULES.get(EspModule.class).glow().color(entity, tick);
        }
    }
}
