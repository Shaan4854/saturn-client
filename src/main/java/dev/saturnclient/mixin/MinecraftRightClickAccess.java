package dev.saturnclient.mixin;

import net.minecraft.client.Minecraft;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Minecraft.class)
public interface MinecraftRightClickAccess {
    @Accessor("rightClickDelay")
    int saturn$rightClickDelay();

    @Accessor("rightClickDelay")
    void saturn$setRightClickDelay(int delay);
}
