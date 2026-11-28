package dev.saturnclient.mixin;

import dev.saturnclient.SaturnClient;
import dev.saturnclient.systems.modules.render.FreecamModule;
import dev.saturnclient.systems.modules.render.FreelookModule;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(MouseHandler.class)
public abstract class MouseHandlerFreelookMixin {
    @WrapOperation(method = "turnPlayer", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"))
    private void saturn$turnFreelook(LocalPlayer player, double horizontal, double vertical, Operation<Void> original) {
        if (!SaturnClient.MODULES.get(FreecamModule.class).turn(horizontal, vertical)
                && !SaturnClient.MODULES.get(FreelookModule.class).turn(horizontal, vertical)) {
            original.call(player, horizontal, vertical);
        }
    }
}
