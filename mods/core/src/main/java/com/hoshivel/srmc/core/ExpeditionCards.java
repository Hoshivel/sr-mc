package com.hoshivel.srmc.core;

import com.hoshivel.srmc.core.AstralExpeditionGame.Card;
import com.hoshivel.srmc.core.AstralExpeditionGame.Element;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Catalog of 24 distinct cards (10 starter pool + 14 draftable tactical/rare/epic cards)
 * and Forge upgrade definitions for Shattered Realms Expedition v2.0.0.
 * Pure Java 8 (no AWT/ImageIO).
 */
public final class ExpeditionCards {
    public static final int RARITY_STARTER = 0;
    public static final int RARITY_COMMON = 1;
    public static final int RARITY_RARE = 2;
    public static final int RARITY_EPIC = 3;

    private static final List<Card> ALL;
    private static final List<Card> DRAFT_POOL;
    private static final Map<String, Card> BY_ID;

    static {
        List<Card> list = new ArrayList<Card>();

        // 10 core starter cards (preserving all v1 card IDs & localization keys)
        list.add(new Card("frost_lance", "card.frost_lance", "card.frost_lance.desc", Element.FROST,
                1, 8, 5, 1, 2, false, false, false,
                false, RARITY_STARTER, 18, 1, 0, 0, 0, 0, 0, 0, AstralWorldState.STRUCTURE_NONE,
                false, false, false, false, 0, "hakuto"));
        list.add(new Card("ice_ward", "card.ice_ward", "card.ice_ward.desc", Element.FROST,
                1, 7, 5, 13, 2, false, true, false,
                false, RARITY_STARTER, 18, 0, 0, 0, 0, 0, 0, 0, AstralWorldState.STRUCTURE_NONE,
                false, false, false, false, 0, "hakuto"));
        list.add(new Card("ember_bolt", "card.ember_bolt", "card.ember_bolt.desc", Element.FIRE,
                1, 9, 5, 0, 2, false, false, false,
                false, RARITY_STARTER, 18, 0, 2, 0, 0, 0, 0, 0, AstralWorldState.STRUCTURE_NONE,
                false, false, false, false, 0, "sekien"));
        list.add(new Card("wildfire", "card.wildfire", "card.wildfire.desc", Element.FIRE,
                2, 7, 4, 0, 2, true, false, false,
                false, RARITY_STARTER, 22, 0, 1, 0, 0, 0, 0, 0, AstralWorldState.STRUCTURE_NONE,
                false, false, false, false, 0, "sekien"));
        list.add(new Card("rift_step", "card.rift_step", "card.rift_step.desc", Element.VOID,
                1, 7, 6, 5, 2, false, false, false,
                false, RARITY_STARTER, 20, 0, 0, 0, 0, 0, 0, 0, AstralWorldState.STRUCTURE_NONE,
                false, true, false, false, 0, "shadow"));
        list.add(new Card("shadow_lash", "card.shadow_lash", "card.shadow_lash.desc", Element.VOID,
                1, 10, 4, 14, 2, false, false, false,
                false, RARITY_STARTER, 20, 0, 0, 0, 0, 1, 0, 0, AstralWorldState.STRUCTURE_NONE,
                false, false, false, false, 0, "shadow"));
        list.add(new Card("gale_push", "card.gale_push", "card.gale_push.desc", Element.WIND,
                1, 5, 5, 3, 2, false, false, true,
                false, RARITY_STARTER, 18, 0, 0, 0, 0, 0, 0, 0, AstralWorldState.STRUCTURE_NONE,
                false, false, false, false, 0, null));
        list.add(new Card("tidal", "card.tidal", "card.tidal.desc", Element.WATER,
                1, 6, 5, 2, 2, true, false, true,
                false, RARITY_STARTER, 20, 0, 0, 0, 0, 0, 0, 0, AstralWorldState.STRUCTURE_NONE,
                false, false, false, false, 0, null));
        list.add(new Card("tree_mend", "card.tree_mend", "card.tree_mend.desc", Element.LIFE,
                1, 9, 6, 6, 2, false, true, false,
                false, RARITY_STARTER, 18, 0, 0, 0, 0, 0, 0, 0, AstralWorldState.STRUCTURE_NONE,
                false, false, false, false, 0, "aoiro"));
        list.add(new Card("blizzard", "card.blizzard", "card.blizzard.desc", Element.FROST,
                2, 6, 4, 1, 2, true, false, false,
                false, RARITY_STARTER, 22, 1, 0, 0, 0, 0, 0, 0, AstralWorldState.STRUCTURE_NONE,
                false, false, false, false, 0, "hakuto"));

        // 14 draftable tactical / hero-synergy / structure / rare / epic cards
        list.add(new Card("phoenix", "card.phoenix", "card.phoenix.desc", Element.FIRE,
                2, 12, 4, 12, 2, false, false, true,
                false, RARITY_RARE, 28, 0, 2, 0, 0, 0, 0, 0, AstralWorldState.STRUCTURE_NONE,
                false, false, false, false, 0, "sekien"));
        list.add(new Card("shatter", "card.shatter", "card.shatter.desc", Element.VOID,
                2, 14, 4, 4, 2, false, false, true,
                false, RARITY_RARE, 28, 0, 0, 0, 0, 0, 0, 0, AstralWorldState.STRUCTURE_NONE,
                false, false, true, false, 0, "hakuto"));
        list.add(new Card("venom_thorn", "card.venom_thorn", "card.venom_thorn.desc", Element.LIFE,
                1, 6, 5, 13, 7, false, false, false,
                false, RARITY_COMMON, 22, 0, 0, 3, 0, 0, 0, 0, AstralWorldState.STRUCTURE_NONE,
                false, false, false, false, 0, "aoiro"));
        list.add(new Card("vine_snare", "card.vine_snare", "card.vine_snare.desc", Element.LIFE,
                1, 5, 5, 6, 2, false, false, false,
                false, RARITY_COMMON, 22, 0, 0, 1, 2, 0, 0, 0, AstralWorldState.STRUCTURE_NONE,
                false, false, false, false, 0, "aoiro"));
        list.add(new Card("ashen_blade", "card.ashen_blade", "card.ashen_blade.desc", Element.VOID,
                1, 9, 4, 14, 2, false, false, false,
                false, RARITY_COMMON, 24, 0, 0, 0, 0, 0, 0, 0, AstralWorldState.STRUCTURE_NONE,
                true, false, false, false, 0, "kaijin"));
        list.add(new Card("ash_echo", "card.ash_echo", "card.ash_echo.desc", Element.VOID,
                1, 6, 5, 15, 2, false, true, false,
                false, RARITY_RARE, 26, 0, 0, 0, 0, 0, 1, 0, AstralWorldState.STRUCTURE_NONE,
                false, false, false, false, 0, "kaijin"));
        list.add(new Card("deploy_campfire", "card.deploy_campfire", "card.deploy_campfire.desc", Element.FIRE,
                1, 4, 4, 0, 2, false, false, false,
                false, RARITY_RARE, 26, 0, 0, 0, 0, 0, 0, 0, AstralWorldState.STRUCTURE_CAMPFIRE,
                false, false, false, false, 0, null));
        list.add(new Card("build_spikes", "card.build_spikes", "card.build_spikes.desc", Element.WIND,
                1, 6, 5, 14, 2, false, false, false,
                false, RARITY_COMMON, 22, 0, 0, 0, 0, 0, 0, 0, AstralWorldState.STRUCTURE_SPIKES,
                false, false, false, false, 0, null));
        list.add(new Card("star_turret", "card.star_turret", "card.star_turret.desc", Element.VOID,
                2, 5, 4, 15, 2, false, false, false,
                false, RARITY_EPIC, 35, 0, 0, 0, 0, 0, 0, 0, AstralWorldState.STRUCTURE_TOWER,
                false, false, false, false, 0, "kaijin"));
        list.add(new Card("glacial_spear", "card.glacial_spear", "card.glacial_spear.desc", Element.FROST,
                2, 11, 6, 1, 2, false, false, false,
                false, RARITY_RARE, 30, 2, 0, 0, 0, 0, 0, 0, AstralWorldState.STRUCTURE_NONE,
                false, false, true, false, 0, "hakuto"));
        list.add(new Card("solar_eruption", "card.solar_eruption", "card.solar_eruption.desc", Element.FIRE,
                3, 15, 4, 12, 2, true, false, false,
                false, RARITY_EPIC, 36, 0, 3, 0, 0, 0, 0, 0, AstralWorldState.STRUCTURE_NONE,
                false, false, false, false, 0, "sekien"));
        list.add(new Card("phantom_feint", "card.phantom_feint", "card.phantom_feint.desc", Element.VOID,
                0, 4, 5, 5, 2, false, false, false,
                false, RARITY_RARE, 28, 0, 0, 0, 0, 2, 1, 0, AstralWorldState.STRUCTURE_NONE,
                false, false, false, false, 0, "shadow"));
        list.add(new Card("starlight_surge", "card.starlight_surge", "card.starlight_surge.desc", Element.WATER,
                0, 4, 6, 15, 2, false, true, false,
                false, RARITY_EPIC, 36, 0, 0, 0, 0, 0, 2, 1, AstralWorldState.STRUCTURE_NONE,
                false, false, false, false, 15, null, true));
        list.add(new Card("blight_bloom", "card.blight_bloom", "card.blight_bloom.desc", Element.LIFE,
                2, 7, 5, 13, 7, true, false, false,
                false, RARITY_EPIC, 34, 0, 0, 3, 0, 0, 0, 0, AstralWorldState.STRUCTURE_NONE,
                false, false, false, true, 0, "aoiro"));

        Map<String, Card> map = new LinkedHashMap<String, Card>();
        List<Card> draft = new ArrayList<Card>();
        for (Card c : list) {
            map.put(c.id, c);
            if (c.rarity >= RARITY_COMMON) {
                draft.add(c);
            }
        }
        ALL = Collections.unmodifiableList(list);
        DRAFT_POOL = Collections.unmodifiableList(draft);
        BY_ID = Collections.unmodifiableMap(map);
    }

    private ExpeditionCards() {
    }

    public static List<Card> all() {
        return ALL;
    }

    public static List<Card> draftPool() {
        return DRAFT_POOL;
    }

    public static Card byId(String id) {
        if (id == null) {
            return null;
        }
        return BY_ID.get(id);
    }

    /**
     * Builds a 10-card starter deck tailored to the 3 active heroes.
     * For the default Hakuto/Sekien/Shadow squad, yields the classic 10 starter cards.
     */
    public static List<Card> createStarterDeck(String[] squadHeroIds) {
        List<Card> deck = new ArrayList<Card>(10);
        deck.add(byId("gale_push"));
        deck.add(byId("tidal"));
        deck.add(byId("tree_mend"));

        boolean hasHakuto = false;
        boolean hasSekien = false;
        boolean hasAoiro = false;
        if (squadHeroIds != null) {
            for (String heroId : squadHeroIds) {
                if ("hakuto".equals(heroId)) {
                    deck.add(byId("frost_lance"));
                    deck.add(byId("ice_ward"));
                    hasHakuto = true;
                } else if ("sekien".equals(heroId)) {
                    deck.add(byId("ember_bolt"));
                    deck.add(byId("wildfire"));
                    hasSekien = true;
                } else if ("shadow".equals(heroId)) {
                    deck.add(byId("rift_step"));
                    deck.add(byId("shadow_lash"));
                } else if ("aoiro".equals(heroId)) {
                    deck.add(byId("venom_thorn"));
                    deck.add(byId("vine_snare"));
                    hasAoiro = true;
                } else if ("kaijin".equals(heroId)) {
                    deck.add(byId("ashen_blade"));
                    deck.add(byId("ash_echo"));
                }
            }
        }

        // Fill up to 10 cards with a hero-synergy finisher
        if (deck.size() < 10) {
            if (hasHakuto) {
                deck.add(byId("blizzard"));
            } else if (hasSekien) {
                deck.add(byId("phoenix"));
            } else if (hasAoiro) {
                deck.add(byId("venom_thorn"));
            } else {
                deck.add(byId("ashen_blade"));
            }
        }
        while (deck.size() < 10) {
            deck.add(byId("frost_lance"));
        }
        return deck;
    }

    /**
     * Rolls {@code count} distinct draftable cards from the 14-card draft pool,
     * preferring rare/epic cards when {@code preferHighRarity} is true (e.g. Elite rewards).
     */
    public static List<Card> rollDraftChoices(int count, boolean preferHighRarity, String[] squadHeroIds, Random rng) {
        List<Card> pool = new ArrayList<Card>();
        for (Card c : DRAFT_POOL) {
            if (!preferHighRarity || c.rarity >= RARITY_RARE) {
                pool.add(c);
            }
        }
        if (pool.size() < count) {
            pool.clear();
            pool.addAll(DRAFT_POOL);
        }

        List<Card> result = new ArrayList<Card>();
        int limit = Math.min(count, pool.size());
        for (int i = 0; i < limit; i++) {
            int pick = weightedPickIndex(pool, squadHeroIds, rng);
            result.add(pool.remove(pick));
        }
        return result;
    }

    /**
     * Picks a single random Epic card for special events.
     */
    public static Card rollRandomEpic(Random rng) {
        List<Card> epics = new ArrayList<Card>();
        for (Card c : DRAFT_POOL) {
            if (c.rarity == RARITY_EPIC) {
                epics.add(c);
            }
        }
        if (epics.isEmpty()) {
            return DRAFT_POOL.get(rng.nextInt(DRAFT_POOL.size()));
        }
        return epics.get(rng.nextInt(epics.size()));
    }

    private static int weightedPickIndex(List<Card> pool, String[] squadHeroIds, Random rng) {
        int totalWeight = 0;
        int[] weights = new int[pool.size()];
        for (int i = 0; i < pool.size(); i++) {
            Card c = pool.get(i);
            int w = 2;
            if (c.heroTag != null && squadHeroIds != null) {
                for (String h : squadHeroIds) {
                    if (c.heroTag.equals(h)) {
                        w += 2;
                        break;
                    }
                }
            }
            weights[i] = w;
            totalWeight += w;
        }
        int roll = rng.nextInt(Math.max(1, totalWeight));
        int acc = 0;
        for (int i = 0; i < weights.length; i++) {
            acc += weights[i];
            if (roll < acc) {
                return i;
            }
        }
        return 0;
    }

    /**
     * Returns the Forge-upgraded ("+") version of a card. Idempotent if already upgraded.
     */
    public static Card upgrade(Card c) {
        if (c == null || c.upgraded) {
            return c;
        }
        int newCost = c.cost;
        int newPower = c.power + (c.aoe ? 3 : 4);
        int newRange = c.range;
        int newFrost = c.frostApply;
        int newBurn = c.burnApply;
        int newPoison = c.poisonApply;
        int newRoot = c.rootApply;
        int newVuln = c.vulnerableApply;
        int newDraw = c.drawCount;
        int newEnergy = c.energyGain;
        int newUlt = c.ultBonus;

        if ("frost_lance".equals(c.id)) {
            newPower = 11;
            newFrost = 2;
        } else if ("ice_ward".equals(c.id)) {
            newPower = 11;
        } else if ("ember_bolt".equals(c.id)) {
            newPower = 13;
            newBurn = 3;
        } else if ("wildfire".equals(c.id)) {
            newPower = 10;
            newBurn = 2;
        } else if ("rift_step".equals(c.id)) {
            newPower = 11;
            newVuln = 1;
        } else if ("shadow_lash".equals(c.id)) {
            newPower = 14;
            newVuln = 2;
        } else if ("gale_push".equals(c.id)) {
            newPower = 8;
            newDraw = 1;
        } else if ("tidal".equals(c.id)) {
            newPower = 9;
        } else if ("tree_mend".equals(c.id)) {
            newPower = 13;
            newUlt = 10;
        } else if ("blizzard".equals(c.id)) {
            newPower = 9;
            newFrost = 2;
        } else if ("phoenix".equals(c.id)) {
            newPower = 16;
            newBurn = 3;
        } else if ("shatter".equals(c.id)) {
            newPower = 18;
        } else if ("venom_thorn".equals(c.id)) {
            newPower = 9;
            newPoison = 5;
        } else if ("vine_snare".equals(c.id)) {
            newPower = 8;
            newPoison = 3;
        } else if ("ashen_blade".equals(c.id)) {
            newPower = 13;
        } else if ("ash_echo".equals(c.id)) {
            newPower = 10;
            newDraw = 2;
        } else if ("deploy_campfire".equals(c.id)) {
            newCost = 0;
            newPower = 6;
        } else if ("build_spikes".equals(c.id)) {
            newPower = 10;
        } else if ("star_turret".equals(c.id)) {
            newPower = 8;
        } else if ("glacial_spear".equals(c.id)) {
            newPower = 15;
            newFrost = 3;
        } else if ("solar_eruption".equals(c.id)) {
            newCost = 2;
            newPower = 19;
            newBurn = 4;
        } else if ("phantom_feint".equals(c.id)) {
            newPower = 7;
            newVuln = 3;
        } else if ("starlight_surge".equals(c.id)) {
            newPower = 6;
            newEnergy = 2;
            newUlt = 25;
        } else if ("blight_bloom".equals(c.id)) {
            newPower = 10;
            newPoison = 4;
        }

        return new Card(c.id, c.nameKey, c.descKey, c.element,
                newCost, newPower, newRange, c.iconCellX, c.iconCellY,
                c.aoe, c.allyTarget, c.knockback,
                true, c.rarity, c.shopCost,
                newFrost, newBurn, newPoison, newRoot, newVuln,
                newDraw, newEnergy, c.deployStructure,
                c.trueDamage, c.teleportCaster, c.shatterBonus, c.detonatePoison,
                newUlt, c.heroTag, c.exhaust);
    }
}
