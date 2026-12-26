package org.nia.niamod.mixin.wynntils;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(targets = "com.wynntils.models.territories.TerritoryNetwork", remap = false)
public interface TerritoryNetworkInvoker {
    @Invoker("invalidate")
    void niamod$invalidate();
}