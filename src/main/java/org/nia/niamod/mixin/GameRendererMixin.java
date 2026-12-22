package org.nia.niamod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.nia.niamod.config.NyahConfig;
import org.nia.niamod.eventbus.NiaEventBus;
import org.nia.niamod.models.events.GameRendererCloseEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @WrapOperation(
            method = "renderItemInHand",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/GameRenderer;bobView(Lnet/minecraft/client/renderer/state/level/CameraRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;)V"
            )
    )
    private void niamod$disableHandBobbing(
            GameRenderer instance,
            CameraRenderState cameraState,
            PoseStack poseStack,
            Operation<Void> original
    ) {
        if (NyahConfig.getData().isDisableHeldBobbing()) {
            return;
        }

        original.call(instance, cameraState, poseStack);
    }

    @Inject(method = "close", at = @At("RETURN"))
    private void niamod$onGameRendererClose(CallbackInfo ci) {
        NiaEventBus.dispatch(new GameRendererCloseEvent());
    }
}
