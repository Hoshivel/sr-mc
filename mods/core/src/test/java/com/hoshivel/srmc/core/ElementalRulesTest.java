package com.hoshivel.srmc.core;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.*;

public class ElementalRulesTest {
    @Test
    public void wallAxisCoversAllYawAnglesCleanly() {
        assertTrue(ElementalRules.isWallAlongX(0.0f));
        assertTrue(ElementalRules.isWallAlongX(-45.0f));
        assertFalse(ElementalRules.isWallAlongX(45.0f));
        assertFalse(ElementalRules.isWallAlongX(90.0f));
        assertTrue(ElementalRules.isWallAlongX(135.0f));
        assertTrue(ElementalRules.isWallAlongX(180.0f));
        assertTrue(ElementalRules.isWallAlongX(-180.0f));
        assertFalse(ElementalRules.isWallAlongX(-90.0f));
        assertEquals(9, ElementalRules.buildWallOffsets(0.0f).size());
        assertEquals(9, ElementalRules.buildWallOffsets(90.0f).size());
    }

    @Test
    public void wildfireSpreadCapsAtThreeRings() {
        List<ElementalRules.BlockCoord> plan = ElementalRules.planWildfireSpread(
            0, 64, 0,
            ElementalRules.MAX_WILDFIRE_RINGS,
            (x, y, z) -> y == 64 && Math.abs(x) <= 10 && Math.abs(z) <= 10
        );
        assertFalse(plan.isEmpty());
        for (ElementalRules.BlockCoord c : plan) {
            assertTrue("Ring exceeded 3: " + c.ring, c.ring >= 1 && c.ring <= 3);
            assertTrue("Distance exceeded 3", Math.max(Math.abs(c.x), Math.abs(c.z)) <= 3);
        }
    }

    @Test
    public void reactionThresholdsMatchSpec() {
        assertFalse(ElementalRules.shouldTriggerShatter(2));
        assertTrue(ElementalRules.shouldTriggerShatter(3));
        assertFalse(ElementalRules.shouldTriggerVineBurn(0));
        assertTrue(ElementalRules.shouldTriggerVineBurn(1));
    }

    @Test
    public void riftAndBlessingConstantsWork() {
        assertEquals(ElementalRules.COOLDOWN_RIFT, SrConstants.runeCooldownTicks(SrConstants.RUNE_RIFT));
        assertEquals("界躍 · 震退符印", SrConstants.runeDisplayName(SrConstants.RUNE_RIFT));
        assertEquals(12, ElementalRules.effectiveCooldown(12, SrConstants.BLESSING_NONE));
        assertEquals(8, ElementalRules.effectiveCooldown(12, SrConstants.BLESSING_SWIFT));
        assertEquals(4, ElementalRules.effectiveCooldown(4, SrConstants.BLESSING_SWIFT));
        assertEquals("野火增幅", SrConstants.blessingDisplayName(SrConstants.BLESSING_WILDFIRE));
        assertEquals("永凍碎裂", SrConstants.blessingDisplayName(SrConstants.BLESSING_PERMAFROST));
        assertEquals("疾風躍動", SrConstants.blessingDisplayName(SrConstants.BLESSING_SWIFT));
    }
}
