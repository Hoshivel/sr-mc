package com.hoshivel.srmc.core;

import com.hoshivel.srmc.core.AstralExpeditionGame.RewardOverlay;
import com.hoshivel.srmc.core.AstralGodSandbox.Brush;
import com.hoshivel.srmc.core.AstralGodSandbox.Cataclysm;

/**
 * Unified UI controller driving Title, Expedition 2.0, 10-Node Constellation Map,
 * God Sandbox 2.0, Reaction Codex, and 8 Elemental Alchemy Trials.
 * Keeps input hitboxes aligned pixel-for-pixel with AstralIsoRenderer and flags
 * world/progression changes for server-verified sync across all 9 MC loaders.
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
    public int hoveredRelicIndex = -1;
    public int hoveredBrushIndex = -1;
    public int hoveredCardIndex = -1;
    public String lastPortalNotice = null;
    public float portalNoticeUntil = 0f;
    public String sandboxNoticeKey = null;
    public float sandboxNoticeUntil = 0f;

    private int screenMode; // 0=title, 1=expedition, 2=sandbox, 3=codex/trials
    private boolean dragging = false;
    private int lastDragTileX = -1;
    private int lastDragTileY = -1;
    private boolean dirtyForSync = false;
    private boolean closeRequested = false;
    private String pendingOpenUrl = null;

    // World-Link progression trackers for server-verified C2S sync rewards
    private int lastSyncedExpClears = 0;
    private int lastSyncedExpShards = 0;
    private int lastSyncedTrialStars = 0;

    public AstralSandboxApp(AstralWorldState initialWorld, AstralLocalization.Locale locale) {
        this.world = initialWorld != null ? initialWorld.copy() : new AstralWorldState();
        this.titleShowcaseWorld = new AstralWorldState();
        this.titleShowcaseWorld.applyPreset(0);
        this.locale = locale != null ? locale : AstralLocalization.Locale.ZH_TW;
        this.screenMode = this.world.getMode();
        this.expedition = new AstralExpeditionGame(this.world.copy(), 20261230L);
        this.sandbox = new AstralGodSandbox(this.world, 20261230L);
        this.theater = new AstralReactionTheater(this.world);
        if (initialWorld != null && initialWorld.getMode() == 3 && initialWorld.getStage() == 1) {
            this.theater.setTab(AstralReactionTheater.TAB_TRIALS);
        }
        this.canvas = new AstralPixelCanvas(SrConstants.CANVAS_WIDTH, SrConstants.CANVAS_HEIGHT);
        this.renderer = new AstralIsoRenderer();

        this.lastSyncedExpClears = this.expedition.nodesClearedThisRun;
        this.lastSyncedExpShards = this.expedition.world.getStarShards();
        this.lastSyncedTrialStars = this.theater.trials.getTotalStars();
    }

    public int getScreenMode() {
        return screenMode;
    }

    public void setScreenMode(int mode) {
        this.screenMode = Math.max(0, Math.min(3, mode));
        this.world.setMode(this.screenMode);
        this.dragging = false;
        this.lastDragTileX = -1;
        this.lastDragTileY = -1;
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
        } else if (screenMode == 3) {
            theater.update(clamped);
        }
        syncProgressionToWorld();
    }

    public AstralPixelCanvas renderFrame() {
        canvas.clear(0xFF070B18);
        renderer.render(this, canvas);
        return canvas;
    }

    public boolean canSwitchSquadInBattle() {
        return expedition.currentNodeIndex == 0
                && expedition.turn == 1
                && expedition.cardsPlayedThisBattle == 0
                && expedition.activeRelics.isEmpty()
                && !expedition.victory
                && !expedition.defeat
                && expedition.rewardOverlay == RewardOverlay.NONE;
    }

    public void onMouseMove(int mx, int my) {
        hoverX = mx;
        hoverY = my;
        hoveredTile = null;
        hoveredRelicIndex = -1;
        hoveredBrushIndex = -1;
        hoveredCardIndex = -1;

        if (my < AstralIsoRenderer.TOP_BAR_H) {
            return;
        }

        if (screenMode == 1 && !expedition.showingMap) {
            if (expedition.rewardOverlay != RewardOverlay.NONE || expedition.victory || expedition.defeat) {
                return;
            }
            // Hovering card fan
            if (my >= 198) {
                hoveredCardIndex = pickHandCardIndex(mx);
                return;
            }
            // Hovering left HUD panel (heroes / relics / squad switcher)
            if (mx < 112 && my < 198) {
                if (!canSwitchSquadInBattle() && !expedition.activeRelics.isEmpty()
                        && mx >= 6 && mx < 108 && my >= 172 && my < 194) {
                    int idx = (mx - 8) / 16;
                    if (idx >= 0 && idx < Math.min(6, expedition.activeRelics.size())) {
                        hoveredRelicIndex = idx;
                    }
                }
                return;
            }
            // Hovering right HUD panel
            if (mx >= 370 && my < 196) {
                return;
            }
            hoveredTile = AstralIsoRenderer.pickTile(expedition.world, mx, my, 1);
        } else if (screenMode == 2) {
            // Bottom 12-brush dock
            if (my >= 208) {
                hoveredBrushIndex = pickSandboxBrushIndex(mx);
                return;
            }
            // Left telemetry / controls panel
            if (mx < 120 && my < 196) {
                return;
            }
            // Right speed & cataclysm panel
            if (mx >= 360 && my < 204) {
                return;
            }
            hoveredTile = AstralIsoRenderer.pickTile(world, mx, my, 2);
            if (dragging && hoveredTile != null
                    && (hoveredTile[0] != lastDragTileX || hoveredTile[1] != lastDragTileY)) {
                lastDragTileX = hoveredTile[0];
                lastDragTileY = hoveredTile[1];
                sandbox.applyActiveTool(hoveredTile[0], hoveredTile[1]);
                dirtyForSync = true;
            }
        } else if (screenMode == 3 && theater.isTrialsTab()) {
            // Sub-tab bar, right panel, bottom tool palette, or solved/failed modal
            if (my < 46 || mx >= 316 || my >= 210 || theater.trials.solved || theater.trials.failed) {
                return;
            }
            hoveredTile = AstralIsoRenderer.pickTile(theater.trials.board, mx, my, 3, AstralReactionTheater.TAB_TRIALS);
        }
    }

    public void onMouseClick(int mx, int my, int button) {
        onMouseMove(mx, my);
        // Right-click cancels manual movement mode in Expedition
        if (button == 1) {
            if (screenMode == 1 && expedition.moveMode) {
                expedition.moveMode = false;
            }
            return;
        }
        if (button != 0) {
            return;
        }

        // 1. Top Chrome Hitboxes (highest priority)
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

        // 2. Title Screen (mode 0)
        if (screenMode == 0) {
            // Squad switcher pill
            if (mx >= 152 && mx < 328 && my >= 185 && my < 205) {
                expedition.toggleSquadPreset();
                return;
            }
            // Three iconic mode medallions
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

        // 3. Expedition Tactics & Constellation Map (mode 1)
        if (screenMode == 1) {
            handleExpeditionClick(mx, my);
            syncProgressionToWorld();
            return;
        }

        // 4. God Sandbox 2.0 (mode 2)
        if (screenMode == 2) {
            handleSandboxClick(mx, my);
            return;
        }

        // 5. Codex & Elemental Alchemy Trials (mode 3)
        if (screenMode == 3) {
            handleCodexClick(mx, my);
            syncProgressionToWorld();
        }
    }

    private void handleExpeditionClick(int mx, int my) {
        if (expedition.showingMap) {
            for (int i = 0; i < expedition.constellation.size(); i++) {
                AstralExpeditionGame.ConstellationNode n = expedition.constellation.get(i);
                if (Math.hypot(mx - n.nx, my - n.ny) <= 18 && expedition.canEnterNode(n.index)) {
                    expedition.startNode(n.index);
                    return;
                }
            }
            return;
        }

        // Active Reward Overlay modal intercepts ALL clicks
        if (expedition.rewardOverlay != RewardOverlay.NONE) {
            handleRewardOverlayClick(mx, my);
            return;
        }

        // Victory / Defeat banner
        if (expedition.victory || expedition.defeat) {
            if (mx >= 180 && mx < 300 && my >= 124 && my < 146) {
                if (expedition.victory) {
                    if (expedition.runVictory) {
                        expedition.restartRun();
                    } else {
                        expedition.openMap();
                    }
                } else {
                    expedition.restartRun();
                }
            }
            return;
        }

        // Left HUD: 3 Hero Cards & Squad Switcher
        if (mx < 112 && my < 198) {
            for (int i = 0; i < 3; i++) {
                int hy = 28 + i * 48;
                if (mx >= 6 && mx < 108 && my >= hy && my < hy + 44) {
                    expedition.selectHero(i);
                    return;
                }
            }
            if (canSwitchSquadInBattle() && mx >= 6 && mx < 108 && my >= 172 && my < 192) {
                expedition.toggleSquadPreset();
                return;
            }
            return;
        }

        // Right HUD: MOVE, ULT, END TURN
        if (mx >= 370 && my < 196) {
            if (mx >= 372 && mx < 421 && my >= 86 && my < 108) {
                expedition.toggleMoveMode();
                return;
            }
            if (mx >= 425 && mx < 474 && my >= 86 && my < 108) {
                expedition.castSelectedHeroUltimate();
                return;
            }
            if (mx >= 372 && mx < 474 && my >= 112 && my < 134) {
                expedition.endTurn();
                return;
            }
            return;
        }

        // Bottom Card Fan
        if (my >= 198) {
            int idx = pickHandCardIndex(mx);
            if (idx >= 0) {
                expedition.selectCard(idx);
            }
            return;
        }

        // Isometric Board Click
        if (hoveredTile != null) {
            expedition.handleTileClick(hoveredTile[0], hoveredTile[1]);
        }
    }

    private void handleRewardOverlayClick(int mx, int my) {
        RewardOverlay ov = expedition.rewardOverlay;
        if (ov == RewardOverlay.CARD_DRAFT) {
            for (int i = 0; i < expedition.draftChoices.size(); i++) {
                int cx = 64 + i * 122;
                if (mx >= cx && mx < cx + 108 && my >= 68 && my < 202) {
                    expedition.pickDraftCard(i);
                    return;
                }
            }
            if (mx >= 174 && mx < 306 && my >= 214 && my < 238) {
                expedition.skipDraft();
            }
        } else if (ov == RewardOverlay.RELIC_PICK) {
            for (int i = 0; i < expedition.relicChoices.size(); i++) {
                int rx = 64 + i * 122;
                if (mx >= rx && mx < rx + 108 && my >= 68 && my < 202) {
                    expedition.pickRelic(i);
                    return;
                }
            }
            if (mx >= 190 && mx < 290 && my >= 214 && my < 238) {
                expedition.skipRelicPick();
            }
        } else if (ov == RewardOverlay.SHOP) {
            for (int i = 0; i < expedition.shopItems.size(); i++) {
                int col = i % 3;
                int row = i / 3;
                int sx = 62 + col * 122;
                int sy = 64 + row * 72;
                if (mx >= sx && mx < sx + 112 && my >= sy && my < sy + 64) {
                    expedition.buyShopItem(i);
                    return;
                }
            }
            if (mx >= 180 && mx < 300 && my >= 214 && my < 238) {
                expedition.closeOverlayAndOpenMap();
            }
        } else if (ov == RewardOverlay.EVENT) {
            if (mx >= 76 && mx < 404 && my >= 108 && my < 150) {
                expedition.chooseEventOption(0);
            } else if (mx >= 76 && mx < 404 && my >= 162 && my < 204) {
                expedition.chooseEventOption(1);
            }
        } else if (ov == RewardOverlay.REST_CHOICE) {
            if (mx >= 76 && mx < 228 && my >= 86 && my < 208) {
                expedition.chooseRestOption(0);
            } else if (mx >= 252 && mx < 404 && my >= 86 && my < 208) {
                expedition.chooseRestOption(1);
            }
        }
    }

    private void handleSandboxClick(int mx, int my) {
        // Left Panel controls
        if (mx < 120 && my < 196) {
            if (mx >= 6 && mx < 118 && my >= 124 && my < 143) {
                sandbox.cyclePreset();
                dirtyForSync = true;
                return;
            }
            if (mx >= 6 && mx < 60 && my >= 147 && my < 166) {
                sandbox.saveBlueprint();
                sandboxNoticeKey = "sandbox.bp_saved";
                sandboxNoticeUntil = timeSeconds + 2.5f;
                return;
            }
            if (mx >= 64 && mx < 118 && my >= 147 && my < 166) {
                if (sandbox.loadBlueprint()) {
                    sandboxNoticeKey = "sandbox.bp_loaded";
                    dirtyForSync = true;
                } else {
                    sandboxNoticeKey = "sandbox.bp_empty";
                }
                sandboxNoticeUntil = timeSeconds + 2.5f;
                return;
            }
            if (mx >= 6 && mx < 118 && my >= 170 && my < 189) {
                sandbox.cycleStructureBrush();
                return;
            }
            return;
        }

        // Right Panel: Speed controls + 5 Cataclysm buttons
        if (mx >= 360 && my < 204) {
            int[] speeds = {0, 1, 3, -1};
            for (int i = 0; i < 4; i++) {
                int bx = 363 + i * 28;
                if (mx >= bx && mx < bx + 26 && my >= 28 && my < 52) {
                    if (speeds[i] == -1) {
                        sandbox.stepSimulation();
                        dirtyForSync = true;
                    } else {
                        sandbox.speed = speeds[i];
                    }
                    return;
                }
            }
            Cataclysm[] cats = Cataclysm.values();
            for (int i = 0; i < cats.length; i++) {
                int cy = 76 + i * 25;
                if (mx >= 367 && mx < 469 && my >= cy && my < cy + 22) {
                    sandbox.triggerCataclysm(cats[i]);
                    dirtyForSync = true;
                    return;
                }
            }
            return;
        }

        // Bottom 12-Brush Palette Dock
        if (my >= 208) {
            int idx = pickSandboxBrushIndex(mx);
            if (idx >= 0) {
                sandbox.activeBrush = Brush.values()[idx];
                sandbox.setActiveStructureBrush(AstralWorldState.STRUCTURE_NONE);
            }
            return;
        }

        // Board click & start drag-paint
        dragging = true;
        if (hoveredTile != null) {
            lastDragTileX = hoveredTile[0];
            lastDragTileY = hoveredTile[1];
            sandbox.applyActiveTool(hoveredTile[0], hoveredTile[1]);
            dirtyForSync = true;
        } else {
            lastDragTileX = -1;
            lastDragTileY = -1;
        }
    }

    private void handleCodexClick(int mx, int my) {
        // Sub-tab bar
        if (my >= 28 && my < 44) {
            if (mx >= 92 && mx < 238) {
                theater.setTab(AstralReactionTheater.TAB_CODEX);
                world.setStage(0);
                return;
            }
            if (mx >= 242 && mx < 388) {
                theater.setTab(AstralReactionTheater.TAB_TRIALS);
                world.setStage(1);
                return;
            }
            return;
        }

        if (!theater.isTrialsTab()) {
            // Sub-tab 0: 5 Reaction demos
            for (int i = 0; i < AstralReactionTheater.REACTIONS.length; i++) {
                int bx = 14 + (i % 2) * 134;
                int by = 190 + (i / 2) * 23;
                int bw = (i == 4) ? 268 : 130;
                if (mx >= bx && mx < bx + bw && my >= by && my < by + 20) {
                    theater.selectReaction(i);
                    return;
                }
            }
            // Sub-tab 0: 5 Official Portal cards
            for (int i = 0; i < AstralReactionTheater.PORTALS.length; i++) {
                int py = 56 + i * 37;
                if (mx >= 294 && mx < 466 && my >= py && my < py + 31) {
                    String url = AstralReactionTheater.PORTALS[i].url;
                    if (SrConstants.isAllowedUrl(url)) {
                        pendingOpenUrl = url;
                        lastPortalNotice = AstralLocalization.tr(locale, "portal.copied");
                        portalNoticeUntil = timeSeconds + 3.0f;
                    }
                    return;
                }
            }
            return;
        }

        // Sub-tab 1: 8 Elemental Alchemy Trials
        AlchemyTrialEngine trials = theater.trials;

        // Solved / Failed overlay over left island
        if ((trials.solved || trials.failed) && mx >= 48 && mx < 302 && my >= 102 && my < 164) {
            if (mx >= 68 && mx < 168 && my >= 136 && my < 156) {
                if (trials.solved) {
                    trials.resetTrial();
                } else {
                    trials.undoMove();
                }
                return;
            }
            if (mx >= 182 && mx < 282 && my >= 136 && my < 156) {
                if (trials.solved) {
                    trials.nextTrial();
                } else {
                    trials.resetTrial();
                }
                return;
            }
            return;
        }

        // Right Trial Panel (2x4 selector + Undo/Reset)
        if (mx >= 316) {
            for (int i = 0; i < AlchemyTrialEngine.TRIAL_COUNT; i++) {
                int bx = 325 + (i % 4) * 36;
                int by = 54 + (i / 4) * 33;
                if (mx >= bx && mx < bx + 34 && my >= by && my < by + 29) {
                    trials.selectTrial(i);
                    return;
                }
            }
            if (mx >= 324 && mx < 394 && my >= 222 && my < 244) {
                trials.undoMove();
                return;
            }
            if (mx >= 398 && mx < 468 && my >= 222 && my < 244) {
                trials.resetTrial();
                return;
            }
            return;
        }

        // Bottom Tool Palette
        if (my >= 210) {
            AlchemyTrialEngine.TrialTool[] tools = trials.getTools();
            int tw = 44;
            int gap = 5;
            int totalW = tools.length * tw + Math.max(0, tools.length - 1) * gap;
            int sx = 12 + (300 - totalW) / 2;
            for (int i = 0; i < tools.length; i++) {
                int tx = sx + i * (tw + gap);
                if (mx >= tx && mx < tx + tw && my >= 216 && my < 258) {
                    trials.selectTool(i);
                    return;
                }
            }
            return;
        }

        // Playable Trial Board click
        if (hoveredTile != null) {
            trials.applySelectedTool(hoveredTile[0], hoveredTile[1]);
        }
    }

    public void onMouseRelease() {
        dragging = false;
        lastDragTileX = -1;
        lastDragTileY = -1;
    }

    public void onKeyPress(int keyDigit1to6, boolean isSpace, boolean isEnter) {
        if (screenMode == 1 && !expedition.showingMap) {
            if (expedition.rewardOverlay != RewardOverlay.NONE) {
                if (isEnter) {
                    if (expedition.rewardOverlay == RewardOverlay.CARD_DRAFT) {
                        expedition.pickDraftCard(0);
                    } else if (expedition.rewardOverlay == RewardOverlay.RELIC_PICK) {
                        expedition.pickRelic(0);
                    } else if (expedition.rewardOverlay == RewardOverlay.EVENT) {
                        expedition.chooseEventOption(0);
                    } else if (expedition.rewardOverlay == RewardOverlay.REST_CHOICE) {
                        expedition.chooseRestOption(0);
                    } else if (expedition.rewardOverlay == RewardOverlay.SHOP) {
                        expedition.closeOverlayAndOpenMap();
                    }
                    syncProgressionToWorld();
                }
                return;
            }
            if (keyDigit1to6 >= 1 && keyDigit1to6 <= 6) {
                expedition.selectCard(keyDigit1to6 - 1);
            } else if (isSpace) {
                expedition.endTurn();
                syncProgressionToWorld();
            } else if (isEnter) {
                if (expedition.canCastSelectedHeroUltimate()) {
                    expedition.castSelectedHeroUltimate();
                } else if (expedition.victory) {
                    if (expedition.runVictory) {
                        expedition.restartRun();
                    } else {
                        expedition.openMap();
                    }
                } else if (expedition.defeat) {
                    expedition.restartRun();
                } else {
                    expedition.endTurn();
                }
                syncProgressionToWorld();
            }
        } else if (screenMode == 2 && isSpace) {
            sandbox.speed = (sandbox.speed == 0) ? 1 : 0;
        } else if (screenMode == 3 && theater.isTrialsTab()) {
            AlchemyTrialEngine trials = theater.trials;
            if (keyDigit1to6 >= 1 && keyDigit1to6 <= 6) {
                trials.selectTool(keyDigit1to6 - 1);
            } else if (isSpace) {
                trials.undoMove();
            } else if (isEnter) {
                if (trials.solved) {
                    trials.nextTrial();
                } else {
                    trials.resetTrial();
                }
            }
            syncProgressionToWorld();
        }
    }

    private int pickHandCardIndex(int mx) {
        int count = expedition.hand.size();
        if (count == 0) {
            return -1;
        }
        int cardW = count <= 6 ? 68 : (count == 7 ? 60 : 54);
        int gap = count <= 6 ? 6 : 4;
        int totalW = count * cardW + Math.max(0, count - 1) * gap;
        int startX = (SrConstants.CANVAS_WIDTH - totalW) / 2;
        for (int i = 0; i < count; i++) {
            int cx = startX + i * (cardW + gap);
            if (mx >= cx && mx < cx + cardW) {
                return i;
            }
        }
        return -1;
    }

    private int pickSandboxBrushIndex(int mx) {
        Brush[] brushes = Brush.values();
        int bw = 36;
        int gap = 2;
        int totalW = brushes.length * bw + (brushes.length - 1) * gap;
        int sx = (SrConstants.CANVAS_WIDTH - totalW) / 2;
        for (int i = 0; i < brushes.length; i++) {
            int bx = sx + i * (bw + gap);
            if (mx >= bx && mx < bx + bw) {
                return i;
            }
        }
        return -1;
    }

    private void syncProgressionToWorld() {
        int expClears = expedition.nodesClearedThisRun;
        if (expClears > lastSyncedExpClears) {
            int delta = expClears - lastSyncedExpClears;
            lastSyncedExpClears = expClears;
            this.world.setClearedNodes(this.world.getClearedNodes() + delta);
            this.world.setStage(expedition.currentNodeIndex);
            this.world.setBlessingId(AstralWorldBridge.computeTableAura(this.world).ordinal());
            this.dirtyForSync = true;
        } else if (expClears < lastSyncedExpClears) {
            lastSyncedExpClears = expClears;
        }

        int expShards = expedition.world.getStarShards();
        if (expShards > lastSyncedExpShards) {
            int shardDelta = expShards - lastSyncedExpShards;
            lastSyncedExpShards = expShards;
            this.world.addStarShards(shardDelta);
            this.dirtyForSync = true;
        } else if (expShards < lastSyncedExpShards) {
            lastSyncedExpShards = expShards;
        }

        int trialStars = theater.trials.getTotalStars();
        if (trialStars > lastSyncedTrialStars) {
            lastSyncedTrialStars = trialStars;
            this.world.setTrialStars(Math.max(this.world.getTrialStars(), trialStars));
            this.world.setBlessingId(AstralWorldBridge.computeTableAura(this.world).ordinal());
            this.dirtyForSync = true;
        }
    }
}
