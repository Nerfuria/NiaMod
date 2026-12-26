package org.nia.niamod;

import net.fabricmc.loader.api.FabricLoader;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;

public class NiamodMixinPlugin implements IMixinConfigPlugin {

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (mixinClassName.contains("wynnextras")) {
            return FabricLoader.getInstance().isModLoaded("wynnextras");
        }
        return true;
    }
}