package com.hoshivel.srmc.core;

import com.hoshivel.srmc.core.AlchemyTrialEngine.TrialTool;
import com.hoshivel.srmc.core.AstralExpeditionGame.Card;
import com.hoshivel.srmc.core.AstralExpeditionGame.RewardOverlay;
import com.hoshivel.srmc.core.AstralExpeditionGame.Unit;
import com.hoshivel.srmc.core.AstralGodSandbox.Cataclysm;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.*;

/**
 * Comprehensive unit test suite for sr-mc v2.0.0 pure-Java-8 core:
 * 4-locale parity, 7/9-part world codec & biomes, MC overworld bridge & anti-exploit sync,
 * 3D diorama structures, Expedition 2.0 roguelite loop, God Sandbox 2.0 agents/cataclysms,
 * all 8 Elemental Alchemy Trials at 3-star par (24/24), and AstralSandboxApp controller wiring.
 */
public class AstralCoreTest {
    @Test
    public void localizationHasExactFourLocaleParity() {
        assertTrue("All four locales must have identical key sets", AstralLocalization.hasExactParity());
        assertTrue("Expected rich v2 localization dictionary", AstralLocalization.keys().size() >= 220);
        for (String key : AstralLocalization.keys()) {
            for (AstralLocalization.Locale loc : AstralLocalization.Locale.values()) {
                String val = AstralLocalization.tr(loc, key);
                assertNotNull(val);
                assertFalse("Empty translation for " + loc + ":" + key, val.trim().isEmpty());
                assertNotEquals("Missing translation for " + loc + ":" + key, key, val);
            }
        }
        // Verify key v2 anchors exist across all 3 directions
        assertNotEquals("hero.aoiro", AstralLocalization.tr(AstralLocalization.Locale.ZH_TW, "hero.aoiro"));
        assertNotEquals("relic.frost_mirror", AstralLocalization.tr(AstralLocalization.Locale.EN, "relic.frost_mirror"));
        assertNotEquals("trial.grand_alchemy", AstralLocalization.tr(AstralLocalization.Locale.JA, "trial.grand_alchemy"));
        assertNotEquals("biome.7", AstralLocalization.tr(AstralLocalization.Locale.ZH_CN, "biome.7"));
        assertNotEquals("aura.astral_haste", AstralLocalization.tr(AstralLocalization.Locale.EN, "aura.astral_haste"));
    }

    @Test
    public void worldStateCodecRoundTripPresetsBiomesAndStrictRejection() {
        AstralWorldState w = new AstralWorldState();
        w.applyPreset(5); // Citadel
        w.setMode(2);
        w.setStage(4);
        w.setTerrain(3, 4, AstralWorldState.FIRE);
        w.setHeight(3, 4, 4);
        w.setFaction(3, 4, AstralWorldState.FACTION_SUN);
        w.setStructure(3, 4, AstralWorldState.STRUCTURE_PORTAL);
        w.setBiomeId(AstralWorldState.BIOME_VOLCANIC);
        w.setStarShards(120);
        w.setClearedNodes(7);
        w.setTrialStars(18);
        w.setBlessingId(2);

        String encoded = w.encode();
        assertTrue(encoded.startsWith("SR1|"));
        assertEquals(9, encoded.split("\\|", -1).length);
        assertTrue(encoded.length() < SrConstants.MAX_STATE_LENGTH);
        assertTrue(AstralWorldState.isValidEncoded(encoded));

        AstralWorldState decoded = AstralWorldState.decode(encoded);
        assertEquals(2, decoded.getMode());
        assertEquals(5, decoded.getPresetIndex());
        assertEquals(4, decoded.getStage());
        assertEquals(AstralWorldState.FIRE, decoded.getTerrain(3, 4));
        assertEquals(4, decoded.getHeight(3, 4));
        assertEquals(AstralWorldState.FACTION_SUN, decoded.getFaction(3, 4));
        assertEquals(AstralWorldState.STRUCTURE_PORTAL, decoded.getStructure(3, 4));
        assertEquals(AstralWorldState.BIOME_VOLCANIC, decoded.getBiomeId());
        assertEquals(120, decoded.getStarShards());
        assertEquals(7, decoded.getClearedNodes());
        assertEquals(18, decoded.getTrialStars());
        assertEquals(2, decoded.getBlessingId());

        // Legacy 7-part SR1 payload backwards compatibility
        String[] parts = encoded.split("\\|", -1);
        String legacy7 = parts[0] + "|" + parts[1] + "|" + parts[2] + "|" + parts[3]
                + "|" + parts[4] + "|" + parts[5] + "|" + parts[6];
        assertTrue(AstralWorldState.isValidEncoded(legacy7));
        AstralWorldState legacyDec = AstralWorldState.decode(legacy7);
        assertEquals(AstralWorldState.FIRE, legacyDec.getTerrain(3, 4));
        assertEquals(AstralWorldState.STRUCTURE_NONE, legacyDec.getStructure(3, 4));
        assertEquals(0, legacyDec.getStarShards());

        // All 6 presets and all 7 MC biomes generate valid encodable worlds
        assertEquals(6, AstralWorldState.PRESET_NAMES.length);
        for (int p = 0; p < 6; p++) {
            w.applyPreset(p);
            assertEquals(p, w.getPresetIndex());
            assertTrue(AstralWorldState.isValidEncoded(w.encode()));
        }
        for (int b = 1; b <= 7; b++) {
            w.applyMcBiome(b);
            assertEquals(b, w.getBiomeId());
            assertTrue(w.countStructures() > 0);
            assertTrue(AstralWorldState.isValidEncoded(w.encode()));
        }

        // Reject malformed, out-of-range, or oversized strings
        assertFalse(AstralWorldState.isValidEncoded(null));
        assertFalse(AstralWorldState.isValidEncoded(""));
        assertFalse(AstralWorldState.isValidEncoded("SR2|0|0|0|a|b|c"));
        assertFalse(AstralWorldState.isValidEncoded("SR1|9|0|0|" + encoded.substring(10)));
        assertFalse(AstralWorldState.isValidEncoded(legacy7 + "|bad|0,0,0,0,0"));
        assertFalse(AstralWorldState.isValidEncoded(legacy7 + "|" + parts[7] + "|9,0,0,0,0"));
        StringBuilder huge = new StringBuilder();
        for (int i = 0; i < SrConstants.MAX_STATE_LENGTH + 10; i++) huge.append('a');
        assertFalse(AstralWorldState.isValidEncoded(huge.toString()));
    }

    @Test
    public void worldBridgeBiomesAuraAntiExploitAndWandPulses() {
        // Biome mapping
        assertEquals(AstralWorldState.BIOME_SNOWY, AstralWorldBridge.mapBiome("minecraft:snowy_taiga", -0.5f, 0.4f, false, false));
        assertEquals(AstralWorldState.BIOME_VOLCANIC, AstralWorldBridge.mapBiome("minecraft:crimson_forest", 2.0f, 0.0f, true, false));
        assertEquals(AstralWorldState.BIOME_OCEAN, AstralWorldBridge.mapBiome("minecraft:warm_ocean", 0.5f, 0.5f, false, false));
        assertEquals(AstralWorldState.BIOME_FOREST, AstralWorldBridge.mapBiome("minecraft:cherry_grove", 0.5f, 0.8f, false, false));
        assertEquals(AstralWorldState.BIOME_DESERT, AstralWorldBridge.mapBiome("minecraft:badlands", 2.0f, 0.0f, false, false));
        assertEquals(AstralWorldState.BIOME_MOUNTAIN, AstralWorldBridge.mapBiome("minecraft:windswept_hills", 0.2f, 0.3f, false, false));
        assertEquals(AstralWorldState.BIOME_VOID_END, AstralWorldBridge.mapBiome("minecraft:end_highlands", 0.5f, 0.5f, false, true));

        // Aura computation
        AstralWorldState snowWorld = new AstralWorldState();
        snowWorld.applyMcBiome(AstralWorldState.BIOME_SNOWY);
        assertEquals(AstralWorldBridge.AuraType.FROST_WARD, AstralWorldBridge.computeTableAura(snowWorld));
        snowWorld.setBlessingId(6);
        assertEquals(AstralWorldBridge.AuraType.ASTRAL_HASTE, AstralWorldBridge.computeTableAura(snowWorld));

        // Anti-exploit sync reward validation
        AstralWorldState prev = new AstralWorldState();
        AstralWorldState next = prev.copy();
        next.setClearedNodes(1);
        AstralWorldBridge.SyncDeltaReward ok = AstralWorldBridge.evaluateSyncReward(prev, next, 20000L, 0L);
        assertTrue(ok.valid);
        assertTrue(ok.xpPoints >= AstralWorldBridge.MIN_REWARD_XP && ok.xpPoints <= AstralWorldBridge.MAX_REWARD_XP);

        // Reject within 10s cooldown
        AstralWorldBridge.SyncDeltaReward tooSoon = AstralWorldBridge.evaluateSyncReward(prev, next, 25000L, 20000L);
        assertFalse(tooSoon.valid);

        // Reject zero delta
        AstralWorldBridge.SyncDeltaReward noDelta = AstralWorldBridge.evaluateSyncReward(prev, prev.copy(), 40000L, 0L);
        assertFalse(noDelta.valid);

        // Forged massive jump (0 -> 999 nodes, 0 -> 24 stars) capped cleanly and denied boss tier 3
        AstralWorldState forged = prev.copy();
        forged.setClearedNodes(999);
        forged.setTrialStars(24);
        AstralWorldBridge.SyncDeltaReward capped = AstralWorldBridge.evaluateSyncReward(prev, forged, 50000L, 0L);
        assertTrue(capped.valid);
        assertTrue(capped.xpPoints <= AstralWorldBridge.MAX_REWARD_XP);
        assertTrue("Forged jump must not grant tier-3 boss loot", capped.rewardTier <= 2);

        // Wand pulses across all 4 modes
        assertEquals(AstralWorldBridge.WandPulse.FROST_RING, AstralWorldBridge.wandPulseForMode(0, false));
        assertEquals(AstralWorldBridge.WandPulse.EMBER_SPARK, AstralWorldBridge.wandPulseForMode(1, false));
        assertEquals(AstralWorldBridge.WandPulse.GALE_LEAP, AstralWorldBridge.wandPulseForMode(2, false));
        assertEquals(AstralWorldBridge.WandPulse.TIDAL_CLEANSE, AstralWorldBridge.wandPulseForMode(3, false));
        assertEquals(AstralWorldBridge.WandPulse.TIDAL_CLEANSE, AstralWorldBridge.wandPulseForMode(0, true));
    }

    @Test
    public void pixelCanvasAbgrConversionSwapsRedAndBlue() {
        AstralPixelCanvas c = new AstralPixelCanvas(2, 1);
        c.pixels[0] = 0xFFFF8C24;
        c.pixels[1] = 0xFF73C9FF;
        int[] abgr = c.toAbgrPixels();
        assertEquals(0xFF248CFF, abgr[0]);
        assertEquals(0xFFFFC973, abgr[1]);
    }

    @Test
    public void expeditionGameplayAndV2RogueliteLoopWork() {
        assertEquals(12, ExpeditionRelics.all().size());
        assertEquals(24, ExpeditionCards.all().size());
        assertEquals(5, AstralExpeditionGame.ALL_HEROES.size());

        AstralWorldState w = new AstralWorldState();
        AstralExpeditionGame g = new AstralExpeditionGame(w, 42L);
        assertEquals(6, g.hand.size());
        assertEquals(3, countSide(g, true));
        assertEquals(3, countSide(g, false));
        assertEquals(10, g.constellation.size());
        assertEquals(10, g.getDeckSize());

        int startTurn = g.turn;
        g.endTurn();
        assertEquals(startTurn + 1, g.turn);
        assertEquals(g.maxEnergy, g.energy);

        // Squad selection across all 5 heroes
        assertTrue(g.selectHeroSquad("hakuto", "aoiro", "kaijin"));
        assertNotNull(findHero(g, "aoiro"));
        assertNotNull(findHero(g, "kaijin"));
        g.toggleSquadPreset();
        assertTrue(g.selectHeroSquad("hakuto", "sekien", "shadow"));

        // Manual tactical movement + Rift Compass 0 AP move
        List<int[]> moves = g.getReachableMoveTiles();
        assertFalse(moves.isEmpty());
        int apBefore = g.energy;
        assertTrue(g.moveSelectedHeroTo(moves.get(0)[0], moves.get(0)[1]));
        assertEquals(apBefore - 1, g.energy);

        g.grantRelic(ExpeditionRelics.byId(ExpeditionRelics.RIFT_COMPASS));
        g.endTurn();
        assertEquals(0, g.getMoveCost());
        List<int[]> freeMoves = g.getReachableMoveTiles();
        assertFalse(freeMoves.isEmpty());
        int apBeforeFree = g.energy;
        assertTrue(g.moveSelectedHeroTo(freeMoves.get(0)[0], freeMoves.get(0)[1]));
        assertEquals(apBeforeFree, g.energy);

        // Frost Mirror + 3-stack Freeze -> enemy skips turn
        AstralExpeditionGame gf = new AstralExpeditionGame(new AstralWorldState(), 77L);
        gf.grantRelic(ExpeditionRelics.byId(ExpeditionRelics.FROST_MIRROR));
        Unit foe = findFirstEnemy(gf);
        foe.hp = 60;
        foe.maxHp = 60;
        gf.hand.set(0, ExpeditionCards.byId("frost_lance"));
        gf.hand.set(1, ExpeditionCards.byId("frost_lance"));
        gf.selectCard(0);
        assertTrue(gf.playSelectedCardAt(foe.gx, foe.gy));
        assertEquals(2, foe.frostStacks);
        gf.selectCard(0);
        assertTrue(gf.playSelectedCardAt(foe.gx, foe.gy));
        assertEquals(1, foe.frozenTurns);
        gf.endTurn();
        assertEquals(0, foe.frozenTurns);

        // Sekien Phoenix Rebirth
        Unit sekien = findHero(gf, "sekien");
        sekien.hp = 1;
        sekien.shield = 0;
        foe.intentType = AstralExpeditionGame.INTENT_ATTACK;
        foe.intentDmg = 12;
        foe.intentTargetX = sekien.gx;
        foe.intentTargetY = sekien.gy;
        gf.endTurn();
        assertTrue(sekien.alive());
        assertTrue(sekien.phoenixUsed);

        // All 5 Hero Ultimates cast and reset ultCharge cleanly
        String[][] squads = {{"hakuto", "sekien", "shadow"}, {"aoiro", "kaijin", "hakuto"}};
        for (int s = 0; s < squads.length; s++) {
            AstralExpeditionGame gu = new AstralExpeditionGame(new AstralWorldState(), 123L);
            gu.selectHeroSquad(squads[s][0], squads[s][1], squads[s][2]);
            for (int hi = 0; hi < 3; hi++) {
                gu.selectHero(hi);
                Unit h = gu.getSelectedHero();
                h.ultCharge = 100;
                assertTrue(gu.canCastSelectedHeroUltimate());
                assertTrue(gu.castSelectedHeroUltimate());
                assertEquals(0, h.ultCharge);
            }
        }

        // Card Draft -> Event -> Relic -> Shop -> Rest/Forge -> Boss Phase 2 -> Run Victory
        AstralWorldState wr = new AstralWorldState();
        AstralExpeditionGame gr = new AstralExpeditionGame(wr, 999L);
        for (Unit u : gr.units) {
            if (!u.hero) u.hp = 1;
        }
        Unit heroCloser = gr.getSelectedHero();
        heroCloser.gx = 4;
        heroCloser.gy = 4;
        for (int i = 0; i < gr.units.size(); i++) {
            Unit u = gr.units.get(i);
            if (!u.hero && u.alive()) {
                gr.hand.add(0, ExpeditionCards.byId("glacial_spear"));
                gr.selectCard(0);
                gr.energy = 10;
                assertTrue(gr.playSelectedCardAt(u.gx, u.gy));
            }
        }
        assertTrue(gr.victory);
        assertEquals(RewardOverlay.CARD_DRAFT, gr.rewardOverlay);
        assertEquals(3, gr.draftChoices.size());
        int deckBefore = gr.getDeckSize();
        assertTrue(gr.pickDraftCard(0));
        assertEquals(deckBefore + 1, gr.getDeckSize());
        assertTrue(gr.showingMap);

        gr.startNode(2);
        assertEquals(RewardOverlay.EVENT, gr.rewardOverlay);
        assertTrue(gr.chooseEventOption(1));

        gr.startNode(4);
        assertEquals(RewardOverlay.RELIC_PICK, gr.rewardOverlay);
        assertTrue(gr.pickRelic(0));
        assertEquals(1, gr.activeRelics.size());

        gr.startNode(5);
        assertEquals(RewardOverlay.SHOP, gr.rewardOverlay);
        gr.starShards = 120;
        assertTrue(gr.buyShopItem(0));
        assertTrue(gr.shopItems.get(0).sold);
        gr.closeOverlayAndOpenMap();

        gr.startNode(6);
        assertEquals(RewardOverlay.REST_CHOICE, gr.rewardOverlay);
        int upBefore = gr.countUpgradeableCardsInDeck();
        assertTrue(gr.chooseRestOption(1));
        assertEquals(upBefore - 1, gr.countUpgradeableCardsInDeck());

        gr.startNode(9);
        Unit boss = null;
        for (Unit u : gr.units) {
            if ("boss".equals(u.id)) boss = u;
        }
        assertNotNull(boss);
        assertEquals(1, boss.bossPhase);
        boss.hp = boss.maxHp / 2 + 2;
        gr.getSelectedHero().gx = 4;
        gr.getSelectedHero().gy = 4;
        gr.hand.set(0, ExpeditionCards.byId("ashen_blade"));
        gr.selectCard(0);
        gr.energy = 10;
        assertTrue(gr.playSelectedCardAt(boss.gx, boss.gy));
        assertEquals(2, boss.bossPhase);
    }

    @Test
    public void godSandboxV2EcosystemCataclysmsAndBlueprintsWork() {
        AstralWorldState w = new AstralWorldState();
        AstralGodSandbox sb = new AstralGodSandbox(w, 99L);
        sb.activeBrush = AstralGodSandbox.Brush.SUN;
        sb.applyBrush(4, 4);
        assertEquals(AstralWorldState.FACTION_SUN, w.getFaction(4, 4));

        // Blueprint save before stress test
        sb.placeStructure(2, 2, AstralWorldState.STRUCTURE_TOWER);
        sb.saveBlueprint();
        assertTrue(sb.hasBlueprint());

        // 50-tick simulation stress test
        int before = sb.totalTicks;
        for (int i = 0; i < 50; i++) {
            sb.stepSimulation();
            sb.update(0.05f);
            assertTrue("Agent cap exceeded", sb.getAgentCount() <= SandboxAgents.MAX_AGENTS);
        }
        assertTrue(sb.totalTicks >= before + 50);
        assertTrue(sb.countFactions() > 0);
        assertTrue(sb.getStructureCount() > 0);
        assertNotEquals(sb.getEraKey(), AstralLocalization.tr(AstralLocalization.Locale.EN, sb.getEraKey()));

        // Trigger all 5 Cataclysms
        for (Cataclysm c : Cataclysm.values()) {
            sb.triggerCataclysm(c);
        }
        assertEquals(5, sb.cataclysmCount);

        // Restore saved blueprint
        assertTrue(sb.loadBlueprint());
        assertEquals(AstralWorldState.STRUCTURE_TOWER, w.getStructure(2, 2));
    }

    @Test
    public void alchemyTrialsAllEightSolvedAtExactThreeStarPar() {
        AstralWorldState linked = new AstralWorldState();
        AlchemyTrialEngine engine = new AlchemyTrialEngine(linked);

        // Test Undo & Reset on Trial 0
        engine.selectTrial(0);
        assertTrue(engine.applyTool(TrialTool.FIRE, 3, 3));
        assertEquals(1, engine.movesUsed);
        assertTrue(engine.canUndo());
        assertTrue(engine.undoMove());
        assertEquals(0, engine.movesUsed);
        assertTrue(engine.applyTool(TrialTool.FIRE, 3, 3));
        engine.resetTrial();
        assertEquals(0, engine.movesUsed);

        // Solve all 8 trials at exact 3-star par
        // 0. Melt Stream (par 2)
        engine.selectTrial(0);
        assertTrue(engine.applyTool(TrialTool.FIRE, 3, 3));
        assertTrue(engine.applyTool(TrialTool.FIRE, 3, 3));
        assertTrue("Trial 0 solved", engine.solved);
        assertEquals(3, engine.getBestStars(0));

        // 1. Frost Bridge (par 2)
        engine.selectTrial(1);
        assertTrue(engine.applyTool(TrialTool.FROST, 3, 3));
        assertTrue(engine.applyTool(TrialTool.FROST, 5, 3));
        assertTrue("Trial 1 solved", engine.solved);
        assertEquals(3, engine.getBestStars(1));

        // 2. Wildfire Chain (par 1)
        engine.selectTrial(2);
        assertTrue(engine.applyTool(TrialTool.FIRE, 4, 2));
        assertTrue("Trial 2 solved", engine.solved);
        assertEquals(3, engine.getBestStars(2));

        // 3. Steam Veil (par 2)
        engine.selectTrial(3);
        assertTrue(engine.applyTool(TrialTool.WATER, 2, 3));
        assertTrue(engine.applyTool(TrialTool.WATER, 5, 4));
        assertTrue("Trial 3 solved", engine.solved);
        assertEquals(3, engine.getBestStars(3));

        // 4. Gale Abyss (par 2)
        engine.selectTrial(4);
        assertTrue(engine.applyTool(TrialTool.WIND, 3, 2));
        assertTrue(engine.applyTool(TrialTool.WIND, 4, 5));
        assertTrue("Trial 4 solved", engine.solved);
        assertEquals(3, engine.getBestStars(4));

        // 5. Thermal Shock (par 3)
        engine.selectTrial(5);
        assertTrue(engine.applyTool(TrialTool.FIRE, 3, 3));
        assertTrue(engine.applyTool(TrialTool.FIRE, 3, 3));
        assertTrue(engine.applyTool(TrialTool.FROST, 3, 3));
        assertTrue("Trial 5 solved", engine.solved);
        assertEquals(3, engine.getBestStars(5));

        // 6. Tree Sentinel (par 2)
        engine.selectTrial(6);
        assertTrue(engine.applyTool(TrialTool.WATER, 1, 3));
        assertTrue(engine.applyTool(TrialTool.WATER, 4, 3));
        assertTrue("Trial 6 solved", engine.solved);
        assertEquals(3, engine.getBestStars(6));

        // 7. Grand Alchemy (par 4)
        engine.selectTrial(7);
        assertTrue(engine.applyTool(TrialTool.FIRE, 2, 3));
        assertTrue(engine.applyTool(TrialTool.FIRE, 4, 3));
        assertTrue(engine.applyTool(TrialTool.FROST, 4, 3));
        assertTrue(engine.applyTool(TrialTool.VOID, 4, 3));
        assertTrue("Trial 7 solved", engine.solved);
        assertEquals(3, engine.getBestStars(7));

        assertEquals(24, engine.getTotalStars());
        assertEquals(24, linked.getTrialStars());
        assertEquals(240, linked.getStarShards());
    }

    @Test
    public void dioramaStructuresAppWiringAndUrlAllowlistValid() {
        AstralWorldState w = new AstralWorldState();
        int baseBoxes = DioramaScene.build(w, 1.25f).size();
        assertTrue(baseBoxes > 30);
        w.setStructure(2, 2, AstralWorldState.STRUCTURE_CAMPFIRE);
        w.setStructure(3, 2, AstralWorldState.STRUCTURE_TOWER);
        w.setStructure(4, 2, AstralWorldState.STRUCTURE_BRIDGE);
        w.setStructure(5, 2, AstralWorldState.STRUCTURE_SPIKES);
        w.setStructure(2, 4, AstralWorldState.STRUCTURE_SHRINE);
        w.setStructure(4, 4, AstralWorldState.STRUCTURE_DEN);
        w.setStructure(5, 4, AstralWorldState.STRUCTURE_PORTAL);
        assertTrue("Structures must generate extra 3D hologram geometry",
                DioramaScene.build(w, 1.25f).size() > baseBoxes + 25);

        // /sr trials direct-open shortcut (mode 3, stage 1)
        AstralWorldState trialsOpen = new AstralWorldState();
        trialsOpen.setMode(3);
        trialsOpen.setStage(1);
        AstralSandboxApp app = new AstralSandboxApp(trialsOpen, AstralLocalization.Locale.ZH_TW);
        assertEquals(3, app.getScreenMode());
        assertTrue(app.theater.isTrialsTab());

        // Right-click cancels moveMode in Expedition
        app.setScreenMode(1);
        app.expedition.moveMode = true;
        app.onMouseClick(240, 120, 1);
        assertFalse(app.expedition.moveMode);

        // Solving a trial syncs stars & blessingId onto app.world
        app.setScreenMode(3);
        app.theater.setTab(AstralReactionTheater.TAB_TRIALS);
        app.clearSyncDirty();
        app.theater.trials.selectTrial(2);
        app.theater.trials.applyTool(TrialTool.FIRE, 4, 2);
        app.tick(0.05f);
        assertEquals(3, app.world.getTrialStars());
        assertTrue(app.world.getBlessingId() > 0);
        assertTrue(app.hasSyncDirty());

        // URL allowlist
        assertTrue(SrConstants.isAllowedUrl(SrConstants.URL_DEMO));
        assertTrue(SrConstants.isAllowedUrl(SrConstants.URL_SITE));
        assertFalse(SrConstants.isAllowedUrl("https://evil.example/"));
        assertFalse(SrConstants.isAllowedUrl("javascript:alert(1)"));
    }

    @Test
    public void expeditionAdversarialRegressionsFixed() {
        // 1. High #1: Post-defeat map re-entry restarts run cleanly (no 0-HP zombie battle)
        AstralExpeditionGame gDefeat = new AstralExpeditionGame(new AstralWorldState(), 101L);
        for (Unit u : gDefeat.units) {
            if (u.hero) {
                u.hp = 0;
                u.phoenixUsed = true;
            }
        }
        gDefeat.endTurn();
        assertTrue(gDefeat.defeat);
        assertTrue(gDefeat.canEnterNode(0));
        assertFalse(gDefeat.canEnterNode(1));
        gDefeat.openMap();
        gDefeat.startNode(0);
        assertFalse(gDefeat.defeat);
        assertEquals(3, countSide(gDefeat, true));
        for (Unit u : gDefeat.units) {
            if (u.hero) {
                assertEquals(u.maxHp, u.hp);
            }
        }

        // 2. High #2: Boss Phase 2 summoned wolf immediately has a rolled intent
        AstralExpeditionGame gBoss = new AstralExpeditionGame(new AstralWorldState(), 202L);
        gBoss.startNode(9);
        Unit boss = null;
        for (Unit u : gBoss.units) {
            if ("boss".equals(u.id)) boss = u;
        }
        assertNotNull(boss);
        boss.hp = boss.maxHp / 2 + 2;
        gBoss.getSelectedHero().gx = 4;
        gBoss.getSelectedHero().gy = 4;
        gBoss.hand.set(0, ExpeditionCards.byId("ashen_blade"));
        gBoss.selectCard(0);
        gBoss.energy = 10;
        assertTrue(gBoss.playSelectedCardAt(boss.gx, boss.gy));
        assertEquals(2, boss.bossPhase);
        Unit wolfAdd = null;
        for (Unit u : gBoss.units) {
            if (u.id.startsWith("wolf_add")) wolfAdd = u;
        }
        assertNotNull("Boss Phase 2 must summon wolf_add", wolfAdd);
        assertTrue("Summoned wolf_add must have a rolled intent", wolfAdd.intentDmg > 0);

        // 3. High #3: Turret kill in endTurn() triggers victory before hero Burn/Fire DoT ticks
        AstralWorldState wTurret = new AstralWorldState();
        AstralExpeditionGame gTurret = new AstralExpeditionGame(wTurret, 303L);
        Unit survivorEnemy = null;
        for (Unit u : gTurret.units) {
            if (!u.hero) {
                if (survivorEnemy == null) {
                    survivorEnemy = u;
                    u.hp = 3;
                    u.shield = 0;
                    u.gx = 4;
                    u.gy = 3;
                } else {
                    u.hp = 0;
                }
            }
        }
        assertNotNull(survivorEnemy);
        wTurret.setStructure(4, 4, AstralWorldState.STRUCTURE_TOWER);
        Unit heroLow = gTurret.getSelectedHero();
        heroLow.hp = 1;
        heroLow.shield = 0;
        heroLow.burnTurns = 2;
        heroLow.phoenixUsed = true;
        wTurret.setTerrain(heroLow.gx, heroLow.gy, AstralWorldState.FIRE);
        gTurret.endTurn();
        assertTrue("Turret kill must end battle in victory", gTurret.victory);
        assertFalse("Hero must not die to post-victory DoT", gTurret.defeat);
        assertEquals(1, heroLow.hp);

        // 4. Medium #4: starlight_surge exhausts cleanly & played card cannot redraw itself
        AstralExpeditionGame gLoop = new AstralExpeditionGame(new AstralWorldState(), 404L);
        gLoop.drawPile.clear();
        gLoop.discardPile.clear();
        gLoop.hand.clear();
        gLoop.hand.add(ExpeditionCards.byId("starlight_surge"));
        gLoop.hand.add(ExpeditionCards.byId("phantom_feint"));
        Unit hLoop = gLoop.getSelectedHero();
        Unit eLoop = findFirstEnemy(gLoop);
        hLoop.gx = Math.max(1, eLoop.gx - 1);
        hLoop.gy = eLoop.gy;
        gLoop.selectCard(0);
        assertTrue(gLoop.playSelectedCardAt(hLoop.gx, hLoop.gy));
        assertEquals("Exhausted starlight_surge must not enter discardPile", 0, gLoop.getDiscardPileSize());
        // Now play phantom_feint (0 AP, draw 1) with empty draw+discard; it must NOT redraw itself
        gLoop.selectCard(0);
        assertTrue(gLoop.playSelectedCardAt(eLoop.gx, eLoop.gy));
        assertEquals("Played card must not redraw itself from an empty deck", 0, gLoop.hand.size());
        assertEquals(1, gLoop.getDiscardPileSize());

        // 5. Medium #6: handleTileClick does NOT accidentally move hero when moveMode == false
        AstralExpeditionGame gMove = new AstralExpeditionGame(new AstralWorldState(), 505L);
        gMove.moveMode = false;
        gMove.selectedCardIndex = -1;
        List<int[]> reach = gMove.getReachableMoveTiles();
        assertFalse(reach.isEmpty());
        Unit hm = gMove.getSelectedHero();
        int hx0 = hm.gx;
        int hy0 = hm.gy;
        int ap0 = gMove.energy;
        assertFalse(gMove.handleTileClick(reach.get(0)[0], reach.get(0)[1]));
        assertEquals(hx0, hm.gx);
        assertEquals(hy0, hm.gy);
        assertEquals(ap0, gMove.energy);

        // 6. Medium #7: Elite skipRelicPick() preserves pending CARD_DRAFT
        AstralExpeditionGame gElite = new AstralExpeditionGame(new AstralWorldState(), 606L);
        gElite.startNode(3); // Elite node
        for (Unit u : gElite.units) {
            if (!u.hero) u.hp = 1;
        }
        gElite.getSelectedHero().gx = 4;
        gElite.getSelectedHero().gy = 4;
        for (int i = 0; i < gElite.units.size(); i++) {
            Unit u = gElite.units.get(i);
            if (!u.hero && u.alive()) {
                gElite.hand.add(0, ExpeditionCards.byId("glacial_spear"));
                gElite.selectCard(0);
                gElite.energy = 10;
                assertTrue(gElite.playSelectedCardAt(u.gx, u.gy));
            }
        }
        assertEquals(RewardOverlay.RELIC_PICK, gElite.rewardOverlay);
        gElite.skipRelicPick();
        assertEquals("Skipping Elite relic must still open pending CARD_DRAFT",
                RewardOverlay.CARD_DRAFT, gElite.rewardOverlay);

        // 7. Medium #8: Frozen hero cannot cast Ult & frozenTurns decrements on endTurn
        AstralExpeditionGame gFrz = new AstralExpeditionGame(new AstralWorldState(), 707L);
        Unit hFrz = gFrz.getSelectedHero();
        hFrz.ultCharge = 100;
        hFrz.frozenTurns = 1;
        assertFalse(gFrz.canCastSelectedHeroUltimate());
        assertFalse(gFrz.castSelectedHeroUltimate());
        gFrz.endTurn();
        assertEquals(0, hFrz.frozenTurns);
        assertTrue(gFrz.canCastSelectedHeroUltimate());

        // 8. Medium #9: STRUCTURE_TOWER blocks both hero movement and enemy advance
        AstralWorldState wBlk = new AstralWorldState();
        AstralExpeditionGame gBlk = new AstralExpeditionGame(wBlk, 808L);
        Unit hBlk = gBlk.getSelectedHero();
        int tx = hBlk.gx + 1;
        int ty = hBlk.gy;
        wBlk.setTerrain(tx, ty, AstralWorldState.GRASS);
        wBlk.setHeight(tx, ty, wBlk.getHeight(hBlk.gx, hBlk.gy));
        wBlk.setStructure(tx, ty, AstralWorldState.STRUCTURE_TOWER);
        assertFalse("Hero must not move onto STRUCTURE_TOWER", gBlk.moveSelectedHeroTo(tx, ty));
        for (int[] tile : gBlk.getReachableMoveTiles()) {
            assertFalse("Reachable move tiles must exclude STRUCTURE_TOWER", tile[0] == tx && tile[1] == ty);
        }
        // Enemy INTENT_ADVANCE also cannot step onto STRUCTURE_TOWER
        Unit eBlk = findFirstEnemy(gBlk);
        for (Unit u : gBlk.units) {
            if (!u.hero && u != eBlk) u.hp = 0;
        }
        eBlk.gx = 5;
        eBlk.gy = 3;
        eBlk.hp = 40;
        eBlk.intentType = AstralExpeditionGame.INTENT_ADVANCE;
        eBlk.intentTargetX = hBlk.gx;
        eBlk.intentTargetY = hBlk.gy;
        wBlk.setTerrain(4, 3, AstralWorldState.GRASS);
        wBlk.setHeight(4, 3, wBlk.getHeight(5, 3));
        wBlk.setStructure(4, 3, AstralWorldState.STRUCTURE_TOWER);
        wBlk.setTerrain(5, 2, AstralWorldState.VOID);
        wBlk.setTerrain(5, 4, AstralWorldState.VOID);
        wBlk.setTerrain(6, 3, AstralWorldState.VOID);
        gBlk.endTurn();
        assertFalse("Enemy must not step onto STRUCTURE_TOWER", eBlk.gx == 4 && eBlk.gy == 3);
    }

    @Test
    public void sandboxDragPaintDeduplicatesAndTrial1RejectsFireCheese() {
        // Dir2 High #3: Mode 2 drag-paint deduplicates identical tile on repeated onMouseMove
        AstralSandboxApp app = new AstralSandboxApp(new AstralWorldState(), AstralLocalization.Locale.EN);
        app.setScreenMode(2);
        app.sandbox.activeBrush = AstralGodSandbox.Brush.RAISE;
        app.sandbox.activeStructureBrush = AstralWorldState.STRUCTURE_NONE;
        app.sandbox.speed = 0;
        int gx = 3;
        int gy = 3;
        int h0 = app.world.getHeight(gx, gy);
        int[] px = AstralIsoRenderer.tileCenter(gx, gy, h0,
                AstralIsoRenderer.isoOriginX(2), AstralIsoRenderer.isoOriginY(2));
        app.onMouseClick(px[0], px[1], 0);
        int hAfterClick = app.world.getHeight(gx, gy);
        assertEquals(h0 + 1, hAfterClick);
        // Repeated drag moves within the same tile must NOT re-raise it
        int[] pxElevated = AstralIsoRenderer.tileCenter(gx, gy, hAfterClick,
                AstralIsoRenderer.isoOriginX(2), AstralIsoRenderer.isoOriginY(2));
        app.onMouseMove(pxElevated[0], pxElevated[1]);
        app.onMouseMove(pxElevated[0] + 1, pxElevated[1]);
        app.onMouseMove(pxElevated[0] - 1, pxElevated[1] + 1);
        assertEquals("Drag-paint must deduplicate repeated moves on the same tile",
                hAfterClick, app.world.getHeight(gx, gy));
        // Releasing mouse resets dedup so a fresh click raises again
        app.onMouseRelease();
        app.onMouseClick(pxElevated[0], pxElevated[1], 0);
        assertEquals(Math.min(4, hAfterClick + 1), app.world.getHeight(gx, gy));

        // Trial 1 (Frost Bridge): 1-move FIRE steam cheese must NOT solve the trial
        AlchemyTrialEngine trials = new AlchemyTrialEngine();
        trials.selectTrial(1);
        assertTrue(trials.applyTool(TrialTool.FIRE, 3, 3));
        assertFalse("Trial 1 must reject 1-move FIRE steam cheese", trials.solved);
        assertTrue(trials.applyTool(TrialTool.FIRE, 4, 3));
        assertFalse("Trial 1 must require freezing ice, not steam", trials.solved);
        trials.resetTrial();
        assertTrue(trials.applyTool(TrialTool.FROST, 3, 3));
        assertTrue(trials.applyTool(TrialTool.FROST, 5, 3));
        assertTrue("Trial 1 legitimate 2-move FROST bridge must solve at 3 stars", trials.solved);
        assertEquals(3, trials.getBestStars(1));
    }

    private int countSide(AstralExpeditionGame g, boolean hero) {
        int n = 0;
        for (Unit u : g.units) {
            if (u.hero == hero && u.alive()) n++;
        }
        return n;
    }

    private Unit findHero(AstralExpeditionGame g, String id) {
        for (Unit u : g.units) {
            if (u.hero && id.equals(u.id)) return u;
        }
        return null;
    }

    private Unit findFirstEnemy(AstralExpeditionGame g) {
        for (Unit u : g.units) {
            if (!u.hero && u.alive()) return u;
        }
        return null;
    }
}
