package org.nia.niamod.gui.render;

import com.mojang.renderpearl.api.GpuFormat;

public final class RenderTarget extends com.mojang.blaze3d.pipeline.RenderTarget implements AutoCloseable {
    public RenderTarget(String label, int width, int height, boolean useDepth) {
        super(label, GpuFormat.RGBA8_UNORM, useDepth ? GpuFormat.D32_FLOAT : null);
        createBuffers(width, height);
    }

    @Override
    public void close() {
        destroyBuffers();
    }
}
