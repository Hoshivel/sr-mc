package com.hoshivel.srmc.core;

import org.junit.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.*;

public class ArenaSpecTest {
    @Test
    public void verifySkyClearanceChecksAll7406Blocks() {
        final Set<String> visited = new HashSet<String>();
        boolean ok = ArenaSpec.verifySkyClearance(
            100, 88, 100,
            (x, y, z) -> true,
            (x, y, z) -> {
                visited.add(x + "," + y + "," + z);
                return true;
            }
        );
        assertTrue(ok);
        assertEquals(ArenaSpec.VOLUME_BLOCKS, visited.size());
    }

    @Test
    public void verifySkyClearanceRejectsObstacleAndUnloadedCorner() {
        assertFalse(ArenaSpec.verifySkyClearance(
            0, 88, 0,
            (x, y, z) -> true,
            (x, y, z) -> !(x == 1 && y == 90 && z == 1)
        ));
        assertFalse(ArenaSpec.verifySkyClearance(
            0, 88, 0,
            (x, y, z) -> !(x == 11 && y == 97 && z == 11),
            (x, y, z) -> true
        ));
    }

    @Test
    public void fourOriginsStayInBoundsAndFirstThreeIsolateWorldOrigin() {
        int[][] origins = new int[][]{
            {100, 64, 100},
            {-240, 72, -180},
            {0, 100, 0},
            {0, -24, 0},
        };
        for (int i = 0; i < origins.length; i++) {
            int cx = origins[i][0];
            int cy = origins[i][1] + ArenaSpec.ORIGIN_Y_OFFSET;
            int cz = origins[i][2];
            boolean touchedZero = false;
            Map<String, ArenaSpec.BlockKind> world = new HashMap<String, ArenaSpec.BlockKind>();

            for (ArenaSpec.RegionFill f : ArenaSpec.FILLS) {
                for (int x = f.x1; x <= f.x2; x++) {
                    for (int y = f.y1; y <= f.y2; y++) {
                        for (int z = f.z1; z <= f.z2; z++) {
                            assertTrue(x >= ArenaSpec.MIN_X && x <= ArenaSpec.MAX_X);
                            assertTrue(y >= ArenaSpec.MIN_Y && y <= ArenaSpec.MAX_Y);
                            assertTrue(z >= ArenaSpec.MIN_Z && z <= ArenaSpec.MAX_Z);
                            if (cx + x == 0 && cy + y == 0 && cz + z == 0) touchedZero = true;
                            world.put((cx + x) + "," + (cy + y) + "," + (cz + z), f.kind);
                        }
                    }
                }
            }
            for (ArenaSpec.SingleBlock s : ArenaSpec.SINGLES) {
                assertTrue(s.x >= ArenaSpec.MIN_X && s.x <= ArenaSpec.MAX_X);
                assertTrue(s.y >= ArenaSpec.MIN_Y && s.y <= ArenaSpec.MAX_Y);
                assertTrue(s.z >= ArenaSpec.MIN_Z && s.z <= ArenaSpec.MAX_Z);
                if (cx + s.x == 0 && cy + s.y == 0 && cz + s.z == 0) touchedZero = true;
                world.put((cx + s.x) + "," + (cy + s.y) + "," + (cz + s.z), s.kind);
            }

            if (i < 3) {
                assertFalse("Origin " + i + " must not touch (0,0,0)", touchedZero);
            }
            assertEquals(
                ArenaSpec.BlockKind.MOSS_SURFACE,
                world.get((cx + ArenaSpec.LANDING_REL_X) + "," + (cy + ArenaSpec.LANDING_REL_Y) + "," + (cz + ArenaSpec.LANDING_REL_Z))
            );
            assertEquals(
                ArenaSpec.BlockKind.AIR,
                world.get((cx + ArenaSpec.LANDING_REL_X) + "," + (cy + ArenaSpec.LANDING_REL_Y + 1) + "," + (cz + ArenaSpec.LANDING_REL_Z))
            );
        }
    }
}
