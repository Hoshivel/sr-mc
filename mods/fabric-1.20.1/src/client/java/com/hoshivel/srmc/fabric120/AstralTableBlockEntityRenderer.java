package com.hoshivel.srmc.fabric120;

import com.hoshivel.srmc.core.DioramaScene;
import com.hoshivel.srmc.core.SrConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.util.List;

/**
 * Renders the live rotating 3D miniature holographic island floating above each Astral Sandbox Table.
 */
public class AstralTableBlockEntityRenderer implements BlockEntityRenderer<AstralTableBlockEntity> {
    private static final ResourceLocation DIORAMA_WHITE = new ResourceLocation(SrConstants.MOD_ID, "textures/misc/diorama_white.png");
    private static final int FULL_BRIGHT_LIGHT = 0x00F000F0;

    public AstralTableBlockEntityRenderer(BlockEntityRendererProvider.Context ctx) {
    }

    @Override
    public void render(AstralTableBlockEntity be, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        float timeSeconds = (System.nanoTime() % 1_000_000_000_000L) / 1_000_000_000.0f;
        List<DioramaScene.Box> boxes = DioramaScene.build(be.getWorldState(), timeSeconds);

        poseStack.pushPose();
        poseStack.translate(0.5f, 1.12f, 0.5f);
        poseStack.mulPose(Axis.YP.rotationDegrees(timeSeconds * 18.0f));

        PoseStack.Pose pose = poseStack.last();
        Matrix4f mat = pose.pose();
        Matrix3f normalMat = pose.normal();
        VertexConsumer vc = bufferSource.getBuffer(RenderType.entityTranslucent(DIORAMA_WHITE));

        for (DioramaScene.Box b : boxes) {
            int light = b.emissive ? FULL_BRIGHT_LIGHT : packedLight;
            drawBox(vc, mat, normalMat, b.x, b.y, b.z, b.x + b.w, b.y + b.h, b.z + b.d, b.argb, light);
        }
        poseStack.popPose();
    }

    private static void drawBox(VertexConsumer vc, Matrix4f mat, Matrix3f normalMat,
                                float x0, float y0, float z0, float x1, float y1, float z1,
                                int argb, int light) {
        int a = (argb >>> 24) & 0xFF;
        int r = (argb >>> 16) & 0xFF;
        int g = (argb >>> 8) & 0xFF;
        int b = argb & 0xFF;

        // Top (+Y)
        quad(vc, mat, normalMat, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, r, g, b, a, light, 0, 1, 0, 1.0f);
        // Bottom (-Y)
        quad(vc, mat, normalMat, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, r, g, b, a, light, 0, -1, 0, 0.55f);
        // North (-Z)
        quad(vc, mat, normalMat, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0, r, g, b, a, light, 0, 0, -1, 0.78f);
        // South (+Z)
        quad(vc, mat, normalMat, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1, r, g, b, a, light, 0, 0, 1, 0.85f);
        // West (-X)
        quad(vc, mat, normalMat, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1, r, g, b, a, light, -1, 0, 0, 0.70f);
        // East (+X)
        quad(vc, mat, normalMat, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0, r, g, b, a, light, 1, 0, 0, 0.82f);
    }

    private static void quad(VertexConsumer vc, Matrix4f mat, Matrix3f normalMat,
                             float x0, float y0, float z0,
                             float x1, float y1, float z1,
                             float x2, float y2, float z2,
                             float x3, float y3, float z3,
                             int r, int g, int b, int a, int light,
                             float nx, float ny, float nz, float shade) {
        int sr = Math.min(255, Math.round(r * shade));
        int sg = Math.min(255, Math.round(g * shade));
        int sb = Math.min(255, Math.round(b * shade));
        vc.vertex(mat, x0, y0, z0).color(sr, sg, sb, a).uv(0f, 0f).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(normalMat, nx, ny, nz).endVertex();
        vc.vertex(mat, x1, y1, z1).color(sr, sg, sb, a).uv(0f, 1f).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(normalMat, nx, ny, nz).endVertex();
        vc.vertex(mat, x2, y2, z2).color(sr, sg, sb, a).uv(1f, 1f).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(normalMat, nx, ny, nz).endVertex();
        vc.vertex(mat, x3, y3, z3).color(sr, sg, sb, a).uv(1f, 0f).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(normalMat, nx, ny, nz).endVertex();
    }
}
