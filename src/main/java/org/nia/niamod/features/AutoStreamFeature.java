package org.nia.niamod.features;

import com.wynntils.core.components.Models;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import org.nia.niamod.config.NyahConfig;
import org.nia.niamod.eventbus.NiaEventBus;
import org.nia.niamod.eventbus.Subscribe;
import org.nia.niamod.models.events.BossBarNameEvent;
import org.nia.niamod.models.events.CommandSentEvent;
import org.nia.niamod.util.McUtils;

public class AutoStreamFeature extends Feature {

    private long streamCooldownStart;
    private long commandCooldownStart;
    private boolean streamEnabled = false;
    private static final int COMMAND_COOLDOWN = 1000;

    @Override
    public void init() {
        NiaEventBus.subscribe(this);
        ClientTickEvents.END_CLIENT_TICK.register(client ->
                runSafe("onTick", () -> onTick(client)));
        this.enabled = false;
    }

    @Override
    public void setEnabled(boolean enabled) {
        if (enabled)
            this.enable();
        else
            this.disable();
    }

    public void enable() {
        var mc = Minecraft.getInstance();
        if (!streamEnabled && mc.getConnection() != null) {
            mc.getConnection().sendCommand("stream");
            commandCooldownStart = System.currentTimeMillis();
            streamEnabled = true;
        }
        this.enabled = true;
        McUtils.logMessageToClient("Auto stream enabled.");
    }

    public void disable() {
        var connection = Minecraft.getInstance().getConnection();
        if (streamEnabled && connection != null) {
            connection.sendCommand("stream");
            streamEnabled = false;
        }
        this.enabled = false;
        McUtils.logMessageToClient("Auto stream disabled.");
    }

    public void toggle() {
        if (isEnabled()) {
            disable();
        } else {
            enable();
        }
    }

    private void onTick(Minecraft mc) {
        if (isDisabled())
            return;

        long currentTime = System.currentTimeMillis();
        if (!Models.WorldState.onWorld() || (mc.getConnection() == null)) {
            commandCooldownStart = currentTime;
            streamEnabled = false;
            return;
        }

        boolean isStreamCooldownOver = (currentTime - streamCooldownStart) >= NyahConfig.getData().getStreamCooldown();
        boolean isCommandCooldownOver = (currentTime - commandCooldownStart) >= COMMAND_COOLDOWN;

        if (isStreamCooldownOver && isCommandCooldownOver) {
            mc.getConnection().sendCommand("stream");
            commandCooldownStart = currentTime;
            streamEnabled = true;
        }
    }

    @Subscribe
    private void onBossBar(BossBarNameEvent event) {
        if (event.getTitle().getString().contains("Streamer mode enabled")) {
            streamCooldownStart = System.currentTimeMillis();
        }
    }

    @Subscribe
    private void onCommand(CommandSentEvent event) {
        if (event.command().startsWith("stream")) {
            streamEnabled = !streamEnabled;
            if (isEnabled()) {
                this.disable();
            }
        }
    }
}
