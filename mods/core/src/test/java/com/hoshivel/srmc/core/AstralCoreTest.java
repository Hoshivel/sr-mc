package com.hoshivel.srmc.core;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * Unit tests for sr-mc v1.0.0 pure-Java-8 core: codec, localization, gameplay, sandbox, portals.
 */
public class AstralCoreTest {
    @Test
    public void localizationHasExactFourLocaleParity() {
        assertTrue("All four locales must have identical key sets", AstralLocalization.hasExactParity());
        for (String key : AstralLocalization.keys()) {
            for (AstralLocalization.Locale loc : AstralLocalization.Locale.values()) {
                String val = AstralLocalization.tr(loc, key);
                assertNotNull(val);
                assertFalse("Empty translation for " + loc + ":" + key, val.trim().isEmpty());
                assertNotEquals("Missing translation for " + loc + ":" + key, key, val);
            }
        }
    }

    @Test
    public void worldStateCodecRoundTripAndStrictRejection() {
        AstralWorldState w = new AstralWorldState();
        w.applyPreset(2);
        w.setMode(2);
        w.setStage(4);
        w.setTerrain(3, 4, AstralWorldState.FIRE);
        w.setHeight(3, 4, 4);
        w.setFaction(3, 4, AstralWorldState.FACTION_SUN);

        String encoded = w.encode();
        assertTrue(encoded.startsWith("SR1|"));
        assertTrue(encoded.length() < SrConstants.MAX_STATE_LENGTH);
        assertTrue(AstralWorldState.isValidEncoded(encoded));

        AstralWorldState decoded = AstralWorldState.decode(encoded);
        assertEquals(2, decoded.getMode());
        assertEquals(2, decoded.getPresetIndex());
        assertEquals(4, decoded.getStage());
        assertEquals(AstralWorldState.FIRE, decoded.getTerrain(3, 4));
        assertEquals(4, decoded.getHeight(3, 4));
        assertEquals(AstralWorldState.FACTION_SUN, decoded.getFaction(3, 4));

        // Reject malformed or oversized strings
        assertFalse(AstralWorldState.isValidEncoded(null));
        assertFalse(AstralWorldState.isValidEncoded(""));
        assertFalse(AstralWorldState.isValidEncoded("SR2|0|0|0|a|b|c"));
        assertFalse(AstralWorldState.isValidEncoded("SR1|9|0|0|" + encoded.substring(10)));
        StringBuilder huge = new StringBuilder();
        for (int i = 0; i < SrConstants.MAX_STATE_LENGTH + 10; i++) huge.append('a');
        assertFalse(AstralWorldState.isValidEncoded(huge.toString()));
    }

    @Test
    public void pixelCanvasAbgrConversionSwapsRedAndBlue() {
        AstralPixelCanvas c = new AstralPixelCanvas(2, 1);
        c.pixels[0] = 0xFFFF8C24; // orange fire ARGB
        c.pixels[1] = 0xFF73C9FF; // cyan frost ARGB
        int[] abgr = c.toAbgrPixels();
        assertEquals(0xFF248CFF, abgr[0]);
        assertEquals(0xFFFFC973, abgr[1]);
    }

    @Test
    public void expeditionGameplayAndReactionsWork() {
        AstralWorldState w = new AstralWorldState();
        AstralExpeditionGame g = new AstralExpeditionGame(w, 42L);
        assertEquals(6, g.hand.size());
        assertEquals(3, countSide(g, true));
        assertEquals(3, countSide(g, false));

        int startTurn = g.turn;
        g.endTurn();
        assertEquals(startTurn + 1, g.turn);
        assertEquals(g.maxEnergy, g.energy);
    }

    @Test
    public void godSandboxHydrologyAndFactionsAdvance() {
        AstralWorldState w = new AstralWorldState();
        AstralGodSandbox sb = new AstralGodSandbox(w, 99L);
        sb.activeBrush = AstralGodSandbox.Brush.SUN;
        sb.applyBrush(4, 4);
        assertEquals(AstralWorldState.FACTION_SUN, w.getFaction(4, 4));
        int before = sb.totalTicks;
        for (int i = 0; i < 6; i++) {
            sb.stepSimulation();
        }
        assertEquals(before + 6, sb.totalTicks);
        assertTrue(sb.countFactions() > 0);
    }

    @Test
    public void dioramaAndUrlAllowlistValid() {
        AstralWorldState w = new AstralWorldState();
        assertTrue(DioramaScene.build(w, 1.25f).size() > 30);
        assertTrue(SrConstants.isAllowedUrl(SrConstants.URL_DEMO));
        assertTrue(SrConstants.isAllowedUrl(SrConstants.URL_SITE));
        assertFalse(SrConstants.isAllowedUrl("https://evil.example/"));
        assertFalse(SrConstants.isAllowedUrl("javascript:alert(1)"));
    }

    private int countSide(AstralExpeditionGame g, boolean hero) {
        int n = 0;
        for (AstralExpeditionGame.Unit u : g.units) {
            if (u.hero == hero && u.alive()) n++;
        }
        return n;
    }
}
