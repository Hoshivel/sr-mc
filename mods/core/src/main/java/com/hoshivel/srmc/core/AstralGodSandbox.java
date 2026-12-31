package com.hoshivel.srmc.core;

import com.hoshivel.srmc.core.SandboxAgents.AgentKind;
import com.hoshivel.srmc.core.SandboxAgents.EffectType;
import com.hoshivel.srmc.core.SandboxAgents.SandboxAgent;
import com.hoshivel.srmc.core.SandboxAgents.SandboxEffect;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Mode 2: God-Mode Ecosystem & Autonomous Faction Sandbox.
 * Features 12 drag-paintable terrain/faction brushes, direct structure placement,
 * 5 dramatic Cataclysm/Miracle powers, autonomous living settlers/golems/beasts
 * constructing structures onto AstralWorldState, blueprint save/restore,
 * and a live ecology era tracker.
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
        public final int iconX;
        public final int iconY;

        Brush(String nameKey, int iconX, int iconY) {
            this.nameKey = nameKey;
            this.iconX = iconX;
            this.iconY = iconY;
        }
    }

    public enum Cataclysm {
        METEOR_SHOWER("cataclysm.meteor", 6, 7, 0xFFFF6B35),
        POLAR_BLIZZARD("cataclysm.blizzard", 7, 7, 0xFF73C9FF),
        SOLAR_ECLIPSE("cataclysm.eclipse", 8, 7, 0xFF9D5EFF),
        TECTONIC_QUAKE("cataclysm.quake", 9, 7, 0xFFD9B26C),
        WORLD_TREE_BLOOM("cataclysm.bloom", 10, 7, 0xFF64BD65);

        public final String nameKey;
        public final int iconX;
        public final int iconY;
        public final int accentArgb;

        Cataclysm(String nameKey, int iconX, int iconY, int accentArgb) {
            this.nameKey = nameKey;
            this.iconX = iconX;
            this.iconY = iconY;
            this.accentArgb = accentArgb;
        }
    }

    public static final class StormCloud {
        public float gx;
        public float gy;
        public float rain;

        public StormCloud(float gx, float gy, float rain) {
            this.gx = gx;
            this.gy = gy;
            this.rain = rain;
        }
    }

    public final AstralWorldState world;
    public final List<StormCloud> clouds = new ArrayList<StormCloud>();
    public final SandboxAgents ecosystem = new SandboxAgents();
    private final Random rng;

    public Brush activeBrush = Brush.FIRE;
    public int activeStructureBrush = AstralWorldState.STRUCTURE_NONE;
    public int speed = 1; // 0=paused, 1=1x, 3=3x
    private float accum = 0f;
    public int totalTicks = 0;

    // v2 telemetry & dramatic event state
    public int reactionCount = 0;
    public int structureCount = 0;
    public int agentCount = 0;
    public int cataclysmCount = 0;
    public float eclipseTimer = 0f;
    public float shakeTimer = 0f;
    public Cataclysm lastCataclysm = null;
    public float cataclysmBannerTimer = 0f;

    private AstralWorldState savedBlueprint = null;

    public AstralGodSandbox(AstralWorldState world, long seed) {
        this.world = world;
        this.rng = new Random(seed);
        clouds.add(new StormCloud(2.5f, 2.2f, 1.0f));
        clouds.add(new StormCloud(5.4f, 4.1f, 0.8f));
        ecosystem.seedFromWorld(world, rng);
        refreshCounters();
    }

    public List<SandboxAgent> getAgents() {
        return ecosystem.agents;
    }

    public List<SandboxEffect> getEffects() {
        return ecosystem.effects;
    }

    public int getAgentCount() {
        return ecosystem.countAgents();
    }

    public int getStructureCount() {
        return world.countStructures();
    }

    public void cyclePreset() {
        selectPreset((world.getPresetIndex() + 1) % AstralWorldState.PRESET_NAMES.length);
    }

    public void selectPreset(int index) {
        world.applyPreset(Math.floorMod(index, AstralWorldState.PRESET_NAMES.length));
        clouds.clear();
        clouds.add(new StormCloud(2.0f, 3.0f, 1.0f));
        clouds.add(new StormCloud(5.0f, 2.0f, 0.9f));
        eclipseTimer = 0f;
        shakeTimer = 0f;
        lastCataclysm = null;
        cataclysmBannerTimer = 0f;
        ecosystem.reset();
        ecosystem.seedFromWorld(world, rng);
        refreshCounters();
    }

    public void setActiveStructureBrush(int structureType) {
        if (structureType < AstralWorldState.STRUCTURE_NONE || structureType > AstralWorldState.STRUCTURE_PORTAL) {
            this.activeStructureBrush = AstralWorldState.STRUCTURE_NONE;
        } else {
            this.activeStructureBrush = structureType;
        }
    }

    public void cycleStructureBrush() {
        this.activeStructureBrush = (this.activeStructureBrush + 1) % (AstralWorldState.STRUCTURE_PORTAL + 1);
    }

    /**
     * Paints a specific structure onto the tile when valid for its terrain.
     */
    public boolean placeStructure(int gx, int gy, int structureType) {
        if (!AstralWorldState.inBounds(gx, gy)) {
            return false;
        }
        int t = world.getTerrain(gx, gy);
        if (t == AstralWorldState.VOID) {
            return false;
        }
        if (structureType == AstralWorldState.STRUCTURE_NONE) {
            world.setStructure(gx, gy, AstralWorldState.STRUCTURE_NONE);
            refreshCounters();
            return true;
        }
        if (structureType == AstralWorldState.STRUCTURE_BRIDGE && t != AstralWorldState.WATER) {
            world.setTerrain(gx, gy, AstralWorldState.WATER);
        } else if (structureType != AstralWorldState.STRUCTURE_BRIDGE && t == AstralWorldState.WATER) {
            world.setTerrain(gx, gy, AstralWorldState.STONE);
            if (world.getHeight(gx, gy) < 1) {
                world.setHeight(gx, gy, 1);
            }
        }
        world.setStructure(gx, gy, structureType);
        ecosystem.addEffect(EffectType.RING, gx, gy, 0xFFFFF0B3, 0.5f);
        ecosystem.addEffect(EffectType.SPARK, gx, gy, 0xFF43CBE0, 0.35f);
        refreshCounters();
        return true;
    }

    /**
     * Applies either the active structure painter (when enabled) or the active terrain/faction brush.
     */
    public void applyActiveTool(int gx, int gy) {
        if (activeStructureBrush != AstralWorldState.STRUCTURE_NONE) {
            placeStructure(gx, gy, activeStructureBrush);
        } else {
            applyBrush(gx, gy);
        }
    }

    public void applyBrush(int gx, int gy) {
        if (!AstralWorldState.inBounds(gx, gy)) {
            return;
        }
        int cur = world.getTerrain(gx, gy);
        switch (activeBrush) {
            case RAISE:
                world.setHeight(gx, gy, world.getHeight(gx, gy) + 1);
                if (cur == AstralWorldState.VOID) {
                    world.setTerrain(gx, gy, AstralWorldState.STONE);
                }
                ecosystem.addEffect(EffectType.SPARK, gx, gy, 0xFFD9B26C, 0.25f);
                break;
            case LOWER:
                world.setHeight(gx, gy, world.getHeight(gx, gy) - 1);
                if (world.getHeight(gx, gy) == 0) {
                    world.setTerrain(gx, gy, AstralWorldState.WATER);
                    if (world.getStructure(gx, gy) != AstralWorldState.STRUCTURE_BRIDGE) {
                        world.setStructure(gx, gy, AstralWorldState.STRUCTURE_NONE);
                    }
                }
                ecosystem.addEffect(EffectType.SPARK, gx, gy, 0xFF647591, 0.25f);
                break;
            case WATER:
                if (cur == AstralWorldState.FIRE) {
                    world.setTerrain(gx, gy, AstralWorldState.STEAM);
                    spawnCloud(gx, gy);
                    reactionCount++;
                    ecosystem.addEffect(EffectType.RING, gx, gy, 0xFFD9EEF5, 0.45f);
                } else {
                    world.setTerrain(gx, gy, AstralWorldState.WATER);
                    if (world.getStructure(gx, gy) != AstralWorldState.STRUCTURE_BRIDGE) {
                        world.setStructure(gx, gy, AstralWorldState.STRUCTURE_NONE);
                    }
                }
                break;
            case FROST:
                if (cur == AstralWorldState.WATER || cur == AstralWorldState.STEAM) {
                    world.setTerrain(gx, gy, AstralWorldState.ICE);
                    reactionCount++;
                    ecosystem.addEffect(EffectType.RING, gx, gy, 0xFF73C9FF, 0.45f);
                } else if (cur == AstralWorldState.FIRE) {
                    world.setTerrain(gx, gy, AstralWorldState.STEAM);
                    reactionCount++;
                    ecosystem.addEffect(EffectType.RING, gx, gy, 0xFFD9EEF5, 0.4f);
                } else {
                    world.setTerrain(gx, gy, AstralWorldState.SNOW);
                }
                break;
            case FIRE:
                if (cur == AstralWorldState.SNOW || cur == AstralWorldState.ICE) {
                    world.setTerrain(gx, gy, AstralWorldState.WATER);
                    reactionCount++;
                    ecosystem.addEffect(EffectType.RING, gx, gy, 0xFF43CBE0, 0.45f);
                } else if (cur == AstralWorldState.WATER) {
                    world.setTerrain(gx, gy, AstralWorldState.STEAM);
                    spawnCloud(gx, gy);
                    reactionCount++;
                    ecosystem.addEffect(EffectType.RING, gx, gy, 0xFFD9EEF5, 0.45f);
                } else {
                    if (cur == AstralWorldState.FOREST) {
                        reactionCount++;
                    }
                    world.setTerrain(gx, gy, AstralWorldState.FIRE);
                    ecosystem.addEffect(EffectType.SPARK, gx, gy, 0xFFFF8C24, 0.35f);
                }
                break;
            case FOREST:
                world.setTerrain(gx, gy, AstralWorldState.FOREST);
                if (world.getHeight(gx, gy) == 0) {
                    world.setHeight(gx, gy, 1);
                }
                ecosystem.addEffect(EffectType.BLOOM, gx, gy, 0xFF64BD65, 0.4f);
                break;
            case WIND:
                for (int i = 0; i < clouds.size(); i++) {
                    StormCloud c = clouds.get(i);
                    c.gx = Math.min(AstralWorldState.SIZE - 0.5f, Math.max(0.5f, c.gx + (gx - c.gx) * 0.25f + 0.6f));
                }
                if (cur == AstralWorldState.FIRE && AstralWorldState.inBounds(gx + 1, gy)) {
                    world.setTerrain(gx + 1, gy, AstralWorldState.FIRE);
                    reactionCount++;
                }
                // Gently nudge nearby living agents eastward with the gale
                for (int i = 0; i < ecosystem.agents.size(); i++) {
                    SandboxAgent a = ecosystem.agents.get(i);
                    if (Math.hypot(a.fx - gx, a.fy - gy) <= 1.6) {
                        int nx = Math.min(AstralWorldState.SIZE - 1, a.gridX() + 1);
                        if (SandboxAgents.isWalkable(world, nx, a.gridY())) {
                            a.gx = nx;
                        }
                    }
                }
                ecosystem.addEffect(EffectType.RING, gx, gy, 0xFFB5FFFF, 0.4f);
                break;
            case BOLT:
                ecosystem.addEffect(EffectType.BOLT, gx, Math.max(0f, gy - 2.2f), gx, gy, 0xFFFFF0B3, 0.35f, 0.6f);
                if (cur == AstralWorldState.WATER) {
                    world.setTerrain(gx, gy, AstralWorldState.STEAM);
                    spawnCloud(gx, gy);
                    reactionCount++;
                    ecosystem.addEffect(EffectType.RING, gx, gy, 0xFFD9EEF5, 0.45f);
                } else {
                    world.setTerrain(gx, gy, AstralWorldState.FIRE);
                    ecosystem.addEffect(EffectType.SPARK, gx, gy, 0xFFFFE670, 0.4f);
                }
                for (int i = 0; i < ecosystem.agents.size(); i++) {
                    SandboxAgent a = ecosystem.agents.get(i);
                    if (a.kind == AgentKind.WILD_BEAST && Math.hypot(a.fx - gx, a.fy - gy) <= 1.5) {
                        a.hp -= 5;
                        a.hurtFlash = 0.4f;
                    }
                }
                ecosystem.pruneDeadAgents();
                break;
            case RIFT:
                if (cur == AstralWorldState.RUIN && world.getStructure(gx, gy) == AstralWorldState.STRUCTURE_NONE) {
                    world.setStructure(gx, gy, AstralWorldState.STRUCTURE_PORTAL);
                } else {
                    world.setTerrain(gx, gy, AstralWorldState.RUIN);
                }
                ecosystem.addEffect(EffectType.RING, gx, gy, 0xFF9D5EFF, 0.5f);
                break;
            case SUN:
                world.setFaction(gx, gy, AstralWorldState.FACTION_SUN);
                ecosystem.spawnFactionSettler(world, AstralWorldState.FACTION_SUN, gx, gy, rng);
                break;
            case ICE:
                world.setFaction(gx, gy, AstralWorldState.FACTION_FROST);
                ecosystem.spawnFactionSettler(world, AstralWorldState.FACTION_FROST, gx, gy, rng);
                break;
            case VOID:
                world.setFaction(gx, gy, AstralWorldState.FACTION_VOID);
                ecosystem.spawnFactionSettler(world, AstralWorldState.FACTION_VOID, gx, gy, rng);
                break;
        }
        refreshCounters();
    }

    /**
     * Unleashes one of the 5 dramatic island-wide Cataclysm or Miracle powers.
     */
    public void triggerCataclysm(Cataclysm c) {
        if (c == null) {
            return;
        }
        lastCataclysm = c;
        cataclysmBannerTimer = 3.5f;
        cataclysmCount++;

        switch (c) {
            case METEOR_SHOWER:
                triggerMeteorShower();
                break;
            case POLAR_BLIZZARD:
                triggerPolarBlizzard();
                break;
            case SOLAR_ECLIPSE:
                triggerSolarEclipse();
                break;
            case TECTONIC_QUAKE:
                triggerTectonicQuake();
                break;
            case WORLD_TREE_BLOOM:
                triggerWorldTreeBloom();
                break;
        }
        refreshCounters();
    }

    private void triggerMeteorShower() {
        shakeTimer = 0.65f;
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        boolean[][] hit = new boolean[AstralWorldState.SIZE][AstralWorldState.SIZE];
        int impacts = 0;
        for (int attempt = 0; attempt < 24 && impacts < 5; attempt++) {
            int ix = 1 + rng.nextInt(AstralWorldState.SIZE - 2);
            int iy = 1 + rng.nextInt(AstralWorldState.SIZE - 2);
            if (hit[iy][ix] || world.getTerrain(ix, iy) == AstralWorldState.VOID
                    || world.getTerrain(ix, iy) == AstralWorldState.TREE_NODE) {
                continue;
            }
            hit[iy][ix] = true;
            impacts++;

            int t = world.getTerrain(ix, iy);
            int h = world.getHeight(ix, iy);
            world.setHeight(ix, iy, Math.max(1, h - 1));
            if (world.getStructure(ix, iy) != AstralWorldState.STRUCTURE_SHRINE) {
                world.setStructure(ix, iy, AstralWorldState.STRUCTURE_NONE);
            }
            if (t == AstralWorldState.WATER) {
                world.setTerrain(ix, iy, AstralWorldState.STEAM);
                spawnCloud(ix, iy);
                reactionCount++;
            } else {
                // Molten meteor core burns even through snow/ice while spawning steam on adjacent cold tiles
                world.setTerrain(ix, iy, AstralWorldState.FIRE);
                reactionCount++;
            }
            for (int[] d : dirs) {
                int nx = ix + d[0];
                int ny = iy + d[1];
                if (!AstralWorldState.inBounds(nx, ny)) {
                    continue;
                }
                int nt = world.getTerrain(nx, ny);
                if (nt == AstralWorldState.VOID || nt == AstralWorldState.TREE_NODE) {
                    continue;
                }
                if (nt == AstralWorldState.WATER) {
                    world.setTerrain(nx, ny, AstralWorldState.STEAM);
                    spawnCloud(nx, ny);
                    reactionCount++;
                } else if (nt == AstralWorldState.SNOW || nt == AstralWorldState.ICE) {
                    world.setTerrain(nx, ny, rng.nextFloat() < 0.5f ? AstralWorldState.STEAM : AstralWorldState.WATER);
                    reactionCount++;
                } else if (nt == AstralWorldState.FOREST || rng.nextFloat() < 0.5f) {
                    world.setTerrain(nx, ny, AstralWorldState.FIRE);
                    reactionCount++;
                } else {
                    world.setTerrain(nx, ny, AstralWorldState.ASH);
                }
            }
            ecosystem.addEffect(EffectType.METEOR, Math.max(0f, ix - 2.0f), Math.max(0f, iy - 2.5f),
                    ix, iy, 0xFFFF6B35, 0.55f, 1.1f);
            ecosystem.addEffect(EffectType.RING, ix, iy, 0xFFFF8C24, 0.65f);
            ecosystem.addEffect(EffectType.SPARK, ix, iy, 0xFFFFE670, 0.5f);

            for (int i = 0; i < ecosystem.agents.size(); i++) {
                SandboxAgent a = ecosystem.agents.get(i);
                if (Math.hypot(a.fx - ix, a.fy - iy) <= 1.45 && a.kind != AgentKind.SUN_SETTLER) {
                    a.hp -= 4;
                    a.hurtFlash = 0.4f;
                }
            }
        }
        ecosystem.pruneDeadAgents();
    }

    private void triggerPolarBlizzard() {
        shakeTimer = 0.35f;
        for (int y = 0; y < AstralWorldState.SIZE; y++) {
            for (int x = 0; x < AstralWorldState.SIZE; x++) {
                int t = world.getTerrain(x, y);
                if (t == AstralWorldState.VOID || t == AstralWorldState.TREE_NODE) {
                    continue;
                }
                if (t == AstralWorldState.WATER) {
                    world.setTerrain(x, y, AstralWorldState.ICE);
                    reactionCount++;
                } else if (t == AstralWorldState.FIRE) {
                    world.setTerrain(x, y, AstralWorldState.STEAM);
                    reactionCount++;
                } else if (world.getHeight(x, y) >= 3 || t == AstralWorldState.GRASS
                        || t == AstralWorldState.SAND || t == AstralWorldState.ASH) {
                    world.setTerrain(x, y, AstralWorldState.SNOW);
                }
            }
        }
        spawnCloud(2.2f, 2.5f);
        spawnCloud(5.2f, 4.8f);
        for (int i = 0; i < ecosystem.agents.size(); i++) {
            SandboxAgent a = ecosystem.agents.get(i);
            if (a.kind == AgentKind.FROST_SETTLER) {
                a.hp = Math.min(a.maxHp, a.hp + 4);
            }
        }
        ecosystem.addEffect(EffectType.RING, 3.5f, 3.5f, 0xFF73C9FF, 0.85f);
        ecosystem.addEffect(EffectType.SPARK, 2.0f, 2.0f, 0xFFEAF5FF, 0.6f);
        ecosystem.addEffect(EffectType.SPARK, 5.0f, 5.0f, 0xFF73C9FF, 0.6f);
    }

    private void triggerSolarEclipse() {
        eclipseTimer = 14.0f;
        shakeTimer = 0.30f;
        int portalsPlaced = 0;
        for (int attempt = 0; attempt < 18 && portalsPlaced < 3; attempt++) {
            int rx = 1 + rng.nextInt(AstralWorldState.SIZE - 2);
            int ry = 1 + rng.nextInt(AstralWorldState.SIZE - 2);
            int t = world.getTerrain(rx, ry);
            if (t == AstralWorldState.VOID || t == AstralWorldState.TREE_NODE || t == AstralWorldState.WATER) {
                continue;
            }
            if (world.getStructure(rx, ry) == AstralWorldState.STRUCTURE_PORTAL) {
                continue;
            }
            world.setTerrain(rx, ry, AstralWorldState.RUIN);
            world.setFaction(rx, ry, AstralWorldState.FACTION_VOID);
            if (world.getStructure(rx, ry) == AstralWorldState.STRUCTURE_NONE) {
                world.setStructure(rx, ry, AstralWorldState.STRUCTURE_PORTAL);
            }
            if (portalsPlaced < 2) {
                ecosystem.spawnFactionSettler(world, AstralWorldState.FACTION_VOID, rx, ry, rng);
            }
            ecosystem.addEffect(EffectType.BOLT, rx, Math.max(0f, ry - 2f), rx, ry, 0xFF9D5EFF, 0.45f, 0.7f);
            ecosystem.addEffect(EffectType.RING, rx, ry, 0xFF9D5EFF, 0.75f);
            portalsPlaced++;
        }
        ecosystem.addEffect(EffectType.RING, 3.5f, 3.5f, 0xFF6A38C2, 0.9f);
    }

    private void triggerTectonicQuake() {
        shakeTimer = 0.75f;
        for (int y = 0; y < AstralWorldState.SIZE; y++) {
            for (int x = 0; x < AstralWorldState.SIZE; x++) {
                int t = world.getTerrain(x, y);
                if (t == AstralWorldState.VOID || t == AstralWorldState.TREE_NODE) {
                    continue;
                }
                int fault = x - y;
                int h = world.getHeight(x, y);
                if (fault >= -1 && fault <= 1) {
                    // Uplift central tectonic ridge
                    int nh = Math.min(4, h + 1 + (fault == 0 ? 1 : 0));
                    world.setHeight(x, y, nh);
                    if (nh >= 4) {
                        world.setTerrain(x, y, ((x + y) % 4 == 0) ? AstralWorldState.FIRE : AstralWorldState.STONE);
                    } else if (t == AstralWorldState.WATER) {
                        world.setTerrain(x, y, AstralWorldState.STONE);
                    }
                } else if (Math.abs(fault) >= 3) {
                    // Subside outer basins to expose groundwater springs
                    int nh = Math.max(1, h - 1);
                    world.setHeight(x, y, nh);
                    if (nh == 1 && (t == AstralWorldState.GRASS || t == AstralWorldState.SAND || t == AstralWorldState.ASH)) {
                        world.setTerrain(x, y, AstralWorldState.WATER);
                        if (world.getStructure(x, y) != AstralWorldState.STRUCTURE_BRIDGE) {
                            world.setStructure(x, y, AstralWorldState.STRUCTURE_NONE);
                        }
                    }
                }
                if (world.getStructure(x, y) == AstralWorldState.STRUCTURE_SPIKES && rng.nextFloat() < 0.5f) {
                    world.setStructure(x, y, AstralWorldState.STRUCTURE_NONE);
                }
            }
        }
        ecosystem.addEffect(EffectType.RING, 3.5f, 3.5f, 0xFFD9B26C, 0.8f);
        ecosystem.addEffect(EffectType.SPARK, 2.5f, 2.5f, 0xFFD9B26C, 0.55f);
        ecosystem.addEffect(EffectType.SPARK, 4.5f, 4.5f, 0xFFFF8C24, 0.55f);
    }

    private void triggerWorldTreeBloom() {
        eclipseTimer = 0f;
        int tx = 3;
        int ty = 3;
        boolean foundTree = false;
        for (int y = 0; y < AstralWorldState.SIZE && !foundTree; y++) {
            for (int x = 0; x < AstralWorldState.SIZE && !foundTree; x++) {
                if (world.getTerrain(x, y) == AstralWorldState.TREE_NODE) {
                    tx = x;
                    ty = y;
                    foundTree = true;
                }
            }
        }
        world.setTerrain(tx, ty, AstralWorldState.TREE_NODE);
        world.setHeight(tx, ty, Math.max(2, world.getHeight(tx, ty)));
        world.setStructure(tx, ty, AstralWorldState.STRUCTURE_NONE);

        for (int y = 0; y < AstralWorldState.SIZE; y++) {
            for (int x = 0; x < AstralWorldState.SIZE; x++) {
                if (x == tx && y == ty) {
                    continue;
                }
                int t = world.getTerrain(x, y);
                if (t == AstralWorldState.VOID) {
                    continue;
                }
                int dist = Math.abs(x - tx) + Math.abs(y - ty);
                if (t == AstralWorldState.FIRE) {
                    world.setTerrain(x, y, dist <= 3 ? AstralWorldState.FOREST : AstralWorldState.GRASS);
                    reactionCount++;
                } else if (dist <= 2) {
                    world.setTerrain(x, y, AstralWorldState.FOREST);
                } else if (dist <= 4 && t != AstralWorldState.WATER) {
                    world.setTerrain(x, y, (x + y) % 2 == 0 ? AstralWorldState.FOREST : AstralWorldState.GRASS);
                } else if (t == AstralWorldState.ASH || t == AstralWorldState.SAND) {
                    world.setTerrain(x, y, AstralWorldState.GRASS);
                }
            }
        }

        // Heal peaceful agents and summon a guardian Elemental Golem near the tree (capped at < 2 golems)
        for (int i = 0; i < ecosystem.agents.size(); i++) {
            SandboxAgent a = ecosystem.agents.get(i);
            if (a.kind != AgentKind.WILD_BEAST) {
                a.hp = a.maxHp;
            }
        }
        if (ecosystem.countByKind(AgentKind.ELEMENTAL_GOLEM) < 2) {
            int[][] adj = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
            int gx = tx;
            int gy = ty;
            for (int i = 0; i < adj.length; i++) {
                int cx = tx + adj[i][0];
                int cy = ty + adj[i][1];
                if (SandboxAgents.isWalkable(world, cx, cy)) {
                    gx = cx;
                    gy = cy;
                    break;
                }
            }
            if (SandboxAgents.isWalkable(world, gx, gy)) {
                ecosystem.spawnAgent(world, AgentKind.ELEMENTAL_GOLEM, gx, gy, rng);
            }
        }
        ecosystem.addEffect(EffectType.BLOOM, tx, ty, 0xFF64BD65, 0.95f);
        ecosystem.addEffect(EffectType.RING, tx, ty, 0xFFFFF0B3, 0.85f);
    }

    // --- Blueprint Save / Restore ---

    public void saveBlueprint() {
        this.savedBlueprint = world.copy();
        ecosystem.addEffect(EffectType.RING, 3.5f, 3.5f, 0xFFE5C372, 0.6f);
    }

    public boolean hasBlueprint() {
        return savedBlueprint != null;
    }

    public boolean loadBlueprint() {
        if (savedBlueprint == null) {
            return false;
        }
        for (int y = 0; y < AstralWorldState.SIZE; y++) {
            for (int x = 0; x < AstralWorldState.SIZE; x++) {
                world.setTerrain(x, y, savedBlueprint.getTerrain(x, y));
                world.setHeight(x, y, savedBlueprint.getHeight(x, y));
                world.setFaction(x, y, savedBlueprint.getFaction(x, y));
                world.setStructure(x, y, savedBlueprint.getStructure(x, y));
            }
        }
        eclipseTimer = 0f;
        shakeTimer = 0f;
        ecosystem.reset();
        ecosystem.seedFromWorld(world, rng);
        ecosystem.addEffect(EffectType.RING, 3.5f, 3.5f, 0xFF43CBE0, 0.6f);
        refreshCounters();
        return true;
    }

    /**
     * Live Ecology Era Tracker returning one of:
     * "era.genesis", "era.frost", "era.inferno", "era.bloom", "era.eclipse", "era.harmony".
     */
    public String getEraKey() {
        if (eclipseTimer > 0f) {
            return "era.eclipse";
        }
        int fire = 0;
        int ash = 0;
        int snow = 0;
        int ice = 0;
        int forest = 0;
        int ruin = 0;
        boolean hasTree = false;
        boolean hasSun = false;
        boolean hasFrost = false;
        boolean hasVoid = false;
        int voidFactionTiles = 0;

        for (int y = 0; y < AstralWorldState.SIZE; y++) {
            for (int x = 0; x < AstralWorldState.SIZE; x++) {
                int t = world.getTerrain(x, y);
                if (t == AstralWorldState.FIRE) fire++;
                else if (t == AstralWorldState.ASH) ash++;
                else if (t == AstralWorldState.SNOW) snow++;
                else if (t == AstralWorldState.ICE) ice++;
                else if (t == AstralWorldState.FOREST) forest++;
                else if (t == AstralWorldState.RUIN) ruin++;
                else if (t == AstralWorldState.TREE_NODE) hasTree = true;

                int f = world.getFaction(x, y);
                if (f == AstralWorldState.FACTION_SUN) hasSun = true;
                else if (f == AstralWorldState.FACTION_FROST) hasFrost = true;
                else if (f == AstralWorldState.FACTION_VOID) {
                    hasVoid = true;
                    voidFactionTiles++;
                }
            }
        }

        if (fire >= 6 || (fire + ash >= 12)) {
            return "era.inferno";
        }
        if (snow + ice >= 20) {
            return "era.frost";
        }
        if (ruin >= 14 && voidFactionTiles >= 4) {
            return "era.eclipse";
        }
        if (hasTree && forest >= 14 && fire == 0) {
            return "era.bloom";
        }
        int distinctFactions = (hasSun ? 1 : 0) + (hasFrost ? 1 : 0) + (hasVoid ? 1 : 0);
        if (distinctFactions >= 2 && world.countStructures() >= 5 && fire <= 4) {
            return "era.harmony";
        }
        return "era.genesis";
    }

    public static int structureIconX(int structureType) {
        if (structureType >= AstralWorldState.STRUCTURE_CAMPFIRE && structureType <= AstralWorldState.STRUCTURE_PORTAL) {
            return structureType; // 1..7 on row 6
        }
        return 0;
    }

    public static int structureIconY(int structureType) {
        return 6;
    }

    private void spawnCloud(float gx, float gy) {
        if (clouds.size() >= 6) {
            clouds.remove(0);
        }
        clouds.add(new StormCloud(gx, gy, 1.0f));
    }

    public void update(float dt) {
        if (dt <= 0f) {
            return;
        }
        float clampedDt = Math.max(0f, Math.min(0.25f, dt));
        if (eclipseTimer > 0f) {
            eclipseTimer = Math.max(0f, eclipseTimer - clampedDt);
        }
        if (shakeTimer > 0f) {
            shakeTimer = Math.max(0f, shakeTimer - clampedDt);
        }
        if (cataclysmBannerTimer > 0f) {
            cataclysmBannerTimer = Math.max(0f, cataclysmBannerTimer - clampedDt);
        }

        // Smooth visual motion for agents and particles
        ecosystem.updateSmooth(world, clampedDt, speed, eclipseTimer > 0f);

        // Drift clouds smoothly even on 1x
        float drift = clampedDt * (speed == 0 ? 0f : (speed == 3 ? 1.4f : 0.45f));
        for (int i = clouds.size() - 1; i >= 0; i--) {
            StormCloud c = clouds.get(i);
            c.gx += drift;
            if (c.gx > AstralWorldState.SIZE + 0.5f) {
                c.gx = -0.5f;
            }
        }
        if (speed == 0) {
            refreshCounters();
            return;
        }
        accum += clampedDt * speed;
        float stepInterval = 0.85f;
        int steps = 0;
        while (accum >= stepInterval && steps < 4) {
            accum -= stepInterval;
            stepSimulation();
            steps++;
        }
        if (accum > stepInterval) {
            accum = stepInterval;
        }
        refreshCounters();
    }

    public void stepSimulation() {
        totalTicks++;
        AstralWorldState next = world.copy();
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        boolean eclipseActive = eclipseTimer > 0f;

        for (int y = 0; y < AstralWorldState.SIZE; y++) {
            for (int x = 0; x < AstralWorldState.SIZE; x++) {
                int t = world.getTerrain(x, y);
                int h = world.getHeight(x, y);
                int st = world.getStructure(x, y);

                if (t == AstralWorldState.FIRE) {
                    // Evaporate nearby water, melt snow, ignite adjacent forest
                    for (int[] d : dirs) {
                        int nx = x + d[0];
                        int ny = y + d[1];
                        if (!AstralWorldState.inBounds(nx, ny)) {
                            continue;
                        }
                        int nt = world.getTerrain(nx, ny);
                        if (nt == AstralWorldState.FOREST && rng.nextFloat() < 0.30f) {
                            next.setTerrain(nx, ny, AstralWorldState.FIRE);
                            reactionCount++;
                        } else if ((nt == AstralWorldState.SNOW || nt == AstralWorldState.ICE) && rng.nextFloat() < 0.45f) {
                            next.setTerrain(nx, ny, AstralWorldState.WATER);
                            reactionCount++;
                        } else if (nt == AstralWorldState.WATER && rng.nextFloat() < 0.25f) {
                            next.setTerrain(nx, ny, AstralWorldState.STEAM);
                            reactionCount++;
                            if (rng.nextFloat() < 0.35f) {
                                spawnCloud(nx, ny);
                            }
                        }
                    }
                    if (rng.nextFloat() < 0.14f) {
                        next.setTerrain(x, y, AstralWorldState.ASH);
                    }
                } else if (t == AstralWorldState.WATER) {
                    // Downhill water flow
                    for (int[] d : dirs) {
                        int nx = x + d[0];
                        int ny = y + d[1];
                        if (!AstralWorldState.inBounds(nx, ny)) {
                            continue;
                        }
                        int nh = world.getHeight(nx, ny);
                        int nt = world.getTerrain(nx, ny);
                        if (nh < h && nt != AstralWorldState.WATER && nt != AstralWorldState.VOID
                                && nt != AstralWorldState.TREE_NODE && rng.nextFloat() < 0.22f) {
                            next.setTerrain(nx, ny, AstralWorldState.WATER);
                            if (next.getStructure(nx, ny) != AstralWorldState.STRUCTURE_BRIDGE) {
                                next.setStructure(nx, ny, AstralWorldState.STRUCTURE_NONE);
                            }
                        }
                    }
                } else if (t == AstralWorldState.STEAM) {
                    if (rng.nextFloat() < 0.32f) {
                        next.setTerrain(x, y, AstralWorldState.GRASS);
                    }
                } else if (t == AstralWorldState.ASH && rng.nextFloat() < 0.16f) {
                    next.setTerrain(x, y, AstralWorldState.GRASS);
                }

                // Structure passive aura effects
                if (st == AstralWorldState.STRUCTURE_SHRINE && rng.nextFloat() < 0.22f) {
                    for (int[] d : dirs) {
                        int nx = x + d[0];
                        int ny = y + d[1];
                        if (AstralWorldState.inBounds(nx, ny) && next.getTerrain(nx, ny) == AstralWorldState.ASH) {
                            next.setTerrain(nx, ny, AstralWorldState.GRASS);
                        }
                    }
                } else if (st == AstralWorldState.STRUCTURE_CAMPFIRE && rng.nextFloat() < 0.20f) {
                    ecosystem.addEffect(EffectType.SPARK, x, y, 0xFFFFB347, 0.35f);
                }

                // Autonomous faction expansion / skirmishes (Void boosted under Solar Eclipse)
                int f = world.getFaction(x, y);
                float expandChance = (eclipseActive && f == AstralWorldState.FACTION_VOID) ? 0.30f : 0.18f;
                if (f != AstralWorldState.FACTION_NONE && rng.nextFloat() < expandChance) {
                    int[] d = dirs[rng.nextInt(4)];
                    int nx = x + d[0];
                    int ny = y + d[1];
                    if (AstralWorldState.inBounds(nx, ny)) {
                        int nt = world.getTerrain(nx, ny);
                        if (nt != AstralWorldState.VOID && nt != AstralWorldState.FIRE && nt != AstralWorldState.TREE_NODE) {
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
        for (int i = 0; i < clouds.size(); i++) {
            StormCloud c = clouds.get(i);
            int cx = Math.round(c.gx);
            int cy = Math.round(c.gy);
            if (AstralWorldState.inBounds(cx, cy)) {
                int t = next.getTerrain(cx, cy);
                if (t == AstralWorldState.FIRE) {
                    next.setTerrain(cx, cy, AstralWorldState.STEAM);
                    reactionCount++;
                } else if (t == AstralWorldState.GRASS && rng.nextFloat() < 0.25f) {
                    next.setTerrain(cx, cy, AstralWorldState.FOREST);
                } else if (t == AstralWorldState.ASH && rng.nextFloat() < 0.4f) {
                    next.setTerrain(cx, cy, AstralWorldState.GRASS);
                }
            }
        }

        // Copy back terrain, height, faction, and structure layer
        for (int y = 0; y < AstralWorldState.SIZE; y++) {
            for (int x = 0; x < AstralWorldState.SIZE; x++) {
                world.setTerrain(x, y, next.getTerrain(x, y));
                world.setHeight(x, y, next.getHeight(x, y));
                world.setFaction(x, y, next.getFaction(x, y));
                world.setStructure(x, y, next.getStructure(x, y));
            }
        }

        // Step autonomous ecosystem agents (may build new structures directly onto world!)
        ecosystem.stepAi(world, rng, eclipseActive);
        refreshCounters();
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

    private void refreshCounters() {
        this.agentCount = ecosystem.countAgents();
        this.structureCount = world.countStructures();
    }
}
