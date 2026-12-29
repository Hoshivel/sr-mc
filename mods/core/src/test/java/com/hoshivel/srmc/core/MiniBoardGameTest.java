package com.hoshivel.srmc.core;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.*;

public class MiniBoardGameTest {

    @Test
    public void puzzle0WildfireSpreadSolvedInOneMove() {
        MiniBoardGame g = new MiniBoardGame();
        g.loadPuzzle(0);
        assertEquals(1, MiniBoardGame.getPuzzleSpec(0).parMoves);

        MiniBoardGame.CastResult res = g.castRune(MiniBoardGame.Rune.FLAME, 2, 2);
        assertTrue(res.isAccepted());
        assertTrue(res.getReactions().contains(MiniBoardGame.Reaction.WILDFIRE_SPREAD));
        assertEquals(2, res.getEnemiesKilled());
        assertEquals(MiniBoardGame.Status.SOLVED, g.getStatus());
        assertTrue(g.getMovesUsed() <= MiniBoardGame.getPuzzleSpec(0).parMoves);
    }

    @Test
    public void puzzle1VineBurnDetonationSolvedInTwoMoves() {
        MiniBoardGame g = new MiniBoardGame();
        g.loadPuzzle(1);
        assertEquals(2, MiniBoardGame.getPuzzleSpec(1).parMoves);

        MiniBoardGame.CastResult r1 = g.castRune(MiniBoardGame.Rune.VINE, 2, 2);
        assertTrue(r1.isAccepted());
        assertEquals(MiniBoardGame.Status.PLAYING, g.getStatus());
        assertTrue(g.getEnemyAt(2, 2).isPoisoned());

        MiniBoardGame.CastResult r2 = g.castRune(MiniBoardGame.Rune.FLAME, 2, 2);
        assertTrue(r2.isAccepted());
        assertTrue(r2.getReactions().contains(MiniBoardGame.Reaction.VINE_BURN_DETONATION));
        assertEquals(2, r2.getEnemiesKilled());
        assertEquals(MiniBoardGame.Status.SOLVED, g.getStatus());
        assertTrue(g.getMovesUsed() <= MiniBoardGame.getPuzzleSpec(1).parMoves);
    }

    @Test
    public void puzzle2FrostFreezeShatterSolvedInOneMove() {
        MiniBoardGame g = new MiniBoardGame();
        g.loadPuzzle(2);
        assertEquals(1, MiniBoardGame.getPuzzleSpec(2).parMoves);

        MiniBoardGame.CastResult res = g.castRune(MiniBoardGame.Rune.FROST, 2, 2);
        assertTrue(res.isAccepted());
        assertTrue(res.getReactions().contains(MiniBoardGame.Reaction.FROST_FREEZE_SHATTER));
        assertEquals(MiniBoardGame.Tile.ICE, g.getTile(2, 2));
        assertEquals(MiniBoardGame.Status.SOLVED, g.getStatus());
        assertTrue(g.getMovesUsed() <= MiniBoardGame.getPuzzleSpec(2).parMoves);
    }

    @Test
    public void puzzle3SteamCloudSolvedInTwoMoves() {
        MiniBoardGame g = new MiniBoardGame();
        g.loadPuzzle(3);
        assertEquals(2, MiniBoardGame.getPuzzleSpec(3).parMoves);

        MiniBoardGame.CastResult r1 = g.castRune(MiniBoardGame.Rune.FLAME, 2, 2);
        assertTrue(r1.isAccepted());
        assertTrue(r1.getReactions().contains(MiniBoardGame.Reaction.STEAM_CLOUD));
        assertEquals(MiniBoardGame.Tile.STEAM, g.getTile(2, 2));

        MiniBoardGame.CastResult r2 = g.castRune(MiniBoardGame.Rune.FROST, 2, 3);
        assertTrue(r2.isAccepted());
        assertTrue(r2.getReactions().contains(MiniBoardGame.Reaction.STEAM_CLOUD));
        assertEquals(MiniBoardGame.Tile.STEAM, g.getTile(2, 3));
        assertEquals(MiniBoardGame.Status.SOLVED, g.getStatus());
        assertTrue(g.getMovesUsed() <= MiniBoardGame.getPuzzleSpec(3).parMoves);
    }

    @Test
    public void puzzle4RiftChasmKillSolvedInOneMove() {
        MiniBoardGame g = new MiniBoardGame();
        g.loadPuzzle(4);
        assertEquals(1, MiniBoardGame.getPuzzleSpec(4).parMoves);

        MiniBoardGame.CastResult res = g.castRune(MiniBoardGame.Rune.RIFT, 2, 2, MiniBoardGame.Direction.EAST);
        assertTrue(res.isAccepted());
        assertTrue(res.getReactions().contains(MiniBoardGame.Reaction.RIFT_CHASM_KILL));
        assertEquals(1, res.getEnemiesKilled());
        assertEquals(MiniBoardGame.Status.SOLVED, g.getStatus());
        assertTrue(g.getMovesUsed() <= MiniBoardGame.getPuzzleSpec(4).parMoves);
    }

    @Test
    public void puzzle5WallAndRiftWallSlamSolvedInTwoMoves() {
        MiniBoardGame g = new MiniBoardGame();
        g.loadPuzzle(5);
        assertEquals(2, MiniBoardGame.getPuzzleSpec(5).parMoves);

        MiniBoardGame.CastResult r1 = g.castRune(MiniBoardGame.Rune.WALL, 3, 2);
        assertTrue(r1.isAccepted());
        assertEquals(MiniBoardGame.Tile.WALL, g.getTile(3, 2));

        MiniBoardGame.CastResult r2 = g.castRune(MiniBoardGame.Rune.RIFT, 2, 2, MiniBoardGame.Direction.EAST);
        assertTrue(r2.isAccepted());
        assertTrue(r2.getReactions().contains(MiniBoardGame.Reaction.RIFT_WALL_SLAM));
        assertEquals(MiniBoardGame.Status.SOLVED, g.getStatus());
        assertTrue(g.getMovesUsed() <= MiniBoardGame.getPuzzleSpec(5).parMoves);
    }

    @Test
    public void riftWallSlamStunsAndDealsBonusDamage() {
        MiniBoardGame g = new MiniBoardGame();
        g.setupTestBoard(MiniBoardGame.Tile.FLOOR, 3);
        g.setTileForTest(3, 2, MiniBoardGame.Tile.WALL);
        MiniBoardGame.Enemy e = g.addEnemyForTest(2, 2, 20, 0);

        MiniBoardGame.CastResult res = g.castRune(MiniBoardGame.Rune.RIFT, 2, 2, MiniBoardGame.Direction.EAST);
        assertTrue(res.isAccepted());
        assertTrue(res.getReactions().contains(MiniBoardGame.Reaction.RIFT_WALL_SLAM));
        assertTrue(e.isStunned());
        assertEquals(13, e.getHp()); // 2 push + 5 wall slam = 7 dmg
        assertEquals(2, e.getX());
    }

    @Test
    public void riftIntoBurningVineTriggersDoubleReaction() {
        MiniBoardGame g = new MiniBoardGame();
        g.setupTestBoard(MiniBoardGame.Tile.FLOOR, 3);
        g.setTileForTest(3, 2, MiniBoardGame.Tile.BURNING_VINE);
        MiniBoardGame.Enemy e = g.addEnemyForTest(2, 2, 20, 0);

        MiniBoardGame.CastResult res = g.castRune(MiniBoardGame.Rune.RIFT, 2, 2, MiniBoardGame.Direction.EAST);
        assertTrue(res.isAccepted());
        assertTrue(res.getReactions().contains(MiniBoardGame.Reaction.VINE_BURN_DETONATION));
        assertTrue(e.isBurning());
        assertEquals(3, e.getX());
        assertEquals(12, e.getHp()); // 2 push + 6 burning vine detonation = 8 dmg
    }

    @Test
    public void endlessWaveDraftAndAllRelicsWork() {
        MiniBoardGame g = new MiniBoardGame();
        g.startEndless(42L);
        assertEquals(MiniBoardGame.Mode.ENDLESS, g.getMode());
        assertEquals(1, g.getWave());
        assertEquals(MiniBoardGame.BASE_ENDLESS_AP, g.getAp());

        // Test relic effects directly:
        MiniBoardGame g2 = new MiniBoardGame();
        g2.setupTestBoard(MiniBoardGame.Tile.FLOOR, 5);
        g2.addEnemyForTest(2, 2, 20, 0);
        g2.castRune(MiniBoardGame.Rune.RIFT, 2, 2, MiniBoardGame.Direction.EAST);
        assertEquals(3, g2.getEnemies().get(0).getX()); // 1 tile without relic

        g2.setupTestBoard(MiniBoardGame.Tile.FLOOR, 5);
        g2.grantRelicForTest(MiniBoardGame.Relic.DOUBLE_KNOCKBACK);
        g2.addEnemyForTest(2, 2, 20, 0);
        g2.castRune(MiniBoardGame.Rune.RIFT, 2, 2, MiniBoardGame.Direction.EAST);
        assertEquals(4, g2.getEnemies().get(0).getX()); // 2 tiles with DOUBLE_KNOCKBACK

        g2.setupTestBoard(MiniBoardGame.Tile.GRASS, 5);
        g2.addEnemyForTest(2, 2, 20, 0);
        int dmgBase = g2.castRune(MiniBoardGame.Rune.FLAME, 2, 2).getDamageDealt();
        g2.setupTestBoard(MiniBoardGame.Tile.GRASS, 5);
        g2.grantRelicForTest(MiniBoardGame.Relic.WILDFIRE_BOOST);
        g2.addEnemyForTest(2, 2, 20, 0);
        int dmgBoost = g2.castRune(MiniBoardGame.Rune.FLAME, 2, 2).getDamageDealt();
        assertTrue("Expected WILDFIRE_BOOST to raise flame damage: " + dmgBoost + " vs " + dmgBase, dmgBoost > dmgBase);

        g2.setupTestBoard(MiniBoardGame.Tile.WATER, 5);
        g2.addEnemyForTest(2, 2, 20, 1);
        int shatterBase = g2.castRune(MiniBoardGame.Rune.FROST, 2, 2).getDamageDealt();
        g2.setupTestBoard(MiniBoardGame.Tile.WATER, 5);
        g2.grantRelicForTest(MiniBoardGame.Relic.PERMAFROST_SHATTER);
        g2.addEnemyForTest(2, 2, 20, 1);
        int shatterBoost = g2.castRune(MiniBoardGame.Rune.FROST, 2, 2).getDamageDealt();
        assertTrue("Expected PERMAFROST_SHATTER to raise shatter damage", shatterBoost > shatterBase);

        g2.startEndless(99L);
        assertEquals(MiniBoardGame.BASE_ENDLESS_AP, g2.getMaxEndlessAp());
        g2.grantRelicForTest(MiniBoardGame.Relic.SWIFT_AP);
        assertEquals(MiniBoardGame.BASE_ENDLESS_AP + MiniBoardGame.SWIFT_AP_BONUS, g2.getMaxEndlessAp());
    }

    @Test
    public void endlessNaturalWaveClearOpensThreePickOneDraftAndDoublePickRejected() {
        MiniBoardGame g = new MiniBoardGame();
        g.startEndless(100L);
        g.grantRelicForTest(MiniBoardGame.Relic.WILDFIRE_BOOST);
        g.grantRelicForTest(MiniBoardGame.Relic.SWIFT_AP);
        g.grantRelicForTest(MiniBoardGame.Relic.SWIFT_AP);
        assertEquals(MiniBoardGame.Mode.ENDLESS, g.getMode());
        assertEquals(1, g.getWave());

        int guard = 0;
        while (g.getStatus() == MiniBoardGame.Status.PLAYING && g.countAliveEnemies() > 0 && guard < 12) {
            guard += 1;
            MiniBoardGame.Enemy target = null;
            for (MiniBoardGame.Enemy cand : g.getEnemies()) {
                if (cand.isAlive()) {
                    target = cand;
                    break;
                }
            }
            if (target == null) break;
            g.castRune(MiniBoardGame.Rune.FLAME, target.getX(), target.getY());
        }
        assertEquals("Expected wave 1 clear to enter DRAFT status", MiniBoardGame.Status.DRAFT, g.getStatus());
        List<MiniBoardGame.Relic> offers = g.getPendingRelics();
        assertEquals(3, offers.size());
        int prevOwned = g.getOwnedRelics().size();
        assertTrue(g.chooseRelic(1));
        assertEquals(2, g.getWave());
        assertEquals(prevOwned + 1, g.getOwnedRelics().size());
        assertEquals(MiniBoardGame.Status.PLAYING, g.getStatus());
        // Double-picking a relic must be rejected.
        assertFalse(g.chooseRelic(0));
    }

    @Test
    public void deterministicSeedReplayProducesIdenticalState() {
        MiniBoardGame a = new MiniBoardGame();
        MiniBoardGame b = new MiniBoardGame();
        a.startEndless(123456L);
        b.startEndless(123456L);

        assertEquals(a.countAliveEnemies(), b.countAliveEnemies());
        for (int y = 0; y < MiniBoardGame.SIZE; y++) {
            for (int x = 0; x < MiniBoardGame.SIZE; x++) {
                assertEquals(a.getTile(x, y), b.getTile(x, y));
            }
        }
        assertEquals(a.getEnemies().size(), b.getEnemies().size());
        for (int i = 0; i < a.getEnemies().size(); i++) {
            MiniBoardGame.Enemy ea = a.getEnemies().get(i);
            MiniBoardGame.Enemy eb = b.getEnemies().get(i);
            assertEquals(ea.getX(), eb.getX());
            assertEquals(ea.getY(), eb.getY());
            assertEquals(ea.getHp(), eb.getHp());
        }

        MiniBoardGame.Enemy targetA = a.getEnemies().get(0);
        MiniBoardGame.Enemy targetB = b.getEnemies().get(0);
        a.castRune(MiniBoardGame.Rune.FLAME, targetA.getX(), targetA.getY());
        b.castRune(MiniBoardGame.Rune.FLAME, targetB.getX(), targetB.getY());
        assertEquals(a.getScore(), b.getScore());
        assertEquals(a.getCombo(), b.getCombo());
        assertEquals(a.getAp(), b.getAp());
        assertEquals(a.getLastEvent(), b.getLastEvent());
    }

    @Test
    public void edgeCasesOutOfBoundsAndResetAndFailedState() {
        MiniBoardGame g = new MiniBoardGame();
        g.loadPuzzle(0);

        assertFalse(g.castRune(MiniBoardGame.Rune.FLAME, -1, 0).isAccepted());
        assertFalse(g.castRune(MiniBoardGame.Rune.FLAME, 6, 0).isAccepted());
        assertFalse(g.castRune(null, 2, 2).isAccepted());
        assertFalse(g.chooseRelic(0));
        assertEquals(1, g.getAp()); // Rejected moves do not consume AP

        // Cast on an empty corner to fail Puzzle 0 cleanly.
        assertTrue(g.castRune(MiniBoardGame.Rune.FLAME, 0, 0).isAccepted());
        assertEquals(MiniBoardGame.Status.FAILED, g.getStatus());
        assertFalse(g.castRune(MiniBoardGame.Rune.FLAME, 2, 2).isAccepted());

        g.reset();
        assertEquals(MiniBoardGame.Status.PLAYING, g.getStatus());
        assertEquals(1, g.getAp());
        assertEquals(0, g.getMovesUsed());
    }

    @Test
    public void riftOnEmptyTileWithNoAdjacentEnemyRejected() {
        MiniBoardGame g = new MiniBoardGame();
        g.setupTestBoard(MiniBoardGame.Tile.FLOOR, 2);
        g.addEnemyForTest(5, 5, 10, 0);
        assertFalse(g.castRune(MiniBoardGame.Rune.RIFT, 0, 0, MiniBoardGame.Direction.EAST).isAccepted());
        assertEquals(2, g.getAp());
    }

    @Test
    public void stackingRelicsScaleAndDoubleKnockbackExcludedFromDraft() {
        MiniBoardGame g = new MiniBoardGame();
        g.setupTestBoard(MiniBoardGame.Tile.FLOOR, 5);
        g.grantRelicForTest(MiniBoardGame.Relic.WILDFIRE_BOOST);
        g.addEnemyForTest(2, 2, 30, 0);
        int dmg1 = g.castRune(MiniBoardGame.Rune.FLAME, 2, 2).getDamageDealt();

        g.setupTestBoard(MiniBoardGame.Tile.FLOOR, 5);
        g.grantRelicForTest(MiniBoardGame.Relic.WILDFIRE_BOOST);
        g.grantRelicForTest(MiniBoardGame.Relic.WILDFIRE_BOOST);
        g.addEnemyForTest(2, 2, 30, 0);
        int dmg2 = g.castRune(MiniBoardGame.Rune.FLAME, 2, 2).getDamageDealt();
        assertEquals(dmg1 + MiniBoardGame.WILDFIRE_RELIC_BONUS, dmg2);

        g.setupTestBoard(MiniBoardGame.Tile.WATER, 5);
        g.grantRelicForTest(MiniBoardGame.Relic.PERMAFROST_SHATTER);
        g.addEnemyForTest(2, 2, 30, 1);
        int frost1 = g.castRune(MiniBoardGame.Rune.FROST, 2, 2).getDamageDealt();

        g.setupTestBoard(MiniBoardGame.Tile.WATER, 5);
        g.grantRelicForTest(MiniBoardGame.Relic.PERMAFROST_SHATTER);
        g.grantRelicForTest(MiniBoardGame.Relic.PERMAFROST_SHATTER);
        g.addEnemyForTest(2, 2, 30, 1);
        int frost2 = g.castRune(MiniBoardGame.Rune.FROST, 2, 2).getDamageDealt();
        assertEquals(frost1 + MiniBoardGame.PERMAFROST_RELIC_BONUS, frost2);

        // DOUBLE_KNOCKBACK must be excluded from draft offers once already owned.
        g.startEndless(202L);
        g.grantRelicForTest(MiniBoardGame.Relic.DOUBLE_KNOCKBACK);
        g.grantRelicForTest(MiniBoardGame.Relic.WILDFIRE_BOOST);
        g.grantRelicForTest(MiniBoardGame.Relic.WILDFIRE_BOOST);
        g.grantRelicForTest(MiniBoardGame.Relic.SWIFT_AP);
        g.grantRelicForTest(MiniBoardGame.Relic.SWIFT_AP);
        int guard = 0;
        while (g.getStatus() == MiniBoardGame.Status.PLAYING && g.countAliveEnemies() > 0 && guard < 12) {
            guard += 1;
            MiniBoardGame.Enemy target = null;
            for (MiniBoardGame.Enemy cand : g.getEnemies()) {
                if (cand.isAlive()) {
                    target = cand;
                    break;
                }
            }
            if (target == null) break;
            g.castRune(MiniBoardGame.Rune.FLAME, target.getX(), target.getY());
        }
        assertEquals(MiniBoardGame.Status.DRAFT, g.getStatus());
        assertEquals(3, g.getPendingRelics().size());
        assertFalse(g.getPendingRelics().contains(MiniBoardGame.Relic.DOUBLE_KNOCKBACK));
        assertFalse(g.chooseRelic(-1));
        assertFalse(g.chooseRelic(3));
    }

    @Test
    public void riftBlockerSlamRadialPushFireAndBurningEnemyIntoVine() {
        // Enemy-into-enemy blocker slam.
        MiniBoardGame g = new MiniBoardGame();
        g.setupTestBoard(MiniBoardGame.Tile.FLOOR, 5);
        MiniBoardGame.Enemy a = g.addEnemyForTest(2, 2, 20, 0);
        MiniBoardGame.Enemy b = g.addEnemyForTest(3, 2, 20, 0);
        MiniBoardGame.CastResult slam = g.castRune(MiniBoardGame.Rune.RIFT, 2, 2, MiniBoardGame.Direction.EAST);
        assertTrue(slam.isAccepted());
        assertTrue(slam.getReactions().contains(MiniBoardGame.Reaction.RIFT_WALL_SLAM));
        assertTrue(a.isStunned());
        assertEquals(16, a.getHp()); // 2 push + 2 collision
        assertEquals(18, b.getHp()); // 2 collision

        // Radial RIFT push from empty tile adjacent to two enemies.
        g.setupTestBoard(MiniBoardGame.Tile.FLOOR, 5);
        MiniBoardGame.Enemy left = g.addEnemyForTest(1, 2, 20, 0);
        MiniBoardGame.Enemy right = g.addEnemyForTest(3, 2, 20, 0);
        MiniBoardGame.CastResult radial = g.castRune(MiniBoardGame.Rune.RIFT, 2, 2);
        assertTrue(radial.isAccepted());
        assertEquals(0, left.getX());
        assertEquals(4, right.getX());

        // Pushing into Tile.FIRE deals bonus fire damage WITHOUT falsely reporting WILDFIRE_SPREAD.
        g.setupTestBoard(MiniBoardGame.Tile.FLOOR, 5);
        g.setTileForTest(3, 2, MiniBoardGame.Tile.FIRE);
        MiniBoardGame.Enemy fireTarget = g.addEnemyForTest(2, 2, 20, 0);
        MiniBoardGame.CastResult firePush = g.castRune(MiniBoardGame.Rune.RIFT, 2, 2, MiniBoardGame.Direction.EAST);
        assertTrue(firePush.isAccepted());
        assertFalse(firePush.getReactions().contains(MiniBoardGame.Reaction.WILDFIRE_SPREAD));
        assertTrue(fireTarget.isBurning());
        assertEquals(14, fireTarget.getHp()); // 2 push + 4 fire

        // Burning enemy pushed onto unlit Tile.VINE ignites & detonates it.
        g.setupTestBoard(MiniBoardGame.Tile.FLOOR, 5);
        g.setTileForTest(3, 2, MiniBoardGame.Tile.VINE);
        MiniBoardGame.Enemy burnEnemy = g.addEnemyForTest(2, 2, 20, 0);
        assertTrue(g.castRune(MiniBoardGame.Rune.FLAME, 2, 2).isAccepted());
        assertTrue(burnEnemy.isBurning());
        MiniBoardGame.CastResult vineIgnite = g.castRune(MiniBoardGame.Rune.RIFT, 2, 2, MiniBoardGame.Direction.EAST);
        assertTrue(vineIgnite.isAccepted());
        assertTrue(vineIgnite.getReactions().contains(MiniBoardGame.Reaction.VINE_BURN_DETONATION));
        assertEquals(MiniBoardGame.Tile.BURNING_VINE, g.getTile(3, 2));
    }

    @Test
    public void endlessRunsOutOfApEntersGameOver() {
        MiniBoardGame g = new MiniBoardGame();
        g.startEndless(55L);
        int safety = 0;
        while (g.getStatus() == MiniBoardGame.Status.PLAYING && safety < 20) {
            safety += 1;
            // Place walls on empty floor tiles to spend AP without killing enemies.
            boolean cast = false;
            for (int y = 0; y < MiniBoardGame.SIZE && !cast; y++) {
                for (int x = 0; x < MiniBoardGame.SIZE && !cast; x++) {
                    if (g.getTile(x, y) == MiniBoardGame.Tile.FLOOR && g.getEnemyAt(x, y) == null) {
                        cast = g.castRune(MiniBoardGame.Rune.WALL, x, y).isAccepted();
                    }
                }
            }
            if (!cast) break;
        }
        assertEquals(MiniBoardGame.Status.GAME_OVER, g.getStatus());
        assertEquals(0, g.getAp());
    }
}
