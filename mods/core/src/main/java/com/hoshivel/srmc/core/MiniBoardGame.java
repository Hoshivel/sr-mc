package com.hoshivel.srmc.core;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Random;
import java.util.Set;

/**
 * Pure Java 8 standalone 6x6 elemental chain roguelite & puzzle engine
 * ("碎界星盤 / Shattered Astrolabe").
 * Zero external runtime dependencies, deterministic PRNG via java.util.Random(seed).
 */
public final class MiniBoardGame {
    public static final int SIZE = 6;
    public static final int PUZZLE_COUNT = 6;
    public static final int BASE_ENDLESS_AP = 5;
    public static final int SWIFT_AP_BONUS = 1;
    public static final int WILDFIRE_RELIC_BONUS = 2;
    public static final int PERMAFROST_RELIC_BONUS = 3;

    public enum Tile {
        FLOOR("地磚"),
        GRASS("草叢"),
        WATER("水域"),
        ICE("寒冰"),
        WALL("石牆"),
        VINE("荊棘"),
        BURNING_VINE("燃棘"),
        FIRE("烈焰"),
        STEAM("蒸氣"),
        CHASM("深淵");

        private final String displayName;

        Tile(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    public enum Rune {
        FLAME("烈焰"),
        FROST("寒霜"),
        WALL("築牆"),
        VINE("荊棘"),
        RIFT("界躍");

        private final String displayName;

        Rune(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    public enum Direction {
        NORTH(0, -1, "N"),
        EAST(1, 0, "E"),
        SOUTH(0, 1, "S"),
        WEST(-1, 0, "W");

        public final int dx;
        public final int dy;
        public final String label;

        Direction(int dx, int dy, String label) {
            this.dx = dx;
            this.dy = dy;
            this.label = label;
        }

        public Direction next() {
            Direction[] vals = values();
            return vals[(ordinal() + 1) % vals.length];
        }
    }

    public enum Reaction {
        WILDFIRE_SPREAD("野火蔓延"),
        VINE_BURN_DETONATION("荊棘燃爆"),
        FROST_FREEZE_SHATTER("寒霜碎裂"),
        STEAM_CLOUD("蒸氣雲幕"),
        RIFT_CHASM_KILL("界躍墜淵"),
        RIFT_WALL_SLAM("界躍撞牆");

        private final String displayName;

        Reaction(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    public enum Mode {
        PUZZLE,
        ENDLESS
    }

    public enum Status {
        PLAYING,
        SOLVED,
        FAILED,
        DRAFT,
        GAME_OVER
    }

    public enum Relic {
        WILDFIRE_BOOST("野火增幅", "烈焰與燃爆傷害 +2（可疊加）"),
        PERMAFROST_SHATTER("永凍碎裂", "寒霜碎裂傷害 +3（可疊加）"),
        SWIFT_AP("疾風行動", "每波行動點 +1（可疊加）"),
        DOUBLE_KNOCKBACK("倍距震退", "界躍震退距離提升至 2 格（唯一）");

        private final String displayName;
        private final String description;

        Relic(String displayName, String description) {
            this.displayName = displayName;
            this.description = description;
        }

        public String getDisplayName() {
            return displayName;
        }

        public String getDescription() {
            return description;
        }
    }

    public static final class Enemy {
        private final int id;
        private int x;
        private int y;
        private int hp;
        private final int maxHp;
        private int chillStacks;
        private boolean stunned;
        private boolean poisoned;
        private boolean burning;

        public Enemy(int id, int x, int y, int maxHp) {
            this(id, x, y, maxHp, 0);
        }

        public Enemy(int id, int x, int y, int maxHp, int initialChill) {
            this.id = id;
            this.x = x;
            this.y = y;
            this.hp = maxHp;
            this.maxHp = maxHp;
            this.chillStacks = initialChill;
        }

        public int getId() {
            return id;
        }

        public int getX() {
            return x;
        }

        public int getY() {
            return y;
        }

        public int getHp() {
            return hp;
        }

        public int getMaxHp() {
            return maxHp;
        }

        public int getChillStacks() {
            return chillStacks;
        }

        public boolean isFrozen() {
            return chillStacks >= 2;
        }

        public boolean isStunned() {
            return stunned;
        }

        public boolean isPoisoned() {
            return poisoned;
        }

        public boolean isBurning() {
            return burning;
        }

        public boolean isAlive() {
            return hp > 0;
        }
    }

    public static final class CastResult {
        private final boolean accepted;
        private final String message;
        private final Set<Reaction> reactions;
        private final int damageDealt;
        private final int enemiesKilled;
        private final int comboGained;

        CastResult(
            boolean accepted,
            String message,
            Set<Reaction> reactions,
            int damageDealt,
            int enemiesKilled,
            int comboGained
        ) {
            this.accepted = accepted;
            this.message = message;
            this.reactions = Collections.unmodifiableSet(
                reactions.isEmpty() ? EnumSet.noneOf(Reaction.class) : EnumSet.copyOf(reactions)
            );
            this.damageDealt = damageDealt;
            this.enemiesKilled = enemiesKilled;
            this.comboGained = comboGained;
        }

        public boolean isAccepted() {
            return accepted;
        }

        public String getMessage() {
            return message;
        }

        public Set<Reaction> getReactions() {
            return reactions;
        }

        public int getDamageDealt() {
            return damageDealt;
        }

        public int getEnemiesKilled() {
            return enemiesKilled;
        }

        public int getComboGained() {
            return comboGained;
        }
    }

    public static final class PuzzleSpec {
        public final int index;
        public final String title;
        public final String hint;
        public final int parMoves;

        PuzzleSpec(int index, String title, String hint, int parMoves) {
            this.index = index;
            this.title = title;
            this.hint = hint;
            this.parMoves = parMoves;
        }
    }

    private static final PuzzleSpec[] PUZZLE_SPECS = new PuzzleSpec[]{
        new PuzzleSpec(0, "1. 野火蔓延", "烈焰點燃草叢連鎖灼燒", 1),
        new PuzzleSpec(1, "2. 荊棘燃爆", "先布荊棘，再以烈焰引爆", 2),
        new PuzzleSpec(2, "3. 寒霜碎裂", "水域寒霜疊加觸發碎裂", 1),
        new PuzzleSpec(3, "4. 蒸氣迷霧", "火遇水、霜滅火生蒸氣灼傷", 2),
        new PuzzleSpec(4, "5. 界躍墜淵", "向東震退敵人墜入深淵", 1),
        new PuzzleSpec(5, "6. 築牆撞擊", "東側築牆後震退撞牆暈眩", 2),
    };

    private static final int[][] ORTHO = new int[][]{{0, -1}, {1, 0}, {0, 1}, {-1, 0}};

    private final Tile[][] grid = new Tile[SIZE][SIZE];
    private final List<Enemy> enemies = new ArrayList<Enemy>();
    private final List<Relic> pendingRelics = new ArrayList<Relic>();
    private final List<Relic> ownedRelics = new ArrayList<Relic>();

    private Random rng;
    private long seed;
    private Mode mode = Mode.PUZZLE;
    private Status status = Status.PLAYING;
    private int currentPuzzleIndex = 0;
    private int wave = 1;
    private int ap = 1;
    private int movesUsed = 0;
    private int score = 0;
    private int combo = 0;
    private int nextEnemyId = 1;
    private String lastEvent = "歡迎來到碎界星盤！選擇符印並點擊棋盤開始。";
    private final Set<Reaction> lastReactions = EnumSet.noneOf(Reaction.class);

    public MiniBoardGame() {
        this(20261229L);
    }

    public MiniBoardGame(long seed) {
        this.seed = seed;
        this.rng = new Random(seed);
        loadPuzzle(0);
    }

    public static PuzzleSpec getPuzzleSpec(int index) {
        if (index < 0 || index >= PUZZLE_SPECS.length) {
            throw new IllegalArgumentException("Invalid puzzle index: " + index);
        }
        return PUZZLE_SPECS[index];
    }

    public static int getPuzzleCount() {
        return PUZZLE_COUNT;
    }

    public static boolean inBounds(int x, int y) {
        return x >= 0 && x < SIZE && y >= 0 && y < SIZE;
    }

    public void loadPuzzle(int index) {
        if (index < 0 || index >= PUZZLE_COUNT) {
            throw new IllegalArgumentException("Puzzle index out of range: " + index);
        }
        this.mode = Mode.PUZZLE;
        this.status = Status.PLAYING;
        this.currentPuzzleIndex = index;
        this.wave = 1;
        this.movesUsed = 0;
        this.score = 0;
        this.combo = 0;
        this.nextEnemyId = 1;
        this.pendingRelics.clear();
        this.ownedRelics.clear();
        this.lastReactions.clear();
        this.enemies.clear();
        clearGrid(Tile.FLOOR);

        PuzzleSpec spec = PUZZLE_SPECS[index];
        this.ap = spec.parMoves;

        switch (index) {
            case 0:
                // Wildfire Spread (par 1): FLAME(2,2) kills (2,2) HP 4 and spreads to (3,2) HP 2.
                grid[2][1] = Tile.GRASS;
                grid[2][2] = Tile.GRASS;
                grid[2][3] = Tile.GRASS;
                grid[2][4] = Tile.GRASS;
                addEnemy(2, 2, 4, 0);
                addEnemy(3, 2, 2, 0);
                break;
            case 1:
                // Vine Burn Detonation (par 2): VINE(2,2) then FLAME(2,2).
                addEnemy(2, 2, 6, 0);
                addEnemy(3, 2, 5, 0);
                break;
            case 2:
                // Frost Freeze & Shatter (par 1): FROST(2,2) on chilled enemy standing on water.
                grid[2][2] = Tile.WATER;
                grid[2][3] = Tile.WATER;
                addEnemy(2, 2, 7, 1);
                break;
            case 3:
                // Steam Cloud (par 2): FLAME(2,2) on water, then FROST(2,3) on fire.
                grid[2][2] = Tile.WATER;
                grid[3][2] = Tile.FIRE;
                addEnemy(2, 2, 5, 0);
                addEnemy(2, 3, 3, 0);
                break;
            case 4:
                // Rift Chasm Kill (par 1): RIFT(2,2, EAST) pushes tanky enemy into chasm.
                grid[2][3] = Tile.CHASM;
                addEnemy(2, 2, 12, 0);
                break;
            case 5:
                // Wall + Rift Wall Slam (par 2): WALL(3,2) then RIFT(2,2, EAST).
                addEnemy(2, 2, 7, 0);
                break;
            default:
                break;
        }
        this.lastEvent = spec.title + " — " + spec.hint + "（步數上限 " + spec.parMoves + "）";
    }

    public void nextPuzzle() {
        int next = (currentPuzzleIndex + 1) % PUZZLE_COUNT;
        loadPuzzle(next);
    }

    public void reset() {
        if (mode == Mode.PUZZLE) {
            loadPuzzle(currentPuzzleIndex);
        } else {
            startEndless(seed);
        }
    }

    public void startEndless(long newSeed) {
        this.seed = newSeed;
        this.rng = new Random(newSeed);
        this.mode = Mode.ENDLESS;
        this.status = Status.PLAYING;
        this.wave = 1;
        this.movesUsed = 0;
        this.score = 0;
        this.combo = 0;
        this.nextEnemyId = 1;
        this.pendingRelics.clear();
        this.ownedRelics.clear();
        this.lastReactions.clear();
        spawnEndlessWave(1);
    }

    private void spawnEndlessWave(int waveNum) {
        this.wave = waveNum;
        this.enemies.clear();
        this.pendingRelics.clear();
        clearGrid(Tile.FLOOR);

        // Deterministic terrain features covering all elemental reactions.
        int grassCount = 4 + rng.nextInt(3);
        int waterCount = 3 + rng.nextInt(2);
        int vineCount = 2;
        int chasmCount = 2;
        int wallCount = 2;

        scatterTile(Tile.CHASM, chasmCount);
        scatterTile(Tile.WALL, wallCount);
        scatterTile(Tile.WATER, waterCount);
        scatterTile(Tile.GRASS, grassCount);
        scatterTile(Tile.VINE, vineCount);

        int enemyCount = Math.min(5, 2 + waveNum);
        int baseHp = Math.min(12, 5 + waveNum);
        int placed = 0;
        int guard = 0;
        while (placed < enemyCount && guard < 200) {
            guard += 1;
            int ex = rng.nextInt(SIZE);
            int ey = rng.nextInt(SIZE);
            Tile t = grid[ey][ex];
            if (t == Tile.WALL || t == Tile.CHASM || getEnemyAt(ex, ey) != null) {
                continue;
            }
            addEnemy(ex, ey, baseHp + rng.nextInt(2), 0);
            placed += 1;
        }
        this.ap = getMaxEndlessAp();
        this.status = Status.PLAYING;
        this.lastEvent = "無盡第 " + waveNum + " 波開始！行動點 " + ap;
    }

    private void scatterTile(Tile tile, int count) {
        int placed = 0;
        int guard = 0;
        while (placed < count && guard < 100) {
            guard += 1;
            int tx = rng.nextInt(SIZE);
            int ty = rng.nextInt(SIZE);
            if (grid[ty][tx] == Tile.FLOOR) {
                grid[ty][tx] = tile;
                placed += 1;
            }
        }
    }

    private void clearGrid(Tile fill) {
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                grid[y][x] = fill;
            }
        }
    }

    private void addEnemy(int x, int y, int hp, int initialChill) {
        enemies.add(new Enemy(nextEnemyId++, x, y, hp, initialChill));
    }

    public int getMaxEndlessAp() {
        int swiftCount = countRelic(Relic.SWIFT_AP);
        return BASE_ENDLESS_AP + swiftCount * SWIFT_AP_BONUS;
    }

    public int countRelic(Relic relic) {
        int count = 0;
        for (Relic r : ownedRelics) {
            if (r == relic) count += 1;
        }
        return count;
    }

    public boolean hasRelic(Relic relic) {
        return countRelic(relic) > 0;
    }

    public int getKnockbackDistance() {
        return hasRelic(Relic.DOUBLE_KNOCKBACK) ? 2 : 1;
    }

    public boolean chooseRelic(int optionIndex) {
        if (status != Status.DRAFT || optionIndex < 0 || optionIndex >= pendingRelics.size()) {
            return false;
        }
        Relic chosen = pendingRelics.get(optionIndex);
        ownedRelics.add(chosen);
        pendingRelics.clear();
        int nextWave = wave + 1;
        spawnEndlessWave(nextWave);
        lastEvent = "獲得遺物「" + chosen.getDisplayName() + "」！進入第 " + nextWave + " 波";
        return true;
    }

    /**
     * Grants a relic directly (useful for testing or scenario setup).
     */
    void grantRelicForTest(Relic relic) {
        ownedRelics.add(relic);
        if (mode == Mode.ENDLESS) {
            ap = getMaxEndlessAp();
        }
    }

    void setupTestBoard(Tile fill, int newAp) {
        clearGrid(fill);
        enemies.clear();
        pendingRelics.clear();
        ownedRelics.clear();
        lastReactions.clear();
        this.mode = Mode.PUZZLE;
        this.status = Status.PLAYING;
        this.ap = newAp;
        this.movesUsed = 0;
        this.score = 0;
        this.combo = 0;
        this.nextEnemyId = 1;
    }

    void setTileForTest(int x, int y, Tile tile) {
        grid[y][x] = tile;
    }

    Enemy addEnemyForTest(int x, int y, int hp, int initialChill) {
        Enemy e = new Enemy(nextEnemyId++, x, y, hp, initialChill);
        enemies.add(e);
        return e;
    }

    public CastResult castRune(Rune rune, int x, int y) {
        return castRune(rune, x, y, Direction.EAST);
    }

    public CastResult castRune(Rune rune, int x, int y, Direction dir) {
        Set<Reaction> reactions = EnumSet.noneOf(Reaction.class);
        if (rune == null) {
            return reject("未選擇符印。");
        }
        if (status != Status.PLAYING) {
            return reject("目前狀態無法施放符印。");
        }
        if (ap <= 0) {
            return reject("行動點已耗盡。");
        }
        if (!inBounds(x, y)) {
            return reject("目標超出 6x6 星盤範圍。");
        }
        Direction pushDir = dir != null ? dir : Direction.EAST;

        int[] stats = new int[2]; // [0] = damageDealt, [1] = enemiesKilled
        String message;

        switch (rune) {
            case FLAME:
                message = applyFlame(x, y, reactions, stats);
                break;
            case FROST:
                message = applyFrost(x, y, reactions, stats);
                break;
            case WALL:
                if (grid[y][x] != Tile.FLOOR && grid[y][x] != Tile.GRASS) {
                    return reject("築牆只能施放在空地或草叢。");
                }
                if (getEnemyAt(x, y) != null) {
                    return reject("目標格有敵人，無法築牆。");
                }
                grid[y][x] = Tile.WALL;
                message = "升起暫時石牆。";
                break;
            case VINE:
                if (grid[y][x] == Tile.WALL || grid[y][x] == Tile.CHASM || grid[y][x] == Tile.WATER) {
                    return reject("荊棘無法生長於石牆、深淵或水域。");
                }
                message = applyVine(x, y, stats);
                break;
            case RIFT:
                if (!canRiftAffectAny(x, y)) {
                    return reject("目標及相鄰格無敵人可震退。");
                }
                message = applyRift(x, y, pushDir, reactions, stats);
                break;
            default:
                return reject("未知符印。");
        }

        ap -= 1;
        movesUsed += 1;

        int comboGain = reactions.size();
        combo += comboGain;
        score += stats[0] * 10 + stats[1] * 50 + comboGain * 30;
        if (mode == Mode.ENDLESS && (stats[1] >= 2 || comboGain >= 2) && countAliveEnemies() > 0) {
            ap += 1;
            message = message + "（連攜回點 +1 AP）";
        }

        lastReactions.clear();
        lastReactions.addAll(reactions);
        if (!reactions.isEmpty()) {
            StringBuilder sb = new StringBuilder(message);
            sb.append(" [");
            boolean first = true;
            for (Reaction r : reactions) {
                if (!first) sb.append(" + ");
                sb.append(r.getDisplayName());
                first = false;
            }
            sb.append("]");
            lastEvent = sb.toString();
        } else {
            lastEvent = message;
        }

        evaluateEndState();
        return new CastResult(true, lastEvent, reactions, stats[0], stats[1], comboGain);
    }

    private CastResult reject(String msg) {
        return new CastResult(false, msg, EnumSet.noneOf(Reaction.class), 0, 0, 0);
    }

    private String applyFlame(int x, int y, Set<Reaction> reactions, int[] stats) {
        int wildfireBonus = countRelic(Relic.WILDFIRE_BOOST) * WILDFIRE_RELIC_BONUS;
        Tile target = grid[y][x];
        boolean detonated = false;

        if (target == Tile.WATER) {
            grid[y][x] = Tile.STEAM;
            reactions.add(Reaction.STEAM_CLOUD);
            dealSteamScald(x, y, stats);
            Enemy onTile = getEnemyAt(x, y);
            if (onTile != null) {
                damageEnemy(onTile, 4 + wildfireBonus, stats);
                onTile.burning = true;
                onTile.chillStacks = 0;
            }
            return "烈焰蒸發水域形成蒸氣雲幕！";
        }

        if (target == Tile.ICE) {
            grid[y][x] = Tile.WATER;
        } else if (target == Tile.VINE || target == Tile.BURNING_VINE) {
            grid[y][x] = Tile.BURNING_VINE;
            detonated = true;
            reactions.add(Reaction.VINE_BURN_DETONATION);
        } else if (target == Tile.GRASS) {
            grid[y][x] = Tile.FIRE;
            spreadWildfireFrom(x, y, reactions, stats, wildfireBonus);
        } else if (target == Tile.FLOOR || target == Tile.STEAM) {
            grid[y][x] = Tile.FIRE;
        }

        Enemy direct = getEnemyAt(x, y);
        if (direct != null) {
            int dmg = 4 + wildfireBonus + (detonated ? 6 + wildfireBonus : 0);
            damageEnemy(direct, dmg, stats);
            direct.burning = true;
            direct.chillStacks = 0;
        }

        if (detonated) {
            detonateVineNeighbors(x, y, reactions, stats, wildfireBonus);
            return "烈焰引爆荊棘！";
        }

        return target == Tile.GRASS ? "烈焰點燃草叢蔓延野火！" : "施放烈焰符印。";
    }

    private void detonateVineNeighbors(int x, int y, Set<Reaction> reactions, int[] stats, int wildfireBonus) {
        for (int[] d : ORTHO) {
            int nx = x + d[0];
            int ny = y + d[1];
            if (!inBounds(nx, ny)) continue;
            if (grid[ny][nx] == Tile.VINE) {
                grid[ny][nx] = Tile.BURNING_VINE;
            } else if (grid[ny][nx] == Tile.GRASS) {
                grid[ny][nx] = Tile.FIRE;
                reactions.add(Reaction.WILDFIRE_SPREAD);
            }
            Enemy adj = getEnemyAt(nx, ny);
            if (adj != null) {
                damageEnemy(adj, 5 + wildfireBonus, stats);
                adj.burning = true;
            }
        }
    }

    private void spreadWildfireFrom(int sx, int sy, Set<Reaction> reactions, int[] stats, int wildfireBonus) {
        Queue<int[]> q = new ArrayDeque<int[]>();
        Set<Integer> visited = new HashSet<Integer>();
        q.add(new int[]{sx, sy, 0});
        visited.add(sy * SIZE + sx);

        while (!q.isEmpty()) {
            int[] curr = q.poll();
            int cx = curr[0];
            int cy = curr[1];
            int dist = curr[2];
            if (dist >= 2) continue;
            for (int[] d : ORTHO) {
                int nx = cx + d[0];
                int ny = cy + d[1];
                if (!inBounds(nx, ny)) continue;
                int key = ny * SIZE + nx;
                if (visited.contains(key)) continue;
                Tile nt = grid[ny][nx];
                if (nt == Tile.GRASS || nt == Tile.VINE) {
                    visited.add(key);
                    reactions.add(Reaction.WILDFIRE_SPREAD);
                    if (nt == Tile.VINE) {
                        grid[ny][nx] = Tile.BURNING_VINE;
                        reactions.add(Reaction.VINE_BURN_DETONATION);
                        Enemy e = getEnemyAt(nx, ny);
                        if (e != null) {
                            damageEnemy(e, 6 + wildfireBonus, stats);
                            e.burning = true;
                            e.chillStacks = 0;
                        }
                        detonateVineNeighbors(nx, ny, reactions, stats, wildfireBonus);
                    } else {
                        grid[ny][nx] = Tile.FIRE;
                        Enemy e = getEnemyAt(nx, ny);
                        if (e != null) {
                            damageEnemy(e, 2 + wildfireBonus, stats);
                            e.burning = true;
                            e.chillStacks = 0;
                        }
                    }
                    q.add(new int[]{nx, ny, dist + 1});
                }
            }
        }
    }

    private String applyFrost(int x, int y, Set<Reaction> reactions, int[] stats) {
        int shatterBonus = countRelic(Relic.PERMAFROST_SHATTER) * PERMAFROST_RELIC_BONUS;
        boolean madeSteam = false;
        boolean shattered = false;

        int[][] targets = new int[][]{{0, 0}, {0, -1}, {1, 0}, {0, 1}, {-1, 0}};
        for (int[] off : targets) {
            int tx = x + off[0];
            int ty = y + off[1];
            if (!inBounds(tx, ty)) continue;
            Tile t = grid[ty][tx];
            if (t == Tile.WATER) {
                grid[ty][tx] = Tile.ICE;
            } else if (t == Tile.FIRE || t == Tile.BURNING_VINE) {
                grid[ty][tx] = Tile.STEAM;
                reactions.add(Reaction.STEAM_CLOUD);
                madeSteam = true;
                Enemy e = getEnemyAt(tx, ty);
                if (e != null) {
                    damageEnemy(e, 1, stats);
                }
            }
        }

        Enemy targetEnemy = getEnemyAt(x, y);
        if (targetEnemy != null) {
            Tile tile = grid[y][x];
            boolean wasFrozen = targetEnemy.isFrozen();
            int chillAdd = (tile == Tile.WATER || tile == Tile.ICE) ? 2 : 1;
            targetEnemy.chillStacks += chillAdd;
            targetEnemy.burning = false;
            int totalDmg = 2;
            if (wasFrozen || targetEnemy.chillStacks >= 2) {
                reactions.add(Reaction.FROST_FREEZE_SHATTER);
                shattered = true;
                totalDmg += 5 + shatterBonus;
                if (!hasRelic(Relic.PERMAFROST_SHATTER)) {
                    targetEnemy.chillStacks = 1;
                }
            }
            damageEnemy(targetEnemy, totalDmg, stats);
        }

        if (shattered) {
            return "寒霜凍結並觸發碎裂爆擊！";
        }
        if (madeSteam) {
            return "寒霜熄滅火焰化為蒸氣雲幕！";
        }
        return "施放寒霜符印。";
    }

    private String applyVine(int x, int y, int[] stats) {
        grid[y][x] = Tile.VINE;
        Enemy e = getEnemyAt(x, y);
        if (e != null) {
            e.poisoned = true;
            damageEnemy(e, 1, stats);
            return "荊棘纏繞並毒傷敵人。";
        }
        return "布設荊棘地塊。";
    }

    private boolean canRiftAffectAny(int x, int y) {
        if (getEnemyAt(x, y) != null) return true;
        for (int[] d : ORTHO) {
            int nx = x + d[0];
            int ny = y + d[1];
            if (inBounds(nx, ny) && getEnemyAt(nx, ny) != null) {
                return true;
            }
        }
        return false;
    }

    private String applyRift(int x, int y, Direction dir, Set<Reaction> reactions, int[] stats) {
        int steps = getKnockbackDistance();
        Enemy direct = getEnemyAt(x, y);
        if (direct != null) {
            pushEnemy(direct, dir.dx, dir.dy, steps, reactions, stats);
            return "界躍震退敵人（" + dir.label + " ×" + steps + "）。";
        }

        // Otherwise push all orthogonally adjacent enemies outward from (x, y).
        List<Enemy> targets = new ArrayList<Enemy>();
        List<int[]> dirs = new ArrayList<int[]>();
        for (int[] d : ORTHO) {
            int nx = x + d[0];
            int ny = y + d[1];
            if (!inBounds(nx, ny)) continue;
            Enemy adj = getEnemyAt(nx, ny);
            if (adj != null) {
                targets.add(adj);
                dirs.add(d);
            }
        }
        for (int i = 0; i < targets.size(); i++) {
            Enemy e = targets.get(i);
            if (e.isAlive()) {
                pushEnemy(e, dirs.get(i)[0], dirs.get(i)[1], steps, reactions, stats);
            }
        }
        return "界躍衝擊波震退周圍敵人！";
    }

    private void pushEnemy(Enemy enemy, int dx, int dy, int steps, Set<Reaction> reactions, int[] stats) {
        int wildfireBonus = countRelic(Relic.WILDFIRE_BOOST) * WILDFIRE_RELIC_BONUS;
        damageEnemy(enemy, 2, stats);
        if (!enemy.isAlive()) {
            return;
        }
        for (int s = 0; s < steps; s++) {
            int nx = enemy.x + dx;
            int ny = enemy.y + dy;
            if (!inBounds(nx, ny) || grid[ny][nx] == Tile.WALL) {
                reactions.add(Reaction.RIFT_WALL_SLAM);
                enemy.stunned = true;
                damageEnemy(enemy, 5, stats);
                return;
            }
            Tile nextTile = grid[ny][nx];
            if (nextTile == Tile.CHASM) {
                enemy.x = nx;
                enemy.y = ny;
                reactions.add(Reaction.RIFT_CHASM_KILL);
                damageEnemy(enemy, enemy.hp, stats);
                return;
            }
            Enemy blocker = getEnemyAt(nx, ny);
            if (blocker != null) {
                reactions.add(Reaction.RIFT_WALL_SLAM);
                enemy.stunned = true;
                damageEnemy(enemy, 2, stats);
                damageEnemy(blocker, 2, stats);
                return;
            }
            enemy.x = nx;
            enemy.y = ny;
            if (nextTile == Tile.BURNING_VINE) {
                reactions.add(Reaction.VINE_BURN_DETONATION);
                enemy.burning = true;
                damageEnemy(enemy, 6 + wildfireBonus, stats);
                if (!enemy.isAlive()) return;
            } else if (nextTile == Tile.VINE && enemy.isBurning()) {
                grid[ny][nx] = Tile.BURNING_VINE;
                reactions.add(Reaction.VINE_BURN_DETONATION);
                damageEnemy(enemy, 6 + wildfireBonus, stats);
                detonateVineNeighbors(nx, ny, reactions, stats, wildfireBonus);
                if (!enemy.isAlive()) return;
            } else if (nextTile == Tile.FIRE) {
                enemy.burning = true;
                damageEnemy(enemy, 4 + wildfireBonus, stats);
                if (!enemy.isAlive()) return;
            }
        }
    }

    private void dealSteamScald(int x, int y, int[] stats) {
        Enemy direct = getEnemyAt(x, y);
        if (direct != null) {
            damageEnemy(direct, 1, stats);
        }
        for (int[] d : ORTHO) {
            int nx = x + d[0];
            int ny = y + d[1];
            if (!inBounds(nx, ny)) continue;
            Enemy adj = getEnemyAt(nx, ny);
            if (adj != null) {
                damageEnemy(adj, 1, stats);
            }
        }
    }

    private void damageEnemy(Enemy enemy, int amount, int[] stats) {
        if (!enemy.isAlive() || amount <= 0) return;
        int actual = Math.min(enemy.hp, amount);
        enemy.hp -= actual;
        stats[0] += actual;
        if (enemy.hp <= 0) {
            stats[1] += 1;
        }
    }

    private void evaluateEndState() {
        int alive = countAliveEnemies();
        if (alive == 0) {
            if (mode == Mode.PUZZLE) {
                status = Status.SOLVED;
                lastEvent = "★ 謎題通關！" + PUZZLE_SPECS[currentPuzzleIndex].title + "（" + movesUsed + " 步）";
            } else {
                openRelicDraft();
            }
        } else if (ap <= 0) {
            if (mode == Mode.PUZZLE) {
                status = Status.FAILED;
                lastEvent = "步數用盡，請重試！";
            } else {
                status = Status.GAME_OVER;
                lastEvent = "行動點耗盡，止步於第 " + wave + " 波。";
            }
        }
    }

    private void openRelicDraft() {
        pendingRelics.clear();
        List<Relic> pool = new ArrayList<Relic>();
        for (Relic r : Relic.values()) {
            if (r == Relic.DOUBLE_KNOCKBACK && hasRelic(Relic.DOUBLE_KNOCKBACK)) {
                continue;
            }
            pool.add(r);
        }
        Collections.shuffle(pool, rng);
        for (int i = 0; i < 3 && i < pool.size(); i++) {
            pendingRelics.add(pool.get(i));
        }
        status = Status.DRAFT;
        lastEvent = "第 " + wave + " 波肅清！請從 3 件遺物中選擇 1 件。";
    }

    public int countAliveEnemies() {
        int count = 0;
        for (Enemy e : enemies) {
            if (e.isAlive()) count += 1;
        }
        return count;
    }

    public Tile getTile(int x, int y) {
        if (!inBounds(x, y)) {
            throw new IndexOutOfBoundsException("Out of board bounds: (" + x + "," + y + ")");
        }
        return grid[y][x];
    }

    public Enemy getEnemyAt(int x, int y) {
        for (Enemy e : enemies) {
            if (e.isAlive() && e.x == x && e.y == y) {
                return e;
            }
        }
        return null;
    }

    public List<Enemy> getEnemies() {
        return Collections.unmodifiableList(enemies);
    }

    public List<Relic> getPendingRelics() {
        return Collections.unmodifiableList(pendingRelics);
    }

    public List<Relic> getOwnedRelics() {
        return Collections.unmodifiableList(ownedRelics);
    }

    public Mode getMode() {
        return mode;
    }

    public Status getStatus() {
        return status;
    }

    public int getCurrentPuzzleIndex() {
        return currentPuzzleIndex;
    }

    public int getWave() {
        return wave;
    }

    public int getAp() {
        return ap;
    }

    public int getMovesUsed() {
        return movesUsed;
    }

    public int getScore() {
        return score;
    }

    public int getCombo() {
        return combo;
    }

    public long getSeed() {
        return seed;
    }

    public String getLastEvent() {
        return lastEvent;
    }

    public Set<Reaction> getLastReactions() {
        return Collections.unmodifiableSet(lastReactions);
    }
}
