package org.nia.niamod.features;

import com.wynntils.core.text.StyledText;
import com.wynntils.handlers.chat.type.RecipientType;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.client.multiplayer.chat.GuiMessageSource;
import net.minecraft.client.multiplayer.chat.GuiMessageTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import org.nia.niamod.config.NyahConfig;
import org.nia.niamod.config.choices.ShoutReplacement;
import org.nia.niamod.eventbus.NiaEventBus;
import org.nia.niamod.eventbus.Subscribe;
import org.nia.niamod.mixin.ChatComponentAccessor;
import org.nia.niamod.models.events.ChatModifyEvent;
import org.nia.niamod.models.events.ExecuteRunnableClickEvent;

import java.util.List;
import java.util.Optional;

@SuppressWarnings("unused")
public class ShoutFilterFeature extends Feature {
    private static final TextColor GRAY_OUT_COLOR = TextColor.fromRgb(0x676767);

    private static MutableComponent gray(Component component) {
        MutableComponent copy = component.copy().withColor(GRAY_OUT_COLOR);

        List<Component> siblings = copy.getSiblings();
        siblings.replaceAll(ShoutFilterFeature::gray);

        return copy;
    }

    @Override
    public void init() {
        NiaEventBus.subscribe(this);
    }

    @Subscribe
    public void modifyChat(ChatModifyEvent event) {
        Component component = event.getMessage();

        if (!NyahConfig.getData().isShoutFilterFeatureEnabled()) {
            return;
        }

        if (!RecipientType.SHOUT.matchPattern(StyledText.fromComponent(component))) {
            return;
        }

        if (NyahConfig.getData().getShoutFilterMode() == ShoutReplacement.REMOVE) {
            event.setMessage(null);
        } else if (NyahConfig.getData().getShoutFilterMode() == ShoutReplacement.GRAY_OUT) {
            event.setMessage(gray(component));
        } else {
            Minecraft mc = Minecraft.getInstance();
            final int insertTick = mc.gui.hud.getGuiTicks();

            MutableComponent toReplace = Component.literal("Shout hidden, click to open");

            toReplace.withStyle(
                    Style.EMPTY
                            .withColor(TextColor.fromRgb(0x3b1344))
                            .withClickEvent(
                                    new ExecuteRunnableClickEvent(
                                            () -> {
                                                List<GuiMessage> allMessages =
                                                        ((ChatComponentAccessor) mc.gui.hud.getChat())
                                                                .niamod$allMessages();

                                                for (int i = 0; i < allMessages.size(); i++) {
                                                    if (allMessages.get(i).content().equals(toReplace)) {
                                                        allMessages.set(
                                                                i,
                                                                new GuiMessage(
                                                                        insertTick,
                                                                        component,
                                                                        null,
                                                                        GuiMessageSource.SYSTEM_CLIENT,
                                                                        GuiMessageTag.system()
                                                                )
                                                        );

                                                        ((ChatComponentAccessor) mc.gui.hud.getChat())
                                                                .niamod$refreshTrimmedMessages();
                                                        return;
                                                    }
                                                }
                                            })));

            event.setMessage(toReplace);
        }
    }
}
