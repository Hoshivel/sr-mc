package com.hoshivel.srmc.core;

import org.junit.Test;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * Generates 960x540 visual preview PNGs (with Java2D CJK typography overlay)
 * into build/previews/ so aesthetics can be inspected before MC client wiring.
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
        app.tick(0.05f);

        // 01 - Title Screen
        app.setScreenMode(0);
        app.onMouseMove(110, 226);
        savePreview(app, new File(outDir, "01-title.png"));

        // 02 - Expedition Tactics
        app.setScreenMode(1);
        app.expedition.showingMap = false;
        app.onMouseMove(274, 108);
        savePreview(app, new File(outDir, "02-expedition.png"));

        // 03 - Constellation Map
        app.openConstellationMap();
        app.onMouseMove(198, 104);
        savePreview(app, new File(outDir, "03-constellation.png"));

        // 04 - God Sandbox
        app.setScreenMode(2);
        app.sandbox.activeBrush = AstralGodSandbox.Brush.FIRE;
        app.sandbox.stepSimulation();
        app.sandbox.stepSimulation();
        app.onMouseMove(250, 112);
        savePreview(app, new File(outDir, "04-god-sandbox.png"));

        // 05 - Reaction Codex & Portals
        app.setScreenMode(3);
        app.timeSeconds = 2.6f;
        app.theater.selectReaction(1);
        app.onMouseMove(340, 70);
        savePreview(app, new File(outDir, "05-codex.png"));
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
