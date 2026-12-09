package dev.saturnclient.mixin;

import dev.saturnclient.SaturnClient;
import dev.saturnclient.systems.modules.render.FakePlayerModule;

import io.netty.channel.ChannelFutureListener;

import net.minecraft.client.Minecraft;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Connection.class)
public abstract class ConnectionFakePlayerMixin {
    @Inject(method = "send(Lnet/minecraft/network/protocol/Packet;Lio/netty/channel/ChannelFutureListener;Z)V",
            at = @At("HEAD"), cancellable = true)
    private void saturn$fakePlayer(Packet<?> packet, ChannelFutureListener listener, boolean flush, CallbackInfo ci) {
        var module = SaturnClient.MODULES.get(FakePlayerModule.class);
        if (dev.saturnclient.compat.Compat.isAttack(packet) && module.isFake(dev.saturnclient.compat.Compat.attackTarget(packet))) {
            var client = Minecraft.getInstance();
            if (client.isSameThread()) module.hit(client);
            ci.cancel();
        } else if (packet instanceof ServerboundInteractPacket interact && module.isFake(dev.saturnclient.compat.Compat.attackTarget(interact))) {
            ci.cancel();
        }
    }
}
