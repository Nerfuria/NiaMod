package org.nia.niamod;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import org.jetbrains.annotations.NotNull;
import org.nia.niamod.config.NyahConfig;

public class NiamodModMenu implements ModMenuApi {
    @Override
    @NotNull
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return NyahConfig::getConfigScreen;
    }
}
