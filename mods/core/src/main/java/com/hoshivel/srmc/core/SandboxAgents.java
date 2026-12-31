package com.hoshivel.srmc.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Autonomous miniature ecosystem for Mode 2 (God Sandbox).
 * Manages living settlers, World Tree guardian golems, wild beasts, smooth 60 FPS interpolation,
 * resource gathering, autonomous structure construction onto AstralWorldState, faction skirmishes,
 * and transient particle effects.
 */
public final class SandboxAgents {
    public static final int MAX_AGENTS = 18;
    public static final int MAX_EFFECTS = 48;
    public static final int MAX_AUTO_STRUCTURES = 16;

    private static final int[][] CARDINALS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    public enum AgentKind {
        SUN_SETTLER("agent.sun_settler", AstralWorldState.FACTION_SUN, 4, 5, 14, 4, 1.15f, 0xFFFF8C24),
        FROST_SETTLER("agent.frost_settler", AstralWorldState.FACTION_FROST, 5, 5, 15, 4, 1.10f, 0xFF73C9FF),
        VOID_SETTLER("agent.void_settler", AstralWorldState.FACTION_VOID, 6, 5, 14, 5, 1.20f, 0xFF9D5EFF),
        ELEMENTAL_GOLEM("agent.elemental_golem", AstralWorldState.FACTION_NONE, 7, 5, 28, 6, 0.78f, 0xFF43CBE0),
        WILD_BEAST("agent.wild_beast", AstralWorldState.FACTION_NONE, 2, 5, 12, 4, 1.32f, 0xFFFF6B57);

        public final String nameKey;
        public final int faction;
        public final int spriteX;
        public final int spriteY;
        public final int baseMaxHp;
        public final int attack;
        public final float moveSpeed;
        public final int accentArgb;

        AgentKind(String nameKey, int faction, int spriteX, int spriteY,
                  int baseMaxHp, int attack, float moveSpeed, int accentArgb) {
            this.nameKey = nameKey;
            this.faction = faction;
            this.spriteX = spriteX;
            this.spriteY = spriteY;
            this.baseMaxHp = baseMaxHp;
            this.attack = attack;
            this.moveSpeed = moveSpeed;
            this.accentArgb = accentArgb;
        }

        public boolean isSettler() {
            return this == SUN_SETTLER || this == FROST_SETTLER || this == VOID_SETTLER;
        }

        public static AgentKind forFaction(int faction) {
            if (faction == AstralWorldState.FACTION_SUN) {
                return SUN_SETTLER;
            }
            if (faction == AstralWorldState.FACTION_FROST) {
                return FROST_SETTLER;
            }
            if (faction == AstralWorldState.FACTION_VOID) {
                return VOID_SETTLER;
            }
            return null;
        }
    }

    public enum AgentState {
        GATHER,
        BUILD,
        PATROL,
        FIGHT,
        FLEE
    }

    public enum EffectType {
        RING,
        BOLT,
        METEOR,
        BLOOM,
        SPARK
    }

    public static final class SandboxAgent {
        public final int id;
        public final AgentKind kind;
        public final int faction;
        public int spriteX;
        public int spriteY;
        public float fx;
        public float fy;
        public int gx;
        public int gy;
        public int homeX;
        public int homeY;
        public int hp;
        public int maxHp;
        public int carriedResources;
        public AgentState state;
        public float moveSpeed;
        public float actionCooldown;
        public float hurtFlash;
        public float bobPhase;
        public int buildTargetX;
        public int buildTargetY;
        public int buildStructureType;

        public SandboxAgent(int id, AgentKind kind, int gx, int gy, int spriteX, int spriteY, float bobPhase) {
            this.id = id;
            this.kind = kind;
            this.faction = kind.faction;
            this.spriteX = spriteX;
            this.spriteY = spriteY;
            this.fx = gx;
            this.fy = gy;
            this.gx = gx;
            this.gy = gy;
            this.homeX = gx;
            this.homeY = gy;
            this.hp = kind.baseMaxHp;
            this.maxHp = kind.baseMaxHp;
            this.carriedResources = 0;
            this.state = AgentState.PATROL;
            this.moveSpeed = kind.moveSpeed;
            this.actionCooldown = 0f;
            this.hurtFlash = 0f;
            this.bobPhase = bobPhase;
            this.buildTargetX = -1;
            this.buildTargetY = -1;
            this.buildStructureType = AstralWorldState.STRUCTURE_NONE;
        }

        public boolean alive() {
            return hp > 0;
        }

        public int gridX() {
            return clampGrid(Math.round(fx));
        }

        public int gridY() {
            return clampGrid(Math.round(fy));
        }
    }

    public static final class SandboxEffect {
        public final EffectType type;
        public final float fx;
        public final float fy;
        public final float tx;
        public final float ty;
        public final int argb;
        public final float maxLife;
        public float life;
        public final float radius;

        public SandboxEffect(EffectType type, float fx, float fy, float tx, float ty,
                             int argb, float duration, float radius) {
            this.type = type;
            this.fx = fx;
            this.fy = fy;
            this.tx = tx;
            this.ty = ty;
            this.argb = argb;
            this.maxLife = Math.max(0.05f, duration);
            this.life = this.maxLife;
            this.radius = radius;
        }

        public float progress() {
            return 1.0f - (life / maxLife);
        }
    }

    public final List<SandboxAgent> agents = new ArrayList<SandboxAgent>();
    public final List<SandboxEffect> effects = new ArrayList<SandboxEffect>();

    private int nextId = 1;
    public int totalBuilt = 0;
    public int totalSkirmishes = 0;

    public void reset() {
        agents.clear();
        effects.clear();
        totalBuilt = 0;
        totalSkirmishes = 0;
    }

    public int countAgents() {
        int n = 0;
        for (int i = 0; i < agents.size(); i++) {
            if (agents.get(i).alive()) {
                n++;
            }
        }
        return n;
    }

    public void pruneDeadAgents() {
        for (int i = agents.size() - 1; i >= 0; i--) {
            if (!agents.get(i).alive()) {
                agents.remove(i);
            }
        }
    }

    public int countByKind(AgentKind kind) {
        int n = 0;
        for (int i = 0; i < agents.size(); i++) {
            SandboxAgent a = agents.get(i);
            if (a.alive() && a.kind == kind) {
                n++;
            }
        }
        return n;
    }

    public int countByFaction(int faction) {
        int n = 0;
        for (int i = 0; i < agents.size(); i++) {
            SandboxAgent a = agents.get(i);
            if (a.alive() && a.faction == faction) {
                n++;
            }
        }
        return n;
    }

    public SandboxAgent spawnAgent(AstralWorldState world, AgentKind kind, int gx, int gy, Random rng) {
        if (kind == null || agents.size() >= MAX_AGENTS || !AstralWorldState.inBounds(gx, gy)) {
            return null;
        }
        int sx = kind.spriteX;
        int sy = kind.spriteY;
        // Volcanic/stony wild beasts render as Magma Golem (3,5); wildland beasts render as Corrupted Wolf (2,5)
        if (kind == AgentKind.WILD_BEAST && world != null) {
            int t = world.getTerrain(gx, gy);
            if (t == AstralWorldState.FIRE || t == AstralWorldState.ASH || t == AstralWorldState.STONE) {
                sx = 3;
                sy = 5;
            }
        }
        float phase = rng != null ? rng.nextFloat() * 6.283185f : (nextId * 0.9f);
        SandboxAgent agent = new SandboxAgent(nextId++, kind, gx, gy, sx, sy, phase);
        agents.add(agent);
        return agent;
    }

    /**
     * Spawns a faction settler when under cap and no friendly settler is already standing directly on the tile.
     */
    public SandboxAgent spawnFactionSettler(AstralWorldState world, int faction, int gx, int gy, Random rng) {
        AgentKind kind = AgentKind.forFaction(faction);
        if (kind == null || agents.size() >= MAX_AGENTS || !AstralWorldState.inBounds(gx, gy)) {
            return null;
        }
        if (world != null && world.getTerrain(gx, gy) == AstralWorldState.VOID) {
            return null;
        }
        for (int i = 0; i < agents.size(); i++) {
            SandboxAgent a = agents.get(i);
            if (a.kind == kind && Math.hypot(a.fx - gx, a.fy - gy) < 0.65) {
                return null;
            }
        }
        SandboxAgent spawned = spawnAgent(world, kind, gx, gy, rng);
        if (spawned != null) {
            addEffect(EffectType.RING, gx, gy, gx, gy, kind.accentArgb, 0.45f, 0.7f);
        }
        return spawned;
    }

    public void addEffect(EffectType type, float fx, float fy, float tx, float ty,
                          int argb, float duration, float radius) {
        if (effects.size() >= MAX_EFFECTS) {
            effects.remove(0);
        }
        effects.add(new SandboxEffect(type, fx, fy, tx, ty, argb, duration, radius));
    }

    public void addEffect(EffectType type, float fx, float fy, int argb, float duration) {
        addEffect(type, fx, fy, fx, fy, argb, duration, 0.85f);
    }

    /**
     * Seeds initial settlers, a World Tree guardian golem, and ambient wild beasts from the current map.
     */
    public void seedFromWorld(AstralWorldState world, Random rng) {
        if (world == null) {
            return;
        }
        int[] factions = {AstralWorldState.FACTION_SUN, AstralWorldState.FACTION_FROST, AstralWorldState.FACTION_VOID};
        for (int fi = 0; fi < factions.length; fi++) {
            int f = factions[fi];
            List<int[]> tiles = findFactionTiles(world, f);
            int spawnCount = Math.min(2, tiles.size());
            for (int i = 0; i < spawnCount; i++) {
                int[] pos = tiles.get(i);
                SandboxAgent s = spawnAgent(world, AgentKind.forFaction(f), pos[0], pos[1], rng);
                if (s != null) {
                    s.carriedResources = 1;
                }
            }
            // If a faction has at least 1 territory tile, add a second companion nearby so colonies look active
            if (tiles.size() == 1) {
                int[] pos = tiles.get(0);
                int[] adj = findWalkableNeighbor(world, pos[0], pos[1], rng);
                if (adj != null) {
                    SandboxAgent s = spawnAgent(world, AgentKind.forFaction(f), adj[0], adj[1], rng);
                    if (s != null) {
                        s.homeX = pos[0];
                        s.homeY = pos[1];
                        s.carriedResources = 1;
                    }
                }
            }
        }

        // Spawn an Elemental Golem guardian next to the Shattered Realms Tree if present
        int[] tree = findTreeNode(world);
        if (tree != null) {
            int[] guardPos = findWalkableNeighbor(world, tree[0], tree[1], rng);
            if (guardPos != null) {
                spawnAgent(world, AgentKind.ELEMENTAL_GOLEM, guardPos[0], guardPos[1], rng);
            } else {
                spawnAgent(world, AgentKind.ELEMENTAL_GOLEM, tree[0], tree[1], rng);
            }
        }

        // Spawn 1-2 wild beasts on unclaimed outer forest/ruin/stone/den tiles
        int beastsSpawned = 0;
        for (int y = 0; y < AstralWorldState.SIZE && beastsSpawned < 2; y++) {
            for (int x = 0; x < AstralWorldState.SIZE && beastsSpawned < 2; x++) {
                int t = world.getTerrain(x, y);
                int s = world.getStructure(x, y);
                if (world.getFaction(x, y) != AstralWorldState.FACTION_NONE) {
                    continue;
                }
                if (s == AstralWorldState.STRUCTURE_DEN
                        || (t == AstralWorldState.RUIN && (x + y) % 2 == 0)
                        || (t == AstralWorldState.STONE && (x == 5 || y == 5) && (x + y) % 3 == 0)) {
                    if (isFarFromTree(tree, x, y, 2) && spawnAgent(world, AgentKind.WILD_BEAST, x, y, rng) != null) {
                        beastsSpawned++;
                    }
                }
            }
        }
    }

    /**
     * Smooth per-frame position interpolation and particle decay for crisp 60 FPS rendering.
     */
    public void updateSmooth(AstralWorldState world, float dt, int speedMultiplier, boolean eclipseActive) {
        if (dt <= 0f) {
            return;
        }
        // Always decay visual effects smoothly
        for (int i = effects.size() - 1; i >= 0; i--) {
            SandboxEffect e = effects.get(i);
            e.life -= dt;
            if (e.life <= 0f) {
                effects.remove(i);
            }
        }

        if (speedMultiplier <= 0) {
            return;
        }
        float speedScale = speedMultiplier >= 3 ? 2.15f : 1.0f;
        for (int i = 0; i < agents.size(); i++) {
            SandboxAgent a = agents.get(i);
            if (!a.alive()) {
                continue;
            }
            if (a.hurtFlash > 0f) {
                a.hurtFlash = Math.max(0f, a.hurtFlash - dt);
            }
            if (a.actionCooldown > 0f) {
                a.actionCooldown = Math.max(0f, a.actionCooldown - dt * speedScale);
            }
            float dx = a.gx - a.fx;
            float dy = a.gy - a.fy;
            float dist = (float) Math.hypot(dx, dy);
            if (dist > 0.005f) {
                float boost = (a.state == AgentState.FLEE || a.state == AgentState.FIGHT) ? 1.25f : 1.0f;
                if (eclipseActive && a.faction == AstralWorldState.FACTION_VOID) {
                    boost *= 1.18f;
                }
                float step = a.moveSpeed * boost * speedScale * dt;
                if (step >= dist) {
                    a.fx = a.gx;
                    a.fy = a.gy;
                } else {
                    a.fx += (dx / dist) * step;
                    a.fy += (dy / dist) * step;
                }
            }
        }
    }

    /**
     * Discrete simulation step executed once per sandbox tick.
     * Drives population replenishment, AI states, autonomous structure building, and combat.
     */
    public void stepAi(AstralWorldState world, Random rng, boolean eclipseActive) {
        if (world == null || rng == null) {
            return;
        }

        int[] tree = findTreeNode(world);

        // 1. Defensive towers fire bolts at nearby hostile wild beasts or rival trespassers
        fireDefensiveTowers(world, rng);

        // 2. Replenish settlers, tree guardian, and wild beasts within the strict MAX_AGENTS cap
        replenishPopulations(world, tree, rng, eclipseActive);

        // 3. Evaluate each agent's terrain hazards, state transitions, building, and skirmishes
        for (int i = 0; i < agents.size(); i++) {
            SandboxAgent a = agents.get(i);
            if (!a.alive()) {
                continue;
            }
            int cx = a.gridX();
            int cy = a.gridY();
            int curTerrain = world.getTerrain(cx, cy);

            // Rescue or apply hazard damage
            if (curTerrain == AstralWorldState.VOID) {
                int[] rescue = findWalkableNeighbor(world, cx, cy, rng);
                if (rescue != null) {
                    a.gx = rescue[0];
                    a.gy = rescue[1];
                    a.hp -= 2;
                    a.hurtFlash = 0.3f;
                } else {
                    a.hp = 0;
                    addEffect(EffectType.SPARK, a.fx, a.fy, 0xFF9D5EFF, 0.4f);
                    continue;
                }
            } else if (curTerrain == AstralWorldState.FIRE) {
                boolean fireResistant = (a.kind == AgentKind.SUN_SETTLER)
                        || (a.kind == AgentKind.WILD_BEAST && a.spriteX == 3 && a.spriteY == 5);
                if (!fireResistant) {
                    a.hp -= (a.kind == AgentKind.FROST_SETTLER ? 3 : 2);
                    a.hurtFlash = 0.35f;
                    addEffect(EffectType.SPARK, a.fx, a.fy, 0xFFFF8C24, 0.3f);
                }
            }

            // Hostile spikes hazard
            if (world.getStructure(cx, cy) == AstralWorldState.STRUCTURE_SPIKES) {
                int sf = world.getFaction(cx, cy);
                if (sf != AstralWorldState.FACTION_NONE && sf != a.faction && a.kind != AgentKind.ELEMENTAL_GOLEM) {
                    a.hp -= 2;
                    a.hurtFlash = 0.25f;
                    addEffect(EffectType.SPARK, a.fx, a.fy, 0xFFD7E6FF, 0.25f);
                }
            }

            if (!a.alive()) {
                addEffect(EffectType.RING, a.fx, a.fy, a.kind.accentArgb, 0.45f);
                continue;
            }

            // Passive healing near campfires, shrines, World Tree, or eclipse Void buff
            if (a.hp < a.maxHp) {
                if (hasNearbyStructure(world, cx, cy, AstralWorldState.STRUCTURE_CAMPFIRE, 1)
                        || hasNearbyStructure(world, cx, cy, AstralWorldState.STRUCTURE_SHRINE, 1)
                        || (tree != null && Math.abs(cx - tree[0]) + Math.abs(cy - tree[1]) <= 1)) {
                    a.hp = Math.min(a.maxHp, a.hp + 1);
                } else if (eclipseActive && a.faction == AstralWorldState.FACTION_VOID) {
                    a.hp = Math.min(a.maxHp, a.hp + 1);
                }
            }

            // World Tree guardian behavior: quench adjacent fire and intercept threats
            if (a.kind == AgentKind.ELEMENTAL_GOLEM) {
                stepGolemAi(a, world, tree, rng);
                continue;
            }

            // Wild beast behavior: hunt nearby settlers or roam ruins/forests
            if (a.kind == AgentKind.WILD_BEAST) {
                stepWildBeastAi(a, world, rng);
                continue;
            }

            // Faction settler AI: FLEE -> FIGHT -> BUILD -> GATHER -> PATROL
            stepSettlerAi(a, world, tree, rng, eclipseActive);
        }

        // 4. Prune defeated agents
        for (int i = agents.size() - 1; i >= 0; i--) {
            if (!agents.get(i).alive()) {
                agents.remove(i);
            }
        }
    }

    private void fireDefensiveTowers(AstralWorldState world, Random rng) {
        for (int y = 0; y < AstralWorldState.SIZE; y++) {
            for (int x = 0; x < AstralWorldState.SIZE; x++) {
                if (world.getStructure(x, y) != AstralWorldState.STRUCTURE_TOWER) {
                    continue;
                }
                int towerFaction = world.getFaction(x, y);
                SandboxAgent target = null;
                double bestDist = 2.6;
                for (int i = 0; i < agents.size(); i++) {
                    SandboxAgent a = agents.get(i);
                    if (!a.alive() || a.kind == AgentKind.ELEMENTAL_GOLEM) {
                        continue;
                    }
                    boolean hostile = (a.kind == AgentKind.WILD_BEAST)
                            || (towerFaction != AstralWorldState.FACTION_NONE
                            && a.faction != AstralWorldState.FACTION_NONE
                            && a.faction != towerFaction);
                    if (!hostile) {
                        continue;
                    }
                    double d = Math.hypot(a.fx - x, a.fy - y);
                    if (d < bestDist) {
                        bestDist = d;
                        target = a;
                    }
                }
                if (target != null && rng.nextFloat() < 0.55f) {
                    target.hp -= 2;
                    target.hurtFlash = 0.3f;
                    int boltCol = towerFaction == AstralWorldState.FACTION_SUN ? 0xFFFFB347
                            : (towerFaction == AstralWorldState.FACTION_FROST ? 0xFF73C9FF : 0xFFB888FF);
                    addEffect(EffectType.BOLT, x, y, target.fx, target.fy, boltCol, 0.32f, 0.5f);
                    addEffect(EffectType.SPARK, target.fx, target.fy, boltCol, 0.25f);
                    totalSkirmishes++;
                    if (!target.alive()) {
                        addEffect(EffectType.RING, target.fx, target.fy, target.kind.accentArgb, 0.45f);
                    }
                }
            }
        }
    }

    private void replenishPopulations(AstralWorldState world, int[] tree, Random rng, boolean eclipseActive) {
        if (agents.size() >= MAX_AGENTS) {
            return;
        }
        int[] factions = {AstralWorldState.FACTION_SUN, AstralWorldState.FACTION_FROST, AstralWorldState.FACTION_VOID};
        for (int fi = 0; fi < factions.length && agents.size() < MAX_AGENTS; fi++) {
            int f = factions[fi];
            List<int[]> tiles = findFactionTiles(world, f);
            if (tiles.isEmpty()) {
                continue;
            }
            int current = countByFaction(f);
            int desired = Math.min(5, Math.max(2, 1 + tiles.size() / 3));
            if (eclipseActive && f == AstralWorldState.FACTION_VOID) {
                desired = Math.min(6, desired + 1);
            }
            if (current < desired && rng.nextFloat() < 0.32f) {
                int[] pick = tiles.get(rng.nextInt(tiles.size()));
                if (isWalkable(world, pick[0], pick[1])) {
                    SandboxAgent s = spawnAgent(world, AgentKind.forFaction(f), pick[0], pick[1], rng);
                    if (s != null) {
                        addEffect(EffectType.RING, pick[0], pick[1], s.kind.accentArgb, 0.45f);
                    }
                }
            }
        }

        // Guardian Elemental Golem for World Tree
        if (tree != null && agents.size() < MAX_AGENTS && countByKind(AgentKind.ELEMENTAL_GOLEM) < 1
                && rng.nextFloat() < 0.25f) {
            int[] pos = findWalkableNeighbor(world, tree[0], tree[1], rng);
            if (pos != null) {
                spawnAgent(world, AgentKind.ELEMENTAL_GOLEM, pos[0], pos[1], rng);
                addEffect(EffectType.BLOOM, pos[0], pos[1], 0xFF43CBE0, 0.6f);
            }
        }

        // Wild beasts emerge from dens or outer ruins
        int maxBeasts = eclipseActive ? 4 : 3;
        if (agents.size() < MAX_AGENTS && countByKind(AgentKind.WILD_BEAST) < maxBeasts && rng.nextFloat() < 0.18f) {
            List<int[]> dens = findWildSpawnTiles(world, tree);
            if (!dens.isEmpty()) {
                int[] pos = dens.get(rng.nextInt(dens.size()));
                spawnAgent(world, AgentKind.WILD_BEAST, pos[0], pos[1], rng);
                addEffect(EffectType.SPARK, pos[0], pos[1], 0xFFFF6B57, 0.35f);
            }
        }
    }

    private void stepGolemAi(SandboxAgent a, AstralWorldState world, int[] tree, Random rng) {
        int anchorX = tree != null ? tree[0] : 3;
        int anchorY = tree != null ? tree[1] : 3;
        int cx = a.gridX();
        int cy = a.gridY();

        // Quench any fire threatening the World Tree
        if (tree != null) {
            for (int[] d : CARDINALS) {
                int nx = tree[0] + d[0];
                int ny = tree[1] + d[1];
                if (AstralWorldState.inBounds(nx, ny) && world.getTerrain(nx, ny) == AstralWorldState.FIRE) {
                    world.setTerrain(nx, ny, AstralWorldState.STEAM);
                    a.gx = nx;
                    a.gy = ny;
                    a.state = AgentState.PATROL;
                    addEffect(EffectType.BLOOM, nx, ny, 0xFF43CBE0, 0.55f);
                    return;
                }
            }
        }

        // Fight nearby wild beasts or hostiles close to the World Tree
        SandboxAgent threat = findNearestHostile(a, 3.0, tree);
        if (threat != null) {
            engageTarget(a, threat, world, rng, false);
            return;
        }

        // Patrol calmly around the World Tree
        a.state = AgentState.PATROL;
        int distToTree = Math.abs(cx - anchorX) + Math.abs(cy - anchorY);
        if (distToTree > 2) {
            stepToward(a, world, anchorX, anchorY);
        } else {
            int[] next = findWalkableNeighborNear(world, cx, cy, anchorX, anchorY, 2, rng);
            if (next != null) {
                a.gx = next[0];
                a.gy = next[1];
            }
        }
    }

    private void stepWildBeastAi(SandboxAgent a, AstralWorldState world, Random rng) {
        SandboxAgent prey = findNearestHostile(a, 2.8, null);
        if (prey != null) {
            engageTarget(a, prey, world, rng, false);
            return;
        }
        a.state = AgentState.PATROL;
        int[] next = findWalkableNeighbor(world, a.gridX(), a.gridY(), rng);
        if (next != null) {
            a.gx = next[0];
            a.gy = next[1];
        }
    }

    private void stepSettlerAi(SandboxAgent a, AstralWorldState world, int[] tree, Random rng, boolean eclipseActive) {
        int cx = a.gridX();
        int cy = a.gridY();

        // 1. Flee if critically injured or standing on burning ground
        boolean burning = world.getTerrain(cx, cy) == AstralWorldState.FIRE && a.kind != AgentKind.SUN_SETTLER;
        if (a.hp <= a.maxHp / 3 || burning) {
            a.state = AgentState.FLEE;
            int[] safe = findSafestTile(world, a, cx, cy);
            if (safe != null) {
                a.gx = safe[0];
                a.gy = safe[1];
            }
            return;
        }

        // 2. Engage nearby hostile rivals or wild beasts
        SandboxAgent hostile = findNearestHostile(a, eclipseActive && a.faction == AstralWorldState.FACTION_VOID ? 3.2 : 2.3, null);
        if (hostile != null) {
            engageTarget(a, hostile, world, rng, eclipseActive);
            return;
        }

        // 3. Autonomous structure construction when carrying >= 2 resources
        if (a.carriedResources >= 2 && world.countStructures() < MAX_AUTO_STRUCTURES) {
            int[] plan = findBestBuildPlan(world, a, tree, cx, cy);
            if (plan != null) {
                int bx = plan[0];
                int by = plan[1];
                int structType = plan[2];
                a.state = AgentState.BUILD;
                a.buildTargetX = bx;
                a.buildTargetY = by;
                a.buildStructureType = structType;
                double dist = Math.hypot(a.fx - bx, a.fy - by);
                if (dist <= 1.35) {
                    world.setStructure(bx, by, structType);
                    if (structType != AstralWorldState.STRUCTURE_BRIDGE) {
                        world.setFaction(bx, by, a.faction);
                    }
                    a.carriedResources = Math.max(0, a.carriedResources - 2);
                    a.buildStructureType = AstralWorldState.STRUCTURE_NONE;
                    totalBuilt++;
                    addEffect(EffectType.RING, bx, by, a.kind.accentArgb, 0.65f);
                    addEffect(EffectType.SPARK, bx, by, 0xFFFFF0B3, 0.45f);
                    return;
                }
                // Walk toward build site (or adjacent tile for bridges over water)
                if (structType == AstralWorldState.STRUCTURE_BRIDGE) {
                    int[] shore = findWalkableNeighbor(world, bx, by, rng);
                    if (shore != null) {
                        stepToward(a, world, shore[0], shore[1]);
                        return;
                    }
                } else {
                    stepToward(a, world, bx, by);
                    return;
                }
            }
        }

        // 4. Gather resources from Forest / Stone / Ruin / Snow / World Tree
        if (a.carriedResources < 3) {
            int[] resTile = findNearestResourceTile(world, cx, cy);
            if (resTile != null) {
                a.state = AgentState.GATHER;
                int dist = Math.abs(cx - resTile[0]) + Math.abs(cy - resTile[1]);
                if (dist <= 1) {
                    a.gx = resTile[0];
                    a.gy = resTile[1];
                    a.carriedResources++;
                    if (world.getFaction(resTile[0], resTile[1]) == AstralWorldState.FACTION_NONE
                            && world.getTerrain(resTile[0], resTile[1]) != AstralWorldState.TREE_NODE
                            && rng.nextFloat() < 0.35f) {
                        world.setFaction(resTile[0], resTile[1], a.faction);
                    }
                    addEffect(EffectType.SPARK, resTile[0], resTile[1], a.kind.accentArgb, 0.3f);
                    return;
                }
                stepToward(a, world, resTile[0], resTile[1]);
                return;
            }
        }

        // 5. Patrol home territory and borders
        a.state = AgentState.PATROL;
        int[] patrol = findWalkableNeighbor(world, cx, cy, rng);
        if (patrol != null) {
            a.gx = patrol[0];
            a.gy = patrol[1];
        }
    }

    private void engageTarget(SandboxAgent attacker, SandboxAgent target, AstralWorldState world,
                              Random rng, boolean eclipseActive) {
        attacker.state = AgentState.FIGHT;
        double dist = Math.hypot(attacker.fx - target.fx, attacker.fy - target.fy);
        if (dist <= 1.38) {
            int dmg = attacker.kind.attack + (rng.nextInt(3) - 1);
            if (eclipseActive && attacker.faction == AstralWorldState.FACTION_VOID) {
                dmg += 2;
            }
            dmg = Math.max(1, dmg);
            target.hp -= dmg;
            target.hurtFlash = 0.35f;
            float mx = (attacker.fx + target.fx) * 0.5f;
            float my = (attacker.fy + target.fy) * 0.5f;
            addEffect(EffectType.SPARK, mx, my, attacker.kind.accentArgb, 0.35f);
            totalSkirmishes++;
            if (!target.alive()) {
                addEffect(EffectType.RING, target.fx, target.fy, target.kind.accentArgb, 0.55f);
                if (attacker.kind.isSettler()) {
                    attacker.carriedResources = Math.min(5, attacker.carriedResources + 1);
                }
                attacker.hp = Math.min(attacker.maxHp, attacker.hp + 2);
            }
        } else {
            stepToward(attacker, world, target.gridX(), target.gridY());
        }
    }

    private SandboxAgent findNearestHostile(SandboxAgent self, double maxRange, int[] tree) {
        SandboxAgent best = null;
        double bestDist = maxRange;
        for (int i = 0; i < agents.size(); i++) {
            SandboxAgent other = agents.get(i);
            if (other == self || !other.alive()) {
                continue;
            }
            if (!isHostileTo(self, other, tree)) {
                continue;
            }
            double d = Math.hypot(self.fx - other.fx, self.fy - other.fy);
            if (d < bestDist) {
                bestDist = d;
                best = other;
            }
        }
        return best;
    }

    private static boolean isHostileTo(SandboxAgent self, SandboxAgent other, int[] tree) {
        if (self.kind == AgentKind.WILD_BEAST) {
            return other.kind != AgentKind.WILD_BEAST;
        }
        if (self.kind == AgentKind.ELEMENTAL_GOLEM) {
            if (other.kind == AgentKind.WILD_BEAST) {
                return true;
            }
            if (tree != null && other.state == AgentState.FIGHT
                    && Math.hypot(other.fx - tree[0], other.fy - tree[1]) <= 2.4) {
                return true;
            }
            return false;
        }
        // Faction settlers fight wild beasts and rival factions
        if (other.kind == AgentKind.WILD_BEAST) {
            return true;
        }
        return other.faction != AstralWorldState.FACTION_NONE && other.faction != self.faction;
    }

    /**
     * Picks the best autonomous structure site and type for a settler:
     * Shrine near World Tree, Bridge over Water, Campfire near cold tiles, Tower on elevated borders,
     * Portal on Ruins (Void), or defensive Spikes on contested borders.
     * Returns {bx, by, structureType} or null.
     */
    private int[] findBestBuildPlan(AstralWorldState world, SandboxAgent a, int[] tree, int cx, int cy) {
        int bestScore = 0;
        int bestX = -1;
        int bestY = -1;
        int bestType = AstralWorldState.STRUCTURE_NONE;

        for (int y = 0; y < AstralWorldState.SIZE; y++) {
            for (int x = 0; x < AstralWorldState.SIZE; x++) {
                int dist = Math.abs(x - cx) + Math.abs(y - cy);
                if (dist > 3) {
                    continue;
                }
                if (world.getStructure(x, y) != AstralWorldState.STRUCTURE_NONE) {
                    continue;
                }
                int t = world.getTerrain(x, y);
                if (t == AstralWorldState.VOID || t == AstralWorldState.FIRE || t == AstralWorldState.TREE_NODE) {
                    continue;
                }
                int f = world.getFaction(x, y);
                if (f != AstralWorldState.FACTION_NONE && f != a.faction) {
                    continue;
                }

                // 1. Bridge over water connecting land
                if (t == AstralWorldState.WATER) {
                    if (countDryNeighbors(world, x, y) >= 2 && !hasNearbyStructure(world, x, y, AstralWorldState.STRUCTURE_BRIDGE, 1)) {
                        int score = 95 - dist * 8;
                        if (score > bestScore) {
                            bestScore = score;
                            bestX = x;
                            bestY = y;
                            bestType = AstralWorldState.STRUCTURE_BRIDGE;
                        }
                    }
                    continue;
                }

                // 2. Shrine near Shattered Realms Tree
                if (tree != null) {
                    int td = Math.abs(x - tree[0]) + Math.abs(y - tree[1]);
                    if (td >= 1 && td <= 2 && !hasNearbyStructure(world, x, y, AstralWorldState.STRUCTURE_SHRINE, 2)) {
                        int score = 100 - dist * 8;
                        if (score > bestScore) {
                            bestScore = score;
                            bestX = x;
                            bestY = y;
                            bestType = AstralWorldState.STRUCTURE_SHRINE;
                        }
                    }
                }

                // 3. Campfire near snow/ice tiles
                if ((t == AstralWorldState.SNOW || hasAdjacentTerrain(world, x, y, AstralWorldState.SNOW)
                        || hasAdjacentTerrain(world, x, y, AstralWorldState.ICE))
                        && t != AstralWorldState.ICE
                        && !hasNearbyStructure(world, x, y, AstralWorldState.STRUCTURE_CAMPFIRE, 2)) {
                    int score = 88 - dist * 7;
                    if (score > bestScore) {
                        bestScore = score;
                        bestX = x;
                        bestY = y;
                        bestType = AstralWorldState.STRUCTURE_CAMPFIRE;
                    }
                }

                // 4. Tower on elevated or border tiles
                int h = world.getHeight(x, y);
                boolean border = isFactionBorder(world, x, y, a.faction);
                if ((h >= 3 || (h >= 2 && border))
                        && !hasNearbyStructure(world, x, y, AstralWorldState.STRUCTURE_TOWER, 2)) {
                    int score = (h >= 3 ? 84 : 76) - dist * 7;
                    if (score > bestScore) {
                        bestScore = score;
                        bestX = x;
                        bestY = y;
                        bestType = AstralWorldState.STRUCTURE_TOWER;
                    }
                }

                // 5. Void settlers build Portals on Ruins; other factions build Spikes on borders
                if (a.faction == AstralWorldState.FACTION_VOID && t == AstralWorldState.RUIN
                        && !hasNearbyStructure(world, x, y, AstralWorldState.STRUCTURE_PORTAL, 2)) {
                    int score = 86 - dist * 6;
                    if (score > bestScore) {
                        bestScore = score;
                        bestX = x;
                        bestY = y;
                        bestType = AstralWorldState.STRUCTURE_PORTAL;
                    }
                } else if (border && hasNearbyStructure(world, x, y, AstralWorldState.STRUCTURE_TOWER, 2)
                        && !hasNearbyStructure(world, x, y, AstralWorldState.STRUCTURE_SPIKES, 1)) {
                    int score = 62 - dist * 6;
                    if (score > bestScore) {
                        bestScore = score;
                        bestX = x;
                        bestY = y;
                        bestType = AstralWorldState.STRUCTURE_SPIKES;
                    }
                }
            }
        }

        if (bestType == AstralWorldState.STRUCTURE_NONE) {
            return null;
        }
        return new int[]{bestX, bestY, bestType};
    }

    private static int[] findNearestResourceTile(AstralWorldState world, int cx, int cy) {
        int bestDist = 5;
        int[] best = null;
        for (int y = 0; y < AstralWorldState.SIZE; y++) {
            for (int x = 0; x < AstralWorldState.SIZE; x++) {
                int t = world.getTerrain(x, y);
                if (t == AstralWorldState.FOREST || t == AstralWorldState.STONE
                        || t == AstralWorldState.RUIN || t == AstralWorldState.TREE_NODE
                        || t == AstralWorldState.SNOW || t == AstralWorldState.SAND) {
                    int d = Math.abs(x - cx) + Math.abs(y - cy);
                    if (d < bestDist && isWalkable(world, x, y)) {
                        bestDist = d;
                        best = new int[]{x, y};
                    }
                }
            }
        }
        return best;
    }

    private static int[] findSafestTile(AstralWorldState world, SandboxAgent a, int cx, int cy) {
        int[] best = null;
        int bestScore = Integer.MIN_VALUE;
        for (int[] d : CARDINALS) {
            int nx = cx + d[0];
            int ny = cy + d[1];
            if (!isWalkable(world, nx, ny)) {
                continue;
            }
            int score = 0;
            if (world.getTerrain(nx, ny) == AstralWorldState.FIRE) {
                score -= 40;
            }
            if (world.getFaction(nx, ny) == a.faction) {
                score += 12;
            }
            int st = world.getStructure(nx, ny);
            if (st == AstralWorldState.STRUCTURE_CAMPFIRE || st == AstralWorldState.STRUCTURE_SHRINE) {
                score += 20;
            }
            score -= (Math.abs(nx - a.homeX) + Math.abs(ny - a.homeY)) * 2;
            if (score > bestScore) {
                bestScore = score;
                best = new int[]{nx, ny};
            }
        }
        return best;
    }

    private static void stepToward(SandboxAgent a, AstralWorldState world, int tx, int ty) {
        int cx = a.gridX();
        int cy = a.gridY();
        int bestX = cx;
        int bestY = cy;
        int bestDist = Math.abs(tx - cx) + Math.abs(ty - cy);
        for (int[] d : CARDINALS) {
            int nx = cx + d[0];
            int ny = cy + d[1];
            if (!isWalkable(world, nx, ny)) {
                continue;
            }
            if (world.getTerrain(nx, ny) == AstralWorldState.FIRE && a.kind != AgentKind.SUN_SETTLER) {
                continue;
            }
            int dist = Math.abs(tx - nx) + Math.abs(ty - ny);
            if (dist < bestDist) {
                bestDist = dist;
                bestX = nx;
                bestY = ny;
            }
        }
        a.gx = bestX;
        a.gy = bestY;
    }

    public static boolean isWalkable(AstralWorldState world, int x, int y) {
        if (!AstralWorldState.inBounds(x, y)) {
            return false;
        }
        int t = world.getTerrain(x, y);
        if (t == AstralWorldState.VOID) {
            return false;
        }
        if (t == AstralWorldState.WATER) {
            return world.getStructure(x, y) == AstralWorldState.STRUCTURE_BRIDGE;
        }
        return true;
    }

    private static List<int[]> findFactionTiles(AstralWorldState world, int faction) {
        List<int[]> res = new ArrayList<int[]>();
        for (int y = 0; y < AstralWorldState.SIZE; y++) {
            for (int x = 0; x < AstralWorldState.SIZE; x++) {
                if (world.getFaction(x, y) == faction && isWalkable(world, x, y)) {
                    res.add(new int[]{x, y});
                }
            }
        }
        return res;
    }

    private static List<int[]> findWildSpawnTiles(AstralWorldState world, int[] tree) {
        List<int[]> res = new ArrayList<int[]>();
        for (int y = 0; y < AstralWorldState.SIZE; y++) {
            for (int x = 0; x < AstralWorldState.SIZE; x++) {
                if (!isWalkable(world, x, y) || !isFarFromTree(tree, x, y, 2)) {
                    continue;
                }
                int s = world.getStructure(x, y);
                int t = world.getTerrain(x, y);
                if (s == AstralWorldState.STRUCTURE_DEN || s == AstralWorldState.STRUCTURE_PORTAL
                        || (world.getFaction(x, y) == AstralWorldState.FACTION_NONE
                        && (t == AstralWorldState.RUIN || t == AstralWorldState.ASH || t == AstralWorldState.FOREST))) {
                    res.add(new int[]{x, y});
                }
            }
        }
        return res;
    }

    private static int[] findTreeNode(AstralWorldState world) {
        for (int y = 0; y < AstralWorldState.SIZE; y++) {
            for (int x = 0; x < AstralWorldState.SIZE; x++) {
                if (world.getTerrain(x, y) == AstralWorldState.TREE_NODE) {
                    return new int[]{x, y};
                }
            }
        }
        return null;
    }

    private static boolean isFarFromTree(int[] tree, int x, int y, int minDist) {
        if (tree == null) {
            return true;
        }
        return Math.abs(tree[0] - x) + Math.abs(tree[1] - y) >= minDist;
    }

    private static int[] findWalkableNeighbor(AstralWorldState world, int cx, int cy, Random rng) {
        List<int[]> opts = new ArrayList<int[]>(4);
        for (int[] d : CARDINALS) {
            int nx = cx + d[0];
            int ny = cy + d[1];
            if (isWalkable(world, nx, ny) && world.getTerrain(nx, ny) != AstralWorldState.FIRE) {
                opts.add(new int[]{nx, ny});
            }
        }
        if (opts.isEmpty()) {
            return null;
        }
        return opts.get(rng != null ? rng.nextInt(opts.size()) : 0);
    }

    private static int[] findWalkableNeighborNear(AstralWorldState world, int cx, int cy,
                                                  int anchorX, int anchorY, int maxRadius, Random rng) {
        List<int[]> opts = new ArrayList<int[]>(4);
        for (int[] d : CARDINALS) {
            int nx = cx + d[0];
            int ny = cy + d[1];
            if (isWalkable(world, nx, ny) && Math.abs(nx - anchorX) + Math.abs(ny - anchorY) <= maxRadius) {
                opts.add(new int[]{nx, ny});
            }
        }
        if (opts.isEmpty()) {
            return null;
        }
        return opts.get(rng != null ? rng.nextInt(opts.size()) : 0);
    }

    private static boolean hasNearbyStructure(AstralWorldState world, int cx, int cy, int structType, int radius) {
        for (int y = cy - radius; y <= cy + radius; y++) {
            for (int x = cx - radius; x <= cx + radius; x++) {
                if (AstralWorldState.inBounds(x, y) && world.getStructure(x, y) == structType) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean hasAdjacentTerrain(AstralWorldState world, int cx, int cy, int terrain) {
        for (int[] d : CARDINALS) {
            int nx = cx + d[0];
            int ny = cy + d[1];
            if (AstralWorldState.inBounds(nx, ny) && world.getTerrain(nx, ny) == terrain) {
                return true;
            }
        }
        return false;
    }

    private static int countDryNeighbors(AstralWorldState world, int cx, int cy) {
        int c = 0;
        for (int[] d : CARDINALS) {
            int nx = cx + d[0];
            int ny = cy + d[1];
            if (AstralWorldState.inBounds(nx, ny)) {
                int t = world.getTerrain(nx, ny);
                if (t != AstralWorldState.VOID && t != AstralWorldState.WATER) {
                    c++;
                }
            }
        }
        return c;
    }

    private static boolean isFactionBorder(AstralWorldState world, int cx, int cy, int faction) {
        boolean nearOwn = (world.getFaction(cx, cy) == faction);
        boolean nearOther = false;
        for (int[] d : CARDINALS) {
            int nx = cx + d[0];
            int ny = cy + d[1];
            if (AstralWorldState.inBounds(nx, ny)) {
                int nf = world.getFaction(nx, ny);
                if (nf == faction) {
                    nearOwn = true;
                } else if (world.getTerrain(nx, ny) != AstralWorldState.VOID) {
                    nearOther = true;
                }
            }
        }
        return nearOwn && nearOther;
    }

    private static int clampGrid(int v) {
        return v < 0 ? 0 : (v >= AstralWorldState.SIZE ? AstralWorldState.SIZE - 1 : v);
    }
}
