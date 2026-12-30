package com.hoshivel.srmc.core;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure-data 3D miniature hologram geometry generated from AstralWorldState.
 * Rendered floating above the placed Astral Sandbox Table across all 9 MC loaders.
 */
public final class DioramaScene {
    public static final class Box {
        public final float x, y, z;
        public final float w, h, d;
        public final int argb;
        public final boolean emissive;

        public Box(float x, float y, float z, float w, float h, float d, int argb, boolean emissive) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.w = w;
            this.h = h;
            this.d = d;
            this.argb = argb;
            this.emissive = emissive;
        }
    }

    private DioramaScene() {
    }

    /**
     * Builds centered 3D prism boxes in local block space (spanning roughly -0.42..0.42 on XZ, 0..0.65 on Y).
     */
    public static List<Box> build(AstralWorldState state, float timeSeconds) {
        List<Box> boxes = new ArrayList<Box>(128);
        if (state == null) {
            state = new AstralWorldState();
        }
        float cell = 0.76f / AstralWorldState.SIZE;
        float half = 0.38f;
        float bob = (float) Math.sin(timeSeconds * 1.8f) * 0.025f;

        // Floating brass pedestal ring under the island
        boxes.add(new Box(-0.34f, 0.04f + bob * 0.5f, -0.34f, 0.68f, 0.018f, 0.022f, 0xFFE5C372, true));
        boxes.add(new Box(-0.34f, 0.04f + bob * 0.5f, 0.318f, 0.68f, 0.018f, 0.022f, 0xFFE5C372, true));
        boxes.add(new Box(-0.34f, 0.04f + bob * 0.5f, -0.34f, 0.022f, 0.018f, 0.68f, 0xFFBE9243, true));
        boxes.add(new Box(0.318f, 0.04f + bob * 0.5f, -0.34f, 0.022f, 0.018f, 0.68f, 0xFFBE9243, true));

        for (int gz = 0; gz < AstralWorldState.SIZE; gz++) {
            for (int gx = 0; gx < AstralWorldState.SIZE; gx++) {
                int t = state.getTerrain(gx, gz);
                if (t == AstralWorldState.VOID) {
                    continue;
                }
                int hLvl = state.getHeight(gx, gz);
                float bx = -half + gx * cell;
                float bz = -half + gz * cell;
                float bh = 0.045f + hLvl * 0.048f;
                float by = 0.09f + bob;
                int col = colorForTerrain(t, timeSeconds, gx + gz);
                boolean em = (t == AstralWorldState.FIRE || t == AstralWorldState.TREE_NODE || t == AstralWorldState.WATER || t == AstralWorldState.ICE);
                boxes.add(new Box(bx + 0.004f, by, bz + 0.004f, cell - 0.008f, bh, cell - 0.008f, col, em));

                // Miniature trees / crystalline World Tree / faction banners
                float topY = by + bh;
                if (t == AstralWorldState.TREE_NODE) {
                    // Golden trunk + glowing teal/frost/void crystal crown
                    boxes.add(new Box(bx + cell * 0.34f, topY, bz + cell * 0.34f, cell * 0.32f, 0.14f, cell * 0.32f, 0xFFE5C372, true));
                    boxes.add(new Box(bx - cell * 0.15f, topY + 0.12f, bz - cell * 0.15f, cell * 1.3f, 0.09f, cell * 1.3f, 0xFF43CBE0, true));
                    boxes.add(new Box(bx + cell * 0.08f, topY + 0.21f, bz + cell * 0.08f, cell * 0.84f, 0.08f, cell * 0.84f, 0xFFB5FFFF, true));
                } else if (t == AstralWorldState.FOREST) {
                    boxes.add(new Box(bx + cell * 0.2f, topY, bz + cell * 0.2f, cell * 0.6f, 0.085f, cell * 0.6f, 0xFF64BD65, false));
                } else if (t == AstralWorldState.FIRE) {
                    float flicker = 0.06f + (float) Math.abs(Math.sin(timeSeconds * 8.0f + gx * 1.7f + gz)) * 0.06f;
                    boxes.add(new Box(bx + cell * 0.22f, topY, bz + cell * 0.22f, cell * 0.56f, flicker, cell * 0.56f, 0xFFFFE670, true));
                } else if (t == AstralWorldState.STEAM) {
                    float rise = (float) ((timeSeconds * 0.09f + (gx + gz) * 0.13f) % 0.14f);
                    boxes.add(new Box(bx + cell * 0.18f, topY + rise, bz + cell * 0.18f, cell * 0.64f, 0.045f, cell * 0.64f, 0xCCE6F7FF, true));
                }

                int f = state.getFaction(gx, gz);
                if (f != AstralWorldState.FACTION_NONE) {
                    int fc = f == AstralWorldState.FACTION_SUN ? 0xFFFF8C24 : (f == AstralWorldState.FACTION_FROST ? 0xFF73C9FF : 0xFF9D5EFF);
                    boxes.add(new Box(bx + cell * 0.36f, topY, bz + cell * 0.36f, cell * 0.28f, 0.11f, cell * 0.28f, fc, true));
                }
            }
        }

        // Orbiting luminous star crystals circling the diorama
        for (int i = 0; i < 4; i++) {
            float ang = timeSeconds * 1.15f + i * 1.5707963f;
            float ox = (float) Math.cos(ang) * 0.43f - 0.025f;
            float oz = (float) Math.sin(ang) * 0.43f - 0.025f;
            float oy = 0.28f + (float) Math.sin(timeSeconds * 2.5f + i) * 0.06f;
            int sc = i == 0 ? 0xFFFFE670 : (i == 1 ? 0xFF73C9FF : (i == 2 ? 0xFFB5FFFF : 0xFFE2C4FF));
            boxes.add(new Box(ox, oy, oz, 0.048f, 0.048f, 0.048f, sc, true));
        }

        return boxes;
    }

    public static int colorForTerrain(int t, float time, int seed) {
        switch (t) {
            case AstralWorldState.GRASS: return (seed % 2 == 0) ? 0xFF3E9C58 : 0xFF4EB365;
            case AstralWorldState.FOREST: return 0xFF287343;
            case AstralWorldState.SNOW: return 0xFFE6F4FF;
            case AstralWorldState.WATER: return Math.sin(time * 3.0 + seed) > 0 ? 0xFF2EA9C9 : 0xFF1F87A3;
            case AstralWorldState.STEAM: return 0xFFD9EEF5;
            case AstralWorldState.FIRE: return Math.sin(time * 6.5 + seed) > 0 ? 0xFFFF8C24 : 0xFFDF4D1F;
            case AstralWorldState.STONE: return 0xFF60708A;
            case AstralWorldState.SAND: return 0xFFD4AD68;
            case AstralWorldState.RUIN: return 0xFF344363;
            case AstralWorldState.ICE: return 0xFF73C9FF;
            case AstralWorldState.ASH: return 0xFF3A3132;
            case AstralWorldState.TREE_NODE: return 0xFF2FA196;
            default: return 0xFF1B2338;
        }
    }
}
