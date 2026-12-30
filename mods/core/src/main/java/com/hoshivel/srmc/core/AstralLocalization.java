package com.hoshivel.srmc.core;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * Four-locale UI dictionary (en, zh_tw, zh_cn, ja) with exact key parity.
 */
public final class AstralLocalization {
    public enum Locale {
        EN, ZH_TW, ZH_CN, JA;

        public static Locale fromMcCode(String code) {
            if (code == null) {
                return ZH_TW;
            }
            String lower = code.toLowerCase();
            if (lower.startsWith("zh_tw") || lower.startsWith("zh_hk") || lower.startsWith("zh_mo")) {
                return ZH_TW;
            }
            if (lower.startsWith("zh")) {
                return ZH_CN;
            }
            if (lower.startsWith("ja")) {
                return JA;
            }
            return EN;
        }

        public Locale next() {
            Locale[] vals = values();
            return vals[(ordinal() + 1) % vals.length];
        }

        public String badge() {
            switch (this) {
                case ZH_TW: return "繁";
                case ZH_CN: return "简";
                case JA: return "日";
                default: return "EN";
            }
        }
    }

    private static final Map<String, String> EN = new HashMap<String, String>();
    private static final Map<String, String> ZH_TW = new HashMap<String, String>();
    private static final Map<String, String> ZH_CN = new HashMap<String, String>();
    private static final Map<String, String> JA = new HashMap<String, String>();

    static {
        put("title.main", "SHATTERED REALMS", "碎界星樞", "碎界星枢", "砕界星枢");
        put("title.sub", "Astral Tabletop & Miniature Sandbox", "微縮立體沙盤", "微缩立体沙盘", "ミニチュア立体盤");
        put("title.play", "PLAY EXPEDITION", "星途破局", "星途破局", "星途破局");
        put("title.sandbox", "GOD SANDBOX", "創世沙盤", "创世沙盘", "創世沙盤");
        put("title.codex", "CODEX & PORTAL", "星樞圖鑑", "星枢图鉴", "星枢図鑑");
        put("title.hint", "Press ESC to return to world · Drag or click tiles", "ESC 返回世界 · 點擊或拖曳浮島地格互動", "ESC 返回世界 · 点击或拖拽浮岛地格互动", "ESCで戻る · クリック/ドラッグで操作");

        put("tab.home", "HOME", "星樞", "星枢", "星枢");
        put("tab.expedition", "TACTICS", "破局", "破局", "破局");
        put("tab.map", "TREE MAP", "星圖", "星图", "星図");
        put("tab.sandbox", "SANDBOX", "沙盤", "沙盘", "沙盤");
        put("tab.codex", "CODEX", "圖鑑", "图鉴", "図鑑");

        put("hud.turn", "TURN", "回合", "回合", "ターン");
        put("hud.energy", "AP", "星力", "星力", "星力");
        put("hud.end_turn", "END TURN", "結束回合", "结束回合", "ターン終了");
        put("hud.next_node", "WORLD TREE", "前往星圖", "前往星图", "星図へ");
        put("hud.retry", "RETRY", "重開", "重开", "再挑戦");
        put("hud.victory", "NODE CLEARED", "星節點淨化", "星节点净化", "星節点浄化");
        put("hud.defeat", "PARTY FALLEN", "星火暫熄", "星火暂熄", "星火消滅");

        put("hero.hakuto", "Hakuto", "白棠", "白棠", "白棠");
        put("hero.sekien", "Sekien", "赤炎", "赤炎", "赤炎");
        put("hero.shadow", "Shadow", "暗影", "暗影", "暗影");

        put("card.frost_lance", "Frost Lance", "霜槍", "霜枪", "霜槍");
        put("card.blizzard", "Blizzard", "暴雪", "暴雪", "吹雪");
        put("card.ice_ward", "Ice Ward", "冰盾", "冰盾", "氷盾");
        put("card.ember_bolt", "Ember Bolt", "火彈", "火弹", "火弾");
        put("card.wildfire", "Wildfire", "燎原", "燎原", "燎原");
        put("card.phoenix", "Phoenix", "熾羽", "炽羽", "熾羽");
        put("card.rift_step", "Rift Step", "裂躍", "裂跃", "裂躍");
        put("card.shadow_lash", "Void Lash", "暗蝕", "暗蚀", "暗蝕");
        put("card.gale_push", "Gale Push", "疾風", "疾风", "疾風");
        put("card.tidal", "Tidal Wave", "潮湧", "潮涌", "潮湧");
        put("card.shatter", "Shatter", "碎界", "碎界", "砕界");
        put("card.tree_mend", "Tree Mend", "樹癒", "树愈", "樹癒");

        put("map.title", "SHATTERED REALMS TREE", "碎界樹星圖", "碎界树星图", "砕界樹星図");
        put("map.battle", "SKIRMISH", "星戰", "星战", "星戦");
        put("map.rest", "SANCTUARY", "休整", "休整", "休息");
        put("map.relic", "ASTRAL RELIC", "星遺物", "星遗物", "星遺物");
        put("map.boss", "COLOSSUS", "星穹巨像", "星穹巨像", "星穹巨像");

        put("brush.raise", "Raise", "抬升", "抬升", "隆起");
        put("brush.lower", "Lower", "鑿低", "凿低", "掘削");
        put("brush.water", "Water", "注水", "注水", "注水");
        put("brush.frost", "Frost", "降雪", "降雪", "降雪");
        put("brush.fire", "Fire", "點火", "点火", "点火");
        put("brush.forest", "Forest", "育林", "育林", "育林");
        put("brush.wind", "Wind", "吹風", "吹风", "強風");
        put("brush.bolt", "Bolt", "落雷", "落雷", "落雷");
        put("brush.rift", "Rift", "裂隙", "裂隙", "裂隙");
        put("brush.sun", "Sun Clan", "炎裔", "炎裔", "炎裔");
        put("brush.ice", "Frost Clan", "霜裔", "霜裔", "霜裔");
        put("brush.void", "Void Clan", "影裔", "影裔", "影裔");

        put("preset.twin", "Twin Peaks", "雙峰", "双峰", "双峰");
        put("preset.verdant", "Verdant Isle", "翠島", "翠岛", "翠島");
        put("preset.caldera", "Caldera", "火口", "火口", "火口");
        put("preset.spire", "Frost Spire", "冰塔", "冰塔", "氷塔");

        put("sandbox.pop", "POP", "聚落", "聚落", "聚落");
        put("sandbox.rain", "CLOUDS", "雲層", "云层", "雲層");
        put("sandbox.speed", "SPEED", "流速", "流速", "速度");
        put("sandbox.reset", "PRESET", "切換地形", "切换地形", "地形切替");

        put("codex.title", "ELEMENTAL REACTIONS", "元素連鎖劇院", "元素连锁剧场", "元素連鎖劇場");
        put("codex.r_melt", "Fire + Snow → Melt Stream", "火+雪 → 融雪溪流", "火+雪 → 融雪溪流", "火+雪 → 融雪流");
        put("codex.r_steam", "Fire + Water → Steam Burst", "火+水 → 蒸氣擴散", "火+水 → 蒸汽扩散", "火+水 → 蒸気拡散");
        put("codex.r_wild", "Fire + Forest → Wildfire", "火+林 → 燎原蔓延", "火+林 → 燎原蔓延", "火+林 → 延焼火災");
        put("codex.r_freeze", "Frost + Water → Flash Ice", "霜+水 → 驟凍冰橋", "霜+水 → 骤冻冰桥", "霜+水 → 凍結氷床");
        put("codex.r_push", "Wind + Edge → Void Fall", "風+懸崖 → 墜落重創", "风+悬崖 → 坠落重创", "風+崖 → 落下大傷");

        put("portal.title", "OFFICIAL PORTALS", "官方傳送門", "官方传送门", "公式ポータル");
        put("portal.demo", "Web Tactical Demo (No Login)", "免登入網頁試玩版", "免登录网页试玩版", "Web体験版 (登録不要)");
        put("portal.site", "Shattered Realms Official Site", "碎界官方網站", "碎界官方网站", "砕界 公式サイト");
        put("portal.repo", "sr-mc GitHub Repository", "sr-mc 專案倉庫", "sr-mc 项目仓库", "sr-mc GitHub");
        put("portal.hub", "Hoshivel Ecosystem Hub", "Hoshivel 生態總覽", "Hoshivel 生态总览", "Hoshivel エコシステム");
        put("portal.issues", "Report Feedback / Issues", "問題回報與建議", "问题反馈与建议", "不具合報告・要望");
        put("portal.copied", "Opened portal confirmation", "已請求開啟連結", "已请求打开链接", "リンク確認を表示");
    }

    private static void put(String key, String en, String zhTw, String zhCn, String ja) {
        EN.put(key, en);
        ZH_TW.put(key, zhTw);
        ZH_CN.put(key, zhCn);
        JA.put(key, ja);
    }

    public static String tr(Locale locale, String key) {
        Map<String, String> m = mapFor(locale);
        String v = m.get(key);
        if (v != null) {
            return v;
        }
        String fallback = EN.get(key);
        return fallback != null ? fallback : key;
    }

    public static Set<String> keys() {
        return Collections.unmodifiableSet(EN.keySet());
    }

    public static boolean hasExactParity() {
        return EN.keySet().equals(ZH_TW.keySet())
                && EN.keySet().equals(ZH_CN.keySet())
                && EN.keySet().equals(JA.keySet());
    }

    private static Map<String, String> mapFor(Locale locale) {
        if (locale == null) {
            return ZH_TW;
        }
        switch (locale) {
            case ZH_TW: return ZH_TW;
            case ZH_CN: return ZH_CN;
            case JA: return JA;
            default: return EN;
        }
    }

    private AstralLocalization() {
    }
}
