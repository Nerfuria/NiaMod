package org.nia.niamod.models.events;

import com.wynntils.core.text.StyledText;
import com.wynntils.services.mapdata.features.builtin.TerritoryArea;
import org.nia.niamod.eventbus.EventInfo;
import org.nia.niamod.eventbus.Preference;

import java.util.List;

@EventInfo(preference = Preference.CALLER)
public record GetTerritoryTooltipEvent(
        TerritoryArea territoryArea,
        List<StyledText> lines
) {
}
