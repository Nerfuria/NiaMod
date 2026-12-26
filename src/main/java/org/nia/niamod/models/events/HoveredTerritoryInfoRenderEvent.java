package org.nia.niamod.models.events;

import com.wynntils.models.territories.TerritoryInfo;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.nia.niamod.eventbus.EventInfo;
import org.nia.niamod.eventbus.Preference;

@EventInfo(preference = Preference.CALLER)
public record HoveredTerritoryInfoRenderEvent(
        GuiGraphicsExtractor guiGraphics,
        TerritoryInfo territoryInfo,
        float mapCenterX,
        float mapCenterZ,
        float centerX,
        float centerZ,
        float zoomRenderScale
) {
}
