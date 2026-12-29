package org.nia.niamod.models.events;

import net.minecraft.world.item.ItemStack;
import org.nia.niamod.eventbus.EventInfo;
import org.nia.niamod.eventbus.Preference;

@EventInfo(preference = Preference.CALLER)
public record ContainerSetSlotEvent(int containerId, int slot, ItemStack itemStack) {
}