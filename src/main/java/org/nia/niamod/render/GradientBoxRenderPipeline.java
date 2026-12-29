package org.nia.niamod.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.*;
import com.mojang.renderpearl.api.textures.FilterMode;

import lombok.Getter;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPassLayouts;
import net.minecraft.client.renderer.StagedVertexBuffer;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.pipeline.variant.DebugPrimitiveRenderPipelineVariant;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelTerrainRenderContext;

import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.nia.niamod.config.NyahConfig;
import org.nia.niamod.eventbus.NiaEventBus;
import org.nia.niamod.eventbus.Subscribe;
import org.nia.niamod.models.events.GameRendererCloseEvent;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;

public final class GradientBoxRenderPipeline {
    @Getter
    private static GradientBoxRenderPipeline instance;

    private static final int FACE_ALPHA_BOTTOM = 70;
    private static final int FACE_ALPHA_TOP = 0;
    private static final int LINE_ALPHA_BOTTOM = 250;
    private static final int LINE_ALPHA_TOP = 0;
    
    private static final StagedVertexBuffer STAGED_BUFFER = new StagedVertexBuffer(() -> "3D Boxes", RenderType.SMALL_BUFFER_SIZE);

    private static final RenderPipeline FACE_PIPELINE = RenderPipelines.debugPrimitive(new RenderPipelines.DebugPrimitiveParameters(DebugPrimitiveRenderPipelineVariant.QUADS, null));

    private static final String NAMESPACE = "niamod";
    private static final RenderPipeline EDGE_PIPELINE = RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath(NAMESPACE, "pipeline/gradient_box_edges"))
            .withBindGroupLayout(BindGroupLayouts.PROJECTION)
            .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
            .withBindGroupLayout(BindGroupLayouts.FOG)
            .withVertexShader("core/rendertype_lines")
            .withFragmentShader(Identifier.fromNamespaceAndPath(NAMESPACE, "core/rendertype_lines_no_fog"))
            .withCull(false)
            .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH)
            .withPrimitiveTopology(PrimitiveTopology.LINES)
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withDepthStencilState(
                    new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false)
            )
            .build();

    private static final VertexFormat LIGHT = VertexFormat.builder(1)
            .addAttribute("MinCorner", GpuFormat.RGBA32_FLOAT)
            .addAttribute("MaxCorner", GpuFormat.RGBA32_FLOAT)
            .addAttribute("LightColorRadius", GpuFormat.RGBA32_FLOAT)
            .build();
    private static final Identifier BLOOM = Identifier.fromNamespaceAndPath(NAMESPACE, "core/bloom");
    private static final RenderPipeline BLOOM_PIPELINE = RenderPipeline.builder()
            .withLocation(Identifier.fromNamespaceAndPath(NAMESPACE, "pipeline/bloom"))
            .withBindGroupLayout(BindGroupLayouts.PROJECTION)
            .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
            .withVertexShader(BLOOM)
            .withFragmentShader(BLOOM)
            .withVertexBinding(0, LIGHT)
            .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
            .withCull(true)
            .withColorTargetState(new ColorTargetState(new BlendFunction(
                    BlendFactor.ONE, BlendFactor.ONE_MINUS_SRC_COLOR, BlendFactor.ZERO, BlendFactor.ONE)))
            .build();

    private static List<Box> BOXES = new ArrayList<>();

    private record Box(AABB bounds, int color) {}

    public void init() {
        instance = this;
        NiaEventBus.subscribe(this);
        LevelRenderEvents.AFTER_RENDER_PASS.register(this::render);
    }

    public static synchronized void addBox(AABB bounds, int color) {
        BOXES.add(new Box(bounds, color));
    }

    private void render(LevelTerrainRenderContext context) {
        List<Box> boxes;
        synchronized (GradientBoxRenderPipeline.class) {
            boxes = BOXES;
            BOXES = new ArrayList<>();
        }

        try {
            if (!boxes.isEmpty()) {
                renderBoxes(context, boxes);
            }
        } finally {
            STAGED_BUFFER.endFrame();
        }
    }

    private static void renderBoxes(LevelTerrainRenderContext context, List<Box> boxes) {
        Matrix4f matrix = new Matrix4f();
        Vec3 camera = context.levelState().cameraRenderState.pos;

        matrix.translate((float) -camera.x, (float) -camera.y, (float) -camera.z);

        var faceDraw = STAGED_BUFFER.appendDraw(
                DefaultVertexFormat.POSITION_COLOR,
                PrimitiveTopology.QUADS,
                RenderSystem.getProjectionType().vertexSorting()
        );

        VertexConsumer facesBuilder = STAGED_BUFFER.getVertexBuilder(faceDraw);

        boxes.forEach(box -> renderFaces(facesBuilder, matrix, box));

        var edgeDraw = STAGED_BUFFER.appendDraw(
                DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH,
                PrimitiveTopology.LINES
        );

        VertexConsumer edgesBuilder = STAGED_BUFFER.getVertexBuilder(edgeDraw);

        Vector4f depth = new Matrix4f(context.levelState().cameraRenderState.viewRotationMatrix)
                .mul(matrix)
                .getRow(2, new Vector4f())
                .negate();
        boxes.forEach(box -> renderEdges(edgesBuilder, matrix, depth, box));

        STAGED_BUFFER.upload();

        RenderTarget target = context.gameRenderer().mainRenderTarget();
        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        GpuBufferSlice transforms = RenderSystem.getDynamicUniforms().writeTransform(RenderSystem.getModelViewMatrixCopy());
        var config = NyahConfig.getData();
        float strength = config.getTerritoryBoxBloomStrength();
        if (strength > 0.0f) {
            bloomWalls(encoder, target, transforms, boxes, camera, strength, config.getTerritoryBoxBloomRadius());
        }

        try (RenderPass pass = encoder.createRenderPass(() -> "Territory boxes", RenderPassLayouts.COLOR_DEPTH,
                target.getColorTextureView(), target.getDepthTextureView())) {
            draw(pass, FACE_PIPELINE, faceDraw, transforms);
            draw(pass, EDGE_PIPELINE, edgeDraw, transforms);
        }
    }


    private static void renderFaces(VertexConsumer vertexConsumer, Matrix4f matrix, Box box) {
        AABB b = box.bounds();
        float x1 = (float) b.minX;
        float y1 = (float) b.minY;
        float z1 = (float) b.minZ;
        float x2 = (float) b.maxX;
        float y2 = (float) b.maxY;
        float z2 = (float) b.maxZ;

        int red = box.color() >> 16 & 0xFF;
        int green = box.color() >> 8 & 0xFF;
        int blue = box.color() & 0xFF;

        quad(vertexConsumer, matrix, red, green, blue, x1, y2, z1, x2, y2, z1, x2, y1, z1, x1, y1, z1);
        quad(vertexConsumer, matrix, red, green, blue, x2, y2, z2, x1, y2, z2, x1, y1, z2, x2, y1, z2);
        quad(vertexConsumer, matrix, red, green, blue, x1, y2, z2, x1, y2, z1, x1, y1, z1, x1, y1, z2);
        quad(vertexConsumer, matrix, red, green, blue, x2, y2, z1, x2, y2, z2, x2, y1, z2, x2, y1, z1);
    }

    private static void renderEdges(VertexConsumer vertexConsumer, Matrix4f matrix, Vector4f depth, Box box) {
        AABB b = box.bounds();
        float x1 = (float) b.minX;
        float y1 = (float) b.minY;
        float z1 = (float) b.minZ;
        float x2 = (float) b.maxX;
        float y2 = (float) b.maxY;
        float z2 = (float) b.maxZ;

        int red = box.color() >> 16 & 0xFF;
        int green = box.color() >> 8 & 0xFF;
        int blue = box.color() & 0xFF;

        line(vertexConsumer, matrix, depth, red, green, blue, x1, z1, y1, y2);
        line(vertexConsumer, matrix, depth, red, green, blue, x2, z1, y1, y2);
        line(vertexConsumer, matrix, depth, red, green, blue, x1, z2, y1, y2);
        line(vertexConsumer, matrix, depth, red, green, blue, x2, z2, y1, y2);
    }

    private static void quad(
            VertexConsumer vertexConsumer,
            Matrix4f matrix,
            int red, int green, int blue,
            float tx, float ty, float tz,
            float bx1, float by1, float bz1,
            float bx2, float by2, float bz2,
            float bx3, float by3, float bz3) {
        vertexConsumer.addVertex(matrix, tx, ty, tz).setColor(red, green, blue, FACE_ALPHA_TOP);
        vertexConsumer.addVertex(matrix, bx1, by1, bz1).setColor(red, green, blue, FACE_ALPHA_TOP);
        vertexConsumer.addVertex(matrix, bx2, by2, bz2).setColor(red, green, blue, FACE_ALPHA_BOTTOM);
        vertexConsumer.addVertex(matrix, bx3, by3, bz3).setColor(red, green, blue, FACE_ALPHA_BOTTOM);
    }

    private static void line(
            VertexConsumer vertexConsumer,
            Matrix4f matrix,
            Vector4f depth,
            int red, int green, int blue,
            float x, float z, float y1, float y2) {
        float near = Camera.PROJECTION_Z_NEAR;
        float d1 = depth.dot(x, y1, z, 1.0f);
        float d2 = depth.dot(x, y2, z, 1.0f);
        if (d1 <= near && d2 <= near) {
            return;
        }

        float start = d1 < near ? (near - d1) / (d2 - d1) : 0.0f;
        float end = d2 < near ? (near - d1) / (d2 - d1) : 1.0f;
        float bottom = Mth.lerp(start, y1, y2);
        float top = Mth.lerp(end, y1, y2);
        int a1 = Mth.lerpInt(start, LINE_ALPHA_BOTTOM, LINE_ALPHA_TOP);
        int a2 = Mth.lerpInt(end, LINE_ALPHA_BOTTOM, LINE_ALPHA_TOP);

        vertexConsumer.addVertex(matrix, x, bottom, z)
                .setColor(red, green, blue, a1)
                .setNormal(0, 1, 0)
                .setLineWidth(2.0f);
        vertexConsumer.addVertex(matrix, x, top, z)
                .setColor(red, green, blue, a2)
                .setNormal(0, 1, 0)
                .setLineWidth(2.0f);
    }

    private static void bloomWalls(CommandEncoder encoder, RenderTarget target, GpuBufferSlice transforms,
                                   List<Box> boxes, Vec3 camera, float strength, float radius) {
        GpuBufferSlice instances;
        int bytes = LIGHT.getVertexSize() * boxes.size();

        try (var mapped = encoder.transientMemory().allocateGpuMapped(bytes, Float.BYTES, GpuBuffer.USAGE_VERTEX)) {
            instances = mapped.slice();
            ByteBuffer data = mapped.data();
            for (Box box : boxes) {
                AABB b = box.bounds();

                data.putFloat((float) (b.minX - camera.x)).putFloat((float) (b.minY - camera.y)).putFloat((float) (b.minZ - camera.z)).putFloat(FACE_ALPHA_BOTTOM / 255.0f);
                data.putFloat((float) (b.maxX - camera.x)).putFloat((float) (b.maxY - camera.y)).putFloat((float) (b.maxZ - camera.z)).putFloat(FACE_ALPHA_TOP / 255.0f);

                data.putFloat((box.color() >> 16 & 255) * strength / 255.0f)
                        .putFloat((box.color() >> 8 & 255) * strength / 255.0f)
                        .putFloat((box.color() & 255) * strength / 255.0f)
                        .putFloat(radius);
            }
        }

        try (RenderPass pass = encoder.createRenderPass(() -> "Wall Bloom", RenderPassLayouts.COLOR_ONLY, target.getColorTextureView())) {
            pass.setPipeline(RenderSystem.getCompiledPipeline(BLOOM_PIPELINE, pass.activeSubpass()));
            RenderSystem.bindDefaultUniforms(pass);
            pass.setUniform("DynamicTransforms", transforms);
            pass.setUniform("Sampler0", target.getDepthTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
            pass.setVertexBuffer(0, instances);
            pass.draw(36, boxes.size(), 0, 0);
        }
    }


    private static void draw(
            RenderPass renderPass,
            RenderPipeline pipeline,
            StagedVertexBuffer.Draw draw,
            GpuBufferSlice dynamicTransforms) {
        StagedVertexBuffer.ExecuteInfo info = STAGED_BUFFER.getExecuteInfo(draw);

        if (info == null) {
            return;
        }

        renderPass.pushDebugGroup(() -> "Gradient Box");
        renderPass.setPipeline(RenderSystem.getCompiledPipeline(pipeline, renderPass.activeSubpass()));

        RenderSystem.bindDefaultUniforms(renderPass);
        renderPass.setUniform("DynamicTransforms", dynamicTransforms);

        renderPass.setVertexBuffer(0, info.vertexBuffer().slice());

        var indexBuffer = info.indexBuffer();
        renderPass.setIndexBuffer(indexBuffer, info.indexType());

        renderPass.drawIndexed(info.indexCount(), 1, info.firstIndex(), info.baseVertex(), 0);
        renderPass.popDebugGroup();
    }

    @Subscribe
    public void close(GameRendererCloseEvent event) {
        STAGED_BUFFER.close();
    }
}
