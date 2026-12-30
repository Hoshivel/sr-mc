package com.hoshivel.srmc.core;

import com.hoshivel.srmc.core.AstralExpeditionGame.Card;
import com.hoshivel.srmc.core.AstralExpeditionGame.ConstellationNode;
import com.hoshivel.srmc.core.AstralExpeditionGame.FloatingText;
import com.hoshivel.srmc.core.AstralExpeditionGame.Unit;
import com.hoshivel.srmc.core.AstralGodSandbox.Brush;
import com.hoshivel.srmc.core.AstralGodSandbox.StormCloud;
import com.hoshivel.srmc.core.AstralReactionTheater.PortalCard;
import com.hoshivel.srmc.core.AstralReactionTheater.ReactionDemo;

/**
 * Custom-drawn 2.5D isometric OpenGL canvas renderer (480x270).
 * Shared across all 9 Minecraft loaders via AstralPixelCanvas + TextCommand overlay.
 */
public final class AstralIsoRenderer {
    public static final int W = SrConstants.CANVAS_WIDTH;
    public static final int H = SrConstants.CANVAS_HEIGHT;

    // Shared layout constants so AstralSandboxApp hit-testing matches visuals pixel-for-pixel
    public static final int TOP_BAR_H = 24;
    public static final int ISO_TILE_W = 34;
    public static final int ISO_TILE_H = 16;
    public static final int ISO_ELEV_H = 7;

    private final AstralSpriteSheet sheet;

    public AstralIsoRenderer() {
        this.sheet = new AstralSpriteSheet();
    }

    public static int isoOriginX(int screenMode) {
        if (screenMode == 3) {
            return 146; // Codex shifts board left to leave space for Portal Cards
        }
        return W / 2;
    }

    public static int isoOriginY(int screenMode) {
        if (screenMode == 0) {
            return 90; // Title showcase clears subtitle cleanly
        }
        if (screenMode == 1) {
            return 56; // Expedition leaves room for bottom card fan
        }
        if (screenMode == 2) {
            return 60; // God sandbox leaves room for bottom brush dock
        }
        return 76; // Codex stage
    }

    public static int[] tileCenter(int gx, int gy, int height, int originX, int originY) {
        int sx = originX + (gx - gy) * (ISO_TILE_W / 2);
        int sy = originY + (gx + gy) * (ISO_TILE_H / 2) - height * ISO_ELEV_H;
        return new int[]{sx, sy};
    }

    /**
     * Picks the topmost isometric tile under canvas coordinates (mx, my).
     * Iterates front-to-back so elevated foreground columns win accurately.
     */
    public static int[] pickTile(AstralWorldState world, int mx, int my, int screenMode) {
        int ox = isoOriginX(screenMode);
        int oy = isoOriginY(screenMode);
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
        int shakeX = 0, shakeY = 0;
        if (screenMode == 1 && app.expedition.shakeTimer > 0f) {
            shakeX = Math.round((float) Math.sin(t * 70f) * 2.5f);
            shakeY = Math.round((float) Math.cos(t * 60f) * 2.0f);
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
            renderGodSandbox(app, c, t);
        } else {
            renderCodex(app, c, t);
        }

        drawTopChrome(app, c);
        drawOuterBrassFrame(c);
    }

    private void drawCosmicBackground(AstralPixelCanvas c, float t, float haloIntensity) {
        // Rich midnight nebula vertical gradient
        c.gradientV(0, 0, W, H / 2, 0xFF070B18, 0xFF121E3A);
        c.gradientV(0, H / 2, W, H - H / 2, 0xFF121E3A, 0xFF18112E);

        // Soft glowing nebula washes
        c.glowDisc(240, 128, 138, 0x1E87A3, Math.round(92 * haloIntensity));
        c.glowDisc(112, 86, 88, 0x6A38C2, Math.round(58 * haloIntensity));
        c.glowDisc(374, 146, 94, 0xD96528, Math.round(46 * haloIntensity));

        // Deterministic twinkling parallax star field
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

        // Giant rotating antique-brass astrolabe rings behind the island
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

    private void renderTitleScreen(AstralSandboxApp app, AstralPixelCanvas c, float t) {
        int bob = Math.round((float) Math.sin(t * 1.4f) * 3.0f);
        drawFloatingIsland(c, app.titleShowcaseWorld, isoOriginX(0), isoOriginY(0) + bob, t, null, null, null, false);

        // Grand title plaque at top-center
        c.glowDisc(240, 42, 72, 0xE5C372, 34);
        c.text(240, 27, AstralLocalization.tr(app.locale, "title.main"), 0xFFFFF0B3, 1, 1.8f, true);
        c.text(240, 46, AstralLocalization.tr(app.locale, "title.sub"), 0xFFB5FFFF, 1, 0.95f, true);

        // Decorative brass divider under title
        c.fillRect(156, 59, 168, 1, 0xFFBE9243);
        c.fillRect(236, 58, 8, 3, 0xFFFFF0B3);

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
            boolean hov = (app.hoverX >= bx && app.hoverX < bx + bw && app.hoverY >= by && app.hoverY < by + bh);
            int lift = hov ? -3 : 0;
            c.glowDisc(bx + bw / 2, by + bh / 2 + lift, hov ? 34 : 22, accents[i], hov ? 78 : 28);
            c.brassPanel(bx, by + lift, bw, bh, hov ? 0xFF28385E : 0xFF172038, 0xFF0E1426, hov);
            c.fillRect(bx + 3, by + bh - 4 + lift, bw - 6, 2, accents[i]);
            c.blitSprite(sheet, iconCells[i], 3, bx + 9, by + 8 + lift, 16);
            c.text(bx + 68, by + 11 + lift, labels[i], hov ? 0xFFFFFFFF : 0xFFFFF0B3, 1, 0.95f, true);
        }

        c.text(240, 253, AstralLocalization.tr(app.locale, "title.hint"), 0xFF9EB3D9, 1, 0.8f, false);
    }

    private void renderExpedition(AstralSandboxApp app, AstralPixelCanvas c, float t, int shakeX, int shakeY) {
        AstralExpeditionGame game = app.expedition;
        int ox = isoOriginX(1) + shakeX;
        int oy = isoOriginY(1) + shakeY;

        drawFloatingIsland(c, game.world, ox, oy, t, app.hoveredTile, game, null, false);

        // Draw telegraphed enemy attack lines
        for (Unit u : game.units) {
            if (!u.hero && u.alive() && (u.intentType == 0 || u.intentType == 1)) {
                int[] from = tileCenter(u.gx, u.gy, game.world.getHeight(u.gx, u.gy), ox, oy);
                int[] to = tileCenter(u.intentTargetX, u.intentTargetY, game.world.getHeight(u.intentTargetX, u.intentTargetY), ox, oy);
                c.dashedLine(from[0], from[1] - 12, to[0], to[1] - 8, 0xCCFF6B57, 3);
            }
        }

        // Draw floating combat/reaction callouts
        for (FloatingText ft : game.floaters) {
            int[] p = tileCenter(ft.gx, ft.gy, game.world.getHeight(ft.gx, ft.gy), ox, oy);
            int rise = Math.round((2.0f - Math.min(2.0f, ft.life)) * 10f);
            c.text(p[0], p[1] - 26 - rise, ft.text, ft.argb, 1, 0.9f, true);
        }

        // Left compact hero party status column
        int hy = 34;
        for (Unit u : game.units) {
            if (!u.hero) continue;
            c.brassPanel(10, hy, 88, 30, 0xE6141C32, 0xE60B1020, false);
            c.blitSprite(sheet, u.spriteX, u.spriteY, 14, hy + 7, 16);
            c.text(34, hy + 4, AstralLocalization.tr(app.locale, u.nameKey), 0xFFFFF0B3, 0, 0.85f, true);
            c.text(92, hy + 4, u.hp + "/" + u.maxHp + (u.shield > 0 ? "+" + u.shield : ""), 0xFFFFFFFF, 2, 0.72f, true);
            // HP bar
            c.fillRect(34, hy + 18, 56, 6, 0xFF0A0E18);
            int fillW = Math.round(54 * Math.max(0f, u.hp / (float) u.maxHp));
            c.fillRect(35, hy + 19, fillW, 4, u.hp > u.maxHp / 2 ? 0xFF64BD65 : 0xFFFF8C24);
            hy += 34;
        }

        // Right turn / energy / end turn dock
        c.brassPanel(382, 34, 88, 52, 0xE6141C32, 0xE60B1020, false);
        c.text(426, 40, AstralLocalization.tr(app.locale, "hud.turn") + " " + game.turn, 0xFFE5C372, 1, 0.85f, true);
        // Glowing energy orbs
        for (int i = 0; i < game.maxEnergy; i++) {
            int orbX = 398 + i * 18;
            if (i < game.energy) {
                c.glowDisc(orbX, 61, 8, 0x43CBE0, 90);
                c.disc(orbX, 61, 5, 0xFF43CBE0);
                c.disc(orbX, 61, 3, 0xFFB5FFFF);
            } else {
                c.disc(orbX, 61, 5, 0xFF1D2742);
                c.ring(orbX, 61, 5, 1, 0xFF5B4118);
            }
        }
        c.text(426, 72, AstralLocalization.tr(app.locale, "hud.energy") + " " + game.energy + "/" + game.maxEnergy, 0xFFB5FFFF, 1, 0.72f, true);

        // End Turn Button
        boolean etHov = app.hoverX >= 382 && app.hoverX < 470 && app.hoverY >= 94 && app.hoverY < 118;
        c.brassPanel(382, 94, 88, 24, etHov ? 0xFF4E2A1A : 0xFF2E1A16, 0xFF1A0F12, etHov);
        c.text(426, 102, AstralLocalization.tr(app.locale, "hud.end_turn"), etHov ? 0xFFFFF0B3 : 0xFFFF8C24, 1, 0.85f, true);

        // Bottom hover-lift card fan
        int count = game.hand.size();
        int cardW = 68;
        int cardH = 54;
        int gap = 6;
        int totalW = count * cardW + Math.max(0, count - 1) * gap;
        int startX = (W - totalW) / 2;
        for (int i = 0; i < count; i++) {
            Card card = game.hand.get(i);
            int cx = startX + i * (cardW + gap);
            boolean sel = (i == game.selectedCardIndex);
            boolean hov = app.hoverX >= cx && app.hoverX < cx + cardW && app.hoverY >= 200 && app.hoverY < 264;
            int lift = sel ? -11 : (hov ? -6 : 0);
            int cy = 208 + lift;
            int accent = elementColor(card.element);
            boolean affordable = card.cost <= game.energy;
            c.glowDisc(cx + cardW / 2, cy + 20, sel ? 30 : 0, accent, sel ? 64 : 0);
            c.brassPanel(cx, cy, cardW, cardH, affordable ? 0xFF1D2847 : 0xFF141826, 0xFF0E1424, sel || hov);
            c.fillRect(cx + 2, cy + 2, cardW - 4, 3, accent);
            // Cost crystal
            c.disc(cx + 10, cy + 12, 6, affordable ? 0xFF18748B : 0xFF2A3142);
            c.ring(cx + 10, cy + 12, 6, 1, 0xFFE5C372);
            c.text(cx + 10, cy + 8, String.valueOf(card.cost), 0xFFFFFFFF, 1, 0.8f, true);
            // Icon
            c.blitSprite(sheet, card.iconCellX, card.iconCellY, cx + cardW / 2 - 8, cy + 8, 16);
            // Label + stat
            c.text(cx + cardW / 2, cy + 29, AstralLocalization.tr(app.locale, card.nameKey), affordable ? 0xFFFFF0B3 : 0xFF8892AA, 1, 0.78f, true);
            String stat = (card.allyTarget ? "+" : "DMG ") + card.power + (card.aoe ? " AOE" : (card.knockback ? " >>" : ""));
            c.text(cx + cardW / 2, cy + 41, stat, accent, 1, 0.68f, false);
        }

        // Victory / Defeat banner overlay
        if (game.victory || game.defeat) {
            c.fillRect(0, 82, W, 72, 0xCC0A0F1E);
            c.fillRect(0, 82, W, 2, game.victory ? 0xFFE5C372 : 0xFFFF6B57);
            c.fillRect(0, 152, W, 2, game.victory ? 0xFFE5C372 : 0xFFFF6B57);
            c.text(240, 96, AstralLocalization.tr(app.locale, game.victory ? "hud.victory" : "hud.defeat"),
                    game.victory ? 0xFFFFF0B3 : 0xFFFF8C70, 1, 1.5f, true);
            boolean btnHov = app.hoverX >= 180 && app.hoverX < 300 && app.hoverY >= 124 && app.hoverY < 146;
            c.brassPanel(180, 124, 120, 22, btnHov ? 0xFF284266 : 0xFF1A2842, 0xFF10182B, btnHov);
            c.text(240, 131, AstralLocalization.tr(app.locale, game.victory ? "hud.next_node" : "hud.retry"), 0xFFFFFFFF, 1, 0.9f, true);
        }
    }

    private void renderConstellationMap(AstralSandboxApp app, AstralPixelCanvas c, float t) {
        AstralExpeditionGame game = app.expedition;
        c.text(240, 38, AstralLocalization.tr(app.locale, "map.title"), 0xFFFFF0B3, 1, 1.25f, true);

        // Glowing golden constellation lines
        for (ConstellationNode n : game.constellation) {
            for (int nextIdx : n.next) {
                ConstellationNode dst = game.constellation.get(nextIdx);
                int col = n.cleared ? 0xFFE5C372 : 0xFF4B5B82;
                c.line(n.nx, n.ny, dst.nx, dst.ny, col);
                c.line(n.nx, n.ny + 1, dst.nx, dst.ny + 1, 0x6643CBE0);
            }
        }

        // Draw star nodes
        for (ConstellationNode n : game.constellation) {
            boolean avail = game.canEnterNode(n.index);
            boolean hov = Math.hypot(app.hoverX - n.nx, app.hoverY - n.ny) <= 22;
            int rgb = n.type == AstralExpeditionGame.NodeType.BOSS ? 0xFFFF8C24
                    : (n.type == AstralExpeditionGame.NodeType.REST ? 0xFF64BD65
                    : (n.type == AstralExpeditionGame.NodeType.RELIC ? 0xFFFFF0B3 : 0xFF43CBE0));
            if (avail || hov) {
                c.glowDisc(n.nx, n.ny, 24 + Math.round((float) Math.sin(t * 4f) * 3f), rgb, avail ? 100 : 60);
            }
            c.disc(n.nx, n.ny, 15, n.cleared ? 0xFF283552 : 0xFF141B30);
            c.ring(n.nx, n.ny, 15, 2, n.cleared ? 0xFF64BD65 : (avail ? 0xFFFFF0B3 : 0xFF5B4118));
            int ix = n.type == AstralExpeditionGame.NodeType.BOSS ? 6 : (n.type == AstralExpeditionGame.NodeType.REST ? 13 : (n.type == AstralExpeditionGame.NodeType.RELIC ? 14 : 8));
            int iy = n.type == AstralExpeditionGame.NodeType.BOSS ? 1 : (n.type == AstralExpeditionGame.NodeType.REST ? 1 : (n.type == AstralExpeditionGame.NodeType.RELIC ? 1 : 3));
            c.blitSprite(sheet, ix, iy, n.nx - 8, n.ny - 8, 16);
            String lk = n.type == AstralExpeditionGame.NodeType.BOSS ? "map.boss"
                    : (n.type == AstralExpeditionGame.NodeType.REST ? "map.rest"
                    : (n.type == AstralExpeditionGame.NodeType.RELIC ? "map.relic" : "map.battle"));
            c.text(n.nx, n.ny + 20, AstralLocalization.tr(app.locale, lk), avail ? 0xFFFFF0B3 : 0xFF9EB3D9, 1, 0.8f, true);
        }
    }

    private void renderGodSandbox(AstralSandboxApp app, AstralPixelCanvas c, float t) {
        AstralGodSandbox sb = app.sandbox;
        int ox = isoOriginX(2);
        int oy = isoOriginY(2);
        drawFloatingIsland(c, sb.world, ox, oy, t, app.hoveredTile, null, sb, true);

        // Top-left live telemetry card
        c.brassPanel(10, 32, 108, 44, 0xE6141C32, 0xE60B1020, false);
        String pKey = "preset." + AstralWorldState.PRESET_NAMES[sb.world.getPresetIndex()];
        c.text(16, 37, AstralLocalization.tr(app.locale, pKey), 0xFFFFF0B3, 0, 0.85f, true);
        c.text(16, 50, AstralLocalization.tr(app.locale, "sandbox.pop") + ": " + sb.countFactions(), 0xFF73C9FF, 0, 0.78f, false);
        c.text(16, 61, AstralLocalization.tr(app.locale, "sandbox.rain") + ": " + sb.clouds.size() + "  T:" + sb.totalTicks, 0xFFB5EB8D, 0, 0.72f, false);

        // Preset cycle button
        boolean prHov = app.hoverX >= 10 && app.hoverX < 118 && app.hoverY >= 82 && app.hoverY < 102;
        c.brassPanel(10, 82, 108, 20, prHov ? 0xFF284266 : 0xFF1A2842, 0xFF10182B, prHov);
        c.text(64, 88, AstralLocalization.tr(app.locale, "sandbox.reset"), 0xFFFFF0B3, 1, 0.78f, true);

        // Top-right speed controls (Pause / 1x / 3x / Step)
        int[] speeds = {0, 1, 3, -1};
        int[] sIcons = {12, 11, 13, 14};
        for (int i = 0; i < 4; i++) {
            int bx = 368 + i * 26;
            int by = 32;
            boolean active = (speeds[i] == sb.speed);
            boolean hov = app.hoverX >= bx && app.hoverX < bx + 23 && app.hoverY >= by && app.hoverY < by + 23;
            c.brassPanel(bx, by, 23, 23, active ? 0xFF2D4C6E : 0xFF141C32, 0xFF0B1020, active || hov);
            c.blitSprite(sheet, sIcons[i], 3, bx + 4, by + 4, 15);
        }

        // Bottom 12-brush palette dock
        Brush[] brushes = Brush.values();
        int bw = 36;
        int gap = 2;
        int totalW = brushes.length * bw + (brushes.length - 1) * gap;
        int sx = (W - totalW) / 2;
        int sy = 216;
        c.brassPanel(sx - 6, sy - 6, totalW + 12, 54, 0xEE11182B, 0xEE090E1C, false);
        for (int i = 0; i < brushes.length; i++) {
            Brush b = brushes[i];
            int bx = sx + i * (bw + gap);
            boolean sel = (b == sb.activeBrush);
            boolean hov = app.hoverX >= bx && app.hoverX < bx + bw && app.hoverY >= sy && app.hoverY < sy + 42;
            int lift = sel ? -4 : (hov ? -2 : 0);
            c.brassPanel(bx, sy + lift, bw, 42, sel ? 0xFF2C486E : 0xFF19223B, 0xFF0F1528, sel || hov);
            c.blitSprite(sheet, b.iconX, b.iconY, bx + 10, sy + 5 + lift, 16);
            c.text(bx + bw / 2, sy + 26 + lift, AstralLocalization.tr(app.locale, b.nameKey), sel ? 0xFFFFF0B3 : 0xFFB8C7E6, 1, 0.65f, false);
        }
    }

    private void renderCodex(AstralSandboxApp app, AstralPixelCanvas c, float t) {
        AstralReactionTheater theater = app.theater;
        AstralWorldState stage = theater.buildStage(t);
        drawFloatingIsland(c, stage, isoOriginX(3), isoOriginY(3), t, null, null, null, false);

        c.text(146, 36, AstralLocalization.tr(app.locale, "codex.title"), 0xFFFFF0B3, 1, 1.0f, true);

        // 5 interactive reaction pills under stage
        for (int i = 0; i < AstralReactionTheater.REACTIONS.length; i++) {
            ReactionDemo rd = AstralReactionTheater.REACTIONS[i];
            int bx = 14 + (i % 2) * 134;
            int by = 186 + (i / 2) * 24;
            int bw = (i == 4) ? 268 : 130;
            boolean sel = (i == theater.activeReaction);
            boolean hov = app.hoverX >= bx && app.hoverX < bx + bw && app.hoverY >= by && app.hoverY < by + 20;
            c.brassPanel(bx, by, bw, 20, sel ? 0xFF29486B : 0xFF141C32, 0xFF0C1224, sel || hov);
            c.blitSprite(sheet, rd.iconA, 2, bx + 4, by + 2, 16);
            c.blitSprite(sheet, rd.iconB, 2, bx + 19, by + 2, 16);
            c.text(bx + 38, by + 6, AstralLocalization.tr(app.locale, rd.labelKey), sel ? 0xFFFFF0B3 : 0xFFC5D5F2, 0, 0.72f, true);
        }

        // Right-side official portal cards
        c.text(380, 36, AstralLocalization.tr(app.locale, "portal.title"), 0xFFB5FFFF, 1, 1.0f, true);
        for (int i = 0; i < AstralReactionTheater.PORTALS.length; i++) {
            PortalCard pc = AstralReactionTheater.PORTALS[i];
            int px = 294;
            int py = 54 + i * 38;
            int pw = 172;
            int ph = 32;
            boolean hov = app.hoverX >= px && app.hoverX < px + pw && app.hoverY >= py && app.hoverY < py + ph;
            c.brassPanel(px, py, pw, ph, hov ? 0xFF263B5E : 0xFF141C32, 0xFF0D1324, hov);
            c.fillRect(px + 2, py + 2, 3, ph - 4, pc.accentArgb);
            c.blitSprite(sheet, pc.iconX, pc.iconY, px + 10, py + 8, 16);
            c.text(px + 32, py + 8, AstralLocalization.tr(app.locale, pc.labelKey), hov ? 0xFFFFFFFF : 0xFFFFF0B3, 0, 0.8f, true);
            c.text(px + 32, py + 19, shortHost(pc.url), pc.accentArgb, 0, 0.65f, false);
        }
        if (app.lastPortalNotice != null && t < app.portalNoticeUntil) {
            c.text(380, 248, app.lastPortalNotice, 0xFFB5EB8D, 1, 0.78f, true);
        }
    }

    private void drawFloatingIsland(AstralPixelCanvas c, AstralWorldState world, int ox, int oy, float t,
                                    int[] hovered, AstralExpeditionGame game, AstralGodSandbox sandbox, boolean showGridVoid) {
        int halfW = ISO_TILE_W / 2;
        int halfH = ISO_TILE_H / 2;

        // Pre-pass: draw faint empty-grid outlines underneath any extruded cliffs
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

        // Draw back-to-front so depth sorting is mathematically exact
        for (int sum = 0; sum <= (AstralWorldState.SIZE - 1) * 2; sum++) {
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

                // Left & right extruded cliff faces
                c.fillQuad(cx - halfW, cy, cx, cy + halfH, cx, baseBottom + halfH, cx - halfW, baseBottom, leftCol);
                c.fillQuad(cx, cy + halfH, cx + halfW, cy, cx + halfW, baseBottom, cx, baseBottom + halfH, rightCol);

                // Subtle geological strata stripes on tall cliffs
                if (hLvl >= 2) {
                    c.line(cx - halfW + 1, cy + 5, cx - 1, cy + halfH + 5, 0x440B0F1B);
                    c.line(cx + 1, cy + halfH + 5, cx + halfW - 1, cy + 5, 0x33000000);
                }

                // Top diamond face
                c.fillQuad(cx, cy - halfH, cx + halfW, cy, cx, cy + halfH, cx - halfW, cy, topCol);

                // Crisp sunlit upper-left bevel + shadow lower-right rim
                c.line(cx - halfW, cy, cx, cy - halfH, 0x55FFFFFF);
                c.line(cx, cy - halfH, cx + halfW, cy, 0x33FFE8A3);
                c.line(cx - halfW, cy, cx, cy + halfH, 0x440B0F1B);
                c.line(cx, cy + halfH, cx + halfW, cy, 0x660B0F1B);

                // Highlight valid Expedition targets
                if (game != null && game.canTarget(gx, gy)) {
                    c.line(cx, cy - halfH + 1, cx + halfW - 2, cy, 0x9943CBE0);
                    c.line(cx + halfW - 2, cy, cx, cy + halfH - 1, 0x9943CBE0);
                    c.line(cx, cy + halfH - 1, cx - halfW + 2, cy, 0x9943CBE0);
                    c.line(cx - halfW + 2, cy, cx, cy - halfH + 1, 0x9943CBE0);
                }

                // Hover selection diamond glow
                if (isHov) {
                    c.line(cx, cy - halfH, cx + halfW, cy, 0xFFFFF0B3);
                    c.line(cx + halfW, cy, cx, cy + halfH, 0xFFFFF0B3);
                    c.line(cx, cy + halfH, cx - halfW, cy, 0xFFFFF0B3);
                    c.line(cx - halfW, cy, cx, cy - halfH, 0xFFFFF0B3);
                }

                // Tile surface details & sprites
                if (terrain == AstralWorldState.WATER) {
                    int wave = Math.round((float) Math.sin(t * 3.0f + gx + gy) * 3f);
                    c.line(cx - 5 + wave, cy, cx + 2 + wave, cy, 0x99B5FFFF);
                } else if (terrain == AstralWorldState.TREE_NODE) {
                    c.glowDisc(cx, cy - 12, 18, 0x43CBE0, 72);
                    c.blitSprite(sheet, 13, 1, cx - 10, cy - 22, 20);
                } else if (terrain == AstralWorldState.FOREST) {
                    c.blitSprite(sheet, 10, 1, cx - 8, cy - 16, 16);
                } else if (terrain == AstralWorldState.FIRE) {
                    int f = ((int) (t * 8f) + gx + gy) & 3;
                    c.glowDisc(cx, cy - 6, 13, 0xFF8C24, 64);
                    c.blitSprite(sheet, f, 4, cx - 8, cy - 15, 16);
                } else if (terrain == AstralWorldState.STEAM) {
                    int drift = Math.round((float) Math.sin(t * 2.5f + gx) * 3f);
                    c.blitSprite(sheet, 4 + ((gx + gy) & 1), 4, cx - 8 + drift, cy - 14 - (int) ((t * 6f) % 4), 16, 0.8f);
                } else if (terrain == AstralWorldState.RUIN) {
                    c.blitSprite(sheet, 14, 1, cx - 7, cy - 14, 14);
                }

                // Faction banners
                int fac = world.getFaction(gx, gy);
                if (fac != AstralWorldState.FACTION_NONE) {
                    int sx = fac == AstralWorldState.FACTION_SUN ? 7 : (fac == AstralWorldState.FACTION_FROST ? 8 : 9);
                    c.blitSprite(sheet, sx, 1, cx - 6, cy - 15, 12);
                }

                // Expedition units standing on this tile
                if (game != null) {
                    Unit u = game.unitAt(gx, gy, true);
                    if (u == null) u = game.unitAt(gx, gy, false);
                    if (u != null) {
                        int ubob = Math.round((float) Math.sin(t * 3.2f + u.gx) * 1.3f);
                        // Contact shadow
                        c.fillRect(cx - 5, cy - 1, 10, 3, 0x66000000);
                        c.blitSprite(sheet, u.spriteX, u.spriteY, cx - 9, cy - 19 + ubob, 18);
                        // Compact HP bar
                        c.fillRect(cx - 9, cy - 23 + ubob, 18, 3, 0xFF0A0F1A);
                        int hw = Math.round(16 * (u.hp / (float) u.maxHp));
                        c.fillRect(cx - 8, cy - 22 + ubob, hw, 1, u.hero ? 0xFF64BD65 : 0xFFFF6B57);
                        if (!u.hero) {
                            // Telegraphed enemy intent icon
                            c.blitSprite(sheet, u.intentType, 3, cx - 6, cy - 34 + ubob, 10);
                        }
                    }
                }
            }
        }

        // Drifting storm clouds & falling rain streaks in God Sandbox
        if (sandbox != null) {
            for (StormCloud cl : sandbox.clouds) {
                int[] p = tileCenter(Math.round(cl.gx), Math.round(cl.gy), 4, ox, oy);
                int cx = p[0] + Math.round((cl.gx - Math.round(cl.gx)) * 12f);
                int cy = p[1] - 16;
                c.blitSprite(sheet, 15, 1, cx - 12, cy - 8, 24, 0.85f);
                for (int i = 0; i < 4; i++) {
                    int rx = cx - 8 + i * 5;
                    int ry = cy + 12 + ((int) (t * 48f + i * 7) % 18);
                    c.line(rx, ry, rx - 1, ry + 4, 0xAA73C9FF);
                }
            }
        }
    }

    private void drawTopChrome(AstralSandboxApp app, AstralPixelCanvas c) {
        c.gradientV(0, 0, W, TOP_BAR_H, 0xF018223C, 0xF00E1528);
        c.fillRect(0, TOP_BAR_H - 1, W, 1, 0xFFBE9243);

        // Brand emblem on left
        c.blitSprite(sheet, 13, 1, 7, 4, 16);
        c.text(27, 8, AstralLocalization.tr(app.locale, "title.main"), 0xFFFFF0B3, 0, 0.9f, true);

        // 5 Mode Tabs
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

        // Locale cycler badge & Close button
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

    private static String shortHost(String url) {
        if (url.startsWith("https://")) {
            String rest = url.substring(8);
            int q = rest.indexOf('?');
            return q >= 0 ? rest.substring(0, q) : rest;
        }
        return url;
    }
}
