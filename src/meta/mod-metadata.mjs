import {
  HOMEPAGE_URL,
  ISSUES_URL,
  MOD_ID,
  REPO_URL,
  VERSION,
} from "../pack/editions.mjs";

const SHORT_DESC =
  "Shattered Realms (碎界) — Zero-setup elemental terrain tactics with floating arena & 4 runes.";

export function buildPackMcmeta(band) {
  const description = `Shattered Realms (碎界) — Elemental Terrain Tactics (MC ${band.label})`;
  if (band.minFormat !== null && band.maxFormat !== null) {
    // MC 1.21.9+ strictly forbids pack_format and supported_formats when min/max >= 82.
    return JSON.stringify(
      {
        pack: {
          min_format: band.minFormat,
          max_format: band.maxFormat,
          description,
        },
      },
      null,
      2,
    ) + "\n";
  }

  return JSON.stringify(
    {
      pack: {
        pack_format: band.packFormat,
        supported_formats: band.supportedFormats,
        description,
      },
    },
    null,
    2,
  ) + "\n";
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
  return JSON.stringify(
    {
      schemaVersion: 1,
      id: MOD_ID,
      version: `${VERSION}+${band.id}`,
      name: "Shattered Realms (碎界)",
      description: SHORT_DESC,
      authors: ["Hoshivel"],
      contact: {
        homepage: HOMEPAGE_URL,
        sources: REPO_URL,
        issues: ISSUES_URL,
      },
      license: "Apache-2.0",
      icon: "pack.png",
      environment: "*",
      depends: {
        fabricloader: ">=0.15.0",
        "fabric-api": "*",
        minecraft: band.mcFabricRange,
      },
    },
    null,
    2,
  ) + "\n";
}

export function buildQuiltModJson(band) {
  return JSON.stringify(
    {
      schema_version: 1,
      quilt_loader: {
        group: "com.hoshivel",
        id: MOD_ID,
        version: `${VERSION}+${band.id}`,
        metadata: {
          name: "Shattered Realms (碎界)",
          description: SHORT_DESC,
          contributors: {
            Hoshivel: "Author",
          },
          contact: {
            homepage: HOMEPAGE_URL,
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
            versions: ">=0.26.0",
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
  ) + "\n";
}

export function buildForgeModsToml(band) {
  return [
    'modLoader="lowcodefml"',
    'loaderVersion="[47,)"',
    'license="Apache-2.0"',
    `issueTrackerURL="${ISSUES_URL}"`,
    "",
    "[[mods]]",
    `modId="${MOD_ID}"`,
    `version="${VERSION}"`,
    'displayName="Shattered Realms (碎界)"',
    `displayURL="${HOMEPAGE_URL}"`,
    'logoFile="pack.png"',
    'authors="Hoshivel"',
    `description='''${SHORT_DESC} (MC ${band.label})'''`,
    "",
    `[[dependencies.${MOD_ID}]]`,
    'modId="minecraft"',
    "mandatory=true",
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
    `displayURL="${HOMEPAGE_URL}"`,
    'logoFile="pack.png"',
    'authors="Hoshivel"',
    `description='''${SHORT_DESC} (MC ${band.label})'''`,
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
  files.push(
    { path: "META-INF/mods.toml", data: buildForgeModsToml(band) },
    { path: "META-INF/neoforge.mods.toml", data: buildNeoForgeModsToml(band) },
  );
  return files;
}
