package dev.saturnclient.mixin;

import dev.saturnclient.SaturnClient;
import dev.saturnclient.systems.modules.render.FreecamModule;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class CameraFreecamMixin {
    @Inject(method = "updateCamera", at = @At("TAIL"))
    private void saturn$freecam(DeltaTracker tracker, CallbackInfo ci) {
        var module = SaturnClient.MODULES.get(FreecamModule.class);
        if (!module.active()) return;
        var camera = (CameraAccess) (Object) ((GameRenderer) (Object) this).getMainCamera();
        camera.saturn$setRotation(module.yaw(), module.pitch());
        camera.saturn$setPosition(module.position(tracker.getGameTimeDeltaPartialTick(true)));
        camera.saturn$setDetached(true);
    }
}
