package org.nia.niamod.features;

import com.wynntils.core.components.Models;
import com.wynntils.models.territories.TerritoryInfo;
import com.wynntils.models.territories.type.GuildResource;
import com.wynntils.utils.type.CappedValue;
import lombok.Getter;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.nia.niamod.eventbus.NiaEventBus;
import org.nia.niamod.eventbus.Subscribe;
import org.nia.niamod.managers.FeatureManager;
import org.nia.niamod.managers.OverlayManager;
import org.nia.niamod.mixin.wynntils.TerritoryModelAccessor;
import org.nia.niamod.models.events.GuildMapResourcesUpdateEvent;
import org.nia.niamod.models.listener.ResourceTickListener;
import org.nia.niamod.overlays.ResourceTickOverlay;
import org.nia.niamod.util.MathUtils;
import org.nia.niamod.util.TerritoryUtils;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public class ResourceTickFeature extends Feature {
    private static final int RESOURCE_TICK_OFFSET_SECONDS = 2;

    @Getter
    private int currentMapTick = -1;
    private Instant lastResTick = null;
    private Instant lastRealResTick = null;
    @Getter
    private ResourceTickOverlay resTickOverlay;

    @Override
    public void init() {
        NiaEventBus.subscribe(this);
        resTickOverlay = new ResourceTickOverlay(this::getSecondsUntilResTick);
        OverlayManager.registerOverlay(resTickOverlay);

        ScreenEvents.AFTER_INIT.register(this::afterScreenInit);
    }

    private void afterScreenInit(Minecraft minecraft, Screen screen, int i, int i1) {
        if (isDisabled() || !(screen instanceof AbstractContainerScreen<?> container))
            return;

        String title = container.getTitle().getString();
        TerritoryModelAccessor territoryModelAccessor = (TerritoryModelAccessor) (Object) Models.Territory;
        if (!territoryModelAccessor.getTerritoryInfoMap().containsKey(title))
            return;

        AbstractContainerMenu menu = container.getMenu();
        ResourceTickListener resourceTickListener = new ResourceTickListener(menu.containerId);
        NiaEventBus.subscribe(resourceTickListener);

        ScreenEvents.remove(screen).register(removed -> {
            NiaEventBus.unsubscribe(resourceTickListener);
        });
    }

    @Subscribe
    public void onGuildMapResourcesUpdate(GuildMapResourcesUpdateEvent event) {
        if (isDisabled())
            return;

        Instant territoryLastTick = Instant.ofEpochMilli(FeatureManager.getTerritoryApiFeature().getTerritoryLastTick());

        currentMapTick = calcMapTick();
        lastResTick = territoryLastTick.minusSeconds(currentMapTick + RESOURCE_TICK_OFFSET_SECONDS);
    }

    private int calcMapTick() {
        List<TerritoryInfo> territories = Models.Territory.getTerritoryNames()
                .map(Models.Territory::getApiTerritoryInfo).toList();
        List<Integer> mapTicks = new ArrayList<>();
        Instant oneMinuteAgo = Instant.now().minusSeconds(60);

        for (TerritoryInfo territoryInfo : territories) {
            if (territoryInfo == null || territoryInfo.getAcquired() == null || territoryInfo.getAcquired().isAfter(oneMinuteAgo))
                continue;
            if (territoryInfo.isHeadquarters())
                continue;

            int emeraldGeneration = territoryInfo.getGeneration(GuildResource.EMERALD);
            if (emeraldGeneration < 250000)
                continue;

            boolean hasResourceProductionBuff = false;
            for (GuildResource resource : TerritoryUtils.RESOURCES) {
                if (!resource.isMaterialResource())
                    continue;
                if (territoryInfo.getGeneration(resource) >= 4800) {
                    hasResourceProductionBuff = true;
                    break;
                }
            }
            if (hasResourceProductionBuff)
                continue;

            CappedValue emeraldStorage = territoryInfo.getStorage(GuildResource.EMERALD);
            if (emeraldStorage == null || emeraldStorage.max() < 6000)
                continue;
            int resourceStorageLevel = TerritoryUtils.getResStorageLevel(territoryInfo);
            if (resourceStorageLevel < 1)
                continue;

            int resourceStorageCost = TerritoryUtils.resStorageLevelToCost(resourceStorageLevel);
            float emeraldsPerMin = (emeraldGeneration - resourceStorageCost) / 60f;
            mapTicks.add(Math.round((emeraldStorage.current() / emeraldsPerMin) * 60));
        }
        return MathUtils.mode(mapTicks);
    }

    public int getSecondsUntilResTick() {
        Instant resTick;
        if (lastRealResTick != null && Duration.between(lastRealResTick, Instant.now()).getSeconds() < 60 * 60 * 2)
            resTick = lastRealResTick;
        else if (lastResTick != null)
            resTick = lastResTick;
        else
            return -1;
        int secondsSinceResTick = (int) Duration.between(resTick, Instant.now()).getSeconds();
        return 60 - (secondsSinceResTick % 60);
    }

    public void setLastRealResTick(int secondsUntilResTick) {
        Instant now = Instant.now();
        this.lastRealResTick = now.plusSeconds(secondsUntilResTick).minusSeconds(60);
    }
}
