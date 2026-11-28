package dev.saturnclient.mixin;

import dev.saturnclient.SaturnClient;
import dev.saturnclient.systems.modules.movement.speed.SpeedModule;

import net.minecraft.client.player.LocalPlayer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LocalPlayer.class)
public abstract class LocalPlayerSpeedMixin {
    @Inject(method = "sendPosition", at = @At("HEAD"))
    private void saturn$afterMove(CallbackInfo ci) {
        SaturnClient.MODULES.get(SpeedModule.class).afterMove((LocalPlayer) (Object) this);
    }
}
