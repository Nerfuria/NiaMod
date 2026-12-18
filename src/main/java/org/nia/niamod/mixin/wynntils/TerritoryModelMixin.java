package org.nia.niamod.mixin.wynntils;

import com.wynntils.models.territories.TerritoryModel;
import org.nia.niamod.eventbus.NiaEventBus;
import org.nia.niamod.managers.FeatureManager;
import org.nia.niamod.models.events.WynntilsTerritoryApiUpdateEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TerritoryModel.class)
public class TerritoryModelMixin {

    @Inject(method = "updateTerritoryInfoMap", at = @At("HEAD"), cancellable = true)
    private void updateTerritoryInfo(CallbackInfo ci) {
        var territoryApi = FeatureManager.getTerritoryApiFeature();
        if (territoryApi != null && territoryApi.isEnabled()) {
            NiaEventBus.dispatch(new WynntilsTerritoryApiUpdateEvent());
            if (territoryApi.isTerritoryApiAvailable())
                ci.cancel();
        }
    }
}
