package com.hoshivel.srmc.core;

/**
 * Shared terrain types and compact ASCII state codec ("SR1|...") for server-client sync.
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

    public static final String[] PRESET_NAMES = {"twin", "verdant", "caldera", "spire"};

    private int mode; // 0=title, 1=expedition, 2=sandbox, 3=codex
    private int presetIndex;
    private int stage;
    private final int[] terrain = new int[SIZE * SIZE];
    private final int[] height = new int[SIZE * SIZE];
    private final int[] faction = new int[SIZE * SIZE];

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

    public AstralWorldState copy() {
        AstralWorldState c = new AstralWorldState();
        c.mode = this.mode;
        c.presetIndex = this.presetIndex;
        c.stage = this.stage;
        System.arraycopy(this.terrain, 0, c.terrain, 0, terrain.length);
        System.arraycopy(this.height, 0, c.height, 0, height.length);
        System.arraycopy(this.faction, 0, c.faction, 0, faction.length);
        return c;
    }

    public void applyPreset(int index) {
        this.presetIndex = Math.floorMod(index, PRESET_NAMES.length);
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                setFaction(x, y, FACTION_NONE);
                int cornerDist = Math.min(x, SIZE - 1 - x) + Math.min(y, SIZE - 1 - y);
                if (cornerDist == 0 && (presetIndex == 0 || presetIndex == 3)) {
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
                } else { // Frost Spire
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
                }
            }
        }
        if (presetIndex == 0) {
            setFaction(1, 2, FACTION_FROST);
            setFaction(6, 5, FACTION_SUN);
            setFaction(2, 6, FACTION_VOID);
        } else if (presetIndex == 1) {
            setFaction(1, 3, FACTION_FROST);
            setFaction(6, 3, FACTION_SUN);
            setFaction(3, 6, FACTION_VOID);
        } else if (presetIndex == 2) {
            setFaction(1, 1, FACTION_SUN);
            setFaction(6, 6, FACTION_VOID);
        } else {
            setFaction(2, 2, FACTION_FROST);
            setFaction(5, 5, FACTION_SUN);
        }
    }

    /**
     * Compact ASCII serialization: "SR1|<mode>|<preset>|<stage>|<64 hex terrain>|<64 digit height>|<64 digit faction>".
     */
    public String encode() {
        StringBuilder sb = new StringBuilder(220);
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
        return sb.toString();
    }

    /**
     * Strictly validated decoder. Returns a safe default state when input is invalid or oversized.
     */
    public static AstralWorldState decode(String raw) {
        AstralWorldState state = new AstralWorldState();
        if (!isValidEncoded(raw)) {
            return state;
        }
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
        return state;
    }

    public static boolean isValidEncoded(String raw) {
        if (raw == null || raw.isEmpty() || raw.length() > SrConstants.MAX_STATE_LENGTH) {
            return false;
        }
        String[] parts = raw.split("\\|", -1);
        if (parts.length != 7 || !"SR1".equals(parts[0])) {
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
        return true;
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
