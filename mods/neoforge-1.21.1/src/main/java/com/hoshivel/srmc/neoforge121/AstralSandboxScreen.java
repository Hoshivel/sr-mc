package com.hoshivel.srmc.neoforge121;

import com.hoshivel.srmc.core.AstralLocalization;
import com.hoshivel.srmc.core.AstralPixelCanvas;
import com.hoshivel.srmc.core.AstralSandboxApp;
import com.hoshivel.srmc.core.AstralWorldState;
import com.hoshivel.srmc.core.SrConstants;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.network.PacketDistributor;

import java.net.URI;

/**
 * Custom-drawn 2.5D OpenGL Screen hosting the 480x270 AstralPixelCanvas framebuffer
 * with crisp native CJK/Latin typography overlay and optional live table synchronization.
 */
@OnlyIn(Dist.CLIENT)
public class AstralSandboxScreen extends Screen {
    private static final ResourceLocation CANVAS_TEX_ID = ResourceLocation.fromNamespaceAndPath(SrConstants.MOD_ID, "dynamic/astral_canvas");

    private final boolean boundToTable;
    private final BlockPos tablePos;
    public final AstralSandboxApp app;

    private NativeImage nativeImage;
    private DynamicTexture dynamicTexture;
    private long lastFrameNs = System.nanoTime();
    private long lastSyncMs = 0L;

    // Viewport rectangle in GUI scaled coordinates
    private int viewX = 0;
    private int viewY = 0;
    private int viewW = SrConstants.CANVAS_WIDTH;
    private int viewH = SrConstants.CANVAS_HEIGHT;

    public AstralSandboxScreen(boolean boundToTable, BlockPos tablePos, AstralWorldState initialState) {
        super(Component.translatable("block.sr_mc.astral_sandbox_table"));
        this.boundToTable = boundToTable;
        this.tablePos = tablePos;
        Minecraft mc = Minecraft.getInstance();
        String langCode = (mc.getLanguageManager() != null) ? mc.getLanguageManager().getSelected() : "zh_tw";
        this.app = new AstralSandboxApp(initialState, AstralLocalization.Locale.fromMcCode(langCode));
    }

    @Override
    protected void init() {
        super.init();
        if (this.dynamicTexture == null && this.minecraft != null) {
            this.nativeImage = new NativeImage(SrConstants.CANVAS_WIDTH, SrConstants.CANVAS_HEIGHT, false);
            this.dynamicTexture = new DynamicTexture(this.nativeImage);
            this.minecraft.getTextureManager().register(CANVAS_TEX_ID, this.dynamicTexture);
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

    private int toCanvasX(double mouseX) {
        return (int) Math.round(((mouseX - viewX) / (double) viewW) * SrConstants.CANVAS_WIDTH);
    }

    private int toCanvasY(double mouseY) {
        return (int) Math.round(((mouseY - viewY) / (double) viewH) * SrConstants.CANVAS_HEIGHT);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        computeViewport();

        long nowNs = System.nanoTime();
        float dt = Math.min(0.1f, Math.max(0.0f, (nowNs - lastFrameNs) / 1_000_000_000.0f));
        lastFrameNs = nowNs;

        app.tick(dt);
        if (app.consumeCloseRequest()) {
            onClose();
            return;
        }
        String pendingUrl = app.consumePendingUrl();
        if (pendingUrl != null && SrConstants.isAllowedUrl(pendingUrl) && this.minecraft != null) {
            ConfirmLinkScreen.confirmLinkNow(this, URI.create(pendingUrl));
            return;
        }

        // Throttled live sync back to placed table while editing
        if (boundToTable && app.hasSyncDirty()) {
            long nowMs = System.currentTimeMillis();
            if (nowMs - lastSyncMs >= 250L) {
                app.clearSyncDirty();
                flushTableState();
                lastSyncMs = nowMs;
            }
        }

        AstralPixelCanvas canvas = app.renderFrame();
        if (this.nativeImage != null && this.dynamicTexture != null) {
            // MC 1.21.1 NativeImage.setPixelRGBA expects ABGR (0xAABBGGRR)
            int[] abgr = canvas.toAbgrPixels();
            int w = canvas.width;
            int h = canvas.height;
            for (int y = 0; y < h; y++) {
                int row = y * w;
                for (int x = 0; x < w; x++) {
                    this.nativeImage.setPixelRGBA(x, y, abgr[row + x]);
                }
            }
            this.dynamicTexture.upload();
        }

        // Deep obsidian backdrop filling any letterbox margin
        g.fill(0, 0, this.width, this.height, 0xF2060914);
        // Blit crisp 480x270 canvas across the fitted viewport
        g.blit(CANVAS_TEX_ID, viewX, viewY, viewW, viewH, 0.0f, 0.0f,
                SrConstants.CANVAS_WIDTH, SrConstants.CANVAS_HEIGHT,
                SrConstants.CANVAS_WIDTH, SrConstants.CANVAS_HEIGHT);

        // Render native Minecraft typography (crisp CJK + Latin) over the canvas
        float uiScale = viewW / (float) SrConstants.CANVAS_WIDTH;
        for (AstralPixelCanvas.TextCommand tc : canvas.getTextCommands()) {
            float textScale = tc.scale >= 1.2f ? 1.5f : 1.0f;
            int tx = Math.round(viewX + tc.x * uiScale);
            int ty = Math.round(viewY + tc.y * uiScale) - 1;
            int tw = this.font.width(tc.text);
            g.pose().pushPose();
            g.pose().translate(tx, ty, 0.0f);
            g.pose().scale(textScale, textScale, 1.0f);
            int drawX = 0;
            if (tc.align == 1) {
                drawX = -tw / 2;
            } else if (tc.align == 2) {
                drawX = -tw;
            }
            g.drawString(this.font, tc.text, drawX, 0, tc.argb, tc.shadow);
            g.pose().popPose();
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        // Backdrop is rendered directly in render() to avoid double blur passes
    }

    @Override
    public void mouseMoved(double mouseX, double mouseY) {
        app.onMouseMove(toCanvasX(mouseX), toCanvasY(mouseY));
        super.mouseMoved(mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        app.onMouseClick(toCanvasX(mouseX), toCanvasY(mouseY), button);
        if (app.consumeCloseRequest()) {
            onClose();
            return true;
        }
        return true;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        app.onMouseMove(toCanvasX(mouseX), toCanvasY(mouseY));
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        app.onMouseRelease();
        if (boundToTable && app.consumeSyncDirty()) {
            flushTableState();
            lastSyncMs = System.currentTimeMillis();
        }
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == InputConstants.KEY_ESCAPE) {
            onClose();
            return true;
        }
        if (keyCode >= InputConstants.KEY_1 && keyCode <= InputConstants.KEY_6) {
            app.onKeyPress(keyCode - InputConstants.KEY_0, false, false);
            return true;
        }
        if (keyCode == InputConstants.KEY_SPACE) {
            app.onKeyPress(0, true, false);
            return true;
        }
        if (keyCode == InputConstants.KEY_RETURN || keyCode == InputConstants.KEY_NUMPADENTER) {
            app.onKeyPress(0, false, true);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void flushTableState() {
        if (!boundToTable || tablePos == null || this.minecraft == null || this.minecraft.getConnection() == null) {
            return;
        }
        String encoded = app.world.encode();
        if (AstralWorldState.isValidEncoded(encoded)) {
            PacketDistributor.sendToServer(new SyncTableStatePayload(tablePos, encoded));
        }
    }

    @Override
    public void removed() {
        if (boundToTable && app.consumeSyncDirty()) {
            flushTableState();
        }
        if (this.dynamicTexture != null) {
            if (this.minecraft != null) {
                this.minecraft.getTextureManager().release(CANVAS_TEX_ID);
            }
            this.dynamicTexture.close();
            this.dynamicTexture = null;
            this.nativeImage = null;
        }
        super.removed();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
