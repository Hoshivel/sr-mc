package com.hoshivel.srmc.forge116;

import com.hoshivel.srmc.core.AstralWorldState;
import com.hoshivel.srmc.core.DioramaScene;
import com.hoshivel.srmc.core.SrConstants;
import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.tileentity.TileEntityRenderer;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.vector.Matrix3f;
import net.minecraft.util.math.vector.Matrix4f;
import net.minecraft.util.math.vector.Vector3f;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.List;

/**
 * Renders the live rotating 3D miniature holographic island floating above each Astral Sandbox Table.
 */
@OnlyIn(Dist.CLIENT)
public class AstralTableTileEntityRenderer extends TileEntityRenderer<AstralTableTileEntity> {
    private static final ResourceLocation DIORAMA_WHITE = new ResourceLocation(SrConstants.MOD_ID, "textures/misc/diorama_white.png");
    private static final int FULL_BRIGHT_LIGHT = 0x00F000F0;

    public AstralTableTileEntityRenderer(TileEntityRendererDispatcher dispatcher) {
        super(dispatcher);
    }

    @Override
    public void render(AstralTableTileEntity te, float partialTick, MatrixStack poseStack,
                       IRenderTypeBuffer bufferSource, int combinedLight, int combinedOverlay) {
        AstralWorldState state = te.getWorldState();
        float timeSeconds = (System.nanoTime() % 1_000_000_000_000L) / 1_000_000_000.0f;
        List<DioramaScene.Box> boxes = DioramaScene.build(state, timeSeconds);

        poseStack.pushPose();
        poseStack.translate(0.5, 1.12, 0.5);
        poseStack.mulPose(Vector3f.YP.rotationDegrees(timeSeconds * 18.0f));

        IVertexBuilder vc = bufferSource.getBuffer(RenderType.entityTranslucent(DIORAMA_WHITE));
        MatrixStack.Entry last = poseStack.last();
        Matrix4f poseMat = last.pose();
        Matrix3f normalMat = last.normal();

        for (DioramaScene.Box b : boxes) {
            int light = b.emissive ? FULL_BRIGHT_LIGHT : combinedLight;
            drawBox(vc, poseMat, normalMat, b.x, b.y, b.z, b.x + b.w, b.y + b.h, b.z + b.d, b.argb, light);
        }

        poseStack.popPose();
    }

    private static void drawBox(IVertexBuilder vc, Matrix4f poseMat, Matrix3f normalMat,
                                float x0, float y0, float z0, float x1, float y1, float z1,
                                int argb, int light) {
        int a = (argb >>> 24) & 0xFF;
        int r = (argb >>> 16) & 0xFF;
        int g = (argb >>> 8) & 0xFF;
        int b = argb & 0xFF;

        quad(vc, poseMat, normalMat, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, r, g, b, a, light, 0, 1, 0, 1.0f);
        quad(vc, poseMat, normalMat, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, r, g, b, a, light, 0, -1, 0, 0.55f);
        quad(vc, poseMat, normalMat, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0, r, g, b, a, light, 0, 0, -1, 0.78f);
        quad(vc, poseMat, normalMat, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1, r, g, b, a, light, 0, 0, 1, 0.85f);
        quad(vc, poseMat, normalMat, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1, r, g, b, a, light, -1, 0, 0, 0.70f);
        quad(vc, poseMat, normalMat, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0, r, g, b, a, light, 1, 0, 0, 0.82f);
    }

    private static void quad(IVertexBuilder vc, Matrix4f poseMat, Matrix3f normalMat,
                             float x0, float y0, float z0,
                             float x1, float y1, float z1,
                             float x2, float y2, float z2,
                             float x3, float y3, float z3,
                             int r, int g, int b, int a, int light,
                             float nx, float ny, float nz, float shade) {
        int sr = Math.min(255, Math.round(r * shade));
        int sg = Math.min(255, Math.round(g * shade));
        int sb = Math.min(255, Math.round(b * shade));
        vc.vertex(poseMat, x0, y0, z0).color(sr, sg, sb, a).uv(0f, 0f).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(normalMat, nx, ny, nz).endVertex();
        vc.vertex(poseMat, x1, y1, z1).color(sr, sg, sb, a).uv(0f, 1f).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(normalMat, nx, ny, nz).endVertex();
        vc.vertex(poseMat, x2, y2, z2).color(sr, sg, sb, a).uv(1f, 1f).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(normalMat, nx, ny, nz).endVertex();
        vc.vertex(poseMat, x3, y3, z3).color(sr, sg, sb, a).uv(1f, 0f).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(normalMat, nx, ny, nz).endVertex();
    }
}
