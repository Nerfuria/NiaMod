package org.nia.niamod.models.events;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.nia.niamod.eventbus.Cancelable;
import org.nia.niamod.eventbus.EventInfo;
import org.nia.niamod.eventbus.Preference;

@EventInfo(preference = Preference.CALLER)
public record HeldItemBobbingEvent(
        Minecraft minecraft,
        FirstPersonHandsAndItemsRenderer firstPersonHandsAndItemsRenderer,
        CameraRenderState cameraState,
        PoseStack poseStack
    ) implements Cancelable {
}
