package com.hoshivel.srmc.core;

import java.util.Arrays;

/**
 * Shared terrain, structure, biome projection, and compact ASCII state codec ("SR1|...") for server-client sync.
 * Completely AWT-free so dedicated servers can validate and persist table dioramas safely.
 */
public final class AstralWorldState {
    public static final int SIZE = SrConstants.GRID_SIZE;

    public static final int VOID = 0;
    public static final int GRASS = 1;
    public static final int FOREST = 2;
    public static final int SNOW = 3;
    public static final int WATER = 4;
    public static final int STEAM = 5;
    public static final int FIRE = 6;
    public static final int STONE = 7;
    public static final int SAND = 8;
    public static final int RUIN = 9;
    public static final int ICE = 10;
    public static final int ASH = 11;
    public static final int TREE_NODE = 12;

    public static final int FACTION_NONE = 0;
    public static final int FACTION_SUN = 1;
    public static final int FACTION_FROST = 2;
    public static final int FACTION_VOID = 3;

    public static final int STRUCTURE_NONE = 0;
    public static final int STRUCTURE_CAMPFIRE = 1;
    public static final int STRUCTURE_TOWER = 2;
    public static final int STRUCTURE_BRIDGE = 3;
    public static final int STRUCTURE_SPIKES = 4;
    public static final int STRUCTURE_SHRINE = 5;
    public static final int STRUCTURE_DEN = 6;
    public static final int STRUCTURE_PORTAL = 7;

    public static final int BIOME_NONE = 0;
    public static final int BIOME_SNOWY = 1;
    public static final int BIOME_VOLCANIC = 2;
    public static final int BIOME_OCEAN = 3;
    public static final int BIOME_FOREST = 4;
    public static final int BIOME_DESERT = 5;
    public static final int BIOME_MOUNTAIN = 6;
    public static final int BIOME_VOID_END = 7;

    public static final int MAX_STAR_SHARDS = 9999;
    public static final int MAX_CLEARED_NODES = 999;
    public static final int MAX_TRIAL_STARS = 24;
    public static final int MAX_BLESSING_ID = 6;

    public static final String[] PRESET_NAMES = {"twin", "verdant", "caldera", "spire", "archipelago", "citadel"};

    private int mode; // 0=title, 1=expedition, 2=sandbox, 3=codex
    private int presetIndex;
    private int stage;
    private final int[] terrain = new int[SIZE * SIZE];
    private final int[] height = new int[SIZE * SIZE];
    private final int[] faction = new int[SIZE * SIZE];
    private final int[] structure = new int[SIZE * SIZE];

    private int biomeId;
    private int starShards;
    private int clearedNodes;
    private int trialStars;
    private int blessingId;

    public AstralWorldState() {
        applyPreset(0);
    }

    public int getMode() {
        return mode;
    }

    public void setMode(int mode) {
        this.mode = clamp(mode, 0, 3);
    }

    public int getPresetIndex() {
        return presetIndex;
    }

    public int getStage() {
        return stage;
    }

    public void setStage(int stage) {
        this.stage = clamp(stage, 0, 9);
    }

    public static boolean inBounds(int x, int y) {
        return x >= 0 && y >= 0 && x < SIZE && y < SIZE;
    }

    public int getTerrain(int x, int y) {
        if (!inBounds(x, y)) {
            return VOID;
        }
        return terrain[y * SIZE + x];
    }

    public void setTerrain(int x, int y, int t) {
        if (!inBounds(x, y)) {
            return;
        }
        terrain[y * SIZE + x] = clamp(t, 0, 12);
    }

    public int getHeight(int x, int y) {
        if (!inBounds(x, y)) {
            return 0;
        }
        return height[y * SIZE + x];
    }

    public void setHeight(int x, int y, int h) {
        if (!inBounds(x, y)) {
            return;
        }
        height[y * SIZE + x] = clamp(h, 0, 4);
    }

    public int getFaction(int x, int y) {
        if (!inBounds(x, y)) {
            return FACTION_NONE;
        }
        return faction[y * SIZE + x];
    }

    public void setFaction(int x, int y, int f) {
        if (!inBounds(x, y)) {
            return;
        }
        faction[y * SIZE + x] = clamp(f, 0, 3);
    }

    public int getStructure(int x, int y) {
        if (!inBounds(x, y)) {
            return STRUCTURE_NONE;
        }
        return structure[y * SIZE + x];
    }

    public void setStructure(int x, int y, int s) {
        if (!inBounds(x, y)) {
            return;
        }
        structure[y * SIZE + x] = clamp(s, STRUCTURE_NONE, STRUCTURE_PORTAL);
    }

    public void clearStructures() {
        Arrays.fill(structure, STRUCTURE_NONE);
    }

    public int countStructures() {
        int count = 0;
        for (int i = 0; i < structure.length; i++) {
            if (structure[i] != STRUCTURE_NONE) {
                count++;
            }
        }
        return count;
    }

    public int getBiomeId() {
        return biomeId;
    }

    public void setBiomeId(int biomeId) {
        this.biomeId = clamp(biomeId, BIOME_NONE, BIOME_VOID_END);
    }

    public int getStarShards() {
        return starShards;
    }

    public void setStarShards(int starShards) {
        this.starShards = clamp(starShards, 0, MAX_STAR_SHARDS);
    }

    public void addStarShards(int delta) {
        long sum = (long) this.starShards + (long) delta;
        if (sum < 0L) {
            this.starShards = 0;
        } else if (sum > MAX_STAR_SHARDS) {
            this.starShards = MAX_STAR_SHARDS;
        } else {
            this.starShards = (int) sum;
        }
    }

    public int getClearedNodes() {
        return clearedNodes;
    }

    public void setClearedNodes(int clearedNodes) {
        this.clearedNodes = clamp(clearedNodes, 0, MAX_CLEARED_NODES);
    }

    public int getTrialStars() {
        return trialStars;
    }

    public void setTrialStars(int trialStars) {
        this.trialStars = clamp(trialStars, 0, MAX_TRIAL_STARS);
    }

    public int getBlessingId() {
        return blessingId;
    }

    public void setBlessingId(int blessingId) {
        this.blessingId = clamp(blessingId, 0, MAX_BLESSING_ID);
    }

    public AstralWorldState copy() {
        AstralWorldState c = new AstralWorldState();
        c.mode = this.mode;
        c.presetIndex = this.presetIndex;
        c.stage = this.stage;
        System.arraycopy(this.terrain, 0, c.terrain, 0, terrain.length);
        System.arraycopy(this.height, 0, c.height, 0, height.length);
        System.arraycopy(this.faction, 0, c.faction, 0, faction.length);
        System.arraycopy(this.structure, 0, c.structure, 0, structure.length);
        c.biomeId = this.biomeId;
        c.starShards = this.starShards;
        c.clearedNodes = this.clearedNodes;
        c.trialStars = this.trialStars;
        c.blessingId = this.blessingId;
        return c;
    }

    public void applyPreset(int index) {
        this.presetIndex = Math.floorMod(index, PRESET_NAMES.length);
        this.biomeId = BIOME_NONE;
        clearStructures();
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                setFaction(x, y, FACTION_NONE);
                int cornerDist = Math.min(x, SIZE - 1 - x) + Math.min(y, SIZE - 1 - y);
                if (cornerDist == 0 && (presetIndex == 0 || presetIndex == 3 || presetIndex == 4)) {
                    setTerrain(x, y, VOID);
                    setHeight(x, y, 0);
                    continue;
                }
                if (presetIndex == 0) { // Twin Peaks: Frost vs Ember + central World Tree
                    if (x == 3 && y == 3) {
                        setTerrain(x, y, TREE_NODE);
                        setHeight(x, y, 2);
                    } else if (x <= 2 && y <= 2) {
                        setTerrain(x, y, (x + y <= 2) ? SNOW : ICE);
                        setHeight(x, y, (x == 1 && y == 1) ? 4 : 3);
                    } else if (x >= 5 && y >= 5) {
                        setTerrain(x, y, (x == 6 && y == 6) ? FIRE : STONE);
                        setHeight(x, y, (x == 6 && y == 6) ? 4 : 3);
                    } else if (x + y == 6 || x + y == 7) {
                        setTerrain(x, y, WATER);
                        setHeight(x, y, 1);
                    } else if ((x + y) % 3 == 0) {
                        setTerrain(x, y, FOREST);
                        setHeight(x, y, 2);
                    } else {
                        setTerrain(x, y, GRASS);
                        setHeight(x, y, 2);
                    }
                } else if (presetIndex == 1) { // Verdant Isle
                    double d = Math.hypot(x - 3.5, y - 3.5);
                    if (x == 3 && y == 3) {
                        setTerrain(x, y, TREE_NODE);
                        setHeight(x, y, 3);
                    } else if (d > 3.6) {
                        setTerrain(x, y, WATER);
                        setHeight(x, y, 1);
                    } else if (d > 2.3) {
                        setTerrain(x, y, (x + y) % 2 == 0 ? FOREST : GRASS);
                        setHeight(x, y, 2);
                    } else {
                        setTerrain(x, y, RUIN);
                        setHeight(x, y, 3);
                    }
                } else if (presetIndex == 2) { // Caldera
                    double d = Math.hypot(x - 3.5, y - 3.5);
                    if (d < 1.3) {
                        setTerrain(x, y, FIRE);
                        setHeight(x, y, 1);
                    } else if (d < 2.3) {
                        setTerrain(x, y, ASH);
                        setHeight(x, y, 3);
                    } else if (d < 3.2) {
                        setTerrain(x, y, STONE);
                        setHeight(x, y, 4);
                    } else {
                        setTerrain(x, y, (x == 0 || y == 0) ? WATER : SAND);
                        setHeight(x, y, 1);
                    }
                } else if (presetIndex == 3) { // Frost Spire
                    double d = Math.hypot(x - 3.5, y - 3.5);
                    if (x == 4 && y == 3) {
                        setTerrain(x, y, TREE_NODE);
                        setHeight(x, y, 4);
                    } else if (d < 1.6) {
                        setTerrain(x, y, SNOW);
                        setHeight(x, y, 4);
                    } else if (d < 2.7) {
                        setTerrain(x, y, ICE);
                        setHeight(x, y, 2);
                    } else {
                        setTerrain(x, y, WATER);
                        setHeight(x, y, 1);
                    }
                } else if (presetIndex == 4) { // Starlit Archipelago
                    if (x == 3 && y == 3) {
                        setTerrain(x, y, TREE_NODE);
                        setHeight(x, y, 3);
                    } else if ((x == 3 || x == 4) && (y == 3 || y == 4)) {
                        setTerrain(x, y, RUIN);
                        setHeight(x, y, 2);
                    } else if (x == 3 || y == 3) {
                        setTerrain(x, y, WATER);
                        setHeight(x, y, 1);
                    } else if (x <= 2 && y <= 2) {
                        setTerrain(x, y, (x == 1 && y == 1) ? FOREST : GRASS);
                        setHeight(x, y, (x == 1 && y == 1) ? 3 : 2);
                    } else if (x >= 5 && y <= 2) {
                        setTerrain(x, y, (x == 6 && y == 1) ? RUIN : SAND);
                        setHeight(x, y, (x == 6 && y == 1) ? 3 : 2);
                    } else if (x <= 2 && y >= 5) {
                        setTerrain(x, y, (x == 1 && y == 6) ? SNOW : ICE);
                        setHeight(x, y, (x == 1 && y == 6) ? 3 : 2);
                    } else if (x >= 5 && y >= 5) {
                        setTerrain(x, y, (x == 6 && y == 6) ? ASH : STONE);
                        setHeight(x, y, (x == 6 && y == 6) ? 3 : 2);
                    } else {
                        setTerrain(x, y, WATER);
                        setHeight(x, y, 1);
                    }
                } else { // Astral Citadel (preset 5)
                    int edgeDist = Math.min(Math.min(x, SIZE - 1 - x), Math.min(y, SIZE - 1 - y));
                    if (x == 3 && y == 3) {
                        setTerrain(x, y, TREE_NODE);
                        setHeight(x, y, 4);
                    } else if (x == 4 && y == 4) {
                        setTerrain(x, y, RUIN);
                        setHeight(x, y, 3);
                    } else if (edgeDist == 0) {
                        boolean bastion = (x <= 1 || x >= 6) && (y <= 1 || y >= 6);
                        setTerrain(x, y, bastion ? STONE : RUIN);
                        setHeight(x, y, bastion ? 4 : 3);
                    } else if (edgeDist == 1) {
                        boolean causeway = (x == 3 || y == 3);
                        setTerrain(x, y, causeway ? STONE : ((x + y) % 2 == 0 ? WATER : ICE));
                        setHeight(x, y, causeway ? 2 : 1);
                    } else {
                        setTerrain(x, y, (x + y) % 2 == 0 ? RUIN : GRASS);
                        setHeight(x, y, 3);
                    }
                }
            }
        }
        if (presetIndex == 0) {
            setFaction(1, 2, FACTION_FROST);
            setFaction(6, 5, FACTION_SUN);
            setFaction(2, 6, FACTION_VOID);
            setStructure(4, 3, STRUCTURE_BRIDGE);
            setStructure(5, 4, STRUCTURE_CAMPFIRE);
            setStructure(2, 3, STRUCTURE_SHRINE);
        } else if (presetIndex == 1) {
            setFaction(1, 3, FACTION_FROST);
            setFaction(6, 3, FACTION_SUN);
            setFaction(3, 6, FACTION_VOID);
            setStructure(2, 4, STRUCTURE_CAMPFIRE);
            setStructure(4, 2, STRUCTURE_SHRINE);
            setStructure(6, 4, STRUCTURE_BRIDGE);
        } else if (presetIndex == 2) {
            setFaction(1, 1, FACTION_SUN);
            setFaction(6, 6, FACTION_VOID);
            setStructure(5, 2, STRUCTURE_DEN);
            setStructure(2, 5, STRUCTURE_SPIKES);
            setStructure(1, 6, STRUCTURE_TOWER);
        } else if (presetIndex == 3) {
            setFaction(2, 2, FACTION_FROST);
            setFaction(5, 5, FACTION_SUN);
            setStructure(3, 4, STRUCTURE_SHRINE);
            setStructure(2, 3, STRUCTURE_TOWER);
            setStructure(5, 2, STRUCTURE_BRIDGE);
        } else if (presetIndex == 4) {
            setFaction(1, 2, FACTION_FROST);
            setFaction(5, 1, FACTION_SUN);
            setFaction(5, 6, FACTION_VOID);
            setStructure(3, 2, STRUCTURE_BRIDGE);
            setStructure(4, 3, STRUCTURE_BRIDGE);
            setStructure(6, 1, STRUCTURE_TOWER);
            setStructure(1, 5, STRUCTURE_CAMPFIRE);
            setStructure(6, 6, STRUCTURE_PORTAL);
        } else {
            setFaction(2, 2, FACTION_SUN);
            setFaction(5, 5, FACTION_FROST);
            setFaction(2, 5, FACTION_VOID);
            setStructure(0, 0, STRUCTURE_TOWER);
            setStructure(7, 7, STRUCTURE_TOWER);
            setStructure(3, 1, STRUCTURE_BRIDGE);
            setStructure(1, 3, STRUCTURE_BRIDGE);
            setStructure(4, 4, STRUCTURE_SHRINE);
            setStructure(6, 2, STRUCTURE_SPIKES);
            setStructure(2, 6, STRUCTURE_SPIKES);
            setStructure(7, 0, STRUCTURE_PORTAL);
        }
    }

    /**
     * Generates a distinct 8x8 floating island diorama matching a projected Minecraft biome.
     * Sets biomeId and thematic terrain, factions, and miniature structures without clearing progression.
     */
    public void applyMcBiome(int biomeId) {
        int clamped = clamp(biomeId, BIOME_NONE, BIOME_VOID_END);
        if (clamped == BIOME_NONE) {
            applyPreset(0);
            return;
        }
        this.biomeId = clamped;
        clearStructures();
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                setFaction(x, y, FACTION_NONE);
            }
        }

        if (clamped == BIOME_SNOWY) {
            for (int y = 0; y < SIZE; y++) {
                for (int x = 0; x < SIZE; x++) {
                    int cornerDist = Math.min(x, SIZE - 1 - x) + Math.min(y, SIZE - 1 - y);
                    if (cornerDist == 0) {
                        setTerrain(x, y, VOID);
                        setHeight(x, y, 0);
                    } else if (x == 3 && y == 3) {
                        setTerrain(x, y, TREE_NODE);
                        setHeight(x, y, 3);
                    } else if ((x == 4 && y == 4) || (x == 5 && y == 4) || (x == 4 && y == 5)) {
                        setTerrain(x, y, (x == 4 && y == 4) ? WATER : ICE);
                        setHeight(x, y, 1);
                    } else if (y >= 6 && x >= 2 && x <= 5) {
                        setTerrain(x, y, FOREST);
                        setHeight(x, y, 2);
                    } else if ((x <= 2 && y <= 2) || (x >= 5 && y <= 2)) {
                        setTerrain(x, y, SNOW);
                        setHeight(x, y, (x == 1 && y == 1) || (x == 6 && y == 1) ? 4 : 3);
                    } else {
                        setTerrain(x, y, (x + y) % 3 == 0 ? ICE : SNOW);
                        setHeight(x, y, 2);
                    }
                }
            }
            setFaction(2, 3, FACTION_FROST);
            setFaction(5, 3, FACTION_FROST);
            setStructure(2, 4, STRUCTURE_CAMPFIRE);
            setStructure(5, 2, STRUCTURE_TOWER);
            setStructure(1, 5, STRUCTURE_SHRINE);
        } else if (clamped == BIOME_VOLCANIC) {
            for (int y = 0; y < SIZE; y++) {
                for (int x = 0; x < SIZE; x++) {
                    double d = Math.hypot(x - 3.5, y - 3.5);
                    if ((x == 3 && y == 3) || (x == 4 && y == 3) || (x == 3 && y == 4) || (x == 4 && y == 4)) {
                        setTerrain(x, y, FIRE);
                        setHeight(x, y, 1);
                    } else if ((x == 2 && y == 5) || (x == 5 && y == 2)) {
                        setTerrain(x, y, STEAM);
                        setHeight(x, y, 2);
                    } else if (d < 2.4) {
                        setTerrain(x, y, ASH);
                        setHeight(x, y, 2);
                    } else if (d < 3.4) {
                        setTerrain(x, y, (x + y) % 3 == 0 ? RUIN : STONE);
                        setHeight(x, y, 3);
                    } else {
                        setTerrain(x, y, STONE);
                        setHeight(x, y, 4);
                    }
                }
            }
            setTerrain(1, 2, TREE_NODE);
            setHeight(1, 2, 3);
            setFaction(2, 1, FACTION_SUN);
            setFaction(6, 5, FACTION_VOID);
            setStructure(6, 2, STRUCTURE_PORTAL);
            setStructure(5, 5, STRUCTURE_DEN);
            setStructure(3, 4, STRUCTURE_BRIDGE);
            setStructure(2, 6, STRUCTURE_SPIKES);
        } else if (clamped == BIOME_OCEAN) {
            for (int y = 0; y < SIZE; y++) {
                for (int x = 0; x < SIZE; x++) {
                    double d = Math.hypot(x - 3.5, y - 3.5);
                    if (x == 3 && y == 3) {
                        setTerrain(x, y, TREE_NODE);
                        setHeight(x, y, 3);
                    } else if (x == 5 && y == 5) {
                        setTerrain(x, y, RUIN);
                        setHeight(x, y, 2);
                    } else if (d < 1.6) {
                        setTerrain(x, y, (x + y) % 2 == 0 ? FOREST : GRASS);
                        setHeight(x, y, 2);
                    } else if (d < 2.5 && (x <= 4 || y <= 4)) {
                        setTerrain(x, y, SAND);
                        setHeight(x, y, 2);
                    } else {
                        setTerrain(x, y, WATER);
                        setHeight(x, y, 1);
                    }
                }
            }
            setFaction(2, 3, FACTION_FROST);
            setFaction(4, 2, FACTION_SUN);
            setStructure(4, 3, STRUCTURE_BRIDGE);
            setStructure(3, 4, STRUCTURE_BRIDGE);
            setStructure(5, 5, STRUCTURE_SHRINE);
            setStructure(2, 2, STRUCTURE_TOWER);
        } else if (clamped == BIOME_FOREST) {
            for (int y = 0; y < SIZE; y++) {
                for (int x = 0; x < SIZE; x++) {
                    int cornerDist = Math.min(x, SIZE - 1 - x) + Math.min(y, SIZE - 1 - y);
                    if (cornerDist == 0 && (x == 7 || y == 7)) {
                        setTerrain(x, y, VOID);
                        setHeight(x, y, 0);
                    } else if (x == 3 && y == 3) {
                        setTerrain(x, y, TREE_NODE);
                        setHeight(x, y, 3);
                    } else if (x + y == 7 || x + y == 8) {
                        setTerrain(x, y, WATER);
                        setHeight(x, y, 1);
                    } else if ((x == 1 && y == 2) || (x == 2 && y == 1)) {
                        setTerrain(x, y, RUIN);
                        setHeight(x, y, 2);
                    } else if ((x + y) % 2 == 0) {
                        setTerrain(x, y, FOREST);
                        setHeight(x, y, (x <= 2 || y <= 2) ? 3 : 2);
                    } else {
                        setTerrain(x, y, GRASS);
                        setHeight(x, y, 2);
                    }
                }
            }
            setFaction(2, 4, FACTION_SUN);
            setFaction(5, 5, FACTION_FROST);
            setStructure(2, 5, STRUCTURE_CAMPFIRE);
            setStructure(4, 4, STRUCTURE_BRIDGE);
            setStructure(6, 2, STRUCTURE_TOWER);
            setStructure(1, 2, STRUCTURE_SHRINE);
        } else if (clamped == BIOME_DESERT) {
            for (int y = 0; y < SIZE; y++) {
                for (int x = 0; x < SIZE; x++) {
                    if (x == 3 && y == 4) {
                        setTerrain(x, y, TREE_NODE);
                        setHeight(x, y, 2);
                    } else if ((x == 2 && y == 4) || (x == 3 && y == 5)) {
                        setTerrain(x, y, WATER);
                        setHeight(x, y, 1);
                    } else if ((x == 2 && y == 5) || (x == 4 && y == 4)) {
                        setTerrain(x, y, GRASS);
                        setHeight(x, y, 1);
                    } else if (x >= 4 && x <= 6 && y >= 1 && y <= 3) {
                        setTerrain(x, y, (x == 5 && y == 2) ? RUIN : STONE);
                        setHeight(x, y, (x == 5 && y == 2) ? 4 : 3);
                    } else {
                        setTerrain(x, y, SAND);
                        int dune = ((x + y * 2) % 3 == 0) ? 3 : 2;
                        setHeight(x, y, dune);
                    }
                }
            }
            setFaction(4, 2, FACTION_SUN);
            setFaction(2, 3, FACTION_SUN);
            setStructure(5, 2, STRUCTURE_SHRINE);
            setStructure(1, 4, STRUCTURE_CAMPFIRE);
            setStructure(6, 5, STRUCTURE_TOWER);
            setStructure(1, 6, STRUCTURE_SPIKES);
        } else if (clamped == BIOME_MOUNTAIN) {
            for (int y = 0; y < SIZE; y++) {
                for (int x = 0; x < SIZE; x++) {
                    int cornerDist = Math.min(x, SIZE - 1 - x) + Math.min(y, SIZE - 1 - y);
                    if (cornerDist == 0) {
                        setTerrain(x, y, VOID);
                        setHeight(x, y, 0);
                    } else if (x == 3 && y == 3) {
                        setTerrain(x, y, TREE_NODE);
                        setHeight(x, y, 3);
                    } else if (x == 4 && (y >= 2 && y <= 4)) {
                        setTerrain(x, y, y == 3 ? WATER : ICE);
                        setHeight(x, y, 1);
                    } else if ((x <= 2 && y <= 2) || (x >= 5 && y >= 5)) {
                        boolean summit = (x == 1 && y == 1) || (x == 2 && y == 1) || (x == 6 && y == 6) || (x == 5 && y == 6);
                        setTerrain(x, y, summit ? SNOW : STONE);
                        setHeight(x, y, summit ? 4 : 3);
                    } else if (x <= 2 || y >= 5) {
                        setTerrain(x, y, FOREST);
                        setHeight(x, y, 2);
                    } else {
                        setTerrain(x, y, STONE);
                        setHeight(x, y, 3);
                    }
                }
            }
            setFaction(1, 2, FACTION_FROST);
            setFaction(6, 4, FACTION_SUN);
            setStructure(2, 1, STRUCTURE_TOWER);
            setStructure(5, 5, STRUCTURE_TOWER);
            setStructure(4, 3, STRUCTURE_BRIDGE);
            setStructure(3, 5, STRUCTURE_CAMPFIRE);
        } else { // BIOME_VOID_END
            for (int y = 0; y < SIZE; y++) {
                for (int x = 0; x < SIZE; x++) {
                    double d = Math.hypot(x - 3.5, y - 3.5);
                    boolean outerIslet = (x >= 5 && x <= 6 && y >= 1 && y <= 2)
                            || (x >= 1 && x <= 2 && y >= 5 && y <= 6)
                            || (x >= 5 && x <= 6 && y >= 5 && y <= 6);
                    if (x == 3 && y == 3) {
                        setTerrain(x, y, TREE_NODE);
                        setHeight(x, y, 4);
                    } else if (d < 1.8) {
                        setTerrain(x, y, (x + y) % 2 == 0 ? RUIN : STONE);
                        setHeight(x, y, 3);
                    } else if (outerIslet) {
                        setTerrain(x, y, (x + y) % 2 == 0 ? RUIN : ASH);
                        setHeight(x, y, 2);
                    } else if ((x == 4 && y == 2) || (x == 2 && y == 4)) {
                        setTerrain(x, y, STEAM);
                        setHeight(x, y, 2);
                    } else {
                        setTerrain(x, y, VOID);
                        setHeight(x, y, 0);
                    }
                }
            }
            setFaction(2, 2, FACTION_VOID);
            setFaction(5, 5, FACTION_VOID);
            setStructure(5, 2, STRUCTURE_PORTAL);
            setStructure(2, 5, STRUCTURE_PORTAL);
            setStructure(4, 4, STRUCTURE_SHRINE);
            setStructure(6, 5, STRUCTURE_DEN);
        }
    }

    /**
     * Compact v2 ASCII serialization:
     * "SR1|<mode>|<preset>|<stage>|<64 hex terrain>|<64 digit height>|<64 digit faction>|<64 digit structure>|<biomeId>,<starShards>,<clearedNodes>,<trialStars>,<blessingId>".
     */
    public String encode() {
        StringBuilder sb = new StringBuilder(300);
        sb.append("SR1|").append(mode).append('|').append(presetIndex).append('|').append(stage).append('|');
        for (int i = 0; i < terrain.length; i++) {
            sb.append(Integer.toHexString(clamp(terrain[i], 0, 12)));
        }
        sb.append('|');
        for (int i = 0; i < height.length; i++) {
            sb.append((char) ('0' + clamp(height[i], 0, 4)));
        }
        sb.append('|');
        for (int i = 0; i < faction.length; i++) {
            sb.append((char) ('0' + clamp(faction[i], 0, 3)));
        }
        sb.append('|');
        for (int i = 0; i < structure.length; i++) {
            sb.append((char) ('0' + clamp(structure[i], STRUCTURE_NONE, STRUCTURE_PORTAL)));
        }
        sb.append('|');
        sb.append(clamp(biomeId, BIOME_NONE, BIOME_VOID_END)).append(',')
                .append(clamp(starShards, 0, MAX_STAR_SHARDS)).append(',')
                .append(clamp(clearedNodes, 0, MAX_CLEARED_NODES)).append(',')
                .append(clamp(trialStars, 0, MAX_TRIAL_STARS)).append(',')
                .append(clamp(blessingId, 0, MAX_BLESSING_ID));
        return sb.toString();
    }

    /**
     * Strictly validated decoder supporting both legacy 7-part and v2 9-part SR1 payloads.
     * Returns a safe default state when input is invalid or oversized.
     */
    public static AstralWorldState decode(String raw) {
        AstralWorldState state = new AstralWorldState();
        if (!isValidEncoded(raw)) {
            return state;
        }
        state.clearStructures();
        state.biomeId = BIOME_NONE;
        state.starShards = 0;
        state.clearedNodes = 0;
        state.trialStars = 0;
        state.blessingId = 0;

        String[] parts = raw.split("\\|", -1);
        state.setMode(parts[1].charAt(0) - '0');
        state.presetIndex = parts[2].charAt(0) - '0';
        state.setStage(parts[3].charAt(0) - '0');
        String tStr = parts[4];
        String hStr = parts[5];
        String fStr = parts[6];
        for (int i = 0; i < SIZE * SIZE; i++) {
            state.terrain[i] = asciiHexValue(tStr.charAt(i));
            state.height[i] = hStr.charAt(i) - '0';
            state.faction[i] = fStr.charAt(i) - '0';
        }
        if (parts.length == 9) {
            String sStr = parts[7];
            for (int i = 0; i < SIZE * SIZE; i++) {
                state.structure[i] = sStr.charAt(i) - '0';
            }
            String[] meta = parts[8].split(",", -1);
            state.biomeId = parseStrictInt(meta[0], BIOME_NONE, BIOME_VOID_END);
            state.starShards = parseStrictInt(meta[1], 0, MAX_STAR_SHARDS);
            state.clearedNodes = parseStrictInt(meta[2], 0, MAX_CLEARED_NODES);
            state.trialStars = parseStrictInt(meta[3], 0, MAX_TRIAL_STARS);
            state.blessingId = parseStrictInt(meta[4], 0, MAX_BLESSING_ID);
        }
        return state;
    }

    public static boolean isValidEncoded(String raw) {
        if (raw == null || raw.isEmpty() || raw.length() > SrConstants.MAX_STATE_LENGTH) {
            return false;
        }
        String[] parts = raw.split("\\|", -1);
        if ((parts.length != 7 && parts.length != 9) || !"SR1".equals(parts[0])) {
            return false;
        }
        if (parts[1].length() != 1 || parts[2].length() != 1 || parts[3].length() != 1) {
            return false;
        }
        int m = parts[1].charAt(0) - '0';
        int p = parts[2].charAt(0) - '0';
        int s = parts[3].charAt(0) - '0';
        if (m < 0 || m > 3 || p < 0 || p >= PRESET_NAMES.length || s < 0 || s > 9) {
            return false;
        }
        if (parts[4].length() != 64 || parts[5].length() != 64 || parts[6].length() != 64) {
            return false;
        }
        for (int i = 0; i < 64; i++) {
            int tv = asciiHexValue(parts[4].charAt(i));
            int hv = parts[5].charAt(i) - '0';
            int fv = parts[6].charAt(i) - '0';
            if (tv < 0 || tv > 12 || hv < 0 || hv > 4 || fv < 0 || fv > 3) {
                return false;
            }
        }
        if (parts.length == 9) {
            if (parts[7].length() != 64) {
                return false;
            }
            for (int i = 0; i < 64; i++) {
                int sv = parts[7].charAt(i) - '0';
                if (sv < STRUCTURE_NONE || sv > STRUCTURE_PORTAL) {
                    return false;
                }
            }
            String[] meta = parts[8].split(",", -1);
            if (meta.length != 5) {
                return false;
            }
            if (parseStrictInt(meta[0], BIOME_NONE, BIOME_VOID_END) < 0
                    || parseStrictInt(meta[1], 0, MAX_STAR_SHARDS) < 0
                    || parseStrictInt(meta[2], 0, MAX_CLEARED_NODES) < 0
                    || parseStrictInt(meta[3], 0, MAX_TRIAL_STARS) < 0
                    || parseStrictInt(meta[4], 0, MAX_BLESSING_ID) < 0) {
                return false;
            }
        }
        return true;
    }

    private static int parseStrictInt(String token, int min, int max) {
        if (token == null || token.isEmpty() || token.length() > 5) {
            return -1;
        }
        int val = 0;
        for (int i = 0; i < token.length(); i++) {
            char ch = token.charAt(i);
            if (ch < '0' || ch > '9') {
                return -1;
            }
            val = val * 10 + (ch - '0');
        }
        return (val < min || val > max) ? -1 : val;
    }

    private static int asciiHexValue(char ch) {
        if (ch >= '0' && ch <= '9') {
            return ch - '0';
        }
        if (ch >= 'a' && ch <= 'f') {
            return 10 + (ch - 'a');
        }
        return -1;
    }

    private static int clamp(int v, int min, int max) {
        return v < min ? min : (v > max ? max : v);
    }
}
