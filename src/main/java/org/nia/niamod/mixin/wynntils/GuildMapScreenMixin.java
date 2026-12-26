package org.nia.niamod.mixin.wynntils;

import com.llamalad7.mixinextras.sugar.Local;
import com.wynntils.core.text.StyledText;
import com.wynntils.screens.maps.GuildMapScreen;
import com.wynntils.services.mapdata.features.builtin.TerritoryArea;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.nia.niamod.eventbus.NiaEventBus;
import org.nia.niamod.models.events.GetTerritoryTooltipEvent;
import org.nia.niamod.models.events.HoveredTerritoryInfoRenderEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(GuildMapScreen.class)
public class GuildMapScreenMixin {
    @Inject(
            method = "getTerritoryTooltipLines",
            at = @At(
                    value = "INVOKE",
                    target = "Ljava/util/List;add(Ljava/lang/Object;)Z",
                    ordinal = 4,
                    shift = At.Shift.AFTER
            )
    )
    private static void niamod$getTerritoryTooltipLines(
            TerritoryArea territoryArea,
            CallbackInfoReturnable<List<StyledText>> cir,
            @Local(name = "lines") List<StyledText> lines) {
        NiaEventBus.dispatch(new GetTerritoryTooltipEvent(territoryArea, lines));
    }

    @Inject(
            method = "doExtractRenderState",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/wynntils/screens/maps/GuildMapScreen;renderMapFeatures(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
                    shift = At.Shift.AFTER
            )
    )
    private void renderHoveredTerritoryPaths(GuiGraphicsExtractor guiGraphics, CallbackInfo ci) {
        AbstractMapScreenAccessor accessor = (AbstractMapScreenAccessor) this;
        if (!(accessor.getHoveredFeature() instanceof TerritoryArea territoryArea)) {
            return;
        }

        NiaEventBus.dispatch(new HoveredTerritoryInfoRenderEvent(
                guiGraphics,
                territoryArea.getTerritoryInfo(),
                accessor.getMapCenterX(),
                accessor.getMapCenterZ(),
                accessor.getCenterX(),
                accessor.getCenterZ(),
                accessor.getZoomRenderScale()
        ));
    }
}
