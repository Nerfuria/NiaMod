package org.nia.niamod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.chat.ChatListener;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.world.item.ItemStack;
import org.nia.niamod.eventbus.NiaEventBus;
import org.nia.niamod.models.events.ChatMessageReceivedEvent;
import org.nia.niamod.models.events.ChatModifyEvent;
import org.nia.niamod.models.events.ContainerSetSlotEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ClientPacketListener.class, remap = false)
public class ClientPacketListenerMixin {
    @WrapOperation(
            method = "handleSystemChat",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/multiplayer/chat/ChatListener;handleSystemMessage(Lnet/minecraft/network/chat/Component;Z)V"
            )
    )
    public void wrap(ChatListener instance, Component message, boolean remote, Operation<Void> original) {
        if (remote) {
            original.call(instance, message, true);
            return;
        }
        ChatModifyEvent event = new ChatModifyEvent(message);
        NiaEventBus.dispatch(event);
        Component modified = event.getMessage();
        if (modified == null) return;
        NiaEventBus.dispatch(new ChatMessageReceivedEvent(modified));
        original.call(instance, modified, false);
    }

    @Inject(
            method = "handleContainerSetSlot",
            at = @At("TAIL")
    )
    private void onContainerSetSlot(
            ClientboundContainerSetSlotPacket packet,
            CallbackInfo ci
    ) {
        int containerId = packet.getContainerId();
        if (containerId == 0)
            return;

        int slot = packet.getSlot();
        ItemStack itemStack = packet.getItem();
        NiaEventBus.dispatch(new ContainerSetSlotEvent(containerId, slot, itemStack));
    }
}
