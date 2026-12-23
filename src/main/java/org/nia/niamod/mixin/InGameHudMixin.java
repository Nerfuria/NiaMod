package org.nia.niamod.mixin;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.nia.niamod.eventbus.NiaEventBus;
import org.nia.niamod.models.events.SlotRenderEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
public class InGameHudMixin {
    @Inject(
            method = "extractSlot",
            at = @At("RETURN")
    )
    private void niamod$render(
            GuiGraphicsExtractor graphics,
            int x,
            int y,
            Player player,
            ItemStack itemStack,
            int seed,
            CallbackInfo ci
    ) {
        NiaEventBus.dispatch(new SlotRenderEvent(graphics, itemStack, x, y));
    }
}
