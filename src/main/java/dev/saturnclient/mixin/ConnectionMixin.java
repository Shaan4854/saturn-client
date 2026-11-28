package dev.saturnclient.mixin;

import dev.saturnclient.utils.network.GameConnection;
import dev.saturnclient.SaturnClient;
import dev.saturnclient.events.AttackEvent;
import dev.saturnclient.events.PacketSentEvent;
import dev.saturnclient.events.PostAttackEvent;

import net.minecraft.client.Minecraft;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundAttackPacket;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandlerContext;
import com.mojang.logging.LogUtils;

@Mixin(Connection.class)
public abstract class ConnectionMixin {
    @Inject(method = "exceptionCaught", at = @At("HEAD"))
    private void saturn$logException(ChannelHandlerContext context, Throwable cause, CallbackInfo ci) {
        LogUtils.getLogger().error("Connection exception", cause);
    }

    @Inject(method = "send(Lnet/minecraft/network/protocol/Packet;Lio/netty/channel/ChannelFutureListener;Z)V", at = @At("HEAD"))
    private void saturn$packetSent(Packet<?> packet, ChannelFutureListener listener, boolean flush, CallbackInfo ci) {
        var client = Minecraft.getInstance();
        if (GameConnection.activeOnClientThread((Connection) (Object) this)) {
            SaturnClient.EVENTS.post(new PacketSentEvent(client, packet));
        }
    }

    @Inject(method = "send(Lnet/minecraft/network/protocol/Packet;Lio/netty/channel/ChannelFutureListener;Z)V", at = @At("HEAD"))
    private void saturn$beforeAttack(Packet<?> packet, ChannelFutureListener listener, boolean flush, CallbackInfo ci) {
        if (!(packet instanceof ServerboundAttackPacket attack)) {
            return;
        }
        var client = Minecraft.getInstance();
        if (!GameConnection.activeOnClientThread((Connection) (Object) this)) {
            return;
        }

        SaturnClient.EVENTS.post(new AttackEvent(client, attack.entityId()));
    }

    @Inject(method = "send(Lnet/minecraft/network/protocol/Packet;Lio/netty/channel/ChannelFutureListener;Z)V", at = @At("RETURN"))
    private void saturn$afterCriticalAttack(Packet<?> packet, ChannelFutureListener listener, boolean flush, CallbackInfo ci) {
        if (!(packet instanceof ServerboundAttackPacket)) {
            return;
        }
        var client = Minecraft.getInstance();
        if (GameConnection.activeOnClientThread((Connection) (Object) this)) {
            SaturnClient.EVENTS.post(new PostAttackEvent(client));
        }
    }
}
