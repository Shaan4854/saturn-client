package dev.saturnclient.mixin;

import dev.saturnclient.SaturnClient;
import dev.saturnclient.systems.modules.movement.ElytraBoostModule;

import net.minecraft.client.player.LocalPlayer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LocalPlayer.class)
public abstract class LocalPlayerElytraBoostMixin {
    @Inject(method = "sendPosition", at = @At("RETURN"))
    private void saturn$afterMove(CallbackInfo ci) {
        SaturnClient.MODULES.get(ElytraBoostModule.class).afterMove((LocalPlayer) (Object) this);
    }
}
