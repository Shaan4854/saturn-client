package dev.saturnclient.mixin;

import dev.saturnclient.SaturnClient;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerRotationPacket;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerRotationMixin {
    @Inject(method = "handleMovePlayer", at = @At("TAIL"))
    private void saturn$positionCorrection(ClientboundPlayerPositionPacket packet, CallbackInfo ci) {
        saturn$acceptCorrection();
    }

    @Inject(method = "handleRotatePlayer", at = @At("TAIL"))
    private void saturn$rotationCorrection(ClientboundPlayerRotationPacket packet, CallbackInfo ci) {
        saturn$acceptCorrection();
    }

    @Unique
    private static void saturn$acceptCorrection() {
        var player = Minecraft.getInstance().player;
        if (player != null) {
            SaturnClient.ROTATIONS.acceptServerRotation(player.getYRot(), player.getXRot());
        }
    }
}
