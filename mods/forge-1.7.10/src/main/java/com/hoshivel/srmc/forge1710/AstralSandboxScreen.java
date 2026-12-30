package com.hoshivel.srmc.forge1710;

import com.hoshivel.srmc.core.AstralLocalization;
import com.hoshivel.srmc.core.AstralPixelCanvas;
import com.hoshivel.srmc.core.AstralSandboxApp;
import com.hoshivel.srmc.core.AstralWorldState;
import com.hoshivel.srmc.core.SrConstants;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiConfirmOpenLink;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiYesNoCallback;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.Sys;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;

/**
 * Custom-drawn 2.5D OpenGL GuiScreen hosting the 480x270 AstralPixelCanvas framebuffer
 * using DynamicTexture.getTextureData() (direct ARGB) and native font overlay.
 */
@SideOnly(Side.CLIENT)
public class AstralSandboxScreen extends GuiScreen implements GuiYesNoCallback {
    private static final int CONFIRM_LINK_ID = 31102009;

    private final boolean boundToTable;
    private final int tableX;
    private final int tableY;
    private final int tableZ;
    public final AstralSandboxApp app;

    private DynamicTexture dynamicTexture;
    private ResourceLocation canvasTexId;
    private String pendingConfirmUrl;
    private long lastFrameNs = System.nanoTime();
    private long lastSyncMs = 0L;

    private int viewX = 0;
    private int viewY = 0;
    private int viewW = SrConstants.CANVAS_WIDTH;
    private int viewH = SrConstants.CANVAS_HEIGHT;

    public AstralSandboxScreen(boolean boundToTable, int tableX, int tableY, int tableZ, AstralWorldState initialState) {
        this.boundToTable = boundToTable;
        this.tableX = tableX;
        this.tableY = tableY;
        this.tableZ = tableZ;
        Minecraft mc = Minecraft.getMinecraft();
        String langCode = (mc.getLanguageManager() != null && mc.getLanguageManager().getCurrentLanguage() != null)
                ? mc.getLanguageManager().getCurrentLanguage().getLanguageCode()
                : "zh_tw";
        this.app = new AstralSandboxApp(initialState, AstralLocalization.Locale.fromMcCode(langCode));
    }

    @Override
    public void initGui() {
        super.initGui();
        if (this.dynamicTexture == null && this.mc != null) {
            this.dynamicTexture = new DynamicTexture(SrConstants.CANVAS_WIDTH, SrConstants.CANVAS_HEIGHT);
            this.canvasTexId = this.mc.getTextureManager().getDynamicTextureLocation("sr_mc_astral_canvas", this.dynamicTexture);
        }
        computeViewport();
    }

    private void computeViewport() {
        int margin = 6;
        int availW = Math.max(160, this.width - margin * 2);
        int availH = Math.max(90, this.height - margin * 2);
        double aspect = SrConstants.CANVAS_WIDTH / (double) SrConstants.CANVAS_HEIGHT;
        int dw = availW;
        int dh = (int) Math.round(dw / aspect);
        if (dh > availH) {
            dh = availH;
            dw = (int) Math.round(dh * aspect);
        }
        this.viewW = Math.max(1, dw);
        this.viewH = Math.max(1, dh);
        this.viewX = (this.width - this.viewW) / 2;
        this.viewY = (this.height - this.viewH) / 2;
    }

    private int toCanvasX(int mouseX) {
        return (int) Math.round(((mouseX - viewX) / (double) viewW) * SrConstants.CANVAS_WIDTH);
    }

    private int toCanvasY(int mouseY) {
        return (int) Math.round(((mouseY - viewY) / (double) viewH) * SrConstants.CANVAS_HEIGHT);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        computeViewport();
        app.onMouseMove(toCanvasX(mouseX), toCanvasY(mouseY));

        long nowNs = System.nanoTime();
        float dt = Math.min(0.1f, Math.max(0.0f, (nowNs - lastFrameNs) / 1_000_000_000.0f));
        lastFrameNs = nowNs;

        app.tick(dt);
        if (app.consumeCloseRequest()) {
            this.mc.displayGuiScreen(null);
            return;
        }
        String pendingUrl = app.consumePendingUrl();
        if (pendingUrl != null && SrConstants.isAllowedUrl(pendingUrl) && this.mc != null) {
            this.pendingConfirmUrl = pendingUrl;
            this.mc.displayGuiScreen(new GuiConfirmOpenLink(this, pendingUrl, CONFIRM_LINK_ID, true));
            return;
        }

        if (boundToTable && app.hasSyncDirty()) {
            long nowMs = System.currentTimeMillis();
            if (nowMs - lastSyncMs >= 250L) {
                app.clearSyncDirty();
                flushTableState();
                lastSyncMs = nowMs;
            }
        }

        AstralPixelCanvas canvas = app.renderFrame();
        if (this.dynamicTexture != null && this.canvasTexId != null) {
            // DynamicTexture on MC 1.7.10 uses 0xAARRGGBB (ARGB) directly
            int[] data = this.dynamicTexture.getTextureData();
            System.arraycopy(canvas.pixels, 0, data, 0, Math.min(data.length, canvas.pixels.length));
            this.dynamicTexture.updateDynamicTexture();
        }

        drawRect(0, 0, this.width, this.height, 0xF2060914);

        if (this.canvasTexId != null && this.mc != null) {
            GL11.glColor4f(1.0f, 1.0f, 1.0f, 1.0f);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            this.mc.getTextureManager().bindTexture(this.canvasTexId);
            Tessellator tess = Tessellator.instance;
            tess.startDrawingQuads();
            tess.addVertexWithUV(viewX, viewY + viewH, 0.0, 0.0, 1.0);
            tess.addVertexWithUV(viewX + viewW, viewY + viewH, 0.0, 1.0, 1.0);
            tess.addVertexWithUV(viewX + viewW, viewY, 0.0, 1.0, 0.0);
            tess.addVertexWithUV(viewX, viewY, 0.0, 0.0, 0.0);
            tess.draw();
        }

        float uiScale = viewW / (float) SrConstants.CANVAS_WIDTH;
        for (AstralPixelCanvas.TextCommand tc : canvas.getTextCommands()) {
            float textScale = Math.max(0.72f, tc.scale * uiScale * 0.80f);
            float tx = Math.round(viewX + tc.x * uiScale);
            float ty = Math.round(viewY + tc.y * uiScale) - 1;
            int tw = this.fontRendererObj.getStringWidth(tc.text);
            GL11.glPushMatrix();
            GL11.glTranslatef(tx, ty, 0.0f);
            GL11.glScalef(textScale, textScale, 1.0f);
            int drawX = 0;
            if (tc.align == 1) {
                drawX = -tw / 2;
            } else if (tc.align == 2) {
                drawX = -tw;
            }
            this.fontRendererObj.drawString(tc.text, drawX, 0, tc.argb, tc.shadow);
            GL11.glPopMatrix();
        }

        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) {
        app.onMouseClick(toCanvasX(mouseX), toCanvasY(mouseY), mouseButton);
        if (app.consumeCloseRequest() && this.mc != null) {
            this.mc.displayGuiScreen(null);
            return;
        }
        super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int clickedMouseButton, long timeSinceLastClick) {
        app.onMouseMove(toCanvasX(mouseX), toCanvasY(mouseY));
        super.mouseClickMove(mouseX, mouseY, clickedMouseButton, timeSinceLastClick);
    }

    @Override
    protected void mouseMovedOrUp(int mouseX, int mouseY, int state) {
        if (state >= 0) {
            app.onMouseRelease();
            if (boundToTable && app.consumeSyncDirty()) {
                flushTableState();
                lastSyncMs = System.currentTimeMillis();
            }
        }
        super.mouseMovedOrUp(mouseX, mouseY, state);
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) {
        if (keyCode == Keyboard.KEY_ESCAPE) {
            this.mc.displayGuiScreen(null);
            return;
        }
        if (keyCode >= Keyboard.KEY_1 && keyCode <= Keyboard.KEY_6) {
            app.onKeyPress(keyCode - Keyboard.KEY_1 + 1, false, false);
            return;
        }
        if (keyCode == Keyboard.KEY_SPACE) {
            app.onKeyPress(0, true, false);
            return;
        }
        if (keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER) {
            app.onKeyPress(0, false, true);
            return;
        }
        super.keyTyped(typedChar, keyCode);
    }

    @Override
    public void confirmClicked(boolean result, int id) {
        if (id == CONFIRM_LINK_ID) {
            if (result && this.pendingConfirmUrl != null && SrConstants.isAllowedUrl(this.pendingConfirmUrl)) {
                Sys.openURL(this.pendingConfirmUrl);
            }
            this.pendingConfirmUrl = null;
            if (this.mc != null) {
                this.mc.displayGuiScreen(this);
            }
        }
    }

    private void flushTableState() {
        if (!boundToTable || this.mc == null || this.mc.getNetHandler() == null) {
            return;
        }
        String encoded = app.world.encode();
        if (AstralWorldState.isValidEncoded(encoded)) {
            SrMcMod.NETWORK.sendToServer(new SyncTableStateMessage(tableX, tableY, tableZ, encoded));
        }
    }

    @Override
    public void onGuiClosed() {
        if (boundToTable && app.consumeSyncDirty()) {
            flushTableState();
        }
        releaseDynamicTexture();
        super.onGuiClosed();
    }

    private void releaseDynamicTexture() {
        if (this.dynamicTexture != null) {
            if (this.canvasTexId != null && this.mc != null) {
                this.mc.getTextureManager().deleteTexture(this.canvasTexId);
                this.canvasTexId = null;
            }
            this.dynamicTexture.deleteGlTexture();
            this.dynamicTexture = null;
        }
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
