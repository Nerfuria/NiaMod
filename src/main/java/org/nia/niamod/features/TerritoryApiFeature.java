package org.nia.niamod.features;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.wynntils.core.WynntilsMod;
import com.wynntils.core.components.Managers;
import com.wynntils.core.components.Models;
import com.wynntils.models.territories.TerritoryInfo;
import com.wynntils.models.territories.TerritoryModel;
import com.wynntils.models.territories.event.TerritoriesUpdatedEvent;
import lombok.Getter;
import net.minecraft.client.Minecraft;
import org.nia.niamod.NiamodClient;
import org.nia.niamod.config.NyahConfig;
import org.nia.niamod.eventbus.NiaEventBus;
import org.nia.niamod.eventbus.Subscribe;
import org.nia.niamod.mixin.wynntils.TerritoryModelAccessor;
import org.nia.niamod.mixin.wynntils.TerritoryNetworkInvoker;
import org.nia.niamod.models.events.GuildMapResourcesUpdateEvent;
import org.nia.niamod.models.events.GuildMapUpdateEvent;
import org.nia.niamod.models.events.WynntilsTerritoryApiUpdateEvent;
import org.nia.niamod.util.WebUtils;

import java.lang.reflect.Field;
import java.net.http.HttpResponse;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.Map;

public class TerritoryApiFeature extends Feature {
    private static final Gson TERRITORY_INFO_GSON = new GsonBuilder()
            .registerTypeHierarchyAdapter(TerritoryInfo.class, new TerritoryInfo.TerritoryDeserializer())
            .create();
    @Getter
    private volatile boolean territoryApiAvailable;
    private int errors = 0;
    @Getter
    private long territoryLastTick = 0;

    @Subscribe
    public void UpdateTerritories(WynntilsTerritoryApiUpdateEvent event) {
        if (this.enabled) {
            WebUtils.queryAPIAsyncH(NyahConfig.getData().getApiBase() + "guild/list/territory")
                    .thenApplyAsync(this::parseTerritoryApi, Minecraft.getInstance())
                    .exceptionallyAsync(ex -> {
                        NiamodClient.LOGGER.error("Failed to fetch/parse territory API response", ex);
                        territoryApiAvailable = false;
                        errors++;
                        if (errors >= 5) {
                            this.enabled = false;
                            NiamodClient.LOGGER.error("Too many exceptions in Territory Api Feature, disabling.");
                        }
                        return null;
                    }, Minecraft.getInstance());
        }
    }

    private HttpResponse<String> parseTerritoryApi(HttpResponse<String> data) {
        if (!this.enabled)
            return data;

        long newTerritoryLastTick = data.headers()
                .firstValue("territorylasttick")
                .map(value -> OffsetDateTime.parse(value.replace(' ', 'T')).toInstant().toEpochMilli())
                .orElseThrow(() -> new RuntimeException("Missing territorylasttick header"));

        JsonObject json = JsonParser.parseString(data.body()).getAsJsonObject();
        TerritoryModelAccessor territoryModelAccessor = (TerritoryModelAccessor) (Object) Models.Territory;
        Map<String, TerritoryInfo> tempInfoMap = new HashMap<>();

        for (Map.Entry<String, JsonElement> entry : json.entrySet()) {
            JsonObject territoryObject = entry.getValue().getAsJsonObject();
            territoryObject.addProperty("name", entry.getKey());
            TerritoryInfo territoryInfo = TERRITORY_INFO_GSON.fromJson(territoryObject, TerritoryInfo.class);
            if (!territoryInfo.hasDetails())
                throw new IllegalStateException("Missing details for territory " + entry.getKey());
            tempInfoMap.put(entry.getKey(), territoryInfo);
        }
        if (tempInfoMap.isEmpty())
            throw new IllegalStateException("Empty territory API response");

        // Wynntils api update shenanigans
        territoryModelAccessor.setTerritoryInfoMap(Map.copyOf(tempInfoMap));
        territoryModelAccessor.setLastGuildUpdate(System.currentTimeMillis());
        territoryModelAccessor.setConsecutiveFailures(0);
        Managers.TickScheduler.scheduleNextTick(() -> {
            invalidateTerritoryNetwork();
            // Won't bother doing this
            // territoryModelAccessor.upgradeEstimator.onApiTerritoriesUpdated();
            WynntilsMod.postEvent(new TerritoriesUpdatedEvent.Api());
        });

        if (newTerritoryLastTick != this.territoryLastTick) {
            this.territoryLastTick = newTerritoryLastTick;
            NiaEventBus.dispatch(new GuildMapResourcesUpdateEvent());
        }

        NiaEventBus.dispatch(new GuildMapUpdateEvent());

        territoryApiAvailable = true;
        errors = 0;
        return data;
    }

    private static void invalidateTerritoryNetwork() {
        // Has to be done with reflection bc the class isn't public
        try {
            Field field = TerritoryModel.class.getDeclaredField("territoryNetwork");
            field.setAccessible(true);
            ((TerritoryNetworkInvoker) field.get(Models.Territory)).niamod$invalidate();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Failed to invalidate territory network", e);
        }
    }

    @Override
    public void init() {
        NiaEventBus.subscribe(this);
    }
}
