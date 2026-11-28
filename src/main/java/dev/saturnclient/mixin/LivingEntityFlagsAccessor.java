package dev.saturnclient.mixin;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.LivingEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LivingEntity.class)
public interface LivingEntityFlagsAccessor {
    @Accessor("DATA_LIVING_ENTITY_FLAGS")
    static EntityDataAccessor<Byte> saturn$livingFlags() {
        throw new AssertionError();
    }

    @Accessor("lerpYHeadRot")
    double saturn$lerpYHeadRot();

    @Accessor("lerpHeadSteps")
    int saturn$lerpHeadSteps();
}
