package org.nia.niamod.mixin;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.nia.niamod.eventbus.NiaEventBus;
import org.nia.niamod.features.ConsuTextFeature;
import org.nia.niamod.models.events.SlotRenderEvent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerScreen.class)
public class HandledScreenMixin {
    @Shadow
    @Final
    protected AbstractContainerMenu menu;

    @Inject(method = "extractSlots", at = @At("RETURN"))
    private void niamod$renderSlots(
            GuiGraphicsExtractor graphics,
            CallbackInfo ci
    ) {
        for (Slot slot : menu.slots) {
            NiaEventBus.dispatch(new SlotRenderEvent(
                    graphics,
                    slot.getItem(),
                    slot.x,
                    slot.y
            ));
        }
    }

    @Inject(method = "extractCarriedItem", at = @At("HEAD"))
    private void niamod$refreshCarriedConsumable(
            GuiGraphicsExtractor graphics,
            CallbackInfo ci
    ) {
        ConsuTextFeature.updateConsumableMetadata(menu.getCarried());
    }

    @Inject(method = "extractCarriedItem", at = @At("RETURN"))
    private void niamod$renderCarriedConsumableLabel(
            GuiGraphicsExtractor graphics,
            CallbackInfo ci
    ) {
        ItemStack stack = menu.getCarried();

        if (stack.isEmpty()) {
            return;
        }

        ConsuTextFeature.renderFloatingLabel(
                graphics,
                stack,
                (int) graphics.mouseX() - 8,
                (int) graphics.mouseY() - 8
        );
    }
}
