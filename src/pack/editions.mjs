export const MOD_ID = "sr_mc";
export const VERSION = "0.1.0";
export const HOMEPAGE_URL = "https://sr.hoshivel.com/?utm_source=sr_mc";
export const DEMO_URL = "https://demo.sr.hoshivel.com/?utm_source=sr_mc";
export const REPO_URL = "https://github.com/Hoshivel/sr-mc";
export const ISSUES_URL = "https://github.com/Hoshivel/sr-mc/issues";

/**
 * Version bands map cleanly to Minecraft's breaking format changes:
 * - 1.21-1.21.4: pack_format 48..61, JSON text components, HandItems/ArmorItems, no item_model, Quilt QFAPI supported (1.21-1.21.1).
 * - 1.21.5-1.21.8: pack_format 71..81, SNBT text components, equipment map, item_model, NeoForge lowcodefml.
 * - 1.21.9-1.21.11: min_format/max_format (88..94) only, no pack_format/supported_formats, NeoForge drops lowcodefml requirement.
 * - 26.1-26.4: min_format/max_format (101..129) only, no pack_format/supported_formats, NeoForge drops lowcodefml requirement.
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
    includeQuilt: true,
    mcFabricRange: ">=1.21 <=1.21.4",
    mcQuiltRange: ">=1.21 <=1.21.1",
    mcForgeRange: "[1.21,1.21.5)",
    mcNeoForgeRange: "[1.21,1.21.5)",
    neoForgeUsesLowcode: true,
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
    includeQuilt: false,
    mcFabricRange: ">=1.21.5 <=1.21.8",
    mcQuiltRange: null,
    mcForgeRange: "[1.21.5,1.21.9)",
    mcNeoForgeRange: "[1.21.5,1.21.9)",
    neoForgeUsesLowcode: true,
  },
  {
    id: "mc1.21.9-1.21.11",
    label: "1.21.9–1.21.11",
    syntax: "snbt",
    hasItemModel: true,
    packFormat: null,
    supportedFormats: null,
    minFormat: 88,
    maxFormat: 94,
    includeQuilt: false,
    mcFabricRange: ">=1.21.9 <=1.21.11",
    mcQuiltRange: null,
    mcForgeRange: "[1.21.9,1.22)",
    mcNeoForgeRange: "[1.21.9,1.22)",
    neoForgeUsesLowcode: false,
  },
  {
    id: "mc26.1-26.4",
    label: "26.1–26.4",
    syntax: "snbt",
    hasItemModel: true,
    packFormat: null,
    supportedFormats: null,
    minFormat: 101,
    maxFormat: 129,
    includeQuilt: false,
    mcFabricRange: ">=26.1 <26.5",
    mcQuiltRange: null,
    mcForgeRange: "[26.1,26.5)",
    mcNeoForgeRange: "[26.1,26.5)",
    neoForgeUsesLowcode: false,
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
