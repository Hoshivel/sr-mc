#!/usr/bin/env node
// Stages per-era Minecraft mod resource trees from assets/master/ into mods/<target>/build/sr-resources/.
// Supports: 1.7.10, 1.12.2, 1.16.5, 1.20.1, 1.21.1, 26.3 (all 9 compiled mod targets).

import fs from 'node:fs';
import path from 'node:path';

const ROOT = path.resolve(import.meta.dirname, '..');
const MASTER = path.join(ROOT, 'assets', 'master');

const TARGETS = [
  { dir: 'fabric-26.3', era: '26.3', loader: 'fabric' },
  { dir: 'neoforge-26.3', era: '26.3', loader: 'neoforge' },
  { dir: 'fabric-1.21.1', era: '1.21.1', loader: 'fabric' },
  { dir: 'neoforge-1.21.1', era: '1.21.1', loader: 'neoforge' },
  { dir: 'fabric-1.20.1', era: '1.20.1', loader: 'fabric' },
  { dir: 'forge-1.20.1', era: '1.20.1', loader: 'forge' },
  { dir: 'forge-1.16.5', era: '1.16.5', loader: 'forge' },
  { dir: 'forge-1.12.2', era: '1.12.2', loader: 'forge' },
  { dir: 'forge-1.7.10', era: '1.7.10', loader: 'forge' },
];

const LANG = {
  en: {
    'itemGroup.sr_mc.astral': 'Shattered Realms: Astral Sandbox',
    'block.sr_mc.astral_sandbox_table': 'Astral Sandbox Table',
    'item.sr_mc.astral_astrolabe': 'Astral Astrolabe',
    'item.sr_mc.elemental_wand': 'Elemental Stylus',
    'key.sr_mc.open_sandbox': 'Open Astral Sandbox',
    'key.category.sr_mc.astral': 'Shattered Realms',
    'tooltip.sr_mc.table': 'Place & right-click to open the 2.5D Astral Tabletop',
    'tooltip.sr_mc.astrolabe': 'Right-click to launch the miniature tactical & god sandbox',
    'tooltip.sr_mc.wand': 'Right-click a table to cycle dioramas, or sneak-use for Elemental Pulse / Trials',
    'message.sr_mc.biome_projected': 'Astral Table linked to biome: %s',
    'message.sr_mc.reward_granted': 'Astral Milestone! +%s XP · Aura: %s',
    'message.sr_mc.sync_reward': 'Astral Milestone! +%s XP · Aura: %s',
    'message.sr_mc.wand_pulse': 'Elemental Stylus Pulse: %s',
    'message.sr_mc.wand_cooldown': 'Elemental Stylus is recharging…',
    'message.sr_mc.scan_opened': 'Biome Scan Projected: %s',
    'biome.sr_mc.1': 'Frost Tundra',
    'biome.sr_mc.2': 'Volcanic Caldera',
    'biome.sr_mc.3': 'Coral Archipelago',
    'biome.sr_mc.4': 'Verdant Woodland',
    'biome.sr_mc.5': 'Sunlit Dunes',
    'biome.sr_mc.6': 'Alpine Spire',
    'biome.sr_mc.7': 'Shattered Void',
    'aura.sr_mc.frost_ward': 'Frost Ward',
    'aura.sr_mc.ember_vigor': 'Ember Vigor',
    'aura.sr_mc.verdant_mend': 'Verdant Mend',
    'aura.sr_mc.tidal_swift': 'Tidal Swift',
    'aura.sr_mc.void_sight': 'Void Sight',
    'aura.sr_mc.astral_haste': 'Astral Haste',
    'pulse.sr_mc.frost_ring': 'Frost Ring',
    'pulse.sr_mc.ember_spark': 'Ember Spark',
    'pulse.sr_mc.gale_leap': 'Gale Leap',
    'pulse.sr_mc.tidal_cleanse': 'Tidal Cleanse',
  },
  zh_tw: {
    'itemGroup.sr_mc.astral': '碎界星樞：微縮沙盤',
    'block.sr_mc.astral_sandbox_table': '碎界星樞台',
    'item.sr_mc.astral_astrolabe': '星樞星盤',
    'item.sr_mc.elemental_wand': '元素魔筆',
    'key.sr_mc.open_sandbox': '開啟碎界星樞沙盤',
    'key.category.sr_mc.astral': '碎界星樞',
    'tooltip.sr_mc.table': '放置後右鍵開啟 2.5D 自繪立體沙盤',
    'tooltip.sr_mc.astrolabe': '右鍵隨時展開星途破局與創世沙盤',
    'tooltip.sr_mc.wand': '右鍵星樞台切換微縮景觀，潛行施放元素脈衝或開啟試煉',
    'message.sr_mc.biome_projected': '星樞台已投影生態域：%s',
    'message.sr_mc.reward_granted': '星樞試煉達成！+%s 經驗 · 光環：%s',
    'message.sr_mc.sync_reward': '星樞試煉達成！+%s 經驗 · 光環：%s',
    'message.sr_mc.wand_pulse': '元素魔筆脈衝：%s',
    'message.sr_mc.wand_cooldown': '元素魔筆充能冷卻中…',
    'message.sr_mc.scan_opened': '已掃描並投影周邊生態域：%s',
    'biome.sr_mc.1': '霜雪凍原',
    'biome.sr_mc.2': '熾炎火山',
    'biome.sr_mc.3': '星海群島',
    'biome.sr_mc.4': '蒼翠古林',
    'biome.sr_mc.5': '烈陽沙丘',
    'biome.sr_mc.6': '峻嶺高鋒',
    'biome.sr_mc.7': '終界虛空',
    'aura.sr_mc.frost_ward': '霜護庇佑',
    'aura.sr_mc.ember_vigor': '熾炎抗火',
    'aura.sr_mc.verdant_mend': '翠生回復',
    'aura.sr_mc.tidal_swift': '潮汐迅捷',
    'aura.sr_mc.void_sight': '虛空夜視',
    'aura.sr_mc.astral_haste': '星樞急迫',
    'pulse.sr_mc.frost_ring': '霜環震退',
    'pulse.sr_mc.ember_spark': '熾炎迸發',
    'pulse.sr_mc.gale_leap': '疾風躍動',
    'pulse.sr_mc.tidal_cleanse': '潮汐淨化',
  },
  zh_cn: {
    'itemGroup.sr_mc.astral': '碎界星枢：微缩沙盘',
    'block.sr_mc.astral_sandbox_table': '碎界星枢台',
    'item.sr_mc.astral_astrolabe': '星枢星盘',
    'item.sr_mc.elemental_wand': '元素魔笔',
    'key.sr_mc.open_sandbox': '开启碎界星枢沙盘',
    'key.category.sr_mc.astral': '碎界星枢',
    'tooltip.sr_mc.table': '放置后右键开启 2.5D 自绘立体沙盘',
    'tooltip.sr_mc.astrolabe': '右键随时展开星途破局与创世沙盘',
    'tooltip.sr_mc.wand': '右键星枢台切换微缩景观，潜行施放元素脉冲或开启试炼',
    'message.sr_mc.biome_projected': '星枢台已投影群系：%s',
    'message.sr_mc.reward_granted': '星枢试炼达成！+%s 经验 · 光环：%s',
    'message.sr_mc.sync_reward': '星枢试炼达成！+%s 经验 · 光环：%s',
    'message.sr_mc.wand_pulse': '元素魔笔脉冲：%s',
    'message.sr_mc.wand_cooldown': '元素魔笔充能冷却中…',
    'message.sr_mc.scan_opened': '已扫描并投影周边群系：%s',
    'biome.sr_mc.1': '霜雪冻原',
    'biome.sr_mc.2': '炽炎火山',
    'biome.sr_mc.3': '星海群岛',
    'biome.sr_mc.4': '苍翠古林',
    'biome.sr_mc.5': '烈阳沙丘',
    'biome.sr_mc.6': '峻岭高峰',
    'biome.sr_mc.7': '末地虚空',
    'aura.sr_mc.frost_ward': '霜护庇佑',
    'aura.sr_mc.ember_vigor': '炽炎抗火',
    'aura.sr_mc.verdant_mend': '翠生回复',
    'aura.sr_mc.tidal_swift': '潮汐迅捷',
    'aura.sr_mc.void_sight': '虚空夜视',
    'aura.sr_mc.astral_haste': '星枢急迫',
    'pulse.sr_mc.frost_ring': '霜环震退',
    'pulse.sr_mc.ember_spark': '炽炎迸发',
    'pulse.sr_mc.gale_leap': '疾风跃动',
    'pulse.sr_mc.tidal_cleanse': '潮汐净化',
  },
  ja: {
    'itemGroup.sr_mc.astral': '砕界星枢：ミニチュア盤',
    'block.sr_mc.astral_sandbox_table': '砕界星枢卓',
    'item.sr_mc.astral_astrolabe': '星枢アストロラーベ',
    'item.sr_mc.elemental_wand': '元素スタイラス',
    'key.sr_mc.open_sandbox': '砕界星枢サンドボックスを開く',
    'key.category.sr_mc.astral': '砕界星枢',
    'tooltip.sr_mc.table': '設置して右クリックで 2.5D 立体盤を開く',
    'tooltip.sr_mc.astrolabe': '右クリックでタクティカル＆創造盤を展開',
    'tooltip.sr_mc.wand': '卓に右クリックでジオラマ切替、スニークで元素パルス・試練',
    'message.sr_mc.biome_projected': '星枢卓にバイオームを投影しました：%s',
    'message.sr_mc.reward_granted': '星枢試練達成！+%s 経験値・オーラ：%s',
    'message.sr_mc.sync_reward': '星枢試練達成！+%s 経験値・オーラ：%s',
    'message.sr_mc.wand_pulse': '元素スタイラスパルス：%s',
    'message.sr_mc.wand_cooldown': '元素スタイラスは再充填中です…',
    'message.sr_mc.scan_opened': '周囲のバイオームを投影しました：%s',
    'biome.sr_mc.1': '霜雪のツンドラ',
    'biome.sr_mc.2': '熾炎カルデラ',
    'biome.sr_mc.3': '星海諸島',
    'biome.sr_mc.4': '蒼翠の古林',
    'biome.sr_mc.5': '陽光の砂丘',
    'biome.sr_mc.6': '峻嶺の尖峰',
    'biome.sr_mc.7': '砕界エンド虚空',
    'aura.sr_mc.frost_ward': '霜護の加護',
    'aura.sr_mc.ember_vigor': '熾炎の耐火',
    'aura.sr_mc.verdant_mend': '翠生の再生',
    'aura.sr_mc.tidal_swift': '潮汐の俊敏',
    'aura.sr_mc.void_sight': '虚空の暗視',
    'aura.sr_mc.astral_haste': '星枢の採掘加速',
    'pulse.sr_mc.frost_ring': 'フロストリング',
    'pulse.sr_mc.ember_spark': 'エンバースパーク',
    'pulse.sr_mc.gale_leap': 'ゲイルリープ',
    'pulse.sr_mc.tidal_cleanse': 'タイダルクレンズ',
  },
};

function writeFile(filePath, content) {
  fs.mkdirSync(path.dirname(filePath), { recursive: true });
  fs.writeFileSync(filePath, content);
}

function writeJson(filePath, obj) {
  writeFile(filePath, `${JSON.stringify(obj, null, 2)}\n`);
}

function copyAsset(name, dest) {
  fs.mkdirSync(path.dirname(dest), { recursive: true });
  fs.copyFileSync(path.join(MASTER, name), dest);
}

function toLegacyLang(map, era) {
  const lines = [];
  for (const [k, v] of Object.entries(map)) {
    if (k.startsWith('block.sr_mc.')) {
      const name = k.slice('block.sr_mc.'.length);
      lines.push(`tile.sr_mc.${name}.name=${v}`);
      if (era === '1.7.10') lines.push(`tile.${name}.name=${v}`);
    } else if (k.startsWith('item.sr_mc.')) {
      const name = k.slice('item.sr_mc.'.length);
      lines.push(`item.sr_mc.${name}.name=${v}`);
      if (era === '1.7.10') lines.push(`item.${name}.name=${v}`);
    } else if (k.startsWith('itemGroup.sr_mc.')) {
      lines.push(`itemGroup.sr_mc_astral=${v}`);
    } else {
      lines.push(`${k}=${v}`);
    }
  }
  return `${lines.join('\n')}\n`;
}

function stageTarget(target) {
  const { dir, era } = target;
  const out = path.join(ROOT, 'mods', dir, 'build', 'sr-resources');
  fs.rmSync(out, { recursive: true, force: true });
  fs.mkdirSync(out, { recursive: true });

  const isLegacy = era === '1.7.10' || era === '1.12.2';
  const isModernData = era === '1.21.1' || era === '26.3';
  const hasItemDef = era === '26.3';
  const blockTexDir = isLegacy ? 'blocks' : 'block';
  const itemTexDir = isLegacy ? 'items' : 'item';

  // Root icon (referenced by fabric.mod.json / mods.toml / neoforge.mods.toml / mcmod.info)
  copyAsset('pack.png', path.join(out, 'assets', 'sr_mc', 'icon.png'));
  if (era === '1.12.2' || era === '1.7.10') {
    copyAsset('pack.png', path.join(out, 'sr_mc_icon.png'));
  }

  // Textures
  copyAsset('astral_table_top.png', path.join(out, 'assets', 'sr_mc', 'textures', blockTexDir, 'astral_table_top.png'));
  copyAsset('astral_table_side.png', path.join(out, 'assets', 'sr_mc', 'textures', blockTexDir, 'astral_table_side.png'));
  copyAsset('astral_table_bottom.png', path.join(out, 'assets', 'sr_mc', 'textures', blockTexDir, 'astral_table_bottom.png'));
  copyAsset('astral_astrolabe.png', path.join(out, 'assets', 'sr_mc', 'textures', itemTexDir, 'astral_astrolabe.png'));
  copyAsset('elemental_wand.png', path.join(out, 'assets', 'sr_mc', 'textures', itemTexDir, 'elemental_wand.png'));
  copyAsset('diorama_white.png', path.join(out, 'assets', 'sr_mc', 'textures', 'misc', 'diorama_white.png'));
  copyAsset('astral_sheet.png', path.join(out, 'assets', 'sr_mc', 'textures', 'gui', 'astral_sheet.png'));

  // Blockstates & models (1.12.2+)
  if (era !== '1.7.10') {
    const texRef = (kind, name) => `sr_mc:${kind}/${name}`;
    writeJson(path.join(out, 'assets', 'sr_mc', 'blockstates', 'astral_sandbox_table.json'), {
      variants: era === '1.12.2'
        ? { normal: { model: 'sr_mc:astral_sandbox_table' } }
        : { '': { model: 'sr_mc:block/astral_sandbox_table' } },
    });

    writeJson(path.join(out, 'assets', 'sr_mc', 'models', 'block', 'astral_sandbox_table.json'), {
      parent: era === '1.12.2' ? 'block/cube_bottom_top' : 'minecraft:block/cube_bottom_top',
      textures: {
        top: texRef(blockTexDir, 'astral_table_top'),
        side: texRef(blockTexDir, 'astral_table_side'),
        bottom: texRef(blockTexDir, 'astral_table_bottom'),
        particle: texRef(blockTexDir, 'astral_table_side'),
      },
    });

    writeJson(path.join(out, 'assets', 'sr_mc', 'models', 'item', 'astral_sandbox_table.json'), {
      parent: era === '1.12.2' ? 'sr_mc:block/astral_sandbox_table' : 'sr_mc:block/astral_sandbox_table',
    });

    writeJson(path.join(out, 'assets', 'sr_mc', 'models', 'item', 'astral_astrolabe.json'), {
      parent: era === '1.12.2' ? 'item/generated' : 'minecraft:item/generated',
      textures: { layer0: texRef(itemTexDir, 'astral_astrolabe') },
    });

    writeJson(path.join(out, 'assets', 'sr_mc', 'models', 'item', 'elemental_wand.json'), {
      parent: era === '1.12.2' ? 'item/handheld' : 'minecraft:item/handheld',
      textures: { layer0: texRef(itemTexDir, 'elemental_wand') },
    });
  }

  // Client item definitions required by MC 1.21.4+ / 26.3
  if (hasItemDef) {
    for (const id of ['astral_sandbox_table', 'astral_astrolabe', 'elemental_wand']) {
      writeJson(path.join(out, 'assets', 'sr_mc', 'items', `${id}.json`), {
        model: {
          type: 'minecraft:model',
          model: `sr_mc:item/${id}`,
        },
      });
    }
  }

  // Languages (4 locales)
  if (isLegacy) {
    writeFile(path.join(out, 'assets', 'sr_mc', 'lang', 'en_US.lang'), toLegacyLang(LANG.en, era));
    writeFile(path.join(out, 'assets', 'sr_mc', 'lang', 'zh_TW.lang'), toLegacyLang(LANG.zh_tw, era));
    writeFile(path.join(out, 'assets', 'sr_mc', 'lang', 'zh_CN.lang'), toLegacyLang(LANG.zh_cn, era));
    writeFile(path.join(out, 'assets', 'sr_mc', 'lang', 'ja_JP.lang'), toLegacyLang(LANG.ja, era));
    if (era === '1.12.2') {
      // Lowercase aliases for 1.12.2 pack_format 3 compatibility
      writeFile(path.join(out, 'assets', 'sr_mc', 'lang', 'en_us.lang'), toLegacyLang(LANG.en, era));
      writeFile(path.join(out, 'assets', 'sr_mc', 'lang', 'zh_tw.lang'), toLegacyLang(LANG.zh_tw, era));
      writeFile(path.join(out, 'assets', 'sr_mc', 'lang', 'zh_cn.lang'), toLegacyLang(LANG.zh_cn, era));
      writeFile(path.join(out, 'assets', 'sr_mc', 'lang', 'ja_jp.lang'), toLegacyLang(LANG.ja, era));
    }
  } else {
    writeJson(path.join(out, 'assets', 'sr_mc', 'lang', 'en_us.json'), LANG.en);
    writeJson(path.join(out, 'assets', 'sr_mc', 'lang', 'zh_tw.json'), LANG.zh_tw);
    writeJson(path.join(out, 'assets', 'sr_mc', 'lang', 'zh_cn.json'), LANG.zh_cn);
    writeJson(path.join(out, 'assets', 'sr_mc', 'lang', 'ja_jp.json'), LANG.ja);
  }

  // Recipes & loot tables (1.16.5+)
  if (!isLegacy) {
    const recipeDir = isModernData ? 'recipe' : 'recipes';
    const lootDir = isModernData ? 'loot_table' : 'loot_tables';
    const keyVal = (itemId) => (isModernData ? itemId : { item: itemId });
    const resultObj = (itemId) => (isModernData ? { id: itemId, count: 1 } : { item: itemId, count: 1 });

    writeJson(path.join(out, 'data', 'sr_mc', recipeDir, 'astral_sandbox_table.json'), {
      type: 'minecraft:crafting_shaped',
      category: 'misc',
      pattern: ['GCG', 'ODO', 'GBG'],
      key: {
        G: keyVal('minecraft:gold_ingot'),
        C: keyVal('minecraft:compass'),
        O: keyVal('minecraft:obsidian'),
        D: keyVal('minecraft:diamond'),
        B: keyVal('minecraft:bookshelf'),
      },
      result: resultObj('sr_mc:astral_sandbox_table'),
    });

    writeJson(path.join(out, 'data', 'sr_mc', recipeDir, 'astral_astrolabe.json'), {
      type: 'minecraft:crafting_shaped',
      category: 'equipment',
      pattern: [' G ', 'GCG', ' L '],
      key: {
        G: keyVal('minecraft:gold_ingot'),
        C: keyVal('minecraft:compass'),
        L: keyVal('minecraft:lapis_lazuli'),
      },
      result: resultObj('sr_mc:astral_astrolabe'),
    });

    writeJson(path.join(out, 'data', 'sr_mc', recipeDir, 'elemental_wand.json'), {
      type: 'minecraft:crafting_shaped',
      category: 'equipment',
      pattern: ['  P', ' G ', 'S  '],
      key: {
        P: keyVal('minecraft:prismarine_shard'),
        G: keyVal('minecraft:gold_ingot'),
        S: keyVal('minecraft:stick'),
      },
      result: resultObj('sr_mc:elemental_wand'),
    });

    writeJson(path.join(out, 'data', 'sr_mc', lootDir, 'blocks', 'astral_sandbox_table.json'), {
      type: 'minecraft:block',
      pools: [
        {
          rolls: 1,
          bonus_rolls: 0,
          entries: [{ type: 'minecraft:item', name: 'sr_mc:astral_sandbox_table' }],
          conditions: [{ condition: 'minecraft:survives_explosion' }],
        },
      ],
    });

    if (era === '1.20.1' || era === '1.21.1' || era === '26.3') {
      const tagDir = isModernData ? 'block' : 'blocks';
      writeJson(path.join(out, 'data', 'minecraft', 'tags', tagDir, 'mineable', 'pickaxe.json'), {
        replace: false,
        values: ['sr_mc:astral_sandbox_table'],
      });
    }
  }

  console.log(`Staged ${dir} (${era}) -> ${path.relative(ROOT, out)}`);
}

const filter = process.argv.slice(2);
for (const target of TARGETS) {
  if (filter.length > 0 && !filter.includes(target.dir)) continue;
  stageTarget(target);
}
