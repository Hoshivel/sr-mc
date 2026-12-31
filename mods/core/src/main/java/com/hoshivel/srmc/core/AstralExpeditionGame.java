package com.hoshivel.srmc.core;

import com.hoshivel.srmc.core.ExpeditionRelics.Relic;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Random;
import java.util.Set;

/**
 * Mode 1: Shattered Realms Expedition v2.0.0 — deep tactical 2.5D floating-island card-roguelite.
 * Features 5 selectable Shattered Realms heroes with passives & Ultimates, manual elevation movement,
 * tactical structures, rich status effects, a persistent 24-card deck-building & Forge loop,
 * 12 game-changing relics, a 10-node branching World Tree constellation, and interactive reward overlays.
 * Pure Java 8 (zero java.awt / javax.imageio imports).
 */
public final class AstralExpeditionGame {
    public enum Element { FIRE, FROST, WATER, WIND, VOID, LIFE }
    public enum NodeType { BATTLE, ELITE, REST, RELIC, SHOP, EVENT, BOSS }
    public enum RewardOverlay { NONE, CARD_DRAFT, RELIC_PICK, SHOP, EVENT, REST_CHOICE }

    public static final int INTENT_ATTACK = 0;
    public static final int INTENT_AOE = 1;
    public static final int INTENT_SHIELD = 2;
    public static final int INTENT_ADVANCE = 3;
    public static final int INTENT_HAZARD = 4;

    public static final class HeroDef {
        public final String id;
        public final String nameKey;
        public final String passiveKey;
        public final String ultKey;
        public final int spriteX;
        public final int spriteY;
        public final int maxHp;
        public final int accentArgb;

        public HeroDef(String id, String nameKey, String passiveKey, String ultKey,
                       int spriteX, int spriteY, int maxHp, int accentArgb) {
            this.id = id;
            this.nameKey = nameKey;
            this.passiveKey = passiveKey;
            this.ultKey = ultKey;
            this.spriteX = spriteX;
            this.spriteY = spriteY;
            this.maxHp = maxHp;
            this.accentArgb = accentArgb;
        }
    }

    public static final List<HeroDef> ALL_HEROES;
    public static final String[][] SQUAD_PRESETS = {
            {"hakuto", "sekien", "shadow"},
            {"hakuto", "aoiro", "kaijin"},
            {"sekien", "aoiro", "shadow"},
            {"hakuto", "sekien", "kaijin"},
            {"shadow", "aoiro", "kaijin"}
    };
    public static final String[] SQUAD_PRESET_KEYS = {
            "squad.classic",
            "squad.permafrost_venom",
            "squad.wildfire_blight",
            "squad.astral_furnace",
            "squad.eclipse_roots"
    };

    static {
        List<HeroDef> heroes = new ArrayList<HeroDef>();
        heroes.add(new HeroDef("hakuto", "hero.hakuto", "passive.hakuto", "ult.hakuto", 0, 1, 28, 0xFF73C9FF));
        heroes.add(new HeroDef("sekien", "hero.sekien", "passive.sekien", "ult.sekien", 1, 1, 26, 0xFFFF8C24));
        heroes.add(new HeroDef("shadow", "hero.shadow", "passive.shadow", "ult.shadow", 2, 1, 24, 0xFF9D5EFF));
        heroes.add(new HeroDef("aoiro", "hero.aoiro", "passive.aoiro", "ult.aoiro", 0, 5, 25, 0xFF64BD65));
        heroes.add(new HeroDef("kaijin", "hero.kaijin", "passive.kaijin", "ult.kaijin", 1, 5, 30, 0xFFFFE670));
        ALL_HEROES = Collections.unmodifiableList(heroes);
    }

    public static HeroDef findHeroDef(String id) {
        if (id == null) {
            return null;
        }
        for (HeroDef def : ALL_HEROES) {
            if (def.id.equals(id)) {
                return def;
            }
        }
        return null;
    }

    public static final class Card {
        public final String id;
        public final String nameKey;
        public final String descKey;
        public final Element element;
        public final int cost;
        public final int power;
        public final int range;
        public final int iconCellX;
        public final int iconCellY;
        public final boolean aoe;
        public final boolean allyTarget;
        public final boolean knockback;

        // v2 tactical & deck-building fields
        public final boolean upgraded;
        public final int rarity; // 0=starter, 1=common, 2=rare, 3=epic
        public final int shopCost;
        public final int frostApply;
        public final int burnApply;
        public final int poisonApply;
        public final int rootApply;
        public final int vulnerableApply;
        public final int drawCount;
        public final int energyGain;
        public final int deployStructure; // AstralWorldState.STRUCTURE_*
        public final boolean trueDamage;
        public final boolean teleportCaster;
        public final boolean shatterBonus;
        public final boolean detonatePoison;
        public final int ultBonus;
        public final String heroTag;
        public final boolean exhaust;

        /** v1 backwards-compatible constructor. */
        public Card(String id, String nameKey, Element element, int cost, int power, int range,
                    int iconCellX, int iconCellY, boolean aoe, boolean allyTarget, boolean knockback) {
            this(id, nameKey, nameKey + ".desc", element, cost, power, range, iconCellX, iconCellY,
                    aoe, allyTarget, knockback, false, 0, 20,
                    0, 0, 0, 0, 0, 0, 0, AstralWorldState.STRUCTURE_NONE,
                    false, false, false, false, 0, null, false);
        }

        public Card(String id, String nameKey, String descKey, Element element,
                    int cost, int power, int range, int iconCellX, int iconCellY,
                    boolean aoe, boolean allyTarget, boolean knockback,
                    boolean upgraded, int rarity, int shopCost,
                    int frostApply, int burnApply, int poisonApply, int rootApply, int vulnerableApply,
                    int drawCount, int energyGain, int deployStructure,
                    boolean trueDamage, boolean teleportCaster, boolean shatterBonus, boolean detonatePoison,
                    int ultBonus, String heroTag) {
            this(id, nameKey, descKey, element, cost, power, range, iconCellX, iconCellY,
                    aoe, allyTarget, knockback, upgraded, rarity, shopCost,
                    frostApply, burnApply, poisonApply, rootApply, vulnerableApply,
                    drawCount, energyGain, deployStructure,
                    trueDamage, teleportCaster, shatterBonus, detonatePoison,
                    ultBonus, heroTag, false);
        }

        public Card(String id, String nameKey, String descKey, Element element,
                    int cost, int power, int range, int iconCellX, int iconCellY,
                    boolean aoe, boolean allyTarget, boolean knockback,
                    boolean upgraded, int rarity, int shopCost,
                    int frostApply, int burnApply, int poisonApply, int rootApply, int vulnerableApply,
                    int drawCount, int energyGain, int deployStructure,
                    boolean trueDamage, boolean teleportCaster, boolean shatterBonus, boolean detonatePoison,
                    int ultBonus, String heroTag, boolean exhaust) {
            this.id = id;
            this.nameKey = nameKey;
            this.descKey = descKey;
            this.element = element;
            this.cost = cost;
            this.power = power;
            this.range = range;
            this.iconCellX = iconCellX;
            this.iconCellY = iconCellY;
            this.aoe = aoe;
            this.allyTarget = allyTarget;
            this.knockback = knockback;
            this.upgraded = upgraded;
            this.rarity = rarity;
            this.shopCost = shopCost;
            this.frostApply = frostApply;
            this.burnApply = burnApply;
            this.poisonApply = poisonApply;
            this.rootApply = rootApply;
            this.vulnerableApply = vulnerableApply;
            this.drawCount = drawCount;
            this.energyGain = energyGain;
            this.deployStructure = deployStructure;
            this.trueDamage = trueDamage;
            this.teleportCaster = teleportCaster;
            this.shatterBonus = shatterBonus;
            this.detonatePoison = detonatePoison;
            this.ultBonus = ultBonus;
            this.heroTag = heroTag;
            this.exhaust = exhaust;
        }

        public boolean isStructureCard() {
            return deployStructure != AstralWorldState.STRUCTURE_NONE;
        }

        public Card upgradedCopy() {
            return ExpeditionCards.upgrade(this);
        }
    }

    public static final class Unit {
        public final String id;
        public final String nameKey;
        public final boolean hero;
        public final int spriteX;
        public final int spriteY;
        public int gx, gy;
        public int hp, maxHp, shield;
        public int intentType; // 0=attack, 1=aoe, 2=shield, 3=advance, 4=summon_or_hazard
        public int intentDmg;
        public int intentTargetX, intentTargetY;
        public float flashTimer;

        // v2 status effects & hero/boss mechanics
        public int frostStacks;
        public int frozenTurns;
        public int burnTurns;
        public int poisonStacks;
        public int rootTurns;
        public int vulnerableTurns;
        public boolean phoenixUsed;
        public int ultCharge; // 0..100
        public int bossPhase = 1;

        public Unit(String id, String nameKey, boolean hero, int spriteX, int spriteY,
                    int gx, int gy, int maxHp) {
            this.id = id;
            this.nameKey = nameKey;
            this.hero = hero;
            this.spriteX = spriteX;
            this.spriteY = spriteY;
            this.gx = gx;
            this.gy = gy;
            this.hp = maxHp;
            this.maxHp = maxHp;
        }

        public boolean alive() {
            return hp > 0;
        }

        public void clearCombatStatuses() {
            frostStacks = 0;
            frozenTurns = 0;
            burnTurns = 0;
            poisonStacks = 0;
            rootTurns = 0;
            vulnerableTurns = 0;
            phoenixUsed = false;
        }
    }

    public static final class ConstellationNode {
        public final int index;
        public final int tier; // 0..4
        public final int nx, ny; // normalized screen pos in 480x270 canvas
        public final NodeType type;
        public final int[] next;
        public boolean cleared;

        public ConstellationNode(int index, int tier, int nx, int ny, NodeType type, int[] next) {
            this.index = index;
            this.tier = tier;
            this.nx = nx;
            this.ny = ny;
            this.type = type;
            this.next = next;
        }
    }

    public static final class FloatingText {
        public final int gx, gy;
        public final String text;
        public final int argb;
        public float life;

        public FloatingText(int gx, int gy, String text, int argb, float life) {
            this.gx = gx;
            this.gy = gy;
            this.text = text;
            this.argb = argb;
            this.life = life;
        }
    }

    public static final class ShopItem {
        public enum Kind { CARD, RELIC, HEAL, UPGRADE }

        public final Kind kind;
        public final String labelKey;
        public final int cost;
        public final Card card;
        public final Relic relic;
        public final int iconCellX;
        public final int iconCellY;
        public boolean sold;

        public ShopItem(Kind kind, String labelKey, int cost, Card card, Relic relic,
                        int iconCellX, int iconCellY) {
            this.kind = kind;
            this.labelKey = labelKey;
            this.cost = cost;
            this.card = card;
            this.relic = relic;
            this.iconCellX = iconCellX;
            this.iconCellY = iconCellY;
        }
    }

    public final AstralWorldState world;
    public final List<Unit> units = new ArrayList<Unit>();
    public final List<Card> allCards = new ArrayList<Card>();
    public final List<Card> deck = new ArrayList<Card>();
    public final List<Card> drawPile = new ArrayList<Card>();
    public final List<Card> discardPile = new ArrayList<Card>();
    public final List<Card> hand = new ArrayList<Card>();
    public final List<Relic> activeRelics = new ArrayList<Relic>();
    public final List<ConstellationNode> constellation = new ArrayList<ConstellationNode>();
    public final List<FloatingText> floaters = new ArrayList<FloatingText>();

    // Interactive reward overlay state
    public final List<Card> draftChoices = new ArrayList<Card>();
    public final List<Relic> relicChoices = new ArrayList<Relic>();
    public final List<ShopItem> shopItems = new ArrayList<ShopItem>();
    public RewardOverlay rewardOverlay = RewardOverlay.NONE;
    public boolean pendingCardDraftAfterRelic = false;
    public int activeEventIndex = 0;
    public String eventTitleKey = "event.shrine.title";
    public String eventDescKey = "event.shrine.desc";
    public String eventOpt0Key = "event.shrine.opt0";
    public String eventOpt1Key = "event.shrine.opt1";

    // Squad selection state
    public final String[] activeSquad = new String[]{"hakuto", "sekien", "shadow"};
    public int squadPresetIndex = 0;

    private final Random rng;
    private final int[] turretPowers = new int[AstralWorldState.SIZE * AstralWorldState.SIZE];
    private int enemySummonCounter = 0;
    private Unit resolvingUltimateCaster = null;

    public int turn = 1;
    public int energy = 4;
    public int maxEnergy = 4;
    public int selectedCardIndex = 0;
    public int selectedHeroIndex = 0;
    public boolean moveMode = false;
    public int freeMovesRemaining = 0;
    public int cardsPlayedThisBattle = 0;
    public int currentNodeIndex = 0;
    public int nodesClearedThisRun = 0;
    public int starShards = 25;
    public boolean showingMap = false;
    public boolean victory = false;
    public boolean runVictory = false;
    public boolean defeat = false;
    public int relicBonus = 0;
    public float shakeTimer = 0f;
    public int lastActionX = -1, lastActionY = -1;
    public Element lastActionElement = null;

    public AstralExpeditionGame(AstralWorldState world, long seed) {
        this.world = world;
        this.rng = new Random(seed);
        initCards();
        initConstellation();
        resetDeckForActiveSquad();
        startNode(0);
    }

    private void initCards() {
        allCards.clear();
        allCards.addAll(ExpeditionCards.all());
    }

    private void initConstellation() {
        constellation.clear();
        // 10 nodes across 5 tiers in 480x270 canvas (x = 58, 146, 236, 326, 418)
        constellation.add(new ConstellationNode(0, 0, 58, 152, NodeType.BATTLE, new int[]{1, 2}));
        constellation.add(new ConstellationNode(1, 1, 146, 98, NodeType.BATTLE, new int[]{3, 4}));
        constellation.add(new ConstellationNode(2, 1, 146, 204, NodeType.EVENT, new int[]{4, 5}));
        constellation.add(new ConstellationNode(3, 2, 236, 74, NodeType.ELITE, new int[]{6, 7}));
        constellation.add(new ConstellationNode(4, 2, 236, 152, NodeType.RELIC, new int[]{6, 7, 8}));
        constellation.add(new ConstellationNode(5, 2, 236, 224, NodeType.SHOP, new int[]{7, 8}));
        constellation.add(new ConstellationNode(6, 3, 326, 94, NodeType.REST, new int[]{9}));
        constellation.add(new ConstellationNode(7, 3, 326, 156, NodeType.ELITE, new int[]{9}));
        constellation.add(new ConstellationNode(8, 3, 326, 214, NodeType.EVENT, new int[]{9}));
        constellation.add(new ConstellationNode(9, 4, 418, 152, NodeType.BOSS, new int[]{}));
    }

    private void resetDeckForActiveSquad() {
        deck.clear();
        deck.addAll(ExpeditionCards.createStarterDeck(activeSquad));
    }

    public boolean selectHeroSquad(String h1, String h2, String h3) {
        if (findHeroDef(h1) == null || findHeroDef(h2) == null || findHeroDef(h3) == null) {
            return false;
        }
        if (h1.equals(h2) || h1.equals(h3) || h2.equals(h3)) {
            return false;
        }
        activeSquad[0] = h1;
        activeSquad[1] = h2;
        activeSquad[2] = h3;
        restartRun();
        return true;
    }

    public void toggleSquadPreset() {
        squadPresetIndex = (squadPresetIndex + 1) % SQUAD_PRESETS.length;
        String[] preset = SQUAD_PRESETS[squadPresetIndex];
        selectHeroSquad(preset[0], preset[1], preset[2]);
    }

    public String getSquadPresetKey() {
        return SQUAD_PRESET_KEYS[squadPresetIndex % SQUAD_PRESET_KEYS.length];
    }

    public boolean hasRelic(String relicId) {
        return ExpeditionRelics.containsId(activeRelics, relicId);
    }

    public boolean grantRelic(Relic relic) {
        if (relic == null || hasRelic(relic.id)) {
            return false;
        }
        activeRelics.add(relic);
        if (ExpeditionRelics.STAR_FURNACE.equals(relic.id)) {
            maxEnergy += 1;
            energy = Math.min(maxEnergy, energy + 1);
        }
        return true;
    }

    public void restartRun() {
        relicBonus = 0;
        maxEnergy = 4;
        starShards = 25;
        nodesClearedThisRun = 0;
        cardsPlayedThisBattle = 0;
        runVictory = false;
        victory = false;
        defeat = false;
        pendingCardDraftAfterRelic = false;
        rewardOverlay = RewardOverlay.NONE;
        activeRelics.clear();
        draftChoices.clear();
        relicChoices.clear();
        shopItems.clear();
        for (ConstellationNode n : constellation) {
            n.cleared = false;
        }
        units.clear();
        world.setClearedNodes(0);
        resetDeckForActiveSquad();
        startNode(0);
    }

    public void startNode(int index) {
        if (index < 0 || index >= constellation.size()) {
            return;
        }
        if (defeat || (index == 0 && constellation.get(constellation.size() - 1).cleared)) {
            restartRun();
            return;
        }
        List<Unit> existingHeroes = new ArrayList<Unit>();
        boolean anyLivingHero = false;
        for (Unit u : units) {
            if (u.hero) {
                existingHeroes.add(u);
                if (u.alive()) {
                    anyLivingHero = true;
                }
            }
        }
        if (!existingHeroes.isEmpty() && !anyLivingHero) {
            restartRun();
            return;
        }
        currentNodeIndex = index;
        world.setStage(index);
        showingMap = false;
        victory = false;
        runVictory = false;
        defeat = false;
        moveMode = false;
        rewardOverlay = RewardOverlay.NONE;
        pendingCardDraftAfterRelic = false;
        draftChoices.clear();
        relicChoices.clear();
        shopItems.clear();
        turn = 1;
        energy = maxEnergy;
        cardsPlayedThisBattle = 0;
        freeMovesRemaining = hasRelic(ExpeditionRelics.RIFT_COMPASS) ? 1 : 0;
        enemySummonCounter = 0;
        clearTurrets();
        floaters.clear();
        units.clear();

        ConstellationNode node = constellation.get(index);
        if (node.type == NodeType.REST) {
            world.applyPreset(1);
            clearFactions();
            world.clearStructures();
            world.setStructure(3, 3, AstralWorldState.STRUCTURE_CAMPFIRE);
            restoreOrSpawnHeroes(existingHeroes, false);
            node.cleared = true;
            victory = true;
            recordNodeClear(0);
            hand.clear();
            rewardOverlay = RewardOverlay.REST_CHOICE;
            floaters.add(new FloatingText(3, 3, "SANCTUARY", 0xFFB5EB8D, 2.0f));
            return;
        }
        if (node.type == NodeType.RELIC) {
            world.applyPreset(1);
            clearFactions();
            world.clearStructures();
            world.setStructure(3, 3, AstralWorldState.STRUCTURE_SHRINE);
            restoreOrSpawnHeroes(existingHeroes, false);
            node.cleared = true;
            victory = true;
            recordNodeClear(10);
            hand.clear();
            openRelicPickOverlay();
            floaters.add(new FloatingText(3, 3, "RELIC VAULT", 0xFFFFF0B3, 2.0f));
            return;
        }
        if (node.type == NodeType.SHOP) {
            world.applyPreset(1);
            clearFactions();
            world.clearStructures();
            world.setStructure(3, 3, AstralWorldState.STRUCTURE_CAMPFIRE);
            world.setStructure(4, 3, AstralWorldState.STRUCTURE_SHRINE);
            restoreOrSpawnHeroes(existingHeroes, false);
            node.cleared = true;
            victory = true;
            recordNodeClear(0);
            hand.clear();
            openShopOverlay();
            floaters.add(new FloatingText(3, 3, "STAR ENVOY", 0xFFFFE670, 2.0f));
            return;
        }
        if (node.type == NodeType.EVENT) {
            world.applyPreset(index == 8 ? 5 : 1);
            clearFactions();
            world.clearStructures();
            world.setStructure(3, 3, index == 8 ? AstralWorldState.STRUCTURE_PORTAL : AstralWorldState.STRUCTURE_SHRINE);
            restoreOrSpawnHeroes(existingHeroes, false);
            node.cleared = true;
            victory = true;
            recordNodeClear(5);
            hand.clear();
            openEventOverlay(index);
            return;
        }

        // Combat nodes: BATTLE, ELITE, BOSS
        int preset = selectCombatPreset(node);
        world.applyPreset(preset);
        clearFactions();
        world.clearStructures();
        populateCombatStructures(node);
        restoreOrSpawnHeroes(existingHeroes, true);
        spawnEnemiesForNode(node);
        selectedHeroIndex = findFirstLivingHeroIndex();

        // Prepare persistent deck shuffle & turn 1 draw (6 cards, +1 with Void Prism)
        drawPile.clear();
        discardPile.clear();
        hand.clear();
        drawPile.addAll(deck);
        Collections.shuffle(drawPile, rng);
        int initialDraw = 6 + (hasRelic(ExpeditionRelics.VOID_PRISM) ? 1 : 0);
        drawCards(initialDraw);
        selectedCardIndex = 0;

        rollEnemyIntents();
    }

    private int selectCombatPreset(ConstellationNode node) {
        if (node.type == NodeType.BOSS) {
            return 2; // Caldera
        }
        if (node.index == 0) {
            return 0; // Twin Peaks
        }
        if (node.index == 1) {
            return 3; // Frost Spire
        }
        if (node.index == 3) {
            return 2; // Caldera Elite
        }
        if (node.index == 7) {
            return 4; // v2 Archipelago / Rift Elite
        }
        return node.index % 6;
    }

    private void populateCombatStructures(ConstellationNode node) {
        if (node.index == 0) {
            placeSafeStructure(3, 2, AstralWorldState.STRUCTURE_BRIDGE);
            placeSafeStructure(3, 4, AstralWorldState.STRUCTURE_SHRINE);
        } else if (node.index == 1) {
            placeSafeStructure(2, 4, AstralWorldState.STRUCTURE_CAMPFIRE);
            placeSafeStructure(4, 3, AstralWorldState.STRUCTURE_SPIKES);
        } else if (node.type == NodeType.ELITE && node.index == 3) {
            placeSafeStructure(4, 4, AstralWorldState.STRUCTURE_SPIKES);
            placeSafeStructure(5, 3, AstralWorldState.STRUCTURE_DEN);
        } else if (node.type == NodeType.ELITE) {
            placeSafeStructure(1, 5, AstralWorldState.STRUCTURE_PORTAL);
            placeSafeStructure(5, 1, AstralWorldState.STRUCTURE_PORTAL);
            placeSafeStructure(3, 4, AstralWorldState.STRUCTURE_SPIKES);
        } else if (node.type == NodeType.BOSS) {
            placeSafeStructure(1, 4, AstralWorldState.STRUCTURE_SHRINE);
            placeSafeStructure(4, 2, AstralWorldState.STRUCTURE_SPIKES);
            placeSafeStructure(2, 5, AstralWorldState.STRUCTURE_CAMPFIRE);
        }
    }

    private void placeSafeStructure(int x, int y, int structure) {
        if (AstralWorldState.inBounds(x, y) && world.getTerrain(x, y) != AstralWorldState.VOID) {
            world.setStructure(x, y, structure);
        }
    }

    private void spawnEnemiesForNode(ConstellationNode node) {
        int scale = node.tier * 3;
        if (node.type == NodeType.BOSS) {
            Unit boss = new Unit("boss", "map.boss", false, 6, 1, 5, 4, 68);
            boss.bossPhase = 1;
            units.add(boss);
            units.add(new Unit("magma_golem", "enemy.magma_golem", false, 3, 5, 6, 2, 24));
            units.add(new Unit("rift_stalker", "enemy.rift_stalker", false, 5, 1, 4, 6, 20));
        } else if (node.type == NodeType.ELITE) {
            if (node.index == 3) {
                units.add(new Unit("magma_golem", "enemy.magma_golem", false, 3, 5, 5, 3, 30 + scale));
                units.add(new Unit("corrupted_wolf", "enemy.corrupted_wolf", false, 2, 5, 4, 5, 18 + scale));
                units.add(new Unit("ember_brute", "enemy.ember_brute", false, 3, 1, 6, 2, 22 + scale));
            } else {
                units.add(new Unit("magma_golem", "enemy.magma_golem", false, 3, 5, 5, 4, 34 + scale));
                units.add(new Unit("rift_stalker", "enemy.rift_stalker", false, 5, 1, 6, 2, 22 + scale));
                units.add(new Unit("frost_sentinel", "enemy.frost_sentinel", false, 4, 1, 4, 6, 24 + scale));
            }
        } else if (node.index == 1) {
            units.add(new Unit("frost_sentinel", "enemy.frost_sentinel", false, 4, 1, 5, 2, 19 + scale));
            units.add(new Unit("corrupted_wolf", "enemy.corrupted_wolf", false, 2, 5, 6, 4, 15 + scale));
            units.add(new Unit("ember_brute", "enemy.ember_brute", false, 3, 1, 4, 6, 18 + scale));
        } else {
            // Node 0 start skirmish: 3 iconic enemies
            units.add(new Unit("ember_brute", "enemy.ember_brute", false, 3, 1, 5, 2, 16 + scale));
            units.add(new Unit("frost_sentinel", "enemy.frost_sentinel", false, 4, 1, 6, 4, 18 + scale));
            units.add(new Unit("rift_stalker", "enemy.rift_stalker", false, 5, 1, 4, 6, 14 + scale));
        }
    }

    private void restoreOrSpawnHeroes(List<Unit> existingHeroes, boolean startOfCombat) {
        if (existingHeroes.isEmpty()) {
            spawnHeroes();
        } else {
            int[][] spawns = {{1, 3}, {2, 5}, {2, 2}};
            for (int i = 0; i < existingHeroes.size(); i++) {
                Unit h = existingHeroes.get(i);
                int[] sp = spawns[i % spawns.length];
                h.gx = sp[0];
                h.gy = sp[1];
                h.clearCombatStatuses();
                units.add(h);
            }
        }
        if (startOfCombat) {
            boolean hasThorn = hasRelic(ExpeditionRelics.THORN_CROWN);
            boolean hasEmberWatch = hasRelic(ExpeditionRelics.EMBER_WATCH);
            for (Unit u : units) {
                if (u.hero && u.alive()) {
                    if (hasThorn) {
                        u.shield += 4;
                    }
                    if (hasEmberWatch) {
                        u.ultCharge = Math.min(100, u.ultCharge + 15);
                    }
                }
            }
        }
    }

    private void clearFactions() {
        for (int y = 0; y < AstralWorldState.SIZE; y++) {
            for (int x = 0; x < AstralWorldState.SIZE; x++) {
                world.setFaction(x, y, AstralWorldState.FACTION_NONE);
            }
        }
    }

    private void clearTurrets() {
        for (int i = 0; i < turretPowers.length; i++) {
            turretPowers[i] = 0;
        }
    }

    private void spawnHeroes() {
        int[][] spawns = {{1, 3}, {2, 5}, {2, 2}};
        for (int i = 0; i < activeSquad.length; i++) {
            HeroDef def = findHeroDef(activeSquad[i]);
            if (def == null) {
                def = ALL_HEROES.get(i % ALL_HEROES.size());
            }
            int[] sp = spawns[i % spawns.length];
            units.add(new Unit(def.id, def.nameKey, true, def.spriteX, def.spriteY, sp[0], sp[1], def.maxHp));
        }
    }

    private void drawCards(int count) {
        int maxHand = 8;
        for (int i = 0; i < count && hand.size() < maxHand; i++) {
            if (drawPile.isEmpty()) {
                if (discardPile.isEmpty()) {
                    break;
                }
                drawPile.addAll(discardPile);
                discardPile.clear();
                Collections.shuffle(drawPile, rng);
            }
            hand.add(drawPile.remove(drawPile.size() - 1));
        }
        if (selectedCardIndex >= hand.size()) {
            selectedCardIndex = Math.max(0, hand.size() - 1);
        }
    }

    public int getDrawPileSize() {
        return drawPile.size();
    }

    public int getDiscardPileSize() {
        return discardPile.size();
    }

    public int getDeckSize() {
        return deck.size();
    }

    public void addCardToDeck(Card card) {
        if (card != null) {
            deck.add(card);
        }
    }

    public boolean upgradeCardInDeck(int deckIndex) {
        if (deckIndex < 0 || deckIndex >= deck.size()) {
            return false;
        }
        Card c = deck.get(deckIndex);
        if (c.upgraded) {
            return false;
        }
        deck.set(deckIndex, c.upgradedCopy());
        return true;
    }

    public int countUpgradeableCardsInDeck() {
        int n = 0;
        for (Card c : deck) {
            if (!c.upgraded) {
                n++;
            }
        }
        return n;
    }

    private boolean upgradeBestCardInDeck() {
        int bestIdx = -1;
        int bestRarity = -1;
        for (int i = 0; i < deck.size(); i++) {
            Card c = deck.get(i);
            if (!c.upgraded && c.rarity > bestRarity) {
                bestRarity = c.rarity;
                bestIdx = i;
            }
        }
        return bestIdx >= 0 && upgradeCardInDeck(bestIdx);
    }

    public Card getSelectedCard() {
        if (selectedCardIndex < 0 || selectedCardIndex >= hand.size()) {
            return null;
        }
        return hand.get(selectedCardIndex);
    }

    public void selectCard(int idx) {
        if (idx >= 0 && idx < hand.size()) {
            selectedCardIndex = idx;
            moveMode = false;
        }
    }

    public Unit getSelectedHero() {
        if (selectedHeroIndex >= 0 && selectedHeroIndex < units.size()) {
            Unit u = units.get(selectedHeroIndex);
            if (u.hero && u.alive()) {
                return u;
            }
        }
        int idx = findFirstLivingHeroIndex();
        if (idx >= 0) {
            selectedHeroIndex = idx;
            return units.get(idx);
        }
        return null;
    }

    public boolean selectHero(int index) {
        if (index >= 0 && index < units.size()) {
            Unit u = units.get(index);
            if (u.hero && u.alive()) {
                selectedHeroIndex = index;
                return true;
            }
        }
        return false;
    }

    public boolean selectHeroAt(int gx, int gy) {
        for (int i = 0; i < units.size(); i++) {
            Unit u = units.get(i);
            if (u.hero && u.alive() && u.gx == gx && u.gy == gy) {
                if (selectedHeroIndex == i) {
                    moveMode = !moveMode;
                } else {
                    selectedHeroIndex = i;
                    moveMode = true;
                }
                return true;
            }
        }
        return false;
    }

    public void toggleMoveMode() {
        if (getSelectedHero() == null) {
            moveMode = false;
            return;
        }
        moveMode = !moveMode;
    }

    public int getMoveCost() {
        return freeMovesRemaining > 0 ? 0 : 1;
    }

    public int getHeroMoveRange() {
        return 2 + (hasRelic(ExpeditionRelics.SKY_PLUME) ? 1 : 0);
    }

    /**
     * Returns all tiles reachable by the currently selected living hero for manual movement.
     */
    public List<int[]> getReachableMoveTiles() {
        List<int[]> result = new ArrayList<int[]>();
        if (showingMap || victory || defeat || rewardOverlay != RewardOverlay.NONE) {
            return result;
        }
        Unit hero = getSelectedHero();
        if (hero == null || hero.rootTurns > 0 || hero.frozenTurns > 0) {
            return result;
        }
        if (energy < getMoveCost()) {
            return result;
        }
        int maxRange = getHeroMoveRange();
        int size = AstralWorldState.SIZE;
        boolean[][] visited = new boolean[size][size];
        Queue<int[]> queue = new ArrayDeque<int[]>();
        queue.add(new int[]{hero.gx, hero.gy, 0});
        visited[hero.gy][hero.gx] = true;
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

        while (!queue.isEmpty()) {
            int[] cur = queue.poll();
            int cx = cur[0];
            int cy = cur[1];
            int dist = cur[2];
            if (dist >= maxRange) {
                continue;
            }
            int curH = world.getHeight(cx, cy);
            boolean curBridge = world.getStructure(cx, cy) == AstralWorldState.STRUCTURE_BRIDGE;
            for (int[] d : dirs) {
                int nx = cx + d[0];
                int ny = cy + d[1];
                if (!AstralWorldState.inBounds(nx, ny) || visited[ny][nx]) {
                    continue;
                }
                if (world.getTerrain(nx, ny) == AstralWorldState.VOID) {
                    continue;
                }
                if (world.getStructure(nx, ny) == AstralWorldState.STRUCTURE_TOWER) {
                    continue;
                }
                // Cannot step onto or through living enemies
                if (unitAt(nx, ny, false) != null) {
                    continue;
                }
                int nextH = world.getHeight(nx, ny);
                boolean nextBridge = world.getStructure(nx, ny) == AstralWorldState.STRUCTURE_BRIDGE;
                if ((nextH - curH) > 1 && !curBridge && !nextBridge) {
                    continue;
                }
                visited[ny][nx] = true;
                queue.add(new int[]{nx, ny, dist + 1});
                // Cannot finish movement on an occupied ally tile
                if (unitAt(nx, ny, true) == null) {
                    result.add(new int[]{nx, ny});
                }
            }
        }
        return result;
    }

    public boolean canMoveSelectedHeroTo(int gx, int gy) {
        for (int[] tile : getReachableMoveTiles()) {
            if (tile[0] == gx && tile[1] == gy) {
                return true;
            }
        }
        return false;
    }

    public boolean moveSelectedHeroTo(int gx, int gy) {
        if (!canMoveSelectedHeroTo(gx, gy)) {
            return false;
        }
        Unit hero = getSelectedHero();
        if (hero == null) {
            return false;
        }
        if (freeMovesRemaining > 0) {
            freeMovesRemaining--;
            floaters.add(new FloatingText(gx, gy, "FREE STEP", 0xFFB88CFF, 1.2f));
        } else {
            energy -= 1;
        }
        hero.gx = gx;
        hero.gy = gy;
        moveMode = false;
        applyStepTileEffects(hero);
        checkOutcome();
        return true;
    }

    private void applyStepTileEffects(Unit unit) {
        int structure = world.getStructure(unit.gx, unit.gy);
        if (structure == AstralWorldState.STRUCTURE_SPIKES) {
            dealDamage(unit, 4, 0xFFFF6B57, false, null);
            floaters.add(new FloatingText(unit.gx, unit.gy, "SPIKES -4", 0xFFFF6B57, 1.4f));
        } else if (structure == AstralWorldState.STRUCTURE_CAMPFIRE && unit.hero && unit.alive()) {
            unit.hp = Math.min(unit.maxHp, unit.hp + 4);
            unit.frostStacks = 0;
            floaters.add(new FloatingText(unit.gx, unit.gy, "+4 HP", 0xFFB5EB8D, 1.4f));
        } else if (structure == AstralWorldState.STRUCTURE_SHRINE && unit.hero && unit.alive()) {
            addUltCharge(unit, 15);
            unit.shield += 3;
            world.setStructure(unit.gx, unit.gy, AstralWorldState.STRUCTURE_NONE);
            floaters.add(new FloatingText(unit.gx, unit.gy, "SHRINE!", 0xFFFFF0B3, 1.6f));
        } else if (structure == AstralWorldState.STRUCTURE_PORTAL && unit.alive()) {
            int[] linked = findOtherPortal(unit.gx, unit.gy);
            if (linked != null && unitAt(linked[0], linked[1], true) == null && unitAt(linked[0], linked[1], false) == null) {
                unit.gx = linked[0];
                unit.gy = linked[1];
                floaters.add(new FloatingText(unit.gx, unit.gy, "WARP!", 0xFFE2C4FF, 1.5f));
            }
        }
        if (unit.alive() && world.getTerrain(unit.gx, unit.gy) == AstralWorldState.FIRE) {
            dealDamage(unit, 2, 0xFFFF8C24, false, null);
        }
    }

    private int[] findOtherPortal(int fromX, int fromY) {
        for (int y = 0; y < AstralWorldState.SIZE; y++) {
            for (int x = 0; x < AstralWorldState.SIZE; x++) {
                if ((x != fromX || y != fromY) && world.getStructure(x, y) == AstralWorldState.STRUCTURE_PORTAL) {
                    return new int[]{x, y};
                }
            }
        }
        return null;
    }

    /**
     * Unified board click handler for v2 UI: moves only when moveMode is active,
     * otherwise selects heroes or plays the selected card.
     */
    public boolean handleTileClick(int gx, int gy) {
        if (showingMap || victory || defeat || rewardOverlay != RewardOverlay.NONE) {
            return false;
        }
        if (moveMode) {
            if (canMoveSelectedHeroTo(gx, gy)) {
                return moveSelectedHeroTo(gx, gy);
            }
            if (selectHeroAt(gx, gy)) {
                return true;
            }
            moveMode = false;
            return playSelectedCardAt(gx, gy);
        }
        Card selected = getSelectedCard();
        Unit clickedHero = unitAt(gx, gy, true);
        if (clickedHero != null) {
            if (selected != null && selected.allyTarget && canTarget(gx, gy)) {
                return playSelectedCardAt(gx, gy);
            }
            return selectHeroAt(gx, gy);
        }
        if (canTarget(gx, gy)) {
            return playSelectedCardAt(gx, gy);
        }
        return false;
    }

    public boolean canCastSelectedHeroUltimate() {
        if (showingMap || victory || defeat || rewardOverlay != RewardOverlay.NONE) {
            return false;
        }
        Unit hero = getSelectedHero();
        return hero != null && hero.alive() && hero.frozenTurns <= 0 && hero.ultCharge >= 100;
    }

    public boolean castSelectedHeroUltimate() {
        Unit target = findStrongestLivingEnemy();
        int tx = target != null ? target.gx : 4;
        int ty = target != null ? target.gy : 4;
        return activateSelectedHeroUltimate(tx, ty);
    }

    public boolean activateSelectedHeroUltimate(int gx, int gy) {
        if (!canCastSelectedHeroUltimate()) {
            return false;
        }
        Unit hero = getSelectedHero();
        hero.ultCharge = 0;
        shakeTimer = 0.38f;
        lastActionX = gx;
        lastActionY = gy;
        resolvingUltimateCaster = hero;
        try {

        if ("hakuto".equals(hero.id)) {
            // Frost Nova: global chill + 2 Frost stacks + shield all allies
            lastActionElement = Element.FROST;
            floaters.add(new FloatingText(hero.gx, hero.gy, "FROST NOVA!", 0xFF73C9FF, 2.0f));
            for (Unit u : units) {
                if (!u.alive()) {
                    continue;
                }
                if (u.hero) {
                    u.shield += 6;
                    floaters.add(new FloatingText(u.gx, u.gy, "+6 SHD", 0xFF73C9FF, 1.4f));
                } else {
                    int bonus = applyElementToTile(u.gx, u.gy, Element.FROST, hero);
                    dealDamage(u, 7 + relicBonus + bonus, 0xFF73C9FF, false, hero);
                    if (u.alive()) {
                        int stacks = 2 + (hasRelic(ExpeditionRelics.FROST_MIRROR) ? 1 : 0);
                        applyFrostStacks(u, stacks);
                    }
                }
            }
        } else if ("sekien".equals(hero.id)) {
            // Solar Flare: huge AoE + ignites terrain + 3 Burn
            lastActionElement = Element.FIRE;
            Unit focus = unitAt(gx, gy, false);
            if (focus == null) {
                focus = findStrongestLivingEnemy();
            }
            int cx = focus != null ? focus.gx : gx;
            int cy = focus != null ? focus.gy : gy;
            floaters.add(new FloatingText(cx, cy, "SOLAR FLARE!", 0xFFFFE670, 2.0f));
            for (int y = 0; y < AstralWorldState.SIZE; y++) {
                for (int x = 0; x < AstralWorldState.SIZE; x++) {
                    if (Math.abs(x - cx) + Math.abs(y - cy) <= 2 && world.getTerrain(x, y) != AstralWorldState.VOID) {
                        int bonus = applyElementToTile(x, y, Element.FIRE, hero);
                        Unit e = unitAt(x, y, false);
                        if (e != null) {
                            dealDamage(e, 14 + relicBonus + bonus, 0xFFFF8C24, false, hero);
                            if (e.alive()) {
                                e.burnTurns += 3;
                            }
                        }
                    }
                }
            }
        } else if ("shadow".equals(hero.id)) {
            // Phantom Eclipse: teleports behind strongest/target enemy for massive strike + Vulnerable
            lastActionElement = Element.VOID;
            Unit focus = unitAt(gx, gy, false);
            if (focus == null) {
                focus = findStrongestLivingEnemy();
            }
            if (focus != null) {
                teleportAdjacentTo(hero, focus.gx, focus.gy, true);
                floaters.add(new FloatingText(focus.gx, focus.gy, "ECLIPSE!", 0xFFE2C4FF, 2.0f));
                int raw = Math.round((16 + relicBonus) * 1.35f);
                dealDamage(focus, raw, 0xFFB88CFF, false, hero);
                if (focus.alive()) {
                    focus.vulnerableTurns += 2;
                    floaters.add(new FloatingText(focus.gx, focus.gy, "VULN x2", 0xFFE2C4FF, 1.5f));
                }
            }
        } else if ("aoiro".equals(hero.id)) {
            // Starroot Overgrowth: roots & poisons all enemies, spawns healing forests
            lastActionElement = Element.LIFE;
            floaters.add(new FloatingText(hero.gx, hero.gy, "OVERGROWTH!", 0xFF8BE85E, 2.0f));
            for (Unit u : units) {
                if (!u.alive()) {
                    continue;
                }
                if (u.hero) {
                    u.hp = Math.min(u.maxHp, u.hp + 5);
                    if (world.getTerrain(u.gx, u.gy) != AstralWorldState.VOID
                            && world.getTerrain(u.gx, u.gy) != AstralWorldState.TREE_NODE) {
                        world.setTerrain(u.gx, u.gy, AstralWorldState.FOREST);
                    }
                    floaters.add(new FloatingText(u.gx, u.gy, "+5 HP", 0xFFB5EB8D, 1.5f));
                } else {
                    dealDamage(u, 6 + relicBonus, 0xFF8BE85E, false, hero);
                    if (u.alive()) {
                        u.poisonStacks += 4;
                        u.rootTurns = Math.max(u.rootTurns, 2);
                        floaters.add(new FloatingText(u.gx, u.gy, "ROOT+PSN", 0xFF8BE85E, 1.5f));
                    }
                }
            }
        } else if ("kaijin".equals(hero.id)) {
            // Ashen Severance: true damage piercing shield + creates Ruin fissures + 1 AP
            lastActionElement = Element.VOID;
            Unit focus = unitAt(gx, gy, false);
            if (focus == null) {
                focus = findStrongestLivingEnemy();
            }
            int cx = focus != null ? focus.gx : gx;
            int cy = focus != null ? focus.gy : gy;
            floaters.add(new FloatingText(cx, cy, "SEVERANCE!", 0xFFFFE670, 2.0f));
            int[][] pattern = {{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}};
            for (int[] d : pattern) {
                int nx = cx + d[0];
                int ny = cy + d[1];
                if (!AstralWorldState.inBounds(nx, ny) || world.getTerrain(nx, ny) == AstralWorldState.VOID) {
                    continue;
                }
                if (world.getTerrain(nx, ny) != AstralWorldState.TREE_NODE) {
                    world.setTerrain(nx, ny, AstralWorldState.RUIN);
                }
                Unit e = unitAt(nx, ny, false);
                if (e != null) {
                    dealDamage(e, 15 + relicBonus, 0xFFFFE670, true, hero);
                }
            }
            energy += 1;
        }

        } finally {
            resolvingUltimateCaster = null;
        }

        checkBossPhaseTransition();
        checkOutcome();
        return true;
    }

    public int effectiveCardRange(Card card) {
        if (card == null) {
            return 0;
        }
        return card.range + (hasRelic(ExpeditionRelics.SKY_PLUME) ? 1 : 0);
    }

    public boolean canTarget(int gx, int gy) {
        if (showingMap || victory || defeat || rewardOverlay != RewardOverlay.NONE) {
            return false;
        }
        Card c = getSelectedCard();
        if (c == null || c.cost > energy || !AstralWorldState.inBounds(gx, gy)) {
            return false;
        }
        if (world.getTerrain(gx, gy) == AstralWorldState.VOID) {
            return false;
        }
        if (c.allyTarget) {
            return unitAt(gx, gy, true) != null;
        }
        if (c.deployStructure == AstralWorldState.STRUCTURE_TOWER) {
            if (unitAt(gx, gy, true) != null || unitAt(gx, gy, false) != null) {
                return false;
            }
        }
        int range = effectiveCardRange(c);
        for (Unit u : units) {
            if (u.hero && u.alive()) {
                int dist = Math.abs(u.gx - gx) + Math.abs(u.gy - gy);
                if (dist <= range) {
                    return true;
                }
            }
        }
        return false;
    }

    public boolean playSelectedCardAt(int gx, int gy) {
        if (!canTarget(gx, gy)) {
            return false;
        }
        Card card = hand.get(selectedCardIndex);
        Unit caster = pickCasterHero(card, gx, gy);

        energy -= card.cost;
        hand.remove(selectedCardIndex);
        if (selectedCardIndex >= hand.size()) {
            selectedCardIndex = Math.max(0, hand.size() - 1);
        }

        lastActionX = gx;
        lastActionY = gy;
        lastActionElement = card.element;
        shakeTimer = card.aoe || card.power >= 10 ? 0.22f : 0.12f;
        cardsPlayedThisBattle++;

        // Ultimate charge from casting (+20 to caster, +6 to party allies)
        if (caster != null) {
            addUltCharge(caster, 20);
        }
        for (Unit u : units) {
            if (u.hero && u.alive() && u != caster) {
                addUltCharge(u, 6);
            }
        }

        // Kaijin Passive: Ashen Echo — every 3rd card refunds +1 AP & +4 shield
        if (cardsPlayedThisBattle % 3 == 0) {
            Unit kaijin = findLivingHeroById("kaijin");
            if (kaijin != null) {
                energy += 1;
                kaijin.shield += 4;
                floaters.add(new FloatingText(kaijin.gx, kaijin.gy, "ECHO +1AP", 0xFFFFE670, 1.6f));
            }
        }

        if (card.isStructureCard()) {
            resolveStructureCard(card, gx, gy, caster);
        } else if (card.allyTarget) {
            resolveAllyCard(card, gx, gy);
        } else {
            resolveOffensiveCard(card, gx, gy, caster);
        }

        if (card.energyGain > 0) {
            energy += card.energyGain;
            floaters.add(new FloatingText(gx, gy, "+" + card.energyGain + " AP", 0xFF43CBE0, 1.4f));
        }
        if (card.drawCount > 0) {
            drawCards(card.drawCount);
        }
        if (!card.exhaust) {
            discardPile.add(card);
        } else {
            floaters.add(new FloatingText(gx, gy, "EXHAUST", 0xFFE2C4FF, 1.2f));
        }

        checkBossPhaseTransition();
        checkOutcome();
        return true;
    }

    private void resolveStructureCard(Card card, int gx, int gy, Unit caster) {
        world.setStructure(gx, gy, card.deployStructure);
        if (card.deployStructure == AstralWorldState.STRUCTURE_CAMPFIRE) {
            floaters.add(new FloatingText(gx, gy, "CAMPFIRE!", 0xFFFF8C24, 1.5f));
            for (Unit u : units) {
                if (u.hero && u.alive() && (Math.abs(u.gx - gx) + Math.abs(u.gy - gy)) <= 1) {
                    u.hp = Math.min(u.maxHp, u.hp + card.power);
                    u.frostStacks = 0;
                    floaters.add(new FloatingText(u.gx, u.gy, "+" + card.power + " HP", 0xFFB5EB8D, 1.4f));
                }
            }
        } else if (card.deployStructure == AstralWorldState.STRUCTURE_SPIKES) {
            floaters.add(new FloatingText(gx, gy, "SPIKES!", 0xFFFFF0B3, 1.4f));
            Unit enemy = unitAt(gx, gy, false);
            if (enemy != null) {
                dealDamage(enemy, card.power + relicBonus, 0xFFFF8C24, false, caster);
            }
        } else if (card.deployStructure == AstralWorldState.STRUCTURE_TOWER) {
            turretPowers[gy * AstralWorldState.SIZE + gx] = card.power;
            floaters.add(new FloatingText(gx, gy, "TURRET!", 0xFF43CBE0, 1.6f));
            Unit target = findNearestEnemy(gx, gy);
            if (target != null) {
                dealDamage(target, card.power + relicBonus, 0xFF43CBE0, false, caster);
            }
        }
    }

    private void resolveAllyCard(Card card, int gx, int gy) {
        Unit ally = unitAt(gx, gy, true);
        if (ally == null) {
            return;
        }
        if (card.element == Element.FROST || card.element == Element.VOID) {
            ally.shield += card.power;
            floaters.add(new FloatingText(gx, gy, "+" + card.power + " SHD", 0xFF73C9FF, 1.5f));
        } else if (card.element == Element.LIFE) {
            ally.hp = Math.min(ally.maxHp, ally.hp + card.power);
            ally.burnTurns = 0;
            ally.poisonStacks = 0;
            floaters.add(new FloatingText(gx, gy, "+" + card.power + " HP", 0xFFB5EB8D, 1.5f));
        } else {
            ally.hp = Math.min(ally.maxHp, ally.hp + card.power);
            floaters.add(new FloatingText(gx, gy, "SURGE!", 0xFF43CBE0, 1.5f));
        }
        if (card.ultBonus > 0) {
            addUltCharge(ally, card.ultBonus);
        }
    }

    private void resolveOffensiveCard(Card card, int gx, int gy, Unit caster) {
        List<int[]> cells = new ArrayList<int[]>();
        cells.add(new int[]{gx, gy});
        if (card.aoe) {
            int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
            for (int[] d : dirs) {
                int nx = gx + d[0];
                int ny = gy + d[1];
                if (AstralWorldState.inBounds(nx, ny)) {
                    cells.add(new int[]{nx, ny});
                }
            }
        }

        boolean hakutoAlive = isHeroAlive("hakuto");
        boolean sekienAlive = isHeroAlive("sekien");
        boolean shadowAlive = isHeroAlive("shadow");
        boolean aoiroAlive = isHeroAlive("aoiro");
        boolean hasFrostMirror = hasRelic(ExpeditionRelics.FROST_MIRROR);
        boolean hasPhoenixAsh = hasRelic(ExpeditionRelics.PHOENIX_ASH);
        boolean hasHighLens = hasRelic(ExpeditionRelics.HIGHGROUND_LENS);

        Set<Unit> hitUnits = new HashSet<Unit>();
        for (int[] pos : cells) {
            int px = pos[0];
            int py = pos[1];
            int reactionBonus = applyElementToTile(px, py, card.element, caster);
            if (card.rootApply > 0 && world.getTerrain(px, py) != AstralWorldState.VOID
                    && world.getTerrain(px, py) != AstralWorldState.TREE_NODE) {
                world.setTerrain(px, py, AstralWorldState.FOREST);
            }
            Unit target = unitAt(px, py, false);
            if (target != null && hitUnits.add(target)) {
                int dmg = card.power + relicBonus + reactionBonus;

                // High Ground / Low Ground elevation modifier
                int elevDiff = caster != null
                        ? (world.getHeight(caster.gx, caster.gy) - world.getHeight(target.gx, target.gy))
                        : 0;
                if (elevDiff > 0) {
                    float mult = hasHighLens ? 1.45f : 1.25f;
                    dmg = Math.round(dmg * mult);
                    floaters.add(new FloatingText(target.gx, target.gy,
                            hasHighLens ? "HIGH +45%" : "HIGH +25%", 0xFFFFF0B3, 1.3f));
                } else if (elevDiff < 0) {
                    dmg = Math.max(1, Math.round(dmg * 0.90f));
                }

                // Shadow Passive: Backstab / Flank (+35% dmg from behind, flank, or high ground)
                if (caster != null && shadowAlive
                        && ("shadow".equals(caster.id) || "shadow".equals(card.heroTag))) {
                    boolean flanked = caster.gx >= target.gx || elevDiff > 0 || hasOtherAllyAdjacent(target, caster);
                    if (flanked) {
                        dmg = Math.round(dmg * 1.35f);
                        floaters.add(new FloatingText(target.gx, target.gy, "FLANK +35%", 0xFFE2C4FF, 1.3f));
                    }
                }

                // Phoenix Ash relic: +3 dmg vs Burning or standing on Fire
                if (hasPhoenixAsh && (target.burnTurns > 0 || world.getTerrain(target.gx, target.gy) == AstralWorldState.FIRE)) {
                    dmg += 3;
                }

                // Shatter bonus vs Frozen (or Vulnerable on shatter cards)
                if (target.frozenTurns > 0) {
                    int shatterExtra = card.shatterBonus ? (card.upgraded ? 12 : 8) : 6;
                    dmg += shatterExtra;
                    floaters.add(new FloatingText(target.gx, target.gy, "SHATTER +" + shatterExtra, 0xFFB5FFFF, 1.4f));
                } else if (card.shatterBonus && target.vulnerableTurns > 0) {
                    dmg += card.upgraded ? 10 : 6;
                }

                // Vulnerable multiplier (+35%)
                if (target.vulnerableTurns > 0) {
                    dmg = Math.round(dmg * 1.35f);
                }

                dealDamage(target, dmg, elementDamageColor(card.element), card.trueDamage, caster);

                if (target.alive()) {
                    // Frost stacks -> Freeze at 3
                    int frost = card.frostApply;
                    if (card.element == Element.FROST && frost == 0 && hakutoAlive) {
                        frost = 1;
                    }
                    if (card.element == Element.FROST && hasFrostMirror) {
                        frost += 1;
                    }
                    if (frost > 0) {
                        applyFrostStacks(target, frost);
                    }

                    // Burn stacks (Sekien passive ensures Fire applies Burn)
                    int burn = card.burnApply;
                    if (card.element == Element.FIRE && burn == 0 && sekienAlive) {
                        burn = 1;
                    }
                    if (burn > 0) {
                        target.burnTurns += burn;
                    }

                    // Poison stacks (Aoiro passive empowers Poison/Life hits)
                    int poison = card.poisonApply;
                    if (aoiroAlive && (card.poisonApply > 0 || card.element == Element.LIFE)) {
                        poison += (card.poisonApply > 0 ? 1 : 2);
                    }
                    if (poison > 0) {
                        target.poisonStacks += poison;
                    }

                    // Immediate poison bloom detonation
                    if (card.detonatePoison && target.poisonStacks > 0) {
                        int bloom = target.poisonStacks;
                        dealDamage(target, bloom, 0xFF8BE85E, true, caster);
                        floaters.add(new FloatingText(target.gx, target.gy, "BLOOM -" + bloom, 0xFF8BE85E, 1.5f));
                    }

                    // Vine Root (Aoiro passive roots on Forest tiles)
                    int root = card.rootApply;
                    if (aoiroAlive && root == 0 && world.getTerrain(target.gx, target.gy) == AstralWorldState.FOREST) {
                        root = 1;
                    }
                    if (root > 0 && target.alive()) {
                        target.rootTurns = Math.max(target.rootTurns, root);
                        floaters.add(new FloatingText(target.gx, target.gy, "ROOT", 0xFF64BD65, 1.3f));
                    }

                    // Vulnerable
                    if (card.vulnerableApply > 0 && target.alive()) {
                        target.vulnerableTurns += card.vulnerableApply;
                        floaters.add(new FloatingText(target.gx, target.gy, "VULN", 0xFFE2C4FF, 1.3f));
                    }

                    // Knockback
                    if (card.knockback && target.alive()) {
                        int originX = (card.aoe && (target.gx != gx || target.gy != gy))
                                ? gx : (caster != null ? caster.gx : gx);
                        int originY = (card.aoe && (target.gx != gx || target.gy != gy))
                                ? gy : (caster != null ? caster.gy : gy);
                        knockbackUnit(target, originX, originY, caster);
                    }
                }
            }
        }

        // Rift Step teleport caster behind/adjacent to target tile
        if (card.teleportCaster && caster != null && caster.alive()) {
            if (teleportAdjacentTo(caster, gx, gy, true)) {
                applyStepTileEffects(caster);
            }
        }
    }

    private void applyFrostStacks(Unit target, int stacks) {
        if (target == null || !target.alive() || stacks <= 0) {
            return;
        }
        target.frostStacks += stacks;
        if (target.frostStacks >= 3) {
            target.frostStacks = 0;
            target.frozenTurns = Math.max(target.frozenTurns, 1);
            floaters.add(new FloatingText(target.gx, target.gy, "FROZEN!", 0xFF73C9FF, 1.8f));
        } else {
            floaters.add(new FloatingText(target.gx, target.gy, "FROST " + target.frostStacks + "/3", 0xFF73C9FF, 1.2f));
        }
    }

    private boolean teleportAdjacentTo(Unit mover, int tx, int ty, boolean preferFlank) {
        int[][] dirs = preferFlank
                ? new int[][]{{1, 0}, {0, -1}, {0, 1}, {-1, 0}}
                : new int[][]{{-1, 0}, {0, 1}, {0, -1}, {1, 0}};
        for (int[] d : dirs) {
            int nx = tx + d[0];
            int ny = ty + d[1];
            if (!AstralWorldState.inBounds(nx, ny)) {
                continue;
            }
            if (world.getTerrain(nx, ny) == AstralWorldState.VOID
                    || world.getStructure(nx, ny) == AstralWorldState.STRUCTURE_TOWER) {
                continue;
            }
            if (unitAt(nx, ny, true) == null && unitAt(nx, ny, false) == null) {
                mover.gx = nx;
                mover.gy = ny;
                return true;
            }
        }
        return false;
    }

    private int applyElementToTile(int x, int y, Element el, Unit caster) {
        int cur = world.getTerrain(x, y);
        if (el == Element.FIRE) {
            if (cur == AstralWorldState.SNOW || cur == AstralWorldState.ICE) {
                world.setTerrain(x, y, AstralWorldState.WATER);
                floaters.add(new FloatingText(x, y, "MELT", 0xFF43CBE0, 1.4f));
                onElementalReaction(x, y, caster);
                return 3;
            }
            if (cur == AstralWorldState.WATER) {
                world.setTerrain(x, y, AstralWorldState.STEAM);
                floaters.add(new FloatingText(x, y, "STEAM!", 0xFFE6F7FF, 1.4f));
                onElementalReaction(x, y, caster);
                return 5;
            }
            if (cur == AstralWorldState.FOREST) {
                world.setTerrain(x, y, AstralWorldState.FIRE);
                spreadWildfire(x, y, caster);
                floaters.add(new FloatingText(x, y, "WILDFIRE!", 0xFFFFE670, 1.6f));
                onElementalReaction(x, y, caster);
                return 6;
            }
            if (cur != AstralWorldState.VOID && cur != AstralWorldState.TREE_NODE) {
                world.setTerrain(x, y, AstralWorldState.FIRE);
            }
        } else if (el == Element.FROST) {
            if (cur == AstralWorldState.WATER || cur == AstralWorldState.STEAM) {
                world.setTerrain(x, y, AstralWorldState.ICE);
                floaters.add(new FloatingText(x, y, "FREEZE!", 0xFFE6F7FF, 1.5f));
                onElementalReaction(x, y, caster);
                return 4;
            }
            if (cur == AstralWorldState.FIRE) {
                world.setTerrain(x, y, AstralWorldState.STEAM);
                floaters.add(new FloatingText(x, y, "STEAM", 0xFFB5FFFF, 1.4f));
                onElementalReaction(x, y, caster);
                return 4;
            }
            if (cur != AstralWorldState.VOID && cur != AstralWorldState.TREE_NODE) {
                world.setTerrain(x, y, AstralWorldState.SNOW);
            }
        } else if (el == Element.WATER) {
            if (cur == AstralWorldState.FIRE) {
                world.setTerrain(x, y, AstralWorldState.STEAM);
                floaters.add(new FloatingText(x, y, "STEAM!", 0xFFE6F7FF, 1.4f));
                onElementalReaction(x, y, caster);
                return 5;
            }
            if (cur != AstralWorldState.VOID && cur != AstralWorldState.TREE_NODE) {
                world.setTerrain(x, y, AstralWorldState.WATER);
            }
        } else if (el == Element.VOID && cur != AstralWorldState.VOID && cur != AstralWorldState.TREE_NODE) {
            world.setTerrain(x, y, AstralWorldState.RUIN);
            return 2;
        }
        return 0;
    }

    private void onElementalReaction(int rx, int ry, Unit caster) {
        Unit receiver = caster != null ? caster : getSelectedHero();
        if (receiver != null) {
            addUltCharge(receiver, 15);
        }
        // Tide Bell relic: elemental reactions heal party +2 HP
        if (hasRelic(ExpeditionRelics.TIDE_BELL)) {
            for (Unit u : units) {
                if (u.hero && u.alive()) {
                    u.hp = Math.min(u.maxHp, u.hp + 2);
                }
            }
            floaters.add(new FloatingText(rx, ry, "TIDE +2HP", 0xFF43CBE0, 1.3f));
        }
        // Chain Core relic: elemental reactions splash +4 dmg to adjacent enemies
        if (hasRelic(ExpeditionRelics.CHAIN_CORE)) {
            int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
            for (int[] d : dirs) {
                int nx = rx + d[0];
                int ny = ry + d[1];
                Unit adj = unitAt(nx, ny, false);
                if (adj != null) {
                    dealDamage(adj, 4, 0xFF43CBE0, false, receiver);
                }
            }
        }
    }

    private void spreadWildfire(int sx, int sy, Unit caster) {
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int[] d : dirs) {
            int nx = sx + d[0];
            int ny = sy + d[1];
            if (AstralWorldState.inBounds(nx, ny) && world.getTerrain(nx, ny) == AstralWorldState.FOREST) {
                world.setTerrain(nx, ny, AstralWorldState.FIRE);
                Unit u = unitAt(nx, ny, false);
                if (u != null) {
                    dealDamage(u, 4, 0xFFFF8C24, false, caster);
                }
            }
        }
    }

    private void knockbackUnit(Unit u, int fromX, int fromY, Unit attacker) {
        int dx = Integer.signum(u.gx - fromX);
        int dy = Integer.signum(u.gy - fromY);
        if (dx == 0 && dy == 0) {
            dx = 1;
        }
        int nx = u.gx + dx;
        int ny = u.gy + dy;
        if (!AstralWorldState.inBounds(nx, ny) || world.getTerrain(nx, ny) == AstralWorldState.VOID) {
            dealDamage(u, 9, 0xFFE2C4FF, false, attacker);
            floaters.add(new FloatingText(u.gx, u.gy, "VOID FALL!", 0xFFE2C4FF, 1.7f));
            return;
        }
        if (unitAt(nx, ny, true) == null && unitAt(nx, ny, false) == null) {
            int drop = world.getHeight(u.gx, u.gy) - world.getHeight(nx, ny);
            u.gx = nx;
            u.gy = ny;
            if (drop >= 2) {
                dealDamage(u, drop * 3, 0xFFFFF0B3, false, attacker);
                floaters.add(new FloatingText(nx, ny, "FALL -" + (drop * 3), 0xFFFFF0B3, 1.5f));
            }
            if (u.alive() && world.getStructure(nx, ny) == AstralWorldState.STRUCTURE_SPIKES) {
                dealDamage(u, 5, 0xFFFF6B57, false, attacker);
                floaters.add(new FloatingText(nx, ny, "SPIKED -5", 0xFFFF6B57, 1.5f));
            }
        }
    }

    private boolean dealDamage(Unit target, int raw, int color, boolean trueDamage, Unit attacker) {
        if (target == null || !target.alive() || raw <= 0) {
            return false;
        }
        int absorbed = trueDamage ? 0 : Math.min(target.shield, raw);
        target.shield -= absorbed;
        int dmg = raw - absorbed;
        target.hp = Math.max(0, target.hp - dmg);
        target.flashTimer = 0.25f;
        floaters.add(new FloatingText(target.gx, target.gy, "-" + raw + (trueDamage ? "!" : ""), color, 1.5f));

        // Thorn Crown relic reflects 2 dmg when shielded hero absorbs damage
        if (target.hero && absorbed > 0 && hasRelic(ExpeditionRelics.THORN_CROWN)
                && attacker != null && !attacker.hero && attacker.alive()) {
            dealDamage(attacker, 2, 0xFF64BD65, false, null);
        }

        // Sekien Passive: Phoenix Rebirth once per battle
        if (target.hero && target.hp <= 0 && "sekien".equals(target.id) && !target.phoenixUsed) {
            target.phoenixUsed = true;
            target.hp = Math.max(1, Math.round(target.maxHp * 0.35f));
            target.shield += 6;
            shakeTimer = 0.35f;
            floaters.add(new FloatingText(target.gx, target.gy, "REBIRTH!", 0xFFFFE670, 2.0f));
            for (int y = 0; y < AstralWorldState.SIZE; y++) {
                for (int x = 0; x < AstralWorldState.SIZE; x++) {
                    if (Math.abs(x - target.gx) + Math.abs(y - target.gy) <= 2
                            && (x != target.gx || y != target.gy)
                            && world.getTerrain(x, y) != AstralWorldState.VOID) {
                        applyElementToTile(x, y, Element.FIRE, target);
                        Unit e = unitAt(x, y, false);
                        if (e != null) {
                            dealDamage(e, 8, 0xFFFF8C24, false, target);
                            if (e.alive()) {
                                e.burnTurns += 2;
                            }
                        }
                    }
                }
            }
            return false;
        }

        if (!target.alive()) {
            if (!target.hero) {
                Unit credit = attacker != null && attacker.hero ? attacker : getSelectedHero();
                if (credit != null) {
                    addUltCharge(credit, 25);
                }
                // Shadow Passive: +1 free step on kill
                if (credit != null && "shadow".equals(credit.id)) {
                    freeMovesRemaining++;
                    floaters.add(new FloatingText(credit.gx, credit.gy, "STEP +1", 0xFFB88CFF, 1.5f));
                }
            }
            return true;
        }
        return false;
    }

    private void addUltCharge(Unit hero, int baseDelta) {
        if (hero == null || !hero.hero || !hero.alive() || baseDelta <= 0 || hero == resolvingUltimateCaster) {
            return;
        }
        int delta = hasRelic(ExpeditionRelics.EMBER_WATCH)
                ? Math.round(baseDelta * 1.25f)
                : baseDelta;
        hero.ultCharge = Math.min(100, hero.ultCharge + delta);
    }

    private void checkBossPhaseTransition() {
        for (int i = 0; i < units.size(); i++) {
            Unit e = units.get(i);
            if (!e.hero && e.alive() && "boss".equals(e.id) && e.bossPhase == 1 && e.hp <= e.maxHp / 2) {
                e.bossPhase = 2;
                e.shield += 12;
                shakeTimer = 0.45f;
                floaters.add(new FloatingText(e.gx, e.gy, "PHASE 2!", 0xFFFF8C24, 2.2f));

                // Shift caldera arena terrain around center
                int[][] ring = {{3, 3}, {4, 3}, {3, 4}, {4, 4}};
                for (int[] p : ring) {
                    if (world.getTerrain(p[0], p[1]) != AstralWorldState.VOID
                            && world.getTerrain(p[0], p[1]) != AstralWorldState.TREE_NODE) {
                        world.setTerrain(p[0], p[1], (p[0] + p[1]) % 2 == 0 ? AstralWorldState.FIRE : AstralWorldState.RUIN);
                    }
                }
                // Summon a Phase 2 Corrupted Wolf reinforcement near Boss
                int[] spot = findOpenTileNear(e.gx, e.gy);
                if (spot != null) {
                    enemySummonCounter++;
                    Unit add = new Unit("wolf_add_" + enemySummonCounter, "enemy.corrupted_wolf",
                            false, 2, 5, spot[0], spot[1], 16);
                    units.add(add);
                    rollEnemyIntentFor(add);
                    floaters.add(new FloatingText(spot[0], spot[1], "SUMMON!", 0xFFFF6B57, 1.8f));
                }
                rollEnemyIntentFor(e);
                break;
            }
        }
    }

    public void endTurn() {
        if (showingMap || victory || defeat || rewardOverlay != RewardOverlay.NONE) {
            return;
        }
        moveMode = false;

        // Player deployed structures trigger before enemy actions
        for (int y = 0; y < AstralWorldState.SIZE; y++) {
            for (int x = 0; x < AstralWorldState.SIZE; x++) {
                int s = world.getStructure(x, y);
                if (s == AstralWorldState.STRUCTURE_TOWER) {
                    Unit target = findNearestEnemy(x, y);
                    if (target != null) {
                        int pwr = turretPowers[y * AstralWorldState.SIZE + x];
                        if (pwr <= 0) {
                            pwr = 5;
                        }
                        dealDamage(target, pwr + relicBonus, 0xFF43CBE0, false, getSelectedHero());
                    }
                } else if (s == AstralWorldState.STRUCTURE_CAMPFIRE) {
                    Unit ally = unitAt(x, y, true);
                    if (ally != null && ally.hp < ally.maxHp) {
                        ally.hp = Math.min(ally.maxHp, ally.hp + 4);
                        floaters.add(new FloatingText(x, y, "+4 HP", 0xFFB5EB8D, 1.3f));
                    }
                }
            }
        }

        checkBossPhaseTransition();
        checkOutcome();
        if (victory || defeat) {
            return;
        }

        // Enemies execute telegraphed intents (snapshot list length in case Boss summons)
        int unitSnapshotCount = units.size();
        for (int i = 0; i < unitSnapshotCount; i++) {
            Unit e = units.get(i);
            if (e.hero || !e.alive()) {
                continue;
            }
            if (e.frozenTurns > 0) {
                e.frozenTurns--;
                floaters.add(new FloatingText(e.gx, e.gy, "FROZEN", 0xFF73C9FF, 1.5f));
                continue;
            }
            executeEnemyIntent(e);
        }

        checkBossPhaseTransition();
        checkOutcome();
        if (victory || defeat) {
            return;
        }

        // Status ticks & burning terrain at turn end
        for (int i = 0; i < units.size(); i++) {
            Unit u = units.get(i);
            if (!u.alive()) {
                continue;
            }
            if (u.hero && u.frozenTurns > 0) {
                u.frozenTurns--;
            }
            if (u.burnTurns > 0) {
                u.burnTurns--;
                dealDamage(u, 3, 0xFFFF8C24, false, null);
            }
            if (u.alive() && u.poisonStacks > 0) {
                int pDmg = u.poisonStacks;
                u.poisonStacks = Math.max(0, u.poisonStacks - 1);
                dealDamage(u, pDmg, 0xFF8BE85E, true, null);
            }
            if (u.alive() && world.getTerrain(u.gx, u.gy) == AstralWorldState.FIRE) {
                dealDamage(u, 3, 0xFFFF8C24, false, null);
            }
            if (u.rootTurns > 0) {
                u.rootTurns--;
            }
            if (u.vulnerableTurns > 0) {
                u.vulnerableTurns--;
            }
        }

        checkBossPhaseTransition();
        checkOutcome();
        if (victory || defeat) {
            return;
        }

        // Start next player turn
        turn++;
        energy = maxEnergy;
        freeMovesRemaining = hasRelic(ExpeditionRelics.RIFT_COMPASS) ? 1 : 0;
        discardPile.addAll(hand);
        hand.clear();
        drawCards(6);
        selectedCardIndex = 0;
        rollEnemyIntents();
        checkOutcome();
    }

    private void executeEnemyIntent(Unit e) {
        if (e.intentType == INTENT_SHIELD) {
            int shd = "boss".equals(e.id) ? 10 : 6;
            e.shield += shd;
            floaters.add(new FloatingText(e.gx, e.gy, "+" + shd + " SHD", 0xFF73C9FF, 1.2f));
        } else if (e.intentType == INTENT_AOE) {
            // Telegraphed AoE around (intentTargetX, intentTargetY): players can dodge by stepping out!
            boolean hitAny = false;
            int aoeDmg = Math.max(2, e.intentDmg - 1);
            for (Unit hero : units) {
                if (hero.hero && hero.alive()
                        && (Math.abs(hero.gx - e.intentTargetX) + Math.abs(hero.gy - e.intentTargetY)) <= 1) {
                    dealDamage(hero, aoeDmg, 0xFFFF6B57, false, e);
                    hitAny = true;
                }
            }
            if (!hitAny) {
                floaters.add(new FloatingText(e.intentTargetX, e.intentTargetY, "DODGED!", 0xFFB5EB8D, 1.4f));
            }
        } else if (e.intentType == INTENT_ADVANCE) {
            if (e.rootTurns > 0) {
                floaters.add(new FloatingText(e.gx, e.gy, "ROOTED!", 0xFF64BD65, 1.5f));
                return;
            }
            Unit hero = findNearestHero(e.gx, e.gy);
            if (hero != null) {
                int steps = "corrupted_wolf".equals(e.id) ? 2 : 1;
                for (int s = 0; s < steps && e.alive(); s++) {
                    stepEnemyToward(e, hero.gx, hero.gy);
                }
                if (e.alive() && (Math.abs(e.gx - hero.gx) + Math.abs(e.gy - hero.gy)) <= 1) {
                    dealDamage(hero, Math.max(2, e.intentDmg - 1), 0xFFFF6B57, false, e);
                }
            }
        } else if (e.intentType == INTENT_HAZARD) {
            if ("boss".equals(e.id) && countLivingEnemies() < 3) {
                int[] spot = findOpenTileNear(e.gx, e.gy);
                if (spot != null) {
                    enemySummonCounter++;
                    Unit add = new Unit("stalker_add_" + enemySummonCounter, "enemy.rift_stalker",
                            false, 5, 1, spot[0], spot[1], 14);
                    units.add(add);
                    rollEnemyIntentFor(add);
                    floaters.add(new FloatingText(spot[0], spot[1], "SUMMON!", 0xFFE2C4FF, 1.7f));
                    return;
                }
            }
            Unit hero = findNearestHero(e.gx, e.gy);
            if (hero != null) {
                if (world.getTerrain(hero.gx, hero.gy) != AstralWorldState.VOID
                        && world.getTerrain(hero.gx, hero.gy) != AstralWorldState.TREE_NODE) {
                    world.setTerrain(hero.gx, hero.gy, AstralWorldState.FIRE);
                }
                dealDamage(hero, Math.max(3, e.intentDmg - 2), 0xFFFF8C24, false, e);
                floaters.add(new FloatingText(hero.gx, hero.gy, "HAZARD!", 0xFFFF8C24, 1.5f));
            }
        } else {
            Unit hero = unitAt(e.intentTargetX, e.intentTargetY, true);
            if (hero == null) {
                hero = findNearestHero(e.gx, e.gy);
            }
            if (hero != null) {
                dealDamage(hero, e.intentDmg, 0xFFFF6B57, false, e);
                if ("corrupted_wolf".equals(e.id) && hero.alive()) {
                    hero.vulnerableTurns = Math.max(hero.vulnerableTurns, 1);
                }
            }
        }
    }

    private void stepEnemyToward(Unit e, int tx, int ty) {
        int bestX = e.gx;
        int bestY = e.gy;
        int bestDist = Math.abs(e.gx - tx) + Math.abs(e.gy - ty);
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int[] d : dirs) {
            int nx = e.gx + d[0];
            int ny = e.gy + d[1];
            if (!AstralWorldState.inBounds(nx, ny)) {
                continue;
            }
            if (world.getTerrain(nx, ny) == AstralWorldState.VOID) {
                continue;
            }
            if (world.getStructure(nx, ny) == AstralWorldState.STRUCTURE_TOWER) {
                continue;
            }
            if (unitAt(nx, ny, true) != null || unitAt(nx, ny, false) != null) {
                continue;
            }
            int nd = Math.abs(nx - tx) + Math.abs(ny - ty);
            if (nd < bestDist) {
                bestDist = nd;
                bestX = nx;
                bestY = ny;
            }
        }
        if (bestX != e.gx || bestY != e.gy) {
            e.gx = bestX;
            e.gy = bestY;
            if (world.getStructure(e.gx, e.gy) == AstralWorldState.STRUCTURE_SPIKES) {
                dealDamage(e, 4, 0xFFFF6B57, false, null);
                floaters.add(new FloatingText(e.gx, e.gy, "SPIKES -4", 0xFFFF6B57, 1.4f));
            }
        }
    }

    private void rollEnemyIntents() {
        for (Unit e : units) {
            if (!e.hero && e.alive()) {
                rollEnemyIntentFor(e);
            }
        }
    }

    private void rollEnemyIntentFor(Unit e) {
        Unit hero = findNearestHero(e.gx, e.gy);
        if (hero == null) {
            return;
        }
        int baseDmg = ("boss".equals(e.id) ? (e.bossPhase >= 2 ? 11 : 9)
                : ("magma_golem".equals(e.id) ? 7 : 4)) + constellation.get(currentNodeIndex).tier;
        int roll = rng.nextInt(5);
        if ("frost_sentinel".equals(e.id)) {
            e.intentType = roll <= 1 ? INTENT_SHIELD : (roll == 2 ? INTENT_AOE : INTENT_ATTACK);
        } else if ("corrupted_wolf".equals(e.id)) {
            e.intentType = roll <= 1 ? INTENT_ADVANCE : INTENT_ATTACK;
        } else if ("magma_golem".equals(e.id)) {
            e.intentType = roll == 0 ? INTENT_SHIELD : (roll <= 2 ? INTENT_AOE : INTENT_HAZARD);
        } else if ("boss".equals(e.id)) {
            if (roll == 0) {
                e.intentType = INTENT_HAZARD;
            } else if (roll <= 2) {
                e.intentType = INTENT_AOE;
            } else if (roll == 3) {
                e.intentType = INTENT_SHIELD;
            } else {
                e.intentType = INTENT_ATTACK;
            }
        } else {
            e.intentType = roll == 4 ? INTENT_ADVANCE : (roll == 3 ? INTENT_SHIELD : (roll == 2 ? INTENT_AOE : INTENT_ATTACK));
        }
        e.intentDmg = baseDmg;
        e.intentTargetX = hero.gx;
        e.intentTargetY = hero.gy;
    }

    private void checkOutcome() {
        if (victory || defeat) {
            return;
        }
        boolean anyHero = false;
        boolean anyEnemy = false;
        for (Unit u : units) {
            if (u.alive()) {
                if (u.hero) {
                    anyHero = true;
                } else {
                    anyEnemy = true;
                }
            }
        }
        if (!anyHero) {
            defeat = true;
            rewardOverlay = RewardOverlay.NONE;
        } else if (!anyEnemy) {
            victory = true;
            ConstellationNode node = constellation.get(currentNodeIndex);
            node.cleared = true;

            int shardReward = node.type == NodeType.BOSS ? 60 : (node.type == NodeType.ELITE ? 35 : 20);
            recordNodeClear(shardReward);

            // Tree Sprout relic: +4 HP to living heroes on node clear
            if (hasRelic(ExpeditionRelics.TREE_SPROUT)) {
                for (Unit u : units) {
                    if (u.hero && u.alive()) {
                        u.hp = Math.min(u.maxHp, u.hp + 4);
                    }
                }
            }

            if (node.type == NodeType.BOSS) {
                runVictory = true;
                rewardOverlay = RewardOverlay.NONE;
            } else if (node.type == NodeType.ELITE) {
                pendingCardDraftAfterRelic = true;
                openRelicPickOverlay();
            } else {
                openCardDraftOverlay(false);
            }
        }
    }

    private void recordNodeClear(int shardGain) {
        nodesClearedThisRun++;
        world.setClearedNodes(nodesClearedThisRun);
        if (shardGain > 0) {
            addRunStarShards(shardGain);
        }
    }

    private void addRunStarShards(int delta) {
        if (delta == 0) {
            return;
        }
        starShards = Math.max(0, starShards + delta);
        if (delta > 0) {
            world.addStarShards(delta);
        }
    }

    // -------------------------------------------------------------------------
    // Interactive Reward Overlays (CARD_DRAFT / RELIC_PICK / SHOP / EVENT / REST)
    // -------------------------------------------------------------------------

    private void openCardDraftOverlay(boolean preferHighRarity) {
        draftChoices.clear();
        draftChoices.addAll(ExpeditionCards.rollDraftChoices(3, preferHighRarity, activeSquad, rng));
        rewardOverlay = RewardOverlay.CARD_DRAFT;
    }

    private void openRelicPickOverlay() {
        relicChoices.clear();
        relicChoices.addAll(ExpeditionRelics.rollUnowned(activeRelics, 3, rng));
        if (relicChoices.isEmpty()) {
            relicBonus += 2;
            addRunStarShards(25);
            if (pendingCardDraftAfterRelic) {
                pendingCardDraftAfterRelic = false;
                openCardDraftOverlay(true);
            } else {
                rewardOverlay = RewardOverlay.NONE;
            }
            return;
        }
        rewardOverlay = RewardOverlay.RELIC_PICK;
    }

    private void openShopOverlay() {
        shopItems.clear();
        List<Card> offeredCards = ExpeditionCards.rollDraftChoices(3, false, activeSquad, rng);
        for (Card c : offeredCards) {
            shopItems.add(new ShopItem(ShopItem.Kind.CARD, c.nameKey, c.shopCost, c, null, c.iconCellX, c.iconCellY));
        }
        List<Relic> offeredRelics = ExpeditionRelics.rollUnowned(activeRelics, 1, rng);
        if (!offeredRelics.isEmpty()) {
            Relic r = offeredRelics.get(0);
            shopItems.add(new ShopItem(ShopItem.Kind.RELIC, r.nameKey, r.shopCost, null, r, r.iconCellX, r.iconCellY));
        }
        shopItems.add(new ShopItem(ShopItem.Kind.HEAL, "shop.heal", 15, null, null, 6, 2));
        shopItems.add(new ShopItem(ShopItem.Kind.UPGRADE, "shop.upgrade", 25, null, null, 15, 2));
        rewardOverlay = RewardOverlay.SHOP;
    }

    private void openEventOverlay(int nodeIndex) {
        activeEventIndex = (nodeIndex == 8) ? 2 : rng.nextInt(2);
        if (activeEventIndex == 0) {
            eventTitleKey = "event.shrine.title";
            eventDescKey = "event.shrine.desc";
            eventOpt0Key = "event.shrine.opt0";
            eventOpt1Key = "event.shrine.opt1";
        } else if (activeEventIndex == 1) {
            eventTitleKey = "event.forge.title";
            eventDescKey = "event.forge.desc";
            eventOpt0Key = starShards >= 15 ? "event.forge.opt0" : "event.forge.opt0_hp";
            eventOpt1Key = "event.forge.opt1";
        } else {
            eventTitleKey = "event.rift.title";
            eventDescKey = "event.rift.desc";
            eventOpt0Key = "event.rift.opt0";
            eventOpt1Key = "event.rift.opt1";
        }
        rewardOverlay = RewardOverlay.EVENT;
    }

    public boolean pickDraftCard(int slot) {
        if (rewardOverlay != RewardOverlay.CARD_DRAFT || slot < 0 || slot >= draftChoices.size()) {
            return false;
        }
        Card picked = draftChoices.get(slot);
        deck.add(picked);
        draftChoices.clear();
        floaters.add(new FloatingText(3, 3, "+CARD", 0xFFFFF0B3, 1.8f));
        closeOverlayAndOpenMap();
        return true;
    }

    public boolean skipDraft() {
        if (rewardOverlay != RewardOverlay.CARD_DRAFT) {
            return false;
        }
        draftChoices.clear();
        addRunStarShards(15);
        floaters.add(new FloatingText(3, 3, "+15 SHARDS", 0xFFFFE670, 1.8f));
        closeOverlayAndOpenMap();
        return true;
    }

    public boolean pickRelic(int slot) {
        if (rewardOverlay != RewardOverlay.RELIC_PICK || slot < 0 || slot >= relicChoices.size()) {
            return false;
        }
        Relic picked = relicChoices.get(slot);
        grantRelic(picked);
        relicChoices.clear();
        floaters.add(new FloatingText(3, 3, "+RELIC!", 0xFFFFF0B3, 1.8f));
        if (pendingCardDraftAfterRelic) {
            pendingCardDraftAfterRelic = false;
            openCardDraftOverlay(true);
        } else {
            closeOverlayAndOpenMap();
        }
        return true;
    }

    public void skipRelicPick() {
        if (rewardOverlay != RewardOverlay.RELIC_PICK) {
            return;
        }
        relicChoices.clear();
        if (pendingCardDraftAfterRelic) {
            pendingCardDraftAfterRelic = false;
            openCardDraftOverlay(true);
        } else {
            closeOverlayAndOpenMap();
        }
    }

    public boolean buyShopItem(int slot) {
        if (rewardOverlay != RewardOverlay.SHOP || slot < 0 || slot >= shopItems.size()) {
            return false;
        }
        ShopItem item = shopItems.get(slot);
        if (item.sold || starShards < item.cost) {
            return false;
        }
        if (item.kind == ShopItem.Kind.UPGRADE && countUpgradeableCardsInDeck() == 0) {
            return false;
        }
        starShards -= item.cost;
        item.sold = true;
        if (item.kind == ShopItem.Kind.CARD && item.card != null) {
            deck.add(item.card);
            floaters.add(new FloatingText(3, 3, "+CARD", 0xFFFFF0B3, 1.5f));
        } else if (item.kind == ShopItem.Kind.RELIC && item.relic != null) {
            grantRelic(item.relic);
            floaters.add(new FloatingText(3, 3, "+RELIC", 0xFFFFE670, 1.5f));
        } else if (item.kind == ShopItem.Kind.HEAL) {
            for (Unit u : units) {
                if (u.hero && u.alive()) {
                    u.hp = Math.min(u.maxHp, u.hp + 8);
                }
            }
            floaters.add(new FloatingText(3, 3, "+8 HP", 0xFFB5EB8D, 1.5f));
        } else if (item.kind == ShopItem.Kind.UPGRADE) {
            upgradeBestCardInDeck();
            floaters.add(new FloatingText(3, 3, "FORGED +", 0xFFFFE670, 1.5f));
        }
        return true;
    }

    public boolean chooseEventOption(int opt) {
        if (rewardOverlay != RewardOverlay.EVENT || (opt != 0 && opt != 1)) {
            return false;
        }
        if (activeEventIndex == 0) {
            // Star Shrine Sacrifice
            if (opt == 0) {
                for (Unit u : units) {
                    if (u.hero && u.alive()) {
                        u.hp = Math.max(1, u.hp - 6);
                    }
                }
                List<Relic> rolled = ExpeditionRelics.rollUnowned(activeRelics, 1, rng);
                if (!rolled.isEmpty()) {
                    grantRelic(rolled.get(0));
                } else {
                    relicBonus += 2;
                }
                addRunStarShards(20);
                floaters.add(new FloatingText(3, 3, "+RELIC +20", 0xFFFFF0B3, 1.8f));
            } else {
                for (Unit u : units) {
                    if (u.hero && u.alive()) {
                        u.hp = Math.min(u.maxHp, u.hp + 6);
                        u.shield += 4;
                    }
                }
                floaters.add(new FloatingText(3, 3, "+6HP +4SHD", 0xFFB5EB8D, 1.8f));
            }
        } else if (activeEventIndex == 1) {
            // Ancient Astral Forge
            if (opt == 0) {
                if (starShards >= 15) {
                    starShards -= 15;
                } else {
                    for (Unit u : units) {
                        if (u.hero && u.alive()) {
                            u.hp = Math.max(1, u.hp - 4);
                        }
                    }
                }
                upgradeBestCardInDeck();
                upgradeBestCardInDeck();
                floaters.add(new FloatingText(3, 3, "FORGED x2!", 0xFFFFE670, 1.8f));
            } else {
                addRunStarShards(35);
                floaters.add(new FloatingText(3, 3, "+35 SHARDS", 0xFFFFE670, 1.8f));
            }
        } else {
            // Echo of the Void
            if (opt == 0) {
                for (Unit u : units) {
                    if (u.hero && u.alive()) {
                        u.hp = Math.max(1, u.hp - 4);
                    }
                }
                deck.add(ExpeditionCards.rollRandomEpic(rng));
                addRunStarShards(15);
                floaters.add(new FloatingText(3, 3, "+EPIC CARD", 0xFFE2C4FF, 1.8f));
            } else {
                for (Unit u : units) {
                    if (u.hero && u.alive()) {
                        addUltCharge(u, 25);
                    }
                }
                addRunStarShards(20);
                floaters.add(new FloatingText(3, 3, "+ULT +20", 0xFF43CBE0, 1.8f));
            }
        }
        closeOverlayAndOpenMap();
        return true;
    }

    public boolean chooseRestOption(int opt) {
        if (rewardOverlay != RewardOverlay.REST_CHOICE || (opt != 0 && opt != 1)) {
            return false;
        }
        if (opt == 0) {
            // Rest: full heal & +6 shield
            for (Unit u : units) {
                if (u.hero) {
                    u.hp = u.maxHp;
                    u.shield += 6;
                }
            }
            floaters.add(new FloatingText(3, 3, "+HP +SHD", 0xFFB5EB8D, 2.0f));
        } else {
            // Forge: upgrade best un-upgraded card + small shield
            upgradeBestCardInDeck();
            for (Unit u : units) {
                if (u.hero && u.alive()) {
                    u.shield += 3;
                }
            }
            floaters.add(new FloatingText(3, 3, "FORGED +", 0xFFFFE670, 2.0f));
        }
        closeOverlayAndOpenMap();
        return true;
    }

    public boolean chooseRestForgeCard(int deckIndex) {
        if (rewardOverlay != RewardOverlay.REST_CHOICE) {
            return false;
        }
        if (!upgradeCardInDeck(deckIndex)) {
            return false;
        }
        floaters.add(new FloatingText(3, 3, "FORGED +", 0xFFFFE670, 2.0f));
        closeOverlayAndOpenMap();
        return true;
    }

    public void closeOverlayAndOpenMap() {
        rewardOverlay = RewardOverlay.NONE;
        pendingCardDraftAfterRelic = false;
        showingMap = true;
    }

    // -------------------------------------------------------------------------
    // Constellation Map & Helpers
    // -------------------------------------------------------------------------

    public void openMap() {
        showingMap = true;
    }

    public boolean canEnterNode(int idx) {
        if (idx < 0 || idx >= constellation.size()) {
            return false;
        }
        if (defeat) {
            return idx == 0;
        }
        ConstellationNode cur = constellation.get(currentNodeIndex);
        if (cur.cleared && cur.next.length == 0) {
            return idx == 0; // Post-boss: allow clicking start node to begin a fresh run
        }
        if (!cur.cleared) {
            return idx == currentNodeIndex;
        }
        for (int next : cur.next) {
            if (next == idx) {
                return true;
            }
        }
        return false;
    }

    public Unit unitAt(int gx, int gy, boolean heroSide) {
        for (Unit u : units) {
            if (u.alive() && u.hero == heroSide && u.gx == gx && u.gy == gy) {
                return u;
            }
        }
        return null;
    }

    private Unit pickCasterHero(Card card, int gx, int gy) {
        int range = effectiveCardRange(card);
        Unit selected = getSelectedHero();
        if (selected != null && (Math.abs(selected.gx - gx) + Math.abs(selected.gy - gy)) <= range) {
            return selected;
        }
        if (card.heroTag != null) {
            Unit tagged = findLivingHeroById(card.heroTag);
            if (tagged != null && (Math.abs(tagged.gx - gx) + Math.abs(tagged.gy - gy)) <= range) {
                return tagged;
            }
        }
        return findNearestHero(gx, gy);
    }

    private boolean isHeroAlive(String heroId) {
        return findLivingHeroById(heroId) != null;
    }

    private Unit findLivingHeroById(String heroId) {
        for (Unit u : units) {
            if (u.hero && u.alive() && heroId.equals(u.id)) {
                return u;
            }
        }
        return null;
    }

    private int findFirstLivingHeroIndex() {
        for (int i = 0; i < units.size(); i++) {
            Unit u = units.get(i);
            if (u.hero && u.alive()) {
                return i;
            }
        }
        return -1;
    }

    private boolean hasOtherAllyAdjacent(Unit target, Unit exclude) {
        for (Unit u : units) {
            if (u.hero && u.alive() && u != exclude
                    && (Math.abs(u.gx - target.gx) + Math.abs(u.gy - target.gy)) <= 1) {
                return true;
            }
        }
        return false;
    }

    private Unit findNearestHero(int gx, int gy) {
        Unit best = null;
        int bestD = Integer.MAX_VALUE;
        for (Unit u : units) {
            if (u.hero && u.alive()) {
                int d = Math.abs(u.gx - gx) + Math.abs(u.gy - gy);
                if (d < bestD) {
                    bestD = d;
                    best = u;
                }
            }
        }
        return best;
    }

    private Unit findNearestEnemy(int gx, int gy) {
        Unit best = null;
        int bestD = Integer.MAX_VALUE;
        for (Unit u : units) {
            if (!u.hero && u.alive()) {
                int d = Math.abs(u.gx - gx) + Math.abs(u.gy - gy);
                if (d < bestD) {
                    bestD = d;
                    best = u;
                }
            }
        }
        return best;
    }

    private Unit findStrongestLivingEnemy() {
        Unit best = null;
        for (Unit u : units) {
            if (!u.hero && u.alive()) {
                if (best == null || u.hp > best.hp) {
                    best = u;
                }
            }
        }
        return best;
    }

    private int countLivingEnemies() {
        int n = 0;
        for (Unit u : units) {
            if (!u.hero && u.alive()) {
                n++;
            }
        }
        return n;
    }

    private int[] findOpenTileNear(int cx, int cy) {
        int[][] offsets = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {-1, 1}, {1, -1}, {-1, -1}};
        for (int[] d : offsets) {
            int nx = cx + d[0];
            int ny = cy + d[1];
            if (AstralWorldState.inBounds(nx, ny)
                    && world.getTerrain(nx, ny) != AstralWorldState.VOID
                    && world.getStructure(nx, ny) != AstralWorldState.STRUCTURE_TOWER
                    && unitAt(nx, ny, true) == null
                    && unitAt(nx, ny, false) == null) {
                return new int[]{nx, ny};
            }
        }
        return null;
    }

    private static int elementDamageColor(Element el) {
        if (el == Element.FIRE) {
            return 0xFFFF8C24;
        }
        if (el == Element.VOID) {
            return 0xFFB88CFF;
        }
        if (el == Element.LIFE) {
            return 0xFF8BE85E;
        }
        if (el == Element.WATER) {
            return 0xFF43CBE0;
        }
        if (el == Element.WIND) {
            return 0xFFB5FFFF;
        }
        return 0xFF73C9FF;
    }

    public void tick(float dt) {
        if (shakeTimer > 0f) {
            shakeTimer = Math.max(0f, shakeTimer - dt);
        }
        for (Unit u : units) {
            if (u.flashTimer > 0f) {
                u.flashTimer = Math.max(0f, u.flashTimer - dt);
            }
        }
        for (int i = floaters.size() - 1; i >= 0; i--) {
            FloatingText ft = floaters.get(i);
            ft.life -= dt;
            if (ft.life <= 0f) {
                floaters.remove(i);
            }
        }
    }
}
