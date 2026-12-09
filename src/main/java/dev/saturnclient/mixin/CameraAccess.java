package dev.saturnclient.mixin;

import net.minecraft.client.Camera;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Camera.class)
public interface CameraAccess {
    @Invoker("setRotation")
    void saturn$setRotation(float yaw, float pitch);

    @Invoker("setPosition")
    void saturn$setPosition(Vec3 position);

    @Accessor("detached")
    @Mutable
    void saturn$setDetached(boolean detached);
}
