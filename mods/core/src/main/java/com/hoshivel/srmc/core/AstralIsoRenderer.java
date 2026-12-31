package com.hoshivel.srmc.core;

import com.hoshivel.srmc.core.AlchemyTrialEngine.PieceKind;
import com.hoshivel.srmc.core.AlchemyTrialEngine.TrialCallout;
import com.hoshivel.srmc.core.AlchemyTrialEngine.TrialDefinition;
import com.hoshivel.srmc.core.AlchemyTrialEngine.TrialPiece;
import com.hoshivel.srmc.core.AlchemyTrialEngine.TrialTool;
import com.hoshivel.srmc.core.AstralExpeditionGame.Card;
import com.hoshivel.srmc.core.AstralExpeditionGame.ConstellationNode;
import com.hoshivel.srmc.core.AstralExpeditionGame.FloatingText;
import com.hoshivel.srmc.core.AstralExpeditionGame.HeroDef;
import com.hoshivel.srmc.core.AstralExpeditionGame.NodeType;
import com.hoshivel.srmc.core.AstralExpeditionGame.RewardOverlay;
import com.hoshivel.srmc.core.AstralExpeditionGame.ShopItem;
import com.hoshivel.srmc.core.AstralExpeditionGame.Unit;
import com.hoshivel.srmc.core.AstralGodSandbox.Brush;
import com.hoshivel.srmc.core.AstralGodSandbox.Cataclysm;
import com.hoshivel.srmc.core.AstralGodSandbox.StormCloud;
import com.hoshivel.srmc.core.AstralReactionTheater.PortalCard;
import com.hoshivel.srmc.core.AstralReactionTheater.ReactionDemo;
import com.hoshivel.srmc.core.ExpeditionRelics.Relic;
import com.hoshivel.srmc.core.SandboxAgents.EffectType;
import com.hoshivel.srmc.core.SandboxAgents.SandboxAgent;
import com.hoshivel.srmc.core.SandboxAgents.SandboxEffect;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Custom-drawn 2.5D isometric OpenGL canvas renderer (480x270) for sr-mc v2.0.0.
 * Shared across all 9 Minecraft loaders via AstralPixelCanvas + TextCommand overlay.
 * Pure Java 8 (zero java.awt / javax.imageio imports).
 */
public final class AstralIsoRenderer {
    public static final int W = SrConstants.CANVAS_WIDTH;
    public static final int H = SrConstants.CANVAS_HEIGHT;

    // Shared layout constants so AstralSandboxApp hit-testing matches visuals pixel-for-pixel
    public static final int TOP_BAR_H = 24;
    public static final int ISO_TILE_W = 34;
    public static final int ISO_TILE_H = 16;
    public static final int ISO_ELEV_H = 7;

    private static final String[] STRUCT_KEYS = {
            "struct.none", "struct.campfire", "struct.tower", "struct.bridge",
            "struct.spikes", "struct.shrine", "struct.den", "struct.portal"
    };

    private static final Comparator<SandboxAgent> AGENT_DEPTH_ORDER = new Comparator<SandboxAgent>() {
        @Override
        public int compare(SandboxAgent a, SandboxAgent b) {
            return Float.compare(a.fx + a.fy, b.fx + b.fy);
        }
    };

    private final AstralSpriteSheet sheet;

    public AstralIsoRenderer() {
        this.sheet = new AstralSpriteSheet();
    }

    public static int isoOriginX(int screenMode) {
        return isoOriginX(screenMode, AstralReactionTheater.TAB_CODEX);
    }

    public static int isoOriginX(int screenMode, int codexSubTab) {
        if (screenMode == 3) {
            return codexSubTab == AstralReactionTheater.TAB_TRIALS ? 175 : 146;
        }
        return W / 2;
    }

    public static int isoOriginY(int screenMode) {
        return isoOriginY(screenMode, AstralReactionTheater.TAB_CODEX);
    }

    public static int isoOriginY(int screenMode, int codexSubTab) {
        if (screenMode == 0) {
            return 84; // Title showcase clears subtitle & squad pill cleanly
        }
        if (screenMode == 1) {
            return 56; // Expedition leaves room for bottom card fan
        }
        if (screenMode == 2) {
            return 60; // God sandbox leaves room for bottom brush dock
        }
        return codexSubTab == AstralReactionTheater.TAB_TRIALS ? 68 : 82;
    }

    public static int[] tileCenter(int gx, int gy, int height, int originX, int originY) {
        int sx = originX + (gx - gy) * (ISO_TILE_W / 2);
        int sy = originY + (gx + gy) * (ISO_TILE_H / 2) - height * ISO_ELEV_H;
        return new int[]{sx, sy};
    }

    public static int[] pickTile(AstralWorldState world, int mx, int my, int screenMode) {
        return pickTile(world, mx, my, screenMode, AstralReactionTheater.TAB_CODEX);
    }

    /**
     * Picks the topmost isometric tile under canvas coordinates (mx, my).
     * Iterates front-to-back so elevated foreground columns win accurately.
     */
    public static int[] pickTile(AstralWorldState world, int mx, int my, int screenMode, int codexSubTab) {
        int ox = isoOriginX(screenMode, codexSubTab);
        int oy = isoOriginY(screenMode, codexSubTab);
        int halfW = ISO_TILE_W / 2;
        int halfH = ISO_TILE_H / 2;
        for (int sum = (AstralWorldState.SIZE - 1) * 2; sum >= 0; sum--) {
            for (int gx = 0; gx < AstralWorldState.SIZE; gx++) {
                int gy = sum - gx;
                if (!AstralWorldState.inBounds(gx, gy)) continue;
                int t = world.getTerrain(gx, gy);
                if (t == AstralWorldState.VOID && screenMode != 2) continue;
                int h = world.getHeight(gx, gy);
                int cx = ox + (gx - gy) * halfW;
                int cy = oy + (gx + gy) * halfH - h * ISO_ELEV_H;
                float dx = Math.abs(mx - cx) / (float) halfW;
                float dy = Math.abs(my - cy) / (float) halfH;
                if (dx + dy <= 1.05f) {
                    return new int[]{gx, gy};
                }
            }
        }
        return null;
    }

    public void render(AstralSandboxApp app, AstralPixelCanvas c) {
        float t = app.timeSeconds;
        int screenMode = app.getScreenMode();
        int shakeX = 0;
        int shakeY = 0;
        if (screenMode == 1 && app.expedition.shakeTimer > 0f) {
            shakeX = Math.round((float) Math.sin(t * 70f) * 2.5f);
            shakeY = Math.round((float) Math.cos(t * 60f) * 2.0f);
        } else if (screenMode == 2 && app.sandbox.shakeTimer > 0f) {
            float amp = Math.min(3.5f, 1.5f + app.sandbox.shakeTimer * 3.0f);
            shakeX = Math.round((float) Math.sin(t * 82f) * amp);
            shakeY = Math.round((float) Math.cos(t * 68f) * (amp * 0.75f));
        }

        drawCosmicBackground(c, t, screenMode == 0 ? 1.0f : 0.6f);

        if (screenMode == 0) {
            renderTitleScreen(app, c, t);
        } else if (screenMode == 1) {
            if (app.expedition.showingMap) {
                renderConstellationMap(app, c, t);
            } else {
                renderExpedition(app, c, t, shakeX, shakeY);
            }
        } else if (screenMode == 2) {
            renderGodSandbox(app, c, t, shakeX, shakeY);
        } else {
            renderCodexAndTrials(app, c, t);
        }

        drawTopChrome(app, c);
        drawOuterBrassFrame(c);
    }

    private void drawCosmicBackground(AstralPixelCanvas c, float t, float haloIntensity) {
        c.gradientV(0, 0, W, H / 2, 0xFF070B18, 0xFF121E3A);
        c.gradientV(0, H / 2, W, H - H / 2, 0xFF121E3A, 0xFF18112E);

        c.glowDisc(240, 128, 138, 0x1E87A3, Math.round(92 * haloIntensity));
        c.glowDisc(112, 86, 88, 0x6A38C2, Math.round(58 * haloIntensity));
        c.glowDisc(374, 146, 94, 0xD96528, Math.round(46 * haloIntensity));

        for (int i = 0; i < 82; i++) {
            int hash = i * 0x9E3779B1;
            int sx = (((hash >>> 4) & 0x7FFFFFFF) + (int) (t * (1 + (i % 3)))) % W;
            int sy = ((hash >>> 13) & 0x7FFFFFFF) % H;
            float pulse = 0.55f + 0.45f * (float) Math.sin(t * (1.2f + (i % 5) * 0.4f) + i);
            int a = Math.round(130 + 115 * pulse);
            int rgb = (i % 7 == 0) ? 0xFFF0B3 : (i % 5 == 0 ? 0xB5FFFF : 0xD7E6FF);
            c.blendPx(sx, sy, (a << 24) | rgb);
            if (i % 13 == 0 && pulse > 0.72f) {
                int sa = (a / 2) << 24;
                c.blendPx(sx - 1, sy, sa | rgb);
                c.blendPx(sx + 1, sy, sa | rgb);
                c.blendPx(sx, sy - 1, sa | rgb);
                c.blendPx(sx, sy + 1, sa | rgb);
            }
        }

        float cx = W / 2f;
        float cy = 128f;
        c.ring(cx, cy, 108f, 1.4f, Math.round(64 * haloIntensity) << 24 | 0xBE9243);
        c.ring(cx, cy, 94f, 0.9f, Math.round(52 * haloIntensity) << 24 | 0x43CBE0);
        for (int i = 0; i < 12; i++) {
            float ang = t * 0.14f + i * 0.5235988f;
            int x0 = Math.round(cx + (float) Math.cos(ang) * 96f);
            int y0 = Math.round(cy + (float) Math.sin(ang) * 96f);
            int x1 = Math.round(cx + (float) Math.cos(ang) * (i % 3 == 0 ? 114f : 104f));
            int y1 = Math.round(cy + (float) Math.sin(ang) * (i % 3 == 0 ? 114f : 104f));
            c.line(x0, y0, x1, y1, (Math.round(85 * haloIntensity) << 24) | 0xE5C372);
        }
    }

    // =========================================================================
    // Mode 0: Title Screen
    // =========================================================================

    private void renderTitleScreen(AstralSandboxApp app, AstralPixelCanvas c, float t) {
        int bob = Math.round((float) Math.sin(t * 1.4f) * 3.0f);
        drawFloatingIsland(c, app.titleShowcaseWorld, isoOriginX(0), isoOriginY(0) + bob, t,
                null, null, null, null, false);

        c.glowDisc(240, 40, 72, 0xE5C372, 34);
        c.text(240, 27, AstralLocalization.tr(app.locale, "title.main"), 0xFFFFF0B3, 1, 1.7f, true);
        c.text(240, 45, AstralLocalization.tr(app.locale, "title.sub"), 0xFFB5FFFF, 1, 0.9f, true);
        c.fillRect(156, 57, 168, 1, 0xFFBE9243);
        c.fillRect(236, 56, 8, 3, 0xFFFFF0B3);

        // Active Squad Switcher Pill (152, 185, 176, 20)
        boolean sqHov = app.hoverX >= 152 && app.hoverX < 328 && app.hoverY >= 185 && app.hoverY < 205;
        c.brassPanel(152, 185, 176, 20, sqHov ? 0xFF283E63 : 0xE6141D34, 0xE60D1324, sqHov);
        for (int i = 0; i < app.expedition.activeSquad.length; i++) {
            HeroDef hd = AstralExpeditionGame.findHeroDef(app.expedition.activeSquad[i]);
            if (hd != null) {
                c.blitSprite(sheet, hd.spriteX, hd.spriteY, 158 + i * 15, 188, 14);
            }
        }
        String squadLabel = AstralLocalization.tr(app.locale, app.expedition.getSquadPresetKey());
        c.text(207, 191, squadLabel, sqHov ? 0xFFFFFFFF : 0xFFFFF0B3, 0, 0.72f, true);

        // Three iconic mode medallions at bottom
        String[] labels = {
                AstralLocalization.tr(app.locale, "title.play"),
                AstralLocalization.tr(app.locale, "title.sandbox"),
                AstralLocalization.tr(app.locale, "title.codex")
        };
        int[] accents = {0xFFFF8C24, 0xFF43CBE0, 0xFFE5C372};
        int[] iconCells = {8, 9, 10};
        for (int i = 0; i < 3; i++) {
            int bx = 56 + i * 126;
            int by = 212;
            int bw = 116;
            int bh = 32;
            boolean hov = (app.hoverX >= bx && app.hoverX < bx + bw && app.hoverY >= 210 && app.hoverY < 248);
            int lift = hov ? -3 : 0;
            c.glowDisc(bx + bw / 2, by + bh / 2 + lift, hov ? 34 : 22, accents[i], hov ? 78 : 28);
            c.brassPanel(bx, by + lift, bw, bh, hov ? 0xFF28385E : 0xFF172038, 0xFF0E1426, hov);
            c.fillRect(bx + 3, by + bh - 4 + lift, bw - 6, 2, accents[i]);
            c.blitSprite(sheet, iconCells[i], 3, bx + 9, by + 8 + lift, 16);
            c.text(bx + 68, by + 11 + lift, labels[i], hov ? 0xFFFFFFFF : 0xFFFFF0B3, 1, 0.92f, true);
        }

        c.text(240, 254, AstralLocalization.tr(app.locale, "title.hint"), 0xFF9EB3D9, 1, 0.78f, false);
    }

    // =========================================================================
    // Mode 1: Shattered Realms Expedition v2.0.0
    // =========================================================================

    private void renderExpedition(AstralSandboxApp app, AstralPixelCanvas c, float t, int shakeX, int shakeY) {
        AstralExpeditionGame game = app.expedition;
        int ox = isoOriginX(1) + shakeX;
        int oy = isoOriginY(1) + shakeY;

        drawFloatingIsland(c, game.world, ox, oy, t, app.hoveredTile, game, null, null, false);

        // Full-board interactive Reward Overlay or Victory/Defeat banner renders cleanly without HUD text bleed
        if (game.rewardOverlay != RewardOverlay.NONE) {
            renderRewardOverlay(app, c, t);
            return;
        }
        if (game.victory || game.defeat) {
            c.fillRect(0, 82, W, 74, 0xCC0A0F1E);
            c.fillRect(0, 82, W, 2, game.victory ? 0xFFE5C372 : 0xFFFF6B57);
            c.fillRect(0, 154, W, 2, game.victory ? 0xFFE5C372 : 0xFFFF6B57);
            String bannerKey = game.victory
                    ? (game.runVictory ? "hud.run_victory" : "hud.victory")
                    : "hud.defeat";
            c.text(240, 96, AstralLocalization.tr(app.locale, bannerKey),
                    game.victory ? 0xFFFFF0B3 : 0xFFFF8C70, 1, 1.45f, true);
            boolean btnHov = app.hoverX >= 180 && app.hoverX < 300 && app.hoverY >= 124 && app.hoverY < 146;
            c.brassPanel(180, 124, 120, 22, btnHov ? 0xFF284266 : 0xFF1A2842, 0xFF10182B, btnHov);
            String btnKey = (game.victory && !game.runVictory) ? "hud.next_node" : "hud.retry";
            c.text(240, 131, AstralLocalization.tr(app.locale, btnKey), 0xFFFFFFFF, 1, 0.88f, true);
            return;
        }

        // Telegraphed enemy attack / AoE lines
        for (int i = 0; i < game.units.size(); i++) {
            Unit u = game.units.get(i);
            if (!u.hero && u.alive() && u.frozenTurns <= 0
                    && (u.intentType == AstralExpeditionGame.INTENT_ATTACK
                    || u.intentType == AstralExpeditionGame.INTENT_AOE)) {
                int[] from = tileCenter(u.gx, u.gy, game.world.getHeight(u.gx, u.gy), ox, oy);
                int[] to = tileCenter(u.intentTargetX, u.intentTargetY,
                        game.world.getHeight(u.intentTargetX, u.intentTargetY), ox, oy);
                int lineCol = u.intentType == AstralExpeditionGame.INTENT_AOE ? 0xDDFF8C24 : 0xCCFF6B57;
                c.dashedLine(from[0], from[1] - 12, to[0], to[1] - 8, lineCol, 3);
            }
        }

        // Floating combat & reaction callouts
        for (int i = 0; i < game.floaters.size(); i++) {
            FloatingText ft = game.floaters.get(i);
            int[] p = tileCenter(ft.gx, ft.gy, game.world.getHeight(ft.gx, ft.gy), ox, oy);
            int rise = Math.round((2.0f - Math.min(2.0f, ft.life)) * 10f);
            c.text(p[0], p[1] - 26 - rise, ft.text, ft.argb, 1, 0.85f, true);
        }

        // Left Hero Party Cards (3 cards at x=6, y=28 + i*48, w=102, h=44)
        int heroSlot = 0;
        for (int i = 0; i < game.units.size() && heroSlot < 3; i++) {
            Unit u = game.units.get(i);
            if (!u.hero) continue;
            int hy = 28 + heroSlot * 48;
            boolean sel = (i == game.selectedHeroIndex && u.alive());
            boolean hov = app.hoverX >= 6 && app.hoverX < 108 && app.hoverY >= hy && app.hoverY < hy + 44;
            int bgTop = !u.alive() ? 0xCC12121A : (sel ? 0xEE23355A : (hov ? 0xEE1A2847 : 0xE6141C32));
            c.brassPanel(6, hy, 102, 44, bgTop, 0xE60B1020, sel);
            c.blitSprite(sheet, u.spriteX, u.spriteY, 10, hy + 6, 16, u.alive() ? 1.0f : 0.35f);
            c.text(29, hy + 4, AstralLocalization.tr(app.locale, u.nameKey),
                    sel ? 0xFFFFFFFF : (u.alive() ? 0xFFFFF0B3 : 0xFF7B8499), 0, 0.8f, true);
            String hpStr = u.hp + "/" + u.maxHp + (u.shield > 0 ? "+" + u.shield : "");
            c.text(104, hy + 4, hpStr, u.shield > 0 ? 0xFF73C9FF : 0xFFFFFFFF, 2, 0.68f, true);

            // HP bar
            c.fillRect(29, hy + 17, 73, 5, 0xFF0A0E18);
            int fillW = Math.round(71 * Math.max(0f, u.hp / (float) Math.max(1, u.maxHp)));
            c.fillRect(30, hy + 18, fillW, 3, u.hp > u.maxHp / 2 ? 0xFF64BD65 : 0xFFFF8C24);

            // Ult charge bar (0..100%)
            boolean ultReady = u.alive() && u.ultCharge >= 100;
            c.fillRect(29, hy + 25, 73, 5, 0xFF0A0E18);
            int ultW = Math.round(71 * (Math.min(100, u.ultCharge) / 100f));
            int ultCol = ultReady
                    ? (Math.sin(t * 7f) > 0 ? 0xFFFFF0B3 : 0xFFFFE670)
                    : 0xFF43CBE0;
            c.fillRect(30, hy + 26, ultW, 3, ultCol);
            c.text(29, hy + 32, ultReady ? "ULT!" : (u.ultCharge + "%"),
                    ultReady ? 0xFFFFF0B3 : 0xFF9EB3D9, 0, 0.62f, false);

            // Compact hero status icons on right of bottom row
            int sx = 92;
            if (u.burnTurns > 0) {
                c.blitSprite(sheet, 11, 7, sx, hy + 31, 9);
                sx -= 10;
            }
            if (u.frozenTurns > 0 || u.frostStacks > 0) {
                c.blitSprite(sheet, 12, 7, sx, hy + 31, 9);
                sx -= 10;
            }
            if (u.poisonStacks > 0) {
                c.blitSprite(sheet, 13, 7, sx, hy + 31, 9);
                sx -= 10;
            }
            if (u.rootTurns > 0) {
                c.disc(sx + 4, hy + 35, 3, 0xFF64BD65);
                sx -= 8;
            }
            if (u.vulnerableTurns > 0) {
                c.disc(sx + 4, hy + 35, 3, 0xFFB88CFF);
            }
            heroSlot++;
        }

        // Left bottom slot (6, 172, 102, 20/22): Squad switcher on Node 0 Turn 1 OR Active Relics strip
        if (app.canSwitchSquadInBattle()) {
            boolean sqHov = app.hoverX >= 6 && app.hoverX < 108 && app.hoverY >= 172 && app.hoverY < 192;
            c.brassPanel(6, 172, 102, 20, sqHov ? 0xFF284266 : 0xE617223B, 0xE60D1324, sqHov);
            c.text(57, 178, AstralLocalization.tr(app.locale, "hud.squad"), 0xFFFFF0B3, 1, 0.72f, true);
        } else if (!game.activeRelics.isEmpty()) {
            c.brassPanel(6, 172, 102, 22, 0xE6141C32, 0xE60B1020, false);
            int show = Math.min(6, game.activeRelics.size());
            for (int i = 0; i < show; i++) {
                Relic r = game.activeRelics.get(i);
                int rx = 9 + i * 16;
                if (i == app.hoveredRelicIndex) {
                    c.glowDisc(rx + 7, 183, 9, r.accentArgb, 95);
                }
                c.blitSprite(sheet, r.iconCellX, r.iconCellY, rx, 176, 14);
            }
        }

        // Right Tactical Command Dock (372, 28, 102, 54)
        c.brassPanel(372, 28, 102, 54, 0xE6141C32, 0xE60B1020, false);
        c.text(378, 33, AstralLocalization.tr(app.locale, "hud.turn") + " " + game.turn, 0xFFE5C372, 0, 0.76f, true);
        c.blitSprite(sheet, 14, 7, 434, 32, 10);
        c.text(468, 33, String.valueOf(game.starShards), 0xFFFFE670, 2, 0.76f, true);

        // Energy Orbs (dynamically spaced for 4 or 5+ AP)
        int maxOrbs = Math.max(1, game.maxEnergy);
        int orbSpan = Math.min(18, 86 / maxOrbs);
        int orbStart = 423 - ((maxOrbs - 1) * orbSpan) / 2;
        for (int i = 0; i < maxOrbs; i++) {
            int orbX = orbStart + i * orbSpan;
            if (i < game.energy) {
                c.glowDisc(orbX, 54, 7, 0x43CBE0, 90);
                c.disc(orbX, 54, 4, 0xFF43CBE0);
                c.disc(orbX, 54, 2, 0xFFB5FFFF);
            } else {
                c.disc(orbX, 54, 4, 0xFF1D2742);
                c.ring(orbX, 54, 4, 1, 0xFF5B4118);
            }
        }
        c.text(378, 67, AstralLocalization.tr(app.locale, "hud.energy") + " " + game.energy + "/" + game.maxEnergy,
                0xFFB5FFFF, 0, 0.68f, true);
        c.text(468, 67, game.getDrawPileSize() + "/" + game.getDiscardPileSize(),
                0xFF9EB3D9, 2, 0.68f, false);

        // [MOVE] button (372, 86, 49, 22)
        boolean mvHov = app.hoverX >= 372 && app.hoverX < 421 && app.hoverY >= 86 && app.hoverY < 108;
        boolean mvActive = game.moveMode;
        c.brassPanel(372, 86, 49, 22, mvActive ? 0xFF1C4F66 : (mvHov ? 0xFF243A5E : 0xFF152038), 0xFF0C1222, mvActive || mvHov);
        String mvLabel = AstralLocalization.tr(app.locale, "hud.move") + " " + game.getMoveCost();
        c.text(396, 93, mvLabel, mvActive ? 0xFFB5FFFF : 0xFF73C9FF, 1, 0.7f, true);

        // [ULT] button (425, 86, 49, 22)
        boolean ultReady = game.canCastSelectedHeroUltimate();
        boolean ultHov = app.hoverX >= 425 && app.hoverX < 474 && app.hoverY >= 86 && app.hoverY < 108;
        if (ultReady) {
            c.glowDisc(449, 97, 18, 0xFFE670, 75);
        }
        c.brassPanel(425, 86, 49, 22, ultReady ? 0xFF5A3F16 : (ultHov ? 0xFF242D45 : 0xFF141929), 0xFF0C101E, ultReady || ultHov);
        Unit selHero = game.getSelectedHero();
        String ultBtnLabel = ultReady
                ? AstralLocalization.tr(app.locale, "hud.ult")
                : ((selHero != null ? selHero.ultCharge : 0) + "%");
        c.text(449, 93, ultBtnLabel, ultReady ? 0xFFFFF0B3 : 0xFF7B8499, 1, 0.7f, true);

        // [END TURN] button (372, 112, 102, 22)
        boolean etHov = app.hoverX >= 372 && app.hoverX < 474 && app.hoverY >= 112 && app.hoverY < 134;
        c.brassPanel(372, 112, 102, 22, etHov ? 0xFF4E2A1A : 0xFF2E1A16, 0xFF1A0F12, etHov);
        c.text(423, 119, AstralLocalization.tr(app.locale, "hud.end_turn"), etHov ? 0xFFFFF0B3 : 0xFFFF8C24, 1, 0.8f, true);

        // Right Passive / Tactical Info Panel (372, 138, 102, 54)
        c.brassPanel(372, 138, 102, 54, 0xDD11182B, 0xDD0A0F1D, false);
        if (selHero != null) {
            HeroDef hd = AstralExpeditionGame.findHeroDef(selHero.id);
            if (hd != null) {
                c.text(377, 143, AstralLocalization.tr(app.locale, hd.ultKey), 0xFFFFF0B3, 0, 0.7f, true);
                drawWrappedLine(c, 377, 155, AstralLocalization.tr(app.locale, hd.passiveKey), 0xFFB5C7E6, 0.62f, 23, 2, 10);
            }
        }
        // Boss phase 2 indicator or high ground note
        boolean bossP2 = false;
        for (int i = 0; i < game.units.size(); i++) {
            Unit u = game.units.get(i);
            if (!u.hero && u.alive() && "boss".equals(u.id) && u.bossPhase >= 2) {
                bossP2 = true;
                break;
            }
        }
        if (bossP2) {
            c.text(423, 180, AstralLocalization.tr(app.locale, "hud.phase2"), 0xFFFF8C24, 1, 0.64f, true);
        } else {
            c.text(423, 180, AstralLocalization.tr(app.locale, "hud.high_ground"), 0xFFE5C372, 1, 0.6f, false);
        }

        // Bottom hover-lift card fan
        renderExpeditionHand(app, c);

        // Relic hover tooltip anchored cleanly to the right of the Relic strip (zero overlap with hero cards)
        if (app.hoveredRelicIndex >= 0 && app.hoveredRelicIndex < game.activeRelics.size()) {
            Relic r = game.activeRelics.get(app.hoveredRelicIndex);
            c.brassPanel(114, 164, 168, 32, 0xF415203B, 0xF40B1020, true);
            c.blitSprite(sheet, r.iconCellX, r.iconCellY, 118, 172, 16);
            c.text(138, 168, AstralLocalization.tr(app.locale, r.nameKey), r.accentArgb, 0, 0.78f, true);
            c.text(138, 180, AstralLocalization.tr(app.locale, r.descKey), 0xFFD7E6FF, 0, 0.64f, false);
        }
    }

    private void renderExpeditionHand(AstralSandboxApp app, AstralPixelCanvas c) {
        AstralExpeditionGame game = app.expedition;
        int count = game.hand.size();
        if (count == 0) {
            return;
        }
        int cardW = count <= 6 ? 68 : (count == 7 ? 60 : 54);
        int cardH = 56;
        int gap = count <= 6 ? 6 : 4;
        int totalW = count * cardW + Math.max(0, count - 1) * gap;
        int startX = (W - totalW) / 2;

        // Hovered card description bar above card fan
        if (app.hoveredCardIndex >= 0 && app.hoveredCardIndex < count
                && game.rewardOverlay == RewardOverlay.NONE && !game.victory && !game.defeat) {
            Card hc = game.hand.get(app.hoveredCardIndex);
            c.brassPanel(130, 184, 220, 15, 0xEE131C34, 0xEE0B1020, false);
            c.text(240, 188, AstralLocalization.tr(app.locale, hc.descKey), 0xFFD7E6FF, 1, 0.68f, false);
        }

        for (int i = 0; i < count; i++) {
            Card card = game.hand.get(i);
            int cx = startX + i * (cardW + gap);
            boolean sel = (!game.moveMode && i == game.selectedCardIndex);
            boolean hov = (i == app.hoveredCardIndex);
            int lift = sel ? -10 : (hov ? -5 : 0);
            int cy = 208 + lift;
            int accent = elementColor(card.element);
            boolean affordable = card.cost <= game.energy;
            if (sel) {
                c.glowDisc(cx + cardW / 2, cy + 20, 28, accent, 64);
            }
            int bgTop = affordable ? (card.upgraded ? 0xFF283455 : 0xFF1D2847) : 0xFF141826;
            c.brassPanel(cx, cy, cardW, cardH, bgTop, 0xFF0E1424, sel || hov || card.upgraded);
            c.fillRect(cx + 2, cy + 2, cardW - 4, 3, card.upgraded ? 0xFFFFE670 : accent);

            // Cost crystal
            c.disc(cx + 10, cy + 12, 6, affordable ? 0xFF18748B : 0xFF2A3142);
            c.ring(cx + 10, cy + 12, 6, 1, 0xFFE5C372);
            c.text(cx + 10, cy + 8, String.valueOf(card.cost), 0xFFFFFFFF, 1, 0.78f, true);

            // Icon
            c.blitSprite(sheet, card.iconCellX, card.iconCellY, cx + cardW / 2 - 8, cy + 8, 16);

            // Label + tactical stat badge
            String label = AstralLocalization.tr(app.locale, card.nameKey) + (card.upgraded ? "+" : "");
            c.text(cx + cardW / 2, cy + 28, label,
                    card.upgraded ? 0xFFFFE670 : (affordable ? 0xFFFFF0B3 : 0xFF8892AA), 1, 0.72f, true);
            c.text(cx + cardW / 2, cy + 41, compactCardStat(card), accent, 1, 0.64f, false);
        }
    }

    private static String compactCardStat(Card card) {
        if (card.isStructureCard()) {
            return "BLD " + card.power;
        }
        if (card.allyTarget) {
            String base = (card.element == AstralExpeditionGame.Element.FROST
                    || card.element == AstralExpeditionGame.Element.VOID) ? "SHD " : "HP ";
            return "+" + card.power + " " + base.trim() + (card.drawCount > 0 ? " +" + card.drawCount + "C" : "");
        }
        String tag = card.aoe ? " AOE"
                : (card.trueDamage ? " TRU"
                : (card.knockback ? " >>"
                : (card.poisonApply > 0 ? " PSN"
                : (card.frostApply > 0 ? " FRZ"
                : (card.rootApply > 0 ? " ROT" : "")))));
        return "DMG " + card.power + tag;
    }

    private void renderRewardOverlay(AstralSandboxApp app, AstralPixelCanvas c, float t) {
        AstralExpeditionGame game = app.expedition;
        c.fillRect(0, TOP_BAR_H, W, H - TOP_BAR_H, 0xCC070B18);
        c.brassPanel(44, 34, 392, 218, 0xF517223B, 0xF50B1020, true);

        RewardOverlay ov = game.rewardOverlay;
        if (ov == RewardOverlay.CARD_DRAFT) {
            c.text(240, 44, AstralLocalization.tr(app.locale, "overlay.draft.title"), 0xFFFFF0B3, 1, 1.0f, true);
            for (int i = 0; i < game.draftChoices.size(); i++) {
                Card card = game.draftChoices.get(i);
                int cx = 64 + i * 122;
                boolean hov = app.hoverX >= cx && app.hoverX < cx + 108 && app.hoverY >= 68 && app.hoverY < 202;
                int accent = elementColor(card.element);
                c.brassPanel(cx, 68, 108, 134, hov ? 0xFF283C64 : 0xFF1A2542, 0xFF0E1426, hov);
                c.fillRect(cx + 2, 70, 104, 4, accent);
                c.disc(cx + 16, 86, 7, 0xFF18748B);
                c.ring(cx + 16, 86, 7, 1, 0xFFE5C372);
                c.text(cx + 16, 82, String.valueOf(card.cost), 0xFFFFFFFF, 1, 0.8f, true);
                c.blitSprite(sheet, card.iconCellX, card.iconCellY, cx + 42, 82, 24);
                c.text(cx + 54, 114, AstralLocalization.tr(app.locale, card.nameKey), 0xFFFFF0B3, 1, 0.85f, true);
                c.text(cx + 54, 130, compactCardStat(card), accent, 1, 0.74f, true);
                drawWrappedLine(c, cx + 8, 148, AstralLocalization.tr(app.locale, card.descKey), 0xFFC5D5F2, 0.65f, 22, 3, 10);
            }
            boolean skHov = app.hoverX >= 174 && app.hoverX < 306 && app.hoverY >= 214 && app.hoverY < 238;
            c.brassPanel(174, 214, 132, 24, skHov ? 0xFF2C446B : 0xFF18223A, 0xFF0F1526, skHov);
            c.text(240, 222, AstralLocalization.tr(app.locale, "overlay.draft.skip"), 0xFFFFE670, 1, 0.78f, true);
        } else if (ov == RewardOverlay.RELIC_PICK) {
            c.text(240, 44, AstralLocalization.tr(app.locale, "overlay.relic.title"), 0xFFFFF0B3, 1, 1.0f, true);
            for (int i = 0; i < game.relicChoices.size(); i++) {
                Relic r = game.relicChoices.get(i);
                int rx = 64 + i * 122;
                boolean hov = app.hoverX >= rx && app.hoverX < rx + 108 && app.hoverY >= 68 && app.hoverY < 202;
                c.brassPanel(rx, 68, 108, 134, hov ? 0xFF2B3B5E : 0xFF1A2542, 0xFF0E1426, hov);
                c.fillRect(rx + 2, 70, 104, 4, r.accentArgb);
                c.glowDisc(rx + 54, 98, 22, r.accentArgb, hov ? 95 : 55);
                c.blitSprite(sheet, r.iconCellX, r.iconCellY, rx + 42, 86, 24);
                c.text(rx + 54, 120, AstralLocalization.tr(app.locale, r.nameKey), r.accentArgb, 1, 0.85f, true);
                drawWrappedLine(c, rx + 8, 140, AstralLocalization.tr(app.locale, r.descKey), 0xFFD7E6FF, 0.66f, 22, 3, 10);
            }
            boolean lvHov = app.hoverX >= 190 && app.hoverX < 290 && app.hoverY >= 214 && app.hoverY < 238;
            c.brassPanel(190, 214, 100, 24, lvHov ? 0xFF2C446B : 0xFF18223A, 0xFF0F1526, lvHov);
            c.text(240, 222, AstralLocalization.tr(app.locale, "overlay.relic.skip"), 0xFFB5C7E6, 1, 0.78f, true);
        } else if (ov == RewardOverlay.SHOP) {
            c.text(176, 44, AstralLocalization.tr(app.locale, "overlay.shop.title"), 0xFFFFF0B3, 1, 0.98f, true);
            c.blitSprite(sheet, 14, 7, 356, 43, 12);
            c.text(372, 45, String.valueOf(game.starShards), 0xFFFFE670, 0, 0.88f, true);
            for (int i = 0; i < game.shopItems.size(); i++) {
                ShopItem item = game.shopItems.get(i);
                int col = i % 3;
                int row = i / 3;
                int sx = 62 + col * 122;
                int sy = 64 + row * 72;
                boolean upgradeBlocked = item.kind == ShopItem.Kind.UPGRADE && game.countUpgradeableCardsInDeck() == 0;
                boolean canBuy = !item.sold && !upgradeBlocked && game.starShards >= item.cost;
                boolean hov = canBuy && app.hoverX >= sx && app.hoverX < sx + 112 && app.hoverY >= sy && app.hoverY < sy + 64;
                c.brassPanel(sx, sy, 112, 64, (item.sold || upgradeBlocked) ? 0xFF111522 : (hov ? 0xFF283F66 : 0xFF1A2540), 0xFF0E1426, hov);
                c.blitSprite(sheet, item.iconCellX, item.iconCellY, sx + 8, sy + 12, 16, (item.sold || upgradeBlocked) ? 0.35f : 1.0f);
                c.text(sx + 28, sy + 10, AstralLocalization.tr(app.locale, item.labelKey),
                        (item.sold || upgradeBlocked) ? 0xFF6B7488 : 0xFFFFF0B3, 0, 0.74f, true);
                if (item.sold) {
                    c.text(sx + 56, sy + 42, AstralLocalization.tr(app.locale, "overlay.shop.sold"), 0xFF7B8499, 1, 0.72f, false);
                } else {
                    c.blitSprite(sheet, 14, 7, sx + 32, sy + 41, 10);
                    c.text(sx + 46, sy + 42, String.valueOf(item.cost),
                            canBuy ? 0xFFFFE670 : 0xFFFF6B57, 0, 0.78f, true);
                }
            }
            boolean dpHov = app.hoverX >= 180 && app.hoverX < 300 && app.hoverY >= 214 && app.hoverY < 238;
            c.brassPanel(180, 214, 120, 24, dpHov ? 0xFF2C446B : 0xFF18223A, 0xFF0F1526, dpHov);
            c.text(240, 222, AstralLocalization.tr(app.locale, "overlay.shop.leave"), 0xFFB5FFFF, 1, 0.78f, true);
        } else if (ov == RewardOverlay.EVENT) {
            c.text(240, 46, AstralLocalization.tr(app.locale, game.eventTitleKey), 0xFFFFF0B3, 1, 1.05f, true);
            c.text(240, 74, AstralLocalization.tr(app.locale, game.eventDescKey), 0xFFD7E6FF, 1, 0.8f, false);
            boolean o0Hov = app.hoverX >= 76 && app.hoverX < 404 && app.hoverY >= 108 && app.hoverY < 150;
            c.brassPanel(76, 108, 328, 42, o0Hov ? 0xFF332650 : 0xFF1E1A38, 0xFF110F22, o0Hov);
            c.text(240, 124, AstralLocalization.tr(app.locale, game.eventOpt0Key), 0xFFFFE670, 1, 0.82f, true);

            boolean o1Hov = app.hoverX >= 76 && app.hoverX < 404 && app.hoverY >= 162 && app.hoverY < 204;
            c.brassPanel(76, 162, 328, 42, o1Hov ? 0xFF22425C : 0xFF17273C, 0xFF0E1624, o1Hov);
            c.text(240, 178, AstralLocalization.tr(app.locale, game.eventOpt1Key), 0xFFB5FFFF, 1, 0.82f, true);
        } else if (ov == RewardOverlay.REST_CHOICE) {
            c.text(240, 46, AstralLocalization.tr(app.locale, "overlay.rest.title"), 0xFFB5EB8D, 1, 1.05f, true);
            boolean r0Hov = app.hoverX >= 76 && app.hoverX < 228 && app.hoverY >= 86 && app.hoverY < 208;
            c.brassPanel(76, 86, 152, 122, r0Hov ? 0xFF224A38 : 0xFF152E28, 0xFF0C1A18, r0Hov);
            c.glowDisc(152, 122, 22, 0x64BD65, 65);
            c.blitSprite(sheet, 1, 6, 140, 110, 24);
            c.text(152, 144, AstralLocalization.tr(app.locale, "overlay.rest.heal"), 0xFFB5EB8D, 1, 0.88f, true);
            c.text(152, 166, AstralLocalization.tr(app.locale, "overlay.rest.heal_desc"), 0xFFD7E6FF, 1, 0.68f, false);

            boolean r1Hov = app.hoverX >= 252 && app.hoverX < 404 && app.hoverY >= 86 && app.hoverY < 208;
            c.brassPanel(252, 86, 152, 122, r1Hov ? 0xFF4D3418 : 0xFF2B1E14, 0xFF18110D, r1Hov);
            c.glowDisc(328, 122, 22, 0xFFE670, 65);
            c.blitSprite(sheet, 15, 2, 316, 110, 24);
            c.text(328, 144, AstralLocalization.tr(app.locale, "overlay.rest.forge"), 0xFFFFE670, 1, 0.88f, true);
            c.text(328, 166, AstralLocalization.tr(app.locale, "overlay.rest.forge_desc"), 0xFFD7E6FF, 1, 0.68f, false);
        }
    }

    // =========================================================================
    // Mode 1 Map: 10-Node Shattered Realms Tree Constellation
    // =========================================================================

    private void renderConstellationMap(AstralSandboxApp app, AstralPixelCanvas c, float t) {
        AstralExpeditionGame game = app.expedition;
        c.text(240, 32, AstralLocalization.tr(app.locale, "map.title"), 0xFFFFF0B3, 1, 1.18f, true);

        // Top-right run summary pill (shards & relics count)
        c.brassPanel(360, 28, 112, 18, 0xE6141C32, 0xE60B1020, false);
        c.blitSprite(sheet, 14, 7, 366, 32, 10);
        c.text(379, 33, String.valueOf(game.starShards), 0xFFFFE670, 0, 0.74f, true);
        c.blitSprite(sheet, 0, 7, 418, 32, 10);
        c.text(431, 33, String.valueOf(game.activeRelics.size()), 0xFFB5FFFF, 0, 0.74f, true);

        // Glowing golden constellation links
        for (int i = 0; i < game.constellation.size(); i++) {
            ConstellationNode n = game.constellation.get(i);
            for (int j = 0; j < n.next.length; j++) {
                ConstellationNode dst = game.constellation.get(n.next[j]);
                int col = n.cleared ? 0xFFE5C372 : 0xFF4B5B82;
                c.line(n.nx, n.ny, dst.nx, dst.ny, col);
                c.line(n.nx, n.ny + 1, dst.nx, dst.ny + 1, n.cleared ? 0x8843CBE0 : 0x4435486E);
            }
        }

        // 10 Star Nodes across 5 tiers
        for (int i = 0; i < game.constellation.size(); i++) {
            ConstellationNode n = game.constellation.get(i);
            boolean avail = game.canEnterNode(n.index);
            boolean hov = Math.hypot(app.hoverX - n.nx, app.hoverY - n.ny) <= 18;
            int rgb = nodeColor(n.type);
            if (avail || hov) {
                c.glowDisc(n.nx, n.ny, 20 + Math.round((float) Math.sin(t * 4f) * 3f), rgb, avail ? 105 : 65);
            }
            c.disc(n.nx, n.ny, 13, n.cleared ? 0xFF283552 : 0xFF141B30);
            c.ring(n.nx, n.ny, 13, 2, n.cleared ? 0xFF64BD65 : (avail ? 0xFFFFF0B3 : 0xFF5B4118));
            int[] icon = nodeIcon(n.type);
            c.blitSprite(sheet, icon[0], icon[1], n.nx - 8, n.ny - 8, 16);
            c.text(n.nx, n.ny + 17, AstralLocalization.tr(app.locale, nodeLabelKey(n.type)),
                    avail ? 0xFFFFF0B3 : 0xFF9EB3D9, 1, 0.72f, true);
        }

        c.text(240, 254, AstralLocalization.tr(app.locale, "map.hint"), 0xFF9EB3D9, 1, 0.74f, false);
    }

    private static int nodeColor(NodeType type) {
        switch (type) {
            case BOSS: return 0xFFFF6B35;
            case ELITE: return 0xFFFF8C24;
            case REST: return 0xFF64BD65;
            case RELIC: return 0xFFFFF0B3;
            case SHOP: return 0xFFFFE670;
            case EVENT: return 0xFF9D5EFF;
            default: return 0xFF43CBE0;
        }
    }

    private static int[] nodeIcon(NodeType type) {
        switch (type) {
            case BOSS: return new int[]{6, 1};
            case ELITE: return new int[]{3, 5};
            case REST: return new int[]{1, 6};
            case RELIC: return new int[]{0, 7};
            case SHOP: return new int[]{14, 7};
            case EVENT: return new int[]{7, 6};
            default: return new int[]{8, 3};
        }
    }

    private static String nodeLabelKey(NodeType type) {
        switch (type) {
            case BOSS: return "map.boss";
            case ELITE: return "map.elite";
            case REST: return "map.rest";
            case RELIC: return "map.relic";
            case SHOP: return "map.shop";
            case EVENT: return "map.event";
            default: return "map.battle";
        }
    }

    // =========================================================================
    // Mode 2: God Sandbox 2.0 (Living Agents, Structures, Cataclysms, Blueprints)
    // =========================================================================

    private void renderGodSandbox(AstralSandboxApp app, AstralPixelCanvas c, float t, int shakeX, int shakeY) {
        AstralGodSandbox sb = app.sandbox;
        int ox = isoOriginX(2) + shakeX;
        int oy = isoOriginY(2) + shakeY;

        // Solar Eclipse twilight sky wash & corona behind island
        if (sb.eclipseTimer > 0f) {
            c.fillRect(0, TOP_BAR_H, W, H - TOP_BAR_H, 0x4410082B);
            c.glowDisc(240, 108, 74, 0x9D5EFF, 85);
            c.disc(240, 108, 22, 0xFF0A0718);
            c.ring(240, 108, 24, 2.2f, 0xFFE2C4FF);
        }

        drawFloatingIsland(c, sb.world, ox, oy, t, app.hoveredTile, null, sb, null, true);

        // Top-center Cataclysm Banner when active
        if (sb.cataclysmBannerTimer > 0f && sb.lastCataclysm != null) {
            c.brassPanel(162, 28, 156, 18, 0xEE221A3A, 0xEE110D20, true);
            c.blitSprite(sheet, sb.lastCataclysm.iconX, sb.lastCataclysm.iconY, 168, 30, 14);
            c.text(244, 33, AstralLocalization.tr(app.locale, sb.lastCataclysm.nameKey),
                    sb.lastCataclysm.accentArgb, 1, 0.8f, true);
        }

        // Left Telemetry & Controls Panel (6, 28, 112, 92)
        c.brassPanel(6, 28, 112, 92, 0xE6141C32, 0xE60B1020, false);
        String pKey = "preset." + AstralWorldState.PRESET_NAMES[sb.world.getPresetIndex()];
        boolean hasBiome = sb.world.getBiomeId() > AstralWorldState.BIOME_NONE;
        c.text(11, 33, AstralLocalization.tr(app.locale, pKey), 0xFFFFF0B3, 0, hasBiome ? 0.68f : 0.78f, true);
        if (hasBiome) {
            c.blitSprite(sheet, 15, 7, 106, 32, 9);
            c.text(104, 34, AstralLocalization.tr(app.locale, "biome." + sb.world.getBiomeId()),
                    0xFFB5EB8D, 2, 0.56f, false);
        }
        String eraKey = sb.getEraKey();
        c.fillRect(11, 46, 102, 13, 0xAA1E2B4A);
        c.text(62, 49, AstralLocalization.tr(app.locale, eraKey), eraColor(eraKey), 1, 0.7f, true);

        c.text(12, 64, AstralLocalization.tr(app.locale, "sandbox.agents") + ": " + sb.agentCount + "/" + SandboxAgents.MAX_AGENTS,
                0xFF73C9FF, 0, 0.68f, false);
        c.text(12, 76, AstralLocalization.tr(app.locale, "sandbox.structs") + ": " + sb.structureCount
                + "  " + AstralLocalization.tr(app.locale, "sandbox.pop") + ": " + sb.countFactions(),
                0xFFB5EB8D, 0, 0.66f, false);
        c.text(12, 88, AstralLocalization.tr(app.locale, "sandbox.reactions") + ": " + sb.reactionCount + "  T:" + sb.totalTicks,
                0xFFE5C372, 0, 0.66f, false);

        if (app.sandboxNoticeKey != null && t < app.sandboxNoticeUntil) {
            c.text(62, 104, AstralLocalization.tr(app.locale, app.sandboxNoticeKey), 0xFFFFE670, 1, 0.68f, true);
        } else {
            c.text(12, 104, AstralLocalization.tr(app.locale, "sandbox.rain") + ": " + sb.clouds.size(),
                    0xFF9EB3D9, 0, 0.66f, false);
        }

        // Left Buttons: [PRESET], [SAVE], [LOAD], [STRUCT]
        boolean prHov = app.hoverX >= 6 && app.hoverX < 118 && app.hoverY >= 124 && app.hoverY < 143;
        c.brassPanel(6, 124, 112, 19, prHov ? 0xFF284266 : 0xFF1A2842, 0xFF10182B, prHov);
        c.text(62, 130, AstralLocalization.tr(app.locale, "sandbox.reset"), 0xFFFFF0B3, 1, 0.74f, true);

        boolean svHov = app.hoverX >= 6 && app.hoverX < 60 && app.hoverY >= 147 && app.hoverY < 166;
        c.brassPanel(6, 147, 54, 19, svHov ? 0xFF2B4A5E : 0xFF16243B, 0xFF0E1526, svHov);
        c.text(33, 153, AstralLocalization.tr(app.locale, "sandbox.save_bp"), 0xFFB5FFFF, 1, 0.7f, true);

        boolean ldHov = app.hoverX >= 64 && app.hoverX < 118 && app.hoverY >= 147 && app.hoverY < 166;
        c.brassPanel(64, 147, 54, 19, ldHov ? 0xFF2B4A5E : 0xFF16243B, 0xFF0E1526, ldHov);
        c.text(91, 153, AstralLocalization.tr(app.locale, "sandbox.load_bp"),
                sb.hasBlueprint() ? 0xFFFFE670 : 0xFF7B8499, 1, 0.7f, true);

        boolean stActive = sb.activeStructureBrush != AstralWorldState.STRUCTURE_NONE;
        boolean stHov = app.hoverX >= 6 && app.hoverX < 118 && app.hoverY >= 170 && app.hoverY < 189;
        c.brassPanel(6, 170, 112, 19, stActive ? 0xFF2E4E6E : (stHov ? 0xFF243A5E : 0xFF16243B), 0xFF0E1526, stActive || stHov);
        if (stActive) {
            c.blitSprite(sheet, AstralGodSandbox.structureIconX(sb.activeStructureBrush), 6, 10, 172, 14);
        }
        String stLabel = AstralLocalization.tr(app.locale, "sandbox.struct_brush") + ": "
                + AstralLocalization.tr(app.locale, STRUCT_KEYS[sb.activeStructureBrush]);
        c.text(stActive ? 68 : 62, 176, stLabel, stActive ? 0xFFFFF0B3 : 0xFFB8C7E6, 1, 0.68f, true);

        // Right Speed Controls (363 + i*28, 28, 26, 24)
        int[] speeds = {0, 1, 3, -1};
        int[] sIcons = {12, 11, 13, 14};
        for (int i = 0; i < 4; i++) {
            int bx = 363 + i * 28;
            boolean active = (speeds[i] == sb.speed);
            boolean hov = app.hoverX >= bx && app.hoverX < bx + 26 && app.hoverY >= 28 && app.hoverY < 52;
            c.brassPanel(bx, 28, 26, 24, active ? 0xFF2D4C6E : 0xFF141C32, 0xFF0B1020, active || hov);
            c.blitSprite(sheet, sIcons[i], 3, bx + 5, 32, 16);
        }

        // Right Miracles / Cataclysms Panel (367, 76 + i*25, 102, 22)
        c.text(418, 61, AstralLocalization.tr(app.locale, "sandbox.miracles"), 0xFFE5C372, 1, 0.74f, true);
        Cataclysm[] cats = Cataclysm.values();
        for (int i = 0; i < cats.length; i++) {
            Cataclysm cat = cats[i];
            int cy = 76 + i * 25;
            boolean hov = app.hoverX >= 367 && app.hoverX < 469 && app.hoverY >= cy && app.hoverY < cy + 22;
            c.brassPanel(367, cy, 102, 22, hov ? 0xFF2B355B : 0xE6151E36, 0xE60B1020, hov);
            c.fillRect(369, cy + 2, 3, 18, cat.accentArgb);
            c.blitSprite(sheet, cat.iconX, cat.iconY, 375, cy + 3, 16);
            c.text(395, cy + 7, AstralLocalization.tr(app.locale, cat.nameKey),
                    hov ? 0xFFFFFFFF : 0xFFFFF0B3, 0, 0.72f, true);
        }

        // Bottom 12-Brush Palette Dock + Hover Tooltip
        Brush[] brushes = Brush.values();
        int bw = 36;
        int gap = 2;
        int totalW = brushes.length * bw + (brushes.length - 1) * gap;
        int sx = (W - totalW) / 2;
        int sy = 216;
        if (app.hoveredBrushIndex >= 0 && app.hoveredBrushIndex < brushes.length) {
            Brush hb = brushes[app.hoveredBrushIndex];
            c.brassPanel(132, 192, 216, 16, 0xEE131C34, 0xEE0B1020, false);
            c.text(240, 196, AstralLocalization.tr(app.locale, hb.nameKey + ".tip"), 0xFFD7E6FF, 1, 0.68f, false);
        }
        c.brassPanel(sx - 6, sy - 6, totalW + 12, 54, 0xEE11182B, 0xEE090E1C, false);
        for (int i = 0; i < brushes.length; i++) {
            Brush b = brushes[i];
            int bx = sx + i * (bw + gap);
            boolean sel = (!stActive && b == sb.activeBrush);
            boolean hov = (i == app.hoveredBrushIndex);
            int lift = sel ? -4 : (hov ? -2 : 0);
            c.brassPanel(bx, sy + lift, bw, 42, sel ? 0xFF2C486E : 0xFF19223B, 0xFF0F1528, sel || hov);
            c.blitSprite(sheet, b.iconX, b.iconY, bx + 10, sy + 5 + lift, 16);
            c.text(bx + bw / 2, sy + 26 + lift, AstralLocalization.tr(app.locale, b.nameKey),
                    sel ? 0xFFFFF0B3 : 0xFFB8C7E6, 1, 0.64f, false);
        }
    }

    private static int eraColor(String eraKey) {
        if ("era.inferno".equals(eraKey)) return 0xFFFF8C24;
        if ("era.frost".equals(eraKey)) return 0xFF73C9FF;
        if ("era.bloom".equals(eraKey)) return 0xFF64BD65;
        if ("era.eclipse".equals(eraKey)) return 0xFFB88CFF;
        if ("era.harmony".equals(eraKey)) return 0xFFFFE670;
        return 0xFF43CBE0;
    }

    // =========================================================================
    // Mode 3: Codex Reaction Theater & 8 Elemental Alchemy Trials
    // =========================================================================

    private void renderCodexAndTrials(AstralSandboxApp app, AstralPixelCanvas c, float t) {
        AstralReactionTheater theater = app.theater;

        // Top Sub-Tab Bar (y = 28..44)
        boolean t0Sel = !theater.isTrialsTab();
        boolean t0Hov = app.hoverX >= 92 && app.hoverX < 238 && app.hoverY >= 28 && app.hoverY < 44;
        c.brassPanel(92, 28, 146, 16, t0Sel ? 0xFF284266 : 0xFF141C32, 0xFF0C1224, t0Sel || t0Hov);
        c.text(165, 32, AstralLocalization.tr(app.locale, "codex.subtab_theater"),
                t0Sel ? 0xFFFFF0B3 : 0xFF9EB3D9, 1, 0.72f, true);

        boolean t1Sel = theater.isTrialsTab();
        boolean t1Hov = app.hoverX >= 242 && app.hoverX < 388 && app.hoverY >= 28 && app.hoverY < 44;
        c.brassPanel(242, 28, 146, 16, t1Sel ? 0xFF284266 : 0xFF141C32, 0xFF0C1224, t1Sel || t1Hov);
        String trialTabText = AstralLocalization.tr(app.locale, "codex.subtab_trials")
                + " ★" + theater.trials.getTotalStars() + "/" + AlchemyTrialEngine.MAX_TOTAL_STARS;
        c.text(315, 32, trialTabText, t1Sel ? 0xFFFFE670 : 0xFF9EB3D9, 1, 0.72f, true);

        if (t1Sel) {
            renderAlchemyTrials(app, c, t);
        } else {
            renderReactionTheater(app, c, t);
        }
    }

    private void renderReactionTheater(AstralSandboxApp app, AstralPixelCanvas c, float t) {
        AstralReactionTheater theater = app.theater;
        AstralWorldState stage = theater.buildStage(t);
        drawFloatingIsland(c, stage, isoOriginX(3, 0), isoOriginY(3, 0), t, null, null, null, null, false);

        // 5 interactive reaction pills under stage
        for (int i = 0; i < AstralReactionTheater.REACTIONS.length; i++) {
            ReactionDemo rd = AstralReactionTheater.REACTIONS[i];
            int bx = 14 + (i % 2) * 134;
            int by = 190 + (i / 2) * 23;
            int bw = (i == 4) ? 268 : 130;
            boolean sel = (i == theater.activeReaction);
            boolean hov = app.hoverX >= bx && app.hoverX < bx + bw && app.hoverY >= by && app.hoverY < by + 20;
            c.brassPanel(bx, by, bw, 20, sel ? 0xFF29486B : 0xFF141C32, 0xFF0C1224, sel || hov);
            c.blitSprite(sheet, rd.iconA, 2, bx + 4, by + 2, 16);
            c.blitSprite(sheet, rd.iconB, 2, bx + 19, by + 2, 16);
            c.text(bx + 38, by + 6, AstralLocalization.tr(app.locale, rd.labelKey),
                    sel ? 0xFFFFF0B3 : 0xFFC5D5F2, 0, 0.7f, true);
        }

        // Right-side official portal cards (preserving exact UTM links)
        for (int i = 0; i < AstralReactionTheater.PORTALS.length; i++) {
            PortalCard pc = AstralReactionTheater.PORTALS[i];
            int px = 294;
            int py = 56 + i * 37;
            int pw = 172;
            int ph = 31;
            boolean hov = app.hoverX >= px && app.hoverX < px + pw && app.hoverY >= py && app.hoverY < py + ph;
            c.brassPanel(px, py, pw, ph, hov ? 0xFF263B5E : 0xFF141C32, 0xFF0D1324, hov);
            c.fillRect(px + 2, py + 2, 3, ph - 4, pc.accentArgb);
            c.blitSprite(sheet, pc.iconX, pc.iconY, px + 10, py + 7, 16);
            c.text(px + 32, py + 7, AstralLocalization.tr(app.locale, pc.labelKey),
                    hov ? 0xFFFFFFFF : 0xFFFFF0B3, 0, 0.78f, true);
            c.text(px + 32, py + 18, shortHost(pc.url), pc.accentArgb, 0, 0.64f, false);
        }
        if (app.lastPortalNotice != null && t < app.portalNoticeUntil) {
            c.text(380, 248, app.lastPortalNotice, 0xFFB5EB8D, 1, 0.76f, true);
        }
    }

    private void renderAlchemyTrials(AstralSandboxApp app, AstralPixelCanvas c, float t) {
        AlchemyTrialEngine trials = app.theater.trials;
        int ox = isoOriginX(3, AstralReactionTheater.TAB_TRIALS);
        int oy = isoOriginY(3, AstralReactionTheater.TAB_TRIALS);

        drawFloatingIsland(c, trials.board, ox, oy, t, app.hoveredTile, null, null, trials, false);

        // Floating trial callouts (hidden while Solved/Failed modal covers the board)
        if (!trials.solved && !trials.failed) {
            for (int i = 0; i < trials.callouts.size(); i++) {
                TrialCallout tc = trials.callouts.get(i);
                int[] p = tileCenter(tc.gx, tc.gy, trials.board.getHeight(tc.gx, tc.gy), ox, oy);
                int rise = Math.round((1.5f - Math.min(1.5f, tc.life)) * 12f);
                c.text(p[0], p[1] - 24 - rise, tc.text, tc.argb, 1, 0.85f, true);
            }
        }

        // Bottom Tool Palette (12, 212, 300, 50)
        c.brassPanel(12, 212, 300, 50, 0xEE11182B, 0xEE090E1C, false);
        TrialTool[] tools = trials.getTools();
        int tw = 44;
        int gap = 5;
        int totalW = tools.length * tw + Math.max(0, tools.length - 1) * gap;
        int sx = 12 + (300 - totalW) / 2;
        for (int i = 0; i < tools.length; i++) {
            TrialTool tool = tools[i];
            int tx = sx + i * (tw + gap);
            boolean sel = (i == trials.selectedToolIndex);
            boolean hov = app.hoverX >= tx && app.hoverX < tx + tw && app.hoverY >= 216 && app.hoverY < 258;
            int lift = sel ? -3 : (hov ? -1 : 0);
            c.brassPanel(tx, 217 + lift, tw, 40, sel ? 0xFF284266 : 0xFF18223B, 0xFF0E1426, sel || hov);
            c.fillRect(tx + 2, 219 + lift, tw - 4, 2, tool.accentArgb);
            c.text(tx + 6, 222 + lift, String.valueOf(i + 1), 0xFF9EB3D9, 0, 0.62f, false);
            c.blitSprite(sheet, tool.iconX, tool.iconY, tx + 14, 223 + lift, 16);
            c.text(tx + tw / 2, 244 + lift, AstralLocalization.tr(app.locale, tool.nameKey),
                    sel ? 0xFFFFF0B3 : 0xFFC5D5F2, 1, 0.66f, true);
        }

        // Right Trial Control Panel (318, 48, 156, 214)
        c.brassPanel(318, 48, 156, 214, 0xE6141C32, 0xE60B1020, false);

        // 2x4 Trial Selector Grid (325 + (i%4)*36, 54 + (i/4)*33, 34, 29)
        for (int i = 0; i < AlchemyTrialEngine.TRIAL_COUNT; i++) {
            int bx = 325 + (i % 4) * 36;
            int by = 54 + (i / 4) * 33;
            boolean sel = (i == trials.currentTrialIndex);
            boolean hov = app.hoverX >= bx && app.hoverX < bx + 34 && app.hoverY >= by && app.hoverY < by + 29;
            int stars = trials.getBestStars(i);
            c.brassPanel(bx, by, 34, 29, sel ? 0xFF29486B : (stars > 0 ? 0xFF1C2D4A : 0xFF141B30), 0xFF0C1222, sel || hov);
            c.text(bx + 17, by + 4, String.valueOf(i + 1), sel ? 0xFFFFF0B3 : 0xFFFFFFFF, 1, 0.8f, true);
            // 3 crisp gold/grey mini star pips
            for (int s = 0; s < 3; s++) {
                int px = bx + 8 + s * 9;
                int py = by + 21;
                boolean lit = s < stars;
                c.disc(px, py, 2, lit ? 0xFFFFE670 : 0xFF3A445E);
                if (lit) {
                    c.blendPx(px, py - 2, 0xFFFFFFFF);
                }
            }
        }

        // Active Trial Details
        TrialDefinition def = trials.getCurrentTrial();
        c.text(326, 124, AstralLocalization.tr(app.locale, def.titleKey), 0xFFFFF0B3, 0, 0.84f, true);
        drawWrappedLine(c, 326, 137, AstralLocalization.tr(app.locale, def.descKey), 0xFFC5D5F2, 0.64f, 30, 3, 9);

        // Progress Bar
        c.text(326, 168, AstralLocalization.tr(app.locale, "trial.progress") + ": " + trials.getGoalProgressText(),
                0xFF73C9FF, 0, 0.72f, true);
        c.fillRect(326, 180, 140, 7, 0xFF0A0E18);
        float frac = trials.goalTarget > 0 ? Math.min(1f, trials.goalProgress / (float) trials.goalTarget) : 0f;
        c.fillRect(327, 181, Math.round(138 * frac), 5, trials.solved ? 0xFF64BD65 : 0xFF43CBE0);

        // Moves / Par telemetry
        String moveLine = AstralLocalization.tr(app.locale, "trial.moves") + " " + trials.movesUsed + "/" + def.maxMoves
                + " · " + AstralLocalization.tr(app.locale, "trial.par") + " " + def.parMoves;
        c.text(326, 194, moveLine, trials.movesUsed <= def.parMoves ? 0xFFFFE670 : 0xFFFF8C24, 0, 0.72f, true);

        // [UNDO] (324, 222, 70, 22) & [RESET] (398, 222, 70, 22)
        boolean unHov = app.hoverX >= 324 && app.hoverX < 394 && app.hoverY >= 222 && app.hoverY < 244;
        c.brassPanel(324, 222, 70, 22, unHov ? 0xFF284266 : 0xFF18223A, 0xFF0E1426, unHov && trials.canUndo());
        c.text(359, 229, AstralLocalization.tr(app.locale, "trial.undo"),
                trials.canUndo() ? 0xFFB5FFFF : 0xFF68738A, 1, 0.76f, true);

        boolean rsHov = app.hoverX >= 398 && app.hoverX < 468 && app.hoverY >= 222 && app.hoverY < 244;
        c.brassPanel(398, 222, 70, 22, rsHov ? 0xFF4D2A1A : 0xFF281917, 0xFF140D10, rsHov);
        c.text(433, 229, AstralLocalization.tr(app.locale, "trial.reset"), 0xFFFF8C24, 1, 0.76f, true);

        c.text(396, 249, AstralLocalization.tr(app.locale, "trial.hint"), 0xFF8EA3C7, 1, 0.56f, false);

        // Solved / Failed Overlay over left island (48, 102, 254, 62)
        if (trials.solved || trials.failed) {
            c.brassPanel(48, 102, 254, 62, 0xF2121A30, 0xF20A0F1E, true);
            String title = AstralLocalization.tr(app.locale, trials.solved ? "trial.solved" : "trial.failed");
            c.text(175, 109, title, trials.solved ? 0xFFFFF0B3 : 0xFFFF6B57, 1, 1.0f, true);
            if (trials.solved) {
                for (int s = 0; s < 3; s++) {
                    int sxStar = 155 + s * 20;
                    boolean lit = s < trials.lastEarnedStars;
                    if (lit) {
                        c.glowDisc(sxStar, 126, 8, 0xFFE670, 90);
                    }
                    c.disc(sxStar, 126, 4, lit ? 0xFFFFE670 : 0xFF3A445E);
                }
            }
            boolean b0Hov = app.hoverX >= 68 && app.hoverX < 168 && app.hoverY >= 136 && app.hoverY < 156;
            c.brassPanel(68, 136, 100, 20, b0Hov ? 0xFF284266 : 0xFF18223A, 0xFF0E1426, b0Hov);
            c.text(118, 142, AstralLocalization.tr(app.locale, trials.solved ? "trial.replay" : "trial.undo"),
                    0xFFB5FFFF, 1, 0.76f, true);

            boolean b1Hov = app.hoverX >= 182 && app.hoverX < 282 && app.hoverY >= 136 && app.hoverY < 156;
            c.brassPanel(182, 136, 100, 20, b1Hov ? 0xFF385A42 : 0xFF1D332B, 0xFF101C18, b1Hov);
            c.text(232, 142, AstralLocalization.tr(app.locale, trials.solved ? "trial.next" : "trial.reset"),
                    0xFFFFF0B3, 1, 0.76f, true);
        }
    }

    // =========================================================================
    // Shared Isometric Floating Island Renderer (Terrain + Structures + Units/Agents/Pieces + VFX)
    // =========================================================================

    private void drawFloatingIsland(AstralPixelCanvas c, AstralWorldState world, int ox, int oy, float t,
                                    int[] hovered, AstralExpeditionGame game, AstralGodSandbox sandbox,
                                    AlchemyTrialEngine trials, boolean showGridVoid) {
        int halfW = ISO_TILE_W / 2;
        int halfH = ISO_TILE_H / 2;

        // Precompute Expedition move highlights & AoE preview mask
        boolean[][] moveMask = null;
        boolean[][] aoeMask = null;
        if (game != null && game.rewardOverlay == RewardOverlay.NONE && !game.victory && !game.defeat) {
            if (game.moveMode) {
                moveMask = new boolean[AstralWorldState.SIZE][AstralWorldState.SIZE];
                List<int[]> tiles = game.getReachableMoveTiles();
                for (int i = 0; i < tiles.size(); i++) {
                    int[] pt = tiles.get(i);
                    moveMask[pt[1]][pt[0]] = true;
                }
            } else if (hovered != null && game.canTarget(hovered[0], hovered[1])) {
                Card selCard = game.getSelectedCard();
                if (selCard != null && selCard.aoe) {
                    aoeMask = new boolean[AstralWorldState.SIZE][AstralWorldState.SIZE];
                    int[][] dirs = {{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}};
                    for (int[] d : dirs) {
                        int nx = hovered[0] + d[0];
                        int ny = hovered[1] + d[1];
                        if (AstralWorldState.inBounds(nx, ny)) {
                            aoeMask[ny][nx] = true;
                        }
                    }
                }
            }
        }

        // Pre-pass: faint empty-grid outlines for God Sandbox
        if (showGridVoid) {
            for (int gy = 0; gy < AstralWorldState.SIZE; gy++) {
                for (int gx = 0; gx < AstralWorldState.SIZE; gx++) {
                    if (world.getTerrain(gx, gy) != AstralWorldState.VOID) continue;
                    int cx = ox + (gx - gy) * halfW;
                    int cy = oy + (gx + gy) * halfH;
                    c.line(cx, cy - halfH, cx + halfW, cy, 0x3343CBE0);
                    c.line(cx + halfW, cy, cx, cy + halfH, 0x3343CBE0);
                    c.line(cx, cy + halfH, cx - halfW, cy, 0x3343CBE0);
                    c.line(cx - halfW, cy, cx, cy - halfH, 0x3343CBE0);
                }
            }
        }

        // Pre-sort sandbox agents by depth for exact 2.5D interleaving inside the sum=0..14 loop
        List<SandboxAgent> sortedAgents = null;
        if (sandbox != null) {
            sortedAgents = new ArrayList<SandboxAgent>(sandbox.getAgents());
            Collections.sort(sortedAgents, AGENT_DEPTH_ORDER);
        }

        // Back-to-front painter's algorithm for exact depth sorting (including living SandboxAgents)
        int maxSum = (AstralWorldState.SIZE - 1) * 2;
        for (int sum = 0; sum <= maxSum; sum++) {
            for (int gx = 0; gx < AstralWorldState.SIZE; gx++) {
                int gy = sum - gx;
                if (!AstralWorldState.inBounds(gx, gy)) continue;
                int terrain = world.getTerrain(gx, gy);
                if (terrain == AstralWorldState.VOID) {
                    continue;
                }
                int hLvl = world.getHeight(gx, gy);
                boolean isHov = (hovered != null && hovered[0] == gx && hovered[1] == gy);
                int lift = isHov ? 3 : 0;
                int cx = ox + (gx - gy) * halfW;
                int cy = oy + (gx + gy) * halfH - hLvl * ISO_ELEV_H - lift;
                int baseBottom = oy + (gx + gy) * halfH + 14 + (gx + gy) % 3 * 3;

                int topCol = topColor(terrain, t, gx + gy);
                int leftCol = sideColorLeft(terrain, hLvl);
                int rightCol = sideColorRight(terrain, hLvl);

                // Extruded cliff faces
                c.fillQuad(cx - halfW, cy, cx, cy + halfH, cx, baseBottom + halfH, cx - halfW, baseBottom, leftCol);
                c.fillQuad(cx, cy + halfH, cx + halfW, cy, cx + halfW, baseBottom, cx, baseBottom + halfH, rightCol);

                if (hLvl >= 2) {
                    c.line(cx - halfW + 1, cy + 5, cx - 1, cy + halfH + 5, 0x440B0F1B);
                    c.line(cx + 1, cy + halfH + 5, cx + halfW - 1, cy + 5, 0x33000000);
                }

                // Top diamond face
                c.fillQuad(cx, cy - halfH, cx + halfW, cy, cx, cy + halfH, cx - halfW, cy, topCol);

                // Bevel lighting
                c.line(cx - halfW, cy, cx, cy - halfH, 0x55FFFFFF);
                c.line(cx, cy - halfH, cx + halfW, cy, 0x33FFE8A3);
                c.line(cx - halfW, cy, cx, cy + halfH, 0x440B0F1B);
                c.line(cx, cy + halfH, cx + halfW, cy, 0x660B0F1B);

                // Expedition tactical overlays (Teal Move tiles, Orange AoE preview, Warm Gold Card range)
                if (moveMask != null && moveMask[gy][gx]) {
                    c.fillQuad(cx, cy - halfH + 1, cx + halfW - 2, cy, cx, cy + halfH - 1, cx - halfW + 2, cy, 0x6622E8D8);
                    drawDiamondRim(c, cx, cy, halfW - 1, halfH - 1, 0xFF8CFFFA);
                    drawDiamondRim(c, cx, cy, halfW - 3, halfH - 2, 0x9943CBE0);
                    c.disc(cx, cy, 2, 0xEEB5FFFF);
                } else if (aoeMask != null && aoeMask[gy][gx]) {
                    c.fillQuad(cx, cy - halfH + 1, cx + halfW - 2, cy, cx, cy + halfH - 1, cx - halfW + 2, cy, 0x55FF8C24);
                    drawDiamondRim(c, cx, cy, halfW - 2, halfH - 1, 0xEEFFE670);
                } else if (game != null && !game.moveMode && game.canTarget(gx, gy)) {
                    drawDiamondRim(c, cx, cy, halfW - 2, halfH - 1, 0xCCFFE066);
                }

                if (isHov) {
                    drawDiamondRim(c, cx, cy, halfW, halfH, 0xFFFFF0B3);
                }

                // Tile surface details
                int structure = world.getStructure(gx, gy);
                if (terrain == AstralWorldState.WATER) {
                    int wave = Math.round((float) Math.sin(t * 3.0f + gx + gy) * 3f);
                    c.line(cx - 5 + wave, cy, cx + 2 + wave, cy, 0x99B5FFFF);
                } else if (terrain == AstralWorldState.TREE_NODE) {
                    c.glowDisc(cx, cy - 12, 18, 0x43CBE0, 72);
                    c.blitSprite(sheet, 13, 1, cx - 10, cy - 22, 20);
                } else if (terrain == AstralWorldState.FOREST && structure == AstralWorldState.STRUCTURE_NONE) {
                    c.blitSprite(sheet, 10, 1, cx - 8, cy - 16, 16);
                } else if (terrain == AstralWorldState.FIRE) {
                    int f = ((int) (t * 8f) + gx + gy) & 3;
                    c.glowDisc(cx, cy - 6, 13, 0xFF8C24, 64);
                    c.blitSprite(sheet, f, 4, cx - 8, cy - 15, 16);
                } else if (terrain == AstralWorldState.STEAM) {
                    int drift = Math.round((float) Math.sin(t * 2.5f + gx) * 3f);
                    c.blitSprite(sheet, 4 + ((gx + gy) & 1), 4, cx - 8 + drift, cy - 14 - (int) ((t * 6f) % 4), 16, 0.8f);
                } else if (terrain == AstralWorldState.RUIN && structure == AstralWorldState.STRUCTURE_NONE) {
                    c.blitSprite(sheet, 14, 1, cx - 7, cy - 14, 14);
                }

                // Row 6 Structures (skip STRUCTURE_SHRINE in Trials when a BEACON piece sits on the same tile)
                boolean skipShrineForBeacon = (trials != null
                        && structure == AstralWorldState.STRUCTURE_SHRINE
                        && hasTrialBeaconAt(trials, gx, gy));
                if (!skipShrineForBeacon
                        && structure >= AstralWorldState.STRUCTURE_CAMPFIRE
                        && structure <= AstralWorldState.STRUCTURE_PORTAL) {
                    if (structure == AstralWorldState.STRUCTURE_CAMPFIRE) {
                        c.glowDisc(cx, cy - 7, 13, 0xFF8C24, 64);
                    } else if (structure == AstralWorldState.STRUCTURE_SHRINE) {
                        c.glowDisc(cx, cy - 9, 13, 0x43CBE0, 68);
                    } else if (structure == AstralWorldState.STRUCTURE_PORTAL) {
                        c.glowDisc(cx, cy - 9, 14, 0x9D5EFF, 76);
                    } else if (structure == AstralWorldState.STRUCTURE_TOWER) {
                        c.glowDisc(cx, cy - 12, 11, 0xFFE670, 50);
                    }
                    c.blitSprite(sheet, structure, 6, cx - 8, cy - 16, 16);
                }

                // Faction banners
                int fac = world.getFaction(gx, gy);
                if (fac != AstralWorldState.FACTION_NONE) {
                    int sx = fac == AstralWorldState.FACTION_SUN ? 7 : (fac == AstralWorldState.FACTION_FROST ? 8 : 9);
                    c.blitSprite(sheet, sx, 1, cx - 6, cy - 15, 12);
                }

                // Expedition Units
                if (game != null) {
                    Unit u = game.unitAt(gx, gy, true);
                    if (u == null) u = game.unitAt(gx, gy, false);
                    if (u != null) {
                        renderExpeditionUnit(c, game, u, cx, cy, t);
                    }
                }

                // Alchemy Trial Pieces (Golems & Glowing Beacons)
                if (trials != null) {
                    for (int pi = 0; pi < trials.pieces.size(); pi++) {
                        TrialPiece p = trials.pieces.get(pi);
                        if (p.alive && p.gx == gx && p.gy == gy) {
                            if (p.kind == PieceKind.BEACON) {
                                int bCol = p.activated ? 0xFFFFE670 : 0x43CBE0;
                                c.glowDisc(cx, cy - 10, p.activated ? 18 : 11, bCol, p.activated ? 110 : 50);
                                c.blitSprite(sheet, p.spriteX, p.spriteY, cx - 8, cy - 18, 16);
                            } else {
                                int gbob = Math.round((float) Math.sin(t * 2.8f + p.gx) * 1.2f);
                                c.fillRect(cx - 5, cy - 1, 10, 3, 0x66000000);
                                c.blitSprite(sheet, p.spriteX, p.spriteY, cx - 9, cy - 19 + gbob, 18);
                            }
                        }
                    }
                }
            }

            // Interleave SandboxAgents belonging to depth slice `sum` so foreground cliffs & World Tree occlude them
            if (sortedAgents != null) {
                for (int ai = 0; ai < sortedAgents.size(); ai++) {
                    SandboxAgent a = sortedAgents.get(ai);
                    if (!a.alive()) continue;
                    int agentSum = clampDepthSum(Math.round(a.fx) + Math.round(a.fy), maxSum);
                    if (agentSum != sum) continue;
                    renderSandboxAgent(c, a, world, ox, oy, halfW, halfH, t);
                }
            }
        }

        // Transient Particle VFX & Drifting Storm Clouds (drawn above terrain/agents)
        if (sandbox != null) {
            renderSandboxEffectsAndClouds(c, sandbox, world, ox, oy, t);
        }
    }

    private static boolean hasTrialBeaconAt(AlchemyTrialEngine trials, int gx, int gy) {
        for (int i = 0; i < trials.pieces.size(); i++) {
            TrialPiece p = trials.pieces.get(i);
            if (p.alive && p.kind == PieceKind.BEACON && p.gx == gx && p.gy == gy) {
                return true;
            }
        }
        return false;
    }

    private static int clampDepthSum(int sum, int maxSum) {
        return sum < 0 ? 0 : (sum > maxSum ? maxSum : sum);
    }

    private void renderSandboxAgent(AstralPixelCanvas c, SandboxAgent a, AstralWorldState world,
                                    int ox, int oy, int halfW, int halfH, float t) {
        int hLvl = world.getHeight(a.gridX(), a.gridY());
        int ax = Math.round(ox + (a.fx - a.fy) * halfW);
        int ay = Math.round(oy + (a.fx + a.fy) * halfH - hLvl * ISO_ELEV_H);
        int bob = Math.round((float) Math.sin(t * 5.0f + a.bobPhase) * 1.4f);

        c.fillRect(ax - 4, ay - 1, 8, 2, 0x66000000);
        if (a.hurtFlash > 0f) {
            c.glowDisc(ax, ay - 8, 10, 0xFF6B57, 90);
        } else if (a.state == SandboxAgents.AgentState.BUILD) {
            c.glowDisc(ax, ay - 8, 9, 0xFFE670, 55);
        }
        c.blitSprite(sheet, a.spriteX, a.spriteY, ax - 7, ay - 15 + bob, 14);
        if (a.hp < a.maxHp) {
            c.fillRect(ax - 6, ay - 18 + bob, 12, 2, 0xFF0A0F1A);
            int fw = Math.round(10 * Math.max(0f, a.hp / (float) Math.max(1, a.maxHp)));
            c.fillRect(ax - 5, ay - 17 + bob, fw, 1, a.kind.accentArgb);
        }
    }

    private void renderExpeditionUnit(AstralPixelCanvas c, AstralExpeditionGame game, Unit u, int cx, int cy, float t) {
        int ubob = u.frozenTurns > 0 ? 0 : Math.round((float) Math.sin(t * 3.2f + u.gx) * 1.3f);
        Unit selHero = game.getSelectedHero();

        // Selected hero golden underfoot ring
        if (u.hero && u == selHero) {
            c.ring(cx, cy, 8.5f, 1.3f, 0xFFFFF0B3);
        }
        // Boss Phase 2 fiery aura
        if (!u.hero && "boss".equals(u.id) && u.bossPhase >= 2) {
            c.glowDisc(cx, cy - 10, 17, 0xFF6B35, 95);
        }
        // Frozen frost crystal aura
        if (u.frozenTurns > 0) {
            c.glowDisc(cx, cy - 10, 13, 0x73C9FF, 85);
        }

        c.fillRect(cx - 5, cy - 1, 10, 3, 0x66000000);
        c.blitSprite(sheet, u.spriteX, u.spriteY, cx - 9, cy - 19 + ubob, 18);

        // Compact HP + Shield bar
        c.fillRect(cx - 9, cy - 23 + ubob, 18, 3, 0xFF0A0F1A);
        int hw = Math.round(16 * Math.max(0f, u.hp / (float) Math.max(1, u.maxHp)));
        c.fillRect(cx - 8, cy - 22 + ubob, hw, 1, u.hero ? 0xFF64BD65 : 0xFFFF6B57);
        if (u.shield > 0) {
            c.fillRect(cx - 8, cy - 24 + ubob, Math.min(16, u.shield), 1, 0xFF73C9FF);
        }

        // Overhead status pips (Row 7 icons)
        int pipX = cx - 9;
        int pipY = cy - 33 + ubob;
        if (u.burnTurns > 0) {
            c.blitSprite(sheet, 11, 7, pipX, pipY, 8);
            pipX += 8;
        }
        if (u.frozenTurns > 0 || u.frostStacks > 0) {
            c.blitSprite(sheet, 12, 7, pipX, pipY, 8);
            pipX += 8;
        }
        if (u.poisonStacks > 0) {
            c.blitSprite(sheet, 13, 7, pipX, pipY, 8);
            pipX += 8;
        }
        if (u.rootTurns > 0) {
            c.disc(pipX + 3, pipY + 4, 2, 0xFF64BD65);
            pipX += 7;
        }
        if (u.vulnerableTurns > 0) {
            c.disc(pipX + 3, pipY + 4, 2, 0xFFB88CFF);
        }

        // Enemy telegraphed intent badge (or cyan frozen icon when turn will be skipped)
        if (!u.hero) {
            boolean hasStatusPip = (u.burnTurns > 0 || u.frozenTurns > 0 || u.frostStacks > 0
                    || u.poisonStacks > 0 || u.rootTurns > 0 || u.vulnerableTurns > 0);
            int iyOff = hasStatusPip ? -43 : -34;
            if (u.frozenTurns > 0) {
                c.glowDisc(cx, cy + iyOff + 5 + ubob, 7, 0x73C9FF, 80);
                c.blitSprite(sheet, 12, 7, cx - 5, cy + iyOff + ubob, 10);
            } else {
                int icX = u.intentType <= 3 ? u.intentType : 6;
                int icY = u.intentType <= 3 ? 3 : 7;
                c.blitSprite(sheet, icX, icY, cx - 5, cy + iyOff + ubob, 10);
            }
        }
    }

    private void renderSandboxEffectsAndClouds(AstralPixelCanvas c, AstralGodSandbox sandbox,
                                               AstralWorldState world, int ox, int oy, float t) {
        int halfW = ISO_TILE_W / 2;
        int halfH = ISO_TILE_H / 2;

        // Transient particle effects (RING, BOLT, METEOR, BLOOM, SPARK)
        List<SandboxEffect> effects = sandbox.getEffects();
        for (int i = 0; i < effects.size(); i++) {
            SandboxEffect e = effects.get(i);
            float prog = e.progress();
            int alpha = Math.max(0, Math.min(255, Math.round((1.0f - prog) * 230f)));
            int rgb = e.argb & 0x00FFFFFF;
            int col = (alpha << 24) | rgb;
            int h0 = world.getHeight(clampGrid(Math.round(e.fx)), clampGrid(Math.round(e.fy)));
            int x0 = Math.round(ox + (e.fx - e.fy) * halfW);
            int y0 = Math.round(oy + (e.fx + e.fy) * halfH - h0 * ISO_ELEV_H - 6);
            int h1 = world.getHeight(clampGrid(Math.round(e.tx)), clampGrid(Math.round(e.ty)));
            int x1 = Math.round(ox + (e.tx - e.ty) * halfW);
            int y1 = Math.round(oy + (e.tx + e.ty) * halfH - h1 * ISO_ELEV_H - 6);

            if (e.type == EffectType.RING) {
                float rad = 4f + prog * 18f * e.radius;
                c.ring(x0, y0, rad, 1.5f, col);
            } else if (e.type == EffectType.BOLT) {
                int mx = (x0 + x1) / 2 + ((i % 2 == 0) ? 4 : -4);
                int my = (y0 + y1) / 2;
                c.line(x0, y0 - 12, mx, my, col);
                c.line(mx, my, x1, y1, col);
                c.glowDisc(x1, y1, 10, rgb, alpha / 2);
            } else if (e.type == EffectType.METEOR) {
                int curX = Math.round(x0 + (x1 - x0) * prog);
                int curY = Math.round((y0 - 28) + (y1 - (y0 - 28)) * prog);
                c.line(x0, y0 - 28, curX, curY, (Math.min(255, alpha) << 24) | 0xFF8C24);
                c.glowDisc(curX, curY, 12, 0xFF6B35, Math.min(200, alpha));
                c.disc(curX, curY, 3, (alpha << 24) | 0xFFFFE670);
            } else if (e.type == EffectType.BLOOM) {
                int rad = Math.max(4, Math.round(6f + prog * 18f * e.radius));
                c.glowDisc(x0, y0, rad, rgb, alpha / 2);
                c.ring(x0, y0, rad * 0.7f, 1.2f, col);
            } else {
                int sy = y0 - Math.round(prog * 12f);
                c.blendPx(x0, sy, col);
                c.blendPx(x0 - 2, sy + 1, col);
                c.blendPx(x0 + 2, sy + 1, col);
            }
        }

        // Drifting storm clouds & falling rain streaks
        for (int i = 0; i < sandbox.clouds.size(); i++) {
            StormCloud cl = sandbox.clouds.get(i);
            int[] p = tileCenter(Math.round(cl.gx), Math.round(cl.gy), 4, ox, oy);
            int cx = p[0] + Math.round((cl.gx - Math.round(cl.gx)) * 12f);
            int cy = p[1] - 16;
            c.blitSprite(sheet, 15, 1, cx - 12, cy - 8, 24, 0.85f);
            for (int r = 0; r < 4; r++) {
                int rx = cx - 8 + r * 5;
                int ry = cy + 12 + ((int) (t * 48f + r * 7) % 18);
                c.line(rx, ry, rx - 1, ry + 4, 0xAA73C9FF);
            }
        }
    }

    private void drawDiamondRim(AstralPixelCanvas c, int cx, int cy, int hw, int hh, int col) {
        c.line(cx, cy - hh, cx + hw, cy, col);
        c.line(cx + hw, cy, cx, cy + hh, col);
        c.line(cx, cy + hh, cx - hw, cy, col);
        c.line(cx - hw, cy, cx, cy - hh, col);
    }

    private void drawWrappedLine(AstralPixelCanvas c, int x, int y, String text, int argb, float scale, int maxUnits) {
        drawWrappedLine(c, x, y, text, argb, scale, maxUnits * 2, 2, 10);
    }

    /**
     * Width-aware multi-line text wrapper (CJK glyph = 2 units, ASCII = 1 unit).
     */
    private void drawWrappedLine(AstralPixelCanvas c, int x, int y, String text, int argb,
                                 float scale, int maxUnits, int maxLines, int lineStep) {
        if (text == null || text.isEmpty() || maxLines <= 0) {
            return;
        }
        String remaining = text.trim();
        for (int lineIdx = 0; lineIdx < maxLines && !remaining.isEmpty(); lineIdx++) {
            int units = 0;
            int cut = remaining.length();
            int lastSpace = -1;
            for (int i = 0; i < remaining.length(); i++) {
                char ch = remaining.charAt(i);
                int w = ch > 0x7F ? 2 : 1;
                if (ch == ' ') {
                    lastSpace = i;
                }
                if (units + w > maxUnits) {
                    cut = (lastSpace > 2) ? lastSpace : i;
                    break;
                }
                units += w;
            }
            if (lineIdx == maxLines - 1 && cut < remaining.length()) {
                int ellipCut = Math.max(1, cut - 1);
                String finalLine = remaining.substring(0, ellipCut).trim() + "…";
                c.text(x, y + lineIdx * lineStep, finalLine, argb, 0, scale, false);
                return;
            }
            String line = remaining.substring(0, cut).trim();
            c.text(x, y + lineIdx * lineStep, line, argb, 0, scale, false);
            remaining = remaining.substring(cut).trim();
        }
    }

    // =========================================================================
    // Top Chrome & Brass Border Frame
    // =========================================================================

    private void drawTopChrome(AstralSandboxApp app, AstralPixelCanvas c) {
        c.gradientV(0, 0, W, TOP_BAR_H, 0xF018223C, 0xF00E1528);
        c.fillRect(0, TOP_BAR_H - 1, W, 1, 0xFFBE9243);

        c.blitSprite(sheet, 13, 1, 7, 4, 16);
        c.text(27, 8, AstralLocalization.tr(app.locale, "title.main"), 0xFFFFF0B3, 0, 0.9f, true);

        String[] keys = {"tab.home", "tab.expedition", "tab.map", "tab.sandbox", "tab.codex"};
        int activeTab = app.getActiveTabIndex();
        for (int i = 0; i < keys.length; i++) {
            int tx = 136 + i * 56;
            boolean sel = (i == activeTab);
            boolean hov = app.hoverX >= tx && app.hoverX < tx + 52 && app.hoverY >= 3 && app.hoverY < 21;
            if (sel) {
                c.fillRect(tx, 3, 52, 18, 0xFF283D63);
                c.fillRect(tx, 19, 52, 2, 0xFFFFF0B3);
            } else if (hov) {
                c.fillRect(tx, 3, 52, 18, 0x55283D63);
            }
            c.text(tx + 26, 8, AstralLocalization.tr(app.locale, keys[i]), sel ? 0xFFFFF0B3 : 0xFFB5C7E6, 1, 0.8f, true);
        }

        boolean locHov = app.hoverX >= 422 && app.hoverX < 448 && app.hoverY >= 4 && app.hoverY < 20;
        c.brassPanel(422, 4, 26, 16, locHov ? 0xFF2D4870 : 0xFF1A2440, 0xFF10172B, locHov);
        c.text(435, 8, app.locale.badge(), 0xFFB5FFFF, 1, 0.78f, true);

        boolean xHov = app.hoverX >= 452 && app.hoverX < 472 && app.hoverY >= 4 && app.hoverY < 20;
        c.brassPanel(452, 4, 20, 16, xHov ? 0xFF6B2420 : 0xFF2B1820, 0xFF180D14, xHov);
        c.text(462, 8, "×", 0xFFFFD4C9, 1, 0.9f, true);
    }

    private void drawOuterBrassFrame(AstralPixelCanvas c) {
        c.strokeRect(0, 0, W, H, 0xFF0B0F1B);
        c.strokeRect(1, 1, W - 2, H - 2, 0xFFBE9243);
        c.blitSprite(sheet, 4, 3, 2, 2, 10);
        c.blitSprite(sheet, 5, 3, W - 12, 2, 10);
        c.blitSprite(sheet, 6, 3, 2, H - 12, 10);
        c.blitSprite(sheet, 7, 3, W - 12, H - 12, 10);
    }

    private static int elementColor(AstralExpeditionGame.Element el) {
        switch (el) {
            case FIRE: return 0xFFFF8C24;
            case FROST: return 0xFF73C9FF;
            case WATER: return 0xFF43CBE0;
            case WIND: return 0xFFB5FFFF;
            case VOID: return 0xFF9D5EFF;
            default: return 0xFF64BD65;
        }
    }

    private static int topColor(int terrain, float t, int seed) {
        switch (terrain) {
            case AstralWorldState.GRASS: return (seed % 2 == 0) ? 0xFF45A860 : 0xFF53BA6C;
            case AstralWorldState.FOREST: return 0xFF2F824B;
            case AstralWorldState.SNOW: return 0xFFEAF5FF;
            case AstralWorldState.WATER: return Math.sin(t * 2.5 + seed) > 0 ? 0xFF2BA8CC : 0xFF1E8AA8;
            case AstralWorldState.STEAM: return 0xFFD9EEF5;
            case AstralWorldState.FIRE: return Math.sin(t * 7.0 + seed) > 0 ? 0xFFFF8C24 : 0xFFCC3E1D;
            case AstralWorldState.STONE: return 0xFF647591;
            case AstralWorldState.SAND: return 0xFFD9B26C;
            case AstralWorldState.RUIN: return 0xFF334366;
            case AstralWorldState.ICE: return 0xFF73C9FF;
            case AstralWorldState.ASH: return 0xFF3D3232;
            case AstralWorldState.TREE_NODE: return 0xFF36B3A8;
            default: return 0xFF1B2338;
        }
    }

    private static int sideColorLeft(int terrain, int h) {
        int base = terrain == AstralWorldState.WATER ? 0xFF114B63
                : (terrain == AstralWorldState.SNOW || terrain == AstralWorldState.ICE ? 0xFF3A5C8A
                : (terrain == AstralWorldState.FIRE ? 0xFF5C1E14 : 0xFF242E47));
        return h >= 3 ? AstralPixelCanvas.mixColor(base, 0xFF4B5D87, 0.25f) : base;
    }

    private static int sideColorRight(int terrain, int h) {
        int base = terrain == AstralWorldState.WATER ? 0xFF0A3242
                : (terrain == AstralWorldState.SNOW || terrain == AstralWorldState.ICE ? 0xFF264066
                : (terrain == AstralWorldState.FIRE ? 0xFF3D120D : 0xFF151C2E));
        return h >= 3 ? AstralPixelCanvas.mixColor(base, 0xFF334166, 0.2f) : base;
    }

    private static int clampGrid(int v) {
        return v < 0 ? 0 : (v >= AstralWorldState.SIZE ? AstralWorldState.SIZE - 1 : v);
    }

    private static String shortHost(String url) {
        if (url.startsWith("https://")) {
            String rest = url.substring(8);
            int q = rest.indexOf('?');
            return q >= 0 ? rest.substring(0, q) : rest;
        }
        return url;
    }
}
