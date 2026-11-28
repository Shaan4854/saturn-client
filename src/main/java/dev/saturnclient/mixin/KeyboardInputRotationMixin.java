package dev.saturnclient.mixin;

import dev.saturnclient.systems.modules.combat.AutoTotemModule;
import dev.saturnclient.SaturnClient;
import dev.saturnclient.events.InputEvent;
import dev.saturnclient.systems.modules.movement.TargetStrafeModule;
import dev.saturnclient.utils.rotation.MoveFix;
import dev.saturnclient.utils.rotation.SilentMoveFix;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.entity.player.Input;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardInput.class)
public abstract class KeyboardInputRotationMixin extends ClientInput {
    @Inject(method = "tick", at = @At("TAIL"))
    private void saturn$correctInput(CallbackInfo ci) {
        var client = Minecraft.getInstance();
        var player = client.player;
        if (player == null || player.input != (Object) this) {
            return;
        }
        Input original = keyPresses;
        keyPresses = SaturnClient.EVENTS.post(new InputEvent(client, keyPresses)).input();
        Input movement = keyPresses;
        if (SaturnClient.ROTATIONS.movementCorrection() == MoveFix.SILENT) {
            keyPresses = SilentMoveFix.correct(keyPresses, player.getYRot(), SaturnClient.ROTATIONS.movementYaw(player.getYRot()),
                    player.isSprinting());
        } else {
            SilentMoveFix.reset();
        }
        Input strafe = SaturnClient.MODULES.get(TargetStrafeModule.class).remap(client, movement);
        if (strafe != null) keyPresses = strafe;
        if (SaturnClient.MODULES.get(AutoTotemModule.class).holdsInput()) keyPresses = Input.EMPTY;
        boolean changed = keyPresses.forward() != original.forward() || keyPresses.backward() != original.backward()
                || keyPresses.left() != original.left() || keyPresses.right() != original.right();
        if (changed || strafe != null || SaturnClient.ROTATIONS.movementCorrection() == MoveFix.SILENT) {
            float forward = (keyPresses.forward() ? 1 : 0) - (keyPresses.backward() ? 1 : 0);
            float sideways = (keyPresses.left() ? 1 : 0) - (keyPresses.right() ? 1 : 0);
            moveVector = new Vec2(sideways, forward).normalized();
        }
    }
}
