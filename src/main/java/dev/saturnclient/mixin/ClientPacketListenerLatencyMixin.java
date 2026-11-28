package dev.saturnclient.mixin;

import dev.saturnclient.SaturnClient;
import dev.saturnclient.systems.modules.render.WatermarkModule;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.ping.ClientboundPongResponsePacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerLatencyMixin {
    @Inject(method = "handlePongResponse", at = @At("HEAD"))
    private void saturn$measureLatency(ClientboundPongResponsePacket packet, CallbackInfo ci) {
        SaturnClient.MODULES.get(WatermarkModule.class).onLatencyPong((ClientPacketListener) (Object) this, packet.time());
    }
}
