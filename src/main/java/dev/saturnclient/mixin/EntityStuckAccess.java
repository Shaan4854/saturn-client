package dev.saturnclient.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Entity.class)
public interface EntityStuckAccess {
    @Accessor("stuckSpeedMultiplier")
    Vec3 saturn$stuckSpeedMultiplier();

    @Accessor("stuckSpeedMultiplier")
    void saturn$setStuckSpeedMultiplier(Vec3 multiplier);
}
