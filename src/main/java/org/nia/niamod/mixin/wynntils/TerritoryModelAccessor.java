package org.nia.niamod.mixin.wynntils;

import com.wynntils.models.territories.TerritoryInfo;
import com.wynntils.models.territories.TerritoryModel;
import com.wynntils.services.map.pois.TerritoryPoi;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;
import java.util.Set;

@Mixin(TerritoryModel.class)
public interface TerritoryModelAccessor {
    @Accessor("territoryPoiMap")
    void setTerritoryPoiMap(Map<String, TerritoryPoi> territoryPoiMap);

    @Accessor("territoryInfoMap")
    void setTerritoryInfoMap(Map<String, TerritoryInfo> territoryInfoMap);

    @Accessor("allTerritoryPois")
    void setAllTerritoryPois(Set<TerritoryPoi> allTerritoryPois);

    @Accessor("consecutiveFailures")
    void setConsecutiveFailures(int consecutiveFailures);
}
