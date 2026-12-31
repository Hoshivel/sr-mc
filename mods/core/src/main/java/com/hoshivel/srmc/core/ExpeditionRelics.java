package com.hoshivel.srmc.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Catalog of 12 game-changing relics for Shattered Realms Expedition v2.0.0.
 * Pure Java 8 (no AWT/ImageIO), deterministic rolling, immutable relic metadata.
 */
public final class ExpeditionRelics {
    public static final String FROST_MIRROR = "frost_mirror";
    public static final String PHOENIX_ASH = "phoenix_ash";
    public static final String RIFT_COMPASS = "rift_compass";
    public static final String STAR_FURNACE = "star_furnace";
    public static final String TIDE_BELL = "tide_bell";
    public static final String THORN_CROWN = "thorn_crown";
    public static final String EMBER_WATCH = "ember_watch";
    public static final String SKY_PLUME = "sky_plume";
    public static final String HIGHGROUND_LENS = "highground_lens";
    public static final String CHAIN_CORE = "chain_core";
    public static final String TREE_SPROUT = "tree_sprout";
    public static final String VOID_PRISM = "void_prism";

    public static final class Relic {
        public final String id;
        public final String nameKey;
        public final String descKey;
        public final int iconCellX;
        public final int iconCellY;
        public final int accentArgb;
        public final int shopCost;

        public Relic(String id, String nameKey, String descKey,
                     int iconCellX, int iconCellY, int accentArgb, int shopCost) {
            this.id = id;
            this.nameKey = nameKey;
            this.descKey = descKey;
            this.iconCellX = iconCellX;
            this.iconCellY = iconCellY;
            this.accentArgb = accentArgb;
            this.shopCost = shopCost;
        }
    }

    private static final List<Relic> ALL;
    private static final Map<String, Relic> BY_ID;

    static {
        List<Relic> list = new ArrayList<Relic>();
        // Align each relic with its matching sprite cell on astral_sheet.png
        list.add(new Relic(FROST_MIRROR, "relic.frost_mirror", "relic.frost_mirror.desc", 0, 7, 0xFF73C9FF, 45));
        list.add(new Relic(PHOENIX_ASH, "relic.phoenix_ash", "relic.phoenix_ash.desc", 1, 7, 0xFFFF8C24, 45));
        list.add(new Relic(RIFT_COMPASS, "relic.rift_compass", "relic.rift_compass.desc", 2, 7, 0xFFB88CFF, 50));
        list.add(new Relic(STAR_FURNACE, "relic.star_furnace", "relic.star_furnace.desc", 0, 2, 0xFFFFE670, 65));
        list.add(new Relic(TIDE_BELL, "relic.tide_bell", "relic.tide_bell.desc", 2, 2, 0xFF43CBE0, 45));
        list.add(new Relic(THORN_CROWN, "relic.thorn_crown", "relic.thorn_crown.desc", 3, 7, 0xFF64BD65, 40));
        list.add(new Relic(EMBER_WATCH, "relic.ember_watch", "relic.ember_watch.desc", 4, 7, 0xFFFFB84D, 50));
        list.add(new Relic(SKY_PLUME, "relic.sky_plume", "relic.sky_plume.desc", 3, 2, 0xFFB5FFFF, 45));
        list.add(new Relic(HIGHGROUND_LENS, "relic.highground_lens", "relic.highground_lens.desc", 15, 2, 0xFFFFF0B3, 50));
        list.add(new Relic(CHAIN_CORE, "relic.chain_core", "relic.chain_core.desc", 4, 2, 0xFF43CBE0, 55));
        list.add(new Relic(TREE_SPROUT, "relic.tree_sprout", "relic.tree_sprout.desc", 5, 7, 0xFFB5EB8D, 40));
        list.add(new Relic(VOID_PRISM, "relic.void_prism", "relic.void_prism.desc", 5, 2, 0xFF9D5EFF, 55));

        Map<String, Relic> map = new LinkedHashMap<String, Relic>();
        for (Relic r : list) {
            map.put(r.id, r);
        }
        ALL = Collections.unmodifiableList(list);
        BY_ID = Collections.unmodifiableMap(map);
    }

    private ExpeditionRelics() {
    }

    public static List<Relic> all() {
        return ALL;
    }

    public static Relic byId(String id) {
        if (id == null) {
            return null;
        }
        return BY_ID.get(id);
    }

    public static boolean containsId(List<Relic> list, String id) {
        if (list == null || id == null) {
            return false;
        }
        for (Relic r : list) {
            if (id.equals(r.id)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Rolls up to {@code count} distinct relics not yet present in {@code owned}.
     */
    public static List<Relic> rollUnowned(List<Relic> owned, int count, Random rng) {
        List<Relic> pool = new ArrayList<Relic>();
        for (Relic r : ALL) {
            if (!containsId(owned, r.id)) {
                pool.add(r);
            }
        }
        List<Relic> result = new ArrayList<Relic>();
        int limit = Math.min(count, pool.size());
        for (int i = 0; i < limit; i++) {
            int pick = rng.nextInt(pool.size());
            result.add(pool.remove(pick));
        }
        return result;
    }
}
