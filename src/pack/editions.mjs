export const MOD_ID = "sr_mc";
export const VERSION = "0.1.0";
export const HOMEPAGE_URL = "https://sr.hoshivel.com/?utm_source=sr_mc";
export const DEMO_URL = "https://demo.sr.hoshivel.com/?utm_source=sr_mc";
export const REPO_URL = "https://github.com/Hoshivel/sr-mc";
export const ISSUES_URL = "https://github.com/Hoshivel/sr-mc/issues";

/**
 * Version bands map cleanly to Minecraft's breaking format changes:
 * - 1.21-1.21.4: pack_format 48..61, JSON text components, HandItems/ArmorItems, no item_model.
 * - 1.21.5-1.21.8: pack_format 71..81, SNBT text components, equipment map, item_model.
 * - 1.21.9-26.x: min_format/max_format (88..121) only, no pack_format/supported_formats.
 */
export const VERSION_BANDS = [
  {
    id: "mc1.21-1.21.4",
    label: "1.21–1.21.4",
    syntax: "json",
    hasItemModel: false,
    packFormat: 48,
    supportedFormats: [48, 61],
    minFormat: null,
    maxFormat: null,
    mcFabricRange: ">=1.21 <=1.21.4",
    mcForgeRange: "[1.21,1.21.5)",
    mcNeoForgeRange: "[1.21,1.21.5)",
  },
  {
    id: "mc1.21.5-1.21.8",
    label: "1.21.5–1.21.8",
    syntax: "snbt",
    hasItemModel: true,
    packFormat: 71,
    supportedFormats: [71, 81],
    minFormat: null,
    maxFormat: null,
    mcFabricRange: ">=1.21.5 <=1.21.8",
    mcForgeRange: "[1.21.5,1.21.9)",
    mcNeoForgeRange: "[1.21.5,1.21.9)",
  },
  {
    id: "mc1.21.9-26.x",
    label: "1.21.9–26.x",
    syntax: "snbt",
    hasItemModel: true,
    packFormat: null,
    supportedFormats: null,
    minFormat: 88,
    maxFormat: 121,
    mcFabricRange: ">=1.21.9 <27.0",
    mcForgeRange: "[1.21.9,27.0)",
    mcNeoForgeRange: "[1.21.9,27.0)",
  },
];

export const ARTIFACT_TARGETS = VERSION_BANDS.flatMap((band) => [
  {
    filename: `sr-mc-${VERSION}-${band.id}-datapack.zip`,
    kind: "datapack",
    band,
  },
  {
    filename: `sr-mc-${VERSION}-${band.id}-universal-mod.jar`,
    kind: "mod-jar",
    band,
  },
]);
