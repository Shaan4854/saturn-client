package dev.saturnclient.mixin;

import dev.saturnclient.SaturnClient;
import dev.saturnclient.systems.modules.render.AspectRatioModule;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(GameRenderer.class)
public abstract class CameraAspectRatioMixin {
    private static Matrix4f saturn$aspect(Matrix4f original) {
        var module = SaturnClient.MODULES.get(AspectRatioModule.class);
        if (!module.isEnabled()) return original;
        // Horizontal scale in clip space: x' = x / aspect.
        float aspect = module.aspectRatio(1);
        if (aspect == 1) return original;
        return new Matrix4f(original).scale(1f / aspect, 1, 1);
    }

    @ModifyReturnValue(method = "getProjectionMatrix", at = @At("RETURN"))
    private Matrix4f saturn$aspectProjection(Matrix4f original) {
        return saturn$aspect(original);
    }

    @ModifyReturnValue(method = "getProjectionMatrixForCulling", at = @At("RETURN"))
    private Matrix4f saturn$aspectCulling(Matrix4f original) {
        return saturn$aspect(original);
    }
}
