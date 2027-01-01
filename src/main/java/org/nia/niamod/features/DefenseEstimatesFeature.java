package org.nia.niamod.features;

import com.wynntils.core.text.StyledText;
import com.wynntils.models.territories.TerritoryInfo;
import org.nia.niamod.eventbus.NiaEventBus;
import org.nia.niamod.eventbus.Subscribe;
import org.nia.niamod.models.defense.DefenseEstimate;
import org.nia.niamod.models.events.GetTerritoryTooltipEvent;
import org.nia.niamod.models.events.GuildMapResourcesUpdateEvent;
import org.nia.niamod.util.DefenseEstimateUtils;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DefenseEstimatesFeature extends Feature {
    private final Map<String, DefenseEstimate> estimateCache = new HashMap<>(16);

    private DefenseEstimate estimate(TerritoryInfo territoryInfo) {
        if (territoryInfo == null) {
            return DefenseEstimate.EMPTY;
        }
        DefenseEstimate cached = estimateCache.get(territoryInfo.getName());
        if (cached != null) {
            return cached;
        }

        DefenseEstimate estimate = DefenseEstimateUtils.estimate(territoryInfo);
        estimateCache.put(territoryInfo.getName(), estimate);
        return estimate;
    }

    @Subscribe
    private void onGetTerritoryTooltip(GetTerritoryTooltipEvent event) {
        for (String line : tooltipLines(event.territoryArea().getTerritoryInfo())) {
            event.lines().add(StyledText.fromString(line));
        }
    }

    private List<String> tooltipLines(TerritoryInfo territoryInfo) {
        if (!territoryInfo.hasDetails())
            return List.of();
        return DefenseEstimateUtils.tooltipLines(
                territoryInfo.getName(),
                estimate(territoryInfo));
    }

    public void init() {
        estimateCache.clear();
        NiaEventBus.subscribe(this);
    }

    public void clearCache() {
        estimateCache.clear();
    }

    @Subscribe
    private void onGuildMapResourcesUpdate(GuildMapResourcesUpdateEvent event) {
        this.clearCache();
    }
}
