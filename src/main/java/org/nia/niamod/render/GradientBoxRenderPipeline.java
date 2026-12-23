package org.nia.niamod.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.*;

import lombok.Getter;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.StagedVertexBuffer;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.pipeline.variant.DebugPrimitiveRenderPipelineVariant;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelTerrainRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelTranslucentRenderContext;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.nia.niamod.eventbus.NiaEventBus;
import org.nia.niamod.eventbus.Subscribe;
import org.nia.niamod.models.events.GameRendererCloseEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class GradientBoxRenderPipeline {
    @Getter
    private static GradientBoxRenderPipeline instance;

    private static final int FACE_ALPHA_BOTTOM = 70;
    private static final int FACE_ALPHA_TOP = 0;
    private static final int LINE_ALPHA_BOTTOM = 250;
    private static final int LINE_ALPHA_TOP = 0;


    private static final StagedVertexBuffer STAGED_BUFFER =
            new StagedVertexBuffer(() -> "Gradient Boxes", RenderType.SMALL_BUFFER_SIZE);

    private static final Vector4f COLOR_MODULATOR = new Vector4f(1, 1, 1, 1);
    private static final Vector3f MODEL_OFFSET = new Vector3f();
    private static final Matrix4f TEXTURE_MATRIX = new Matrix4f();

    private static final RenderPipeline FACE_PIPELINE =
            RenderPipelines.debugPrimitive(
                    new RenderPipelines.DebugPrimitiveParameters(
                            DebugPrimitiveRenderPipelineVariant.QUADS,
                            null
                    )
            );

    private static final String NAMESPACE = "niamod";
    private static final RenderPipeline EDGE_PIPELINE = RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath(NAMESPACE, "pipeline/gradient_box_edges"))
            .withBindGroupLayout(BindGroupLayouts.PROJECTION)
            .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
            .withVertexShader(Identifier.fromNamespaceAndPath(NAMESPACE, "core/rendertype_lines_no_fog"))
            .withFragmentShader(Identifier.fromNamespaceAndPath(NAMESPACE, "core/rendertype_lines_no_fog"))
            .withCull(false)
            .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH)
            .withPrimitiveTopology(PrimitiveTopology.LINES)
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withDepthStencilState(
                    new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false)
            )
            .build();

    private static List<Box> BOXES = Collections.synchronizedList(new ArrayList<>());

    private StagedVertexBuffer.Draw faceDraw;
    private StagedVertexBuffer.Draw edgeDraw;

    private record Box(AABB bounds, int color) {}

    public void init() {
        instance = this;
        NiaEventBus.subscribe(this);
        LevelRenderEvents.BEFORE_RENDER_PASS.register(this::prepare);
        LevelRenderEvents.AFTER_TRANSLUCENT_TERRAIN.register(this::draw);
        LevelRenderEvents.AFTER_RENDER_PASS.register(context -> STAGED_BUFFER.endFrame());
    }

    public static synchronized void addBox(AABB bounds, int color) {
        BOXES.add(new Box(bounds, color));
    }

    private void prepare(LevelTerrainRenderContext context) {
        List<Box> boxes;
        synchronized (GradientBoxRenderPipeline.class) {
            boxes = BOXES;
            BOXES = new ArrayList<>();
        }

        if (boxes.isEmpty()) {
            faceDraw = null;
            edgeDraw = null;
            return;
        }

        Matrix4f matrix = new Matrix4f();
        Vec3 camera = context.levelState().cameraRenderState.pos;

        matrix.translate((float) -camera.x, (float) -camera.y, (float) -camera.z);

        faceDraw = STAGED_BUFFER.appendDraw(
                DefaultVertexFormat.POSITION_COLOR,
                PrimitiveTopology.QUADS,
                RenderSystem.getProjectionType().vertexSorting()
        );

        VertexConsumer facesBuilder = STAGED_BUFFER.getVertexBuilder(faceDraw);

        boxes.forEach(box -> renderFaces(facesBuilder, matrix, box));

        edgeDraw = STAGED_BUFFER.appendDraw(
                DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH,
                PrimitiveTopology.LINES
        );

        VertexConsumer edgesBuilder = STAGED_BUFFER.getVertexBuilder(edgeDraw);

        boxes.forEach(box -> renderEdges(edgesBuilder, matrix, box));

        STAGED_BUFFER.upload();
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

    private static void renderEdges(VertexConsumer vertexConsumer, Matrix4f matrix, Box box) {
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

        line(vertexConsumer, matrix, red, green, blue, x1, y1, z1, LINE_ALPHA_BOTTOM, x1, y2, z1, LINE_ALPHA_TOP);
        line(vertexConsumer, matrix, red, green, blue, x2, y1, z1, LINE_ALPHA_BOTTOM, x2, y2, z1, LINE_ALPHA_TOP);
        line(vertexConsumer, matrix, red, green, blue, x1, y1, z2, LINE_ALPHA_BOTTOM, x1, y2, z2, LINE_ALPHA_TOP);
        line(vertexConsumer, matrix, red, green, blue, x2, y1, z2, LINE_ALPHA_BOTTOM, x2, y2, z2, LINE_ALPHA_TOP);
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
            int red, int green, int blue,
            float x1, float y1, float z1, int a1,
            float x2, float y2, float z2, int a2) {
        float dx = x2 - x1;
        float dy = y2 - y1;
        float dz = z2 - z1;

        float length = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);

        if (length <= 0.0f) {
            return;
        }

        float nx = dx / length;
        float ny = dy / length;
        float nz = dz / length;

        vertexConsumer.addVertex(matrix, x1, y1, z1)
                .setColor(red, green, blue, a1)
                .setNormal(nx, ny, nz)
                .setLineWidth(1.0f);
        vertexConsumer.addVertex(matrix, x2, y2, z2)
                .setColor(red, green, blue, a2)
                .setNormal(nx, ny, nz)
                .setLineWidth(1.0f);
    }

    private void draw(LevelTranslucentRenderContext context) {
        // This event fires once per OIT stage when improved transparency is enabled.
        // Our custom pipeline does not support OIT, so only draw when it is disabled.
        if (context.oitStage() != null) {
            return;
        }

        if (faceDraw == null || edgeDraw == null) {
            return;
        }

        RenderPass renderPass = context.renderPass();
        GpuBufferSlice dynamicTransforms = RenderSystem.getDynamicUniforms()
                .writeTransform(RenderSystem.getModelViewMatrixCopy(), COLOR_MODULATOR, MODEL_OFFSET, TEXTURE_MATRIX);

        draw(
                renderPass,
                FACE_PIPELINE,
                faceDraw,
                PrimitiveTopology.QUADS,
                dynamicTransforms
        );

        draw(
                renderPass,
                EDGE_PIPELINE,
                edgeDraw,
                PrimitiveTopology.LINES,
                dynamicTransforms
        );
    }


    private static void draw(
            RenderPass renderPass,
            RenderPipeline pipeline,
            StagedVertexBuffer.Draw draw,
            PrimitiveTopology topology,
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

        // QUADS with sorting have their own index buffer.
        // LINES use Minecraft's sequential index buffer.
        var indexBuffer = info.indexBuffer() != null
                ? info.indexBuffer()
                : RenderSystem.getSequentialBuffer(topology).getBuffer(info.indexCount());
        renderPass.setIndexBuffer(indexBuffer, info.indexType());

        renderPass.drawIndexed(info.indexCount(), 1, info.firstIndex(), info.baseVertex(), 0);
        renderPass.popDebugGroup();
    }

    @Subscribe
    public void close(GameRendererCloseEvent event) {
        STAGED_BUFFER.close();
    }
}