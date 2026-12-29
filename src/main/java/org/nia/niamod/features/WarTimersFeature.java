package org.nia.niamod.features;

import com.mojang.blaze3d.platform.InputConstants;
import com.wynntils.core.components.Models;
import com.wynntils.core.text.StyledText;
import com.wynntils.core.text.fonts.WynnFont;
import com.wynntils.models.territories.TerritoryAttackTimer;
import com.wynntils.models.territories.TerritoryInfo;
import com.wynntils.utils.colors.CustomColor;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelTerrainRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.nia.niamod.config.NyahConfig;
import org.nia.niamod.managers.KeybindManager;
import org.nia.niamod.managers.SchedulerManager;
import org.nia.niamod.render.GradientBoxRenderPipeline;
import org.nia.niamod.util.TerritoryUtils;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@SuppressWarnings("unused")
public class WarTimersFeature extends Feature {
    private static final int RENDER_MIN_Y = 0;
    private static final int RENDER_MAX_Y = 512;
    private boolean showAll;

    @Override
    public void init() {
        LevelRenderEvents.BEFORE_RENDER_PASS.register(this::prepare);
        KeybindManager.registerKeybinding(
                "Show unqueued territories", InputConstants.UNKNOWN.getValue(), () -> showAll = !showAll);
        scheduleWarn();
    }

    @Override
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    private void scheduleWarn() {
        SchedulerManager.scheduleRepeating(
                this::warnUpcomingTerritories, () -> NyahConfig.getData().getWarnTime() * 20, () -> false);
    }

    private void warnUpcomingTerritories() {
        Minecraft mc = Minecraft.getInstance();
        if (isDisabled() || mc.player == null || NyahConfig.getData().getTerritoryWarningCount() <= 0) {
            return;
        }
        MutableComponent prefix =
                StyledText.fromString(
                                WynnFont.asBackgroundFont(
                                        "QUEUES",
                                        CustomColor.fromInt(0xFFEE6B6E),
                                        CustomColor.fromInt(0xFF3b1344),
                                        "NONE",
                                        "FLAG"))
                        .getComponent();
        long now = System.currentTimeMillis();
        long maxWarningWindowMillis = NyahConfig.getData().getMaxTimeTerr() * 60_000L;
        Models.GuildAttackTimer.getUpcomingTimers()
                .filter(timer -> isTimerWithinWarningWindow(timer, now, maxWarningWindowMillis))
                .sorted(Comparator.comparingLong(TerritoryAttackTimer::timerEnd))
                .limit(NyahConfig.getData().getTerritoryWarningCount())
                .map(this::createWarningLine)
                .forEach(line -> mc.player.sendSystemMessage(prefix.copy().append(line)));
    }

    private boolean isTimerWithinWarningWindow(
            TerritoryAttackTimer timer, long now, long maxWarningWindowMillis) {
        long remainingMillis = timer.timerEnd() - now;
        return remainingMillis >= 0 && remainingMillis < maxWarningWindowMillis;
    }

    private Component createWarningLine(TerritoryAttackTimer timer) {
        return Component.literal(
                        " " + timer.territoryName() + " - " + timeFromNow(timer.timerEnd()) + "\n")
                .withColor(0xFFEE6B6E);
    }

    private String timeFromNow(long end) {
        long diff = Math.max(0L, end - System.currentTimeMillis());
        int minutes = Math.toIntExact(diff / 60_000L);
        int seconds = Math.toIntExact((diff / 1_000L) % 60L);
        return String.format("%02d:%02d", minutes, seconds);
    }

    private void prepare(LevelTerrainRenderContext ctx) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (isDisabled() || player == null) {
            return;
        }
        Vec3 playerPosition = player.position();

        List<TerritoryAttackTimer> upcomingTimers = Models.GuildAttackTimer.getAttackTimers();
        int maximumDistanceSquared = getMaximumDistanceSquared();
        TerritoryPalette queuedPalette = queuedPalette();

        collectQueuedTerritories(upcomingTimers, playerPosition, maximumDistanceSquared)
                .forEach(territory -> prepareTerritory(territory, playerPosition, queuedPalette));
        if (showAll) {
            Set<String> queuedTerritoryNames =
                    upcomingTimers.stream()
                            .map(TerritoryAttackTimer::territoryName)
                            .collect(Collectors.toSet());
            TerritoryPalette unqueuedPalette = unqueuedPalette();
            collectUnqueuedTerritories(queuedTerritoryNames, playerPosition, maximumDistanceSquared)
                    .forEach(territory -> prepareTerritory(territory, playerPosition, unqueuedPalette));
        }
    }

    private int getMaximumDistanceSquared() {
        int maximumDistance = NyahConfig.getData().getMaximumDistance();
        return maximumDistance * maximumDistance;
    }

    private TerritoryPalette queuedPalette() {
        return new TerritoryPalette(NyahConfig.getData().getColor(), NyahConfig.getData().getColorInside());
    }

    private TerritoryPalette unqueuedPalette() {
        return new TerritoryPalette(NyahConfig.getData().getNotQColor(), NyahConfig.getData().getNotQInsideColor());
    }

    private List<TerritoryInfo> collectQueuedTerritories(
            List<TerritoryAttackTimer> upcomingTimers,
            Vec3 playerPosition,
            int maximumDistanceSquared) {
        return upcomingTimers.stream()
                .map(timer -> toQueuedTerritoryEntry(timer, playerPosition))
                .filter(entry -> entry != null && entry.distanceSquared() <= maximumDistanceSquared)
                .sorted(
                        Comparator.comparingLong(QueuedTerritoryEntry::timerEnd)
                                .thenComparingInt(QueuedTerritoryEntry::distanceSquared))
                .limit(NyahConfig.getData().getMaximumTerritories())
                .map(QueuedTerritoryEntry::territory)
                .toList();
    }

    private QueuedTerritoryEntry toQueuedTerritoryEntry(TerritoryAttackTimer timer, Vec3 playerPosition) {
        TerritoryInfo territory = Models.Territory.getApiTerritoryInfo(timer.territoryName());
        if (territory == null) {
            return null;
        }
        return new QueuedTerritoryEntry(territory, TerritoryUtils.territoryDistanceSqr(territory, playerPosition), timer.timerEnd());
    }

    private List<TerritoryInfo> collectUnqueuedTerritories(
            Set<String> queuedTerritoryNames,
            Vec3 playerPosition,
            int maximumDistanceSquared) {
        return Models.Territory.getApiTerritoryInfos().stream()
                .filter(territory -> !queuedTerritoryNames.contains(territory.getName()))
                .map(t -> new UnqueuedTerritoryEntry(t, TerritoryUtils.territoryDistanceSqr(t, playerPosition)))
                .filter(e -> e.distanceSquared() <= maximumDistanceSquared)
                .sorted(Comparator.comparingInt(UnqueuedTerritoryEntry::distanceSquared))
                .limit(NyahConfig.getData().getMaximumTerritories())
                .map(UnqueuedTerritoryEntry::territory)
                .toList();
    }

    private void prepareTerritory(
            TerritoryInfo territory,
            Vec3 playerPosition,
            TerritoryPalette palette) {
        boolean inTerritory = TerritoryUtils.insideTerritory(territory, playerPosition);
        int color = palette.colorFor(inTerritory);
        AABB box = new AABB(
                territory.getStartX(), RENDER_MIN_Y, territory.getStartZ(),
                territory.getEndX(), RENDER_MAX_Y, territory.getEndZ()
        ).inflate(inTerritory ? -0.001 : 0.001);
        GradientBoxRenderPipeline.addBox(box, color);
    }

    private record QueuedTerritoryEntry(TerritoryInfo territory, int distanceSquared, long timerEnd) {
    }

    private record UnqueuedTerritoryEntry(TerritoryInfo territory, int distanceSquared) {
    }

    private record TerritoryPalette(int defaultColor, int insideColor) {
        public int colorFor(boolean inside) {
            return inside ? insideColor : defaultColor;
        }
    }
}
