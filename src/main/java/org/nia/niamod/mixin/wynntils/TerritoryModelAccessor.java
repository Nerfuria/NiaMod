package org.nia.niamod.mixin.wynntils;

import com.wynntils.models.territories.TerritoryInfo;
import com.wynntils.models.territories.TerritoryModel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;

@Mixin(TerritoryModel.class)
public interface TerritoryModelAccessor {
    @Accessor("territoryInfoMap")
    Map<String, TerritoryInfo> getTerritoryInfoMap();

    @Accessor("territoryInfoMap")
    void setTerritoryInfoMap(Map<String, TerritoryInfo> territoryInfoMap);

    @Accessor("lastGuildUpdate")
    void setLastGuildUpdate(long lastGuildUpdate);

    @Accessor("consecutiveFailures")
    void setConsecutiveFailures(int consecutiveFailures);
}
