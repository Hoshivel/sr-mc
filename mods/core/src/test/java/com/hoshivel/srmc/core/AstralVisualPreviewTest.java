package com.hoshivel.srmc.core;

import com.hoshivel.srmc.core.AlchemyTrialEngine.TrialTool;
import com.hoshivel.srmc.core.AstralExpeditionGame.Unit;
import com.hoshivel.srmc.core.AstralGodSandbox.Cataclysm;
import org.junit.Test;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;

import static org.junit.Assert.assertTrue;

/**
 * Generates 6 crisp 960x540 visual preview PNGs (with Java2D CJK typography overlay)
 * into build/previews/ so every v2.0.0 screen can be visually inspected before MC client wiring.
 */
public class AstralVisualPreviewTest {
    @Test
    public void renderVisualPreviews() throws Exception {
        File outDir = new File("build/previews");
        if (!outDir.exists() && !outDir.mkdirs()) {
            throw new IllegalStateException("Cannot create " + outDir.getAbsolutePath());
        }

        AstralWorldState w = new AstralWorldState();
        AstralSandboxApp app = new AstralSandboxApp(w, AstralLocalization.Locale.ZH_TW);
        app.tick(0.08f);

        // 01 - Title Screen (with squad switcher pill & floating diorama)
        app.setScreenMode(0);
        app.onMouseMove(110, 226);
        File p1 = new File(outDir, "01-title.png");
        savePreview(app, p1);
        assertTrue(p1.exists() && p1.length() > 4000);

        // 02 - Expedition v2.0 (Move tiles, Hero Ult Ready, Status Pips, Relics, Structures)
        app.setScreenMode(1);
        app.expedition.showingMap = false;
        app.expedition.grantRelic(ExpeditionRelics.byId(ExpeditionRelics.FROST_MIRROR));
        app.expedition.grantRelic(ExpeditionRelics.byId(ExpeditionRelics.PHOENIX_ASH));
        app.expedition.grantRelic(ExpeditionRelics.byId(ExpeditionRelics.RIFT_COMPASS));
        app.expedition.world.setStructure(2, 4, AstralWorldState.STRUCTURE_CAMPFIRE);
        app.expedition.world.setStructure(4, 3, AstralWorldState.STRUCTURE_SPIKES);
        app.expedition.selectHero(0);
        Unit hakuto = app.expedition.getSelectedHero();
        if (hakuto != null) {
            hakuto.ultCharge = 100;
            hakuto.shield = 6;
        }
        int eIdx = 0;
        for (int i = 0; i < app.expedition.units.size(); i++) {
            Unit u = app.expedition.units.get(i);
            if (!u.hero && u.alive()) {
                if (eIdx == 0) {
                    u.frozenTurns = 1;
                } else if (eIdx == 1) {
                    u.burnTurns = 2;
                } else {
                    u.poisonStacks = 3;
                    u.vulnerableTurns = 1;
                }
                eIdx++;
            }
        }
        app.expedition.moveMode = true;
        app.onMouseMove(22, 182); // Hover Frost Mirror relic to preview tooltip
        File p2 = new File(outDir, "02-expedition-v2.png");
        savePreview(app, p2);
        assertTrue(p2.exists() && p2.length() > 4000);

        // 03 - 10-Node Constellation Map
        app.expedition.moveMode = false;
        app.expedition.constellation.get(0).cleared = true;
        app.openConstellationMap();
        app.onMouseMove(146, 98);
        File p3 = new File(outDir, "03-constellation-10node.png");
        savePreview(app, p3);
        assertTrue(p3.exists() && p3.length() > 4000);

        // 04 - God Sandbox v2.0 (Living Agents, Structures, Cataclysm VFX, MC Biome badge)
        app.setScreenMode(2);
        app.world.applyMcBiome(AstralWorldState.BIOME_MOUNTAIN);
        app.sandbox.ecosystem.reset();
        app.sandbox.ecosystem.seedFromWorld(app.world, new java.util.Random(7L));
        app.sandbox.activeBrush = AstralGodSandbox.Brush.FIRE;
        for (int i = 0; i < 6; i++) {
            app.sandbox.stepSimulation();
            app.sandbox.update(0.08f);
        }
        app.sandbox.triggerCataclysm(Cataclysm.METEOR_SHOWER);
        app.sandbox.update(0.08f);
        app.onMouseMove(212, 232); // Hover Fire brush for tooltip
        File p4 = new File(outDir, "04-god-sandbox-v2.png");
        savePreview(app, p4);
        assertTrue(p4.exists() && p4.length() > 4000);

        // 05 - Alchemy Trials (Mode 3 Sub-tab 1 with stars earned & active puzzle pieces)
        app.setScreenMode(3);
        app.theater.setTab(AstralReactionTheater.TAB_TRIALS);
        app.theater.trials.selectTrial(0);
        app.theater.trials.applyTool(TrialTool.FIRE, 3, 3);
        app.theater.trials.applyTool(TrialTool.FIRE, 3, 3);
        app.theater.trials.selectTrial(2);
        app.theater.trials.applyTool(TrialTool.FIRE, 4, 2);
        app.theater.trials.selectTrial(4); // Gale Abyss with 2 Golems on elevated pillars
        app.onMouseMove(175, 118);
        File p5 = new File(outDir, "05-alchemy-trials.png");
        savePreview(app, p5);
        assertTrue(p5.exists() && p5.length() > 4000);

        // 06 - Reaction Codex & Official Portals (Mode 3 Sub-tab 0)
        app.theater.setTab(AstralReactionTheater.TAB_CODEX);
        app.timeSeconds = 2.6f;
        app.theater.selectReaction(1);
        app.onMouseMove(340, 72);
        File p6 = new File(outDir, "06-codex-portal.png");
        savePreview(app, p6);
        assertTrue(p6.exists() && p6.length() > 4000);
    }

    private void savePreview(AstralSandboxApp app, File target) throws Exception {
        AstralPixelCanvas c = app.renderFrame();
        BufferedImage raw = new BufferedImage(c.width, c.height, BufferedImage.TYPE_INT_ARGB);
        raw.setRGB(0, 0, c.width, c.height, c.pixels, 0, c.width);

        int scale = 2;
        BufferedImage out = new BufferedImage(c.width * scale, c.height * scale, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.drawImage(raw, 0, 0, c.width * scale, c.height * scale, null);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        String fontName = pickCjkFont();
        for (AstralPixelCanvas.TextCommand tc : c.getTextCommands()) {
            int pxSize = Math.max(9, Math.round(11 * tc.scale * scale * 0.85f));
            g.setFont(new Font(fontName, Font.BOLD, pxSize));
            FontMetrics fm = g.getFontMetrics();
            int tw = fm.stringWidth(tc.text);
            int tx = tc.x * scale;
            if (tc.align == 1) tx -= tw / 2;
            else if (tc.align == 2) tx -= tw;
            int ty = tc.y * scale + fm.getAscent() - 2;
            if (tc.shadow) {
                g.setColor(new Color(0, 0, 0, 190));
                g.drawString(tc.text, tx + 2, ty + 2);
            }
            g.setColor(new Color(tc.argb, true));
            g.drawString(tc.text, tx, ty);
        }
        g.dispose();
        ImageIO.write(out, "PNG", target);
    }

    private String pickCjkFont() {
        String[] candidates = {"Noto Sans CJK TC", "Noto Sans CJK SC", "Noto Sans CJK JP", "SansSerif"};
        GraphicsEnvironment ge = GraphicsEnvironment.getLocalGraphicsEnvironment();
        String[] available = ge.getAvailableFontFamilyNames();
        for (String want : candidates) {
            for (String have : available) {
                if (have.equalsIgnoreCase(want)) return have;
            }
        }
        return Font.SANS_SERIF;
    }
}
