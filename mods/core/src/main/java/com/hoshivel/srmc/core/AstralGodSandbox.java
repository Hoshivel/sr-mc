package com.hoshivel.srmc.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Mode 2: God-Mode Ecosystem & Autonomous Faction Sandbox.
 * 12 drag-paintable brushes, downhill water flow, snowmelt, evaporation into drifting
 * storm clouds, rain/regrowth, lightning strikes, and 3 autonomous rival factions.
 */
public final class AstralGodSandbox {
    public enum Brush {
        RAISE("brush.raise", 7, 2),
        LOWER("brush.lower", 8, 2),
        WATER("brush.water", 2, 2),
        FROST("brush.frost", 1, 2),
        FIRE("brush.fire", 0, 2),
        FOREST("brush.forest", 6, 2),
        WIND("brush.wind", 3, 2),
        BOLT("brush.bolt", 4, 2),
        RIFT("brush.rift", 5, 2),
        SUN("brush.sun", 9, 2),
        ICE("brush.ice", 10, 2),
        VOID("brush.void", 11, 2);

        public final String nameKey;
        public final int iconX, iconY;

        Brush(String nameKey, int iconX, int iconY) {
            this.nameKey = nameKey;
            this.iconX = iconX;
            this.iconY = iconY;
        }
    }

    public static final class StormCloud {
        public float gx, gy;
        public float rain;
        public StormCloud(float gx, float gy, float rain) {
            this.gx = gx;
            this.gy = gy;
            this.rain = rain;
        }
    }

    public final AstralWorldState world;
    public final List<StormCloud> clouds = new ArrayList<StormCloud>();
    private final Random rng;

    public Brush activeBrush = Brush.FIRE;
    public int speed = 1; // 0=paused, 1=1x, 3=3x
    private float accum = 0f;
    public int totalTicks = 0;

    public AstralGodSandbox(AstralWorldState world, long seed) {
        this.world = world;
        this.rng = new Random(seed);
        clouds.add(new StormCloud(2.5f, 2.2f, 1.0f));
        clouds.add(new StormCloud(5.4f, 4.1f, 0.8f));
    }

    public void cyclePreset() {
        world.applyPreset((world.getPresetIndex() + 1) % AstralWorldState.PRESET_NAMES.length);
        clouds.clear();
        clouds.add(new StormCloud(2.0f, 3.0f, 1.0f));
        clouds.add(new StormCloud(5.0f, 2.0f, 0.9f));
    }

    public void applyBrush(int gx, int gy) {
        if (!AstralWorldState.inBounds(gx, gy)) {
            return;
        }
        switch (activeBrush) {
            case RAISE:
                world.setHeight(gx, gy, world.getHeight(gx, gy) + 1);
                if (world.getTerrain(gx, gy) == AstralWorldState.VOID) {
                    world.setTerrain(gx, gy, AstralWorldState.STONE);
                }
                break;
            case LOWER:
                world.setHeight(gx, gy, world.getHeight(gx, gy) - 1);
                if (world.getHeight(gx, gy) == 0) {
                    world.setTerrain(gx, gy, AstralWorldState.WATER);
                }
                break;
            case WATER:
                world.setTerrain(gx, gy, AstralWorldState.WATER);
                break;
            case FROST:
                world.setTerrain(gx, gy, world.getTerrain(gx, gy) == AstralWorldState.WATER ? AstralWorldState.ICE : AstralWorldState.SNOW);
                break;
            case FIRE:
                if (world.getTerrain(gx, gy) == AstralWorldState.SNOW || world.getTerrain(gx, gy) == AstralWorldState.ICE) {
                    world.setTerrain(gx, gy, AstralWorldState.WATER);
                } else if (world.getTerrain(gx, gy) == AstralWorldState.WATER) {
                    world.setTerrain(gx, gy, AstralWorldState.STEAM);
                    spawnCloud(gx, gy);
                } else {
                    world.setTerrain(gx, gy, AstralWorldState.FIRE);
                }
                break;
            case FOREST:
                world.setTerrain(gx, gy, AstralWorldState.FOREST);
                if (world.getHeight(gx, gy) == 0) {
                    world.setHeight(gx, gy, 1);
                }
                break;
            case WIND:
                for (StormCloud c : clouds) {
                    c.gx = Math.min(AstralWorldState.SIZE - 0.5f, Math.max(0.5f, c.gx + (gx - c.gx) * 0.25f + 0.6f));
                }
                if (world.getTerrain(gx, gy) == AstralWorldState.FIRE && AstralWorldState.inBounds(gx + 1, gy)) {
                    world.setTerrain(gx + 1, gy, AstralWorldState.FIRE);
                }
                break;
            case BOLT:
                if (world.getTerrain(gx, gy) == AstralWorldState.WATER) {
                    world.setTerrain(gx, gy, AstralWorldState.STEAM);
                    spawnCloud(gx, gy);
                } else {
                    world.setTerrain(gx, gy, AstralWorldState.FIRE);
                }
                break;
            case RIFT:
                world.setTerrain(gx, gy, AstralWorldState.RUIN);
                break;
            case SUN:
                world.setFaction(gx, gy, AstralWorldState.FACTION_SUN);
                break;
            case ICE:
                world.setFaction(gx, gy, AstralWorldState.FACTION_FROST);
                break;
            case VOID:
                world.setFaction(gx, gy, AstralWorldState.FACTION_VOID);
                break;
        }
    }

    private void spawnCloud(float gx, float gy) {
        if (clouds.size() >= 6) {
            clouds.remove(0);
        }
        clouds.add(new StormCloud(gx, gy, 1.0f));
    }

    public void update(float dt) {
        // Drift clouds smoothly even on 1x
        float drift = dt * (speed == 0 ? 0f : (speed == 3 ? 1.4f : 0.45f));
        for (int i = clouds.size() - 1; i >= 0; i--) {
            StormCloud c = clouds.get(i);
            c.gx += drift;
            if (c.gx > AstralWorldState.SIZE + 0.5f) {
                c.gx = -0.5f;
            }
        }
        if (speed == 0) {
            return;
        }
        accum += dt * speed;
        float stepInterval = 0.85f;
        while (accum >= stepInterval) {
            accum -= stepInterval;
            stepSimulation();
        }
    }

    public void stepSimulation() {
        totalTicks++;
        AstralWorldState next = world.copy();
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

        for (int y = 0; y < AstralWorldState.SIZE; y++) {
            for (int x = 0; x < AstralWorldState.SIZE; x++) {
                int t = world.getTerrain(x, y);
                int h = world.getHeight(x, y);

                if (t == AstralWorldState.FIRE) {
                    // Evaporate nearby water, melt snow, ignite adjacent forest
                    for (int[] d : dirs) {
                        int nx = x + d[0], ny = y + d[1];
                        if (!AstralWorldState.inBounds(nx, ny)) continue;
                        int nt = world.getTerrain(nx, ny);
                        if (nt == AstralWorldState.FOREST && rng.nextFloat() < 0.30f) {
                            next.setTerrain(nx, ny, AstralWorldState.FIRE);
                        } else if ((nt == AstralWorldState.SNOW || nt == AstralWorldState.ICE) && rng.nextFloat() < 0.45f) {
                            next.setTerrain(nx, ny, AstralWorldState.WATER);
                        } else if (nt == AstralWorldState.WATER && rng.nextFloat() < 0.25f) {
                            next.setTerrain(nx, ny, AstralWorldState.STEAM);
                            if (rng.nextFloat() < 0.35f) spawnCloud(nx, ny);
                        }
                    }
                    if (rng.nextFloat() < 0.14f) {
                        next.setTerrain(x, y, AstralWorldState.ASH);
                    }
                } else if (t == AstralWorldState.WATER) {
                    // Downhill water flow
                    for (int[] d : dirs) {
                        int nx = x + d[0], ny = y + d[1];
                        if (!AstralWorldState.inBounds(nx, ny)) continue;
                        int nh = world.getHeight(nx, ny);
                        int nt = world.getTerrain(nx, ny);
                        if (nh < h && nt != AstralWorldState.WATER && nt != AstralWorldState.VOID && rng.nextFloat() < 0.22f) {
                            next.setTerrain(nx, ny, AstralWorldState.WATER);
                        }
                    }
                } else if (t == AstralWorldState.STEAM) {
                    if (rng.nextFloat() < 0.32f) {
                        next.setTerrain(x, y, AstralWorldState.GRASS);
                    }
                } else if (t == AstralWorldState.ASH && rng.nextFloat() < 0.16f) {
                    next.setTerrain(x, y, AstralWorldState.GRASS);
                }

                // Autonomous faction expansion / skirmishes
                int f = world.getFaction(x, y);
                if (f != AstralWorldState.FACTION_NONE && rng.nextFloat() < 0.18f) {
                    int[] d = dirs[rng.nextInt(4)];
                    int nx = x + d[0], ny = y + d[1];
                    if (AstralWorldState.inBounds(nx, ny)) {
                        int nt = world.getTerrain(nx, ny);
                        if (nt != AstralWorldState.VOID && nt != AstralWorldState.FIRE) {
                            int nf = world.getFaction(nx, ny);
                            if (nf == AstralWorldState.FACTION_NONE) {
                                next.setFaction(nx, ny, f);
                            } else if (nf != f && rng.nextFloat() < 0.35f) {
                                next.setFaction(nx, ny, AstralWorldState.FACTION_NONE);
                                next.setTerrain(nx, ny, AstralWorldState.ASH);
                            }
                        }
                    }
                }
            }
        }

        // Storm cloud rain quenches fire and regrows grass -> forest
        for (StormCloud c : clouds) {
            int cx = Math.round(c.gx);
            int cy = Math.round(c.gy);
            if (AstralWorldState.inBounds(cx, cy)) {
                int t = next.getTerrain(cx, cy);
                if (t == AstralWorldState.FIRE) {
                    next.setTerrain(cx, cy, AstralWorldState.STEAM);
                } else if (t == AstralWorldState.GRASS && rng.nextFloat() < 0.25f) {
                    next.setTerrain(cx, cy, AstralWorldState.FOREST);
                } else if (t == AstralWorldState.ASH && rng.nextFloat() < 0.4f) {
                    next.setTerrain(cx, cy, AstralWorldState.GRASS);
                }
            }
        }

        // Copy back
        for (int y = 0; y < AstralWorldState.SIZE; y++) {
            for (int x = 0; x < AstralWorldState.SIZE; x++) {
                world.setTerrain(x, y, next.getTerrain(x, y));
                world.setHeight(x, y, next.getHeight(x, y));
                world.setFaction(x, y, next.getFaction(x, y));
            }
        }
    }

    public int countFactions() {
        int c = 0;
        for (int y = 0; y < AstralWorldState.SIZE; y++) {
            for (int x = 0; x < AstralWorldState.SIZE; x++) {
                if (world.getFaction(x, y) != AstralWorldState.FACTION_NONE) {
                    c++;
                }
            }
        }
        return c;
    }
}
