package org.nia.niamod.features;

import net.minecraft.world.InteractionHand;
import org.joml.Matrix4f;
import org.nia.niamod.config.NyahConfig;
import org.nia.niamod.eventbus.NiaEventBus;
import org.nia.niamod.eventbus.Subscribe;
import org.nia.niamod.models.events.HeldItemRenderEvent;

@SuppressWarnings("unused")
public class ViewModelTransformationFeature extends Feature {
    @Override
    public void init() {
        NiaEventBus.subscribe(this);
    }

    @Subscribe
    public void modifyRender(HeldItemRenderEvent event) {
        if (event.hand() == InteractionHand.MAIN_HAND) {
            var config = NyahConfig.getData();
            event
                    .matrix()
                    .mulPose(
                            new Matrix4f()
                                    .translate(
                                            config.getXOffset() / 100f,
                                            config.getYOffset() / 100f,
                                            config.getZOffset() / 100f)
                                    .rotateX((float) Math.toRadians(config.getXRotation()))
                                    .rotateY((float) Math.toRadians(config.getYRotation()))
                                    .rotateZ((float) Math.toRadians(config.getZRotation()))
                                    .scale(config.getItemScale()));
        }
    }
}
