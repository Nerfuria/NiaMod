package org.nia.niamod.models.listener;

import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import org.nia.niamod.eventbus.Subscribe;
import org.nia.niamod.managers.FeatureManager;
import org.nia.niamod.models.events.ContainerSetSlotEvent;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ResourceTickListener {
    private static final int RESOURCES_ITEM_SLOT = 14;
    private static final Pattern RESOURCE_TICK_PATTERN =
            Pattern.compile("^§7Resources move every 60s §8\\((\\d+)s\\)$");
    private final int containerId;

    public ResourceTickListener(int containerId) {
        this.containerId = containerId;
    }

    @Subscribe
    public void slotChanged(ContainerSetSlotEvent event) {
        if (event.containerId() != containerId)
            return;

        int slotIndex = event.slot();

        ItemStack itemStack = event.itemStack();

        if (slotIndex != RESOURCES_ITEM_SLOT) {
            return;
        }

        if (!itemStack.is(Items.BREAD))
            return;


        Component customName = itemStack.get(DataComponents.CUSTOM_NAME);
        if (customName == null || !customName.getString().equals("§a§lResources"))
            return;

        ItemLore lore = itemStack.get(DataComponents.LORE);
        if (lore == null)
            return;

        for (Component line : lore.lines()) {
            Matcher matcher = RESOURCE_TICK_PATTERN.matcher(line.getString());
            if (matcher.matches()) {
                int s = Integer.parseInt(matcher.group(1));
                FeatureManager.getResTickFeature().setLastRealResTick(s);
            }
        }
    }
}
