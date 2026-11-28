package dev.saturnclient.mixin;

import dev.saturnclient.SaturnClient;
import dev.saturnclient.systems.modules.combat.SprintResetModule;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;

import net.minecraft.client.player.LocalPlayer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LocalPlayer.class)
public abstract class LocalPlayerSprintResetMixin {
    @ModifyReturnValue(method = "canStartSprinting", at = @At("RETURN"))
    private boolean saturn$resetSprint(boolean original) {
        return original && !SaturnClient.MODULES.get(SprintResetModule.class).blocksSprint((LocalPlayer) (Object) this);
    }
}
