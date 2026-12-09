package dev.saturnclient.compat;

import dev.saturnclient.mixin.AnimatePacketAccessor;
import dev.saturnclient.mixin.InteractPacketAccessor;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAnimatePacket;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;

/** Helpers that bridge the 26.x packet layout (separate attack/punch packets) to 1.21.11. */
public final class Compat {
    private Compat() {
    }

    public static boolean isAttack(Packet<?> packet) {
        return packet instanceof ServerboundInteractPacket interact
                && ((InteractPacketAccessor) interact).saturn$action() == InteractPacketAccessor.saturn$attackAction();
    }

    public static int attackTarget(Packet<?> packet) {
        return ((InteractPacketAccessor) packet).saturn$entityId();
    }

    public static boolean isSwingAnimation(ClientboundAnimatePacket packet) {
        int action = ((AnimatePacketAccessor) packet).saturn$action();
        return action == ClientboundAnimatePacket.SWING_MAIN_HAND || action == ClientboundAnimatePacket.SWING_OFF_HAND;
    }
}
