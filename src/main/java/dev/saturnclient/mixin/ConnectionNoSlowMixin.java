package dev.saturnclient.mixin;

import dev.saturnclient.utils.network.GameConnection;
import dev.saturnclient.SaturnClient;
import dev.saturnclient.systems.modules.movement.NoSlowModule;
import dev.saturnclient.utils.combat.ShieldStates;
import dev.saturnclient.utils.player.ServerMoves;

import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandlerContext;

import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Connection.class)
public abstract class ConnectionNoSlowMixin {
    @Inject(method = "channelRead0(Lio/netty/channel/ChannelHandlerContext;Lnet/minecraft/network/protocol/Packet;)V", at = @At("HEAD"), cancellable = true)
    private void saturn$arrived(ChannelHandlerContext context, Packet<?> packet, CallbackInfo ci) {
        if (!saturn$game()) return;
        SaturnClient.MODULES.get(NoSlowModule.class).tracker().arrived(packet);
        ServerMoves.INSTANCE.arrived(packet);
        ShieldStates.INSTANCE.arrived(packet);
    }

    @Inject(method = "doSendPacket", at = @At("HEAD"))
    private void saturn$sent(Packet<?> packet, ChannelFutureListener listener, boolean flush, CallbackInfo ci) {
        if (!saturn$game()) return;
        SaturnClient.MODULES.get(NoSlowModule.class).tracker().sent(packet);
        ServerMoves.INSTANCE.sent(packet);
    }

    @Unique
    private boolean saturn$game() {
        return GameConnection.active((Connection) (Object) this);
    }
}
