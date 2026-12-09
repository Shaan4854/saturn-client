package dev.saturnclient.compat;

import dev.saturnclient.mixin.AnimatePacketAccessor;
import dev.saturnclient.mixin.InteractPacketAccessor;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.Packet;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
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

    public static final float BASE_HORIZONTAL_AIR_DRAG = 0.91F;
    public static final float BASE_VERTICAL_AIR_DRAG = 0.98F;

    /** Camera-relative view rotation times projection (the 26.x Camera#getViewRotationProjectionMatrix). Uses the options FOV, so FOV effects are not included. */
    public static Matrix4f viewRotationProjection(Camera camera, Matrix4f dest) {
        var client = Minecraft.getInstance();
        Matrix4f projection = client.gameRenderer.getProjectionMatrix(client.options.fov().get().floatValue());
        Matrix4f rotation = new Matrix4f().rotation(camera.rotation().conjugate(new Quaternionf()));
        return dest.set(projection).mul(rotation);
    }
}
