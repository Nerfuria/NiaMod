package org.nia.niamod.models.events;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;
import org.nia.niamod.eventbus.EventInfo;
import org.nia.niamod.eventbus.Preference;

@EventInfo(preference = Preference.CALLER)
public record SlotRenderEvent(GuiGraphicsExtractor context, ItemStack stack, int slotX, int slotY) {
}
