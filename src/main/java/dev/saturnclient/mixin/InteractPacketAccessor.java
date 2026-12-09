package dev.saturnclient.mixin;

import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ServerboundInteractPacket.class)
public interface InteractPacketAccessor {
    @Accessor("entityId")
    int saturn$entityId();

    @Accessor("action")
    Object saturn$action();

    @Accessor("ATTACK_ACTION")
    static Object saturn$attackAction() {
        throw new AssertionError();
    }
}
