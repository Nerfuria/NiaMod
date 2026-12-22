package org.nia.niamod.gui.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.pipeline.*;
import lombok.experimental.UtilityClass;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.resources.Identifier;

@UtilityClass
public class GuiPipelines {
    private static final String NAMESPACE = "niamod";
    public static final GuiPipeline GUI_ROUNDED_RECT = GuiPipeline.of(() -> RenderPipeline.builder()
            .withLocation(Identifier.fromNamespaceAndPath(NAMESPACE, "pipeline/gui_rounded_rect"))
            .withVertexShader(Identifier.fromNamespaceAndPath(NAMESPACE, "core/gui_shape"))
            .withFragmentShader(Identifier.fromNamespaceAndPath(NAMESPACE, "core/gui_rounded_rect"))
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withDepthStencilState(new DepthStencilState(CompareOp.ALWAYS_PASS, false))
            .withCull(false)
            .withVertexBinding(0, DefaultVertexFormat.ENTITY)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .build());

    public static final GuiPipeline GUI_ROUTE = GuiPipeline.of(() -> RenderPipeline.builder()
            .withLocation(Identifier.fromNamespaceAndPath(NAMESPACE, "pipeline/gui_route"))
            .withVertexShader(Identifier.fromNamespaceAndPath(NAMESPACE, "core/gui_route"))
            .withFragmentShader(Identifier.fromNamespaceAndPath(NAMESPACE, "core/gui_route"))
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withDepthStencilState(new DepthStencilState(CompareOp.ALWAYS_PASS, false))
            .withCull(false)
            .withVertexBinding(0, DefaultVertexFormat.ENTITY)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .build());

    public static final GuiPipeline GUI_PORTAL_OVERLAY = GuiPipeline.of(() -> RenderPipeline.builder()
            .withLocation(Identifier.fromNamespaceAndPath(NAMESPACE, "pipeline/gui_portal_overlay"))
            .withVertexShader(Identifier.fromNamespaceAndPath(NAMESPACE, "core/gui_shape"))
            .withFragmentShader(Identifier.fromNamespaceAndPath(NAMESPACE, "core/gui_portal_overlay"))
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withDepthStencilState(new DepthStencilState(CompareOp.ALWAYS_PASS, false))
            .withCull(false)
            .withVertexBinding(0, DefaultVertexFormat.ENTITY)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .build());

    public static final GuiPipeline GUI_PORTAL_CAPTURE = GuiPipeline.of(() -> RenderPipeline.builder()
            .withLocation(Identifier.fromNamespaceAndPath(NAMESPACE, "pipeline/gui_portal_capture"))
            .withVertexShader(Identifier.fromNamespaceAndPath(NAMESPACE, "core/gui_portal"))
            .withFragmentShader(Identifier.fromNamespaceAndPath(NAMESPACE, "core/gui_portal_capture"))
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withDepthStencilState(new DepthStencilState(CompareOp.ALWAYS_PASS, false))
            .withCull(false)
            .withVertexBinding(0, DefaultVertexFormat.ENTITY)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .build());

    public static final GuiPipeline GUI_INCINERATE_CAPTURE = GuiPipeline.of(() -> RenderPipeline.builder()
            .withLocation(Identifier.fromNamespaceAndPath(NAMESPACE, "pipeline/gui_incinerate_capture"))
            .withVertexShader(Identifier.fromNamespaceAndPath(NAMESPACE, "core/gui_portal"))
            .withFragmentShader(Identifier.fromNamespaceAndPath(NAMESPACE, "core/gui_incinerate_capture"))
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withDepthStencilState(new DepthStencilState(CompareOp.ALWAYS_PASS, false))
            .withCull(false)
            .withVertexBinding(0, DefaultVertexFormat.ENTITY)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .build());

    public static final GuiPipeline GUI_MUSHROOM_CAPTURE = GuiPipeline.of(() -> RenderPipeline.builder()
            .withLocation(Identifier.fromNamespaceAndPath(NAMESPACE, "pipeline/gui_mushroom_capture"))
            .withVertexShader(Identifier.fromNamespaceAndPath(NAMESPACE, "core/gui_portal"))
            .withFragmentShader(Identifier.fromNamespaceAndPath(NAMESPACE, "core/gui_mushroom_capture"))
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withDepthStencilState(new DepthStencilState(CompareOp.ALWAYS_PASS, false))
            .withCull(false)
            .withVertexBinding(0, DefaultVertexFormat.ENTITY)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .build());

    public static final GuiPipeline GUI_PORTAL_SNAPSHOT_BLIT = GuiPipeline.of(() -> RenderPipeline.builder()
            .withLocation(Identifier.fromNamespaceAndPath(NAMESPACE, "pipeline/gui_portal_snapshot_blit"))
            .withVertexShader("core/screenquad")
            .withFragmentShader(Identifier.fromNamespaceAndPath(NAMESPACE, "post/gui_portal_snapshot_blit"))
            .withBindGroupLayout(BindGroupLayouts.IN_SAMPLER )
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withDepthStencilState(new DepthStencilState(CompareOp.ALWAYS_PASS, false))
            .withCull(false)
            .withVertexBinding(0, DefaultVertexFormat.ENTITY)
            .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
            .build());

}
