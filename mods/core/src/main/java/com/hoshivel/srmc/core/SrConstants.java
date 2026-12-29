package com.hoshivel.srmc.core;

/**
 * Shared constants for Shattered Realms (sr-mc) legacy Forge mods.
 */
public final class SrConstants {
    public static final String MOD_ID = "sr_mc";
    public static final String MOD_NAME = "Shattered Realms";
    public static final String VERSION = "0.2.0";
    public static final String HOMEPAGE_URL = "https://sr.hoshivel.com/?utm_source=sr_mc";
    public static final String DEMO_URL = "https://demo.sr.hoshivel.com/?utm_source=sr_mc";

    public static final String RUNE_NBT_KEY = "sr_rune";
    public static final String RUNE_FLAME = "flame";
    public static final String RUNE_FROST = "frost";
    public static final String RUNE_WALL = "wall";
    public static final String RUNE_VINE = "vine";

    public static final String TAG_ARENA_MOB = "sr_arena_mob";
    public static final String TAG_BOSS = "sr_boss";

    public static final int VICTORY_RETURN_TICKS = 100;

    private SrConstants() {
    }

    public static String runeDisplayName(String runeId) {
        if (RUNE_FLAME.equals(runeId)) return "赤焰 · 烈焰符印";
        if (RUNE_FROST.equals(runeId)) return "白棠 · 寒霜符印";
        if (RUNE_WALL.equals(runeId)) return "碎界 · 築牆符印";
        if (RUNE_VINE.equals(runeId)) return "青蘿 · 荊棘符印";
        return runeId;
    }

    public static String runeLore(String runeId) {
        if (RUNE_FLAME.equals(runeId)) return "右鍵施放烈焰，點燃草木、蒸發水流、引爆荊棘";
        if (RUNE_FROST.equals(runeId)) return "右鍵凝結水面成冰橋，滅火生霧並凍結碎裂敵人";
        if (RUNE_WALL.equals(runeId)) return "右鍵升起 3x3 暫時石磚掩體，12 秒後自動復原";
        if (RUNE_VINE.equals(runeId)) return "右鍵喚出荊棘纏繞毒傷敵人，配赤焰觸發燃爆";
        return "";
    }

    public static int runeCooldownTicks(String runeId) {
        if (RUNE_FLAME.equals(runeId)) return ElementalRules.COOLDOWN_FLAME;
        if (RUNE_FROST.equals(runeId)) return ElementalRules.COOLDOWN_FROST;
        if (RUNE_WALL.equals(runeId)) return ElementalRules.COOLDOWN_WALL;
        if (RUNE_VINE.equals(runeId)) return ElementalRules.COOLDOWN_VINE;
        return 12;
    }
}
