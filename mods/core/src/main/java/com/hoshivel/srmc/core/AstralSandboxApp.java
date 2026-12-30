package com.hoshivel.srmc.core;

import com.hoshivel.srmc.core.AstralGodSandbox.Brush;

/**
 * Unified UI controller driving Title, Expedition, Constellation Map, God Sandbox, and Codex.
 * Keeps input hitboxes aligned with AstralIsoRenderer and flags world changes for server sync.
 */
public final class AstralSandboxApp {
    public final AstralWorldState world;
    public final AstralWorldState titleShowcaseWorld;
    public final AstralExpeditionGame expedition;
    public final AstralGodSandbox sandbox;
    public final AstralReactionTheater theater;
    public final AstralPixelCanvas canvas;
    public final AstralIsoRenderer renderer;

    public AstralLocalization.Locale locale;
    public float timeSeconds = 0f;
    public int hoverX = -1;
    public int hoverY = -1;
    public int[] hoveredTile = null;
    public String lastPortalNotice = null;
    public float portalNoticeUntil = 0f;

    private int screenMode; // 0=title, 1=expedition, 2=sandbox, 3=codex
    private boolean dragging = false;
    private boolean dirtyForSync = false;
    private boolean closeRequested = false;
    private String pendingOpenUrl = null;

    public AstralSandboxApp(AstralWorldState initialWorld, AstralLocalization.Locale locale) {
        this.world = initialWorld != null ? initialWorld.copy() : new AstralWorldState();
        this.titleShowcaseWorld = new AstralWorldState();
        this.titleShowcaseWorld.applyPreset(0);
        this.locale = locale != null ? locale : AstralLocalization.Locale.ZH_TW;
        this.screenMode = this.world.getMode();
        this.expedition = new AstralExpeditionGame(this.world.copy(), 20261230L);
        this.sandbox = new AstralGodSandbox(this.world, 20261230L);
        this.theater = new AstralReactionTheater();
        this.canvas = new AstralPixelCanvas(SrConstants.CANVAS_WIDTH, SrConstants.CANVAS_HEIGHT);
        this.renderer = new AstralIsoRenderer();
    }

    public int getScreenMode() {
        return screenMode;
    }

    public void setScreenMode(int mode) {
        this.screenMode = Math.max(0, Math.min(3, mode));
        this.world.setMode(this.screenMode);
        this.dirtyForSync = true;
    }

    public void openConstellationMap() {
        setScreenMode(1);
        this.expedition.openMap();
    }

    public int getActiveTabIndex() {
        if (screenMode == 0) return 0;
        if (screenMode == 1) return expedition.showingMap ? 2 : 1;
        if (screenMode == 2) return 3;
        return 4;
    }

    public boolean consumeCloseRequest() {
        boolean r = closeRequested;
        closeRequested = false;
        return r;
    }

    public boolean hasSyncDirty() {
        return dirtyForSync;
    }

    public void clearSyncDirty() {
        dirtyForSync = false;
    }

    public boolean consumeSyncDirty() {
        boolean r = dirtyForSync;
        dirtyForSync = false;
        return r;
    }

    public String consumePendingUrl() {
        String u = pendingOpenUrl;
        pendingOpenUrl = null;
        return u;
    }

    public void tick(float dt) {
        float clamped = Math.max(0f, Math.min(0.1f, dt));
        timeSeconds += clamped;
        if (screenMode == 1) {
            expedition.tick(clamped);
        } else if (screenMode == 2) {
            int prev = sandbox.totalTicks;
            sandbox.update(clamped);
            if (sandbox.totalTicks != prev) {
                dirtyForSync = true;
            }
        }
    }

    public AstralPixelCanvas renderFrame() {
        canvas.clear(0xFF070B18);
        renderer.render(this, canvas);
        return canvas;
    }

    public void onMouseMove(int mx, int my) {
        hoverX = mx;
        hoverY = my;
        if (screenMode == 1 && !expedition.showingMap) {
            hoveredTile = AstralIsoRenderer.pickTile(expedition.world, mx, my, 1);
        } else if (screenMode == 2) {
            hoveredTile = AstralIsoRenderer.pickTile(world, mx, my, 2);
            if (dragging && hoveredTile != null && my > AstralIsoRenderer.TOP_BAR_H && my < 208) {
                sandbox.applyBrush(hoveredTile[0], hoveredTile[1]);
                dirtyForSync = true;
            }
        } else {
            hoveredTile = null;
        }
    }

    public void onMouseClick(int mx, int my, int button) {
        onMouseMove(mx, my);
        if (button != 0) {
            return;
        }
        // Top chrome hitboxes
        if (my < AstralIsoRenderer.TOP_BAR_H) {
            for (int i = 0; i < 5; i++) {
                int tx = 136 + i * 56;
                if (mx >= tx && mx < tx + 52) {
                    if (i == 0) setScreenMode(0);
                    else if (i == 1) { setScreenMode(1); expedition.showingMap = false; }
                    else if (i == 2) openConstellationMap();
                    else if (i == 3) setScreenMode(2);
                    else setScreenMode(3);
                    return;
                }
            }
            if (mx >= 422 && mx < 448) {
                locale = locale.next();
                return;
            }
            if (mx >= 452 && mx < 472) {
                closeRequested = true;
                return;
            }
            return;
        }

        if (screenMode == 0) {
            for (int i = 0; i < 3; i++) {
                int bx = 56 + i * 126;
                if (mx >= bx && mx < bx + 116 && my >= 210 && my < 248) {
                    if (i == 0) { setScreenMode(1); expedition.showingMap = false; }
                    else if (i == 1) setScreenMode(2);
                    else setScreenMode(3);
                    return;
                }
            }
            return;
        }

        if (screenMode == 1) {
            if (expedition.showingMap) {
                for (AstralExpeditionGame.ConstellationNode n : expedition.constellation) {
                    if (Math.hypot(mx - n.nx, my - n.ny) <= 22 && expedition.canEnterNode(n.index)) {
                        expedition.startNode(n.index);
                        return;
                    }
                }
                return;
            }
            if (expedition.victory || expedition.defeat) {
                if (mx >= 180 && mx < 300 && my >= 124 && my < 146) {
                    if (expedition.victory) expedition.openMap();
                    else expedition.restartRun();
                }
                return;
            }
            // End Turn button
            if (mx >= 382 && mx < 470 && my >= 94 && my < 118) {
                expedition.endTurn();
                return;
            }
            // Card fan selection
            int count = expedition.hand.size();
            int cardW = 68, gap = 6;
            int totalW = count * cardW + Math.max(0, count - 1) * gap;
            int startX = (SrConstants.CANVAS_WIDTH - totalW) / 2;
            if (my >= 196) {
                for (int i = 0; i < count; i++) {
                    int cx = startX + i * (cardW + gap);
                    if (mx >= cx && mx < cx + cardW) {
                        expedition.selectCard(i);
                        return;
                    }
                }
                return;
            }
            // Tile play
            if (hoveredTile != null) {
                expedition.playSelectedCardAt(hoveredTile[0], hoveredTile[1]);
            }
            return;
        }

        if (screenMode == 2) {
            // Preset cycle
            if (mx >= 10 && mx < 118 && my >= 82 && my < 102) {
                sandbox.cyclePreset();
                dirtyForSync = true;
                return;
            }
            // Speed controls
            int[] speeds = {0, 1, 3, -1};
            for (int i = 0; i < 4; i++) {
                int bx = 368 + i * 26;
                if (mx >= bx && mx < bx + 23 && my >= 32 && my < 55) {
                    if (speeds[i] == -1) {
                        sandbox.stepSimulation();
                        dirtyForSync = true;
                    } else {
                        sandbox.speed = speeds[i];
                    }
                    return;
                }
            }
            // Brush palette
            Brush[] brushes = Brush.values();
            int bw = 36, gap = 2;
            int totalW = brushes.length * bw + (brushes.length - 1) * gap;
            int sx = (SrConstants.CANVAS_WIDTH - totalW) / 2;
            if (my >= 208) {
                for (int i = 0; i < brushes.length; i++) {
                    int bx = sx + i * (bw + gap);
                    if (mx >= bx && mx < bx + bw) {
                        sandbox.activeBrush = brushes[i];
                        return;
                    }
                }
                return;
            }
            // Start drag-painting
            dragging = true;
            if (hoveredTile != null) {
                sandbox.applyBrush(hoveredTile[0], hoveredTile[1]);
                dirtyForSync = true;
            }
            return;
        }

        if (screenMode == 3) {
            for (int i = 0; i < AstralReactionTheater.REACTIONS.length; i++) {
                int bx = 14 + (i % 2) * 134;
                int by = 186 + (i / 2) * 24;
                int bw = (i == 4) ? 268 : 130;
                if (mx >= bx && mx < bx + bw && my >= by && my < by + 20) {
                    theater.selectReaction(i);
                    return;
                }
            }
            for (int i = 0; i < AstralReactionTheater.PORTALS.length; i++) {
                int py = 54 + i * 38;
                if (mx >= 294 && mx < 466 && my >= py && my < py + 32) {
                    String url = AstralReactionTheater.PORTALS[i].url;
                    if (SrConstants.isAllowedUrl(url)) {
                        pendingOpenUrl = url;
                        lastPortalNotice = AstralLocalization.tr(locale, "portal.copied");
                        portalNoticeUntil = timeSeconds + 3.0f;
                    }
                    return;
                }
            }
        }
    }

    public void onMouseRelease() {
        dragging = false;
    }

    public void onKeyPress(int keyDigit1to6, boolean isSpace, boolean isEnter) {
        if (screenMode == 1 && !expedition.showingMap) {
            if (keyDigit1to6 >= 1 && keyDigit1to6 <= 6) {
                expedition.selectCard(keyDigit1to6 - 1);
            } else if (isSpace || isEnter) {
                expedition.endTurn();
                dirtyForSync = true;
            }
        } else if (screenMode == 2 && isSpace) {
            sandbox.speed = (sandbox.speed == 0) ? 1 : 0;
        }
    }
}
