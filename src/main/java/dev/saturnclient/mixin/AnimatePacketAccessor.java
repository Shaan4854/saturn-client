package dev.saturnclient.mixin;

import net.minecraft.network.protocol.game.ClientboundAnimatePacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ClientboundAnimatePacket.class)
public interface AnimatePacketAccessor {
    @Accessor("action")
    int saturn$action();
}
