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
        // --- Title & Top Chrome (v1 preserved + v2) ---
        put("title.main", "SHATTERED REALMS", "碎界星樞", "碎界星枢", "砕界星枢");
        put("title.sub", "Astral Tabletop & Miniature Sandbox", "微縮立體沙盤", "微缩立体沙盘", "ミニチュア立体盤");
        put("title.play", "PLAY EXPEDITION", "星途破局", "星途破局", "星途破局");
        put("title.sandbox", "GOD SANDBOX", "創世沙盤", "创世沙盘", "創世沙盤");
        put("title.codex", "CODEX & TRIALS", "圖鑑試煉", "图鉴试炼", "図鑑・試練");
        put("title.hint", "Press ESC to return to world · Drag or click tiles", "ESC 返回世界 · 點擊或拖曳浮島地格互動", "ESC 返回世界 · 点击或拖拽浮岛地格互动", "ESCで戻る · クリック/ドラッグで操作");
        put("title.squad", "SQUAD", "陣容", "阵容", "編成");

        put("tab.home", "HOME", "星樞", "星枢", "星枢");
        put("tab.expedition", "TACTICS", "破局", "破局", "破局");
        put("tab.map", "TREE MAP", "星圖", "星图", "星図");
        put("tab.sandbox", "SANDBOX", "沙盤", "沙盘", "沙盤");
        put("tab.codex", "CODEX", "圖鑑", "图鉴", "図鑑");

        // --- Expedition HUD (v1 preserved + v2) ---
        put("hud.turn", "TURN", "回合", "回合", "ターン");
        put("hud.energy", "AP", "星力", "星力", "星力");
        put("hud.end_turn", "END TURN", "結束回合", "结束回合", "ターン終了");
        put("hud.next_node", "WORLD TREE", "前往星圖", "前往星图", "星図へ");
        put("hud.retry", "RETRY", "重開", "重开", "再挑戦");
        put("hud.victory", "NODE CLEARED", "星節點淨化", "星节点净化", "星節点浄化");
        put("hud.run_victory", "EXPEDITION CLEARED", "星途破局通關", "星途破局通关", "星途踏破");
        put("hud.defeat", "PARTY FALLEN", "星火暫熄", "星火暂熄", "星火消滅");
        put("hud.move", "MOVE", "移動", "移动", "移動");
        put("hud.ult", "ULT", "終結技", "终结技", "奥義");
        put("hud.shards", "SHARDS", "星塵", "星尘", "星片");
        put("hud.relics", "RELICS", "星遺物", "星遗物", "遺物");
        put("hud.squad", "SWITCH SQUAD", "切換陣容", "切换阵容", "編成切替");
        put("hud.deck", "DECK", "牌庫", "牌库", "山札");
        put("hud.high_ground", "HIGH GROUND +25%", "高地壓制 +25%", "高地压制 +25%", "高所 +25%");
        put("hud.phase2", "COLOSSUS PHASE II", "巨像二階段", "巨像二阶段", "巨像フェーズII");

        // --- 5 Shattered Realms Heroes, Passives, Ultimates & Squads ---
        put("hero.hakuto", "Hakuto", "白棠", "白棠", "白棠");
        put("hero.sekien", "Sekien", "赤炎", "赤炎", "赤炎");
        put("hero.shadow", "Shadow", "暗影", "暗影", "暗影");
        put("hero.aoiro", "Aoiro", "青蘿", "青萝", "青蘿");
        put("hero.kaijin", "Kaijin", "灰燼", "灰烬", "灰燼");

        put("passive.hakuto", "3 Frost stacks Freeze target", "3層霜印觸發凍結與碎冰", "3层霜印触发冻结与碎冰", "霜3層で凍結＆砕氷");
        put("passive.sekien", "Phoenix Rebirth at 35% HP + Burn", "致命火鳳重生與灼燒蔓延", "致命火凤重生与灼烧蔓延", "鳳凰再生＆炎上付与");
        put("passive.shadow", "Flank/High +35%, +1 step on kill", "側背高地+35%，擊殺免費步", "侧背高地+35%，击杀免费步", "背後高所+35%・撃破歩");
        put("passive.aoiro", "Venom Bloom Poison + Forest Root", "劇毒疊層與林地纏繞禁足", "剧毒叠层与林地缠绕禁足", "毒蓄積＆森地拘束");
        put("passive.kaijin", "Every 3rd card +1 AP & +4 Shield", "每3張牌回1星力並獲4護盾", "每3张牌回1星力并获4护盾", "3枚毎にAP+1＆盾+4");

        put("ult.hakuto", "Frost Nova", "霜星新星", "霜星新星", "フロストノヴァ");
        put("ult.sekien", "Solar Flare", "赤日耀斑", "赤日耀斑", "ソーラーフレア");
        put("ult.shadow", "Phantom Eclipse", "幻影日蝕", "幻影日蚀", "ファントム日蝕");
        put("ult.aoiro", "Starroot Overgrowth", "星藤蔓生", "星藤蔓生", "星根繁茂");
        put("ult.kaijin", "Ashen Severance", "灰燼裁斷", "灰烬裁断", "灰燼裁断");

        put("squad.classic", "Frost · Flame · Void", "白棠 · 赤炎 · 暗影", "白棠 · 赤炎 · 暗影", "白棠・赤炎・暗影");
        put("squad.permafrost_venom", "Frost · Venom · Ash", "白棠 · 青蘿 · 灰燼", "白棠 · 青萝 · 灰烬", "白棠・青蘿・灰燼");
        put("squad.wildfire_blight", "Flame · Venom · Void", "赤炎 · 青蘿 · 暗影", "赤炎 · 青萝 · 暗影", "赤炎・青蘿・暗影");
        put("squad.astral_furnace", "Frost · Flame · Ash", "白棠 · 赤炎 · 灰燼", "白棠 · 赤炎 · 灰烬", "白棠・赤炎・灰燼");
        put("squad.eclipse_roots", "Void · Venom · Ash", "暗影 · 青蘿 · 灰燼", "暗影 · 青萝 · 灰烬", "暗影・青蘿・灰燼");

        // --- Enemies ---
        put("enemy.ember_brute", "Ember Brute", "熔火狂徒", "熔火狂徒", "炎の暴徒");
        put("enemy.frost_sentinel", "Frost Sentinel", "寒霜衛士", "寒霜卫士", "氷霜衛兵");
        put("enemy.rift_stalker", "Rift Stalker", "裂隙潛行者", "裂隙潜行者", "裂隙の狩人");
        put("enemy.corrupted_wolf", "Corrupted Wolf", "蝕霧魔狼", "蚀雾魔狼", "蝕霧狼");
        put("enemy.magma_golem", "Magma Golem", "熔岩魔像", "熔岩魔像", "溶岩ゴーレム");

        // --- 24 Expedition Cards (12 v1 preserved + 12 v2 + all 24 descriptions) ---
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
        put("card.venom_thorn", "Venom Thorn", "毒棘", "毒棘", "毒棘");
        put("card.vine_snare", "Vine Snare", "藤縛", "藤缚", "蔓縛");
        put("card.ashen_blade", "Ashen Blade", "灰刃", "灰刃", "灰刃");
        put("card.ash_echo", "Ash Echo", "餘燼迴響", "余烬回响", "灰の残響");
        put("card.deploy_campfire", "Campfire", "營火陣", "营火阵", "焚火設置");
        put("card.build_spikes", "Iron Spikes", "地刺陣", "地刺阵", "棘罠設置");
        put("card.star_turret", "Star Turret", "星光哨塔", "星光哨塔", "星光砲塔");
        put("card.glacial_spear", "Glacial Spear", "極冰長槍", "极冰长枪", "極氷槍");
        put("card.solar_eruption", "Solar Erupt", "日冕爆發", "日冕爆发", "日輪噴火");
        put("card.phantom_feint", "Shadow Feint", "幻步佯攻", "幻步佯攻", "幻影牽制");
        put("card.starlight_surge", "Star Surge", "星光湧動", "星光涌动", "星光奔流");
        put("card.blight_bloom", "Blight Bloom", "蝕毒綻放", "蚀毒绽放", "蝕毒開花");

        put("card.frost_lance.desc", "Frost hit + Frost stack", "寒霜傷害並疊加霜印", "寒霜伤害并叠加霜印", "氷撃＋霜印付与");
        put("card.blizzard.desc", "AoE Frost + chills tiles", "範圍暴雪並疊加霜印", "范围暴雪并叠加霜印", "範囲吹雪＋霜印");
        put("card.ice_ward.desc", "Grant Frost Shield to ally", "為友軍賦予寒冰護盾", "为友军赋予寒冰护盾", "味方に氷の盾を付与");
        put("card.ember_bolt.desc", "Fire hit + 2 Burn turns", "烈焰直擊並附加灼燒", "烈焰直击并附加灼烧", "炎撃＋炎上付与");
        put("card.wildfire.desc", "AoE Fire + ignites forest", "範圍火焰並點燃森林", "范围火焰并点燃森林", "範囲炎＋森林延焼");
        put("card.phoenix.desc", "Heavy Fire + Knockback + Burn", "熾羽重擊擊退並灼燒", "炽羽重击击退并灼烧", "強炎撃＋ノックバック");
        put("card.rift_step.desc", "Void strike + warp behind", "裂隙打擊並瞬移側背", "裂隙打击并瞬移侧背", "虚空撃＋背後転移");
        put("card.shadow_lash.desc", "High Void dmg + Vulnerable", "暗蝕高傷並賦予易傷", "暗蚀高伤并赋予易伤", "高虚空撃＋脆弱付与");
        put("card.gale_push.desc", "Push enemy off cliffs/spikes", "疾風擊退觸發墜崖地刺", "疾风击退触发坠崖地刺", "強風で崖・棘へ吹飛ばす");
        put("card.tidal.desc", "AoE Water surge + Knockback", "範圍潮湧注水並擊退", "范围潮涌注水并击退", "範囲水波＋吹飛ばし");
        put("card.shatter.desc", "Bonus dmg vs Frozen/Vuln", "對凍結或易傷目標重創", "对冻结或易伤目标重创", "凍結・脆弱に特効大撃");
        put("card.tree_mend.desc", "Heal ally & cleanse Burn/Poison", "治癒友軍並淨化灼毒", "治愈友军并净化灼毒", "回復＆炎上・毒解除");
        put("card.venom_thorn.desc", "Applies 3 Poison stacks", "毒棘穿刺施加3層劇毒", "毒棘穿刺施加3层剧毒", "毒3層を付与");
        put("card.vine_snare.desc", "Root 2 turns + Forest tile", "纏繞禁足並催生林地", "缠绕禁足并催生林地", "2T拘束＋森林化");
        put("card.ashen_blade.desc", "True damage piercing Shield", "灰刃真傷無視護盾", "灰刃真伤无视护盾", "盾貫通の固定ダメージ");
        put("card.ash_echo.desc", "Shield ally + draw 1 card", "賦予護盾並抽1張牌", "赋予护盾并抽1张牌", "盾付与＋1枚ドロー");
        put("card.deploy_campfire.desc", "Build Campfire (+HP aura)", "搭建營火每回合回血", "搭建营火每回合回血", "毎T回復する焚火を設置");
        put("card.build_spikes.desc", "Place Spikes trap on tile", "佈設地刺陷阱重創踏入者", "布设地刺陷阱重创踏入者", "踏むと痛む棘罠を設置");
        put("card.star_turret.desc", "Deploy auto-firing Star Turret", "架設自動射擊星光哨塔", "架设自动射击星光哨塔", "自動迎撃の星光砲塔");
        put("card.glacial_spear.desc", "2 Frost stacks + Shatter bonus", "極冰貫穿疊2霜並碎冰", "极冰贯穿叠2霜并碎冰", "霜2層＋砕氷ボーナス");
        put("card.solar_eruption.desc", "Huge AoE Fire + 3 Burn", "巨型烈焰爆發與強灼燒", "巨型烈焰爆发与强灼烧", "大範囲炎＋強炎上");
        put("card.phantom_feint.desc", "0 AP strike + Vuln + draw 1", "0費佯攻附易傷並抽牌", "0费佯攻附易伤并抽牌", "0AP攻撃＋脆弱＋1引");
        put("card.starlight_surge.desc", "0 AP: +AP, draw 2, Exhaust", "0費星湧回力抽2並消耗", "0费星涌回力抽2并消耗", "0AP: AP+・2引・消耗");
        put("card.blight_bloom.desc", "AoE Poison + instant bloom", "範圍施毒並立刻引爆毒傷", "范围施毒并立刻引爆毒伤", "範囲毒＋即時毒起爆");

        // --- 12 Relics ---
        put("relic.frost_mirror", "Frost Mirror", "寒鏡", "寒镜", "氷鏡");
        put("relic.frost_mirror.desc", "+1 Frost on Frost hits", "霜擊額外+1層霜印", "霜击额外+1层霜印", "氷撃で霜印+1");
        put("relic.phoenix_ash", "Phoenix Ash", "鳳灰", "凤灰", "鳳凰灰");
        put("relic.phoenix_ash.desc", "+3 dmg vs Burning", "對灼燒目標傷害+3", "对灼烧目标伤害+3", "炎上敵へ与ダメ+3");
        put("relic.rift_compass", "Rift Compass", "裂隙羅盤", "裂隙罗盘", "裂隙羅針");
        put("relic.rift_compass.desc", "First move/turn 0 AP", "每回合首次移動0星力", "每回合首次移动0星力", "毎T最初の移動0AP");
        put("relic.star_furnace", "Star Furnace", "星爐", "星炉", "星炉");
        put("relic.star_furnace.desc", "+1 Max AP permanently", "永久+1星力上限", "永久+1星力上限", "最大AP+1");
        put("relic.tide_bell", "Tide Bell", "潮音鈴", "潮音铃", "潮鈴");
        put("relic.tide_bell.desc", "Reactions heal +2 HP", "觸發元素連鎖全隊+2血", "触发元素连锁全队+2血", "元素連鎖で味方HP+2");
        put("relic.thorn_crown", "Thorn Crown", "荊棘冠", "荆棘冠", "茨の冠");
        put("relic.thorn_crown.desc", "Battle start +4 Shield", "開戰全隊+4盾並反傷", "开战全队+4盾并反伤", "開始時盾+4＆反撃");
        put("relic.ember_watch", "Ember Watch", "餘燼懷錶", "余烬怀表", "熾火時計");
        put("relic.ember_watch.desc", "+25% Ult & +15 start", "終結技充能+25%開戰+15", "终结技充能+25%开战+15", "奥義+25%・開始+15");
        put("relic.sky_plume", "Sky Plume", "天羽", "天羽", "蒼天羽");
        put("relic.sky_plume.desc", "+1 Card & Move range", "卡牌射程與移動步數+1", "卡牌射程与移动步数+1", "射程+1＆移動+1");
        put("relic.highground_lens", "High Lens", "高地透鏡", "高地透镜", "高所眼鏡");
        put("relic.highground_lens.desc", "High ground +45% dmg", "高地壓制增傷提升至45%", "高地压制增伤提升至45%", "高所補正を+45%に");
        put("relic.chain_core", "Chain Core", "連鎖核心", "连锁核心", "連鎖核");
        put("relic.chain_core.desc", "Reactions +4 splash", "元素連鎖對周圍濺射4傷", "元素连锁对周围溅射4伤", "連鎖時周囲へ4ダメ");
        put("relic.tree_sprout", "Tree Sprout", "碎界嫩芽", "碎界嫩芽", "樹の芽");
        put("relic.tree_sprout.desc", "+4 HP on node clear", "淨化節點後全隊回4血", "净化节点后全队回4血", "節点突破で味方HP+4");
        put("relic.void_prism", "Void Prism", "虛空稜鏡", "虚空棱镜", "虚空稜鏡");
        put("relic.void_prism.desc", "Draw +1 on Turn 1", "第1回合額外多抽1張牌", "第1回合额外多抽1张牌", "1T目の手札+1枚");

        // --- Constellation Map & Overlays ---
        put("map.title", "SHATTERED REALMS TREE", "碎界樹星圖", "碎界树星图", "砕界樹星図");
        put("map.battle", "SKIRMISH", "星戰", "星战", "星戦");
        put("map.elite", "ELITE", "菁英", "精英", "精鋭");
        put("map.rest", "SANCTUARY", "休整", "休整", "休息");
        put("map.relic", "RELIC", "星遺物", "星遗物", "遺物");
        put("map.shop", "ENVOY", "星使商店", "星使商店", "星使店");
        put("map.event", "EVENT", "奇遇", "奇遇", "奇遇");
        put("map.boss", "COLOSSUS", "星穹巨像", "星穹巨像", "星穹巨像");
        put("map.hint", "Click a glowing connected star node to advance", "點擊發光的相連星節點繼續遠征", "点击发光的相连星节点继续远征", "光る星節点をクリックして進む");

        put("shop.heal", "Party Mend", "隊伍治療", "队伍治疗", "全体回復");
        put("shop.upgrade", "Star Forge", "星火鍛造", "星火锻造", "星火鍛造");

        put("event.shrine.title", "STAR SHRINE OFFERING", "星光神壇獻祭", "星光神坛献祭", "星光祭壇の捧げ物");
        put("event.shrine.desc", "An ancient altar hums with astral resonance.", "古老祭壇閃耀著星塵微光，靜候旅人的抉擇。", "古老祭坛闪耀着星尘微光，静候旅人的抉择。", "古の祭壇が星光を放ち、選択を待っている。");
        put("event.shrine.opt0", "Blood Offering (-6 HP → Relic +20 Shards)", "獻血祈願 (-6血 → 獲星遺物+20星塵)", "献血祈愿 (-6血 → 获星遗物+20星尘)", "血の捧げ (-6HP → 遺物+20星片)");
        put("event.shrine.opt1", "Quiet Prayer (+6 HP & +4 Shield)", "靜默祈福 (全隊+6血 +4護盾)", "静默祈福 (全队+6血 +4护盾)", "静かな祈り (全体+6HP +4盾)");

        put("event.forge.title", "ANCIENT ASTRAL FORGE", "上古星火熔爐", "上古星火熔炉", "古代星火の鍛冶炉");
        put("event.forge.desc", "White-hot star embers await a blade to temper.", "炙熱星火仍未熄滅，足以淬鍊兩張戰技牌。", "炙热星火仍未熄灭，足以淬炼两张战技牌。", "白熱の星火が二枚の札を鍛え上げる力を秘める。");
        put("event.forge.opt0", "Temper Deck (15 Shards → Upgrade 2 Cards)", "淬鍊牌組 (15星塵 → 升級2張牌)", "淬炼牌组 (15星尘 → 升级2张牌)", "鍛造強化 (15星片 → 2枚強化)");
        put("event.forge.opt0_hp", "Blood Temper (-4 HP → Upgrade 2 Cards)", "燃血淬鍊 (-4血 → 升級2張牌)", "燃血淬炼 (-4血 → 升级2张牌)", "血の鍛造 (-4HP → 2枚強化)");
        put("event.forge.opt1", "Salvage Core (+35 Star Shards)", "回收星核 (+35星塵)", "回收星核 (+35星尘)", "炉心回収 (+35星片)");

        put("event.rift.title", "ECHO OF THE VOID", "虛空裂隙迴響", "虚空裂隙回响", "虚空の残響");
        put("event.rift.desc", "A shimmering portal offers forbidden power.", "震盪的虛空門扉內浮現失落的史詩戰技。", "震荡的虚空门扉内浮现失落的史诗战技。", "揺らぐ虚空の門が禁断の力を差し出す。");
        put("event.rift.opt0", "Reach Inside (-4 HP → Epic Card +15 Shards)", "伸手攫取 (-4血 → 史詩牌+15星塵)", "伸手攫取 (-4血 → 史诗牌+15星尘)", "手を伸ばす (-4HP → 史詩札+15星片)");
        put("event.rift.opt1", "Seal the Rift (+25 Ult Charge & +20 Shards)", "封印裂隙 (+25終結技充能 +20星塵)", "封印裂隙 (+25终结技充能 +20星尘)", "裂隙封印 (奥義+25＆+20星片)");

        put("overlay.draft.title", "CHOOSE A CARD FOR YOUR DECK", "選擇一張新牌加入牌組", "选择一张新牌加入牌组", "デッキに加える札を選択");
        put("overlay.draft.skip", "SKIP (+15 SHARDS)", "跳過 (+15星塵)", "跳过 (+15星尘)", "スキップ (+15星片)");
        put("overlay.relic.title", "CLAIM AN ASTRAL RELIC", "擇一星遺物同行", "择一星遗物同行", "星遺物を1つ獲得");
        put("overlay.relic.skip", "LEAVE", "離開", "离开", "立ち去る");
        put("overlay.shop.title", "STAR ENVOY MARKET", "星使行商市集", "星使行商市集", "星使の市");
        put("overlay.shop.leave", "DEPART", "啟程返回星圖", "启程返回星图", "星図へ戻る");
        put("overlay.shop.sold", "SOLD", "已售罄", "已售罄", "売切");
        put("overlay.event.title", "ASTRAL ENCOUNTER", "星途奇遇", "星途奇遇", "星途の奇遇");
        put("overlay.rest.title", "SANCTUARY CAMPFIRE", "碎界樹庇護營火", "碎界树庇护营火", "安らぎの焚火");
        put("overlay.rest.heal", "REST & MEND", "休整療傷", "休整疗伤", "休息と回復");
        put("overlay.rest.heal_desc", "Full HP + Revive + 6 Shield", "全隊回滿血復活並獲6護盾", "全队回满血复活并获6护盾", "全回復・蘇生＆盾+6");
        put("overlay.rest.forge", "FORGE CARD (+)", "星火鍛造 (+)", "星火锻造 (+)", "カード鍛造 (+)");
        put("overlay.rest.forge_desc", "Upgrade top card + 3 Shield", "強化高階牌並獲3護盾", "强化高阶牌并获3护盾", "札を強化＆盾+3");

        // --- God Sandbox 2.0 Brushes, Tips, Presets, Agents, Structures, Cataclysms, Eras ---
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

        put("brush.raise.tip", "Raise terrain elevation (+1)", "抬升地格高度 (+1)", "抬升地格高度 (+1)", "地形高度を+1隆起");
        put("brush.lower.tip", "Carve terrain (-1, water at 0)", "鑿低高度 (歸零成水域)", "凿低高度 (归零成水域)", "地形を掘削 (0で水)");
        put("brush.water.tip", "Pour water (quenches fire → steam)", "注水 (遇火生蒸氣雲)", "注水 (遇火生蒸汽云)", "注水 (火で蒸気発生)");
        put("brush.frost.tip", "Chill tile (freezes water → ice)", "降雪寒氣 (遇水結冰)", "降雪寒气 (遇水结冰)", "降雪 (水を凍結)");
        put("brush.fire.tip", "Ignite tile (melts snow / burns forest)", "點火 (融雪或引發燎原)", "点火 (融雪或引发燎原)", "点火 (融雪・森林延焼)");
        put("brush.forest.tip", "Grow verdant forest grove", "培育蒼翠森林", "培育苍翠森林", "森林を育成");
        put("brush.wind.tip", "Push clouds, flames & agents", "吹動雲層火勢與住民", "吹动云层火势与住民", "雲・炎・住民を吹く");
        put("brush.bolt.tip", "Strike lightning (damages beasts)", "落雷劈擊重創魔獸", "落雷劈击重创魔兽", "落雷で魔獣を撃つ");
        put("brush.rift.tip", "Carve Ruins (2nd click → Portal)", "鑿出遺跡 (再點建傳送門)", "凿出遗迹 (再点建传送门)", "遺跡化 (再クリックで門)");
        put("brush.sun.tip", "Claim Sun Clan & spawn settler", "插炎裔旗並召喚住民", "插炎裔旗并召唤住民", "炎裔領土＆住民召喚");
        put("brush.ice.tip", "Claim Frost Clan & spawn settler", "插霜裔旗並召喚住民", "插霜裔旗并召唤住民", "霜裔領土＆住民召喚");
        put("brush.void.tip", "Claim Void Clan & spawn settler", "插影裔旗並召喚住民", "插影裔旗并召唤住民", "影裔領土＆住民召喚");

        put("preset.twin", "Twin Peaks", "雙峰", "双峰", "双峰");
        put("preset.verdant", "Verdant Isle", "翠島", "翠岛", "翠島");
        put("preset.caldera", "Caldera", "火口", "火口", "火口");
        put("preset.spire", "Frost Spire", "冰塔", "冰塔", "氷塔");
        put("preset.archipelago", "Archipelago", "星群島", "星群岛", "星群島");
        put("preset.citadel", "Citadel", "星穹堡", "星穹堡", "星穹砦");

        put("sandbox.pop", "POP", "聚落", "聚落", "聚落");
        put("sandbox.rain", "CLOUDS", "雲層", "云层", "雲層");
        put("sandbox.speed", "SPEED", "流速", "流速", "速度");
        put("sandbox.reset", "PRESET", "切換地形", "切换地形", "地形切替");
        put("sandbox.agents", "AGENTS", "住民", "住民", "住民");
        put("sandbox.structs", "BUILDS", "建築", "建筑", "建築");
        put("sandbox.reactions", "CHAINS", "連鎖", "连锁", "連鎖");
        put("sandbox.miracles", "MIRACLES", "天災奇蹟", "天灾奇迹", "天災・奇跡");
        put("sandbox.save_bp", "SAVE", "存檔", "存档", "保存");
        put("sandbox.load_bp", "LOAD", "還原", "还原", "復元");
        put("sandbox.bp_saved", "Blueprint Saved", "藍圖已儲存", "蓝图已保存", "設計図を保存");
        put("sandbox.bp_loaded", "Blueprint Restored", "藍圖已還原", "蓝图已还原", "設計図を復元");
        put("sandbox.bp_empty", "No Blueprint Yet", "尚未儲存藍圖", "尚未保存蓝图", "保存データなし");
        put("sandbox.scan_mc", "MC BIOME", "世界生態", "世界生态", "MC生態系");
        put("sandbox.struct_brush", "BUILD", "建築筆", "建筑笔", "建築筆");

        put("agent.sun_settler", "Sun Settler", "炎裔住民", "炎裔住民", "炎裔の民");
        put("agent.frost_settler", "Frost Settler", "霜裔住民", "霜裔住民", "霜裔の民");
        put("agent.void_settler", "Void Settler", "影裔住民", "影裔住民", "影裔の民");
        put("agent.elemental_golem", "Tree Guardian", "樹靈魔像", "树灵魔像", "樹霊ゴーレム");
        put("agent.wild_beast", "Wild Beast", "荒野魔獸", "荒野魔兽", "荒野の獣");

        put("cataclysm.meteor", "Meteor", "星隕天降", "星陨天降", "流星群");
        put("cataclysm.blizzard", "Blizzard", "極寒風雪", "极寒风雪", "極寒吹雪");
        put("cataclysm.eclipse", "Eclipse", "永夜日蝕", "永夜日蚀", "皆既日蝕");
        put("cataclysm.quake", "Quake", "地脈震盪", "地脉震荡", "地殻変動");
        put("cataclysm.bloom", "Tree Bloom", "碎界樹盛放", "碎界树盛放", "砕界樹開花");

        put("era.genesis", "Genesis Era", "創生紀元", "创生纪元", "創生紀");
        put("era.frost", "Glacial Era", "冰封紀元", "冰封纪元", "氷河紀");
        put("era.inferno", "Inferno Era", "焦土紀元", "焦土纪元", "灼熱紀");
        put("era.bloom", "Verdant Era", "森羅紀元", "森罗纪元", "緑樹紀");
        put("era.eclipse", "Eclipse Era", "日蝕紀元", "日蚀纪元", "日蝕紀");
        put("era.harmony", "Harmony Era", "星衡紀元", "星衡纪元", "星衡紀");

        put("struct.none", "Off", "關閉", "关闭", "OFF");
        put("struct.campfire", "Campfire", "營火", "营火", "焚火");
        put("struct.tower", "Watchtower", "哨塔", "哨塔", "哨塔");
        put("struct.bridge", "Bridge", "星木橋", "星木桥", "星木橋");
        put("struct.spikes", "Spikes", "地刺", "地刺", "棘罠");
        put("struct.shrine", "Shrine", "神壇", "神坛", "祭壇");
        put("struct.den", "Beast Den", "魔窟", "魔窟", "魔窟");
        put("struct.portal", "Portal", "裂隙門", "裂隙门", "転移門");

        // --- Codex & 8 Elemental Alchemy Trials ---
        put("codex.title", "ELEMENTAL REACTIONS", "元素連鎖劇院", "元素连锁剧场", "元素連鎖劇場");
        put("codex.subtab_theater", "REACTION THEATER", "元素連鎖劇院", "元素连锁剧场", "元素連鎖劇場");
        put("codex.subtab_trials", "ALCHEMY TRIALS", "元素鍊金試煉", "元素炼金试炼", "元素錬金試練");
        put("codex.r_melt", "Fire + Snow → Melt Stream", "火+雪 → 融雪溪流", "火+雪 → 融雪溪流", "火+雪 → 融雪流");
        put("codex.r_steam", "Fire + Water → Steam Burst", "火+水 → 蒸氣擴散", "火+水 → 蒸汽扩散", "火+水 → 蒸気拡散");
        put("codex.r_wild", "Fire + Forest → Wildfire", "火+林 → 燎原蔓延", "火+林 → 燎原蔓延", "火+林 → 延焼火災");
        put("codex.r_freeze", "Frost + Water → Flash Ice", "霜+水 → 驟凍冰橋", "霜+水 → 骤冻冰桥", "霜+水 → 凍結氷床");
        put("codex.r_push", "Wind + Edge → Void Fall", "風+懸崖 → 墜落重創", "风+悬崖 → 坠落重创", "風+崖 → 落下大傷");

        put("tool.fire", "Fire", "烈焰", "烈焰", "炎");
        put("tool.frost", "Frost", "寒霜", "寒霜", "氷");
        put("tool.water", "Water", "水流", "水流", "水");
        put("tool.wind", "Wind", "疾風", "疾风", "風");
        put("tool.void", "Void", "虛空", "虚空", "虚空");
        put("tool.life", "Life", "生機", "生机", "生命");

        put("trial.melt_stream", "1. Melt Stream", "一、融雪導流", "一、融雪导流", "1. 融雪導流");
        put("trial.melt_stream.desc", "Melt valley snow, then steam-chain the Beacon.", "融化雪谷成水，再引蒸氣點亮星碑。", "融化雪谷成水，再引蒸汽点亮星碑。", "雪を溶かし蒸気で星碑を灯せ。");
        put("trial.frost_bridge", "2. Frost Bridge", "二、驟凍冰橋", "二、骤冻冰桥", "2. 凍結氷橋");
        put("trial.frost_bridge.desc", "Freeze a continuous ice bridge linking both Shrines.", "以寒霜串聯冰橋貫通兩岸神壇。", "以寒霜串联冰桥贯通两岸神坛。", "氷で両岸の祭壇を繋げ。");
        put("trial.wildfire_chain", "3. Wildfire Chain", "三、燎原焚窟", "三、燎原焚窟", "3. 燎原浄化");
        put("trial.wildfire_chain.desc", "Ignite one grove to chain-burn all 3 Dens.", "一擊點燃林帶連鎖淨化三座魔窟。", "一击点燃林带连锁净化三座魔窟。", "一撃の延焼で3つの魔窟を払え。");
        put("trial.steam_veil", "4. Steam Veil", "四、蒸氣熄焰", "四、蒸汽熄焰", "4. 蒸気鎮火");
        put("trial.steam_veil.desc", "Douse all 3 magma fissures with Steam bursts.", "注水觸發蒸氣熄滅全部三處火口。", "注水触发蒸汽熄灭全部三处火口。", "水で3箇所の火口を蒸気鎮火せよ。");
        put("trial.gale_abyss", "5. Gale Abyss", "五、疾風墜淵", "五、疾风坠渊", "5. 強風奈落");
        put("trial.gale_abyss.desc", "Blast both armored golems off the Void cliffs.", "以疾風將兩具魔像擊落虛空懸崖。", "以疾风将两具魔像击落虚空悬崖。", "2体のゴーレムを虚空へ落とせ。");
        put("trial.thermal_shock", "6. Thermal Shock", "六、三段熱震", "六、三段热震", "6. 三段熱衝");
        put("trial.thermal_shock.desc", "Chain Melt → Steam → Freeze on the center basin.", "於中央冰盆依序觸發融雪→蒸氣→驟凍。", "于中央冰盆依序触发融雪→蒸汽→骤冻。", "中央盆地で融雪→蒸気→凍結。");
        put("trial.tree_sentinel", "7. Tree Sentinel", "七、護樹截火", "七、护树截火", "7. 護樹鎮火");
        put("trial.tree_sentinel.desc", "Quench advancing flames before the Tree burns.", "趕在野火吞噬碎界樹前全數撲滅。", "赶在野火吞噬碎界树前全数扑灭。", "砕界樹に届く前に炎を鎮めよ。");
        put("trial.grand_alchemy", "8. Grand Alchemy", "八、萬象鍊金", "八、万象炼金", "8. 万象錬金");
        put("trial.grand_alchemy.desc", "Trigger all 5 reactions: Fire, Melt, Steam, Ice, Void.", "觸發燎原、融雪、蒸氣、驟凍與虛空。", "触发燎原、融雪、蒸汽、骤冻与虚空。", "全5種の元素反応を完遂せよ。");

        put("trial.progress", "GOAL", "目標", "目标", "目標");
        put("trial.moves", "MOVES", "步數", "步数", "手数");
        put("trial.par", "PAR", "三星", "三星", "基準");
        put("trial.undo", "UNDO", "復原", "撤销", "戻す");
        put("trial.reset", "RESET", "重置", "重置", "再開");
        put("trial.next", "NEXT TRIAL", "下一試煉", "下一试炼", "次の試練");
        put("trial.replay", "REPLAY", "重玩", "重玩", "再挑戦");
        put("trial.solved", "TRIAL CLEARED", "試煉達成", "试炼达成", "試練達成");
        put("trial.failed", "OUT OF MOVES", "步數耗盡", "步数耗尽", "手数超過");
        put("trial.hint", "Keys 1-6 tools · Space undo · Enter reset", "數字鍵選工具 · 空白復原 · Enter重置", "数字键选工具 · 空格撤销 · Enter重置", "1-6道具・Space戻す・Enter再開");

        // --- Overworld Biomes & Table Blessing Auras ---
        put("biome.1", "Snowy", "雪原生態", "雪原生态", "雪原");
        put("biome.2", "Volcanic", "火山生態", "火山生态", "火山");
        put("biome.3", "Ocean", "海洋生態", "海洋生态", "海洋");
        put("biome.4", "Forest", "森林生態", "森林生态", "森林");
        put("biome.5", "Desert", "荒漠生態", "荒漠生态", "砂漠");
        put("biome.6", "Mountain", "高山生態", "高山生态", "山岳");
        put("biome.7", "Void End", "終界虛空", "终界虚空", "終界虚空");

        put("aura.frost_ward", "Frost Ward", "寒霜庇護", "寒霜庇护", "氷霜の加護");
        put("aura.ember_vigor", "Ember Vigor", "熾炎奮進", "炽炎奋进", "熾炎の活力");
        put("aura.verdant_mend", "Verdant Mend", "森羅回春", "森罗回春", "翠緑の癒し");
        put("aura.tidal_swift", "Tidal Swift", "潮汐疾行", "潮汐疾行", "潮汐の疾駆");
        put("aura.void_sight", "Void Sight", "虛空洞察", "虚空洞察", "虚空の視界");
        put("aura.astral_haste", "Astral Haste", "星樞迅捷", "星枢迅捷", "星枢の迅捷");

        // --- Official Portals (v1 preserved) ---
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
