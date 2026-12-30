package com.hoshivel.srmc.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Mode 1: Shattered Realms Expedition — tactical 2.5D floating-island card-roguelite.
 * Features 3 iconic heroes (Hakuto, Sekien, Shadow), 12 hover-lift elemental cards,
 * telegraphed enemy intents, elemental chain reactions, and a branching World Tree constellation map.
 */
public final class AstralExpeditionGame {
    public enum Element { FIRE, FROST, WATER, WIND, VOID, LIFE }
    public enum NodeType { BATTLE, REST, RELIC, BOSS }

    public static final class Card {
        public final String id;
        public final String nameKey;
        public final Element element;
        public final int cost;
        public final int power;
        public final int range;
        public final int iconCellX;
        public final int iconCellY;
        public final boolean aoe;
        public final boolean allyTarget;
        public final boolean knockback;

        public Card(String id, String nameKey, Element element, int cost, int power, int range,
                    int iconCellX, int iconCellY, boolean aoe, boolean allyTarget, boolean knockback) {
            this.id = id;
            this.nameKey = nameKey;
            this.element = element;
            this.cost = cost;
            this.power = power;
            this.range = range;
            this.iconCellX = iconCellX;
            this.iconCellY = iconCellY;
            this.aoe = aoe;
            this.allyTarget = allyTarget;
            this.knockback = knockback;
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
        public int intentType; // 0=attack, 1=aoe, 2=shield, 3=advance
        public int intentDmg;
        public int intentTargetX, intentTargetY;
        public float flashTimer;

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
    }

    public static final class ConstellationNode {
        public final int index;
        public final int tier; // 0..3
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

    public final AstralWorldState world;
    public final List<Unit> units = new ArrayList<Unit>();
    public final List<Card> allCards = new ArrayList<Card>();
    public final List<Card> hand = new ArrayList<Card>();
    public final List<ConstellationNode> constellation = new ArrayList<ConstellationNode>();
    public final List<FloatingText> floaters = new ArrayList<FloatingText>();

    private final Random rng;
    public int turn = 1;
    public int energy = 4;
    public int maxEnergy = 4;
    public int selectedCardIndex = 0;
    public int currentNodeIndex = 0;
    public boolean showingMap = false;
    public boolean victory = false;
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
        startNode(0);
    }

    private void initCards() {
        allCards.add(new Card("frost_lance", "card.frost_lance", Element.FROST, 1, 8, 5, 1, 2, false, false, false));
        allCards.add(new Card("blizzard", "card.blizzard", Element.FROST, 2, 6, 4, 1, 2, true, false, false));
        allCards.add(new Card("ice_ward", "card.ice_ward", Element.FROST, 1, 7, 5, 13, 2, false, true, false));
        allCards.add(new Card("ember_bolt", "card.ember_bolt", Element.FIRE, 1, 9, 5, 0, 2, false, false, false));
        allCards.add(new Card("wildfire", "card.wildfire", Element.FIRE, 2, 7, 4, 0, 2, true, false, false));
        allCards.add(new Card("phoenix", "card.phoenix", Element.FIRE, 2, 12, 4, 12, 2, false, false, true));
        allCards.add(new Card("rift_step", "card.rift_step", Element.VOID, 1, 7, 6, 5, 2, false, false, false));
        allCards.add(new Card("shadow_lash", "card.shadow_lash", Element.VOID, 1, 10, 4, 14, 2, false, false, false));
        allCards.add(new Card("gale_push", "card.gale_push", Element.WIND, 1, 5, 5, 3, 2, false, false, true));
        allCards.add(new Card("tidal", "card.tidal", Element.WATER, 1, 6, 5, 2, 2, true, false, true));
        allCards.add(new Card("shatter", "card.shatter", Element.VOID, 2, 14, 4, 4, 2, false, false, true));
        allCards.add(new Card("tree_mend", "card.tree_mend", Element.LIFE, 1, 9, 6, 6, 2, false, true, false));
    }

    private void initConstellation() {
        constellation.clear();
        constellation.add(new ConstellationNode(0, 0, 104, 152, NodeType.BATTLE, new int[]{1, 2}));
        constellation.add(new ConstellationNode(1, 1, 198, 104, NodeType.BATTLE, new int[]{3, 4}));
        constellation.add(new ConstellationNode(2, 1, 198, 198, NodeType.RELIC, new int[]{4}));
        constellation.add(new ConstellationNode(3, 2, 294, 104, NodeType.REST, new int[]{5}));
        constellation.add(new ConstellationNode(4, 2, 294, 198, NodeType.BATTLE, new int[]{5}));
        constellation.add(new ConstellationNode(5, 3, 386, 152, NodeType.BOSS, new int[]{}));
    }

    public void restartRun() {
        relicBonus = 0;
        for (ConstellationNode n : constellation) {
            n.cleared = false;
        }
        units.clear();
        startNode(0);
    }

    public void startNode(int index) {
        if (index < 0 || index >= constellation.size()) {
            return;
        }
        if (index == 0 && constellation.get(constellation.size() - 1).cleared) {
            restartRun();
            return;
        }
        List<Unit> existingHeroes = new ArrayList<Unit>();
        for (Unit u : units) {
            if (u.hero && u.alive()) {
                existingHeroes.add(u);
            }
        }
        currentNodeIndex = index;
        world.setStage(index);
        showingMap = false;
        victory = false;
        defeat = false;
        turn = 1;
        energy = maxEnergy;
        floaters.clear();
        units.clear();

        ConstellationNode node = constellation.get(index);
        if (node.type == NodeType.REST) {
            world.applyPreset(1);
            clearFactions();
            restoreOrSpawnHeroes(existingHeroes);
            for (Unit u : units) {
                u.hp = u.maxHp;
                u.shield += 6;
            }
            node.cleared = true;
            victory = true;
            hand.clear();
            floaters.add(new FloatingText(3, 3, "+HP +SHD", 0xFFB5EB8D, 2.2f));
            return;
        }
        if (node.type == NodeType.RELIC) {
            relicBonus += 2;
            world.applyPreset(1);
            clearFactions();
            restoreOrSpawnHeroes(existingHeroes);
            node.cleared = true;
            victory = true;
            hand.clear();
            floaters.add(new FloatingText(3, 3, "+2 ATK", 0xFFFFF0B3, 2.2f));
            return;
        }

        world.applyPreset(node.type == NodeType.BOSS ? 2 : (index % 2 == 0 ? 0 : 3));
        clearFactions();
        restoreOrSpawnHeroes(existingHeroes);
        if (node.type == NodeType.BOSS) {
            units.add(new Unit("boss", "map.boss", false, 6, 1, 5, 4, 48));
            units.add(new Unit("e1", "card.ember_bolt", false, 3, 1, 6, 2, 18));
            units.add(new Unit("e2", "card.rift_step", false, 5, 1, 4, 6, 18));
        } else {
            units.add(new Unit("e1", "card.ember_bolt", false, 3, 1, 5, 2, 16 + index * 3));
            units.add(new Unit("e2", "card.frost_lance", false, 4, 1, 6, 4, 18 + index * 3));
            units.add(new Unit("e3", "card.rift_step", false, 5, 1, 4, 6, 14 + index * 2));
        }
        rollEnemyIntents();
        drawHand();
    }

    private void restoreOrSpawnHeroes(List<Unit> existingHeroes) {
        if (existingHeroes.isEmpty()) {
            spawnHeroes();
            return;
        }
        int[][] spawns = {{1, 3}, {2, 5}, {2, 2}};
        for (int i = 0; i < existingHeroes.size(); i++) {
            Unit h = existingHeroes.get(i);
            int[] sp = spawns[i % spawns.length];
            h.gx = sp[0];
            h.gy = sp[1];
            units.add(h);
        }
    }

    private void clearFactions() {
        for (int y = 0; y < AstralWorldState.SIZE; y++) {
            for (int x = 0; x < AstralWorldState.SIZE; x++) {
                world.setFaction(x, y, AstralWorldState.FACTION_NONE);
            }
        }
    }

    private void spawnHeroes() {
        units.add(new Unit("hakuto", "hero.hakuto", true, 0, 1, 1, 3, 28));
        units.add(new Unit("sekien", "hero.sekien", true, 1, 1, 2, 5, 26));
        units.add(new Unit("shadow", "hero.shadow", true, 2, 1, 2, 2, 22));
    }

    private void drawHand() {
        hand.clear();
        List<Card> pool = new ArrayList<Card>(allCards);
        for (int i = 0; i < 6 && !pool.isEmpty(); i++) {
            int pick = rng.nextInt(pool.size());
            hand.add(pool.remove(pick));
        }
        selectedCardIndex = 0;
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
        }
    }

    public boolean canTarget(int gx, int gy) {
        if (showingMap || victory || defeat) {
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
        // Within range of any living hero
        for (Unit u : units) {
            if (u.hero && u.alive()) {
                int dist = Math.abs(u.gx - gx) + Math.abs(u.gy - gy);
                if (dist <= c.range) {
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
        energy -= card.cost;
        lastActionX = gx;
        lastActionY = gy;
        lastActionElement = card.element;
        shakeTimer = card.aoe || card.power >= 10 ? 0.22f : 0.12f;

        if (card.allyTarget) {
            Unit ally = unitAt(gx, gy, true);
            if (ally != null) {
                if (card.element == Element.FROST) {
                    ally.shield += card.power;
                    floaters.add(new FloatingText(gx, gy, "+" + card.power + " SHD", 0xFF73C9FF, 1.5f));
                } else {
                    ally.hp = Math.min(ally.maxHp, ally.hp + card.power);
                    floaters.add(new FloatingText(gx, gy, "+" + card.power + " HP", 0xFFB5EB8D, 1.5f));
                }
            }
        } else {
            List<int[]> cells = new ArrayList<int[]>();
            cells.add(new int[]{gx, gy});
            if (card.aoe) {
                int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
                for (int[] d : dirs) {
                    int nx = gx + d[0], ny = gy + d[1];
                    if (AstralWorldState.inBounds(nx, ny)) {
                        cells.add(new int[]{nx, ny});
                    }
                }
            }
            java.util.Set<Unit> hitUnits = new java.util.HashSet<Unit>();
            for (int[] pos : cells) {
                int bonus = applyElementToTile(pos[0], pos[1], card.element);
                Unit target = unitAt(pos[0], pos[1], false);
                if (target != null && hitUnits.add(target)) {
                    int dmg = card.power + relicBonus + bonus;
                    dealDamage(target, dmg, card.element == Element.FIRE ? 0xFFFF8C24 : 0xFF73C9FF);
                    if (card.knockback && target.alive()) {
                        knockbackUnit(target, gx, gy);
                    }
                }
            }
        }

        hand.remove(selectedCardIndex);
        if (selectedCardIndex >= hand.size()) {
            selectedCardIndex = Math.max(0, hand.size() - 1);
        }
        checkOutcome();
        return true;
    }

    private int applyElementToTile(int x, int y, Element el) {
        int cur = world.getTerrain(x, y);
        if (el == Element.FIRE) {
            if (cur == AstralWorldState.SNOW || cur == AstralWorldState.ICE) {
                world.setTerrain(x, y, AstralWorldState.WATER);
                floaters.add(new FloatingText(x, y, "MELT", 0xFF43CBE0, 1.4f));
                return 3;
            }
            if (cur == AstralWorldState.WATER) {
                world.setTerrain(x, y, AstralWorldState.STEAM);
                floaters.add(new FloatingText(x, y, "STEAM!", 0xFFE6F7FF, 1.4f));
                return 5;
            }
            if (cur == AstralWorldState.FOREST) {
                world.setTerrain(x, y, AstralWorldState.FIRE);
                spreadWildfire(x, y);
                floaters.add(new FloatingText(x, y, "WILDFIRE!", 0xFFFFE670, 1.6f));
                return 6;
            }
            if (cur != AstralWorldState.VOID && cur != AstralWorldState.TREE_NODE) {
                world.setTerrain(x, y, AstralWorldState.FIRE);
            }
        } else if (el == Element.FROST) {
            if (cur == AstralWorldState.WATER || cur == AstralWorldState.STEAM) {
                world.setTerrain(x, y, AstralWorldState.ICE);
                floaters.add(new FloatingText(x, y, "FREEZE!", 0xFFE6F7FF, 1.5f));
                return 4;
            }
            if (cur == AstralWorldState.FIRE) {
                world.setTerrain(x, y, AstralWorldState.STEAM);
                floaters.add(new FloatingText(x, y, "STEAM", 0xFFB5FFFF, 1.4f));
                return 4;
            }
            if (cur != AstralWorldState.VOID && cur != AstralWorldState.TREE_NODE) {
                world.setTerrain(x, y, AstralWorldState.SNOW);
            }
        } else if (el == Element.WATER) {
            if (cur == AstralWorldState.FIRE) {
                world.setTerrain(x, y, AstralWorldState.STEAM);
                floaters.add(new FloatingText(x, y, "STEAM!", 0xFFE6F7FF, 1.4f));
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

    private void spreadWildfire(int sx, int sy) {
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int[] d : dirs) {
            int nx = sx + d[0], ny = sy + d[1];
            if (AstralWorldState.inBounds(nx, ny) && world.getTerrain(nx, ny) == AstralWorldState.FOREST) {
                world.setTerrain(nx, ny, AstralWorldState.FIRE);
                Unit u = unitAt(nx, ny, false);
                if (u != null) {
                    dealDamage(u, 4, 0xFFFF8C24);
                }
            }
        }
    }

    private void knockbackUnit(Unit u, int fromX, int fromY) {
        int dx = Integer.signum(u.gx - fromX);
        int dy = Integer.signum(u.gy - fromY);
        if (dx == 0 && dy == 0) {
            dx = 1;
        }
        int nx = u.gx + dx;
        int ny = u.gy + dy;
        if (!AstralWorldState.inBounds(nx, ny) || world.getTerrain(nx, ny) == AstralWorldState.VOID) {
            dealDamage(u, 9, 0xFFE2C4FF);
            floaters.add(new FloatingText(u.gx, u.gy, "VOID FALL!", 0xFFE2C4FF, 1.7f));
            return;
        }
        if (unitAt(nx, ny, true) == null && unitAt(nx, ny, false) == null) {
            int drop = world.getHeight(u.gx, u.gy) - world.getHeight(nx, ny);
            u.gx = nx;
            u.gy = ny;
            if (drop >= 2) {
                dealDamage(u, drop * 3, 0xFFFFF0B3);
                floaters.add(new FloatingText(nx, ny, "FALL -" + (drop * 3), 0xFFFFF0B3, 1.5f));
            }
        }
    }

    private void dealDamage(Unit target, int raw, int color) {
        int absorbed = Math.min(target.shield, raw);
        target.shield -= absorbed;
        int dmg = raw - absorbed;
        target.hp = Math.max(0, target.hp - dmg);
        target.flashTimer = 0.25f;
        floaters.add(new FloatingText(target.gx, target.gy, "-" + raw, color, 1.5f));
    }

    public void endTurn() {
        if (showingMap || victory || defeat) {
            return;
        }
        // Enemies execute their telegraphed intents
        for (Unit e : units) {
            if (e.hero || !e.alive()) {
                continue;
            }
            if (e.intentType == 2) {
                e.shield += 6;
                floaters.add(new FloatingText(e.gx, e.gy, "+6 SHD", 0xFF73C9FF, 1.2f));
            } else if (e.intentType == 1) {
                // AoE around telegraphed tile (radius 2)
                boolean hitAny = false;
                for (Unit hero : units) {
                    if (hero.hero && hero.alive() && (Math.abs(hero.gx - e.intentTargetX) + Math.abs(hero.gy - e.intentTargetY)) <= 2) {
                        dealDamage(hero, Math.max(2, e.intentDmg - 1), 0xFFFF6B57);
                        hitAny = true;
                    }
                }
                if (!hitAny) {
                    Unit fallback = findNearestHero(e.gx, e.gy);
                    if (fallback != null) dealDamage(fallback, Math.max(2, e.intentDmg - 1), 0xFFFF6B57);
                }
            } else {
                Unit hero = unitAt(e.intentTargetX, e.intentTargetY, true);
                if (hero == null) {
                    hero = findNearestHero(e.gx, e.gy);
                }
                if (hero != null) {
                    dealDamage(hero, e.intentDmg, 0xFFFF6B57);
                }
            }
        }
        // Burning terrain ticks damage
        for (Unit u : units) {
            if (u.alive() && world.getTerrain(u.gx, u.gy) == AstralWorldState.FIRE) {
                dealDamage(u, 3, 0xFFFF8C24);
            }
        }
        turn++;
        energy = maxEnergy;
        drawHand();
        rollEnemyIntents();
        checkOutcome();
    }

    private void rollEnemyIntents() {
        for (Unit e : units) {
            if (e.hero || !e.alive()) {
                continue;
            }
            Unit hero = findNearestHero(e.gx, e.gy);
            if (hero == null) {
                continue;
            }
            int roll = rng.nextInt(4);
            e.intentType = roll == 3 ? 2 : (roll == 2 ? 1 : 0);
            e.intentDmg = ("boss".equals(e.id) ? 9 : 4) + currentNodeIndex;
            e.intentTargetX = hero.gx;
            e.intentTargetY = hero.gy;
        }
    }

    private void checkOutcome() {
        boolean anyHero = false, anyEnemy = false;
        for (Unit u : units) {
            if (u.alive()) {
                if (u.hero) anyHero = true;
                else anyEnemy = true;
            }
        }
        if (!anyHero) {
            defeat = true;
        } else if (!anyEnemy) {
            victory = true;
            constellation.get(currentNodeIndex).cleared = true;
        }
    }

    public void openMap() {
        showingMap = true;
    }

    public boolean canEnterNode(int idx) {
        if (idx < 0 || idx >= constellation.size()) {
            return false;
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
