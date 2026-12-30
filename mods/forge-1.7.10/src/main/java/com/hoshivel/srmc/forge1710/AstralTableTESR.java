package com.hoshivel.srmc.forge1710;

import com.hoshivel.srmc.core.AstralWorldState;
import com.hoshivel.srmc.core.DioramaScene;
import com.hoshivel.srmc.core.SrConstants;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

import java.util.List;

/**
 * Renders the live rotating 3D miniature holographic island floating above each Astral Sandbox Table.
 */
@SideOnly(Side.CLIENT)
public class AstralTableTESR extends TileEntitySpecialRenderer {
    private static final ResourceLocation DIORAMA_WHITE = new ResourceLocation(SrConstants.MOD_ID, "textures/misc/diorama_white.png");

    @Override
    public void renderTileEntityAt(TileEntity tile, double x, double y, double z, float partialTicks) {
        if (!(tile instanceof AstralTableTileEntity)) {
            return;
        }
        AstralWorldState state = ((AstralTableTileEntity) tile).getWorldState();
        float timeSeconds = (System.nanoTime() % 1_000_000_000_000L) / 1_000_000_000.0f;
        List<DioramaScene.Box> boxes = DioramaScene.build(state, timeSeconds);

        float prevLightX = OpenGlHelper.lastBrightnessX;
        float prevLightY = OpenGlHelper.lastBrightnessY;

        GL11.glPushMatrix();
        GL11.glTranslated(x + 0.5, y + 1.12, z + 0.5);
        GL11.glRotatef(timeSeconds * 18.0f, 0.0f, 1.0f, 0.0f);
        GL11.glEnable(GL11.GL_BLEND);
        OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);
        this.bindTexture(DIORAMA_WHITE);

        Tessellator tess = Tessellator.instance;

        tess.startDrawingQuads();
        for (int i = 0; i < boxes.size(); i++) {
            DioramaScene.Box b = boxes.get(i);
            if (!b.emissive) {
                drawBox(tess, b.x, b.y, b.z, b.x + b.w, b.y + b.h, b.z + b.d, b.argb);
            }
        }
        tess.draw();

        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240.0f, 240.0f);
        tess.startDrawingQuads();
        for (int i = 0; i < boxes.size(); i++) {
            DioramaScene.Box b = boxes.get(i);
            if (b.emissive) {
                drawBox(tess, b.x, b.y, b.z, b.x + b.w, b.y + b.h, b.z + b.d, b.argb);
            }
        }
        tess.draw();

        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, prevLightX, prevLightY);
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glPopMatrix();
    }

    private static void drawBox(Tessellator tess, float x0, float y0, float z0,
                                float x1, float y1, float z1, int argb) {
        int a = (argb >>> 24) & 0xFF;
        int r = (argb >>> 16) & 0xFF;
        int g = (argb >>> 8) & 0xFF;
        int b = argb & 0xFF;

        quad(tess, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, r, g, b, a, 1.0f);
        quad(tess, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, r, g, b, a, 0.55f);
        quad(tess, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0, r, g, b, a, 0.78f);
        quad(tess, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1, r, g, b, a, 0.85f);
        quad(tess, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1, r, g, b, a, 0.70f);
        quad(tess, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0, r, g, b, a, 0.82f);
    }

    private static void quad(Tessellator tess,
                             float x0, float y0, float z0,
                             float x1, float y1, float z1,
                             float x2, float y2, float z2,
                             float x3, float y3, float z3,
                             int r, int g, int b, int a, float shade) {
        int sr = Math.min(255, Math.round(r * shade));
        int sg = Math.min(255, Math.round(g * shade));
        int sb = Math.min(255, Math.round(b * shade));
        tess.setColorRGBA(sr, sg, sb, a);
        tess.addVertexWithUV(x0, y0, z0, 0.0, 0.0);
        tess.addVertexWithUV(x1, y1, z1, 0.0, 1.0);
        tess.addVertexWithUV(x2, y2, z2, 1.0, 1.0);
        tess.addVertexWithUV(x3, y3, z3, 1.0, 0.0);
    }
}
