package dev.saturnclient.mixin;

import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(AbstractArrow.class)
public interface ArrowTrajectoryAccessor {
    @Invoker("isInGround")
    boolean saturn$isInGround();
}
