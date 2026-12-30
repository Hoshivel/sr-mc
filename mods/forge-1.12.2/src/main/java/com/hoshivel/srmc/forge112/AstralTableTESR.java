package com.hoshivel.srmc.forge112;

import com.hoshivel.srmc.core.AstralWorldState;
import com.hoshivel.srmc.core.DioramaScene;
import com.hoshivel.srmc.core.SrConstants;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

import java.util.List;

/**
 * Renders the live rotating 3D miniature holographic island floating above each Astral Sandbox Table.
 */
@SideOnly(Side.CLIENT)
public class AstralTableTESR extends TileEntitySpecialRenderer<AstralTableTileEntity> {
    private static final ResourceLocation DIORAMA_WHITE = new ResourceLocation(SrConstants.MOD_ID, "textures/misc/diorama_white.png");

    @Override
    public void render(AstralTableTileEntity te, double x, double y, double z,
                       float partialTicks, int destroyStage, float alpha) {
        if (te == null) {
            return;
        }
        AstralWorldState state = te.getWorldState();
        float timeSeconds = (System.nanoTime() % 1_000_000_000_000L) / 1_000_000_000.0f;
        List<DioramaScene.Box> boxes = DioramaScene.build(state, timeSeconds);

        float prevLightX = OpenGlHelper.lastBrightnessX;
        float prevLightY = OpenGlHelper.lastBrightnessY;

        GlStateManager.pushMatrix();
        GlStateManager.translate(x + 0.5, y + 1.12, z + 0.5);
        GlStateManager.rotate(timeSeconds * 18.0f, 0.0f, 1.0f, 0.0f);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(
                GlStateManager.SourceFactor.SRC_ALPHA,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ONE,
                GlStateManager.DestFactor.ZERO
        );
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        this.bindTexture(DIORAMA_WHITE);

        Tessellator tess = Tessellator.getInstance();
        BufferBuilder buf = tess.getBuffer();

        // Render normal boxes first, then emissive boxes at fullbright lightmap
        buf.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
        for (DioramaScene.Box b : boxes) {
            if (!b.emissive) {
                drawBox(buf, b.x, b.y, b.z, b.x + b.w, b.y + b.h, b.z + b.d, b.argb);
            }
        }
        tess.draw();

        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240.0f, 240.0f);
        buf.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
        for (DioramaScene.Box b : boxes) {
            if (b.emissive) {
                drawBox(buf, b.x, b.y, b.z, b.x + b.w, b.y + b.h, b.z + b.d, b.argb);
            }
        }
        tess.draw();

        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, prevLightX, prevLightY);
        GlStateManager.enableCull();
        GlStateManager.enableLighting();
        GlStateManager.disableBlend();
        GlStateManager.popMatrix();
    }

    private static void drawBox(BufferBuilder buf, float x0, float y0, float z0,
                                float x1, float y1, float z1, int argb) {
        int a = (argb >>> 24) & 0xFF;
        int r = (argb >>> 16) & 0xFF;
        int g = (argb >>> 8) & 0xFF;
        int b = argb & 0xFF;

        quad(buf, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, r, g, b, a, 1.0f);
        quad(buf, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, r, g, b, a, 0.55f);
        quad(buf, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0, r, g, b, a, 0.78f);
        quad(buf, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1, r, g, b, a, 0.85f);
        quad(buf, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1, r, g, b, a, 0.70f);
        quad(buf, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0, r, g, b, a, 0.82f);
    }

    private static void quad(BufferBuilder buf,
                             float x0, float y0, float z0,
                             float x1, float y1, float z1,
                             float x2, float y2, float z2,
                             float x3, float y3, float z3,
                             int r, int g, int b, int a, float shade) {
        int sr = Math.min(255, Math.round(r * shade));
        int sg = Math.min(255, Math.round(g * shade));
        int sb = Math.min(255, Math.round(b * shade));
        buf.pos(x0, y0, z0).tex(0.0, 0.0).color(sr, sg, sb, a).endVertex();
        buf.pos(x1, y1, z1).tex(0.0, 1.0).color(sr, sg, sb, a).endVertex();
        buf.pos(x2, y2, z2).tex(1.0, 1.0).color(sr, sg, sb, a).endVertex();
        buf.pos(x3, y3, z3).tex(1.0, 0.0).color(sr, sg, sb, a).endVertex();
    }
}
