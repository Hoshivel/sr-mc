import { DEMO_URL, HOMEPAGE_URL } from "./editions.mjs";
import { giveRuneCmd, summonMobCmd, tellraw, titleCmd } from "./text.mjs";

export const SCOREBOARDS = [
  { name: "sr_click", criteria: "minecraft.used:minecraft.carrot_on_a_stick" },
  { name: "sr_play", criteria: "trigger" },
  { name: "sr_kit", criteria: "trigger" },
  { name: "sr_leave", criteria: "trigger" },
  { name: "sr_safe", criteria: "trigger" },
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
];

export const RUNES = [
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
    itemModel: "minecraft:moss_carpet",
  },
];

// Single source of truth shared by flammable_terrain.json, fire tile tagging, and block restoration.
export const FLAMMABLE_BLOCKS = [
  { id: "minecraft:short_grass", tag: "sr_was_short_grass", restore: "minecraft:short_grass" },
  { id: "minecraft:tall_grass", tag: "sr_was_tall_grass", restore: "minecraft:tall_grass" },
  { id: "minecraft:fern", tag: "sr_was_fern", restore: "minecraft:fern" },
  { id: "minecraft:large_fern", tag: "sr_was_large_fern", restore: "minecraft:large_fern" },
  { id: "minecraft:oak_leaves", tag: "sr_was_oak_leaves", restore: "minecraft:oak_leaves[persistent=true]" },
  { id: "minecraft:spruce_leaves", tag: "sr_was_spruce_leaves", restore: "minecraft:spruce_leaves[persistent=true]" },
  { id: "minecraft:birch_leaves", tag: "sr_was_birch_leaves", restore: "minecraft:birch_leaves[persistent=true]" },
  { id: "minecraft:jungle_leaves", tag: "sr_was_jungle_leaves", restore: "minecraft:jungle_leaves[persistent=true]" },
  { id: "minecraft:acacia_leaves", tag: "sr_was_acacia_leaves", restore: "minecraft:acacia_leaves[persistent=true]" },
  { id: "minecraft:dark_oak_leaves", tag: "sr_was_dark_oak_leaves", restore: "minecraft:dark_oak_leaves[persistent=true]" },
  { id: "minecraft:moss_block", tag: "sr_was_moss_block", restore: "minecraft:moss_block" },
  { id: "minecraft:moss_carpet", tag: "sr_was_moss_carpet", restore: "minecraft:moss_carpet" },
  { id: "minecraft:vine", tag: "sr_was_vine", restore: "minecraft:vine" },
  { id: "minecraft:poppy", tag: "sr_was_poppy", restore: "minecraft:poppy" },
  { id: "minecraft:dandelion", tag: "sr_was_dandelion", restore: "minecraft:dandelion" },
];

// Single source of truth shared by ice_blocks.json, melt tile tagging, and native restoration.
export const MELTABLE_BLOCKS = [
  { id: "minecraft:ice", tag: "sr_was_ice", restore: "minecraft:ice" },
  { id: "minecraft:packed_ice", tag: "sr_was_packed_ice", restore: "minecraft:packed_ice" },
  { id: "minecraft:blue_ice", tag: "sr_was_blue_ice", restore: "minecraft:blue_ice" },
  { id: "minecraft:frosted_ice", tag: "sr_was_frosted_ice", restore: "minecraft:frosted_ice" },
  { id: "minecraft:snow", tag: "sr_was_snow", restore: "minecraft:snow" },
  { id: "minecraft:snow_block", tag: "sr_was_snow_block", restore: "minecraft:snow_block" },
];

// Exclude players, markers, dropped items, XP orbs, and projectiles from combat/status selectors.
const MOB_EXCLUSIONS =
  "type=!minecraft:player,type=!minecraft:marker,type=!minecraft:item,type=!minecraft:experience_orb,type=!minecraft:arrow,type=!minecraft:spectral_arrow";

function fn(lines) {
  return lines.join("\n") + "\n";
}

function jsonFile(obj) {
  return JSON.stringify(obj, null, 2) + "\n";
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
            text: "[⚔ 領取4元素符印]",
            color: "aqua",
            bold: true,
            click: { action: "run_command", command: "/trigger sr_kit" },
            hover: "在當前位置領取烈焰、寒霜、築牆、荊棘符印",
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
            click: { action: "open_url", url: DEMO_URL },
            hover: "開啟瀏覽器離線戰術 Demo",
          },
          { text: "  ", color: "white", bold: false, underlined: false },
          {
            text: "[碎界官網 ↗]",
            color: "gold",
            bold: true,
            underlined: true,
            click: { action: "open_url", url: HOMEPAGE_URL },
            hover: "前往 Shattered Realms 官方網站",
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

function build3x3Offsets() {
  const coords = [];
  for (let dx = -1; dx <= 1; dx++) {
    for (let dz = -1; dz <= 1; dz++) {
      coords.push([dx, dz]);
    }
  }
  return coords;
}

function buildFireTagLines(markerTag) {
  return FLAMMABLE_BLOCKS.map(
    (b) =>
      `execute if block ~ ~ ~ ${b.id} run tag @n[type=minecraft:marker,tag=${markerTag},distance=..0.5] add ${b.tag}`,
  );
}

function buildFireRestoreLines() {
  return FLAMMABLE_BLOCKS.map(
    (b) => `execute if entity @s[tag=${b.tag}] run setblock ~ ~ ~ ${b.restore}`,
  );
}

function buildMeltTagLines(markerTag) {
  return MELTABLE_BLOCKS.map(
    (b) =>
      `execute if block ~ ~ ~ ${b.id} run tag @n[type=minecraft:marker,tag=${markerTag},distance=..0.5] add ${b.tag}`,
  );
}

function buildMeltRestoreLines() {
  return MELTABLE_BLOCKS.flatMap((b) => [
    `execute if entity @s[tag=${b.tag}] if block ~ ~ ~ minecraft:water run setblock ~ ~ ~ ${b.restore}`,
    `execute if entity @s[tag=${b.tag}] if block ~ ~ ~ minecraft:air run setblock ~ ~ ~ ${b.restore}`,
  ]);
}

function rel(n) {
  return n === 0 ? "~" : `~${n}`;
}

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

const ARENA_BUILD_COMMANDS = [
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
  "fill ~-8 ~ ~-4 ~-4 ~ ~4 minecraft:moss_block",
  "fill ~-9 ~1 ~-3 ~-5 ~1 ~-1 minecraft:short_grass",
  "fill ~-9 ~1 ~2 ~-5 ~1 ~4 minecraft:short_grass",
  "setblock ~-6 ~1 ~-2 minecraft:poppy",
  "setblock ~-5 ~1 ~3 minecraft:dandelion",
  "",
  "# Central frostfire river channel",
  "fill ~-2 ~-1 ~-10 ~2 ~-1 ~10 minecraft:coarse_dirt",
  "fill ~-2 ~ ~-10 ~2 ~ ~10 minecraft:water",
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
  "fill ~3 ~ ~-5 ~6 ~ ~5 minecraft:moss_block",
  "fill ~3 ~1 ~-4 ~5 ~1 ~-2 minecraft:short_grass",
  "fill ~3 ~1 ~2 ~5 ~1 ~4 minecraft:short_grass",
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

/**
 * Helper condition prefix: run only when caster should auto-restore terrain
 * (inside arena OR sr_safe_mode enabled).
 */
const IF_SAFE_TARGET =
  "execute if entity @n[type=minecraft:player,tag=sr_caster,scores={sr_in_arena=1..}] run";
const IF_SAFE_OPEN_TARGET =
  "execute unless entity @n[type=minecraft:player,tag=sr_caster,scores={sr_in_arena=1..}] if entity @n[type=minecraft:player,tag=sr_caster,tag=sr_safe_mode] run";
const IF_PERSIST_OPEN_TARGET =
  "execute unless entity @n[type=minecraft:player,tag=sr_caster,scores={sr_in_arena=1..}] if entity @n[type=minecraft:player,tag=sr_caster,tag=!sr_safe_mode] run";

/**
 * Generate all data-pack files (tags + functions) for a specific MC version band.
 */
export function buildDataPackFiles(band) {
  const files = [];
  const add = (path, data) => files.push({ path, data });

  // Minecraft lifecycle tags (singular folder name for 1.21+).
  add("data/minecraft/tags/function/load.json", jsonFile({ values: ["sr_mc:load"] }));
  add("data/minecraft/tags/function/tick.json", jsonFile({ values: ["sr_mc:tick"] }));

  // Block tags (singular folder name for 1.21+).
  add(
    "data/sr_mc/tags/block/passable.json",
    jsonFile({
      values: [
        "minecraft:air",
        "minecraft:cave_air",
        "minecraft:void_air",
        "minecraft:short_grass",
        "minecraft:tall_grass",
        "minecraft:fern",
        "minecraft:large_fern",
        "minecraft:poppy",
        "minecraft:dandelion",
        "minecraft:snow",
        "minecraft:moss_carpet",
        "minecraft:vine",
      ],
    }),
  );

  add(
    "data/sr_mc/tags/block/flammable_terrain.json",
    jsonFile({
      values: FLAMMABLE_BLOCKS.map((b) => b.id),
    }),
  );

  add(
    "data/sr_mc/tags/block/clear_air.json",
    jsonFile({
      values: ["minecraft:air", "minecraft:cave_air"],
    }),
  );

  add(
    "data/sr_mc/tags/block/ice_blocks.json",
    jsonFile({
      values: MELTABLE_BLOCKS.map((b) => b.id),
    }),
  );

  // load.mcfunction — idempotent setup without /gamerule; avoid spamming banner on /reload.
  add(
    "data/sr_mc/function/load.mcfunction",
    fn([
      "# Shattered Realms (sr_mc) idempotent initialization",
      ...SCOREBOARDS.map(
        (sb) => `scoreboard objectives add ${sb.name} ${sb.criteria}`,
      ),
      "execute unless data storage sr_mc:state initialized run data merge storage sr_mc:state {initialized:1b,active_arena:0b,return_pos:[0.0d,64.0d,0.0d],return_rot:[0.0f,0.0f]}",
      "scoreboard players enable @a sr_play",
      "scoreboard players enable @a sr_kit",
      "scoreboard players enable @a sr_leave",
      "scoreboard players enable @a sr_safe",
      "execute if entity @a[tag=sr_welcomed] run " +
        tellraw(
          "@a[tag=sr_welcomed]",
          { text: "✦ Shattered Realms (碎界) 已重新載入", color: "gray" },
          band,
        ),
      "execute as @a[tag=!sr_welcomed] run function sr_mc:player/welcome",
    ]),
  );

  // tick.mcfunction — main game loop.
  add(
    "data/sr_mc/function/tick.mcfunction",
    fn([
      "# Initialize newly joined players with terrain-safe mode enabled by default",
      "execute as @a[tag=!sr_initialized] at @s run function sr_mc:player/init",
      "",
      "# Keep zero-OP triggers enabled for all players",
      "scoreboard players enable @a sr_play",
      "scoreboard players enable @a sr_kit",
      "scoreboard players enable @a sr_leave",
      "scoreboard players enable @a sr_safe",
      "",
      "# Handle player triggers",
      "execute as @a[scores={sr_play=1..}] at @s run function sr_mc:trigger/play",
      "execute as @a[scores={sr_kit=1..}] at @s run function sr_mc:trigger/kit",
      "execute as @a[scores={sr_leave=1..}] at @s run function sr_mc:trigger/leave",
      "execute as @a[scores={sr_safe=1..}] at @s run function sr_mc:trigger/safe",
      "",
      "# Decrement rune cooldowns",
      "scoreboard players remove @a[scores={sr_cd=1..}] sr_cd 1",
      "",
      "# Detect right-click rune casts (mainhand and offhand fallback)",
      "execute as @a[scores={sr_click=1..}] at @s run function sr_mc:runes/detect",
      "scoreboard players set @a[scores={sr_click=1..}] sr_click 0",
      "",
      "# Tick temporary elemental markers and living mobs only",
      "execute as @e[type=minecraft:marker,tag=sr_marker] at @s run function sr_mc:world/tick_marker",
      `execute as @e[${MOB_EXCLUSIONS},scores={sr_burn=1..}] at @s run function sr_mc:status/tick_burn`,
      `execute as @e[${MOB_EXCLUSIONS},scores={sr_frost=1..}] at @s run function sr_mc:status/tick_frost`,
      `execute as @e[${MOB_EXCLUSIONS},scores={sr_vine=1..}] at @s run function sr_mc:status/tick_vine`,
      "",
      "# Arena progression and crisp actionbar HUD",
      "execute if entity @e[type=minecraft:marker,tag=sr_arena_origin] run function sr_mc:arena/tick",
      "execute as @a[scores={sr_in_arena=1..}] run function sr_mc:player/hud",
    ]),
  );

  // player/welcome.mcfunction — sends full banner once per player.
  add(
    "data/sr_mc/function/player/welcome.mcfunction",
    fn([
      "tag @s add sr_welcomed",
      ...welcomeMessages("@s", band),
    ]),
  );

  // player/init.mcfunction
  add(
    "data/sr_mc/function/player/init.mcfunction",
    fn([
      "tag @s add sr_initialized",
      "tag @s add sr_safe_mode",
      "scoreboard players set @s sr_cd 0",
      "scoreboard players set @s sr_reactions 0",
      "scoreboard players set @s sr_kills 0",
      "scoreboard players set @s sr_in_arena 0",
      "scoreboard players set @s sr_wave 0",
      "scoreboard players set @s sr_victory_cd 0",
      "scoreboard players enable @s sr_play",
      "scoreboard players enable @s sr_kit",
      "scoreboard players enable @s sr_leave",
      "scoreboard players enable @s sr_safe",
      "execute if entity @s[tag=!sr_welcomed] run function sr_mc:player/welcome",
    ]),
  );

  // player/hud.mcfunction
  add(
    "data/sr_mc/function/player/hud.mcfunction",
    fn([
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
    ]),
  );

  // trigger handlers
  add(
    "data/sr_mc/function/trigger/play.mcfunction",
    fn([
      "scoreboard players set @s sr_play 0",
      "function sr_mc:arena/try_start",
    ]),
  );

  add(
    "data/sr_mc/function/trigger/kit.mcfunction",
    fn([
      "scoreboard players set @s sr_kit 0",
      "function sr_mc:kit/give_all",
      "playsound minecraft:item.armor.equip_generic player @s ~ ~ ~ 0.9 1.1",
      tellraw(
        "@s",
        {
          text: "⚔ 已發放 4 枚元素符印！手持右鍵即可施放（預設開啟地形自動復原）。",
          color: "aqua",
        },
        band,
      ),
    ]),
  );

  add(
    "data/sr_mc/function/trigger/leave.mcfunction",
    fn([
      "scoreboard players set @s sr_leave 0",
      "execute if score @s sr_in_arena matches 1.. run return run function sr_mc:arena/leave",
      "function sr_mc:trigger/leave_idle",
    ]),
  );

  add(
    "data/sr_mc/function/trigger/leave_idle.mcfunction",
    fn([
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
    ]),
  );

  add(
    "data/sr_mc/function/trigger/safe.mcfunction",
    fn([
      "scoreboard players set @s sr_safe 0",
      "execute if entity @s[tag=sr_safe_mode] run function sr_mc:trigger/safe_off",
      "execute unless entity @s[tag=sr_safe_mode] if entity @s[tag=!sr_safe_toggled] run function sr_mc:trigger/safe_on",
      "tag @s remove sr_safe_toggled",
    ]),
  );

  add(
    "data/sr_mc/function/trigger/safe_off.mcfunction",
    fn([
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
    ]),
  );

  add(
    "data/sr_mc/function/trigger/safe_on.mcfunction",
    fn([
      "tag @s add sr_safe_mode",
      tellraw(
        "@s",
        {
          text: "✔ 開放世界地形保護已開啟：所有臨時地形會在數秒後自動復原。",
          color: "green",
        },
        band,
      ),
    ]),
  );

  // kit/give_all.mcfunction — clear stale runes first to avoid clutter.
  add(
    "data/sr_mc/function/kit/give_all.mcfunction",
    fn([
      'clear @s minecraft:carrot_on_a_stick[minecraft:custom_data~{sr_rune:"flame"}]',
      'clear @s minecraft:carrot_on_a_stick[minecraft:custom_data~{sr_rune:"frost"}]',
      'clear @s minecraft:carrot_on_a_stick[minecraft:custom_data~{sr_rune:"wall"}]',
      'clear @s minecraft:carrot_on_a_stick[minecraft:custom_data~{sr_rune:"vine"}]',
      ...RUNES.map((rune) => giveRuneCmd("@s", rune, band)),
    ]),
  );

  // runes/detect.mcfunction
  add(
    "data/sr_mc/function/runes/detect.mcfunction",
    fn([
      "# Only cast when cooldown is ready",
      "execute if score @s sr_cd matches 1.. run return 0",
      "tag @s remove sr_cast_ok",
      "",
      "# Check mainhand first",
      'execute if items entity @s weapon.mainhand minecraft:carrot_on_a_stick[minecraft:custom_data~{sr_rune:"flame"}] run function sr_mc:runes/flame/cast',
      'execute if entity @s[tag=!sr_cast_ok] if items entity @s weapon.mainhand minecraft:carrot_on_a_stick[minecraft:custom_data~{sr_rune:"frost"}] run function sr_mc:runes/frost/cast',
      'execute if entity @s[tag=!sr_cast_ok] if items entity @s weapon.mainhand minecraft:carrot_on_a_stick[minecraft:custom_data~{sr_rune:"wall"}] run function sr_mc:runes/wall/cast',
      'execute if entity @s[tag=!sr_cast_ok] if items entity @s weapon.mainhand minecraft:carrot_on_a_stick[minecraft:custom_data~{sr_rune:"vine"}] run function sr_mc:runes/vine/cast',
      "",
      "# Offhand fallback",
      'execute if entity @s[tag=!sr_cast_ok] if items entity @s weapon.offhand minecraft:carrot_on_a_stick[minecraft:custom_data~{sr_rune:"flame"}] run function sr_mc:runes/flame/cast',
      'execute if entity @s[tag=!sr_cast_ok] if items entity @s weapon.offhand minecraft:carrot_on_a_stick[minecraft:custom_data~{sr_rune:"frost"}] run function sr_mc:runes/frost/cast',
      'execute if entity @s[tag=!sr_cast_ok] if items entity @s weapon.offhand minecraft:carrot_on_a_stick[minecraft:custom_data~{sr_rune:"wall"}] run function sr_mc:runes/wall/cast',
      'execute if entity @s[tag=!sr_cast_ok] if items entity @s weapon.offhand minecraft:carrot_on_a_stick[minecraft:custom_data~{sr_rune:"vine"}] run function sr_mc:runes/vine/cast',
      "",
      "tag @s remove sr_cast_ok",
    ]),
  );

  // Flame rune
  add(
    "data/sr_mc/function/runes/flame/cast.mcfunction",
    fn([
      "tag @s add sr_cast_ok",
      "tag @s add sr_caster",
      "tag @s remove sr_hit",
      "scoreboard players set @s sr_cd 12",
      "scoreboard players set @s sr_step 0",
      "playsound minecraft:item.firecharge.use player @a ~ ~ ~ 0.9 1.0",
      "execute anchored eyes positioned ^ ^ ^1 run function sr_mc:runes/flame/step",
      "tag @s remove sr_caster",
      "tag @s remove sr_hit",
    ]),
  );

  add(
    "data/sr_mc/function/runes/flame/step.mcfunction",
    fn([
      "execute if entity @s[tag=sr_hit] run return 0",
      "scoreboard players add @s sr_step 1",
      "particle minecraft:small_flame ~ ~ ~ 0.08 0.08 0.08 0.01 2",
      "execute if block ~ ~ ~ minecraft:water run function sr_mc:runes/flame/impact",
      "execute if entity @s[tag=!sr_hit] if block ~ ~ ~ #sr_mc:ice_blocks run function sr_mc:runes/flame/impact",
      "execute if entity @s[tag=!sr_hit] unless block ~ ~ ~ #sr_mc:passable run function sr_mc:runes/flame/impact",
      `execute if entity @s[tag=!sr_hit] if entity @e[${MOB_EXCLUSIONS},distance=..1.6] run function sr_mc:runes/flame/impact`,
      "execute if entity @s[tag=!sr_hit] if score @s sr_step matches 12.. run function sr_mc:runes/flame/impact",
      "execute if entity @s[tag=!sr_hit] positioned ^ ^ ^1 run function sr_mc:runes/flame/step",
    ]),
  );

  add(
    "data/sr_mc/function/runes/flame/impact.mcfunction",
    fn([
      "tag @s add sr_hit",
      "particle minecraft:flame ~ ~0.2 ~ 0.7 0.4 0.7 0.06 24",
      "particle minecraft:smoke ~ ~0.3 ~ 0.5 0.3 0.5 0.04 12",
      "# Trigger Vine Burn combo on primed enemies",
      `execute as @e[${MOB_EXCLUSIONS},scores={sr_vine=1..},distance=..3.2] at @s run function sr_mc:reactions/vine_burn`,
      "# Direct flame hit and burn mark",
      `execute as @e[${MOB_EXCLUSIONS},distance=..2.6] at @s run function sr_mc:runes/flame/hit_mob`,
      "# Melt nearby ice/snow into water and vaporize water into steam",
      ...build3x3Offsets().map(
        ([dx, dz]) =>
          `execute positioned ~${dx} ~-0.5 ~${dz} run function sr_mc:runes/flame/tile`,
      ),
      "# Seed spreading wildfire ring 0",
      "execute positioned ~ ~ ~ run function sr_mc:runes/flame/ignite_here",
    ]),
  );

  add(
    "data/sr_mc/function/runes/flame/hit_mob.mcfunction",
    fn([
      "damage @s 5 minecraft:in_fire by @n[type=minecraft:player,tag=sr_caster]",
      "scoreboard players set @s sr_burn 80",
      "particle minecraft:flame ~ ~1 ~ 0.25 0.35 0.25 0.02 8",
      "# Thaw frozen enemies on fire contact",
      "execute if score @s sr_frost matches 1.. run scoreboard players set @s sr_frost 0",
    ]),
  );

  add(
    "data/sr_mc/function/runes/flame/tile.mcfunction",
    fn([
      "# Vaporize water into steam cloud (cools back to water in safe/arena mode)",
      "execute if block ~ ~ ~ minecraft:water run function sr_mc:reactions/steam_from_water",
      "execute if block ~ ~1 ~ minecraft:water positioned ~ ~1 ~ run function sr_mc:reactions/steam_from_water",
      "# Melt ice/snow blocks into water",
      "execute if block ~ ~ ~ #sr_mc:ice_blocks run function sr_mc:reactions/melt_ice",
      "execute if block ~ ~1 ~ #sr_mc:ice_blocks positioned ~ ~1 ~ run function sr_mc:reactions/melt_ice",
      "# Ignite flammable terrain",
      "execute if block ~ ~1 ~ #sr_mc:flammable_terrain positioned ~ ~1 ~ run function sr_mc:runes/flame/ignite_here",
      "execute if block ~ ~ ~ #sr_mc:flammable_terrain run function sr_mc:runes/flame/ignite_here",
    ]),
  );

  add(
    "data/sr_mc/function/runes/flame/ignite_here.mcfunction",
    fn([
      "execute if entity @e[type=minecraft:marker,tag=sr_fire_tile,distance=..0.7] run return 0",
      "execute if block ~ ~ ~ minecraft:water run return 0",
      `${IF_SAFE_TARGET} function sr_mc:runes/flame/spawn_fire_safe`,
      `${IF_SAFE_OPEN_TARGET} function sr_mc:runes/flame/spawn_fire_safe`,
      `${IF_PERSIST_OPEN_TARGET} function sr_mc:runes/flame/spawn_fire_open`,
    ]),
  );

  add(
    "data/sr_mc/function/runes/flame/spawn_fire_safe.mcfunction",
    fn([
      'summon minecraft:marker ~ ~ ~ {Tags:["sr_marker","sr_fire_tile","sr_ring_seed"]}',
      "execute if entity @n[type=minecraft:player,tag=sr_caster,scores={sr_in_arena=1..}] run tag @n[type=minecraft:marker,tag=sr_fire_tile,distance=..0.5] add sr_arena_marker",
      "execute as @n[type=minecraft:marker,tag=sr_fire_tile,distance=..0.5] run scoreboard players set @s sr_timer 100",
      ...buildFireTagLines("sr_fire_tile"),
      "execute if block ~ ~ ~ #sr_mc:flammable_terrain run setblock ~ ~ ~ minecraft:fire",
      "execute if block ~ ~ ~ minecraft:air unless block ~ ~-1 ~ minecraft:air run setblock ~ ~ ~ minecraft:fire",
    ]),
  );

  add(
    "data/sr_mc/function/runes/flame/spawn_fire_open.mcfunction",
    fn([
      'summon minecraft:marker ~ ~ ~ {Tags:["sr_marker","sr_fire_tile","sr_ring_seed","sr_persist"]}',
      "execute as @n[type=minecraft:marker,tag=sr_fire_tile,distance=..0.5] run scoreboard players set @s sr_timer 100",
      "execute if block ~ ~ ~ #sr_mc:flammable_terrain run setblock ~ ~ ~ minecraft:fire",
      "execute if block ~ ~ ~ minecraft:air unless block ~ ~-1 ~ minecraft:air run setblock ~ ~ ~ minecraft:fire",
    ]),
  );

  add(
    "data/sr_mc/function/runes/flame/spread_ring.mcfunction",
    fn([
      "# Spread wildfire up to 3 rings onto adjacent flammable blocks",
      "execute if entity @s[tag=sr_spread_done] run return 0",
      "tag @s add sr_spread_done",
      "execute if entity @s[tag=sr_ring3] run return 0",
      "execute positioned ~1 ~ ~ if block ~ ~ ~ #sr_mc:flammable_terrain run function sr_mc:runes/flame/spread_child",
      "execute positioned ~-1 ~ ~ if block ~ ~ ~ #sr_mc:flammable_terrain run function sr_mc:runes/flame/spread_child",
      "execute positioned ~ ~ ~1 if block ~ ~ ~ #sr_mc:flammable_terrain run function sr_mc:runes/flame/spread_child",
      "execute positioned ~ ~ ~-1 if block ~ ~ ~ #sr_mc:flammable_terrain run function sr_mc:runes/flame/spread_child",
      "execute positioned ~1 ~1 ~ if block ~ ~ ~ #sr_mc:flammable_terrain run function sr_mc:runes/flame/spread_child",
      "execute positioned ~-1 ~1 ~ if block ~ ~ ~ #sr_mc:flammable_terrain run function sr_mc:runes/flame/spread_child",
      "execute positioned ~ ~1 ~1 if block ~ ~ ~ #sr_mc:flammable_terrain run function sr_mc:runes/flame/spread_child",
      "execute positioned ~ ~1 ~-1 if block ~ ~ ~ #sr_mc:flammable_terrain run function sr_mc:runes/flame/spread_child",
    ]),
  );

  add(
    "data/sr_mc/function/runes/flame/spread_child.mcfunction",
    fn([
      "execute if entity @e[type=minecraft:marker,tag=sr_fire_tile,distance=..0.7] run return 0",
      'execute if entity @s[tag=sr_persist] run summon minecraft:marker ~ ~ ~ {Tags:["sr_marker","sr_fire_tile","sr_ring_child","sr_persist"]}',
      'execute unless entity @s[tag=sr_persist] run summon minecraft:marker ~ ~ ~ {Tags:["sr_marker","sr_fire_tile","sr_ring_child"]}',
      "execute if entity @s[tag=sr_arena_marker] run tag @n[type=minecraft:marker,tag=sr_ring_child,distance=..0.5] add sr_arena_marker",
      "execute as @n[type=minecraft:marker,tag=sr_ring_child,distance=..0.5] run scoreboard players set @s sr_timer 90",
      "execute if entity @s[tag=sr_ring2] run tag @n[type=minecraft:marker,tag=sr_ring_child,distance=..0.5] add sr_ring3",
      "execute if entity @s[tag=sr_ring1] run tag @n[type=minecraft:marker,tag=sr_ring_child,distance=..0.5] add sr_ring2",
      "execute if entity @s[tag=sr_ring_seed] run tag @n[type=minecraft:marker,tag=sr_ring_child,distance=..0.5] add sr_ring1",
      ...FLAMMABLE_BLOCKS.map(
        (b) =>
          `execute if block ~ ~ ~ ${b.id} unless entity @s[tag=sr_persist] run tag @n[type=minecraft:marker,tag=sr_ring_child,distance=..0.5] add ${b.tag}`,
      ),
      "tag @n[type=minecraft:marker,tag=sr_ring_child,distance=..0.5] remove sr_ring_child",
      "setblock ~ ~ ~ minecraft:fire",
      "particle minecraft:flame ~ ~0.2 ~ 0.25 0.25 0.25 0.02 4",
    ]),
  );

  // Frost rune
  add(
    "data/sr_mc/function/runes/frost/cast.mcfunction",
    fn([
      "tag @s add sr_cast_ok",
      "tag @s add sr_caster",
      "tag @s remove sr_hit",
      "scoreboard players set @s sr_cd 12",
      "scoreboard players set @s sr_step 0",
      "playsound minecraft:entity.player.hurt_freeze player @a ~ ~ ~ 0.8 1.2",
      "execute anchored eyes positioned ^ ^ ^1 run function sr_mc:runes/frost/step",
      "tag @s remove sr_caster",
      "tag @s remove sr_hit",
    ]),
  );

  add(
    "data/sr_mc/function/runes/frost/step.mcfunction",
    fn([
      "execute if entity @s[tag=sr_hit] run return 0",
      "scoreboard players add @s sr_step 1",
      "particle minecraft:snowflake ~ ~ ~ 0.08 0.08 0.08 0.01 3",
      "execute if block ~ ~ ~ minecraft:water run function sr_mc:runes/frost/impact",
      "execute if entity @s[tag=!sr_hit] if block ~ ~ ~ minecraft:fire run function sr_mc:runes/frost/impact",
      "execute if entity @s[tag=!sr_hit] unless block ~ ~ ~ #sr_mc:passable run function sr_mc:runes/frost/impact",
      `execute if entity @s[tag=!sr_hit] if entity @e[${MOB_EXCLUSIONS},distance=..1.6] run function sr_mc:runes/frost/impact`,
      "execute if entity @s[tag=!sr_hit] if score @s sr_step matches 12.. run function sr_mc:runes/frost/impact",
      "execute if entity @s[tag=!sr_hit] positioned ^ ^ ^1 run function sr_mc:runes/frost/step",
    ]),
  );

  add(
    "data/sr_mc/function/runes/frost/impact.mcfunction",
    fn([
      "tag @s add sr_hit",
      "particle minecraft:snowflake ~ ~0.2 ~ 0.9 0.4 0.9 0.04 28",
      "playsound minecraft:block.glass.place block @a ~ ~ ~ 0.9 1.3",
      `execute as @e[${MOB_EXCLUSIONS},distance=..2.8] at @s run function sr_mc:runes/frost/hit_mob`,
      ...build3x3Offsets().map(([dx, dz]) =>
        dx === 0 && dz === 0
          ? "execute positioned ~ ~-0.5 ~ run function sr_mc:runes/frost/tile_center"
          : `execute positioned ~${dx} ~-0.5 ~${dz} run function sr_mc:runes/frost/tile`,
      ),
    ]),
  );

  add(
    "data/sr_mc/function/runes/frost/hit_mob.mcfunction",
    fn([
      "execute if score @s sr_frost matches 3.. run function sr_mc:reactions/shatter",
      "scoreboard players add @s sr_frost 1",
      "damage @s 3 minecraft:freeze by @n[type=minecraft:player,tag=sr_caster]",
      "effect give @s minecraft:slowness 4 1 true",
      "particle minecraft:snowflake ~ ~1 ~ 0.3 0.4 0.3 0.02 10",
      "execute if score @s sr_frost matches 3.. run function sr_mc:status/apply_freeze",
    ]),
  );

  add(
    "data/sr_mc/function/runes/frost/tile_center.mcfunction",
    fn([
      "execute if block ~ ~ ~ minecraft:water run function sr_mc:runes/frost/freeze_blue",
      "execute if block ~ ~1 ~ minecraft:water positioned ~ ~1 ~ run function sr_mc:runes/frost/freeze_blue",
      "execute if block ~ ~ ~ minecraft:fire run function sr_mc:reactions/steam_from_fire",
      "execute if block ~ ~1 ~ minecraft:fire positioned ~ ~1 ~ run function sr_mc:reactions/steam_from_fire",
      "execute if block ~ ~ ~ minecraft:magma_block run function sr_mc:reactions/steam_from_magma",
    ]),
  );

  add(
    "data/sr_mc/function/runes/frost/tile.mcfunction",
    fn([
      "execute if block ~ ~ ~ minecraft:water run function sr_mc:runes/frost/freeze_packed",
      "execute if block ~ ~1 ~ minecraft:water positioned ~ ~1 ~ run function sr_mc:runes/frost/freeze_packed",
      "execute if block ~ ~ ~ minecraft:fire run function sr_mc:reactions/steam_from_fire",
      "execute if block ~ ~1 ~ minecraft:fire positioned ~ ~1 ~ run function sr_mc:reactions/steam_from_fire",
      "execute if block ~ ~ ~ minecraft:magma_block run function sr_mc:reactions/steam_from_magma",
    ]),
  );

  add(
    "data/sr_mc/function/runes/frost/freeze_blue.mcfunction",
    fn([
      "setblock ~ ~ ~ minecraft:blue_ice",
      "execute as @n[type=minecraft:player,tag=sr_caster] run scoreboard players add @s sr_reactions 1",
      `${IF_SAFE_TARGET} function sr_mc:runes/frost/mark_ice_temp`,
      `${IF_SAFE_OPEN_TARGET} function sr_mc:runes/frost/mark_ice_temp`,
    ]),
  );

  add(
    "data/sr_mc/function/runes/frost/freeze_packed.mcfunction",
    fn([
      "setblock ~ ~ ~ minecraft:packed_ice",
      `${IF_SAFE_TARGET} function sr_mc:runes/frost/mark_ice_temp`,
      `${IF_SAFE_OPEN_TARGET} function sr_mc:runes/frost/mark_ice_temp`,
    ]),
  );

  add(
    "data/sr_mc/function/runes/frost/mark_ice_temp.mcfunction",
    fn([
      'execute unless entity @e[type=minecraft:marker,tag=sr_ice_tile,distance=..0.7] run summon minecraft:marker ~ ~ ~ {Tags:["sr_marker","sr_ice_tile","sr_was_water"]}',
      "execute if entity @n[type=minecraft:player,tag=sr_caster,scores={sr_in_arena=1..}] run tag @n[type=minecraft:marker,tag=sr_ice_tile,distance=..0.5] add sr_arena_marker",
      "execute as @n[type=minecraft:marker,tag=sr_ice_tile,distance=..0.5] run scoreboard players set @s sr_timer 200",
      "# If this water came from melted native ice/snow, delay restoration past sr_ice_tile expiry",
      "execute as @e[type=minecraft:marker,tag=sr_melt_tile,distance=..0.7] run scoreboard players set @s sr_timer 220",
    ]),
  );

  // Wall rune (non-overlapping half-open y_rotation angles)
  add(
    "data/sr_mc/function/runes/wall/cast.mcfunction",
    fn([
      "tag @s add sr_cast_ok",
      "tag @s add sr_caster",
      "tag @s remove sr_hit",
      "scoreboard players set @s sr_cd 16",
      "scoreboard players set @s sr_step 0",
      "execute anchored eyes positioned ^ ^ ^1 run function sr_mc:runes/wall/step",
      "tag @s remove sr_caster",
      "tag @s remove sr_hit",
    ]),
  );

  add(
    "data/sr_mc/function/runes/wall/step.mcfunction",
    fn([
      "execute if entity @s[tag=sr_hit] run return 0",
      "scoreboard players add @s sr_step 1",
      "particle minecraft:end_rod ~ ~ ~ 0.04 0.04 0.04 0.005 1",
      "execute unless block ~ ~ ~ #sr_mc:passable run function sr_mc:runes/wall/impact",
      "execute if entity @s[tag=!sr_hit] if score @s sr_step matches 8.. run function sr_mc:runes/wall/impact",
      "execute if entity @s[tag=!sr_hit] positioned ^ ^ ^1 run function sr_mc:runes/wall/step",
    ]),
  );

  add(
    "data/sr_mc/function/runes/wall/impact.mcfunction",
    fn([
      "tag @s add sr_hit",
      "playsound minecraft:block.stone.place block @a ~ ~ ~ 1.0 0.85",
      "particle minecraft:cloud ~ ~1 ~ 1.0 0.8 1.0 0.03 14",
      "# Align 3x3 wall perpendicular to caster facing direction (non-overlapping angle sectors)",
      "execute if entity @s[y_rotation=-45..44.99] positioned ~ ~0.2 ~ run function sr_mc:runes/wall/place_x",
      "execute if entity @s[y_rotation=135..180] positioned ~ ~0.2 ~ run function sr_mc:runes/wall/place_x",
      "execute if entity @s[y_rotation=-180..-135.01] positioned ~ ~0.2 ~ run function sr_mc:runes/wall/place_x",
      "execute if entity @s[y_rotation=45..134.99] positioned ~ ~0.2 ~ run function sr_mc:runes/wall/place_z",
      "execute if entity @s[y_rotation=-135..-45.01] positioned ~ ~0.2 ~ run function sr_mc:runes/wall/place_z",
    ]),
  );

  add("data/sr_mc/function/runes/wall/place_x.mcfunction", fn(buildWallPlacementLines("x")));
  add("data/sr_mc/function/runes/wall/place_z.mcfunction", fn(buildWallPlacementLines("z")));

  add(
    "data/sr_mc/function/runes/wall/place_block.mcfunction",
    fn([
      "execute if entity @e[type=minecraft:marker,tag=sr_wall_block,distance=..0.6] run return 0",
      "execute if block ~ ~ ~ minecraft:water run function sr_mc:runes/wall/place_in_water",
      "execute if block ~ ~ ~ minecraft:air run function sr_mc:runes/wall/place_in_air",
      "execute if block ~ ~ ~ minecraft:cave_air run function sr_mc:runes/wall/place_in_air",
    ]),
  );

  add(
    "data/sr_mc/function/runes/wall/place_in_air.mcfunction",
    fn([
      "setblock ~ ~ ~ minecraft:stone_bricks",
      `${IF_SAFE_TARGET} function sr_mc:runes/wall/mark_air_temp`,
      `${IF_SAFE_OPEN_TARGET} function sr_mc:runes/wall/mark_air_temp`,
    ]),
  );

  add(
    "data/sr_mc/function/runes/wall/mark_air_temp.mcfunction",
    fn([
      'summon minecraft:marker ~ ~ ~ {Tags:["sr_marker","sr_wall_block"]}',
      "execute if entity @n[type=minecraft:player,tag=sr_caster,scores={sr_in_arena=1..}] run tag @n[type=minecraft:marker,tag=sr_wall_block,distance=..0.5] add sr_arena_marker",
      "execute as @n[type=minecraft:marker,tag=sr_wall_block,distance=..0.5] run scoreboard players set @s sr_timer 240",
    ]),
  );

  add(
    "data/sr_mc/function/runes/wall/place_in_water.mcfunction",
    fn([
      "setblock ~ ~ ~ minecraft:stone_bricks",
      `${IF_SAFE_TARGET} function sr_mc:runes/wall/mark_water_temp`,
      `${IF_SAFE_OPEN_TARGET} function sr_mc:runes/wall/mark_water_temp`,
    ]),
  );

  add(
    "data/sr_mc/function/runes/wall/mark_water_temp.mcfunction",
    fn([
      'summon minecraft:marker ~ ~ ~ {Tags:["sr_marker","sr_wall_block","sr_was_water"]}',
      "execute if entity @n[type=minecraft:player,tag=sr_caster,scores={sr_in_arena=1..}] run tag @n[type=minecraft:marker,tag=sr_wall_block,distance=..0.5] add sr_arena_marker",
      "execute as @n[type=minecraft:marker,tag=sr_wall_block,distance=..0.5] run scoreboard players set @s sr_timer 240",
    ]),
  );

  // Vine rune
  add(
    "data/sr_mc/function/runes/vine/cast.mcfunction",
    fn([
      "tag @s add sr_cast_ok",
      "tag @s add sr_caster",
      "tag @s remove sr_hit",
      "scoreboard players set @s sr_cd 14",
      "scoreboard players set @s sr_step 0",
      "playsound minecraft:block.moss.place block @a ~ ~ ~ 0.9 0.9",
      "execute anchored eyes positioned ^ ^ ^1 run function sr_mc:runes/vine/step",
      "tag @s remove sr_caster",
      "tag @s remove sr_hit",
    ]),
  );

  add(
    "data/sr_mc/function/runes/vine/step.mcfunction",
    fn([
      "execute if entity @s[tag=sr_hit] run return 0",
      "scoreboard players add @s sr_step 1",
      "particle minecraft:happy_villager ~ ~ ~ 0.1 0.1 0.1 0.01 2",
      "execute unless block ~ ~ ~ #sr_mc:passable run function sr_mc:runes/vine/impact",
      `execute if entity @s[tag=!sr_hit] if entity @e[${MOB_EXCLUSIONS},distance=..1.6] run function sr_mc:runes/vine/impact`,
      "execute if entity @s[tag=!sr_hit] if score @s sr_step matches 12.. run function sr_mc:runes/vine/impact",
      "execute if entity @s[tag=!sr_hit] positioned ^ ^ ^1 run function sr_mc:runes/vine/step",
    ]),
  );

  add(
    "data/sr_mc/function/runes/vine/impact.mcfunction",
    fn([
      "tag @s add sr_hit",
      "particle minecraft:happy_villager ~ ~0.2 ~ 0.9 0.3 0.9 0.02 22",
      "particle minecraft:spore_blossom_air ~ ~0.4 ~ 0.9 0.4 0.9 0.02 18",
      "playsound minecraft:block.moss.place block @a ~ ~ ~ 1.0 0.8",
      `execute as @e[${MOB_EXCLUSIONS},distance=..2.8] at @s run function sr_mc:runes/vine/hit_mob`,
      ...build3x3Offsets().map(
        ([dx, dz]) =>
          `execute positioned ~${dx} ~ ~${dz} run function sr_mc:runes/vine/place_patch`,
      ),
    ]),
  );

  add(
    "data/sr_mc/function/runes/vine/hit_mob.mcfunction",
    fn([
      "scoreboard players set @s sr_vine 160",
      "effect give @s minecraft:slowness 4 3 true",
      "effect give @s minecraft:poison 4 0 true",
      "particle minecraft:happy_villager ~ ~0.8 ~ 0.3 0.4 0.3 0.02 8",
    ]),
  );

  add(
    "data/sr_mc/function/runes/vine/place_patch.mcfunction",
    fn([
      "execute if entity @e[type=minecraft:marker,tag=sr_vine_tile,distance=..0.7] run return 0",
      "execute if block ~ ~ ~ minecraft:air unless block ~ ~-1 ~ #sr_mc:passable unless block ~ ~-1 ~ minecraft:water run function sr_mc:runes/vine/spawn_tile",
      "execute if block ~ ~1 ~ minecraft:air unless block ~ ~ ~ #sr_mc:passable unless block ~ ~ ~ minecraft:water positioned ~ ~1 ~ run function sr_mc:runes/vine/spawn_tile",
    ]),
  );

  add(
    "data/sr_mc/function/runes/vine/spawn_tile.mcfunction",
    fn([
      "setblock ~ ~ ~ minecraft:moss_carpet",
      `${IF_SAFE_TARGET} function sr_mc:runes/vine/mark_vine_temp`,
      `${IF_SAFE_OPEN_TARGET} function sr_mc:runes/vine/mark_vine_temp`,
      `${IF_PERSIST_OPEN_TARGET} function sr_mc:runes/vine/mark_vine_persist`,
    ]),
  );

  add(
    "data/sr_mc/function/runes/vine/mark_vine_temp.mcfunction",
    fn([
      'summon minecraft:marker ~ ~ ~ {Tags:["sr_marker","sr_vine_tile"]}',
      "execute if entity @n[type=minecraft:player,tag=sr_caster,scores={sr_in_arena=1..}] run tag @n[type=minecraft:marker,tag=sr_vine_tile,distance=..0.5] add sr_arena_marker",
      "execute as @n[type=minecraft:marker,tag=sr_vine_tile,distance=..0.5] run scoreboard players set @s sr_timer 160",
    ]),
  );

  add(
    "data/sr_mc/function/runes/vine/mark_vine_persist.mcfunction",
    fn([
      'summon minecraft:marker ~ ~ ~ {Tags:["sr_marker","sr_vine_tile","sr_persist"]}',
      "execute as @n[type=minecraft:marker,tag=sr_vine_tile,distance=..0.5] run scoreboard players set @s sr_timer 160",
    ]),
  );

  // Elemental reactions
  add(
    "data/sr_mc/function/reactions/steam_from_water.mcfunction",
    fn([
      "setblock ~ ~ ~ minecraft:air",
      `${IF_SAFE_TARGET} function sr_mc:reactions/mark_steam_water_safe`,
      `${IF_SAFE_OPEN_TARGET} function sr_mc:reactions/mark_steam_water_safe`,
      `${IF_PERSIST_OPEN_TARGET} function sr_mc:reactions/mark_steam_water_persist`,
      "# Delay native ice/snow restoration so steam restores water first (100t < 180t)",
      "execute as @e[type=minecraft:marker,tag=sr_melt_tile,distance=..0.7] run scoreboard players set @s sr_timer 180",
      "particle minecraft:cloud ~ ~0.4 ~ 0.45 0.45 0.45 0.03 10",
      "playsound minecraft:block.fire.extinguish block @a ~ ~ ~ 0.7 1.2",
      "execute as @n[type=minecraft:player,tag=sr_caster] run scoreboard players add @s sr_reactions 1",
    ]),
  );

  add(
    "data/sr_mc/function/reactions/mark_steam_water_safe.mcfunction",
    fn([
      'execute unless entity @e[type=minecraft:marker,tag=sr_steam_tile,distance=..0.7] run summon minecraft:marker ~ ~ ~ {Tags:["sr_marker","sr_steam_tile","sr_was_water"]}',
      "execute if entity @n[type=minecraft:player,tag=sr_caster,scores={sr_in_arena=1..}] run tag @n[type=minecraft:marker,tag=sr_steam_tile,distance=..0.5] add sr_arena_marker",
      "execute as @n[type=minecraft:marker,tag=sr_steam_tile,distance=..0.5] run scoreboard players set @s sr_timer 100",
    ]),
  );

  add(
    "data/sr_mc/function/reactions/mark_steam_water_persist.mcfunction",
    fn([
      'execute unless entity @e[type=minecraft:marker,tag=sr_steam_tile,distance=..0.7] run summon minecraft:marker ~ ~ ~ {Tags:["sr_marker","sr_steam_tile","sr_persist"]}',
      "execute as @n[type=minecraft:marker,tag=sr_steam_tile,distance=..0.5] run scoreboard players set @s sr_timer 100",
    ]),
  );

  add(
    "data/sr_mc/function/reactions/steam_from_fire.mcfunction",
    fn([
      "setblock ~ ~ ~ minecraft:air",
      "execute as @e[type=minecraft:marker,tag=sr_fire_tile,distance=..0.7] at @s run function sr_mc:world/restore_fire_block",
      "kill @e[type=minecraft:marker,tag=sr_fire_tile,distance=..0.7]",
      'execute unless entity @e[type=minecraft:marker,tag=sr_steam_tile,distance=..0.7] run summon minecraft:marker ~ ~ ~ {Tags:["sr_marker","sr_steam_tile"]}',
      "execute if entity @n[type=minecraft:player,tag=sr_caster,scores={sr_in_arena=1..}] run tag @n[type=minecraft:marker,tag=sr_steam_tile,distance=..0.5] add sr_arena_marker",
      "execute as @n[type=minecraft:marker,tag=sr_steam_tile,distance=..0.5] run scoreboard players set @s sr_timer 100",
      "particle minecraft:cloud ~ ~0.5 ~ 0.5 0.4 0.5 0.03 12",
      "playsound minecraft:block.fire.extinguish block @a ~ ~ ~ 0.8 1.0",
      "execute as @n[type=minecraft:player,tag=sr_caster] run scoreboard players add @s sr_reactions 1",
    ]),
  );

  add(
    "data/sr_mc/function/reactions/steam_from_magma.mcfunction",
    fn([
      "particle minecraft:cloud ~ ~1.2 ~ 0.45 0.45 0.45 0.03 10",
      "playsound minecraft:block.fire.extinguish block @a ~ ~ ~ 0.7 1.1",
      "execute as @n[type=minecraft:player,tag=sr_caster] run scoreboard players add @s sr_reactions 1",
    ]),
  );

  add(
    "data/sr_mc/function/reactions/melt_ice.mcfunction",
    fn([
      "# Temporary frost-bridge ice restores to water directly without adding a native melt marker",
      "execute if entity @e[type=minecraft:marker,tag=sr_ice_tile,distance=..0.7] run return run function sr_mc:reactions/melt_temp_ice",
      "# Track native ice/snow before melting when in arena or sr_safe_mode",
      `${IF_SAFE_TARGET} function sr_mc:reactions/mark_melt_safe`,
      `${IF_SAFE_OPEN_TARGET} function sr_mc:reactions/mark_melt_safe`,
      "setblock ~ ~ ~ minecraft:water",
      "particle minecraft:splash ~ ~0.6 ~ 0.35 0.25 0.35 0.04 10",
      "particle minecraft:cloud ~ ~0.6 ~ 0.3 0.2 0.3 0.02 4",
      "execute as @n[type=minecraft:player,tag=sr_caster] run scoreboard players add @s sr_reactions 1",
    ]),
  );

  add(
    "data/sr_mc/function/reactions/melt_temp_ice.mcfunction",
    fn([
      "setblock ~ ~ ~ minecraft:water",
      "kill @e[type=minecraft:marker,tag=sr_ice_tile,distance=..0.7]",
      "particle minecraft:splash ~ ~0.6 ~ 0.35 0.25 0.35 0.04 10",
      "particle minecraft:cloud ~ ~0.6 ~ 0.3 0.2 0.3 0.02 4",
      "execute as @n[type=minecraft:player,tag=sr_caster] run scoreboard players add @s sr_reactions 1",
    ]),
  );

  add(
    "data/sr_mc/function/reactions/mark_melt_safe.mcfunction",
    fn([
      "execute if entity @e[type=minecraft:marker,tag=sr_melt_tile,distance=..0.7] run return 0",
      'summon minecraft:marker ~ ~ ~ {Tags:["sr_marker","sr_melt_tile"]}',
      "execute if entity @n[type=minecraft:player,tag=sr_caster,scores={sr_in_arena=1..}] run tag @n[type=minecraft:marker,tag=sr_melt_tile,distance=..0.5] add sr_arena_marker",
      "execute as @n[type=minecraft:marker,tag=sr_melt_tile,distance=..0.5] run scoreboard players set @s sr_timer 180",
      ...buildMeltTagLines("sr_melt_tile"),
    ]),
  );

  add(
    "data/sr_mc/function/reactions/vine_burn.mcfunction",
    fn([
      "scoreboard players set @s sr_vine 0",
      "damage @s 9 minecraft:magic by @n[type=minecraft:player,tag=sr_caster]",
      "particle minecraft:explosion ~ ~0.8 ~ 0.4 0.4 0.4 0.02 3",
      "particle minecraft:flame ~ ~0.8 ~ 0.8 0.6 0.8 0.08 24",
      "playsound minecraft:entity.generic.explode hostile @a ~ ~ ~ 0.8 1.3",
      "execute as @n[type=minecraft:player,tag=sr_caster] run scoreboard players add @s sr_reactions 1",
      tellraw(
        "@n[type=minecraft:player,tag=sr_caster]",
        { text: "✦ 觸發反應：荊棘燃爆！", color: "gold", bold: true },
        band,
      ),
    ]),
  );

  add(
    "data/sr_mc/function/reactions/shatter.mcfunction",
    fn([
      "damage @s 8 minecraft:magic by @n[type=minecraft:player,tag=sr_caster]",
      "particle minecraft:crit ~ ~1 ~ 0.5 0.5 0.5 0.1 16",
      "particle minecraft:snowflake ~ ~1 ~ 0.6 0.6 0.6 0.08 18",
      "playsound minecraft:block.glass.break block @a ~ ~ ~ 1.0 1.4",
      "execute as @n[type=minecraft:player,tag=sr_caster] run scoreboard players add @s sr_reactions 1",
      tellraw(
        "@n[type=minecraft:player,tag=sr_caster]",
        { text: "✦ 觸發反應：寒霜碎裂！", color: "aqua", bold: true },
        band,
      ),
    ]),
  );

  // Status ticking
  add(
    "data/sr_mc/function/status/apply_freeze.mcfunction",
    fn([
      "effect give @s minecraft:slowness 4 255 true",
      "effect give @s minecraft:mining_fatigue 4 255 true",
      "particle minecraft:snowflake ~ ~1 ~ 0.4 0.6 0.4 0.01 12",
    ]),
  );

  add(
    "data/sr_mc/function/status/tick_burn.mcfunction",
    fn([
      "scoreboard players remove @s sr_burn 1",
      "particle minecraft:flame ~ ~0.9 ~ 0.25 0.35 0.25 0.01 2",
      "execute if score @s sr_burn matches 20 run damage @s 2 minecraft:on_fire",
      "execute if score @s sr_burn matches 40 run damage @s 2 minecraft:on_fire",
      "execute if score @s sr_burn matches 60 run damage @s 2 minecraft:on_fire",
    ]),
  );

  add(
    "data/sr_mc/function/status/tick_frost.mcfunction",
    fn([
      "execute if score @s sr_frost matches 3.. run particle minecraft:snowflake ~ ~1 ~ 0.35 0.45 0.35 0.01 2",
      "execute if score @s sr_frost matches 3.. run effect give @s minecraft:slowness 1 255 true",
      "execute if score @s sr_frost matches 3.. run effect give @s minecraft:mining_fatigue 1 255 true",
    ]),
  );

  add(
    "data/sr_mc/function/status/tick_vine.mcfunction",
    fn([
      "scoreboard players remove @s sr_vine 1",
      "particle minecraft:happy_villager ~ ~0.4 ~ 0.25 0.2 0.25 0.01 1",
    ]),
  );

  // World marker ticking & deterministic cleanup
  add(
    "data/sr_mc/function/world/tick_marker.mcfunction",
    fn([
      "# Only decrement markers that carry a timer (sr_arena_origin and sr_return_pos stay persistent)",
      "execute if score @s sr_timer matches 1.. run scoreboard players remove @s sr_timer 1",
      "",
      "# Steam cloud particles and soft slowness on living mobs",
      "execute if entity @s[tag=sr_steam_tile] run particle minecraft:cloud ~ ~0.5 ~ 0.4 0.35 0.4 0.01 3",
      `execute if entity @s[tag=sr_steam_tile] as @e[${MOB_EXCLUSIONS},distance=..1.5] run effect give @s minecraft:slowness 1 0 true`,
      "",
      "# Fire tile aura, periodic burn refresh, and guarded wildfire ring spread",
      "execute if entity @s[tag=sr_fire_tile] run particle minecraft:small_flame ~ ~0.2 ~ 0.25 0.2 0.25 0.01 1",
      "execute if entity @s[tag=sr_fire_tile,tag=!sr_spread_done,scores={sr_timer=..84}] run function sr_mc:runes/flame/spread_ring",
      `execute if entity @s[tag=sr_fire_tile] as @e[${MOB_EXCLUSIONS},distance=..1.1] run function sr_mc:world/fire_touch`,
      "",
      "# Vine tile refreshes snare on living mobs walking over it",
      `execute if entity @s[tag=sr_vine_tile] as @e[${MOB_EXCLUSIONS},distance=..1.1] run function sr_mc:world/vine_touch`,
      "",
      "# Expire temporary blocks cleanly",
      "execute if entity @s[tag=sr_wall_block,scores={sr_timer=0}] run function sr_mc:world/expire_wall",
      "execute if entity @s[tag=sr_ice_tile,scores={sr_timer=0}] run function sr_mc:world/expire_ice",
      "execute if entity @s[tag=sr_steam_tile,scores={sr_timer=0}] run function sr_mc:world/expire_steam",
      "execute if entity @s[tag=sr_vine_tile,scores={sr_timer=0}] run function sr_mc:world/expire_vine",
      "execute if entity @s[tag=sr_fire_tile,scores={sr_timer=0}] run function sr_mc:world/expire_fire",
      "execute if entity @s[tag=sr_melt_tile,scores={sr_timer=0}] run function sr_mc:world/expire_melt",
    ]),
  );

  // Refresh sr_burn only when low (<= 20) so tick_burn reliably fires damage at 20 every 20 ticks.
  add(
    "data/sr_mc/function/world/fire_touch.mcfunction",
    fn([
      "execute unless score @s sr_burn matches 21.. run scoreboard players set @s sr_burn 40",
    ]),
  );

  add(
    "data/sr_mc/function/world/vine_touch.mcfunction",
    fn([
      "effect give @s minecraft:slowness 2 2 true",
      "execute unless score @s sr_vine matches 60.. run scoreboard players set @s sr_vine 80",
    ]),
  );

  add(
    "data/sr_mc/function/world/expire_wall.mcfunction",
    fn([
      "execute if entity @s[tag=sr_was_water] if block ~ ~ ~ minecraft:stone_bricks run setblock ~ ~ ~ minecraft:water",
      "execute if entity @s[tag=!sr_was_water] if block ~ ~ ~ minecraft:stone_bricks run setblock ~ ~ ~ minecraft:air",
      "particle minecraft:cloud ~ ~0.5 ~ 0.25 0.25 0.25 0.01 2",
      "kill @s",
    ]),
  );

  add(
    "data/sr_mc/function/world/expire_ice.mcfunction",
    fn([
      "execute if block ~ ~ ~ minecraft:packed_ice run setblock ~ ~ ~ minecraft:water",
      "execute if block ~ ~ ~ minecraft:blue_ice run setblock ~ ~ ~ minecraft:water",
      "kill @s",
    ]),
  );

  add(
    "data/sr_mc/function/world/expire_steam.mcfunction",
    fn([
      "execute if entity @s[tag=!sr_persist] if entity @s[tag=sr_was_water] if block ~ ~ ~ minecraft:air run setblock ~ ~ ~ minecraft:water",
      "kill @s",
    ]),
  );

  add(
    "data/sr_mc/function/world/expire_vine.mcfunction",
    fn([
      "execute if entity @s[tag=sr_persist] run return run kill @s",
      "execute if block ~ ~ ~ minecraft:moss_carpet run setblock ~ ~ ~ minecraft:air",
      "kill @s",
    ]),
  );

  add(
    "data/sr_mc/function/world/restore_fire_block.mcfunction",
    fn([
      "execute if entity @s[tag=sr_persist] run return 0",
      "execute if block ~ ~ ~ minecraft:fire run setblock ~ ~ ~ minecraft:air",
      ...buildFireRestoreLines(),
    ]),
  );

  add(
    "data/sr_mc/function/world/expire_fire.mcfunction",
    fn([
      "function sr_mc:world/restore_fire_block",
      "kill @s",
    ]),
  );

  add(
    "data/sr_mc/function/world/expire_melt.mcfunction",
    fn([
      ...buildMeltRestoreLines(),
      "kill @s",
    ]),
  );

  // Arena: Frostfire Crossing (霜焰斷橋)
  add(
    "data/sr_mc/function/arena/try_start.mcfunction",
    fn([
      "# Allow replay if caller is already inside the arena; refuse overwriting another player's arena",
      "execute if entity @e[type=minecraft:marker,tag=sr_arena_origin] if score @s sr_in_arena matches 1.. run return run function sr_mc:arena/start",
      "execute if entity @e[type=minecraft:marker,tag=sr_arena_origin] unless score @s sr_in_arena matches 1.. run return run function sr_mc:arena/busy",
      "",
      "# Check full 23x14x23 sky clearance at the exact integer-block-centered origin start.mcfunction will summon",
      "tag @s remove sr_sky_ok",
      "execute align xyz positioned ~0.5 ~24 ~0.5 run function sr_mc:arena/check_sky",
      "execute if entity @s[tag=!sr_sky_ok] run return run function sr_mc:arena/blocked_sky",
      "tag @s remove sr_sky_ok",
      "function sr_mc:arena/start",
    ]),
  );

  add(
    "data/sr_mc/function/arena/busy.mcfunction",
    fn([
      tellraw(
        "@s",
        {
          text: "⚠ 目前已有另一場「霜焰斷橋」浮島戰場進行中，請等待結束後再開始（可先 ",
          color: "yellow",
          extra: [
            {
              text: "[⚔ 領取4元素符印]",
              color: "aqua",
              bold: true,
              click: { action: "run_command", command: "/trigger sr_kit" },
              hover: "在當前位置自由試用 4 枚元素符印",
            },
            { text: " ）。", color: "yellow" },
          ],
        },
        band,
      ),
    ]),
  );

  add(
    "data/sr_mc/function/arena/check_loaded.mcfunction",
    fn([
      "# Verify all 8 bounding corners are loaded before clearing/rebuilding",
      "scoreboard players set #arena_loaded sr_step 1",
      ...ARENA_CORNERS.map(
        ([x, y, z]) =>
          `execute unless loaded ${rel(x)} ${rel(y)} ${rel(z)} run return run scoreboard players set #arena_loaded sr_step 0`,
      ),
    ]),
  );

  add(
    "data/sr_mc/function/arena/check_sky.mcfunction",
    fn([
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
    ]),
  );

  add(
    "data/sr_mc/function/arena/check_layer.mcfunction",
    fn([
      "execute if score #sky_blocked sr_step matches 1.. run return 0",
      ...Array.from({ length: 23 }, (_, i) => i - 11).map(
        (x) => `execute positioned ${rel(x)} ~ ~ run function sr_mc:arena/check_row`,
      ),
    ]),
  );

  add(
    "data/sr_mc/function/arena/check_row.mcfunction",
    fn([
      "execute if score #sky_blocked sr_step matches 1.. run return 0",
      ...Array.from({ length: 23 }, (_, i) => i - 11).map(
        (z) =>
          `execute unless block ~ ~ ${rel(z)} #sr_mc:clear_air run return run scoreboard players set #sky_blocked sr_step 1`,
      ),
    ]),
  );

  add(
    "data/sr_mc/function/arena/blocked_sky.mcfunction",
    fn([
      tellraw(
        "@s",
        {
          text: "⚠ 上方空間不足或區塊未完全載入（需要 23×14×23 淨空且高於地面 24 格），請移至空曠戶外後再輸入 /trigger sr_play！",
          color: "yellow",
        },
        band,
      ),
    ]),
  );

  add(
    "data/sr_mc/function/arena/build_failed.mcfunction",
    fn([
      tellraw(
        "@s",
        {
          text: "⚠ 浮島戰場建立失敗（區塊未完全載入或落腳點異常），已取消傳送以免跌落。請確認區塊已載入後再試！",
          color: "yellow",
        },
        band,
      ),
    ]),
  );

  add(
    "data/sr_mc/function/arena/abort_start.mcfunction",
    fn([
      "execute at @e[type=minecraft:marker,tag=sr_arena_origin] run fill ~-11 ~-4 ~-11 ~11 ~9 ~11 minecraft:air",
      "kill @e[type=minecraft:marker,tag=sr_arena_origin]",
      "execute if entity @s[tag=sr_return_created] run kill @e[type=minecraft:marker,tag=sr_return_new]",
      "tag @s remove sr_return_created",
      "function sr_mc:arena/build_failed",
    ]),
  );

  add(
    "data/sr_mc/function/arena/start.mcfunction",
    fn([
      "# On replay inside an existing arena, rebuild at the existing origin marker",
      "execute if entity @e[type=minecraft:marker,tag=sr_arena_origin] run function sr_mc:arena/restart_existing",
      "execute if entity @s[tag=sr_restarted] run return run tag @s remove sr_restarted",
      "",
      "# Save player return anchor and track newly created anchor for rollback on build failure",
      "tag @s remove sr_return_created",
      "execute unless entity @e[type=minecraft:marker,tag=sr_return_pos] run tag @s add sr_return_created",
      "execute if entity @s[tag=sr_return_created] run data modify storage sr_mc:state return_pos set from entity @s Pos",
      "execute if entity @s[tag=sr_return_created] run data modify storage sr_mc:state return_rot set from entity @s Rotation",
      'execute if entity @s[tag=sr_return_created] run summon minecraft:marker ~ ~ ~ {Tags:["sr_marker","sr_return_pos","sr_return_new"]}',
      "",
      "# Anchor floating island centered on integer block coordinates 24 blocks above player",
      'execute align xyz positioned ~0.5 ~24 ~0.5 run summon minecraft:marker ~ ~ ~ {Tags:["sr_marker","sr_arena_origin"]}',
      "execute at @n[type=minecraft:marker,tag=sr_arena_origin] run function sr_mc:arena/build",
      "execute unless score #arena_built sr_step matches 1 run return run function sr_mc:arena/abort_start",
      "tag @e[type=minecraft:marker,tag=sr_return_new] remove sr_return_new",
      "tag @s remove sr_return_created",
      "function sr_mc:arena/begin_player",
    ]),
  );

  add(
    "data/sr_mc/function/arena/restart_existing.mcfunction",
    fn([
      "tag @s add sr_restarted",
      "scoreboard players set #arena_built sr_step 0",
      "execute at @n[type=minecraft:marker,tag=sr_arena_origin] run function sr_mc:arena/check_loaded",
      "execute unless score #arena_loaded sr_step matches 1 run return run function sr_mc:arena/build_failed",
      "execute at @e[type=minecraft:marker,tag=sr_arena_origin] run kill @e[tag=sr_arena_mob,distance=..24]",
      "execute at @e[type=minecraft:marker,tag=sr_arena_origin] run kill @e[type=minecraft:marker,tag=sr_arena_marker,distance=..24]",
      "execute at @n[type=minecraft:marker,tag=sr_arena_origin] run function sr_mc:arena/build",
      "execute unless score #arena_built sr_step matches 1 run return run function sr_mc:arena/build_failed",
      "function sr_mc:arena/begin_player",
    ]),
  );

  add(
    "data/sr_mc/function/arena/begin_player.mcfunction",
    fn([
      "scoreboard players set @s sr_in_arena 1",
      "scoreboard players set @s sr_reactions 0",
      "scoreboard players set @s sr_kills 0",
      "scoreboard players set @s sr_wave 1",
      "scoreboard players set @s sr_victory_cd 0",
      "data merge storage sr_mc:state {active_arena:1b}",
      "function sr_mc:kit/give_all",
      "effect give @s minecraft:instant_health 1 2 true",
      "effect give @s minecraft:saturation 1 5 true",
      "execute at @n[type=minecraft:marker,tag=sr_arena_origin] run tp @s ~-7 ~1 ~ -90 0",
      "playsound minecraft:entity.enderman.teleport player @s ~ ~ ~ 0.9 1.0",
      "execute at @n[type=minecraft:marker,tag=sr_arena_origin] run function sr_mc:arena/wave1",
    ]),
  );

  add(
    "data/sr_mc/function/arena/build.mcfunction",
    fn([
      "# Refuse modifying any block unless all 8 bounding corners are loaded",
      "scoreboard players set #arena_built sr_step 0",
      ...ARENA_CORNERS.map(
        ([x, y, z]) => `execute unless loaded ${rel(x)} ${rel(y)} ${rel(z)} run return 0`,
      ),
      "",
      ...ARENA_BUILD_COMMANDS,
      "",
      "# Verify player landing pad (~-7 ~ ~ is moss_block in west meadow) and headroom before teleporting",
      "execute if block ~-7 ~ ~ minecraft:moss_block if block ~-7 ~1 ~ #sr_mc:clear_air run scoreboard players set #arena_built sr_step 1",
    ]),
  );

  add(
    "data/sr_mc/function/arena/wave1.mcfunction",
    fn([
      "# Wave 1: Meadow Husks (instant wildfire satisfaction)",
      "execute as @a[scores={sr_in_arena=1..}] run scoreboard players set @s sr_wave 1",
      titleCmd(
        "@a[scores={sr_in_arena=1..}]",
        "title",
        { text: "霜焰斷橋 · 第 1 波", color: "gold", bold: true },
        band,
      ),
      titleCmd(
        "@a[scores={sr_in_arena=1..}]",
        "subtitle",
        { text: "試試烈焰點燃草叢，或荊棘＋烈焰引爆", color: "gray" },
        band,
      ),
      "playsound minecraft:block.note_block.pling player @a[scores={sr_in_arena=1..}] ~ ~ ~ 0.9 1.0",
      summonMobCmd(
        "minecraft:husk",
        "~4 ~1 ~-3",
        {
          customName: { text: "草野劫掠者", color: "yellow" },
          tags: ["sr_arena_mob", "sr_wave1"],
          persistenceRequired: true,
        },
        band,
      ),
      summonMobCmd(
        "minecraft:husk",
        "~4 ~1 ~3",
        {
          customName: { text: "草野劫掠者", color: "yellow" },
          tags: ["sr_arena_mob", "sr_wave1"],
          persistenceRequired: true,
        },
        band,
      ),
      summonMobCmd(
        "minecraft:husk",
        "~3 ~1 ~0",
        {
          customName: { text: "橋頭前鋒", color: "gold" },
          tags: ["sr_arena_mob", "sr_wave1"],
          persistenceRequired: true,
        },
        band,
      ),
      summonMobCmd(
        "minecraft:husk",
        "~5 ~1 ~2",
        {
          customName: { text: "草野劫掠者", color: "yellow" },
          tags: ["sr_arena_mob", "sr_wave1"],
          persistenceRequired: true,
        },
        band,
      ),
      "scoreboard players set #prev_mobs sr_step 4",
    ]),
  );

  add(
    "data/sr_mc/function/arena/wave2.mcfunction",
    fn([
      "# Wave 2: Elevated Skeleton Archers + River Husks",
      "execute as @a[scores={sr_in_arena=1..}] run scoreboard players set @s sr_wave 2",
      titleCmd(
        "@a[scores={sr_in_arena=1..}]",
        "title",
        { text: "第 2 波 · 高地齊射", color: "aqua", bold: true },
        band,
      ),
      titleCmd(
        "@a[scores={sr_in_arena=1..}]",
        "subtitle",
        { text: "築牆擋箭，或以寒霜冰封河道突擊高台", color: "gray" },
        band,
      ),
      "playsound minecraft:block.note_block.pling player @a[scores={sr_in_arena=1..}] ~ ~ ~ 0.9 1.25",
      summonMobCmd(
        "minecraft:skeleton",
        "~8 ~3 ~-4",
        {
          customName: { text: "高台射手", color: "aqua" },
          tags: ["sr_arena_mob", "sr_wave2"],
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
          tags: ["sr_arena_mob", "sr_wave2"],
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
          tags: ["sr_arena_mob", "sr_wave2"],
          persistenceRequired: true,
        },
        band,
      ),
      summonMobCmd(
        "minecraft:husk",
        "~3 ~1 ~5",
        {
          customName: { text: "渡河先鋒", color: "gold" },
          tags: ["sr_arena_mob", "sr_wave2"],
          persistenceRequired: true,
        },
        band,
      ),
      summonMobCmd(
        "minecraft:husk",
        "~4 ~1 ~0",
        {
          customName: { text: "碎橋重卒", color: "gold" },
          tags: ["sr_arena_mob", "sr_wave2"],
          persistenceRequired: true,
        },
        band,
      ),
      "scoreboard players set #prev_mobs sr_step 5",
    ]),
  );

  add(
    "data/sr_mc/function/arena/wave3.mcfunction",
    fn([
      "# Wave 3: Elite Shadow Stalker + Flame/Frost Vanguard",
      "execute as @a[scores={sr_in_arena=1..}] run scoreboard players set @s sr_wave 3",
      titleCmd(
        "@a[scores={sr_in_arena=1..}]",
        "title",
        { text: "第 3 波 · 暗影追獵者", color: "light_purple", bold: true },
        band,
      ),
      titleCmd(
        "@a[scores={sr_in_arena=1..}]",
        "subtitle",
        { text: "活用元素反應擊破精英與護衛", color: "gray" },
        band,
      ),
      "playsound minecraft:entity.wither.spawn hostile @a[scores={sr_in_arena=1..}] ~ ~ ~ 0.65 1.15",
      summonMobCmd(
        "minecraft:wither_skeleton",
        "~8 ~3 ~0",
        {
          customName: { text: "暗影追獵者", color: "light_purple", bold: true },
          tags: ["sr_arena_mob", "sr_wave3", "sr_boss"],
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
      "execute as @e[tag=sr_boss] run effect give @s minecraft:resistance 120 0 true",
      summonMobCmd(
        "minecraft:stray",
        "~7 ~3 ~-4",
        {
          customName: { text: "霜衛", color: "aqua" },
          tags: ["sr_arena_mob", "sr_wave3"],
          persistenceRequired: true,
          equipment: { mainhand: "minecraft:bow" },
        },
        band,
      ),
      summonMobCmd(
        "minecraft:stray",
        "~7 ~3 ~4",
        {
          customName: { text: "霜衛", color: "aqua" },
          tags: ["sr_arena_mob", "sr_wave3"],
          persistenceRequired: true,
          equipment: { mainhand: "minecraft:bow" },
        },
        band,
      ),
      summonMobCmd(
        "minecraft:husk",
        "~4 ~1 ~0",
        {
          customName: { text: "焰衛", color: "red" },
          tags: ["sr_arena_mob", "sr_wave3"],
          persistenceRequired: true,
          equipment: { mainhand: "minecraft:stone_sword" },
        },
        band,
      ),
      "scoreboard players set #prev_mobs sr_step 4",
    ]),
  );

  add(
    "data/sr_mc/function/arena/tick.mcfunction",
    fn([
      "execute store result score #curr_mobs sr_step if entity @e[tag=sr_arena_mob]",
      "execute if score #curr_mobs sr_step < #prev_mobs sr_step run function sr_mc:arena/on_mob_defeated",
      "execute if score #curr_mobs sr_step matches 0 if entity @a[scores={sr_in_arena=1..}] run function sr_mc:arena/wave_clear",
      "scoreboard players remove @a[scores={sr_in_arena=1..,sr_wave=4,sr_victory_cd=1..}] sr_victory_cd 1",
      "execute as @a[scores={sr_in_arena=1..,sr_wave=4,sr_victory_cd=0}] run function sr_mc:arena/finish_return",
    ]),
  );

  add(
    "data/sr_mc/function/arena/on_mob_defeated.mcfunction",
    fn([
      "scoreboard players operation #delta sr_step = #prev_mobs sr_step",
      "scoreboard players operation #delta sr_step -= #curr_mobs sr_step",
      "execute as @a[scores={sr_in_arena=1..}] run scoreboard players operation @s sr_kills += #delta sr_step",
      "scoreboard players operation #prev_mobs sr_step = #curr_mobs sr_step",
    ]),
  );

  add(
    "data/sr_mc/function/arena/wave_clear.mcfunction",
    fn([
      "execute if entity @a[scores={sr_in_arena=1..,sr_wave=1}] at @n[type=minecraft:marker,tag=sr_arena_origin] run return run function sr_mc:arena/wave2",
      "execute if entity @a[scores={sr_in_arena=1..,sr_wave=2}] at @n[type=minecraft:marker,tag=sr_arena_origin] run return run function sr_mc:arena/wave3",
      "execute if entity @a[scores={sr_in_arena=1..,sr_wave=3}] run return run function sr_mc:arena/victory",
    ]),
  );

  add(
    "data/sr_mc/function/arena/victory.mcfunction",
    fn([
      "execute unless entity @a[scores={sr_in_arena=1..,sr_wave=3}] run return 0",
      "execute as @a[scores={sr_in_arena=1..}] run scoreboard players set @s sr_wave 4",
      "execute as @a[scores={sr_in_arena=1..}] run scoreboard players set @s sr_victory_cd 100",
      "playsound minecraft:ui.toast.challenge_complete player @a[scores={sr_in_arena=1..}] ~ ~ ~ 1.0 1.0",
      "playsound minecraft:entity.player.levelup player @a[scores={sr_in_arena=1..}] ~ ~ ~ 0.9 1.1",
      titleCmd(
        "@a[scores={sr_in_arena=1..}]",
        "title",
        { text: "★ 制霸浮島戰場！", color: "gold", bold: true },
        band,
      ),
      titleCmd(
        "@a[scores={sr_in_arena=1..}]",
        "subtitle",
        { text: "5 秒後自動清除戰場並返回原位", color: "green" },
        band,
      ),
      ...victoryMessages("@a[scores={sr_in_arena=1..}]", band),
    ]),
  );

  add(
    "data/sr_mc/function/arena/finish_return.mcfunction",
    fn([
      "# Set sentinel -1 before calling leave to prevent tick spam if sr_return_pos is missing/unloaded",
      "scoreboard players set @s sr_victory_cd -1",
      "function sr_mc:arena/leave",
    ]),
  );

  add(
    "data/sr_mc/function/arena/cleanup_blocks.mcfunction",
    fn([
      "execute at @e[type=minecraft:marker,tag=sr_arena_origin] run kill @e[tag=sr_arena_mob,distance=..24]",
      "execute at @e[type=minecraft:marker,tag=sr_arena_origin] run kill @e[type=minecraft:marker,tag=sr_arena_marker,distance=..24]",
      "execute at @e[type=minecraft:marker,tag=sr_arena_origin] run fill ~-11 ~-4 ~-11 ~11 ~9 ~11 minecraft:air",
      "kill @e[type=minecraft:marker,tag=sr_arena_origin]",
    ]),
  );

  add(
    "data/sr_mc/function/arena/leave.mcfunction",
    fn([
      "# Refuse tearing down the arena if return anchor is unloaded/missing",
      "execute unless entity @e[type=minecraft:marker,tag=sr_return_pos] run return run function sr_mc:arena/return_missing",
      "function sr_mc:arena/cleanup_blocks",
      "execute at @n[type=minecraft:marker,tag=sr_return_pos] run tp @s ~ ~ ~",
      "kill @e[type=minecraft:marker,tag=sr_return_pos]",
      "scoreboard players set @s sr_in_arena 0",
      "scoreboard players set @s sr_wave 0",
      "scoreboard players set @s sr_victory_cd 0",
      "data merge storage sr_mc:state {active_arena:0b}",
      "playsound minecraft:entity.enderman.teleport player @s ~ ~ ~ 0.8 1.2",
      tellraw(
        "@s",
        {
          text: "已清除浮島戰場並返回原位置。隨時輸入 /trigger sr_play 可再次開戰！",
          color: "gray",
        },
        band,
      ),
    ]),
  );

  add(
    "data/sr_mc/function/arena/return_missing.mcfunction",
    fn([
      tellraw(
        "@s",
        {
          text: "⚠ 找不到返回錨點（可能尚未載入或已被移除），已保留浮島以免跌落。請確認區塊已載入後再試。",
          color: "yellow",
        },
        band,
      ),
    ]),
  );

  return files;
}
