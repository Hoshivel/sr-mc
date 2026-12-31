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
     * Builds centered 3D prism boxes in local block space (spanning roughly -0.46..0.46 on XZ, 0..0.65 on Y).
     */
    public static List<Box> build(AstralWorldState state, float timeSeconds) {
        List<Box> boxes = new ArrayList<Box>(220);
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

        // Outer elemental blessing aura ring colored by dominant element
        AstralWorldBridge.AuraType dominant = AstralWorldBridge.dominantElement(state);
        addElementalAuraRing(boxes, dominant, state.getBlessingId() > 0, timeSeconds, bob);

        for (int gz = 0; gz < AstralWorldState.SIZE; gz++) {
            for (int gx = 0; gx < AstralWorldState.SIZE; gx++) {
                int t = state.getTerrain(gx, gz);
                int s = state.getStructure(gx, gz);
                int f = state.getFaction(gx, gz);
                if (t == AstralWorldState.VOID && s == AstralWorldState.STRUCTURE_NONE && f == AstralWorldState.FACTION_NONE) {
                    continue;
                }
                float bx = -half + gx * cell;
                float bz = -half + gz * cell;
                float by = 0.09f + bob;
                float topY = by + 0.045f;

                if (t != AstralWorldState.VOID) {
                    int hLvl = state.getHeight(gx, gz);
                    float bh = 0.045f + hLvl * 0.048f;
                    int col = colorForTerrain(t, timeSeconds, gx + gz);
                    boolean em = (t == AstralWorldState.FIRE || t == AstralWorldState.TREE_NODE
                            || t == AstralWorldState.WATER || t == AstralWorldState.ICE);
                    boxes.add(new Box(bx + 0.004f, by, bz + 0.004f, cell - 0.008f, bh, cell - 0.008f, col, em));
                    topY = by + bh;

                    // Terrain props (skip dense canopy if a structure sits on the tile)
                    if (t == AstralWorldState.TREE_NODE) {
                        boxes.add(new Box(bx + cell * 0.34f, topY, bz + cell * 0.34f, cell * 0.32f, 0.14f, cell * 0.32f, 0xFFE5C372, true));
                        boxes.add(new Box(bx - cell * 0.15f, topY + 0.12f, bz - cell * 0.15f, cell * 1.3f, 0.09f, cell * 1.3f, 0xFF43CBE0, true));
                        boxes.add(new Box(bx + cell * 0.08f, topY + 0.21f, bz + cell * 0.08f, cell * 0.84f, 0.08f, cell * 0.84f, 0xFFB5FFFF, true));
                    } else if (t == AstralWorldState.FOREST && s == AstralWorldState.STRUCTURE_NONE) {
                        boxes.add(new Box(bx + cell * 0.2f, topY, bz + cell * 0.2f, cell * 0.6f, 0.085f, cell * 0.6f, 0xFF64BD65, false));
                    } else if (t == AstralWorldState.FIRE && s == AstralWorldState.STRUCTURE_NONE) {
                        float flicker = 0.06f + (float) Math.abs(Math.sin(timeSeconds * 8.0f + gx * 1.7f + gz)) * 0.06f;
                        boxes.add(new Box(bx + cell * 0.22f, topY, bz + cell * 0.22f, cell * 0.56f, flicker, cell * 0.56f, 0xFFFFE670, true));
                    } else if (t == AstralWorldState.STEAM) {
                        float rise = positiveMod(timeSeconds * 0.09f + (gx + gz) * 0.13f, 0.14f);
                        boxes.add(new Box(bx + cell * 0.18f, topY + rise, bz + cell * 0.18f, cell * 0.64f, 0.045f, cell * 0.64f, 0xCCE6F7FF, true));
                    }
                }

                // Miniature 3D structures
                if (s != AstralWorldState.STRUCTURE_NONE) {
                    addStructure(boxes, state, gx, gz, s, bx, topY, bz, cell, timeSeconds);
                }

                // Subtle miniature voxel settler & fluttering banner on faction tiles
                if (f != AstralWorldState.FACTION_NONE) {
                    addFactionSettlerAndBanner(boxes, f, bx, topY, bz, cell, s != AstralWorldState.STRUCTURE_NONE, timeSeconds, gx + gz * 3);
                }
            }
        }

        // Animated drifting 3D holographic storm clouds above the floating island
        addDriftingClouds(boxes, dominant, timeSeconds, bob);

        // Orbiting luminous star crystals circling the diorama
        int domCol = AstralWorldBridge.auraColorArgb(dominant);
        for (int i = 0; i < 4; i++) {
            float ang = timeSeconds * 1.15f + i * 1.5707963f;
            float ox = (float) Math.cos(ang) * 0.43f - 0.024f;
            float oz = (float) Math.sin(ang) * 0.43f - 0.024f;
            float oy = 0.28f + (float) Math.sin(timeSeconds * 2.5f + i) * 0.06f;
            int sc = i == 0 ? domCol : (i == 1 ? 0xFF73C9FF : (i == 2 ? 0xFFB5FFFF : 0xFFE2C4FF));
            boxes.add(new Box(ox, oy, oz, 0.046f, 0.046f, 0.046f, sc, true));
        }

        return boxes;
    }

    private static void addElementalAuraRing(List<Box> boxes, AstralWorldBridge.AuraType dominant,
                                             boolean blessed, float timeSeconds, float bob) {
        int baseColor = AstralWorldBridge.auraColorArgb(dominant);
        int accentColor = AstralWorldBridge.auraAccentArgb(dominant);
        int segAlpha = dominant == AstralWorldBridge.AuraType.NONE ? 0x66 : (blessed ? 0xCC : 0xA8);
        int ringArgb = (segAlpha << 24) | (baseColor & 0x00FFFFFF);
        int pipArgb = (0xEE << 24) | (accentColor & 0x00FFFFFF);

        float radius = 0.44f;
        float ringY = 0.056f + bob * 0.65f;
        int segments = 12;
        float spin = timeSeconds * 0.45f;
        for (int i = 0; i < segments; i++) {
            float ang = spin + (float) (i * (Math.PI * 2.0 / segments));
            float cx = (float) Math.cos(ang) * radius;
            float cz = (float) Math.sin(ang) * radius;
            float wave = (float) Math.sin(timeSeconds * 3.0f + i * 0.9f) * 0.008f;
            boolean cardinal = (i % 3 == 0);
            float sz = cardinal ? 0.044f : 0.036f;
            float sh = cardinal ? 0.022f : 0.014f;
            boxes.add(new Box(cx - sz * 0.5f, ringY + wave, cz - sz * 0.5f, sz, sh, sz, cardinal ? pipArgb : ringArgb, true));
        }
    }

    private static void addStructure(List<Box> boxes, AstralWorldState state, int gx, int gz, int structure,
                                     float bx, float topY, float bz, float cell, float timeSeconds) {
        switch (structure) {
            case AstralWorldState.STRUCTURE_CAMPFIRE: {
                // Crossed timber logs
                boxes.add(new Box(bx + cell * 0.14f, topY, bz + cell * 0.40f, cell * 0.72f, 0.016f, cell * 0.20f, 0xFF5A371E, false));
                boxes.add(new Box(bx + cell * 0.40f, topY + 0.006f, bz + cell * 0.14f, cell * 0.20f, 0.016f, cell * 0.72f, 0xFF472A15, false));
                // Glowing coals
                boxes.add(new Box(bx + cell * 0.26f, topY + 0.014f, bz + cell * 0.26f, cell * 0.48f, 0.012f, cell * 0.48f, 0xFFCC3E1D, true));
                // Animated flickering flame tongues
                float outerH = 0.052f + (float) Math.abs(Math.sin(timeSeconds * 10.5f + gx * 2.3f + gz * 1.7f)) * 0.042f;
                float innerH = 0.030f + (float) Math.abs(Math.cos(timeSeconds * 13.0f + gx + gz * 2.1f)) * 0.028f;
                boxes.add(new Box(bx + cell * 0.28f, topY + 0.022f, bz + cell * 0.28f, cell * 0.44f, outerH, cell * 0.44f, 0xFFFF8C24, true));
                boxes.add(new Box(bx + cell * 0.36f, topY + 0.028f, bz + cell * 0.36f, cell * 0.28f, innerH, cell * 0.28f, 0xFFFFE670, true));
                break;
            }
            case AstralWorldState.STRUCTURE_TOWER: {
                // Stone base & tall watchtower shaft
                boxes.add(new Box(bx + cell * 0.16f, topY, bz + cell * 0.16f, cell * 0.68f, 0.028f, cell * 0.68f, 0xFF4A5568, false));
                boxes.add(new Box(bx + cell * 0.24f, topY + 0.028f, bz + cell * 0.24f, cell * 0.52f, 0.112f, cell * 0.52f, 0xFF637085, false));
                // Gold parapet ring & 4 corner crenellations
                boxes.add(new Box(bx + cell * 0.16f, topY + 0.140f, bz + cell * 0.16f, cell * 0.68f, 0.020f, cell * 0.68f, 0xFFBE9243, true));
                float merlon = cell * 0.20f;
                boxes.add(new Box(bx + cell * 0.16f, topY + 0.160f, bz + cell * 0.16f, merlon, 0.020f, merlon, 0xFFE5C372, true));
                boxes.add(new Box(bx + cell * 0.64f, topY + 0.160f, bz + cell * 0.16f, merlon, 0.020f, merlon, 0xFFE5C372, true));
                boxes.add(new Box(bx + cell * 0.16f, topY + 0.160f, bz + cell * 0.64f, merlon, 0.020f, merlon, 0xFFE5C372, true));
                boxes.add(new Box(bx + cell * 0.64f, topY + 0.160f, bz + cell * 0.64f, merlon, 0.020f, merlon, 0xFFE5C372, true));
                // Warm watchtower beacon lantern
                float glowH = 0.026f + (float) Math.abs(Math.sin(timeSeconds * 4.0f + gx + gz)) * 0.012f;
                boxes.add(new Box(bx + cell * 0.38f, topY + 0.160f, bz + cell * 0.38f, cell * 0.24f, glowH, cell * 0.24f, 0xFFFFF0B3, true));
                break;
            }
            case AstralWorldState.STRUCTURE_BRIDGE: {
                boolean spanZ = isLand(state, gx, gz - 1) && isLand(state, gx, gz + 1)
                        && !(isLand(state, gx - 1, gz) && isLand(state, gx + 1, gz));
                if (spanZ) {
                    // Arched Starwood Bridge spanning along Z
                    boxes.add(new Box(bx + cell * 0.16f, topY, bz + cell * 0.04f, cell * 0.68f, 0.024f, cell * 0.22f, 0xFF866126, false));
                    boxes.add(new Box(bx + cell * 0.16f, topY, bz + cell * 0.74f, cell * 0.68f, 0.024f, cell * 0.22f, 0xFF866126, false));
                    boxes.add(new Box(bx + cell * 0.16f, topY + 0.022f, bz + cell * 0.16f, cell * 0.68f, 0.020f, cell * 0.68f, 0xFFBE9243, false));
                    boxes.add(new Box(bx + cell * 0.14f, topY + 0.040f, bz + cell * 0.08f, cell * 0.10f, 0.020f, cell * 0.84f, 0xFFE5C372, true));
                    boxes.add(new Box(bx + cell * 0.76f, topY + 0.040f, bz + cell * 0.08f, cell * 0.10f, 0.020f, cell * 0.84f, 0xFFE5C372, true));
                } else {
                    // Arched Starwood Bridge spanning along X
                    boxes.add(new Box(bx + cell * 0.04f, topY, bz + cell * 0.16f, cell * 0.22f, 0.024f, cell * 0.68f, 0xFF866126, false));
                    boxes.add(new Box(bx + cell * 0.74f, topY, bz + cell * 0.16f, cell * 0.22f, 0.024f, cell * 0.68f, 0xFF866126, false));
                    boxes.add(new Box(bx + cell * 0.16f, topY + 0.022f, bz + cell * 0.16f, cell * 0.68f, 0.020f, cell * 0.68f, 0xFFBE9243, false));
                    boxes.add(new Box(bx + cell * 0.08f, topY + 0.040f, bz + cell * 0.14f, cell * 0.84f, 0.020f, cell * 0.10f, 0xFFE5C372, true));
                    boxes.add(new Box(bx + cell * 0.08f, topY + 0.040f, bz + cell * 0.76f, cell * 0.84f, 0.020f, cell * 0.10f, 0xFFE5C372, true));
                }
                break;
            }
            case AstralWorldState.STRUCTURE_SPIKES: {
                boxes.add(new Box(bx + cell * 0.12f, topY, bz + cell * 0.12f, cell * 0.76f, 0.012f, cell * 0.76f, 0xFF2B3654, false));
                float[] offsets = {0.20f, 0.62f};
                for (int ix = 0; ix < offsets.length; ix++) {
                    for (int iz = 0; iz < offsets.length; iz++) {
                        float sx = bx + cell * offsets[ix];
                        float sz = bz + cell * offsets[iz];
                        boxes.add(new Box(sx, topY + 0.012f, sz, cell * 0.18f, 0.052f, cell * 0.18f, 0xFF4A5A78, false));
                        boxes.add(new Box(sx + cell * 0.04f, topY + 0.064f, sz + cell * 0.04f, cell * 0.10f, 0.028f, cell * 0.10f, 0xFFD6EAFF, true));
                    }
                }
                break;
            }
            case AstralWorldState.STRUCTURE_SHRINE: {
                // Stepped altar plinth
                boxes.add(new Box(bx + cell * 0.14f, topY, bz + cell * 0.14f, cell * 0.72f, 0.020f, cell * 0.72f, 0xFF1B2338, false));
                boxes.add(new Box(bx + cell * 0.24f, topY + 0.020f, bz + cell * 0.24f, cell * 0.52f, 0.016f, cell * 0.52f, 0xFFBE9243, true));
                // Glowing cyan Star Shrine obelisk
                boxes.add(new Box(bx + cell * 0.34f, topY + 0.036f, bz + cell * 0.34f, cell * 0.32f, 0.122f, cell * 0.32f, 0xFF43CBE0, true));
                // Floating pulsing star capstone
                float hover = 0.016f + (float) Math.sin(timeSeconds * 3.6f + gx * 1.3f + gz) * 0.012f;
                boxes.add(new Box(bx + cell * 0.30f, topY + 0.165f + hover, bz + cell * 0.30f, cell * 0.40f, 0.032f, cell * 0.40f, 0xFFFFF0B3, true));
                break;
            }
            case AstralWorldState.STRUCTURE_DEN: {
                // Dark craggy cavern arch
                boxes.add(new Box(bx + cell * 0.12f, topY, bz + cell * 0.16f, cell * 0.24f, 0.088f, cell * 0.68f, 0xFF1B1426, false));
                boxes.add(new Box(bx + cell * 0.64f, topY, bz + cell * 0.16f, cell * 0.24f, 0.088f, cell * 0.68f, 0xFF1B1426, false));
                boxes.add(new Box(bx + cell * 0.16f, topY + 0.082f, bz + cell * 0.14f, cell * 0.68f, 0.034f, cell * 0.72f, 0xFF2D1B3D, false));
                boxes.add(new Box(bx + cell * 0.28f, topY + 0.112f, bz + cell * 0.24f, cell * 0.44f, 0.022f, cell * 0.52f, 0xFF3E2457, false));
                // Menacing glowing eyes inside the den
                int eyeCol = Math.sin(timeSeconds * 4.2f + gx + gz) > -0.2 ? 0xFFFF3855 : 0xFF9D5EFF;
                boxes.add(new Box(bx + cell * 0.38f, topY + 0.038f, bz + cell * 0.44f, cell * 0.09f, 0.018f, cell * 0.09f, eyeCol, true));
                boxes.add(new Box(bx + cell * 0.53f, topY + 0.038f, bz + cell * 0.44f, cell * 0.09f, 0.018f, cell * 0.09f, eyeCol, true));
                break;
            }
            case AstralWorldState.STRUCTURE_PORTAL: {
                // Obsidian-and-brass twin portal ring frame
                boxes.add(new Box(bx + cell * 0.12f, topY, bz + cell * 0.34f, cell * 0.76f, 0.018f, cell * 0.32f, 0xFF1B2338, false));
                boxes.add(new Box(bx + cell * 0.12f, topY + 0.018f, bz + cell * 0.36f, cell * 0.16f, 0.145f, cell * 0.28f, 0xFF2B2246, false));
                boxes.add(new Box(bx + cell * 0.72f, topY + 0.018f, bz + cell * 0.36f, cell * 0.16f, 0.145f, cell * 0.28f, 0xFF2B2246, false));
                boxes.add(new Box(bx + cell * 0.12f, topY + 0.163f, bz + cell * 0.34f, cell * 0.76f, 0.024f, cell * 0.32f, 0xFF4C2685, true));
                // Translucent swirling purple vortex core
                float vortexPulse = (float) Math.sin(timeSeconds * 5.0f + gx + gz) * 0.010f;
                boxes.add(new Box(bx + cell * 0.28f, topY + 0.022f, bz + cell * 0.43f, cell * 0.44f, 0.138f + vortexPulse, cell * 0.14f, 0xC49D5EFF, true));
                // Swirling lavender rift spark cycling inside the portal ring
                float ang = timeSeconds * 4.2f + gx * 1.1f + gz * 0.7f;
                float sx = bx + cell * (0.45f + (float) Math.cos(ang) * 0.14f);
                float sy = topY + 0.088f + (float) Math.sin(ang) * 0.042f;
                boxes.add(new Box(sx, sy, bz + cell * 0.42f, cell * 0.12f, 0.024f, cell * 0.16f, 0xFFE2C4FF, true));
                break;
            }
            default:
                break;
        }
    }

    private static void addFactionSettlerAndBanner(List<Box> boxes, int faction, float bx, float topY, float bz,
                                                   float cell, boolean offsetCorner, float timeSeconds, int seed) {
        int tunicCol;
        int bannerCol;
        if (faction == AstralWorldState.FACTION_SUN) {
            tunicCol = 0xFFFF8C24;
            bannerCol = 0xFFFFE670;
        } else if (faction == AstralWorldState.FACTION_FROST) {
            tunicCol = 0xFF73C9FF;
            bannerCol = 0xFFE6F7FF;
        } else {
            tunicCol = 0xFF9D5EFF;
            bannerCol = 0xFFE2C4FF;
        }

        float sx = offsetCorner ? bx + cell * 0.10f : bx + cell * 0.20f;
        float sz = offsetCorner ? bz + cell * 0.10f : bz + cell * 0.34f;
        // Miniature voxel settler (cloak/tunic + head)
        boxes.add(new Box(sx, topY, sz, cell * 0.26f, 0.048f, cell * 0.26f, tunicCol, false));
        boxes.add(new Box(sx + cell * 0.04f, topY + 0.048f, sz + cell * 0.04f, cell * 0.18f, 0.024f, cell * 0.18f, 0xFFFFE4CF, false));

        // Miniature brass flagpole + gently fluttering faction banner
        float px = offsetCorner ? bx + cell * 0.74f : bx + cell * 0.58f;
        float pz = offsetCorner ? bz + cell * 0.72f : bz + cell * 0.42f;
        float flutter = (float) Math.sin(timeSeconds * 4.5f + seed) * cell * 0.05f;
        boxes.add(new Box(px, topY, pz, cell * 0.08f, 0.118f, cell * 0.08f, 0xFFE5C372, true));
        boxes.add(new Box(px + cell * 0.06f, topY + 0.072f, pz + flutter, cell * 0.24f, 0.040f, cell * 0.08f, bannerCol, true));
    }

    private static void addDriftingClouds(List<Box> boxes, AstralWorldBridge.AuraType dominant,
                                          float timeSeconds, float bob) {
        int cloudRgb;
        int shadowRgb;
        int flashRgb;
        if (dominant == AstralWorldBridge.AuraType.EMBER_VIGOR) {
            cloudRgb = 0xFFD9B8;
            shadowRgb = 0xD49272;
            flashRgb = 0xFFE670;
        } else if (dominant == AstralWorldBridge.AuraType.VOID_SIGHT) {
            cloudRgb = 0xE2C4FF;
            shadowRgb = 0x8E63C9;
            flashRgb = 0xE2C4FF;
        } else if (dominant == AstralWorldBridge.AuraType.FROST_WARD) {
            cloudRgb = 0xEEF8FF;
            shadowRgb = 0x9CCCF0;
            flashRgb = 0xB5FFFF;
        } else {
            cloudRgb = 0xE8F4FF;
            shadowRgb = 0xA8C8E6;
            flashRgb = 0xFFFFB8;
        }

        float[] speeds = {0.065f, 0.048f, 0.058f};
        float[] phases = {0.12f, 0.48f, 0.81f};
        float[] zTracks = {-0.20f, 0.04f, 0.22f};
        float[] yLevels = {0.51f, 0.56f, 0.53f};

        for (int i = 0; i < 3; i++) {
            float u = positiveMod(timeSeconds * speeds[i] + phases[i], 1.0f);
            float edgeFade = Math.min(1.0f, Math.min(u * 5.0f, (1.0f - u) * 5.0f));
            int mainAlpha = Math.round(145.0f * edgeFade);
            int lowAlpha = Math.round(115.0f * edgeFade);
            if (mainAlpha < 16) {
                continue;
            }
            float cx = -0.38f + u * 0.76f;
            float cz = zTracks[i] + (float) Math.sin(timeSeconds * 0.9f + i * 2.1f) * 0.03f;
            float cy = yLevels[i] + bob * 0.45f;

            int topArgb = (mainAlpha << 24) | (cloudRgb & 0x00FFFFFF);
            int lowArgb = (lowAlpha << 24) | (shadowRgb & 0x00FFFFFF);
            boxes.add(new Box(cx - 0.085f, cy, cz - 0.045f, 0.170f, 0.026f, 0.090f, lowArgb, true));
            boxes.add(new Box(cx - 0.055f, cy + 0.022f, cz - 0.035f, 0.110f, 0.026f, 0.070f, topArgb, true));

            // Brief subtle holographic storm glint beneath the center cloud
            float sparkWave = (float) Math.sin(timeSeconds * 5.5f + i * 3.7f);
            if (i == 1 && sparkWave > 0.86f && edgeFade > 0.5f) {
                int flashArgb = (0xCC << 24) | (flashRgb & 0x00FFFFFF);
                boxes.add(new Box(cx - 0.010f, cy - 0.046f, cz - 0.010f, 0.020f, 0.046f, 0.020f, flashArgb, true));
            }
        }
    }

    private static boolean isLand(AstralWorldState state, int x, int y) {
        if (!AstralWorldState.inBounds(x, y)) {
            return false;
        }
        int t = state.getTerrain(x, y);
        return t != AstralWorldState.VOID && t != AstralWorldState.WATER && t != AstralWorldState.FIRE;
    }

    private static float positiveMod(float v, float mod) {
        float r = v % mod;
        return r < 0f ? r + mod : r;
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
