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
}
