package dev.saturnclient.mixin;

import dev.saturnclient.SaturnClient;
import dev.saturnclient.utils.rotation.Rotation;

import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.world.InteractionHand;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerboundUseItemPacket.class)
public class ServerboundUseItemPacketRotationMixin {
    @Mutable
    @Shadow
    @Final
    private float yRot;
    @Mutable
    @Shadow
    @Final
    private float xRot;

    @Inject(method = "<init>(Lnet/minecraft/world/InteractionHand;IFF)V", at = @At("RETURN"))
    private void saturn$applyManagedRotation(InteractionHand hand, int sequence, float yaw, float pitch, CallbackInfo callbackInfo) {
        yRot = SaturnClient.ROTATIONS.packetYaw(yaw);
        xRot = SaturnClient.ROTATIONS.packetPitch(pitch);
        SaturnClient.ROTATIONS.lockUseRotation(new Rotation(yRot, xRot));
    }
}
