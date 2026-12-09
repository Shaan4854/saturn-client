package dev.saturnclient.mixin;

import dev.saturnclient.SaturnClient;
import dev.saturnclient.systems.modules.render.SmoothCameraModule;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class CameraSmoothMixin {
    @Inject(method = "updateCamera", at = @At("TAIL"))
    private void saturn$smoothCameraPosition(DeltaTracker tracker, CallbackInfo ci) {
        var camera = ((GameRenderer) (Object) this).getMainCamera();
        ((CameraAccess) (Object) camera).saturn$setPosition(
                SaturnClient.MODULES.get(SmoothCameraModule.class).smooth(camera, camera.position()));
    }
}
