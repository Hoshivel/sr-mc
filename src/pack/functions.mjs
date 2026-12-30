import {
  CHAT_DEMO_URL,
  CHAT_HOMEPAGE_URL,
  ISSUES_URL,
  SR_MINI_URL,
  SR_WALLPAPER_URL,
  VERSION,
} from "./editions.mjs";
import { giveRuneCmd, summonMobCmd, tellraw, titleCmd } from "./text.mjs";

export const SCOREBOARDS = [
  { name: "sr_click", criteria: "minecraft.used:minecraft.carrot_on_a_stick" },
  { name: "sr_play", criteria: "trigger" },
  { name: "sr_kit", criteria: "trigger" },
  { name: "sr_leave", criteria: "trigger" },
  { name: "sr_safe", criteria: "trigger" },
  { name: "sr_pick", criteria: "trigger" },
  { name: "sr_pick_ready", criteria: "dummy" },
  { name: "sr_about", criteria: "trigger" },
  { name: "sr_blessing", criteria: "dummy" },
  { name: "sr_wave", criteria: "dummy" },
  { name: "sr_frost", criteria: "dummy" },
  { name: "sr_burn", criteria: "dummy" },
  { name: "sr_vine", criteria: "dummy" },
  { name: "sr_cd", criteria: "dummy" },
  { name: "sr_timer", criteria: "dummy" },
  { name: "sr_reactions", criteria: "dummy" },
  { name: "sr_kills", criteria: "dummy" },
  { name: "sr_step", criteria: "dummy" },
  { name: "sr_in_arena", criteria: "dummy" },
  { name: "sr_victory_cd", criteria: "dummy" },
  { name: "sr_owner_id", criteria: "dummy" },
  { name: "sr_arena_id", criteria: "dummy" },
  { name: "sr_prev_mobs", criteria: "dummy" },
];

const UNDEAD_ENTITY_TYPES = [
  "minecraft:zombie",
  "minecraft:husk",
  "minecraft:drowned",
  "minecraft:zombie_villager",
  "minecraft:skeleton",
  "minecraft:stray",
  "minecraft:wither_skeleton",
  "minecraft:phantom",
  "minecraft:zombified_piglin",
  "minecraft:zoglin",
  "minecraft:wither",
  "minecraft:skeleton_horse",
  "minecraft:zombie_horse",
];

function getEraPalette(band) {
  const isLegacy116 = band.blockEra === "legacy116";
  return {
    grassId: band.grassBlock,
    mossBlockId: isLegacy116 ? "minecraft:green_wool" : "minecraft:moss_block",
    vineCarpetId: isLegacy116 ? "minecraft:green_carpet" : "minecraft:moss_carpet",
    runeVineIcon: isLegacy116 ? "minecraft:green_carpet" : "minecraft:moss_carpet",
    particleSmallFlame: isLegacy116 ? "minecraft:flame" : "minecraft:small_flame",
    particleSnowflake: isLegacy116 ? "minecraft:item_snowball" : "minecraft:snowflake",
    particleSpore: isLegacy116 ? "minecraft:happy_villager" : "minecraft:spore_blossom_air",
    soundFreeze: isLegacy116 ? "minecraft:block.snow.break" : "minecraft:entity.player.hurt_freeze",
    soundMossPlace: isLegacy116 ? "minecraft:block.grass.place" : "minecraft:block.moss.place",
  };
}

function getRunes(palette) {
  return [
    {
      id: "flame",
      name: "赤焰 · 烈焰符印",
      color: "gold",
      lore: "右鍵施放烈焰，點燃草木、蒸發水流、引爆荊棘",
      itemModel: "minecraft:blaze_powder",
    },
    {
      id: "frost",
      name: "白棠 · 寒霜符印",
      color: "aqua",
      lore: "右鍵凝結水面成冰橋，滅火生霧並凍結碎裂敵人",
      itemModel: "minecraft:blue_ice",
    },
    {
      id: "wall",
      name: "碎界 · 築牆符印",
      color: "gray",
      lore: "右鍵升起 3x3 暫時石磚掩體，12 秒後自動復原",
      itemModel: "minecraft:stone_bricks",
    },
    {
      id: "vine",
      name: "青蘿 · 荊棘符印",
      color: "green",
      lore: "右鍵喚出荊棘纏繞毒傷敵人，配赤焰觸發燃爆",
      itemModel: palette.runeVineIcon,
    },
    {
      id: "rift",
      name: "界躍 · 震退符印",
      color: "light_purple",
      lore: "右鍵震退前方敵人，撞牆暈眩、墜淵即殺、遇火燃爆",
      itemModel: "minecraft:wind_charge",
    },
  ];
}

// Single source of truth shared by flammable_terrain.json, fire tile tagging, and block restoration.
function getFlammableBlocks(palette) {
  const shortGrassName = palette.grassId.replace(/^minecraft:/, "");
  const mossName = palette.mossBlockId.replace(/^minecraft:/, "");
  const carpetName = palette.vineCarpetId.replace(/^minecraft:/, "");
  return [
    { id: palette.grassId, tag: `sr_was_${shortGrassName}`, restore: palette.grassId },
    { id: "minecraft:tall_grass", tag: "sr_was_tall_grass", restore: "minecraft:tall_grass" },
    { id: "minecraft:fern", tag: "sr_was_fern", restore: "minecraft:fern" },
    { id: "minecraft:large_fern", tag: "sr_was_large_fern", restore: "minecraft:large_fern" },
    { id: "minecraft:oak_leaves", tag: "sr_was_oak_leaves", restore: "minecraft:oak_leaves[persistent=true]" },
    { id: "minecraft:spruce_leaves", tag: "sr_was_spruce_leaves", restore: "minecraft:spruce_leaves[persistent=true]" },
    { id: "minecraft:birch_leaves", tag: "sr_was_birch_leaves", restore: "minecraft:birch_leaves[persistent=true]" },
    { id: "minecraft:jungle_leaves", tag: "sr_was_jungle_leaves", restore: "minecraft:jungle_leaves[persistent=true]" },
    { id: "minecraft:acacia_leaves", tag: "sr_was_acacia_leaves", restore: "minecraft:acacia_leaves[persistent=true]" },
    { id: "minecraft:dark_oak_leaves", tag: "sr_was_dark_oak_leaves", restore: "minecraft:dark_oak_leaves[persistent=true]" },
    { id: palette.mossBlockId, tag: `sr_was_${mossName}`, restore: palette.mossBlockId },
    { id: palette.vineCarpetId, tag: `sr_was_${carpetName}`, restore: palette.vineCarpetId },
    { id: "minecraft:vine", tag: "sr_was_vine", restore: "minecraft:vine" },
    { id: "minecraft:poppy", tag: "sr_was_poppy", restore: "minecraft:poppy" },
    { id: "minecraft:dandelion", tag: "sr_was_dandelion", restore: "minecraft:dandelion" },
  ];
}

// Single source of truth shared by ice_blocks.json, melt tile tagging, and native restoration.
export const MELTABLE_BLOCKS = [
  { id: "minecraft:ice", tag: "sr_was_ice", restore: "minecraft:ice" },
  { id: "minecraft:packed_ice", tag: "sr_was_packed_ice", restore: "minecraft:packed_ice" },
  { id: "minecraft:blue_ice", tag: "sr_was_blue_ice", restore: "minecraft:blue_ice" },
  { id: "minecraft:frosted_ice", tag: "sr_was_frosted_ice", restore: "minecraft:frosted_ice" },
  { id: "minecraft:snow", tag: "sr_was_snow", restore: "minecraft:snow" },
  { id: "minecraft:snow_block", tag: "sr_was_snow_block", restore: "minecraft:snow_block" },
];

const ARENA_CORNERS = [
  [-11, -4, -11],
  [-11, -4, 11],
  [-11, 9, -11],
  [-11, 9, 11],
  [11, -4, -11],
  [11, -4, 11],
  [11, 9, -11],
  [11, 9, 11],
];

function buildArenaCommands(palette) {
  return [
    "# Clear arena bounding volume",
    "fill ~-11 ~-4 ~-11 ~11 ~9 ~11 minecraft:air",
    "",
    "# Tapered floating stone island underside",
    "fill ~-10 ~-1 ~-10 ~10 ~-1 ~10 minecraft:dirt",
    "fill ~-8 ~-2 ~-8 ~8 ~-2 ~8 minecraft:stone",
    "fill ~-5 ~-3 ~-5 ~5 ~-3 ~5 minecraft:stone_bricks",
    "",
    "# West meadow (grass + moss patches)",
    "fill ~-10 ~ ~-10 ~-3 ~ ~10 minecraft:grass_block",
    `fill ~-8 ~ ~-4 ~-4 ~ ~4 ${palette.mossBlockId}`,
    `fill ~-9 ~1 ~-3 ~-5 ~1 ~-1 ${palette.grassId}`,
    `fill ~-9 ~1 ~2 ~-5 ~1 ~4 ${palette.grassId}`,
    "setblock ~-6 ~1 ~-2 minecraft:poppy",
    "setblock ~-5 ~1 ~3 minecraft:dandelion",
    "",
    "# Central frostfire river channel",
    "fill ~-2 ~-1 ~-10 ~2 ~-1 ~10 minecraft:coarse_dirt",
    "fill ~-2 ~ ~-10 ~2 ~ ~10 minecraft:water",
    "",
    "# Solid stone retaining walls enclosing north and south river ends",
    "fill ~-2 ~-1 ~-11 ~2 ~ ~-11 minecraft:stone_bricks",
    "fill ~-2 ~-1 ~11 ~2 ~ ~11 minecraft:stone_bricks",
    "",
    "# Wooden bridge spanning the river",
    "fill ~-3 ~ ~-1 ~3 ~ ~1 minecraft:oak_planks",
    "fill ~-2 ~1 ~-2 ~2 ~1 ~-2 minecraft:oak_fence",
    "fill ~-2 ~1 ~2 ~2 ~1 ~2 minecraft:oak_fence",
    "setblock ~-3 ~1 ~-2 minecraft:oak_log",
    "setblock ~-3 ~2 ~-2 minecraft:lantern",
    "setblock ~-3 ~1 ~2 minecraft:oak_log",
    "setblock ~-3 ~2 ~2 minecraft:lantern",
    "setblock ~3 ~1 ~-2 minecraft:oak_log",
    "setblock ~3 ~2 ~-2 minecraft:lantern",
    "setblock ~3 ~1 ~2 minecraft:oak_log",
    "setblock ~3 ~2 ~2 minecraft:lantern",
    "",
    "# East meadow and grass combat zone",
    "fill ~3 ~ ~-10 ~10 ~ ~10 minecraft:grass_block",
    `fill ~3 ~ ~-5 ~6 ~ ~5 ${palette.mossBlockId}`,
    `fill ~3 ~1 ~-4 ~5 ~1 ~-2 ${palette.grassId}`,
    `fill ~3 ~1 ~2 ~5 ~1 ~4 ${palette.grassId}`,
    "setblock ~4 ~1 ~3 minecraft:tall_grass",
    "setblock ~4 ~1 ~-3 minecraft:poppy",
    "",
    "# Elevated stone ledge on the east bank for archer/cover tactics",
    "fill ~6 ~1 ~-7 ~9 ~2 ~7 minecraft:stone_bricks",
    "fill ~7 ~2 ~-6 ~8 ~2 ~6 minecraft:mossy_stone_bricks",
    "setblock ~5 ~1 ~-1 minecraft:oak_stairs[facing=east]",
    "setblock ~5 ~1 ~ minecraft:oak_stairs[facing=east]",
    "setblock ~5 ~1 ~1 minecraft:oak_stairs[facing=east]",
    "setblock ~6 ~2 ~-1 minecraft:oak_stairs[facing=east]",
    "setblock ~6 ~2 ~ minecraft:oak_stairs[facing=east]",
    "setblock ~6 ~2 ~1 minecraft:oak_stairs[facing=east]",
    "",
    "# Corner stone pillars with lanterns",
    "fill ~-10 ~1 ~-10 ~-10 ~3 ~-10 minecraft:stone_bricks",
    "setblock ~-10 ~4 ~-10 minecraft:lantern",
    "fill ~-10 ~1 ~10 ~-10 ~3 ~10 minecraft:stone_bricks",
    "setblock ~-10 ~4 ~10 minecraft:lantern",
    "fill ~10 ~1 ~-10 ~10 ~3 ~-10 minecraft:stone_bricks",
    "setblock ~10 ~4 ~-10 minecraft:lantern",
    "fill ~10 ~1 ~10 ~10 ~3 ~10 minecraft:stone_bricks",
    "setblock ~10 ~4 ~10 minecraft:lantern",
    "",
    "# West oak tree (flammable cover)",
    "fill ~-7 ~1 ~6 ~-7 ~4 ~6 minecraft:oak_log",
    "fill ~-9 ~3 ~4 ~-5 ~4 ~8 minecraft:oak_leaves[persistent=true]",
    "fill ~-8 ~5 ~5 ~-6 ~5 ~7 minecraft:oak_leaves[persistent=true]",
    "fill ~-7 ~3 ~6 ~-7 ~4 ~6 minecraft:oak_log",
    "",
    "# East oak tree (flammable cover)",
    "fill ~5 ~1 ~-7 ~5 ~4 ~-7 minecraft:oak_log",
    "fill ~3 ~3 ~-9 ~7 ~4 ~-5 minecraft:oak_leaves[persistent=true]",
    "fill ~4 ~5 ~-8 ~6 ~5 ~-6 minecraft:oak_leaves[persistent=true]",
    "fill ~5 ~3 ~-7 ~5 ~4 ~-7 minecraft:oak_log",
    "",
    "# Invisible barrier perimeter to prevent void knockbacks",
    "fill ~-11 ~1 ~-11 ~-11 ~6 ~11 minecraft:barrier",
    "fill ~11 ~1 ~-11 ~11 ~6 ~11 minecraft:barrier",
    "fill ~-11 ~1 ~-11 ~11 ~6 ~-11 minecraft:barrier",
    "fill ~-11 ~1 ~11 ~11 ~6 ~11 minecraft:barrier",
  ];
}

function fn(lines) {
  return lines.join("\n") + "\n";
}

function jsonFile(obj) {
  return JSON.stringify(obj, null, 2) + "\n";
}

function rel(n) {
  return n === 0 ? "~" : `~${n}`;
}

function build3x3Offsets() {
  const coords = [];
  for (let dx = -1; dx <= 1; dx++) {
    for (let dz = -1; dz <= 1; dz++) {
      coords.push([dx, dz]);
    }
  }
  return coords;
}

function welcomeMessages(selector, band) {
  return [
    tellraw(
      selector,
      {
        text: "✦ Shattered Realms (碎界) 已載入 — 元素地形戰術體驗",
        color: "gold",
        bold: true,
        extra: [
          { text: " ", color: "white", bold: false },
          {
            text: "[地形保護:/trigger sr_safe]",
            color: "gray",
            bold: false,
            click: { action: "run_command", command: "/trigger sr_safe" },
            hover: "切換開放世界地形自動復原模式（預設開啟）",
          },
        ],
      },
      band,
    ),
    tellraw(
      selector,
      {
        text: "立即開始：",
        color: "gray",
        extra: [
          {
            text: "[▶ 立即試玩浮島戰場]",
            color: "green",
            bold: true,
            click: { action: "run_command", command: "/trigger sr_play" },
            hover: "傳送至霜焰斷橋浮島戰場並開始 3 波挑戰",
          },
          { text: "  ", color: "white", bold: false },
          {
            text: "[⚔ 領取5元素符印]",
            color: "aqua",
            bold: true,
            click: { action: "run_command", command: "/trigger sr_kit" },
            hover: "在當前位置領取烈焰、寒霜、築牆、荊棘、界躍符印",
          },
          { text: "  ", color: "white", bold: false },
          {
            text: "[關於碎界]",
            color: "gold",
            bold: false,
            click: { action: "run_command", command: "/trigger sr_about" },
            hover: `查看 v${VERSION} 資訊與碎界生態連結`,
          },
        ],
      },
      band,
    ),
  ];
}

function victoryMessages(selector, band) {
  return [
    tellraw(
      selector,
      {
        text: "★ 霜焰斷橋 3 波挑戰制霸！",
        color: "gold",
        bold: true,
        extra: [
          { text: " ", color: "white", bold: false },
          {
            text: "[再玩一局]",
            color: "green",
            bold: true,
            click: { action: "run_command", command: "/trigger sr_play" },
            hover: "重建浮島戰場並再次挑戰",
          },
          { text: " ", color: "white", bold: false },
          {
            text: "[立即返回]",
            color: "yellow",
            bold: true,
            click: { action: "run_command", command: "/trigger sr_leave" },
            hover: "立即清除浮島並返回原位置",
          },
          { text: "（5 秒後自動清除並返回原位）", color: "gray", bold: false },
        ],
      },
      band,
    ),
    tellraw(
      selector,
      {
        text: "想體驗完整六角格戰術引擎？ ",
        color: "gray",
        extra: [
          {
            text: "[網頁免登入試玩 ↗]",
            color: "aqua",
            bold: true,
            underlined: true,
            click: { action: "open_url", url: CHAT_DEMO_URL },
            hover: "開啟瀏覽器離線戰術 Demo",
          },
          { text: "  ", color: "white", bold: false, underlined: false },
          {
            text: "[碎界官網 ↗]",
            color: "gold",
            bold: true,
            underlined: true,
            click: { action: "open_url", url: CHAT_HOMEPAGE_URL },
            hover: "前往 Shattered Realms 官方網站",
          },
        ],
      },
      band,
    ),
  ];
}

function blessingOfferMessages(selector, band) {
  return [
    tellraw(
      selector,
      {
        text: "✦ 波次祝福（可選，不選也可繼續戰鬥）：",
        color: "gold",
        bold: true,
        extra: [
          {
            text: "[1 野火增幅]",
            color: "red",
            bold: true,
            click: { action: "run_command", command: "/trigger sr_pick set 1" },
            hover: "烈焰與荊棘燃爆傷害提升",
          },
          { text: " ", color: "white", bold: false },
          {
            text: "[2 永凍碎裂]",
            color: "aqua",
            bold: true,
            click: { action: "run_command", command: "/trigger sr_pick set 2" },
            hover: "寒霜碎裂傷害提升並延長凍結",
          },
          { text: " ", color: "white", bold: false },
          {
            text: "[3 疾風躍動]",
            color: "green",
            bold: true,
            click: { action: "run_command", command: "/trigger sr_pick set 3" },
            hover: "賦予迅捷速度並縮短符印冷卻",
          },
        ],
      },
      band,
    ),
  ];
}

function buildWallPlacementLines(axis) {
  const offsets =
    axis === "x"
      ? [
          [-1, 0, 0],
          [0, 0, 0],
          [1, 0, 0],
          [-1, 1, 0],
          [0, 1, 0],
          [1, 1, 0],
          [-1, 2, 0],
          [0, 2, 0],
          [1, 2, 0],
        ]
      : [
          [0, 0, -1],
          [0, 0, 0],
          [0, 0, 1],
          [0, 1, -1],
          [0, 1, 0],
          [0, 1, 1],
          [0, 2, -1],
          [0, 2, 0],
          [0, 2, 1],
        ];

  return offsets.map(
    ([dx, dy, dz]) =>
      `execute positioned ~${dx} ~${dy} ~${dz} run function sr_mc:runes/wall/place_block`,
  );
}

/**
 * Generate all data-pack files (tags + functions) for a specific MC version band (1.16.5-26.4).
 */
export function buildDataPackFiles(band) {
  const files = [];
  const isPlural = band.folderStyle === "plural";
  const fnDir = isPlural ? "functions" : "function";
  const fnTagDir = isPlural ? "tags/functions" : "tags/function";
  const blockTagDir = isPlural ? "tags/blocks" : "tags/block";
  const entityTagDir = isPlural ? "tags/entity_types" : "tags/entity_type";
  const add = (relPath, data) => files.push({ path: relPath, data });
  const addFn = (name, lines) => add(`data/sr_mc/${fnDir}/${name}.mcfunction`, fn(lines));

  const palette = getEraPalette(band);
  const runes = getRunes(palette);
  const flammableBlocks = getFlammableBlocks(palette);
  const useReturn = band.returnMode === "return_run";
  const markerId = band.markerType === "armor_stand" ? "minecraft:armor_stand" : "minecraft:marker";

  // Helper for nearest selector (@n on 1.21+, @e[...,sort=nearest,limit=1] on 1.16.5-1.20.6).
  const nearest = (filter) =>
    band.hasNearestSelector ? `@n[${filter}]` : `@e[${filter},sort=nearest,limit=1]`;

  // Helper to summon a persistent invisible marker compatible with the target MC era.
  const summonMarker = (tags, prefix = "") => {
    const tagsSnbt = `Tags:[${tags.map((t) => `"${t}"`).join(",")}]`;
    const nbt =
      band.markerType === "armor_stand"
        ? `{Marker:1b,Invisible:1b,Invulnerable:1b,NoGravity:1b,Silent:1b,${tagsSnbt}}`
        : `{${tagsSnbt}}`;
    return `${prefix}summon ${markerId} ~ ~ ~ ${nbt}`;
  };

  // Bind a newly created temporary marker to the caster's arena ID when cast inside an arena.
  const bindMarkerToCasterArena = (markerTag) =>
    `execute if entity ${nearest("type=minecraft:player,tag=sr_caster,scores={sr_in_arena=1..}")} as ${nearest(`type=${markerId},tag=${markerTag},distance=..0.5`)} run function sr_mc:world/bind_arena_marker`;

  // Exclude players, markers/armor_stands, dropped items, XP orbs, and projectiles from combat/status selectors.
  const mobExclusions =
    band.markerType === "armor_stand"
      ? "type=!minecraft:player,type=!minecraft:armor_stand,type=!minecraft:item,type=!minecraft:experience_orb,type=!minecraft:arrow,type=!minecraft:spectral_arrow"
      : "type=!minecraft:player,type=!minecraft:marker,type=!minecraft:armor_stand,type=!minecraft:item,type=!minecraft:experience_orb,type=!minecraft:arrow,type=!minecraft:spectral_arrow";

  const nearestCaster = nearest("type=minecraft:player,tag=sr_caster");
  const ifSafeTarget = `execute if entity ${nearest("type=minecraft:player,tag=sr_caster,scores={sr_in_arena=1..}")} run`;
  const ifSafeOpenTarget = `execute unless entity ${nearest("type=minecraft:player,tag=sr_caster,scores={sr_in_arena=1..}")} if entity ${nearest("type=minecraft:player,tag=sr_caster,tag=sr_safe_mode")} run`;
  const ifPersistOpenTarget = `execute unless entity ${nearest("type=minecraft:player,tag=sr_caster,scores={sr_in_arena=1..}")} if entity ${nearest("type=minecraft:player,tag=sr_caster,tag=!sr_safe_mode")} run`;

  const dealDamageLine = (amount, type, withBy, tier) => {
    if (band.hasDamageCmd) {
      return withBy
        ? `damage @s ${amount} ${type} by ${nearestCaster}`
        : `damage @s ${amount} ${type}`;
    }
    return `function sr_mc:combat/deal_${tier}`;
  };

  const buildFireTagLines = (markerTag) =>
    flammableBlocks.map((b) => {
      const vineGuard =
        b.id === palette.vineCarpetId
          ? `unless entity @e[type=${markerId},tag=sr_vine_tile,distance=..0.7] `
          : "";
      return `execute if block ~ ~ ~ ${b.id} ${vineGuard}run tag ${nearest(`type=${markerId},tag=${markerTag},distance=..0.5`)} add ${b.tag}`;
    });

  const buildFireRestoreLines = () =>
    flammableBlocks.map(
      (b) => `execute if entity @s[tag=${b.tag}] run setblock ~ ~ ~ ${b.restore}`,
    );

  const buildMeltTagLines = (markerTag) =>
    MELTABLE_BLOCKS.map(
      (b) =>
        `execute if block ~ ~ ~ ${b.id} run tag ${nearest(`type=${markerId},tag=${markerTag},distance=..0.5`)} add ${b.tag}`,
    );

  const buildMeltRestoreLines = () =>
    MELTABLE_BLOCKS.flatMap((b) => [
      `execute if entity @s[tag=${b.tag}] if block ~ ~ ~ minecraft:water run setblock ~ ~ ~ ${b.restore}`,
      `execute if entity @s[tag=${b.tag}] if block ~ ~ ~ minecraft:air run setblock ~ ~ ~ ${b.restore}`,
    ]);

  // Minecraft lifecycle tags.
  add(`data/minecraft/${fnTagDir}/load.json`, jsonFile({ values: ["sr_mc:load"] }));
  add(`data/minecraft/${fnTagDir}/tick.json`, jsonFile({ values: ["sr_mc:tick"] }));

  // Block tags.
  add(
    `data/sr_mc/${blockTagDir}/passable.json`,
    jsonFile({
      values: [
        "minecraft:air",
        "minecraft:cave_air",
        "minecraft:void_air",
        palette.grassId,
        "minecraft:tall_grass",
        "minecraft:fern",
        "minecraft:large_fern",
        "minecraft:poppy",
        "minecraft:dandelion",
        "minecraft:snow",
        palette.vineCarpetId,
        "minecraft:vine",
      ],
    }),
  );

  add(
    `data/sr_mc/${blockTagDir}/flammable_terrain.json`,
    jsonFile({ values: flammableBlocks.map((b) => b.id) }),
  );

  add(
    `data/sr_mc/${blockTagDir}/clear_air.json`,
    jsonFile({ values: ["minecraft:air", "minecraft:cave_air"] }),
  );

  add(
    `data/sr_mc/${blockTagDir}/ice_blocks.json`,
    jsonFile({ values: MELTABLE_BLOCKS.map((b) => b.id) }),
  );

  // Entity type tag for pre-1.19.4 damage emulation (undead invert instant_health/instant_damage).
  if (!band.hasDamageCmd) {
    add(
      `data/sr_mc/${entityTagDir}/undead.json`,
      jsonFile({ values: UNDEAD_ENTITY_TYPES }),
    );
    addFn("combat/deal_light", [
      "# Pre-1.19.4 magic damage fallback (~6 HP, armor-bypassing)",
      "execute if entity @s[type=#sr_mc:undead] run effect give @s minecraft:instant_health 1 0 true",
      "execute if entity @s[type=!#sr_mc:undead] run effect give @s minecraft:instant_damage 1 0 true",
    ]);
    addFn("combat/deal_heavy", [
      "# Pre-1.19.4 heavy combo damage fallback (~12 HP, armor-bypassing)",
      "execute if entity @s[type=#sr_mc:undead] run effect give @s minecraft:instant_health 1 1 true",
      "execute if entity @s[type=!#sr_mc:undead] run effect give @s minecraft:instant_damage 1 1 true",
    ]);
  }

  // load.mcfunction — idempotent setup without /gamerule; avoid spamming banner on /reload.
  addFn("load", [
    "# Shattered Realms (sr_mc) idempotent initialization",
    ...SCOREBOARDS.map((sb) => `scoreboard objectives add ${sb.name} ${sb.criteria}`),
    "execute unless data storage sr_mc:state initialized run data merge storage sr_mc:state {initialized:1b,active_arena:0b,return_pos:[0.0d,64.0d,0.0d],return_rot:[0.0f,0.0f]}",
    "scoreboard players enable @a sr_play",
    "scoreboard players enable @a sr_kit",
    "scoreboard players enable @a sr_leave",
    "scoreboard players enable @a sr_safe",
    "scoreboard players enable @a sr_pick",
    "scoreboard players enable @a sr_about",
    "execute if entity @a[tag=sr_welcomed] run " +
      tellraw(
        "@a[tag=sr_welcomed]",
        { text: `✦ Shattered Realms (碎界) v${VERSION} 已重新載入`, color: "gray" },
        band,
      ),
    "execute as @a[tag=!sr_welcomed] run function sr_mc:player/welcome",
  ]);

  // tick.mcfunction — main game loop.
  addFn("tick", [
    "# Initialize newly joined players with terrain-safe mode enabled by default",
    "execute as @a[tag=!sr_initialized] at @s run function sr_mc:player/init",
    "",
    "# Keep zero-OP triggers enabled for all players",
    "scoreboard players enable @a sr_play",
    "scoreboard players enable @a sr_kit",
    "scoreboard players enable @a sr_leave",
    "scoreboard players enable @a sr_safe",
    "scoreboard players enable @a sr_pick",
    "scoreboard players enable @a sr_about",
    "",
    "# Handle player triggers",
    "execute as @a[scores={sr_play=1..}] at @s run function sr_mc:trigger/play",
    "execute as @a[scores={sr_kit=1..}] at @s run function sr_mc:trigger/kit",
    "execute as @a[scores={sr_leave=1..}] at @s run function sr_mc:trigger/leave",
    "execute as @a[scores={sr_safe=1..}] at @s run function sr_mc:trigger/safe",
    "execute as @a[scores={sr_pick=1..}] at @s run function sr_mc:trigger/pick",
    "execute as @a[scores={sr_about=1..}] at @s run function sr_mc:trigger/about",
    "",
    "# Decrement rune cooldowns",
    "scoreboard players remove @a[scores={sr_cd=1..}] sr_cd 1",
    "",
    "# Detect right-click rune casts (mainhand and offhand fallback)",
    "execute as @a[scores={sr_click=1..}] at @s run function sr_mc:runes/detect",
    "scoreboard players set @a[scores={sr_click=1..}] sr_click 0",
    "",
    "# Tick temporary elemental markers and living mobs only",
    `execute as @e[type=${markerId},tag=sr_marker] at @s run function sr_mc:world/tick_marker`,
    `execute as @e[${mobExclusions},scores={sr_burn=1..}] at @s run function sr_mc:status/tick_burn`,
    `execute as @e[${mobExclusions},scores={sr_frost=1..}] at @s run function sr_mc:status/tick_frost`,
    `execute as @e[${mobExclusions},scores={sr_vine=1..}] at @s run function sr_mc:status/tick_vine`,
    "",
    "# Arena progression and crisp actionbar HUD",
    `execute if entity @e[type=${markerId},tag=sr_arena_origin] run function sr_mc:arena/tick`,
    "execute as @a[scores={sr_in_arena=1..}] run function sr_mc:player/hud",
  ]);

  // player/welcome.mcfunction
  addFn("player/welcome", [
    "tag @s add sr_welcomed",
    ...welcomeMessages("@s", band),
  ]);

  // player/init.mcfunction
  addFn("player/init", [
    "tag @s add sr_initialized",
    "tag @s add sr_safe_mode",
    "scoreboard players set @s sr_cd 0",
    "scoreboard players set @s sr_reactions 0",
    "scoreboard players set @s sr_kills 0",
    "scoreboard players set @s sr_in_arena 0",
    "scoreboard players set @s sr_arena_id 0",
    "scoreboard players set @s sr_wave 0",
    "scoreboard players set @s sr_victory_cd 0",
    "scoreboard players set @s sr_blessing 0",
    "scoreboard players set @s sr_pick 0",
    "scoreboard players set @s sr_pick_ready 0",
    "execute unless score @s sr_owner_id matches 1.. run function sr_mc:player/assign_id",
    "scoreboard players enable @s sr_play",
    "scoreboard players enable @s sr_kit",
    "scoreboard players enable @s sr_leave",
    "scoreboard players enable @s sr_safe",
    "scoreboard players enable @s sr_pick",
    "scoreboard players enable @s sr_about",
    "execute if entity @s[tag=!sr_welcomed] run function sr_mc:player/welcome",
  ]);

  addFn("player/assign_id", [
    "scoreboard players add #next_owner_id sr_step 1",
    "scoreboard players operation @s sr_owner_id = #next_owner_id sr_step",
  ]);

  // player/hud.mcfunction
  addFn("player/hud", [
    titleCmd(
      "@s",
      "actionbar",
      {
        text: "波次 ",
        color: "gray",
        extra: [
          { score: { name: "@s", objective: "sr_wave" }, color: "gold", bold: true },
          { text: "/3  |  反應 ", color: "gray" },
          { score: { name: "@s", objective: "sr_reactions" }, color: "aqua", bold: true },
          { text: "  |  擊敗 ", color: "gray" },
          { score: { name: "@s", objective: "sr_kills" }, color: "green", bold: true },
        ],
      },
      band,
    ),
  ]);

  // trigger handlers
  addFn("trigger/play", [
    "scoreboard players set @s sr_play 0",
    "function sr_mc:arena/try_start",
  ]);

  addFn("trigger/kit", [
    "scoreboard players set @s sr_kit 0",
    "function sr_mc:kit/give_all",
    "playsound minecraft:item.armor.equip_generic player @s ~ ~ ~ 0.9 1.1",
    tellraw(
      "@s",
      {
        text: "⚔ 已發放 5 枚元素符印（含界躍震退符印）！手持右鍵即可施放（預設開啟地形自動復原）。",
        color: "aqua",
      },
      band,
    ),
  ]);

  if (useReturn) {
    addFn("trigger/leave", [
      "scoreboard players set @s sr_leave 0",
      "execute if score @s sr_in_arena matches 1.. run return run function sr_mc:arena/leave",
      "function sr_mc:trigger/leave_idle",
    ]);
  } else {
    addFn("trigger/leave", [
      "scoreboard players set @s sr_leave 0",
      "tag @s remove sr_leave_handled",
      "execute if score @s sr_in_arena matches 1.. run function sr_mc:trigger/leave_in_arena",
      "execute if entity @s[tag=!sr_leave_handled] run function sr_mc:trigger/leave_idle",
      "tag @s remove sr_leave_handled",
    ]);
    addFn("trigger/leave_in_arena", [
      "tag @s add sr_leave_handled",
      "function sr_mc:arena/leave",
    ]);
  }

  addFn("trigger/leave_idle", [
    tellraw(
      "@s",
      {
        text: "你目前不在浮島戰場中。點擊 ",
        color: "gray",
        extra: [
          {
            text: "[▶ 立即試玩浮島戰場]",
            color: "green",
            bold: true,
            click: { action: "run_command", command: "/trigger sr_play" },
            hover: "傳送至霜焰斷橋浮島戰場",
          },
        ],
      },
      band,
    ),
  ]);

  addFn("trigger/safe", [
    "scoreboard players set @s sr_safe 0",
    "execute if entity @s[tag=sr_safe_mode] run function sr_mc:trigger/safe_off",
    "execute unless entity @s[tag=sr_safe_mode] if entity @s[tag=!sr_safe_toggled] run function sr_mc:trigger/safe_on",
    "tag @s remove sr_safe_toggled",
  ]);

  addFn("trigger/safe_off", [
    "tag @s remove sr_safe_mode",
    "tag @s add sr_safe_toggled",
    tellraw(
      "@s",
      {
        text: "⚠ 開放世界地形保護已關閉：符印改造將保留（浮島戰場內仍自動復原）。",
        color: "yellow",
      },
      band,
    ),
  ]);

  addFn("trigger/safe_on", [
    "tag @s add sr_safe_mode",
    tellraw(
      "@s",
      {
        text: "✔ 開放世界地形保護已開啟：所有臨時地形會在數秒後自動復原。",
        color: "green",
      },
      band,
    ),
  ]);

  addFn("trigger/pick", [
    "scoreboard players operation #pick sr_step = @s sr_pick",
    "scoreboard players set @s sr_pick 0",
    "scoreboard players enable @s sr_pick",
    "scoreboard players set #pick_ok sr_step 0",
    "execute if score @s sr_in_arena matches 1.. if score @s sr_wave matches 2.. if score @s sr_pick_ready matches 1.. run function sr_mc:trigger/pick_apply",
    "execute if score #pick_ok sr_step matches 0 run " +
      tellraw(
        "@s",
        { text: "⚠ 目前無可領取的波次祝福（需於浮島戰場第 2、3 波剛開始時選擇）。", color: "yellow" },
        band,
      ),
  ]);

  addFn("trigger/pick_apply", [
    "execute if score #pick sr_step matches 1 run function sr_mc:trigger/pick_wildfire",
    "execute if score #pick sr_step matches 2 run function sr_mc:trigger/pick_permafrost",
    "execute if score #pick sr_step matches 3 run function sr_mc:trigger/pick_swift",
  ]);

  addFn("trigger/pick_wildfire", [
    "scoreboard players set #pick_ok sr_step 1",
    "scoreboard players set @s sr_pick_ready 0",
    "scoreboard players set @s sr_blessing 1",
    "playsound minecraft:entity.player.levelup player @s ~ ~ ~ 0.8 1.2",
    tellraw("@s", { text: "✦ 已選擇祝福【野火增幅】：烈焰與荊棘燃爆傷害提升！", color: "red", bold: true }, band),
  ]);

  addFn("trigger/pick_permafrost", [
    "scoreboard players set #pick_ok sr_step 1",
    "scoreboard players set @s sr_pick_ready 0",
    "scoreboard players set @s sr_blessing 2",
    "playsound minecraft:entity.player.levelup player @s ~ ~ ~ 0.8 1.3",
    tellraw("@s", { text: "✦ 已選擇祝福【永凍碎裂】：寒霜碎裂傷害提升並延長凍結！", color: "aqua", bold: true }, band),
  ]);

  addFn("trigger/pick_swift", [
    "scoreboard players set #pick_ok sr_step 1",
    "scoreboard players set @s sr_pick_ready 0",
    "scoreboard players set @s sr_blessing 3",
    "effect give @s minecraft:speed 120 0 true",
    "playsound minecraft:entity.player.levelup player @s ~ ~ ~ 0.8 1.4",
    tellraw("@s", { text: "✦ 已選擇祝福【疾風躍動】：獲得迅捷並縮短符印冷卻！", color: "green", bold: true }, band),
  ]);

  addFn("trigger/about", [
    tellraw(
      "@s",
      {
        text: `✦ Shattered Realms (碎界) v${VERSION} — 5 元素符印、波次祝福與碎界星盤`,
        color: "gold",
        bold: true,
      },
      band,
    ),
    tellraw(
      "@s",
      {
        text: "生態導航：",
        color: "gray",
        extra: [
          {
            text: "[網頁 Demo ↗]",
            color: "aqua",
            underlined: true,
            click: { action: "open_url", url: CHAT_DEMO_URL },
            hover: "開啟瀏覽器離線戰術 Demo",
          },
          { text: " ", color: "white", underlined: false },
          {
            text: "[碎界官網 ↗]",
            color: "gold",
            underlined: true,
            click: { action: "open_url", url: CHAT_HOMEPAGE_URL },
            hover: "前往 Shattered Realms 官方網站",
          },
          { text: " ", color: "white", underlined: false },
          {
            text: "[sr-mini ↗]",
            color: "green",
            underlined: true,
            click: { action: "open_url", url: SR_MINI_URL },
            hover: "前往 2D 微縮版倉庫",
          },
          { text: " ", color: "white", underlined: false },
          {
            text: "[sr-wallpaper ↗]",
            color: "light_purple",
            underlined: true,
            click: { action: "open_url", url: SR_WALLPAPER_URL },
            hover: "前往互動桌布倉庫",
          },
          { text: " ", color: "white", underlined: false },
          {
            text: "[Issues ↗]",
            color: "gray",
            underlined: true,
            click: { action: "open_url", url: ISSUES_URL },
            hover: "回報問題與建議",
          },
        ],
      },
      band,
    ),
  ]);

  // kit/give_all.mcfunction — clear stale runes first to avoid clutter.
  const clearRuneLines =
    band.itemFormat === "nbt"
      ? runes.map((r) => `clear @s minecraft:carrot_on_a_stick{sr_rune:"${r.id}"}`)
      : runes.map((r) => `clear @s minecraft:carrot_on_a_stick[minecraft:custom_data~{sr_rune:"${r.id}"}]`);
  addFn("kit/give_all", [
    ...clearRuneLines,
    ...runes.map((rune) => giveRuneCmd("@s", rune, band)),
  ]);

  // runes/detect.mcfunction
  const mainhandCheck = (id) =>
    band.itemFormat === "nbt"
      ? `entity @s[nbt={SelectedItem:{id:"minecraft:carrot_on_a_stick",tag:{sr_rune:"${id}"}}}]`
      : `items entity @s weapon.mainhand minecraft:carrot_on_a_stick[minecraft:custom_data~{sr_rune:"${id}"}]`;
  const offhandCheck = (id) =>
    band.itemFormat === "nbt"
      ? `entity @s[nbt={Inventory:[{Slot:-106b,id:"minecraft:carrot_on_a_stick",tag:{sr_rune:"${id}"}}]}]`
      : `items entity @s weapon.offhand minecraft:carrot_on_a_stick[minecraft:custom_data~{sr_rune:"${id}"}]`;

  const detectBodyLines = [
    "tag @s remove sr_cast_ok",
    "",
    "# Check mainhand first",
    `execute if ${mainhandCheck("flame")} run function sr_mc:runes/flame/cast`,
    `execute if entity @s[tag=!sr_cast_ok] if ${mainhandCheck("frost")} run function sr_mc:runes/frost/cast`,
    `execute if entity @s[tag=!sr_cast_ok] if ${mainhandCheck("wall")} run function sr_mc:runes/wall/cast`,
    `execute if entity @s[tag=!sr_cast_ok] if ${mainhandCheck("vine")} run function sr_mc:runes/vine/cast`,
    `execute if entity @s[tag=!sr_cast_ok] if ${mainhandCheck("rift")} run function sr_mc:runes/rift/cast`,
    "",
    "# Offhand fallback",
    `execute if entity @s[tag=!sr_cast_ok] if ${offhandCheck("flame")} run function sr_mc:runes/flame/cast`,
    `execute if entity @s[tag=!sr_cast_ok] if ${offhandCheck("frost")} run function sr_mc:runes/frost/cast`,
    `execute if entity @s[tag=!sr_cast_ok] if ${offhandCheck("wall")} run function sr_mc:runes/wall/cast`,
    `execute if entity @s[tag=!sr_cast_ok] if ${offhandCheck("vine")} run function sr_mc:runes/vine/cast`,
    `execute if entity @s[tag=!sr_cast_ok] if ${offhandCheck("rift")} run function sr_mc:runes/rift/cast`,
    "",
    "tag @s remove sr_cast_ok",
  ];

  if (useReturn) {
    addFn("runes/detect", [
      "# Only cast when cooldown is ready",
      "execute if score @s sr_cd matches 1.. run return 0",
      ...detectBodyLines,
    ]);
  } else {
    addFn("runes/detect", [
      "# Only cast when cooldown is ready",
      "execute unless score @s sr_cd matches 1.. run function sr_mc:runes/detect_ready",
    ]);
    addFn("runes/detect_ready", detectBodyLines);
  }

  // Flame rune
  addFn("runes/flame/cast", [
    "tag @s add sr_cast_ok",
    "tag @s add sr_caster",
    "tag @s remove sr_hit",
    "scoreboard players operation #cast_arena_id sr_step = @s sr_arena_id",
    "scoreboard players set @s sr_cd 12",
    "execute if score @s sr_blessing matches 3 run scoreboard players set @s sr_cd 8",
    "scoreboard players set @s sr_step 0",
    "playsound minecraft:item.firecharge.use player @a ~ ~ ~ 0.9 1.0",
    "execute anchored eyes positioned ^ ^ ^1 run function sr_mc:runes/flame/step",
    "tag @s remove sr_caster",
    "tag @s remove sr_hit",
  ]);

  const flameStepLines = [
    "scoreboard players add @s sr_step 1",
    `particle ${palette.particleSmallFlame} ~ ~ ~ 0.08 0.08 0.08 0.01 2`,
    "execute if block ~ ~ ~ minecraft:water run function sr_mc:runes/flame/impact",
    "execute if entity @s[tag=!sr_hit] if block ~ ~ ~ #sr_mc:ice_blocks run function sr_mc:runes/flame/impact",
    "execute if entity @s[tag=!sr_hit] unless block ~ ~ ~ #sr_mc:passable run function sr_mc:runes/flame/impact",
    `execute if entity @s[tag=!sr_hit] if entity @e[${mobExclusions},distance=..1.6] run function sr_mc:runes/flame/impact`,
    "execute if entity @s[tag=!sr_hit] if score @s sr_step matches 12.. run function sr_mc:runes/flame/impact",
    "execute if entity @s[tag=!sr_hit] positioned ^ ^ ^1 run function sr_mc:runes/flame/step",
  ];
  if (useReturn) {
    addFn("runes/flame/step", [
      "execute if entity @s[tag=sr_hit] run return 0",
      ...flameStepLines,
    ]);
  } else {
    addFn("runes/flame/step", [
      "execute if entity @s[tag=!sr_hit] run function sr_mc:runes/flame/step_body",
    ]);
    addFn("runes/flame/step_body", flameStepLines);
  }

  addFn("runes/flame/impact", [
    "tag @s add sr_hit",
    "particle minecraft:flame ~ ~0.2 ~ 0.7 0.4 0.7 0.06 24",
    "particle minecraft:smoke ~ ~0.3 ~ 0.5 0.3 0.5 0.04 12",
    "# Trigger Vine Burn combo on primed enemies",
    `execute as @e[${mobExclusions},distance=..3.2] run tag @s remove sr_flame_reacted`,
    `execute as @e[${mobExclusions},scores={sr_vine=1..},distance=..3.2] at @s run function sr_mc:reactions/vine_burn`,
    "# Direct flame hit and burn mark",
    `execute as @e[${mobExclusions},distance=..2.6] at @s run function sr_mc:runes/flame/hit_mob`,
    `execute as @e[${mobExclusions},distance=..3.2] run tag @s remove sr_flame_reacted`,
    "# Melt nearby ice/snow into water and vaporize water into steam",
    ...build3x3Offsets().map(
      ([dx, dz]) =>
        `execute positioned ~${dx} ~-0.5 ~${dz} run function sr_mc:runes/flame/tile`,
    ),
    "# Seed spreading wildfire ring 0",
    "execute positioned ~ ~ ~ run function sr_mc:runes/flame/ignite_here",
  ]);

  addFn("runes/flame/hit_mob", [
    ...(band.hasDamageCmd
      ? [
          dealDamageLine(5, "minecraft:in_fire", true, "light"),
          `execute if entity ${nearest("type=minecraft:player,tag=sr_caster,scores={sr_blessing=1}")} run ${dealDamageLine(4, "minecraft:in_fire", true, "light")}`,
        ]
      : [
          "# Pre-1.19.4 single-hit promotion avoids same-tick hurtTime swallowing bonus damage",
          "scoreboard players set #flame_hit sr_step 0",
          `execute if entity @s[tag=!sr_flame_reacted] if entity ${nearest("type=minecraft:player,tag=sr_caster,scores={sr_blessing=1}")} run scoreboard players set #flame_hit sr_step 1`,
          "execute if entity @s[tag=!sr_flame_reacted] if score #flame_hit sr_step matches 1 run function sr_mc:combat/deal_heavy",
          "execute if entity @s[tag=!sr_flame_reacted] if score #flame_hit sr_step matches 0 run function sr_mc:combat/deal_light",
        ]),
    "scoreboard players set @s sr_burn 80",
    "particle minecraft:flame ~ ~1 ~ 0.25 0.35 0.25 0.02 8",
    "# Thaw frozen enemies on fire contact",
    "execute if score @s sr_frost matches 1.. run scoreboard players set @s sr_frost 0",
  ]);

  addFn("runes/flame/tile", [
    "# Vaporize water into steam cloud (cools back to water in safe/arena mode)",
    "execute if block ~ ~ ~ minecraft:water run function sr_mc:reactions/steam_from_water",
    "execute if block ~ ~1 ~ minecraft:water positioned ~ ~1 ~ run function sr_mc:reactions/steam_from_water",
    "# Melt ice/snow blocks into water",
    "execute if block ~ ~ ~ #sr_mc:ice_blocks run function sr_mc:reactions/melt_ice",
    "execute if block ~ ~1 ~ #sr_mc:ice_blocks positioned ~ ~1 ~ run function sr_mc:reactions/melt_ice",
    "# Ignite flammable terrain",
    "execute if block ~ ~1 ~ #sr_mc:flammable_terrain positioned ~ ~1 ~ run function sr_mc:runes/flame/ignite_here",
    "execute if block ~ ~ ~ #sr_mc:flammable_terrain run function sr_mc:runes/flame/ignite_here",
  ]);

  if (useReturn) {
    addFn("runes/flame/ignite_here", [
      `execute if entity @e[type=${markerId},tag=sr_fire_tile,distance=..0.7] run return 0`,
      "execute if block ~ ~ ~ minecraft:water run return 0",
      `${ifSafeTarget} function sr_mc:runes/flame/spawn_fire_safe`,
      `${ifSafeOpenTarget} function sr_mc:runes/flame/spawn_fire_safe`,
      `${ifPersistOpenTarget} function sr_mc:runes/flame/spawn_fire_open`,
    ]);
  } else {
    addFn("runes/flame/ignite_here", [
      `execute unless entity @e[type=${markerId},tag=sr_fire_tile,distance=..0.7] unless block ~ ~ ~ minecraft:water run function sr_mc:runes/flame/ignite_open`,
    ]);
    addFn("runes/flame/ignite_open", [
      `${ifSafeTarget} function sr_mc:runes/flame/spawn_fire_safe`,
      `${ifSafeOpenTarget} function sr_mc:runes/flame/spawn_fire_safe`,
      `${ifPersistOpenTarget} function sr_mc:runes/flame/spawn_fire_open`,
    ]);
  }

  addFn("runes/flame/spawn_fire_safe", [
    summonMarker(["sr_marker", "sr_fire_tile", "sr_ring_seed"]),
    bindMarkerToCasterArena("sr_fire_tile"),
    `execute as ${nearest(`type=${markerId},tag=sr_fire_tile,distance=..0.5`)} run scoreboard players set @s sr_timer 100`,
    ...buildFireTagLines("sr_fire_tile"),
    `kill @e[type=${markerId},tag=sr_vine_tile,distance=..0.7]`,
    "execute if block ~ ~ ~ #sr_mc:flammable_terrain run setblock ~ ~ ~ minecraft:fire",
    "execute if block ~ ~ ~ minecraft:air unless block ~ ~-1 ~ minecraft:air run setblock ~ ~ ~ minecraft:fire",
  ]);

  addFn("runes/flame/spawn_fire_open", [
    summonMarker(["sr_marker", "sr_fire_tile", "sr_ring_seed", "sr_persist"]),
    `execute as ${nearest(`type=${markerId},tag=sr_fire_tile,distance=..0.5`)} run scoreboard players set @s sr_timer 100`,
    "execute if block ~ ~ ~ #sr_mc:flammable_terrain run setblock ~ ~ ~ minecraft:fire",
    "execute if block ~ ~ ~ minecraft:air unless block ~ ~-1 ~ minecraft:air run setblock ~ ~ ~ minecraft:fire",
  ]);

  const spreadOffsets = [
    "execute positioned ~1 ~ ~ if block ~ ~ ~ #sr_mc:flammable_terrain run function sr_mc:runes/flame/spread_child",
    "execute positioned ~-1 ~ ~ if block ~ ~ ~ #sr_mc:flammable_terrain run function sr_mc:runes/flame/spread_child",
    "execute positioned ~ ~ ~1 if block ~ ~ ~ #sr_mc:flammable_terrain run function sr_mc:runes/flame/spread_child",
    "execute positioned ~ ~ ~-1 if block ~ ~ ~ #sr_mc:flammable_terrain run function sr_mc:runes/flame/spread_child",
    "execute positioned ~1 ~1 ~ if block ~ ~ ~ #sr_mc:flammable_terrain run function sr_mc:runes/flame/spread_child",
    "execute positioned ~-1 ~1 ~ if block ~ ~ ~ #sr_mc:flammable_terrain run function sr_mc:runes/flame/spread_child",
    "execute positioned ~ ~1 ~1 if block ~ ~ ~ #sr_mc:flammable_terrain run function sr_mc:runes/flame/spread_child",
    "execute positioned ~ ~1 ~-1 if block ~ ~ ~ #sr_mc:flammable_terrain run function sr_mc:runes/flame/spread_child",
  ];
  if (useReturn) {
    addFn("runes/flame/spread_ring", [
      "# Spread wildfire up to 3 rings onto adjacent flammable blocks",
      "execute if entity @s[tag=sr_spread_done] run return 0",
      "tag @s add sr_spread_done",
      "execute if entity @s[tag=sr_ring3] run return 0",
      ...spreadOffsets,
    ]);
  } else {
    addFn("runes/flame/spread_ring", [
      "# Spread wildfire up to 3 rings onto adjacent flammable blocks",
      "execute if entity @s[tag=!sr_spread_done] run function sr_mc:runes/flame/spread_ring_body",
    ]);
    addFn("runes/flame/spread_ring_body", [
      "tag @s add sr_spread_done",
      "execute if entity @s[tag=!sr_ring3] run function sr_mc:runes/flame/spread_ring_expand",
    ]);
    addFn("runes/flame/spread_ring_expand", spreadOffsets);
  }

  const spreadChildBody = [
    summonMarker(["sr_marker", "sr_fire_tile", "sr_ring_child", "sr_persist"], "execute if entity @s[tag=sr_persist] run "),
    summonMarker(["sr_marker", "sr_fire_tile", "sr_ring_child"], "execute unless entity @s[tag=sr_persist] run "),
    "execute if entity @s[tag=sr_arena_marker] run scoreboard players operation #spread_arena_id sr_step = @s sr_arena_id",
    `execute if entity @s[tag=sr_arena_marker] run tag ${nearest(`type=${markerId},tag=sr_ring_child,distance=..0.5`)} add sr_arena_marker`,
    `execute if entity @s[tag=sr_arena_marker] as ${nearest(`type=${markerId},tag=sr_ring_child,distance=..0.5`)} run scoreboard players operation @s sr_arena_id = #spread_arena_id sr_step`,
    `execute as ${nearest(`type=${markerId},tag=sr_ring_child,distance=..0.5`)} run scoreboard players set @s sr_timer 90`,
    `execute if entity @s[tag=sr_ring2] run tag ${nearest(`type=${markerId},tag=sr_ring_child,distance=..0.5`)} add sr_ring3`,
    `execute if entity @s[tag=sr_ring1] run tag ${nearest(`type=${markerId},tag=sr_ring_child,distance=..0.5`)} add sr_ring2`,
    `execute if entity @s[tag=sr_ring_seed] run tag ${nearest(`type=${markerId},tag=sr_ring_child,distance=..0.5`)} add sr_ring1`,
    ...flammableBlocks.map((b) => {
      const vineGuard =
        b.id === palette.vineCarpetId
          ? `unless entity @e[type=${markerId},tag=sr_vine_tile,distance=..0.7] `
          : "";
      return `execute if block ~ ~ ~ ${b.id} unless entity @s[tag=sr_persist] ${vineGuard}run tag ${nearest(`type=${markerId},tag=sr_ring_child,distance=..0.5`)} add ${b.tag}`;
    }),
    `execute unless entity @s[tag=sr_persist] run kill @e[type=${markerId},tag=sr_vine_tile,distance=..0.7]`,
    `tag ${nearest(`type=${markerId},tag=sr_ring_child,distance=..0.5`)} remove sr_ring_child`,
    "setblock ~ ~ ~ minecraft:fire",
    "particle minecraft:flame ~ ~0.2 ~ 0.25 0.25 0.25 0.02 4",
  ];
  if (useReturn) {
    addFn("runes/flame/spread_child", [
      `execute if entity @e[type=${markerId},tag=sr_fire_tile,distance=..0.7] run return 0`,
      ...spreadChildBody,
    ]);
  } else {
    addFn("runes/flame/spread_child", [
      `execute unless entity @e[type=${markerId},tag=sr_fire_tile,distance=..0.7] run function sr_mc:runes/flame/spread_child_spawn`,
    ]);
    addFn("runes/flame/spread_child_spawn", spreadChildBody);
  }

  // Frost rune
  addFn("runes/frost/cast", [
    "tag @s add sr_cast_ok",
    "tag @s add sr_caster",
    "tag @s remove sr_hit",
    "scoreboard players operation #cast_arena_id sr_step = @s sr_arena_id",
    "scoreboard players set @s sr_cd 12",
    "execute if score @s sr_blessing matches 3 run scoreboard players set @s sr_cd 8",
    "scoreboard players set @s sr_step 0",
    `playsound ${palette.soundFreeze} player @a ~ ~ ~ 0.8 1.2`,
    "execute anchored eyes positioned ^ ^ ^1 run function sr_mc:runes/frost/step",
    "tag @s remove sr_caster",
    "tag @s remove sr_hit",
  ]);

  const frostStepLines = [
    "scoreboard players add @s sr_step 1",
    `particle ${palette.particleSnowflake} ~ ~ ~ 0.08 0.08 0.08 0.01 3`,
    "execute if block ~ ~ ~ minecraft:water run function sr_mc:runes/frost/impact",
    "execute if entity @s[tag=!sr_hit] if block ~ ~ ~ minecraft:fire run function sr_mc:runes/frost/impact",
    "execute if entity @s[tag=!sr_hit] unless block ~ ~ ~ #sr_mc:passable run function sr_mc:runes/frost/impact",
    `execute if entity @s[tag=!sr_hit] if entity @e[${mobExclusions},distance=..1.6] run function sr_mc:runes/frost/impact`,
    "execute if entity @s[tag=!sr_hit] if score @s sr_step matches 12.. run function sr_mc:runes/frost/impact",
    "execute if entity @s[tag=!sr_hit] positioned ^ ^ ^1 run function sr_mc:runes/frost/step",
  ];
  if (useReturn) {
    addFn("runes/frost/step", [
      "execute if entity @s[tag=sr_hit] run return 0",
      ...frostStepLines,
    ]);
  } else {
    addFn("runes/frost/step", [
      "execute if entity @s[tag=!sr_hit] run function sr_mc:runes/frost/step_body",
    ]);
    addFn("runes/frost/step_body", frostStepLines);
  }

  addFn("runes/frost/impact", [
    "tag @s add sr_hit",
    `particle ${palette.particleSnowflake} ~ ~0.2 ~ 0.9 0.4 0.9 0.04 28`,
    "playsound minecraft:block.glass.place block @a ~ ~ ~ 0.9 1.3",
    `execute as @e[${mobExclusions},distance=..2.8] at @s run function sr_mc:runes/frost/hit_mob`,
    ...build3x3Offsets().map(([dx, dz]) =>
      dx === 0 && dz === 0
        ? "execute positioned ~ ~-0.5 ~ run function sr_mc:runes/frost/tile_center"
        : `execute positioned ~${dx} ~-0.5 ~${dz} run function sr_mc:runes/frost/tile`,
    ),
  ]);

  addFn("runes/frost/hit_mob", [
    "tag @s remove sr_shattered_now",
    "execute if score @s sr_frost matches 3.. run function sr_mc:reactions/shatter",
    "scoreboard players add @s sr_frost 1",
    ...(band.hasDamageCmd
      ? [dealDamageLine(3, "minecraft:freeze", true, "light")]
      : ["execute if entity @s[tag=!sr_shattered_now] run function sr_mc:combat/deal_light"]),
    "tag @s remove sr_shattered_now",
    "effect give @s minecraft:slowness 4 1 true",
    `particle ${palette.particleSnowflake} ~ ~1 ~ 0.3 0.4 0.3 0.02 10`,
    "execute if score @s sr_frost matches 3.. run function sr_mc:status/apply_freeze",
  ]);

  addFn("runes/frost/tile_center", [
    "execute if block ~ ~ ~ minecraft:water run function sr_mc:runes/frost/freeze_blue",
    "execute if block ~ ~1 ~ minecraft:water positioned ~ ~1 ~ run function sr_mc:runes/frost/freeze_blue",
    "execute if block ~ ~ ~ minecraft:fire run function sr_mc:reactions/steam_from_fire",
    "execute if block ~ ~1 ~ minecraft:fire positioned ~ ~1 ~ run function sr_mc:reactions/steam_from_fire",
    "execute if block ~ ~ ~ minecraft:magma_block run function sr_mc:reactions/steam_from_magma",
  ]);

  addFn("runes/frost/tile", [
    "execute if block ~ ~ ~ minecraft:water run function sr_mc:runes/frost/freeze_packed",
    "execute if block ~ ~1 ~ minecraft:water positioned ~ ~1 ~ run function sr_mc:runes/frost/freeze_packed",
    "execute if block ~ ~ ~ minecraft:fire run function sr_mc:reactions/steam_from_fire",
    "execute if block ~ ~1 ~ minecraft:fire positioned ~ ~1 ~ run function sr_mc:reactions/steam_from_fire",
    "execute if block ~ ~ ~ minecraft:magma_block run function sr_mc:reactions/steam_from_magma",
  ]);

  addFn("runes/frost/freeze_blue", [
    "setblock ~ ~ ~ minecraft:blue_ice",
    `execute as ${nearestCaster} run scoreboard players add @s sr_reactions 1`,
    `${ifSafeTarget} function sr_mc:runes/frost/mark_ice_temp`,
    `${ifSafeOpenTarget} function sr_mc:runes/frost/mark_ice_temp`,
  ]);

  addFn("runes/frost/freeze_packed", [
    "setblock ~ ~ ~ minecraft:packed_ice",
    `${ifSafeTarget} function sr_mc:runes/frost/mark_ice_temp`,
    `${ifSafeOpenTarget} function sr_mc:runes/frost/mark_ice_temp`,
  ]);

  addFn("runes/frost/mark_ice_temp", [
    `execute unless entity @e[type=${markerId},tag=sr_ice_tile,distance=..0.7] run ${summonMarker(["sr_marker", "sr_ice_tile", "sr_was_water"])}`,
    bindMarkerToCasterArena("sr_ice_tile"),
    `execute as ${nearest(`type=${markerId},tag=sr_ice_tile,distance=..0.5`)} run scoreboard players set @s sr_timer 200`,
    "# If this water came from melted native ice/snow, delay restoration past sr_ice_tile expiry (monotonic max)",
    `execute as @e[type=${markerId},tag=sr_melt_tile,distance=..0.7] if score @s sr_timer matches ..219 run scoreboard players set @s sr_timer 220`,
  ]);

  // Wall rune (non-overlapping half-open y_rotation angles, clamped inside owner arena bounds)
  addFn("runes/wall/cast", [
    "tag @s add sr_cast_ok",
    "tag @s add sr_caster",
    "tag @s remove sr_hit",
    "tag @s remove sr_wall_in_arena",
    "scoreboard players operation #cast_arena_id sr_step = @s sr_arena_id",
    "execute if score @s sr_in_arena matches 1.. if score @s sr_arena_id matches 1.. run function sr_mc:runes/wall/bind_cast_origin",
    "scoreboard players set @s sr_cd 16",
    "execute if score @s sr_blessing matches 3 run scoreboard players set @s sr_cd 12",
    "scoreboard players set @s sr_step 0",
    "execute anchored eyes positioned ^ ^ ^1 run function sr_mc:runes/wall/step",
    `tag @e[type=${markerId},tag=sr_cast_origin] remove sr_cast_origin`,
    "tag @s remove sr_wall_in_arena",
    "tag @s remove sr_caster",
    "tag @s remove sr_hit",
  ]);

  addFn("runes/wall/bind_cast_origin", [
    "tag @s add sr_wall_in_arena",
    `tag @e[type=${markerId},tag=sr_cast_origin] remove sr_cast_origin`,
    `execute as @e[type=${markerId},tag=sr_arena_origin] if score @s sr_arena_id = #cast_arena_id sr_step run tag @s add sr_cast_origin`,
  ]);

  const wallStepLines = [
    "scoreboard players add @s sr_step 1",
    "particle minecraft:end_rod ~ ~ ~ 0.04 0.04 0.04 0.005 1",
    "# Stop raycast before a 3-layer wall (dy=0..2) can exceed verified arena ceiling (y=9)",
    "scoreboard players set #wall_oob sr_step 0",
    `execute if entity @s[tag=sr_wall_in_arena] align xyz positioned ~-11 ~-7.5 ~-11 unless entity @e[type=${markerId},tag=sr_cast_origin,dx=22,dy=11,dz=22] run scoreboard players set #wall_oob sr_step 1`,
    "execute if score #wall_oob sr_step matches 1 run function sr_mc:runes/wall/impact",
    "execute if entity @s[tag=!sr_hit] unless block ~ ~ ~ #sr_mc:passable run function sr_mc:runes/wall/impact",
    "execute if entity @s[tag=!sr_hit] if score @s sr_step matches 8.. run function sr_mc:runes/wall/impact",
    "execute if entity @s[tag=!sr_hit] positioned ^ ^ ^1 run function sr_mc:runes/wall/step",
  ];
  if (useReturn) {
    addFn("runes/wall/step", [
      "execute if entity @s[tag=sr_hit] run return 0",
      ...wallStepLines,
    ]);
  } else {
    addFn("runes/wall/step", [
      "execute if entity @s[tag=!sr_hit] run function sr_mc:runes/wall/step_body",
    ]);
    addFn("runes/wall/step_body", wallStepLines);
  }

  addFn("runes/wall/impact", [
    "tag @s add sr_hit",
    "playsound minecraft:block.stone.place block @a ~ ~ ~ 1.0 0.85",
    "particle minecraft:cloud ~ ~1 ~ 1.0 0.8 1.0 0.03 14",
    "# Align 3x3 wall perpendicular to caster facing direction (non-overlapping angle sectors)",
    "execute if entity @s[y_rotation=-45..44.99] positioned ~ ~0.2 ~ run function sr_mc:runes/wall/place_x",
    "execute if entity @s[y_rotation=135..180] positioned ~ ~0.2 ~ run function sr_mc:runes/wall/place_x",
    "execute if entity @s[y_rotation=-180..-135.01] positioned ~ ~0.2 ~ run function sr_mc:runes/wall/place_x",
    "execute if entity @s[y_rotation=45..134.99] positioned ~ ~0.2 ~ run function sr_mc:runes/wall/place_z",
    "execute if entity @s[y_rotation=-135..-45.01] positioned ~ ~0.2 ~ run function sr_mc:runes/wall/place_z",
  ]);

  addFn("runes/wall/place_x", buildWallPlacementLines("x"));
  addFn("runes/wall/place_z", buildWallPlacementLines("z"));

  const placeBlockBody = [
    "# Strictly clamp wall placement inside the caster's verified 23x14x23 arena bounds (x:-11..11, y:-4..9, z:-11..11)",
    "scoreboard players set #wall_block_ok sr_step 1",
    `execute if entity ${nearest("type=minecraft:player,tag=sr_caster,tag=sr_wall_in_arena")} align xyz positioned ~-11 ~-9.5 ~-11 unless entity @e[type=${markerId},tag=sr_cast_origin,dx=22,dy=13,dz=22] run scoreboard players set #wall_block_ok sr_step 0`,
    "execute if score #wall_block_ok sr_step matches 1 if block ~ ~ ~ minecraft:water run function sr_mc:runes/wall/place_in_water",
    "execute if score #wall_block_ok sr_step matches 1 if block ~ ~ ~ minecraft:air run function sr_mc:runes/wall/place_in_air",
    "execute if score #wall_block_ok sr_step matches 1 if block ~ ~ ~ minecraft:cave_air run function sr_mc:runes/wall/place_in_air",
  ];
  if (useReturn) {
    addFn("runes/wall/place_block", [
      `execute if entity @e[type=${markerId},tag=sr_wall_block,distance=..0.6] run return 0`,
      ...placeBlockBody,
    ]);
  } else {
    addFn("runes/wall/place_block", [
      `execute unless entity @e[type=${markerId},tag=sr_wall_block,distance=..0.6] run function sr_mc:runes/wall/place_block_open`,
    ]);
    addFn("runes/wall/place_block_open", placeBlockBody);
  }

  addFn("runes/wall/place_in_air", [
    "setblock ~ ~ ~ minecraft:stone_bricks",
    `${ifSafeTarget} function sr_mc:runes/wall/mark_air_temp`,
    `${ifSafeOpenTarget} function sr_mc:runes/wall/mark_air_temp`,
  ]);

  addFn("runes/wall/mark_air_temp", [
    summonMarker(["sr_marker", "sr_wall_block"]),
    bindMarkerToCasterArena("sr_wall_block"),
    `execute as ${nearest(`type=${markerId},tag=sr_wall_block,distance=..0.5`)} run scoreboard players set @s sr_timer 240`,
    "# Preserve underlying steamed water (250t) and native ice/snow (260t) until after this 240t wall expires",
    `execute as @e[type=${markerId},tag=sr_steam_tile,tag=sr_was_water,distance=..0.7] if score @s sr_timer matches ..249 run scoreboard players set @s sr_timer 250`,
    `execute as @e[type=${markerId},tag=sr_melt_tile,distance=..0.7] if score @s sr_timer matches ..259 run scoreboard players set @s sr_timer 260`,
  ]);

  addFn("runes/wall/place_in_water", [
    "setblock ~ ~ ~ minecraft:stone_bricks",
    `${ifSafeTarget} function sr_mc:runes/wall/mark_water_temp`,
    `${ifSafeOpenTarget} function sr_mc:runes/wall/mark_water_temp`,
  ]);

  addFn("runes/wall/mark_water_temp", [
    summonMarker(["sr_marker", "sr_wall_block", "sr_was_water"]),
    bindMarkerToCasterArena("sr_wall_block"),
    `execute as ${nearest(`type=${markerId},tag=sr_wall_block,distance=..0.5`)} run scoreboard players set @s sr_timer 240`,
    "# Preserve underlying native ice/snow (260t) until after this 240t wall restores water",
    `execute as @e[type=${markerId},tag=sr_melt_tile,distance=..0.7] if score @s sr_timer matches ..259 run scoreboard players set @s sr_timer 260`,
  ]);

  // Vine rune
  addFn("runes/vine/cast", [
    "tag @s add sr_cast_ok",
    "tag @s add sr_caster",
    "tag @s remove sr_hit",
    "scoreboard players operation #cast_arena_id sr_step = @s sr_arena_id",
    "scoreboard players set @s sr_cd 14",
    "execute if score @s sr_blessing matches 3 run scoreboard players set @s sr_cd 10",
    "scoreboard players set @s sr_step 0",
    `playsound ${palette.soundMossPlace} block @a ~ ~ ~ 0.9 0.9`,
    "execute anchored eyes positioned ^ ^ ^1 run function sr_mc:runes/vine/step",
    "tag @s remove sr_caster",
    "tag @s remove sr_hit",
  ]);

  const vineStepLines = [
    "scoreboard players add @s sr_step 1",
    "particle minecraft:happy_villager ~ ~ ~ 0.1 0.1 0.1 0.01 2",
    "execute unless block ~ ~ ~ #sr_mc:passable run function sr_mc:runes/vine/impact",
    `execute if entity @s[tag=!sr_hit] if entity @e[${mobExclusions},distance=..1.6] run function sr_mc:runes/vine/impact`,
    "execute if entity @s[tag=!sr_hit] if score @s sr_step matches 12.. run function sr_mc:runes/vine/impact",
    "execute if entity @s[tag=!sr_hit] positioned ^ ^ ^1 run function sr_mc:runes/vine/step",
  ];
  if (useReturn) {
    addFn("runes/vine/step", [
      "execute if entity @s[tag=sr_hit] run return 0",
      ...vineStepLines,
    ]);
  } else {
    addFn("runes/vine/step", [
      "execute if entity @s[tag=!sr_hit] run function sr_mc:runes/vine/step_body",
    ]);
    addFn("runes/vine/step_body", vineStepLines);
  }

  addFn("runes/vine/impact", [
    "tag @s add sr_hit",
    "particle minecraft:happy_villager ~ ~0.2 ~ 0.9 0.3 0.9 0.02 22",
    `particle ${palette.particleSpore} ~ ~0.4 ~ 0.9 0.4 0.9 0.02 18`,
    `playsound ${palette.soundMossPlace} block @a ~ ~ ~ 1.0 0.8`,
    `execute as @e[${mobExclusions},distance=..2.8] at @s run function sr_mc:runes/vine/hit_mob`,
    ...build3x3Offsets().map(
      ([dx, dz]) =>
        `execute positioned ~${dx} ~ ~${dz} run function sr_mc:runes/vine/place_patch`,
    ),
  ]);

  addFn("runes/vine/hit_mob", [
    "scoreboard players set @s sr_vine 160",
    "effect give @s minecraft:slowness 4 3 true",
    "effect give @s minecraft:poison 4 0 true",
    "particle minecraft:happy_villager ~ ~0.8 ~ 0.3 0.4 0.3 0.02 8",
  ]);

  const placePatchBody = [
    "execute if block ~ ~ ~ minecraft:air unless block ~ ~-1 ~ #sr_mc:passable unless block ~ ~-1 ~ minecraft:water run function sr_mc:runes/vine/spawn_tile",
    "execute if block ~ ~1 ~ minecraft:air unless block ~ ~ ~ #sr_mc:passable unless block ~ ~ ~ minecraft:water positioned ~ ~1 ~ run function sr_mc:runes/vine/spawn_tile",
  ];
  if (useReturn) {
    addFn("runes/vine/place_patch", [
      `execute if entity @e[type=${markerId},tag=sr_vine_tile,distance=..0.7] run return 0`,
      ...placePatchBody,
    ]);
  } else {
    addFn("runes/vine/place_patch", [
      `execute unless entity @e[type=${markerId},tag=sr_vine_tile,distance=..0.7] run function sr_mc:runes/vine/place_patch_open`,
    ]);
    addFn("runes/vine/place_patch_open", placePatchBody);
  }

  addFn("runes/vine/spawn_tile", [
    `setblock ~ ~ ~ ${palette.vineCarpetId}`,
    `${ifSafeTarget} function sr_mc:runes/vine/mark_vine_temp`,
    `${ifSafeOpenTarget} function sr_mc:runes/vine/mark_vine_temp`,
    `${ifPersistOpenTarget} function sr_mc:runes/vine/mark_vine_persist`,
  ]);

  addFn("runes/vine/mark_vine_temp", [
    summonMarker(["sr_marker", "sr_vine_tile"]),
    bindMarkerToCasterArena("sr_vine_tile"),
    `execute as ${nearest(`type=${markerId},tag=sr_vine_tile,distance=..0.5`)} run scoreboard players set @s sr_timer 160`,
  ]);

  addFn("runes/vine/mark_vine_persist", [
    summonMarker(["sr_marker", "sr_vine_tile", "sr_persist"]),
    `execute as ${nearest(`type=${markerId},tag=sr_vine_tile,distance=..0.5`)} run scoreboard players set @s sr_timer 160`,
  ]);

  // Rift knockback rune (wall slam, bridge edge push, fire/vine double reaction)
  addFn("runes/rift/cast", [
    "tag @s add sr_cast_ok",
    "tag @s add sr_caster",
    "tag @s remove sr_hit",
    "scoreboard players operation #cast_arena_id sr_step = @s sr_arena_id",
    "scoreboard players set @s sr_cd 14",
    "execute if score @s sr_blessing matches 3 run scoreboard players set @s sr_cd 10",
    "scoreboard players set @s sr_step 0",
    "playsound minecraft:entity.player.attack.knockback player @a ~ ~ ~ 0.9 0.85",
    "execute anchored eyes positioned ^ ^ ^1 run function sr_mc:runes/rift/step",
    "tag @s remove sr_caster",
    "tag @s remove sr_hit",
  ]);

  const riftStepLines = [
    "scoreboard players add @s sr_step 1",
    "particle minecraft:cloud ~ ~ ~ 0.12 0.12 0.12 0.02 2",
    "execute unless block ~ ~ ~ #sr_mc:passable run function sr_mc:runes/rift/impact",
    `execute if entity @s[tag=!sr_hit] if entity @e[${mobExclusions},distance=..2.0] run function sr_mc:runes/rift/impact`,
    "execute if entity @s[tag=!sr_hit] if score @s sr_step matches 10.. run function sr_mc:runes/rift/impact",
    "execute if entity @s[tag=!sr_hit] positioned ^ ^ ^1 run function sr_mc:runes/rift/step",
  ];
  if (useReturn) {
    addFn("runes/rift/step", [
      "execute if entity @s[tag=sr_hit] run return 0",
      ...riftStepLines,
    ]);
  } else {
    addFn("runes/rift/step", [
      "execute if entity @s[tag=!sr_hit] run function sr_mc:runes/rift/step_body",
    ]);
    addFn("runes/rift/step_body", riftStepLines);
  }

  addFn("runes/rift/impact", [
    "tag @s add sr_hit",
    "particle minecraft:cloud ~ ~0.4 ~ 1.0 0.5 1.0 0.08 20",
    "playsound minecraft:entity.generic.explode player @a ~ ~ ~ 0.5 1.6",
    `execute as @e[${mobExclusions},distance=..3.2] at @s run function sr_mc:runes/rift/knockback_mob`,
  ]);

  addFn("runes/rift/knockback_mob", [
    "tag @s remove sr_rift_fire_done",
    "tag @s remove sr_rift_hit_done",
    "function sr_mc:runes/rift/hit_mob",
    `execute at @s rotated as ${nearestCaster} rotated ~ 0 positioned ^ ^ ^1.8 run function sr_mc:runes/rift/push_check`,
    "tag @s remove sr_rift_fire_done",
    "tag @s remove sr_rift_hit_done",
  ]);

  addFn("runes/rift/hit_mob", [
    "# Double reaction bonus when target is primed with vine or fire",
    "execute if score @s sr_vine matches 1.. run function sr_mc:runes/rift/prime_vine",
    "execute if entity @s[tag=!sr_rift_fire_done] if score @s sr_burn matches 1.. run function sr_mc:runes/rift/bonus_fire",
    "execute if entity @s[tag=!sr_rift_fire_done] if block ~ ~ ~ minecraft:fire run function sr_mc:runes/rift/bonus_fire",
    ...(band.hasDamageCmd
      ? [dealDamageLine(3, "minecraft:magic", true, "light")]
      : ["execute if entity @s[tag=!sr_rift_hit_done] run function sr_mc:combat/deal_light"]),
  ]);

  addFn("runes/rift/prime_vine", [
    "tag @s add sr_rift_fire_done",
    "tag @s add sr_rift_hit_done",
    "function sr_mc:reactions/vine_burn",
  ]);

  addFn("runes/rift/bonus_fire", [
    "tag @s add sr_rift_fire_done",
    "tag @s add sr_rift_hit_done",
    ...(band.hasDamageCmd
      ? [dealDamageLine(5, "minecraft:in_fire", true, "light")]
      : ["function sr_mc:combat/deal_heavy"]),
  ]);

  addFn("runes/rift/push_check", [
    "scoreboard players set #rift_ok sr_step 0",
    "execute if block ~ ~ ~ #sr_mc:passable if block ~ ~1 ~ #sr_mc:passable run scoreboard players set #rift_ok sr_step 1",
    "execute if score #rift_ok sr_step matches 1 run tp @s ~ ~ ~",
    "execute if score #rift_ok sr_step matches 1 if entity @s[tag=!sr_rift_fire_done] if block ~ ~ ~ minecraft:fire run function sr_mc:runes/rift/dest_fire",
    "execute if score #rift_ok sr_step matches 0 run function sr_mc:runes/rift/wall_slam",
  ]);

  addFn("runes/rift/dest_fire", [
    "tag @s add sr_rift_fire_done",
    ...(band.hasDamageCmd
      ? [dealDamageLine(5, "minecraft:in_fire", true, "light")]
      : ["execute if entity @s[tag=!sr_rift_hit_done] run function sr_mc:combat/deal_heavy"]),
    "tag @s add sr_rift_hit_done",
  ]);

  addFn("runes/rift/wall_slam", [
    ...(band.hasDamageCmd
      ? [dealDamageLine(6, "minecraft:magic", true, "heavy")]
      : ["execute if entity @s[tag=!sr_rift_hit_done] run function sr_mc:combat/deal_heavy"]),
    "effect give @s minecraft:slowness 2 10 true",
    "particle minecraft:crit ~ ~0.8 ~ 0.5 0.5 0.5 0.1 12",
    "playsound minecraft:entity.player.attack.knockback hostile @a ~ ~ ~ 0.9 0.7",
    `execute as ${nearestCaster} run scoreboard players add @s sr_reactions 1`,
    tellraw(
      nearestCaster,
      { text: "✦ 觸發反應：界躍撞牆！", color: "light_purple", bold: true },
      band,
    ),
  ]);

  // Elemental reactions
  addFn("reactions/steam_from_water", [
    "setblock ~ ~ ~ minecraft:air",
    `${ifSafeTarget} function sr_mc:reactions/mark_steam_water_safe`,
    `${ifSafeOpenTarget} function sr_mc:reactions/mark_steam_water_safe`,
    `${ifPersistOpenTarget} function sr_mc:reactions/mark_steam_water_persist`,
    "# Delay native ice/snow restoration so steam restores water first (100t < 180t, monotonic max)",
    `execute as @e[type=${markerId},tag=sr_melt_tile,distance=..0.7] if score @s sr_timer matches ..179 run scoreboard players set @s sr_timer 180`,
    "particle minecraft:cloud ~ ~0.4 ~ 0.45 0.45 0.45 0.03 10",
    "playsound minecraft:block.fire.extinguish block @a ~ ~ ~ 0.7 1.2",
    `execute as ${nearestCaster} run scoreboard players add @s sr_reactions 1`,
  ]);

  addFn("reactions/mark_steam_water_safe", [
    `execute unless entity @e[type=${markerId},tag=sr_steam_tile,distance=..0.7] run ${summonMarker(["sr_marker", "sr_steam_tile", "sr_was_water"])}`,
    bindMarkerToCasterArena("sr_steam_tile"),
    `execute as ${nearest(`type=${markerId},tag=sr_steam_tile,distance=..0.5`)} run scoreboard players set @s sr_timer 100`,
  ]);

  addFn("reactions/mark_steam_water_persist", [
    `execute unless entity @e[type=${markerId},tag=sr_steam_tile,distance=..0.7] run ${summonMarker(["sr_marker", "sr_steam_tile", "sr_persist"])}`,
    `execute as ${nearest(`type=${markerId},tag=sr_steam_tile,distance=..0.5`)} run scoreboard players set @s sr_timer 100`,
  ]);

  addFn("reactions/steam_from_fire", [
    "setblock ~ ~ ~ minecraft:air",
    `execute as @e[type=${markerId},tag=sr_fire_tile,distance=..0.7] at @s run function sr_mc:world/restore_fire_block`,
    `kill @e[type=${markerId},tag=sr_fire_tile,distance=..0.7]`,
    `execute unless entity @e[type=${markerId},tag=sr_steam_tile,distance=..0.7] run ${summonMarker(["sr_marker", "sr_steam_tile"])}`,
    bindMarkerToCasterArena("sr_steam_tile"),
    `execute as ${nearest(`type=${markerId},tag=sr_steam_tile,distance=..0.5`)} run scoreboard players set @s sr_timer 100`,
    "particle minecraft:cloud ~ ~0.5 ~ 0.5 0.4 0.5 0.03 12",
    "playsound minecraft:block.fire.extinguish block @a ~ ~ ~ 0.8 1.0",
    `execute as ${nearestCaster} run scoreboard players add @s sr_reactions 1`,
  ]);

  addFn("reactions/steam_from_magma", [
    "particle minecraft:cloud ~ ~1.2 ~ 0.45 0.45 0.45 0.03 10",
    "playsound minecraft:block.fire.extinguish block @a ~ ~ ~ 0.7 1.1",
    `execute as ${nearestCaster} run scoreboard players add @s sr_reactions 1`,
  ]);

  const meltNativeBody = [
    "# Track native ice/snow before melting when in arena or sr_safe_mode",
    `${ifSafeTarget} function sr_mc:reactions/mark_melt_safe`,
    `${ifSafeOpenTarget} function sr_mc:reactions/mark_melt_safe`,
    "setblock ~ ~ ~ minecraft:water",
    "particle minecraft:splash ~ ~0.6 ~ 0.35 0.25 0.35 0.04 10",
    "particle minecraft:cloud ~ ~0.6 ~ 0.3 0.2 0.3 0.02 4",
    `execute as ${nearestCaster} run scoreboard players add @s sr_reactions 1`,
  ];
  if (useReturn) {
    addFn("reactions/melt_ice", [
      "# Temporary frost-bridge ice restores to water directly without adding a native melt marker",
      `execute if entity @e[type=${markerId},tag=sr_ice_tile,distance=..0.7] run return run function sr_mc:reactions/melt_temp_ice`,
      ...meltNativeBody,
    ]);
  } else {
    addFn("reactions/melt_ice", [
      "# Temporary frost-bridge ice restores to water directly without adding a native melt marker",
      "scoreboard players set #melt_temp sr_step 0",
      `execute if entity @e[type=${markerId},tag=sr_ice_tile,distance=..0.7] run function sr_mc:reactions/melt_temp_ice`,
      "execute if score #melt_temp sr_step matches 0 run function sr_mc:reactions/melt_native_ice",
    ]);
    addFn("reactions/melt_native_ice", meltNativeBody);
  }

  addFn("reactions/melt_temp_ice", [
    "scoreboard players set #melt_temp sr_step 1",
    "setblock ~ ~ ~ minecraft:water",
    `kill @e[type=${markerId},tag=sr_ice_tile,distance=..0.7]`,
    "particle minecraft:splash ~ ~0.6 ~ 0.35 0.25 0.35 0.04 10",
    "particle minecraft:cloud ~ ~0.6 ~ 0.3 0.2 0.3 0.02 4",
    `execute as ${nearestCaster} run scoreboard players add @s sr_reactions 1`,
  ]);

  const markMeltSafeBody = [
    summonMarker(["sr_marker", "sr_melt_tile"]),
    bindMarkerToCasterArena("sr_melt_tile"),
    `execute as ${nearest(`type=${markerId},tag=sr_melt_tile,distance=..0.5`)} run scoreboard players set @s sr_timer 180`,
    ...buildMeltTagLines("sr_melt_tile"),
  ];
  if (useReturn) {
    addFn("reactions/mark_melt_safe", [
      `execute if entity @e[type=${markerId},tag=sr_melt_tile,distance=..0.7] run return 0`,
      ...markMeltSafeBody,
    ]);
  } else {
    addFn("reactions/mark_melt_safe", [
      `execute unless entity @e[type=${markerId},tag=sr_melt_tile,distance=..0.7] run function sr_mc:reactions/mark_melt_safe_spawn`,
    ]);
    addFn("reactions/mark_melt_safe_spawn", markMeltSafeBody);
  }

  addFn("reactions/vine_burn", [
    "tag @s add sr_flame_reacted",
    "scoreboard players set @s sr_vine 0",
    ...(band.hasDamageCmd
      ? [
          dealDamageLine(9, "minecraft:magic", true, "heavy"),
          `execute if entity ${nearest("type=minecraft:player,tag=sr_caster,scores={sr_blessing=1}")} run ${dealDamageLine(4, "minecraft:in_fire", true, "light")}`,
        ]
      : [
          "# Pre-1.19.4 single heavy hit avoids hurtTime swallowing a second same-tick bonus",
          "function sr_mc:combat/deal_heavy",
        ]),
    "particle minecraft:explosion ~ ~0.8 ~ 0.4 0.4 0.4 0.02 3",
    "particle minecraft:flame ~ ~0.8 ~ 0.8 0.6 0.8 0.08 24",
    "playsound minecraft:entity.generic.explode hostile @a ~ ~ ~ 0.8 1.3",
    `execute as ${nearestCaster} run scoreboard players add @s sr_reactions 1`,
    tellraw(
      nearestCaster,
      { text: "✦ 觸發反應：荊棘燃爆！", color: "gold", bold: true },
      band,
    ),
  ]);

  addFn("reactions/shatter", [
    "tag @s add sr_shattered_now",
    ...(band.hasDamageCmd
      ? [
          dealDamageLine(8, "minecraft:magic", true, "heavy"),
          `execute if entity ${nearest("type=minecraft:player,tag=sr_caster,scores={sr_blessing=2}")} run ${dealDamageLine(4, "minecraft:magic", true, "light")}`,
        ]
      : [
          "# Pre-1.19.4 single heavy hit avoids hurtTime swallowing a second same-tick bonus",
          "function sr_mc:combat/deal_heavy",
        ]),
    `execute if entity ${nearest("type=minecraft:player,tag=sr_caster,scores={sr_blessing=2}")} run effect give @s minecraft:slowness 6 255 true`,
    `execute unless entity ${nearest("type=minecraft:player,tag=sr_caster,scores={sr_blessing=2}")} run scoreboard players set @s sr_frost 0`,
    "particle minecraft:crit ~ ~1 ~ 0.5 0.5 0.5 0.1 16",
    `particle ${palette.particleSnowflake} ~ ~1 ~ 0.6 0.6 0.6 0.08 18`,
    "playsound minecraft:block.glass.break block @a ~ ~ ~ 1.0 1.4",
    `execute as ${nearestCaster} run scoreboard players add @s sr_reactions 1`,
    tellraw(
      nearestCaster,
      { text: "✦ 觸發反應：寒霜碎裂！", color: "aqua", bold: true },
      band,
    ),
  ]);

  // Status ticking
  addFn("status/apply_freeze", [
    "effect give @s minecraft:slowness 4 255 true",
    "effect give @s minecraft:mining_fatigue 4 255 true",
    `particle ${palette.particleSnowflake} ~ ~1 ~ 0.4 0.6 0.4 0.01 12`,
  ]);

  addFn("status/tick_burn", [
    "scoreboard players remove @s sr_burn 1",
    "particle minecraft:flame ~ ~0.9 ~ 0.25 0.35 0.25 0.01 2",
    `execute if score @s sr_burn matches 20 run ${dealDamageLine(2, "minecraft:on_fire", false, "light")}`,
    `execute if score @s sr_burn matches 40 run ${dealDamageLine(2, "minecraft:on_fire", false, "light")}`,
    `execute if score @s sr_burn matches 60 run ${dealDamageLine(2, "minecraft:on_fire", false, "light")}`,
  ]);

  addFn("status/tick_frost", [
    `execute if score @s sr_frost matches 3.. run particle ${palette.particleSnowflake} ~ ~1 ~ 0.35 0.45 0.35 0.01 2`,
    "execute if score @s sr_frost matches 3.. run effect give @s minecraft:slowness 1 255 true",
    "execute if score @s sr_frost matches 3.. run effect give @s minecraft:mining_fatigue 1 255 true",
  ]);

  addFn("status/tick_vine", [
    "scoreboard players remove @s sr_vine 1",
    "particle minecraft:happy_villager ~ ~0.4 ~ 0.25 0.2 0.25 0.01 1",
  ]);

  // World marker ticking & deterministic cleanup
  addFn("world/tick_marker", [
    "# Only decrement markers that carry a timer (sr_arena_origin and sr_return_pos stay persistent)",
    "execute if score @s sr_timer matches 1.. run scoreboard players remove @s sr_timer 1",
    "",
    "# Steam cloud particles and soft slowness on living mobs",
    "execute if entity @s[tag=sr_steam_tile] run particle minecraft:cloud ~ ~0.5 ~ 0.4 0.35 0.4 0.01 3",
    `execute if entity @s[tag=sr_steam_tile] as @e[${mobExclusions},distance=..1.5] run effect give @s minecraft:slowness 1 0 true`,
    "",
    "# Fire tile aura, periodic burn refresh, and guarded wildfire ring spread",
    `execute if entity @s[tag=sr_fire_tile] run particle ${palette.particleSmallFlame} ~ ~0.2 ~ 0.25 0.2 0.25 0.01 1`,
    "execute if entity @s[tag=sr_fire_tile,tag=!sr_spread_done,scores={sr_timer=..84}] run function sr_mc:runes/flame/spread_ring",
    `execute if entity @s[tag=sr_fire_tile] as @e[${mobExclusions},distance=..1.1] run function sr_mc:world/fire_touch`,
    "",
    "# Vine tile refreshes snare on living mobs walking over it",
    `execute if entity @s[tag=sr_vine_tile] as @e[${mobExclusions},distance=..1.1] run function sr_mc:world/vine_touch`,
    "",
    "# Expire temporary blocks cleanly",
    "execute if entity @s[tag=sr_wall_block,scores={sr_timer=0}] run function sr_mc:world/expire_wall",
    "execute if entity @s[tag=sr_ice_tile,scores={sr_timer=0}] run function sr_mc:world/expire_ice",
    "execute if entity @s[tag=sr_steam_tile,scores={sr_timer=0}] run function sr_mc:world/expire_steam",
    "execute if entity @s[tag=sr_vine_tile,scores={sr_timer=0}] run function sr_mc:world/expire_vine",
    "execute if entity @s[tag=sr_fire_tile,scores={sr_timer=0}] run function sr_mc:world/expire_fire",
    "execute if entity @s[tag=sr_melt_tile,scores={sr_timer=0}] run function sr_mc:world/expire_melt",
  ]);

  // Refresh sr_burn only when low (<= 20) so tick_burn reliably fires damage at 20 every 20 ticks.
  addFn("world/fire_touch", [
    "execute unless score @s sr_burn matches 21.. run scoreboard players set @s sr_burn 40",
  ]);

  addFn("world/vine_touch", [
    "effect give @s minecraft:slowness 2 2 true",
    "execute unless score @s sr_vine matches 60.. run scoreboard players set @s sr_vine 80",
  ]);

  addFn("world/expire_wall", [
    "execute if entity @s[tag=sr_was_water] if block ~ ~ ~ minecraft:stone_bricks run setblock ~ ~ ~ minecraft:water",
    "execute if entity @s[tag=!sr_was_water] if block ~ ~ ~ minecraft:stone_bricks run setblock ~ ~ ~ minecraft:air",
    "particle minecraft:cloud ~ ~0.5 ~ 0.25 0.25 0.25 0.01 2",
    "kill @s",
  ]);

  addFn("world/expire_ice", [
    "execute if block ~ ~ ~ minecraft:packed_ice run setblock ~ ~ ~ minecraft:water",
    "execute if block ~ ~ ~ minecraft:blue_ice run setblock ~ ~ ~ minecraft:water",
    "kill @s",
  ]);

  addFn("world/expire_steam", [
    "execute if entity @s[tag=!sr_persist] if entity @s[tag=sr_was_water] if block ~ ~ ~ minecraft:air run setblock ~ ~ ~ minecraft:water",
    "kill @s",
  ]);

  if (useReturn) {
    addFn("world/expire_vine", [
      "execute if entity @s[tag=sr_persist] run return run kill @s",
      `execute if block ~ ~ ~ ${palette.vineCarpetId} run setblock ~ ~ ~ minecraft:air`,
      "kill @s",
    ]);
  } else {
    addFn("world/expire_vine", [
      `execute if entity @s[tag=!sr_persist] if block ~ ~ ~ ${palette.vineCarpetId} run setblock ~ ~ ~ minecraft:air`,
      "kill @s",
    ]);
  }

  const restoreFireBody = [
    "execute if block ~ ~ ~ minecraft:fire run setblock ~ ~ ~ minecraft:air",
    ...buildFireRestoreLines(),
  ];
  if (useReturn) {
    addFn("world/restore_fire_block", [
      "execute if entity @s[tag=sr_persist] run return 0",
      ...restoreFireBody,
    ]);
  } else {
    addFn("world/restore_fire_block", [
      "execute if entity @s[tag=!sr_persist] run function sr_mc:world/restore_fire_block_do",
    ]);
    addFn("world/restore_fire_block_do", restoreFireBody);
  }

  addFn("world/expire_fire", [
    "function sr_mc:world/restore_fire_block",
    "kill @s",
  ]);

  addFn("world/bind_arena_marker", [
    "tag @s add sr_arena_marker",
    "scoreboard players operation @s sr_arena_id = #cast_arena_id sr_step",
  ]);

  addFn("world/expire_melt", [
    ...buildMeltRestoreLines(),
    "kill @s",
  ]);

  // Arena: Frostfire Crossing (霜焰斷橋) — per-owner / per-arena isolated lifecycle
  const tagTargetOriginByCaller = [
    `tag @e[type=${markerId},tag=sr_target_origin] remove sr_target_origin`,
    "scoreboard players operation #target_arena_id sr_step = @s sr_arena_id",
    `execute as @e[type=${markerId},tag=sr_arena_origin] if score @s sr_arena_id = #target_arena_id sr_step run tag @s add sr_target_origin`,
  ];

  addFn("arena/check_overlap", [
    "# Refuse starting a new arena whose 23x14x23 footprint overlaps any loaded arena origin",
    "scoreboard players set #arena_overlap sr_step 0",
    `execute positioned ~-22.5 ~-13.5 ~-22.5 if entity @e[type=${markerId},tag=sr_arena_origin,dx=44,dy=26,dz=44] run scoreboard players set #arena_overlap sr_step 1`,
  ]);

  if (useReturn) {
    addFn("arena/try_start", [
      "# If caller already owns an active arena, replay only their own loaded origin (otherwise busy)",
      "execute if score @s sr_in_arena matches 1.. if score @s sr_arena_id matches 1.. run return run function sr_mc:arena/try_start_replay",
      "",
      "# Check overlap against any loaded arena origin before running full 7,406-block sky clearance",
      "execute align xyz positioned ~0.5 ~24 ~0.5 run function sr_mc:arena/check_overlap",
      "execute if score #arena_overlap sr_step matches 1 run return run function sr_mc:arena/busy",
      "",
      "# Check full 23x14x23 sky clearance at the exact integer-block-centered origin start.mcfunction will summon",
      "tag @s remove sr_sky_ok",
      "execute align xyz positioned ~0.5 ~24 ~0.5 run function sr_mc:arena/check_sky",
      "execute if entity @s[tag=!sr_sky_ok] run return run function sr_mc:arena/blocked_sky",
      "tag @s remove sr_sky_ok",
      "function sr_mc:arena/start",
    ]);
    addFn("arena/try_start_replay", [
      ...tagTargetOriginByCaller,
      `execute if entity @e[type=${markerId},tag=sr_target_origin] run return run function sr_mc:arena/start`,
      "function sr_mc:arena/busy",
    ]);
  } else {
    addFn("arena/try_start", [
      "# If caller already owns an active arena, replay only their own loaded origin (otherwise busy)",
      "tag @s remove sr_start_decided",
      "execute if score @s sr_in_arena matches 1.. if score @s sr_arena_id matches 1.. run function sr_mc:arena/try_start_replay",
      "execute if entity @s[tag=!sr_start_decided] run function sr_mc:arena/try_start_new",
      "tag @s remove sr_start_decided",
    ]);
    addFn("arena/try_start_replay", [
      "tag @s add sr_start_decided",
      ...tagTargetOriginByCaller,
      "scoreboard players set #replay_found sr_step 0",
      `execute if entity @e[type=${markerId},tag=sr_target_origin] run scoreboard players set #replay_found sr_step 1`,
      "execute if score #replay_found sr_step matches 1 run function sr_mc:arena/start",
      "execute if score #replay_found sr_step matches 0 run function sr_mc:arena/busy",
    ]);
    addFn("arena/try_start_busy", [
      "tag @s add sr_start_decided",
      "function sr_mc:arena/busy",
    ]);
    addFn("arena/try_start_new", [
      "execute align xyz positioned ~0.5 ~24 ~0.5 run function sr_mc:arena/check_overlap",
      "execute if score #arena_overlap sr_step matches 1 run function sr_mc:arena/try_start_busy",
      "execute if score #arena_overlap sr_step matches 0 run function sr_mc:arena/try_start_sky",
    ]);
    addFn("arena/try_start_sky", [
      "tag @s remove sr_sky_ok",
      "execute align xyz positioned ~0.5 ~24 ~0.5 run function sr_mc:arena/check_sky",
      "execute if entity @s[tag=sr_sky_ok] run function sr_mc:arena/start",
      "execute if entity @s[tag=!sr_sky_ok] run function sr_mc:arena/blocked_sky",
      "tag @s remove sr_sky_ok",
    ]);
  }

  addFn("arena/busy", [
    tellraw(
      "@s",
      {
        text: "⚠ 目前已有另一場「霜焰斷橋」浮島戰場進行中，請等待結束後再開始（可先 ",
        color: "yellow",
        extra: [
          {
            text: "[⚔ 領取5元素符印]",
            color: "aqua",
            bold: true,
            click: { action: "run_command", command: "/trigger sr_kit" },
            hover: "在當前位置自由試用 5 枚元素符印",
          },
          { text: " ）。", color: "yellow" },
        ],
      },
      band,
    ),
  ]);

  // Chunk loaded & full-volume 7,406-block sky clearance check.
  if (!band.hasIfLoaded) {
    // Pre-1.19.4 lacks `execute if loaded`. Both `if block air` and `unless block air` fail silently on unloaded chunks.
    addFn("arena/check_loaded", [
      "# Pre-1.19.4 fallback: verify all 8 bounding corners respond to block tests",
      "scoreboard players set #loaded_corners sr_step 0",
      "scoreboard players set #arena_loaded sr_step 0",
      ...ARENA_CORNERS.flatMap(([x, y, z]) => [
        "scoreboard players set #corner_ok sr_step 0",
        `execute if block ${rel(x)} ${rel(y)} ${rel(z)} minecraft:air run scoreboard players set #corner_ok sr_step 1`,
        `execute unless block ${rel(x)} ${rel(y)} ${rel(z)} minecraft:air run scoreboard players set #corner_ok sr_step 1`,
        "scoreboard players operation #loaded_corners sr_step += #corner_ok sr_step",
      ]),
      "execute if score #loaded_corners sr_step matches 8 run scoreboard players set #arena_loaded sr_step 1",
    ]);

    addFn("arena/check_sky", [
      "# Full-volume read-only verification of the 23x14x23 bounding box (x:-11..11, y:-4..9, z:-11..11)",
      "scoreboard players set #sky_clear sr_step 0",
      "function sr_mc:arena/check_loaded",
      "execute if score #arena_loaded sr_step matches 1 run function sr_mc:arena/check_sky_scan",
      "execute if score #arena_loaded sr_step matches 1 if score #sky_clear sr_step matches 7406 run tag @s add sr_sky_ok",
    ]);

    addFn("arena/check_sky_scan", [
      ...Array.from({ length: 14 }, (_, i) => i - 4).map(
        (y) => `execute positioned ~ ${rel(y)} ~ run function sr_mc:arena/check_layer`,
      ),
    ]);

    addFn("arena/check_layer", [
      ...Array.from({ length: 23 }, (_, i) => i - 11).map(
        (x) => `execute positioned ${rel(x)} ~ ~ run function sr_mc:arena/check_row`,
      ),
    ]);

    addFn("arena/check_row", [
      ...Array.from({ length: 23 }, (_, i) => i - 11).map(
        (z) => `execute if block ~ ~ ${rel(z)} #sr_mc:clear_air run scoreboard players add #sky_clear sr_step 1`,
      ),
    ]);
  } else if (useReturn) {
    addFn("arena/check_loaded", [
      "# Verify all 8 bounding corners are loaded before clearing/rebuilding",
      "scoreboard players set #arena_loaded sr_step 1",
      ...ARENA_CORNERS.map(
        ([x, y, z]) =>
          `execute unless loaded ${rel(x)} ${rel(y)} ${rel(z)} run return run scoreboard players set #arena_loaded sr_step 0`,
      ),
    ]);

    addFn("arena/check_sky", [
      "# Full-volume read-only verification of the 23x14x23 bounding box (x:-11..11, y:-4..9, z:-11..11)",
      "scoreboard players set #sky_blocked sr_step 0",
      ...ARENA_CORNERS.map(
        ([x, y, z]) =>
          `execute unless loaded ${rel(x)} ${rel(y)} ${rel(z)} run return run scoreboard players set #sky_blocked sr_step 1`,
      ),
      ...Array.from({ length: 14 }, (_, i) => i - 4).map(
        (y) => `execute positioned ~ ${rel(y)} ~ run function sr_mc:arena/check_layer`,
      ),
      "execute if score #sky_blocked sr_step matches 0 run tag @s add sr_sky_ok",
    ]);

    addFn("arena/check_layer", [
      "execute if score #sky_blocked sr_step matches 1.. run return 0",
      ...Array.from({ length: 23 }, (_, i) => i - 11).map(
        (x) => `execute positioned ${rel(x)} ~ ~ run function sr_mc:arena/check_row`,
      ),
    ]);

    addFn("arena/check_row", [
      "execute if score #sky_blocked sr_step matches 1.. run return 0",
      ...Array.from({ length: 23 }, (_, i) => i - 11).map(
        (z) =>
          `execute unless block ~ ~ ${rel(z)} #sr_mc:clear_air run return run scoreboard players set #sky_blocked sr_step 1`,
      ),
    ]);
  } else {
    // 1.19.4 and 1.20-1.20.1: has `execute if loaded` but no `return run`.
    addFn("arena/check_loaded", [
      "# Verify all 8 bounding corners are loaded before clearing/rebuilding",
      "scoreboard players set #arena_loaded sr_step 1",
      ...ARENA_CORNERS.map(
        ([x, y, z]) =>
          `execute unless loaded ${rel(x)} ${rel(y)} ${rel(z)} run scoreboard players set #arena_loaded sr_step 0`,
      ),
    ]);

    addFn("arena/check_sky", [
      "# Full-volume read-only verification of the 23x14x23 bounding box (x:-11..11, y:-4..9, z:-11..11)",
      "scoreboard players set #sky_blocked sr_step 0",
      ...ARENA_CORNERS.map(
        ([x, y, z]) =>
          `execute unless loaded ${rel(x)} ${rel(y)} ${rel(z)} run scoreboard players set #sky_blocked sr_step 1`,
      ),
      "execute if score #sky_blocked sr_step matches 0 run function sr_mc:arena/check_sky_scan",
      "execute if score #sky_blocked sr_step matches 0 run tag @s add sr_sky_ok",
    ]);

    addFn("arena/check_sky_scan", [
      ...Array.from({ length: 14 }, (_, i) => i - 4).map(
        (y) => `execute positioned ~ ${rel(y)} ~ run function sr_mc:arena/check_layer`,
      ),
    ]);

    addFn("arena/check_layer", [
      "execute if score #sky_blocked sr_step matches 0 run function sr_mc:arena/check_layer_body",
    ]);

    addFn("arena/check_layer_body", [
      ...Array.from({ length: 23 }, (_, i) => i - 11).map(
        (x) => `execute positioned ${rel(x)} ~ ~ run function sr_mc:arena/check_row`,
      ),
    ]);

    addFn("arena/check_row", [
      "execute if score #sky_blocked sr_step matches 0 run function sr_mc:arena/check_row_body",
    ]);

    addFn("arena/check_row_body", [
      ...Array.from({ length: 23 }, (_, i) => i - 11).map(
        (z) =>
          `execute unless block ~ ~ ${rel(z)} #sr_mc:clear_air run scoreboard players set #sky_blocked sr_step 1`,
      ),
    ]);
  }

  addFn("arena/blocked_sky", [
    tellraw(
      "@s",
      {
        text: "⚠ 上方空間不足或區塊未完全載入（需要 23×14×23 淨空且高於地面 24 格），請移至空曠戶外後再輸入 /trigger sr_play！",
        color: "yellow",
      },
      band,
    ),
  ]);

  addFn("arena/build_failed", [
    tellraw(
      "@s",
      {
        text: "⚠ 浮島戰場建立失敗（區塊未完全載入或落腳點異常），已取消傳送以免跌落。請確認區塊已載入後再試！",
        color: "yellow",
      },
      band,
    ),
  ]);

  addFn("arena/abort_start", [
    `execute at @e[type=${markerId},tag=sr_origin_new] run fill ~-11 ~-4 ~-11 ~11 ~9 ~11 minecraft:air`,
    `kill @e[type=${markerId},tag=sr_origin_new]`,
    `kill @e[type=${markerId},tag=sr_return_new]`,
    "tag @s remove sr_return_created",
    "function sr_mc:arena/build_failed",
  ]);

  const startNewBody = [
    "# Allocate unique monotonic arena ID bound to this owner",
    "execute unless score @s sr_owner_id matches 1.. run function sr_mc:player/assign_id",
    "scoreboard players add #next_arena_id sr_step 1",
    "scoreboard players operation #target_arena_id sr_step = #next_arena_id sr_step",
    "scoreboard players operation #owner_id sr_step = @s sr_owner_id",
    "",
    "# Create owner-scoped return anchor (tagged sr_return_new for rollback on build failure)",
    "tag @s add sr_return_created",
    `kill @e[type=${markerId},tag=sr_return_new]`,
    summonMarker(["sr_marker", "sr_return_pos", "sr_return_new"]),
    `execute as @e[type=${markerId},tag=sr_return_new] run scoreboard players operation @s sr_arena_id = #target_arena_id sr_step`,
    `execute as @e[type=${markerId},tag=sr_return_new] run scoreboard players operation @s sr_owner_id = #owner_id sr_step`,
    "",
    "# Anchor floating island centered on integer block coordinates 24 blocks above player",
    `kill @e[type=${markerId},tag=sr_origin_new]`,
    `execute align xyz positioned ~0.5 ~24 ~0.5 run ${summonMarker(["sr_marker", "sr_arena_origin", "sr_origin_new"])}`,
    `execute as @e[type=${markerId},tag=sr_origin_new] run scoreboard players operation @s sr_arena_id = #target_arena_id sr_step`,
    `execute as @e[type=${markerId},tag=sr_origin_new] run scoreboard players operation @s sr_owner_id = #owner_id sr_step`,
    `execute as @e[type=${markerId},tag=sr_origin_new] run scoreboard players set @s sr_prev_mobs 0`,
    `execute at @e[type=${markerId},tag=sr_origin_new] run function sr_mc:arena/build`,
  ];

  const commitNewBody = [
    "scoreboard players operation @s sr_arena_id = #target_arena_id sr_step",
    `tag @e[type=${markerId},tag=sr_target_origin] remove sr_target_origin`,
    `tag @e[type=${markerId},tag=sr_origin_new] add sr_target_origin`,
    `tag @e[type=${markerId},tag=sr_origin_new] remove sr_origin_new`,
    `tag @e[type=${markerId},tag=sr_return_new] remove sr_return_new`,
    "tag @s remove sr_return_created",
    "function sr_mc:arena/begin_player",
    `tag @e[type=${markerId},tag=sr_target_origin] remove sr_target_origin`,
  ];

  if (useReturn) {
    addFn("arena/start", [
      "# On replay inside caller's active arena, rebuild only their own origin marker",
      "execute if score @s sr_in_arena matches 1.. if score @s sr_arena_id matches 1.. run function sr_mc:arena/restart_existing",
      "execute if entity @s[tag=sr_restarted] run return run tag @s remove sr_restarted",
      "",
      ...startNewBody,
      "execute unless score #arena_built sr_step matches 1 run return run function sr_mc:arena/abort_start",
      ...commitNewBody,
    ]);
    addFn("arena/restart_existing", [
      "tag @s add sr_restarted",
      "scoreboard players set #arena_built sr_step 0",
      ...tagTargetOriginByCaller,
      `execute unless entity @e[type=${markerId},tag=sr_target_origin] run return run function sr_mc:arena/origin_missing`,
      `execute at ${nearest(`type=${markerId},tag=sr_target_origin`)} run function sr_mc:arena/check_loaded`,
      "execute unless score #arena_loaded sr_step matches 1 run return run function sr_mc:arena/restart_failed",
      "function sr_mc:arena/restore_and_clear_markers",
      `execute at ${nearest(`type=${markerId},tag=sr_target_origin`)} run function sr_mc:arena/build`,
      "execute unless score #arena_built sr_step matches 1 run return run function sr_mc:arena/restart_failed",
      "function sr_mc:arena/begin_player",
      `tag @e[type=${markerId},tag=sr_target_origin] remove sr_target_origin`,
    ]);
    addFn("arena/restart_failed", [
      `tag @e[type=${markerId},tag=sr_target_origin] remove sr_target_origin`,
      "function sr_mc:arena/build_failed",
    ]);
  } else {
    addFn("arena/start", [
      "# On replay inside caller's active arena, rebuild only their own origin marker",
      "tag @s remove sr_restarted",
      "execute if score @s sr_in_arena matches 1.. if score @s sr_arena_id matches 1.. run function sr_mc:arena/restart_existing",
      "execute if entity @s[tag=!sr_restarted] run function sr_mc:arena/start_new",
      "tag @s remove sr_restarted",
    ]);
    addFn("arena/start_new", [
      ...startNewBody,
      "execute if score #arena_built sr_step matches 1 run function sr_mc:arena/start_commit",
      "execute unless score #arena_built sr_step matches 1 run function sr_mc:arena/abort_start",
    ]);
    addFn("arena/start_commit", commitNewBody);
    addFn("arena/restart_existing", [
      "tag @s add sr_restarted",
      "scoreboard players set #arena_built sr_step 0",
      ...tagTargetOriginByCaller,
      "scoreboard players set #restart_has_origin sr_step 0",
      `execute if entity @e[type=${markerId},tag=sr_target_origin] run scoreboard players set #restart_has_origin sr_step 1`,
      "execute if score #restart_has_origin sr_step matches 0 run function sr_mc:arena/origin_missing",
      "execute if score #restart_has_origin sr_step matches 1 run function sr_mc:arena/restart_check_loaded",
    ]);
    addFn("arena/restart_check_loaded", [
      `execute at ${nearest(`type=${markerId},tag=sr_target_origin`)} run function sr_mc:arena/check_loaded`,
      "execute if score #arena_loaded sr_step matches 1 run function sr_mc:arena/restart_loaded",
      "execute unless score #arena_loaded sr_step matches 1 run function sr_mc:arena/restart_failed",
    ]);
    addFn("arena/restart_loaded", [
      "function sr_mc:arena/restore_and_clear_markers",
      `execute at ${nearest(`type=${markerId},tag=sr_target_origin`)} run function sr_mc:arena/build`,
      "execute if score #arena_built sr_step matches 1 run function sr_mc:arena/begin_player",
      "execute unless score #arena_built sr_step matches 1 run function sr_mc:arena/build_failed",
      `tag @e[type=${markerId},tag=sr_target_origin] remove sr_target_origin`,
    ]);
    addFn("arena/restart_failed", [
      `tag @e[type=${markerId},tag=sr_target_origin] remove sr_target_origin`,
      "function sr_mc:arena/build_failed",
    ]);
  }

  addFn("arena/begin_player", [
    "scoreboard players set @s sr_in_arena 1",
    "scoreboard players set @s sr_reactions 0",
    "scoreboard players set @s sr_kills 0",
    "scoreboard players set @s sr_wave 1",
    "scoreboard players set @s sr_victory_cd 0",
    "scoreboard players set @s sr_blessing 0",
    "scoreboard players set @s sr_pick 0",
    "scoreboard players set @s sr_pick_ready 0",
    "scoreboard players enable @s sr_pick",
    "scoreboard players operation #spawn_arena_id sr_step = @s sr_arena_id",
    "data merge storage sr_mc:state {active_arena:1b}",
    "function sr_mc:kit/give_all",
    "effect give @s minecraft:instant_health 1 2 true",
    "effect give @s minecraft:saturation 1 5 true",
    `execute at ${nearest(`type=${markerId},tag=sr_target_origin`)} run tp @s ~-7 ~1 ~ -90 0`,
    "playsound minecraft:entity.enderman.teleport player @s ~ ~ ~ 0.9 1.0",
    `execute at ${nearest(`type=${markerId},tag=sr_target_origin`)} run function sr_mc:arena/wave1`,
  ]);

  const arenaBuildCommands = buildArenaCommands(palette);
  const arenaBuildBody = [
    ...arenaBuildCommands,
    "",
    `# Verify player landing pad (~-7 ~ ~ is ${palette.mossBlockId} in west meadow) and headroom before teleporting`,
    `execute if block ~-7 ~ ~ ${palette.mossBlockId} if block ~-7 ~1 ~ #sr_mc:clear_air run scoreboard players set #arena_built sr_step 1`,
  ];
  if (useReturn && band.hasIfLoaded) {
    addFn("arena/build", [
      "# Refuse modifying any block unless all 8 bounding corners are loaded",
      "scoreboard players set #arena_built sr_step 0",
      ...ARENA_CORNERS.map(
        ([x, y, z]) => `execute unless loaded ${rel(x)} ${rel(y)} ${rel(z)} run return 0`,
      ),
      "",
      ...arenaBuildBody,
    ]);
  } else {
    addFn("arena/build", [
      "# Refuse modifying any block unless all 8 bounding corners are loaded",
      "scoreboard players set #arena_built sr_step 0",
      "function sr_mc:arena/check_loaded",
      "execute if score #arena_loaded sr_step matches 1 run function sr_mc:arena/build_do",
    ]);
    addFn("arena/build_do", arenaBuildBody);
  }

  const tagWavePlayers = [
    "tag @a[tag=sr_wave_player] remove sr_wave_player",
    "execute as @a[scores={sr_in_arena=1..}] if score @s sr_arena_id = #spawn_arena_id sr_step run tag @s add sr_wave_player",
  ];
  const finalizeWaveSpawn = (mobCount) => [
    "execute as @e[tag=sr_wave_new] run scoreboard players operation @s sr_arena_id = #spawn_arena_id sr_step",
    "tag @e[tag=sr_wave_new] remove sr_wave_new",
    `execute as @e[type=${markerId},tag=sr_arena_origin] if score @s sr_arena_id = #spawn_arena_id sr_step run scoreboard players set @s sr_prev_mobs ${mobCount}`,
    "tag @a[tag=sr_wave_player] remove sr_wave_player",
  ];

  addFn("arena/wave1", [
    "# Wave 1: Meadow Husks (instant wildfire satisfaction)",
    ...tagWavePlayers,
    "execute as @a[tag=sr_wave_player] run scoreboard players set @s sr_wave 1",
    titleCmd(
      "@a[tag=sr_wave_player]",
      "title",
      { text: "霜焰斷橋 · 第 1 波", color: "gold", bold: true },
      band,
    ),
    titleCmd(
      "@a[tag=sr_wave_player]",
      "subtitle",
      { text: "試試烈焰點燃草叢，或荊棘＋烈焰引爆", color: "gray" },
      band,
    ),
    "playsound minecraft:block.note_block.pling player @a[tag=sr_wave_player] ~ ~ ~ 0.9 1.0",
    summonMobCmd(
      "minecraft:husk",
      "~4 ~1 ~-3",
      {
        customName: { text: "草野劫掠者", color: "yellow" },
        tags: ["sr_arena_mob", "sr_wave1", "sr_wave_new"],
        persistenceRequired: true,
      },
      band,
    ),
    summonMobCmd(
      "minecraft:husk",
      "~4 ~1 ~3",
      {
        customName: { text: "草野劫掠者", color: "yellow" },
        tags: ["sr_arena_mob", "sr_wave1", "sr_wave_new"],
        persistenceRequired: true,
      },
      band,
    ),
    summonMobCmd(
      "minecraft:husk",
      "~3 ~1 ~0",
      {
        customName: { text: "橋頭前鋒", color: "gold" },
        tags: ["sr_arena_mob", "sr_wave1", "sr_wave_new"],
        persistenceRequired: true,
      },
      band,
    ),
    summonMobCmd(
      "minecraft:husk",
      "~5 ~1 ~2",
      {
        customName: { text: "草野劫掠者", color: "yellow" },
        tags: ["sr_arena_mob", "sr_wave1", "sr_wave_new"],
        persistenceRequired: true,
      },
      band,
    ),
    ...finalizeWaveSpawn(4),
  ]);

  addFn("arena/wave2", [
    "# Wave 2: Elevated Skeleton Archers + River Husks",
    ...tagWavePlayers,
    "execute as @a[tag=sr_wave_player] run scoreboard players set @s sr_wave 2",
    "execute as @a[tag=sr_wave_player] run scoreboard players set @s sr_pick_ready 1",
    "execute as @a[tag=sr_wave_player] run scoreboard players enable @s sr_pick",
    ...blessingOfferMessages("@a[tag=sr_wave_player]", band),
    titleCmd(
      "@a[tag=sr_wave_player]",
      "title",
      { text: "第 2 波 · 高地齊射", color: "aqua", bold: true },
      band,
    ),
    titleCmd(
      "@a[tag=sr_wave_player]",
      "subtitle",
      { text: "築牆擋箭，或以寒霜冰封河道突擊高台", color: "gray" },
      band,
    ),
    "playsound minecraft:block.note_block.pling player @a[tag=sr_wave_player] ~ ~ ~ 0.9 1.25",
    summonMobCmd(
      "minecraft:skeleton",
      "~8 ~3 ~-4",
      {
        customName: { text: "高台射手", color: "aqua" },
        tags: ["sr_arena_mob", "sr_wave2", "sr_wave_new"],
        persistenceRequired: true,
        equipment: { mainhand: "minecraft:bow", head: "minecraft:iron_helmet" },
      },
      band,
    ),
    summonMobCmd(
      "minecraft:skeleton",
      "~8 ~3 ~4",
      {
        customName: { text: "高台射手", color: "aqua" },
        tags: ["sr_arena_mob", "sr_wave2", "sr_wave_new"],
        persistenceRequired: true,
        equipment: { mainhand: "minecraft:bow", head: "minecraft:iron_helmet" },
      },
      band,
    ),
    summonMobCmd(
      "minecraft:husk",
      "~3 ~1 ~-5",
      {
        customName: { text: "渡河先鋒", color: "gold" },
        tags: ["sr_arena_mob", "sr_wave2", "sr_wave_new"],
        persistenceRequired: true,
      },
      band,
    ),
    summonMobCmd(
      "minecraft:husk",
      "~3 ~1 ~5",
      {
        customName: { text: "渡河先鋒", color: "gold" },
        tags: ["sr_arena_mob", "sr_wave2", "sr_wave_new"],
        persistenceRequired: true,
      },
      band,
    ),
    summonMobCmd(
      "minecraft:husk",
      "~4 ~1 ~0",
      {
        customName: { text: "碎橋重卒", color: "gold" },
        tags: ["sr_arena_mob", "sr_wave2", "sr_wave_new"],
        persistenceRequired: true,
      },
      band,
    ),
    ...finalizeWaveSpawn(5),
  ]);

  addFn("arena/wave3", [
    "# Wave 3: Elite Shadow Stalker + Flame/Frost Vanguard",
    ...tagWavePlayers,
    "execute as @a[tag=sr_wave_player] run scoreboard players set @s sr_wave 3",
    "execute as @a[tag=sr_wave_player] run scoreboard players set @s sr_pick_ready 1",
    "execute as @a[tag=sr_wave_player] run scoreboard players enable @s sr_pick",
    ...blessingOfferMessages("@a[tag=sr_wave_player]", band),
    titleCmd(
      "@a[tag=sr_wave_player]",
      "title",
      { text: "第 3 波 · 暗影追獵者", color: "light_purple", bold: true },
      band,
    ),
    titleCmd(
      "@a[tag=sr_wave_player]",
      "subtitle",
      { text: "活用元素反應擊破精英與護衛", color: "gray" },
      band,
    ),
    "playsound minecraft:entity.wither.spawn hostile @a[tag=sr_wave_player] ~ ~ ~ 0.65 1.15",
    summonMobCmd(
      "minecraft:wither_skeleton",
      "~8 ~3 ~0",
      {
        customName: { text: "暗影追獵者", color: "light_purple", bold: true },
        tags: ["sr_arena_mob", "sr_wave3", "sr_boss", "sr_wave_new"],
        persistenceRequired: true,
        glowing: true,
        equipment: {
          mainhand: "minecraft:iron_sword",
          head: "minecraft:golden_helmet",
          chest: "minecraft:chainmail_chestplate",
        },
      },
      band,
    ),
    "execute as @e[tag=sr_boss,tag=sr_wave_new] run effect give @s minecraft:resistance 120 0 true",
    summonMobCmd(
      "minecraft:stray",
      "~7 ~3 ~-4",
      {
        customName: { text: "霜衛", color: "aqua" },
        tags: ["sr_arena_mob", "sr_wave3", "sr_wave_new"],
        persistenceRequired: true,
        equipment: { mainhand: "minecraft:bow", head: "minecraft:iron_helmet" },
      },
      band,
    ),
    summonMobCmd(
      "minecraft:stray",
      "~7 ~3 ~4",
      {
        customName: { text: "霜衛", color: "aqua" },
        tags: ["sr_arena_mob", "sr_wave3", "sr_wave_new"],
        persistenceRequired: true,
        equipment: { mainhand: "minecraft:bow", head: "minecraft:iron_helmet" },
      },
      band,
    ),
    summonMobCmd(
      "minecraft:husk",
      "~4 ~1 ~0",
      {
        customName: { text: "焰衛", color: "red" },
        tags: ["sr_arena_mob", "sr_wave3", "sr_wave_new"],
        persistenceRequired: true,
        equipment: { mainhand: "minecraft:stone_sword" },
      },
      band,
    ),
    ...finalizeWaveSpawn(4),
  ]);

  addFn("arena/tick", [
    `execute as @e[type=${markerId},tag=sr_arena_origin] at @s run function sr_mc:arena/tick_one`,
  ]);

  addFn("arena/tick_one", [
    "scoreboard players operation #tick_arena_id sr_step = @s sr_arena_id",
    `tag @e[type=${markerId},tag=sr_tick_origin] remove sr_tick_origin`,
    "tag @s add sr_tick_origin",
    "tag @a[tag=sr_tick_player] remove sr_tick_player",
    "execute as @a[scores={sr_in_arena=1..}] if score @s sr_arena_id = #tick_arena_id sr_step run tag @s add sr_tick_player",
    "tag @e[tag=sr_tick_mob] remove sr_tick_mob",
    "execute as @e[tag=sr_arena_mob] if score @s sr_arena_id = #tick_arena_id sr_step run tag @s add sr_tick_mob",
    "execute store result score #curr_mobs sr_step if entity @e[tag=sr_tick_mob]",
    "execute if score #curr_mobs sr_step < @s sr_prev_mobs run function sr_mc:arena/on_mob_defeated",
    "execute if score #curr_mobs sr_step matches 0 if entity @a[tag=sr_tick_player] run function sr_mc:arena/wave_clear",
    "scoreboard players remove @a[tag=sr_tick_player,scores={sr_wave=4,sr_victory_cd=1..}] sr_victory_cd 1",
    "execute as @a[tag=sr_tick_player,scores={sr_wave=4,sr_victory_cd=0}] run function sr_mc:arena/finish_return",
    "tag @e[tag=sr_tick_mob] remove sr_tick_mob",
    "tag @a[tag=sr_tick_player] remove sr_tick_player",
    `tag @e[type=${markerId},tag=sr_tick_origin] remove sr_tick_origin`,
  ]);

  addFn("arena/on_mob_defeated", [
    "scoreboard players operation #delta sr_step = @s sr_prev_mobs",
    "scoreboard players operation #delta sr_step -= #curr_mobs sr_step",
    "execute as @a[tag=sr_tick_player] run scoreboard players operation @s sr_kills += #delta sr_step",
    "scoreboard players operation @s sr_prev_mobs = #curr_mobs sr_step",
  ]);

  if (useReturn) {
    addFn("arena/wave_clear", [
      "scoreboard players operation #spawn_arena_id sr_step = #tick_arena_id sr_step",
      `execute if entity @a[tag=sr_tick_player,scores={sr_wave=1}] at ${nearest(`type=${markerId},tag=sr_tick_origin`)} run return run function sr_mc:arena/wave2`,
      `execute if entity @a[tag=sr_tick_player,scores={sr_wave=2}] at ${nearest(`type=${markerId},tag=sr_tick_origin`)} run return run function sr_mc:arena/wave3`,
      "execute if entity @a[tag=sr_tick_player,scores={sr_wave=3}] run return run function sr_mc:arena/victory",
    ]);
  } else {
    addFn("arena/wave_clear", [
      "scoreboard players operation #spawn_arena_id sr_step = #tick_arena_id sr_step",
      "scoreboard players set #wave_adv sr_step 0",
      `execute if entity @a[tag=sr_tick_player,scores={sr_wave=1}] at ${nearest(`type=${markerId},tag=sr_tick_origin`)} run function sr_mc:arena/wave_advance_2`,
      `execute if score #wave_adv sr_step matches 0 if entity @a[tag=sr_tick_player,scores={sr_wave=2}] at ${nearest(`type=${markerId},tag=sr_tick_origin`)} run function sr_mc:arena/wave_advance_3`,
      "execute if score #wave_adv sr_step matches 0 if entity @a[tag=sr_tick_player,scores={sr_wave=3}] run function sr_mc:arena/wave_advance_victory",
    ]);
    addFn("arena/wave_advance_2", [
      "scoreboard players set #wave_adv sr_step 1",
      "function sr_mc:arena/wave2",
    ]);
    addFn("arena/wave_advance_3", [
      "scoreboard players set #wave_adv sr_step 1",
      "function sr_mc:arena/wave3",
    ]);
    addFn("arena/wave_advance_victory", [
      "scoreboard players set #wave_adv sr_step 1",
      "function sr_mc:arena/victory",
    ]);
  }

  const victoryBody = [
    "execute as @a[tag=sr_tick_player] run scoreboard players set @s sr_wave 4",
    "execute as @a[tag=sr_tick_player] run scoreboard players set @s sr_victory_cd 100",
    "playsound minecraft:ui.toast.challenge_complete player @a[tag=sr_tick_player] ~ ~ ~ 1.0 1.0",
    "playsound minecraft:entity.player.levelup player @a[tag=sr_tick_player] ~ ~ ~ 0.9 1.1",
    titleCmd(
      "@a[tag=sr_tick_player]",
      "title",
      { text: "★ 制霸浮島戰場！", color: "gold", bold: true },
      band,
    ),
    titleCmd(
      "@a[tag=sr_tick_player]",
      "subtitle",
      { text: "5 秒後自動清除戰場並返回原位", color: "green" },
      band,
    ),
    ...victoryMessages("@a[tag=sr_tick_player]", band),
  ];
  if (useReturn) {
    addFn("arena/victory", [
      "execute unless entity @a[tag=sr_tick_player,scores={sr_wave=3}] run return 0",
      ...victoryBody,
    ]);
  } else {
    addFn("arena/victory", [
      "execute if entity @a[tag=sr_tick_player,scores={sr_wave=3}] run function sr_mc:arena/victory_do",
    ]);
    addFn("arena/victory_do", victoryBody);
  }

  addFn("arena/finish_return", [
    "# Set sentinel -1 before calling leave to prevent tick spam if sr_return_pos/origin is missing or unloaded",
    "scoreboard players set @s sr_victory_cd -1",
    "function sr_mc:arena/leave",
  ]);

  addFn("arena/restore_and_clear_markers", [
    "# Restore owner-scoped temporary blocks BEFORE deleting markers (active overlays first, then native melts)",
    `tag @e[type=${markerId},tag=sr_target_marker] remove sr_target_marker`,
    `execute as @e[type=${markerId},tag=sr_arena_marker] if score @s sr_arena_id = #target_arena_id sr_step run tag @s add sr_target_marker`,
    `execute as @e[type=${markerId},tag=sr_target_marker,tag=sr_wall_block] at @s run function sr_mc:world/expire_wall`,
    `execute as @e[type=${markerId},tag=sr_target_marker,tag=sr_ice_tile] at @s run function sr_mc:world/expire_ice`,
    `execute as @e[type=${markerId},tag=sr_target_marker,tag=sr_steam_tile] at @s run function sr_mc:world/expire_steam`,
    `execute as @e[type=${markerId},tag=sr_target_marker,tag=sr_vine_tile] at @s run function sr_mc:world/expire_vine`,
    `execute as @e[type=${markerId},tag=sr_target_marker,tag=sr_fire_tile] at @s run function sr_mc:world/expire_fire`,
    `execute as @e[type=${markerId},tag=sr_target_marker,tag=sr_melt_tile] at @s run function sr_mc:world/expire_melt`,
    `kill @e[type=${markerId},tag=sr_target_marker]`,
    "tag @e[tag=sr_target_mob] remove sr_target_mob",
    "execute as @e[tag=sr_arena_mob] if score @s sr_arena_id = #target_arena_id sr_step run tag @s add sr_target_mob",
    "kill @e[tag=sr_target_mob]",
  ]);

  addFn("arena/cleanup_blocks", [
    "# Owner-scoped restoration runs BEFORE clearing the verified arena box or deleting the origin marker",
    "function sr_mc:arena/restore_and_clear_markers",
    `tag @e[type=${markerId},tag=sr_target_origin] remove sr_target_origin`,
    `execute as @e[type=${markerId},tag=sr_arena_origin] if score @s sr_arena_id = #target_arena_id sr_step run tag @s add sr_target_origin`,
    `execute at @e[type=${markerId},tag=sr_target_origin] run fill ~-11 ~-4 ~-11 ~11 ~9 ~11 minecraft:air`,
    `kill @e[type=${markerId},tag=sr_target_origin]`,
  ]);

  const tagLeaveTargets = [
    ...tagTargetOriginByCaller,
    `tag @e[type=${markerId},tag=sr_target_return] remove sr_target_return`,
    `execute as @e[type=${markerId},tag=sr_return_pos] if score @s sr_arena_id = #target_arena_id sr_step run tag @s add sr_target_return`,
  ];

  const clearLeaveTempTags = [
    `tag @e[type=${markerId},tag=sr_target_origin] remove sr_target_origin`,
    `tag @e[type=${markerId},tag=sr_target_return] remove sr_target_return`,
  ];

  const leaveBody = [
    "function sr_mc:arena/cleanup_blocks",
    `execute at ${nearest(`type=${markerId},tag=sr_target_return`)} run tp @s ~ ~ ~`,
    `kill @e[type=${markerId},tag=sr_target_return]`,
    ...clearLeaveTempTags,
    "execute if score @s sr_blessing matches 3 run effect clear @s minecraft:speed",
    "scoreboard players set @s sr_blessing 0",
    "scoreboard players set @s sr_pick 0",
    "scoreboard players set @s sr_pick_ready 0",
    "scoreboard players set @s sr_in_arena 0",
    "scoreboard players set @s sr_arena_id 0",
    "scoreboard players set @s sr_wave 0",
    "scoreboard players set @s sr_victory_cd 0",
    `execute unless entity @e[type=${markerId},tag=sr_arena_origin] run data merge storage sr_mc:state {active_arena:0b}`,
    "playsound minecraft:entity.enderman.teleport player @s ~ ~ ~ 0.8 1.2",
    tellraw(
      "@s",
      {
        text: "已清除浮島戰場並返回原位置。隨時輸入 /trigger sr_play 可再次開戰！",
        color: "gray",
      },
      band,
    ),
  ];
  if (useReturn) {
    addFn("arena/leave", [
      "# Refuse tearing down the arena if owner's return anchor or arena origin is unloaded/missing",
      ...tagLeaveTargets,
      `execute unless entity @e[type=${markerId},tag=sr_target_return] run return run function sr_mc:arena/leave_return_missing`,
      `execute unless entity @e[type=${markerId},tag=sr_target_origin] run return run function sr_mc:arena/leave_origin_missing`,
      ...leaveBody,
    ]);
    addFn("arena/leave_return_missing", [
      ...clearLeaveTempTags,
      "function sr_mc:arena/return_missing",
    ]);
    addFn("arena/leave_origin_missing", [
      ...clearLeaveTempTags,
      "function sr_mc:arena/origin_missing",
    ]);
  } else {
    addFn("arena/leave", [
      "# Refuse tearing down the arena if owner's return anchor or arena origin is unloaded/missing",
      ...tagLeaveTargets,
      "scoreboard players set #leave_ok sr_step 0",
      `execute if entity @e[type=${markerId},tag=sr_target_return] if entity @e[type=${markerId},tag=sr_target_origin] run function sr_mc:arena/leave_do`,
      "execute if score #leave_ok sr_step matches 0 run function sr_mc:arena/leave_missing",
    ]);
    addFn("arena/leave_do", [
      "scoreboard players set #leave_ok sr_step 1",
      ...leaveBody,
    ]);
    addFn("arena/leave_missing", [
      "scoreboard players set #leave_has_ret sr_step 0",
      `execute if entity @e[type=${markerId},tag=sr_target_return] run scoreboard players set #leave_has_ret sr_step 1`,
      ...clearLeaveTempTags,
      "execute if score #leave_has_ret sr_step matches 0 run function sr_mc:arena/return_missing",
      "execute if score #leave_has_ret sr_step matches 1 run function sr_mc:arena/origin_missing",
    ]);
  }

  addFn("arena/return_missing", [
    tellraw(
      "@s",
      {
        text: "⚠ 找不到你的返回錨點（可能尚未載入或已被移除），已保留浮島以免跌落。請確認區塊已載入後再試。",
        color: "yellow",
      },
      band,
    ),
  ]);

  addFn("arena/origin_missing", [
    tellraw(
      "@s",
      {
        text: "⚠ 找不到你的浮島戰場原點（區塊可能尚未載入），已保留你的返回錨點與狀態。請確認區塊已載入後再試。",
        color: "yellow",
      },
      band,
    ),
  ]);

  return files;
}
