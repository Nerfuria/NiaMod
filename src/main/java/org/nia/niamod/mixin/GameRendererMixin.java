package org.nia.niamod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import org.nia.niamod.eventbus.NiaEventBus;
import org.nia.niamod.models.events.HeldItemBobbingEvent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Final
    @Shadow
    private Minecraft minecraft;

    @Shadow
    @Final
    public FirstPersonHandsAndItemsRenderer firstPersonHandsAndItemsRenderer;

    @Unique
    private boolean niamod$skipVanillaHandRender = false;

    @Inject(
            method = "renderItemInHand",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/GameRenderer;bobView(Lnet/minecraft/client/renderer/state/level/CameraRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;)V",
                    shift = At.Shift.BEFORE
            )
    )
    private void niamod$onBeforeBobView(
            CameraRenderState cameraState,
            PlayerRenderState playerState,
            GpuTextureView depthTextureView,
            CallbackInfo ci,
            @Local(name = "poseStack") PoseStack poseStack
    ) {
        niamod$skipVanillaHandRender = false;

        HeldItemBobbingEvent event = new HeldItemBobbingEvent(
                this.minecraft,
                firstPersonHandsAndItemsRenderer,
                cameraState,
                poseStack
        );

        NiaEventBus.dispatch(event, canceled -> niamod$skipVanillaHandRender = true);
    }

    @WrapOperation(
            method = "renderItemInHand",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/FirstPersonHandsAndItemsRenderer;submitHandsWithItems(FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/PlayerRenderState;Lnet/minecraft/client/renderer/state/level/FirstPersonHandsAndItemsRenderState;)V"
            )
    )
    private void niamod$skipRender(
            FirstPersonHandsAndItemsRenderer instance,
            float partialTicks,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            PlayerRenderState playerState,
            FirstPersonHandsAndItemsRenderState state,
            Operation<Void> original
    ) {
        if (niamod$skipVanillaHandRender) {
            niamod$skipVanillaHandRender = false;
            return;
        }
        original.call(
                instance,
                partialTicks,
                poseStack,
                submitNodeCollector,
                playerState,
                state
        );
    }
}
