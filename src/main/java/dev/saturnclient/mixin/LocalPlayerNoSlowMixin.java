package dev.saturnclient.mixin;

import dev.saturnclient.SaturnClient;
import dev.saturnclient.systems.modules.movement.NoSlowModule;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;

import net.minecraft.client.player.LocalPlayer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LocalPlayer.class)
public abstract class LocalPlayerNoSlowMixin {
    @ModifyExpressionValue(method = "modifyInput", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;isUsingItem()Z"))
    private boolean saturn$noSlow(boolean using) {
        return SaturnClient.MODULES.get(NoSlowModule.class).itemSlowdown((LocalPlayer) (Object) this, using);
    }

    @ModifyExpressionValue(method = {"canStartSprinting", "aiStep"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;isSlowDueToUsingItem()Z"))
    private boolean saturn$sprintWhileUsing(boolean slowed) {
        return slowed && !SaturnClient.MODULES.get(NoSlowModule.class).isEnabled();
    }

    @ModifyReturnValue(method = "itemUseSpeedMultiplier", at = @At("RETURN"))
    private float saturn$speedMultiplier(float original) {
        return SaturnClient.MODULES.get(NoSlowModule.class).speedMultiplier(original);
    }
}
