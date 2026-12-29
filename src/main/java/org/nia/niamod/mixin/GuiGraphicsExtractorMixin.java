package org.nia.niamod.mixin;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.nia.niamod.eventbus.NiaEventBus;
import org.nia.niamod.gui.render.GuiGraphicsScissorState;
import org.nia.niamod.models.events.SlotRenderEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.Deque;

@Mixin(GuiGraphicsExtractor.class)
public abstract class GuiGraphicsExtractorMixin implements GuiGraphicsScissorState {
    @Unique
    private final Deque<ScreenRectangle> niamod$scissorAreas = new ArrayDeque<>();

    @Inject(method = "enableScissor", at = @At("TAIL"))
    private void niamod$trackEnableScissor(int x0, int y0, int x1, int y1, CallbackInfo ci) {
        ScreenRectangle requested = new ScreenRectangle(
                x0,
                y0,
                Math.max(0, x1 - x0),
                Math.max(0, y1 - y0)
        );
        ScreenRectangle current = niamod$scissorAreas.peekLast();
        ScreenRectangle next = current == null ? requested : current.intersection(requested);
        niamod$scissorAreas.addLast(next == null ? ScreenRectangle.empty() : next);
    }

    @Inject(method = "disableScissor", at = @At("TAIL"))
    private void niamod$trackDisableScissor(CallbackInfo ci) {
        if (!niamod$scissorAreas.isEmpty()) {
            niamod$scissorAreas.removeLast();
        }
    }

    @Inject(
            method = "item(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;III)V",
            at = @At("TAIL")
    )
    private void niamod$onItem(
            @Nullable LivingEntity owner,
            @Nullable Level level,
            ItemStack itemStack,
            int x,
            int y,
            int seed,
            CallbackInfo ci
    ) {
        if (itemStack.isEmpty())
            return;

        NiaEventBus.dispatch(new SlotRenderEvent(
                (GuiGraphicsExtractor) (Object) this,
                itemStack,
                x,
                y
        ));
    }

    @Override
    public ScreenRectangle niamod$getCurrentScissorArea() {
        return niamod$scissorAreas.peekLast();
    }
}
