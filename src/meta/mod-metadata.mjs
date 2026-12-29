import {
  ABOUT_DEMO_URL,
  ABOUT_HOMEPAGE_URL,
  ISSUES_URL,
  MOD_ID,
  REPO_URL,
  SR_MINI_URL,
  SR_WALLPAPER_URL,
  VERSION,
} from "../pack/editions.mjs";

const SHORT_DESC =
  "Shattered Realms (碎界) — Zero-setup elemental terrain tactics with floating arena, 5 runes (incl. Rift knockback), wave blessings, and standalone Shattered Astrolabe board mini-game (Forge 1.7.10–1.16.5).";

const LONG_DESC = `${SHORT_DESC} Demo: ${ABOUT_DEMO_URL} | 2D Mini: ${SR_MINI_URL} | Wallpaper: ${SR_WALLPAPER_URL}`;

export function buildPackMcmeta(band) {
  const description = `Shattered Realms (碎界) — Elemental Terrain Tactics v${VERSION} (MC ${band.label})`;
  if (band.minFormat !== null && band.maxFormat !== null) {
    // MC 1.21.9+ strictly forbids pack_format and supported_formats when min/max >= 82.
    return (
      JSON.stringify(
        {
          pack: {
            min_format: band.minFormat,
            max_format: band.maxFormat,
            description,
          },
        },
        null,
        2,
      ) + "\n"
    );
  }

  if (band.supportedFormats !== null) {
    return (
      JSON.stringify(
        {
          pack: {
            pack_format: band.packFormat,
            supported_formats: band.supportedFormats,
            description,
          },
        },
        null,
        2,
      ) + "\n"
    );
  }

  // MC 1.16.5-1.20.1 pre-dates supported_formats (introduced in 1.20.2).
  return (
    JSON.stringify(
      {
        pack: {
          pack_format: band.packFormat,
          description,
        },
      },
      null,
      2,
    ) + "\n"
  );
}

export function buildManifestMf() {
  return [
    "Manifest-Version: 1.0",
    "Implementation-Title: Shattered Realms (sr-mc)",
    `Implementation-Version: ${VERSION}`,
    "Implementation-Vendor: Hoshivel",
    "Specification-Title: sr-mc",
    `Specification-Version: ${VERSION}`,
    "",
  ].join("\n");
}

export function buildFabricModJson(band) {
  return (
    JSON.stringify(
      {
        schemaVersion: 1,
        id: MOD_ID,
        version: `${VERSION}+${band.id}`,
        name: "Shattered Realms (碎界)",
        description: SHORT_DESC,
        authors: ["Hoshivel"],
        contact: {
          homepage: ABOUT_HOMEPAGE_URL,
          sources: REPO_URL,
          issues: ISSUES_URL,
        },
        license: "Apache-2.0",
        icon: "pack.png",
        environment: "*",
        depends: {
          fabricloader: band.fabricLoaderRange || ">=0.15.0",
          "fabric-api": "*",
          minecraft: band.mcFabricRange,
        },
        custom: {
          modmenu: {
            links: {
              "modmenu.homepage": ABOUT_HOMEPAGE_URL,
              "modmenu.issues": ISSUES_URL,
              Demo: ABOUT_DEMO_URL,
              "sr-mini": SR_MINI_URL,
              "sr-wallpaper": SR_WALLPAPER_URL,
            },
          },
        },
      },
      null,
      2,
    ) + "\n"
  );
}

export function buildQuiltModJson(band) {
  return (
    JSON.stringify(
      {
        schema_version: 1,
        quilt_loader: {
          group: "com.hoshivel",
          id: MOD_ID,
          version: `${VERSION}+${band.id}`,
          metadata: {
            name: "Shattered Realms (碎界)",
            description: LONG_DESC,
            contributors: {
              Hoshivel: "Author",
            },
            contact: {
              homepage: ABOUT_HOMEPAGE_URL,
              sources: REPO_URL,
              issues: ISSUES_URL,
            },
            license: "Apache-2.0",
            icon: "pack.png",
          },
          intermediate_mappings: "net.fabricmc:intermediary",
          depends: [
            {
              id: "quilt_loader",
              versions: band.quiltLoaderRange || ">=0.26.0",
            },
            {
              id: "quilted_fabric_api",
              versions: "*",
            },
            {
              id: "minecraft",
              versions: band.mcQuiltRange,
            },
          ],
        },
      },
      null,
      2,
    ) + "\n"
  );
}

export function buildForgeModsToml(band) {
  const depLines = band.forgeModsTomlDualNeoForge
    ? ["mandatory=true", 'type="required"']
    : ["mandatory=true"];
  return [
    'modLoader="lowcodefml"',
    `loaderVersion="${band.forgeLoaderRange || "[47,)"}"`,
    'license="Apache-2.0"',
    `issueTrackerURL="${ISSUES_URL}"`,
    "",
    "[[mods]]",
    `modId="${MOD_ID}"`,
    `version="${VERSION}"`,
    'displayName="Shattered Realms (碎界)"',
    `displayURL="${ABOUT_HOMEPAGE_URL}"`,
    'logoFile="pack.png"',
    'authors="Hoshivel"',
    `description='''${LONG_DESC} (MC ${band.label})'''`,
    "",
    `[[dependencies.${MOD_ID}]]`,
    'modId="minecraft"',
    ...depLines,
    `versionRange="${band.mcForgeRange}"`,
    'ordering="NONE"',
    'side="BOTH"',
    "",
  ].join("\n");
}

export function buildNeoForgeModsToml(band) {
  // NeoForge 1.21.9+ deprecates explicit modLoader="lowcodefml" for pure data-pack JARs.
  const header = band.neoForgeUsesLowcode
    ? ['modLoader="lowcodefml"', 'loaderVersion="[1,)"']
    : [];

  return [
    ...header,
    'license="Apache-2.0"',
    `issueTrackerURL="${ISSUES_URL}"`,
    "",
    "[[mods]]",
    `modId="${MOD_ID}"`,
    `version="${VERSION}"`,
    'displayName="Shattered Realms (碎界)"',
    `displayURL="${ABOUT_HOMEPAGE_URL}"`,
    'logoFile="pack.png"',
    'authors="Hoshivel"',
    `description='''${LONG_DESC} (MC ${band.label})'''`,
    "",
    `[[dependencies.${MOD_ID}]]`,
    'modId="minecraft"',
    'type="required"',
    `versionRange="${band.mcNeoForgeRange}"`,
    'ordering="NONE"',
    'side="BOTH"',
    "",
  ].join("\n");
}

export function buildUniversalModMetadataFiles(band) {
  const files = [
    { path: "META-INF/MANIFEST.MF", data: buildManifestMf() },
    { path: "fabric.mod.json", data: buildFabricModJson(band) },
  ];
  if (band.includeQuilt === true) {
    files.push({ path: "quilt.mod.json", data: buildQuiltModJson(band) });
  }
  if (band.includeForgeModsToml === true) {
    files.push({ path: "META-INF/mods.toml", data: buildForgeModsToml(band) });
  }
  if (band.includeNeoForgeModsToml === true) {
    files.push({ path: "META-INF/neoforge.mods.toml", data: buildNeoForgeModsToml(band) });
  }
  return files;
}
