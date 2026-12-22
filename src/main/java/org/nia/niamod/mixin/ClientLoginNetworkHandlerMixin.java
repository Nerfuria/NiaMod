package org.nia.niamod.mixin;

import net.minecraft.client.multiplayer.ClientHandshakePacketListenerImpl;
import net.minecraft.network.protocol.login.ClientboundKeyPacket;
import org.nia.niamod.eventbus.NiaEventBus;
import org.nia.niamod.models.events.ServerJoinEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientHandshakePacketListenerImpl.class)
public class ClientLoginNetworkHandlerMixin {

    @Inject(method = "handleKey", at = @At("RETURN"))
    public void onHello(ClientboundKeyPacket packet, CallbackInfo ci) {
        NiaEventBus.dispatch(new ServerJoinEvent(packet.serverId()));
    }

}