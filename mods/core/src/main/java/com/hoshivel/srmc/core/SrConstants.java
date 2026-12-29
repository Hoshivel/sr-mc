package com.hoshivel.srmc.core;

/**
 * Shared constants for Shattered Realms (sr-mc) legacy Forge mods.
 */
public final class SrConstants {
    public static final String MOD_ID = "sr_mc";
    public static final String MOD_NAME = "Shattered Realms";
    public static final String VERSION = "0.3.0";
    public static final String HOMEPAGE_URL = "https://sr.hoshivel.com/?utm_source=sr_mc";
    public static final String DEMO_URL = "https://demo.sr.hoshivel.com/?utm_source=sr_mc";
    public static final String GUI_DEMO_URL = "https://demo.sr.hoshivel.com/?utm_source=sr_mc&utm_medium=mod_gui";
    public static final String GUI_HOMEPAGE_URL = "https://sr.hoshivel.com/?utm_source=sr_mc&utm_medium=mod_gui";
    public static final String CHAT_DEMO_URL = "https://demo.sr.hoshivel.com/?utm_source=sr_mc&utm_medium=chat";
    public static final String CHAT_HOMEPAGE_URL = "https://sr.hoshivel.com/?utm_source=sr_mc&utm_medium=chat";
    public static final String ABOUT_DEMO_URL = "https://demo.sr.hoshivel.com/?utm_source=sr_mc&utm_medium=mod_about";
    public static final String ABOUT_HOMEPAGE_URL = "https://sr.hoshivel.com/?utm_source=sr_mc&utm_medium=mod_about";
    public static final String SR_MINI_URL = "https://github.com/Hoshivel/sr-mini";
    public static final String SR_WALLPAPER_URL = "https://github.com/Hoshivel/sr-wallpaper";
    public static final String ISSUES_URL = "https://github.com/Hoshivel/sr-mc/issues";

    public static final String RUNE_NBT_KEY = "sr_rune";
    public static final String RUNE_FLAME = "flame";
    public static final String RUNE_FROST = "frost";
    public static final String RUNE_WALL = "wall";
    public static final String RUNE_VINE = "vine";
    public static final String RUNE_RIFT = "rift";

    public static final int BLESSING_NONE = 0;
    public static final int BLESSING_WILDFIRE = 1;
    public static final int BLESSING_PERMAFROST = 2;
    public static final int BLESSING_SWIFT = 3;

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
        if (RUNE_RIFT.equals(runeId)) return "界躍 · 震退符印";
        return runeId;
    }

    public static String runeLore(String runeId) {
        if (RUNE_FLAME.equals(runeId)) return "右鍵施放烈焰，點燃草木、蒸發水流、引爆荊棘";
        if (RUNE_FROST.equals(runeId)) return "右鍵凝結水面成冰橋，滅火生霧並凍結碎裂敵人";
        if (RUNE_WALL.equals(runeId)) return "右鍵升起 3x3 暫時石磚掩體，12 秒後自動復原";
        if (RUNE_VINE.equals(runeId)) return "右鍵喚出荊棘纏繞毒傷敵人，配赤焰觸發燃爆";
        if (RUNE_RIFT.equals(runeId)) return "右鍵震退前方敵人，撞牆暈眩、墜淵即殺、遇火燃爆";
        return "";
    }

    public static int runeCooldownTicks(String runeId) {
        if (RUNE_FLAME.equals(runeId)) return ElementalRules.COOLDOWN_FLAME;
        if (RUNE_FROST.equals(runeId)) return ElementalRules.COOLDOWN_FROST;
        if (RUNE_WALL.equals(runeId)) return ElementalRules.COOLDOWN_WALL;
        if (RUNE_VINE.equals(runeId)) return ElementalRules.COOLDOWN_VINE;
        if (RUNE_RIFT.equals(runeId)) return ElementalRules.COOLDOWN_RIFT;
        return 12;
    }

    public static String blessingDisplayName(int blessing) {
        if (blessing == BLESSING_WILDFIRE) return "野火增幅";
        if (blessing == BLESSING_PERMAFROST) return "永凍碎裂";
        if (blessing == BLESSING_SWIFT) return "疾風躍動";
        return "無";
    }

    public static String blessingDescription(int blessing) {
        if (blessing == BLESSING_WILDFIRE) return "烈焰與燃爆傷害提升";
        if (blessing == BLESSING_PERMAFROST) return "寒霜碎裂傷害提升並延長凍結";
        if (blessing == BLESSING_SWIFT) return "賦予迅捷效果並縮短符印冷卻";
        return "";
    }
}
