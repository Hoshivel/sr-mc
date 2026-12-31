package com.hoshivel.srmc.core;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;

/**
 * Mode 3 Sub-Tab 2: 8 Handcrafted Elemental Alchemy Puzzle Trials on the 8x8 floating island.
 *
 * Every trial uses 100% deterministic elemental rules and has a mathematically verified par solution:
 *   0. Melt Stream    (par 2): FIRE(3,3) -> FIRE(3,3)
 *   1. Frost Bridge   (par 2): FROST(3,3) -> FROST(5,3)
 *   2. Wildfire Chain (par 1): FIRE(4,2)
 *   3. Steam Veil     (par 2): WATER(2,3) -> WATER(5,4)
 *   4. Gale Abyss     (par 2): WIND(3,2) -> WIND(4,5)
 *   5. Thermal Shock  (par 3): FIRE(3,3) -> FIRE(3,3) -> FROST(3,3)
 *   6. Tree Sentinel  (par 2): WATER(1,3) -> WATER(4,3)
 *   7. Grand Alchemy  (par 4): FIRE(2,3) -> FIRE(4,3) -> FROST(4,3) -> VOID(4,3)
 */
public final class AlchemyTrialEngine {
    public static final int TRIAL_COUNT = 8;
    public static final int MAX_TOTAL_STARS = TRIAL_COUNT * 3;
    public static final int SHARDS_PER_STAR = 10;

    private static final int[][] CARDINALS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    public enum TrialTool {
        FIRE("tool.fire", 0, 2, 0xFFFF8C24),
        FROST("tool.frost", 1, 2, 0xFF73C9FF),
        WATER("tool.water", 2, 2, 0xFF43CBE0),
        WIND("tool.wind", 3, 2, 0xFFB5FFFF),
        VOID("tool.void", 5, 2, 0xFF9D5EFF),
        LIFE("tool.life", 6, 2, 0xFF64BD65);

        public final String nameKey;
        public final int iconX;
        public final int iconY;
        public final int accentArgb;

        TrialTool(String nameKey, int iconX, int iconY, int accentArgb) {
            this.nameKey = nameKey;
            this.iconX = iconX;
            this.iconY = iconY;
            this.accentArgb = accentArgb;
        }
    }

    public enum PieceKind {
        GOLEM,
        BEACON
    }

    public static final class TrialPiece {
        public final PieceKind kind;
        public final int spriteX;
        public final int spriteY;
        public int gx;
        public int gy;
        public boolean alive;
        public boolean activated;

        public TrialPiece(PieceKind kind, int spriteX, int spriteY, int gx, int gy) {
            this.kind = kind;
            this.spriteX = spriteX;
            this.spriteY = spriteY;
            this.gx = gx;
            this.gy = gy;
            this.alive = true;
            this.activated = false;
        }

        public TrialPiece copy() {
            TrialPiece p = new TrialPiece(kind, spriteX, spriteY, gx, gy);
            p.alive = this.alive;
            p.activated = this.activated;
            return p;
        }
    }

    public static final class TrialCallout {
        public final int gx;
        public final int gy;
        public final String text;
        public final int argb;
        public float life;

        public TrialCallout(int gx, int gy, String text, int argb, float life) {
            this.gx = gx;
            this.gy = gy;
            this.text = text;
            this.argb = argb;
            this.life = life;
        }
    }

    public static final class TrialDefinition {
        public final int index;
        public final String id;
        public final String titleKey;
        public final String descKey;
        public final TrialTool[] tools;
        public final int parMoves;
        public final int maxMoves;
        public final int goalTarget;

        public TrialDefinition(int index, String id, String titleKey, String descKey,
                               TrialTool[] tools, int parMoves, int maxMoves, int goalTarget) {
            this.index = index;
            this.id = id;
            this.titleKey = titleKey;
            this.descKey = descKey;
            this.tools = tools;
            this.parMoves = parMoves;
            this.maxMoves = maxMoves;
            this.goalTarget = goalTarget;
        }
    }

    private static final class TrialSnapshot {
        final AstralWorldState boardCopy;
        final List<TrialPiece> piecesCopy;
        final int movesUsed;
        final int meltsTriggered;
        final int steamsTriggered;
        final int wildfiresTriggered;
        final int wildfireChainCount;
        final int freezesTriggered;
        final int voidShattersTriggered;
        final int golemsKnockedOff;
        final int densCleared;
        final int thermalStage;
        final boolean beaconLit;
        final int goalProgress;
        final boolean solved;
        final boolean failed;
        final String lastReactionKey;

        TrialSnapshot(AlchemyTrialEngine e) {
            this.boardCopy = e.board.copy();
            this.piecesCopy = new ArrayList<TrialPiece>(e.pieces.size());
            for (int i = 0; i < e.pieces.size(); i++) {
                this.piecesCopy.add(e.pieces.get(i).copy());
            }
            this.movesUsed = e.movesUsed;
            this.meltsTriggered = e.meltsTriggered;
            this.steamsTriggered = e.steamsTriggered;
            this.wildfiresTriggered = e.wildfiresTriggered;
            this.wildfireChainCount = e.wildfireChainCount;
            this.freezesTriggered = e.freezesTriggered;
            this.voidShattersTriggered = e.voidShattersTriggered;
            this.golemsKnockedOff = e.golemsKnockedOff;
            this.densCleared = e.densCleared;
            this.thermalStage = e.thermalStage;
            this.beaconLit = e.beaconLit;
            this.goalProgress = e.goalProgress;
            this.solved = e.solved;
            this.failed = e.failed;
            this.lastReactionKey = e.lastReactionKey;
        }
    }

    public static final TrialDefinition[] TRIALS = {
            new TrialDefinition(0, "melt_stream", "trial.melt_stream", "trial.melt_stream.desc",
                    new TrialTool[]{TrialTool.FIRE, TrialTool.FROST}, 2, 4, 2),
            new TrialDefinition(1, "frost_bridge", "trial.frost_bridge", "trial.frost_bridge.desc",
                    new TrialTool[]{TrialTool.FROST, TrialTool.FIRE}, 2, 4, 4),
            new TrialDefinition(2, "wildfire_chain", "trial.wildfire_chain", "trial.wildfire_chain.desc",
                    new TrialTool[]{TrialTool.FIRE, TrialTool.LIFE}, 1, 3, 3),
            new TrialDefinition(3, "steam_veil", "trial.steam_veil", "trial.steam_veil.desc",
                    new TrialTool[]{TrialTool.WATER, TrialTool.FIRE}, 2, 4, 3),
            new TrialDefinition(4, "gale_abyss", "trial.gale_abyss", "trial.gale_abyss.desc",
                    new TrialTool[]{TrialTool.WIND, TrialTool.FROST}, 2, 4, 2),
            new TrialDefinition(5, "thermal_shock", "trial.thermal_shock", "trial.thermal_shock.desc",
                    new TrialTool[]{TrialTool.FIRE, TrialTool.FROST}, 3, 5, 3),
            new TrialDefinition(6, "tree_sentinel", "trial.tree_sentinel", "trial.tree_sentinel.desc",
                    new TrialTool[]{TrialTool.WATER, TrialTool.FROST, TrialTool.LIFE}, 2, 4, 2),
            new TrialDefinition(7, "grand_alchemy", "trial.grand_alchemy", "trial.grand_alchemy.desc",
                    new TrialTool[]{TrialTool.FIRE, TrialTool.FROST, TrialTool.WATER, TrialTool.WIND, TrialTool.VOID, TrialTool.LIFE}, 4, 6, 5)
    };

    private AstralWorldState linkedWorld;
    public final AstralWorldState board = new AstralWorldState();
    public final List<TrialPiece> pieces = new ArrayList<TrialPiece>();
    public final List<TrialCallout> callouts = new ArrayList<TrialCallout>();
    private final List<TrialSnapshot> undoStack = new ArrayList<TrialSnapshot>();

    private final int[] bestStars = new int[TRIAL_COUNT];

    public int currentTrialIndex = 0;
    public int selectedToolIndex = 0;
    public int movesUsed = 0;
    public int goalProgress = 0;
    public int goalTarget = 2;
    public boolean solved = false;
    public boolean failed = false;
    public int lastEarnedStars = 0;
    public String lastReactionKey = "";

    // Reaction telemetry for the active attempt
    public int meltsTriggered = 0;
    public int steamsTriggered = 0;
    public int wildfiresTriggered = 0;
    public int wildfireChainCount = 0;
    public int freezesTriggered = 0;
    public int voidShattersTriggered = 0;
    public int golemsKnockedOff = 0;
    public int densCleared = 0;
    public int thermalStage = 0;
    public boolean beaconLit = false;

    public AlchemyTrialEngine() {
        this(null);
    }

    public AlchemyTrialEngine(AstralWorldState linkedWorld) {
        this.linkedWorld = linkedWorld;
        selectTrial(0);
    }

    public void bindWorld(AstralWorldState world) {
        this.linkedWorld = world;
        if (this.linkedWorld != null) {
            int synced = Math.max(this.linkedWorld.getTrialStars(), getTotalStars());
            this.linkedWorld.setTrialStars(synced);
        }
    }

    public TrialDefinition getCurrentTrial() {
        return TRIALS[currentTrialIndex];
    }

    public TrialTool[] getTools() {
        return TRIALS[currentTrialIndex].tools;
    }

    public TrialTool getSelectedTool() {
        TrialTool[] tools = getTools();
        if (selectedToolIndex < 0 || selectedToolIndex >= tools.length) {
            selectedToolIndex = 0;
        }
        return tools[selectedToolIndex];
    }

    public void selectTool(int toolIdx) {
        TrialTool[] tools = getTools();
        if (toolIdx >= 0 && toolIdx < tools.length) {
            selectedToolIndex = toolIdx;
        }
    }

    public int getMovesLeft() {
        return Math.max(0, getCurrentTrial().maxMoves - movesUsed);
    }

    public String getGoalProgressText() {
        return goalProgress + "/" + goalTarget;
    }

    public int getBestStars(int trialIndex) {
        if (trialIndex < 0 || trialIndex >= TRIAL_COUNT) {
            return 0;
        }
        return bestStars[trialIndex];
    }

    public int getTotalStars() {
        int sum = 0;
        for (int i = 0; i < TRIAL_COUNT; i++) {
            sum += bestStars[i];
        }
        return sum;
    }

    public boolean canUndo() {
        return !undoStack.isEmpty();
    }

    public void selectTrial(int index) {
        if (index < 0 || index >= TRIAL_COUNT) {
            return;
        }
        currentTrialIndex = index;
        selectedToolIndex = 0;
        resetTrial();
    }

    public void nextTrial() {
        selectTrial((currentTrialIndex + 1) % TRIAL_COUNT);
    }

    public void prevTrial() {
        selectTrial((currentTrialIndex + TRIAL_COUNT - 1) % TRIAL_COUNT);
    }

    public void resetTrial() {
        undoStack.clear();
        pieces.clear();
        callouts.clear();
        movesUsed = 0;
        meltsTriggered = 0;
        steamsTriggered = 0;
        wildfiresTriggered = 0;
        wildfireChainCount = 0;
        freezesTriggered = 0;
        voidShattersTriggered = 0;
        golemsKnockedOff = 0;
        densCleared = 0;
        thermalStage = 0;
        beaconLit = false;
        solved = false;
        failed = false;
        lastEarnedStars = 0;
        lastReactionKey = "";

        TrialDefinition def = getCurrentTrial();
        goalTarget = def.goalTarget;
        goalProgress = 0;

        buildTrialBoard(currentTrialIndex);
        evaluateTrialState();
    }

    public void update(float dt) {
        if (dt <= 0f) {
            return;
        }
        for (int i = callouts.size() - 1; i >= 0; i--) {
            TrialCallout c = callouts.get(i);
            c.life -= dt;
            if (c.life <= 0f) {
                callouts.remove(i);
            }
        }
    }

    public boolean undoMove() {
        if (undoStack.isEmpty()) {
            return false;
        }
        TrialSnapshot snap = undoStack.remove(undoStack.size() - 1);
        copyBoardInto(snap.boardCopy, board);
        pieces.clear();
        for (int i = 0; i < snap.piecesCopy.size(); i++) {
            pieces.add(snap.piecesCopy.get(i).copy());
        }
        movesUsed = snap.movesUsed;
        meltsTriggered = snap.meltsTriggered;
        steamsTriggered = snap.steamsTriggered;
        wildfiresTriggered = snap.wildfiresTriggered;
        wildfireChainCount = snap.wildfireChainCount;
        freezesTriggered = snap.freezesTriggered;
        voidShattersTriggered = snap.voidShattersTriggered;
        golemsKnockedOff = snap.golemsKnockedOff;
        densCleared = snap.densCleared;
        thermalStage = snap.thermalStage;
        beaconLit = snap.beaconLit;
        goalProgress = snap.goalProgress;
        solved = snap.solved;
        failed = snap.failed;
        lastReactionKey = snap.lastReactionKey;
        callouts.clear();
        return true;
    }

    public boolean applySelectedTool(int gx, int gy) {
        return applyTool(selectedToolIndex, gx, gy);
    }

    public boolean applyTool(TrialTool tool, int gx, int gy) {
        TrialTool[] tools = getTools();
        for (int i = 0; i < tools.length; i++) {
            if (tools[i] == tool) {
                return applyTool(i, gx, gy);
            }
        }
        return false;
    }

    /**
     * Applies tool index {@code toolIdx} from the current trial's palette at board coordinate (gx, gy).
     * Returns true when a valid move was consumed and resolved.
     */
    public boolean applyTool(int toolIdx, int gx, int gy) {
        if (solved || failed || !AstralWorldState.inBounds(gx, gy)) {
            return false;
        }
        TrialTool[] tools = getTools();
        if (toolIdx < 0 || toolIdx >= tools.length) {
            return false;
        }
        TrialTool tool = tools[toolIdx];
        int targetTerrain = board.getTerrain(gx, gy);
        if (targetTerrain == AstralWorldState.VOID) {
            return false;
        }
        if ((tool == TrialTool.WATER || tool == TrialTool.VOID) && targetTerrain == AstralWorldState.TREE_NODE) {
            return false;
        }

        selectedToolIndex = toolIdx;
        undoStack.add(new TrialSnapshot(this));

        int prevCenterTerrain = board.getTerrain(3, 3);
        int prevMelts = meltsTriggered;
        int prevSteams = steamsTriggered;
        int prevFreezes = freezesTriggered;

        movesUsed++;
        lastReactionKey = "";

        switch (tool) {
            case FIRE:
                applyFire(gx, gy);
                break;
            case FROST:
                applyFrost(gx, gy);
                break;
            case WATER:
                applyWater(gx, gy);
                break;
            case WIND:
                applyWind(gx, gy);
                break;
            case VOID:
                applyVoid(gx, gy);
                break;
            case LIFE:
                applyLife(gx, gy);
                break;
        }

        // Update Thermal Shock ordered stage tracking (Melt -> Steam -> Freeze on central basin)
        if (currentTrialIndex == 5) {
            int nowCenter = board.getTerrain(3, 3);
            if (thermalStage == 0 && meltsTriggered > prevMelts && prevCenterTerrain == AstralWorldState.SNOW
                    && nowCenter == AstralWorldState.WATER) {
                thermalStage = 1;
                addCallout(3, 3, "1/3 MELT!", 0xFF43CBE0);
            } else if (thermalStage == 1 && steamsTriggered > prevSteams && prevCenterTerrain == AstralWorldState.WATER
                    && nowCenter == AstralWorldState.STEAM) {
                thermalStage = 2;
                addCallout(3, 3, "2/3 STEAM!", 0xFFD9EEF5);
            } else if (thermalStage == 2 && freezesTriggered > prevFreezes && prevCenterTerrain == AstralWorldState.STEAM
                    && nowCenter == AstralWorldState.ICE) {
                thermalStage = 3;
                addCallout(3, 3, "3/3 FREEZE!", 0xFF73C9FF);
            }
        }

        // Trial 6 (Tree Sentinel): remaining wildfire advances 1 tile toward the Shattered Realms Tree
        if (currentTrialIndex == 6) {
            advanceWildfireHazard();
        }

        evaluateTrialState();

        if (!solved && !failed && movesUsed >= getCurrentTrial().maxMoves) {
            failed = true;
        }

        if (solved) {
            int earned = computeStars(movesUsed, getCurrentTrial().parMoves);
            lastEarnedStars = earned;
            int prevBest = bestStars[currentTrialIndex];
            if (earned > prevBest) {
                bestStars[currentTrialIndex] = earned;
                if (linkedWorld != null) {
                    int prevTotal = linkedWorld.getTrialStars();
                    int newTotal = Math.max(prevTotal, getTotalStars());
                    int netDelta = Math.max(0, newTotal - prevTotal);
                    linkedWorld.setTrialStars(newTotal);
                    if (netDelta > 0) {
                        linkedWorld.addStarShards(netDelta * SHARDS_PER_STAR);
                    }
                }
            }
            addCallout(3, 2, "CLEAR!", 0xFFFFF0B3);
        }
        return true;
    }

    private void applyFire(int gx, int gy) {
        int t = board.getTerrain(gx, gy);
        if (t == AstralWorldState.SNOW || t == AstralWorldState.ICE) {
            // Melt target and orthogonally adjacent Snow/Ice into Water
            board.setTerrain(gx, gy, AstralWorldState.WATER);
            for (int[] d : CARDINALS) {
                int nx = gx + d[0];
                int ny = gy + d[1];
                if (AstralWorldState.inBounds(nx, ny)) {
                    int nt = board.getTerrain(nx, ny);
                    if (nt == AstralWorldState.SNOW || nt == AstralWorldState.ICE) {
                        board.setTerrain(nx, ny, AstralWorldState.WATER);
                    }
                }
            }
            meltsTriggered++;
            lastReactionKey = "codex.r_melt";
            addCallout(gx, gy, "MELT!", 0xFF43CBE0);
            return;
        }

        if (t == AstralWorldState.WATER) {
            // Steam chain across orthogonally connected water tiles within Manhattan distance 2
            List<int[]> steamed = new ArrayList<int[]>();
            boolean[][] seen = new boolean[AstralWorldState.SIZE][AstralWorldState.SIZE];
            Queue<int[]> q = new ArrayDeque<int[]>();
            q.add(new int[]{gx, gy, 0});
            seen[gy][gx] = true;
            while (!q.isEmpty()) {
                int[] cur = q.poll();
                int x = cur[0];
                int y = cur[1];
                int dist = cur[2];
                board.setTerrain(x, y, AstralWorldState.STEAM);
                steamed.add(new int[]{x, y});
                if (dist >= 2) {
                    continue;
                }
                for (int[] d : CARDINALS) {
                    int nx = x + d[0];
                    int ny = y + d[1];
                    if (AstralWorldState.inBounds(nx, ny) && !seen[ny][nx]
                            && board.getTerrain(nx, ny) == AstralWorldState.WATER) {
                        seen[ny][nx] = true;
                        q.add(new int[]{nx, ny, dist + 1});
                    }
                }
            }
            steamsTriggered++;
            lastReactionKey = "codex.r_steam";
            addCallout(gx, gy, "STEAM!", 0xFFD9EEF5);
            for (int i = 0; i < steamed.size(); i++) {
                int[] pos = steamed.get(i);
                activateAdjacentBeacons(pos[0], pos[1]);
                // Steam veil also extinguishes adjacent magma fissures
                for (int[] d : CARDINALS) {
                    int nx = pos[0] + d[0];
                    int ny = pos[1] + d[1];
                    if (AstralWorldState.inBounds(nx, ny) && board.getTerrain(nx, ny) == AstralWorldState.FIRE) {
                        board.setTerrain(nx, ny, AstralWorldState.STEAM);
                        steamsTriggered++;
                    }
                }
            }
            return;
        }

        if (t == AstralWorldState.FOREST) {
            // Wildfire BFS chain across all orthogonally connected Forest tiles
            List<int[]> burned = new ArrayList<int[]>();
            boolean[][] seen = new boolean[AstralWorldState.SIZE][AstralWorldState.SIZE];
            Queue<int[]> q = new ArrayDeque<int[]>();
            q.add(new int[]{gx, gy});
            seen[gy][gx] = true;
            while (!q.isEmpty()) {
                int[] cur = q.poll();
                int x = cur[0];
                int y = cur[1];
                board.setTerrain(x, y, AstralWorldState.FIRE);
                burned.add(new int[]{x, y});
                if (board.getStructure(x, y) == AstralWorldState.STRUCTURE_DEN) {
                    board.setStructure(x, y, AstralWorldState.STRUCTURE_NONE);
                    densCleared++;
                }
                for (int[] d : CARDINALS) {
                    int nx = x + d[0];
                    int ny = y + d[1];
                    if (AstralWorldState.inBounds(nx, ny) && !seen[ny][nx]
                            && board.getTerrain(nx, ny) == AstralWorldState.FOREST) {
                        seen[ny][nx] = true;
                        q.add(new int[]{nx, ny});
                    }
                }
            }
            wildfiresTriggered++;
            wildfireChainCount = Math.max(wildfireChainCount, burned.size());
            lastReactionKey = "codex.r_wild";
            addCallout(gx, gy, "WILDFIRE x" + burned.size() + "!", 0xFFFF8C24);

            // Radiant wildfire heat purges adjacent corrupted dens and melts adjacent snow
            boolean meltedAny = false;
            for (int i = 0; i < burned.size(); i++) {
                int[] pos = burned.get(i);
                for (int[] d : CARDINALS) {
                    int nx = pos[0] + d[0];
                    int ny = pos[1] + d[1];
                    if (!AstralWorldState.inBounds(nx, ny)) {
                        continue;
                    }
                    if (board.getStructure(nx, ny) == AstralWorldState.STRUCTURE_DEN) {
                        board.setStructure(nx, ny, AstralWorldState.STRUCTURE_NONE);
                        densCleared++;
                    }
                    int nt = board.getTerrain(nx, ny);
                    if (nt == AstralWorldState.SNOW || nt == AstralWorldState.ICE) {
                        board.setTerrain(nx, ny, AstralWorldState.WATER);
                        meltedAny = true;
                    }
                }
            }
            if (meltedAny) {
                meltsTriggered++;
                addCallout(gx, gy, "MELT CHAIN!", 0xFF43CBE0);
            }
            return;
        }

        if (t != AstralWorldState.TREE_NODE) {
            board.setTerrain(gx, gy, AstralWorldState.FIRE);
            addCallout(gx, gy, "IGNITE", 0xFFFF8C24);
        }
    }

    private void applyFrost(int gx, int gy) {
        boolean frozeAny = false;
        boolean quenchedAny = false;
        int center = board.getTerrain(gx, gy);

        if (center == AstralWorldState.WATER || center == AstralWorldState.STEAM) {
            board.setTerrain(gx, gy, AstralWorldState.ICE);
            frozeAny = true;
        } else if (center == AstralWorldState.FIRE) {
            board.setTerrain(gx, gy, AstralWorldState.ASH);
            quenchedAny = true;
        } else if (center != AstralWorldState.TREE_NODE && center != AstralWorldState.ICE) {
            board.setTerrain(gx, gy, AstralWorldState.SNOW);
        }

        for (int[] d : CARDINALS) {
            int nx = gx + d[0];
            int ny = gy + d[1];
            if (!AstralWorldState.inBounds(nx, ny)) {
                continue;
            }
            int nt = board.getTerrain(nx, ny);
            if (nt == AstralWorldState.WATER || nt == AstralWorldState.STEAM) {
                board.setTerrain(nx, ny, AstralWorldState.ICE);
                frozeAny = true;
            } else if (nt == AstralWorldState.FIRE) {
                board.setTerrain(nx, ny, AstralWorldState.ASH);
                quenchedAny = true;
            }
        }

        if (frozeAny) {
            freezesTriggered++;
            lastReactionKey = "codex.r_freeze";
            addCallout(gx, gy, "FREEZE!", 0xFF73C9FF);
        } else if (quenchedAny) {
            addCallout(gx, gy, "QUENCH!", 0xFF73C9FF);
        } else {
            addCallout(gx, gy, "CHILL", 0xFFEAF5FF);
        }
    }

    private void applyWater(int gx, int gy) {
        int steamBursts = 0;
        int center = board.getTerrain(gx, gy);
        if (center == AstralWorldState.FIRE) {
            board.setTerrain(gx, gy, AstralWorldState.STEAM);
            steamBursts++;
            activateAdjacentBeacons(gx, gy);
        } else {
            board.setTerrain(gx, gy, AstralWorldState.WATER);
        }

        for (int[] d : CARDINALS) {
            int nx = gx + d[0];
            int ny = gy + d[1];
            if (AstralWorldState.inBounds(nx, ny) && board.getTerrain(nx, ny) == AstralWorldState.FIRE) {
                board.setTerrain(nx, ny, AstralWorldState.STEAM);
                steamBursts++;
                activateAdjacentBeacons(nx, ny);
            }
        }

        if (steamBursts > 0) {
            steamsTriggered += steamBursts;
            lastReactionKey = "codex.r_steam";
            addCallout(gx, gy, steamBursts > 1 ? ("STEAM x" + steamBursts + "!") : "STEAM!", 0xFFD9EEF5);
        } else {
            addCallout(gx, gy, "FLOOD", 0xFF43CBE0);
        }
    }

    private void applyWind(int gx, int gy) {
        boolean pushedAny = false;
        // Outward radial gust pushes orthogonally adjacent golems away from (gx, gy)
        for (int[] d : CARDINALS) {
            TrialPiece p = findLivingGolemAt(gx + d[0], gy + d[1]);
            if (p != null) {
                pushGolem(p, d[0], d[1]);
                pushedAny = true;
            }
        }
        // Intuitive fallback: clicking directly on a golem blasts it toward the nearest unobstructed Void cliff
        if (!pushedAny) {
            TrialPiece onTile = findLivingGolemAt(gx, gy);
            if (onTile != null) {
                int[] bestDir = findNearestVoidDirection(gx, gy);
                if (bestDir != null) {
                    pushGolem(onTile, bestDir[0], bestDir[1]);
                    pushedAny = true;
                }
            }
        }
        if (pushedAny) {
            lastReactionKey = "codex.r_push";
            addCallout(gx, gy, "GALE PUSH!", 0xFFB5FFFF);
        } else {
            addCallout(gx, gy, "GUST", 0xFFB5FFFF);
        }
    }

    private void pushGolem(TrialPiece golem, int dx, int dy) {
        int steps = 2;
        int moved = 0;
        while (moved < steps) {
            int nx = golem.gx + dx;
            int ny = golem.gy + dy;
            if (!AstralWorldState.inBounds(nx, ny) || board.getTerrain(nx, ny) == AstralWorldState.VOID) {
                golem.gx = nx;
                golem.gy = ny;
                golem.alive = false;
                golemsKnockedOff++;
                addCallout(clampGrid(nx), clampGrid(ny), "VOID FALL!", 0xFF9D5EFF);
                return;
            }
            if (findLivingGolemAt(nx, ny) != null) {
                return;
            }
            int curH = board.getHeight(golem.gx, golem.gy);
            int nextH = board.getHeight(nx, ny);
            if (nextH > curH + 1 || board.getTerrain(nx, ny) == AstralWorldState.TREE_NODE) {
                return;
            }
            golem.gx = nx;
            golem.gy = ny;
            moved++;
            // Sliding across ice carries momentum 1 extra tile
            if (board.getTerrain(nx, ny) == AstralWorldState.ICE && steps < 6) {
                steps++;
            }
        }
    }

    private int[] findNearestVoidDirection(int gx, int gy) {
        int[] bestDir = null;
        int bestDist = 99;
        int startH = board.getHeight(gx, gy);
        for (int[] d : CARDINALS) {
            int cx = gx;
            int cy = gy;
            int h = startH;
            for (int step = 1; step <= AstralWorldState.SIZE; step++) {
                int nx = cx + d[0];
                int ny = cy + d[1];
                if (!AstralWorldState.inBounds(nx, ny) || board.getTerrain(nx, ny) == AstralWorldState.VOID) {
                    if (step < bestDist) {
                        bestDist = step;
                        bestDir = d;
                    }
                    break;
                }
                int nh = board.getHeight(nx, ny);
                if (nh > h + 1 || findLivingGolemAt(nx, ny) != null) {
                    break;
                }
                cx = nx;
                cy = ny;
                h = nh;
            }
        }
        return bestDir;
    }

    private void applyVoid(int gx, int gy) {
        if (board.getStructure(gx, gy) == AstralWorldState.STRUCTURE_DEN) {
            densCleared++;
        }
        board.setStructure(gx, gy, AstralWorldState.STRUCTURE_NONE);
        board.setTerrain(gx, gy, AstralWorldState.VOID);
        board.setHeight(gx, gy, 0);
        TrialPiece onTile = findLivingGolemAt(gx, gy);
        if (onTile != null) {
            onTile.alive = false;
            golemsKnockedOff++;
        }
        voidShattersTriggered++;
        lastReactionKey = "codex.r_push";
        addCallout(gx, gy, "VOID SHATTER!", 0xFF9D5EFF);
    }

    private void applyLife(int gx, int gy) {
        int t = board.getTerrain(gx, gy);
        if (t == AstralWorldState.TREE_NODE) {
            for (int[] d : CARDINALS) {
                int nx = gx + d[0];
                int ny = gy + d[1];
                if (AstralWorldState.inBounds(nx, ny) && board.getTerrain(nx, ny) == AstralWorldState.FIRE) {
                    board.setTerrain(nx, ny, AstralWorldState.GRASS);
                }
            }
            addCallout(gx, gy, "BLOOM WARD!", 0xFF64BD65);
            return;
        }
        board.setTerrain(gx, gy, AstralWorldState.FOREST);
        if (board.getHeight(gx, gy) == 0) {
            board.setHeight(gx, gy, 1);
        }
        for (int[] d : CARDINALS) {
            int nx = gx + d[0];
            int ny = gy + d[1];
            if (AstralWorldState.inBounds(nx, ny) && board.getTerrain(nx, ny) == AstralWorldState.ASH) {
                board.setTerrain(nx, ny, AstralWorldState.GRASS);
            }
        }
        addCallout(gx, gy, "REGROW", 0xFF64BD65);
    }

    private void advanceWildfireHazard() {
        List<int[]> fires = new ArrayList<int[]>();
        for (int y = 0; y < AstralWorldState.SIZE; y++) {
            for (int x = 0; x < AstralWorldState.SIZE; x++) {
                if (board.getTerrain(x, y) == AstralWorldState.FIRE) {
                    fires.add(new int[]{x, y});
                }
            }
        }
        for (int i = 0; i < fires.size(); i++) {
            int[] f = fires.get(i);
            for (int[] d : CARDINALS) {
                int nx = f[0] + d[0];
                int ny = f[1] + d[1];
                if (!AstralWorldState.inBounds(nx, ny)) {
                    continue;
                }
                int nt = board.getTerrain(nx, ny);
                if (nt == AstralWorldState.FOREST) {
                    board.setTerrain(nx, ny, AstralWorldState.FIRE);
                } else if (nt == AstralWorldState.TREE_NODE) {
                    board.setTerrain(nx, ny, AstralWorldState.FIRE);
                    failed = true;
                    addCallout(nx, ny, "TREE BURNED!", 0xFFFF6B57);
                }
            }
        }
    }

    private void activateAdjacentBeacons(int gx, int gy) {
        for (int i = 0; i < pieces.size(); i++) {
            TrialPiece p = pieces.get(i);
            if (p.kind == PieceKind.BEACON && !p.activated) {
                int dist = Math.abs(p.gx - gx) + Math.abs(p.gy - gy);
                if (dist <= 1) {
                    p.activated = true;
                    beaconLit = true;
                    addCallout(p.gx, p.gy, "BEACON LIT!", 0xFFFFF0B3);
                }
            }
        }
    }

    private TrialPiece findLivingGolemAt(int gx, int gy) {
        for (int i = 0; i < pieces.size(); i++) {
            TrialPiece p = pieces.get(i);
            if (p.kind == PieceKind.GOLEM && p.alive && p.gx == gx && p.gy == gy) {
                return p;
            }
        }
        return null;
    }

    private void evaluateTrialState() {
        switch (currentTrialIndex) {
            case 0: // Melt Stream: Melt snow + steam-chain ignite beacon
                goalProgress = (meltsTriggered > 0 ? 1 : 0) + (beaconLit ? 1 : 0);
                solved = meltsTriggered > 0 && steamsTriggered > 0 && beaconLit;
                break;
            case 1: // Frost Bridge: Continuous ice crossing from Shrine A (1,3) to Shrine B (6,3)
                int reach = computeBridgeReach(1, 3, 6, 3);
                goalProgress = Math.min(4, reach);
                solved = isBridgeConnected(1, 3, 6, 3);
                if (solved) {
                    goalProgress = 4;
                }
                break;
            case 2: // Wildfire Chain: 4+ wildfire chain clearing all 3 corrupted dens
                int remDens = countStructure(AstralWorldState.STRUCTURE_DEN);
                goalProgress = Math.min(3, 3 - remDens);
                solved = wildfireChainCount >= 4 && remDens == 0;
                break;
            case 3: // Steam Veil: 3+ steam bursts extinguishing all magma fissures
                int remFires = countTerrain(AstralWorldState.FIRE);
                goalProgress = Math.min(3, steamsTriggered);
                solved = steamsTriggered >= 3 && remFires == 0;
                break;
            case 4: // Gale Abyss: Knock 2 armored golems into Void cliffs
                goalProgress = Math.min(2, golemsKnockedOff);
                solved = golemsKnockedOff >= 2;
                break;
            case 5: // Thermal Shock: Melt -> Steam -> Freeze in order on central basin
                goalProgress = thermalStage;
                solved = thermalStage >= 3;
                break;
            case 6: // Tree Sentinel: Quench all advancing fire while keeping TREE_NODE (3,3) intact
                boolean treeIntact = board.getTerrain(3, 3) == AstralWorldState.TREE_NODE;
                int activeFires = countTerrain(AstralWorldState.FIRE);
                if (!treeIntact) {
                    failed = true;
                    goalProgress = 0;
                    solved = false;
                } else {
                    int westClear = (board.getTerrain(1, 3) != AstralWorldState.FIRE
                            && board.getTerrain(2, 3) != AstralWorldState.FIRE) ? 1 : 0;
                    int eastClear = (board.getTerrain(4, 3) != AstralWorldState.FIRE
                            && board.getTerrain(5, 3) != AstralWorldState.FIRE) ? 1 : 0;
                    goalProgress = westClear + eastClear;
                    solved = (activeFires == 0);
                }
                break;
            case 7: // Grand Alchemy: Wildfire + Melt + Steam + Freeze + Void Shatter
                int distinct = (wildfiresTriggered > 0 ? 1 : 0)
                        + (meltsTriggered > 0 ? 1 : 0)
                        + (steamsTriggered > 0 ? 1 : 0)
                        + (freezesTriggered > 0 ? 1 : 0)
                        + (voidShattersTriggered > 0 ? 1 : 0);
                goalProgress = distinct;
                solved = distinct >= 5;
                break;
            default:
                goalProgress = 0;
                solved = false;
                break;
        }
    }

    private boolean isBridgeConnected(int sx, int sy, int tx, int ty) {
        if (freezesTriggered <= 0) {
            return false;
        }
        boolean[][] vis = new boolean[AstralWorldState.SIZE][AstralWorldState.SIZE];
        Queue<int[]> q = new ArrayDeque<int[]>();
        q.add(new int[]{sx, sy});
        vis[sy][sx] = true;
        while (!q.isEmpty()) {
            int[] cur = q.poll();
            if (cur[0] == tx && cur[1] == ty) {
                return true;
            }
            for (int[] d : CARDINALS) {
                int nx = cur[0] + d[0];
                int ny = cur[1] + d[1];
                if (!AstralWorldState.inBounds(nx, ny) || vis[ny][nx]) {
                    continue;
                }
                int t = board.getTerrain(nx, ny);
                if (isSolidBridgeTile(t)) {
                    vis[ny][nx] = true;
                    q.add(new int[]{nx, ny});
                }
            }
        }
        return false;
    }

    private int computeBridgeReach(int sx, int sy, int tx, int ty) {
        boolean[][] vis = new boolean[AstralWorldState.SIZE][AstralWorldState.SIZE];
        Queue<int[]> q = new ArrayDeque<int[]>();
        q.add(new int[]{sx, sy});
        vis[sy][sx] = true;
        int maxX = sx;
        while (!q.isEmpty()) {
            int[] cur = q.poll();
            if (cur[0] > maxX) {
                maxX = cur[0];
            }
            for (int[] d : CARDINALS) {
                int nx = cur[0] + d[0];
                int ny = cur[1] + d[1];
                if (!AstralWorldState.inBounds(nx, ny) || vis[ny][nx]) {
                    continue;
                }
                int t = board.getTerrain(nx, ny);
                if (isSolidBridgeTile(t)) {
                    vis[ny][nx] = true;
                    q.add(new int[]{nx, ny});
                }
            }
        }
        return Math.max(0, Math.min(4, maxX - sx));
    }

    private static boolean isSolidBridgeTile(int t) {
        return t != AstralWorldState.VOID
                && t != AstralWorldState.WATER
                && t != AstralWorldState.STEAM
                && t != AstralWorldState.FIRE;
    }

    private int countTerrain(int terrain) {
        int c = 0;
        for (int y = 0; y < AstralWorldState.SIZE; y++) {
            for (int x = 0; x < AstralWorldState.SIZE; x++) {
                if (board.getTerrain(x, y) == terrain) {
                    c++;
                }
            }
        }
        return c;
    }

    private int countStructure(int structType) {
        int c = 0;
        for (int y = 0; y < AstralWorldState.SIZE; y++) {
            for (int x = 0; x < AstralWorldState.SIZE; x++) {
                if (board.getStructure(x, y) == structType) {
                    c++;
                }
            }
        }
        return c;
    }

    private static int computeStars(int movesUsed, int parMoves) {
        if (movesUsed <= parMoves) {
            return 3;
        }
        if (movesUsed == parMoves + 1) {
            return 2;
        }
        return 1;
    }

    private void addCallout(int gx, int gy, String text, int argb) {
        while (callouts.size() >= 16) {
            callouts.remove(0);
        }
        callouts.add(new TrialCallout(gx, gy, text, argb, 1.5f));
    }

    private void clearBoard(int fillTerrain, int fillHeight) {
        board.clearStructures();
        for (int y = 0; y < AstralWorldState.SIZE; y++) {
            for (int x = 0; x < AstralWorldState.SIZE; x++) {
                board.setFaction(x, y, AstralWorldState.FACTION_NONE);
                boolean border = (x == 0 || y == 0 || x == AstralWorldState.SIZE - 1 || y == AstralWorldState.SIZE - 1);
                if (border) {
                    board.setTerrain(x, y, AstralWorldState.VOID);
                    board.setHeight(x, y, 0);
                } else {
                    board.setTerrain(x, y, fillTerrain);
                    board.setHeight(x, y, fillHeight);
                }
            }
        }
    }

    private void buildTrialBoard(int trialIndex) {
        switch (trialIndex) {
            case 0: // 1. Melt Stream (par 2): FIRE(3,3) -> FIRE(3,3)
                clearBoard(AstralWorldState.GRASS, 2);
                for (int x = 1; x <= 6; x++) {
                    board.setTerrain(x, 2, AstralWorldState.STONE);
                    board.setHeight(x, 2, 3);
                    board.setTerrain(x, 4, AstralWorldState.STONE);
                    board.setHeight(x, 4, 3);
                }
                board.setTerrain(2, 2, AstralWorldState.SNOW);
                board.setTerrain(2, 4, AstralWorldState.SNOW);
                // Central melt valley leading to the Steam Beacon at (5,3)
                board.setTerrain(2, 3, AstralWorldState.SNOW);
                board.setHeight(2, 3, 2);
                board.setTerrain(3, 3, AstralWorldState.SNOW);
                board.setHeight(3, 3, 2);
                board.setTerrain(4, 3, AstralWorldState.SNOW);
                board.setHeight(4, 3, 2);
                board.setTerrain(5, 3, AstralWorldState.RUIN);
                board.setHeight(5, 3, 2);
                board.setStructure(5, 3, AstralWorldState.STRUCTURE_SHRINE);
                pieces.add(new TrialPiece(PieceKind.BEACON, 5, 6, 5, 3));
                break;

            case 1: // 2. Frost Bridge (par 2): FROST(3,3) -> FROST(5,3)
                clearBoard(AstralWorldState.WATER, 1);
                for (int y = 1; y <= 6; y++) {
                    board.setTerrain(1, y, y == 3 ? AstralWorldState.RUIN : AstralWorldState.GRASS);
                    board.setHeight(1, y, 2);
                    board.setTerrain(6, y, y == 3 ? AstralWorldState.RUIN : AstralWorldState.GRASS);
                    board.setHeight(6, y, 2);
                }
                board.setTerrain(1, 1, AstralWorldState.FOREST);
                board.setTerrain(6, 6, AstralWorldState.FOREST);
                board.setStructure(1, 3, AstralWorldState.STRUCTURE_SHRINE);
                board.setStructure(6, 3, AstralWorldState.STRUCTURE_SHRINE);
                break;

            case 2: // 3. Wildfire Chain (par 1): FIRE(4,2)
                clearBoard(AstralWorldState.GRASS, 2);
                // Decoy small western grove
                board.setTerrain(1, 5, AstralWorldState.FOREST);
                board.setTerrain(1, 6, AstralWorldState.FOREST);
                // Strategic 6-tile connected forest chain brushing all 3 corrupted dens
                int[][] chain = {{2, 2}, {3, 2}, {4, 2}, {4, 3}, {4, 4}, {5, 4}};
                for (int i = 0; i < chain.length; i++) {
                    board.setTerrain(chain[i][0], chain[i][1], AstralWorldState.FOREST);
                    board.setHeight(chain[i][0], chain[i][1], 2);
                }
                int[][] dens = {{2, 1}, {5, 2}, {5, 5}};
                for (int i = 0; i < dens.length; i++) {
                    board.setTerrain(dens[i][0], dens[i][1], AstralWorldState.RUIN);
                    board.setHeight(dens[i][0], dens[i][1], 2);
                    board.setStructure(dens[i][0], dens[i][1], AstralWorldState.STRUCTURE_DEN);
                }
                break;

            case 3: // 4. Steam Veil (par 2): WATER(2,3) -> WATER(5,4)
                clearBoard(AstralWorldState.STONE, 2);
                board.setTerrain(1, 2, AstralWorldState.ASH);
                board.setTerrain(3, 3, AstralWorldState.ASH);
                board.setTerrain(4, 4, AstralWorldState.ASH);
                board.setTerrain(2, 3, AstralWorldState.STONE);
                board.setHeight(2, 3, 2);
                // 3 active magma fissures
                board.setTerrain(2, 2, AstralWorldState.FIRE);
                board.setHeight(2, 2, 3);
                board.setTerrain(2, 4, AstralWorldState.FIRE);
                board.setHeight(2, 4, 3);
                board.setTerrain(5, 4, AstralWorldState.FIRE);
                board.setHeight(5, 4, 3);
                break;

            case 4: // 5. Gale Abyss (par 2): WIND(3,2) -> WIND(4,5)
                clearBoard(AstralWorldState.STONE, 2);
                board.setTerrain(3, 3, AstralWorldState.RUIN);
                board.setTerrain(4, 4, AstralWorldState.RUIN);
                // High pillars framing the exact cliff-push lanes
                board.setTerrain(2, 1, AstralWorldState.STONE);
                board.setHeight(2, 1, 4);
                board.setTerrain(5, 6, AstralWorldState.STONE);
                board.setHeight(5, 6, 4);
                pieces.add(new TrialPiece(PieceKind.GOLEM, 3, 5, 2, 2));
                pieces.add(new TrialPiece(PieceKind.GOLEM, 3, 5, 5, 5));
                break;

            case 5: // 6. Thermal Shock (par 3): FIRE(3,3) -> FIRE(3,3) -> FROST(3,3)
                clearBoard(AstralWorldState.RUIN, 2);
                board.setStructure(1, 1, AstralWorldState.STRUCTURE_SHRINE);
                board.setStructure(6, 1, AstralWorldState.STRUCTURE_SHRINE);
                board.setStructure(1, 6, AstralWorldState.STRUCTURE_SHRINE);
                board.setStructure(6, 6, AstralWorldState.STRUCTURE_SHRINE);
                // Central depressed glacial basin
                int[][] basin = {{3, 3}, {2, 3}, {4, 3}, {3, 2}, {3, 4}};
                for (int i = 0; i < basin.length; i++) {
                    board.setTerrain(basin[i][0], basin[i][1], AstralWorldState.SNOW);
                    board.setHeight(basin[i][0], basin[i][1], 1);
                }
                break;

            case 6: // 7. Tree Sentinel (par 2): WATER(1,3) -> WATER(4,3)
                clearBoard(AstralWorldState.GRASS, 2);
                board.setTerrain(3, 3, AstralWorldState.TREE_NODE);
                board.setHeight(3, 3, 3);
                board.setTerrain(3, 2, AstralWorldState.STONE);
                board.setHeight(3, 2, 3);
                board.setTerrain(3, 4, AstralWorldState.STONE);
                board.setHeight(3, 4, 3);
                // West and East advancing wildfire corridors
                board.setTerrain(1, 3, AstralWorldState.FIRE);
                board.setTerrain(2, 3, AstralWorldState.FOREST);
                board.setTerrain(5, 3, AstralWorldState.FIRE);
                board.setTerrain(4, 3, AstralWorldState.FOREST);
                break;

            case 7: // 8. Grand Alchemy (par 4): FIRE(2,3) -> FIRE(4,3) -> FROST(4,3) -> VOID(4,3)
                clearBoard(AstralWorldState.STONE, 2);
                board.setTerrain(1, 1, AstralWorldState.TREE_NODE);
                board.setHeight(1, 1, 3);
                // Forest grove + corrupted den
                board.setTerrain(2, 2, AstralWorldState.FOREST);
                board.setStructure(2, 2, AstralWorldState.STRUCTURE_DEN);
                board.setTerrain(2, 3, AstralWorldState.FOREST);
                board.setTerrain(3, 3, AstralWorldState.FOREST);
                // Snow basin touching the eastern edge of the forest so Wildfire chains directly into Melt
                board.setTerrain(4, 3, AstralWorldState.SNOW);
                board.setTerrain(4, 4, AstralWorldState.SNOW);
                // Ancient Void portal monolith
                board.setTerrain(5, 3, AstralWorldState.RUIN);
                board.setStructure(5, 3, AstralWorldState.STRUCTURE_PORTAL);
                break;
        }
    }

    private static void copyBoardInto(AstralWorldState src, AstralWorldState dst) {
        for (int y = 0; y < AstralWorldState.SIZE; y++) {
            for (int x = 0; x < AstralWorldState.SIZE; x++) {
                dst.setTerrain(x, y, src.getTerrain(x, y));
                dst.setHeight(x, y, src.getHeight(x, y));
                dst.setFaction(x, y, src.getFaction(x, y));
                dst.setStructure(x, y, src.getStructure(x, y));
            }
        }
    }

    private static int clampGrid(int v) {
        return v < 0 ? 0 : (v >= AstralWorldState.SIZE ? AstralWorldState.SIZE - 1 : v);
    }
}
