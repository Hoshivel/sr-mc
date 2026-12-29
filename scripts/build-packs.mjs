import crypto from "node:crypto";
import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";
import { generatePackIconPng } from "../src/assets/icon.mjs";
import {
  buildPackMcmeta,
  buildUniversalModMetadataFiles,
} from "../src/meta/mod-metadata.mjs";
import { ARTIFACT_TARGETS, VERSION } from "../src/pack/editions.mjs";
import { buildDataPackFiles } from "../src/pack/functions.mjs";
import { buildZipBuffer } from "./zip.mjs";

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const ROOT_DIR = path.resolve(__dirname, "..");
const DIST_DIR = path.join(ROOT_DIR, "dist");

function sha256Hex(buffer) {
  return crypto.createHash("sha256").update(buffer).digest("hex");
}

export function buildArchiveBuffer(target, licenseBuf, iconPngBuf) {
  const entries = [
    { path: "pack.mcmeta", data: buildPackMcmeta(target.band) },
    { path: "pack.png", data: iconPngBuf },
    { path: "LICENSE", data: licenseBuf },
    ...buildDataPackFiles(target.band),
  ];

  if (target.kind === "mod-jar") {
    entries.push(...buildUniversalModMetadataFiles(target.band));
  }

  return buildZipBuffer(entries);
}

export function getExpectedLoaders(target) {
  if (target.kind === "datapack") {
    return ["vanilla", "realms", "paper", "spigot", "purpur", "folia"];
  }
  const loaders = ["fabric"];
  if (target.band.includeQuilt) loaders.push("quilt");
  if (target.band.includeForgeModsToml) loaders.push("forge");
  if (target.band.includeNeoForgeModsToml || target.band.forgeModsTomlCoversNeoForge) {
    loaders.push("neoforge");
  }
  return loaders;
}

export function getExpectedPackFormatRange(band) {
  if (band.minFormat !== null && band.maxFormat !== null) {
    return {
      min_format: band.minFormat,
      max_format: band.maxFormat,
    };
  }
  if (band.supportedFormats !== null) {
    return {
      pack_format: band.packFormat,
      supported_formats: band.supportedFormats,
    };
  }
  return {
    pack_format: band.packFormat,
  };
}

function main() {
  const licenseBuf = fs.readFileSync(path.join(ROOT_DIR, "LICENSE"));
  const iconPngBuf = generatePackIconPng();

  fs.rmSync(DIST_DIR, { recursive: true, force: true });
  fs.mkdirSync(DIST_DIR, { recursive: true });

  const sums = [];
  const artifacts = [];

  for (const target of ARTIFACT_TARGETS) {
    const buffer = buildArchiveBuffer(target, licenseBuf, iconPngBuf);
    const outPath = path.join(DIST_DIR, target.filename);
    fs.writeFileSync(outPath, buffer);

    const hash = sha256Hex(buffer);
    sums.push(`${hash}  ${target.filename}`);
    const loaders = getExpectedLoaders(target);
    const packFormatRange = getExpectedPackFormatRange(target.band);
    const requiredDependencies = {};
    if (target.kind === "mod-jar") {
      requiredDependencies.fabric = ["fabric-api"];
      if (target.band.includeQuilt) requiredDependencies.quilt = ["quilted_fabric_api"];
      if (target.band.includeForgeModsToml) requiredDependencies.forge = [];
      if (target.band.includeNeoForgeModsToml || target.band.forgeModsTomlCoversNeoForge) {
        requiredDependencies.neoforge = [];
      }
    }

    artifacts.push({
      filename: target.filename,
      kind: target.kind,
      versionBand: target.band.id,
      minecraftVersions: target.band.label,
      folderStyle: target.band.folderStyle,
      syntax: target.band.syntax,
      itemFormat: target.band.itemFormat,
      packFormatRange,
      requiredDependencies,
      sizeBytes: buffer.length,
      sha256: hash,
      loaders,
    });
  }

  fs.writeFileSync(path.join(DIST_DIR, "SHA256SUMS.txt"), sums.join("\n") + "\n", "utf8");
  fs.writeFileSync(
    path.join(DIST_DIR, "manifest.json"),
    JSON.stringify(
      {
        name: "sr-mc",
        version: VERSION,
        license: "Apache-2.0",
        artifacts,
      },
      null,
      2,
    ) + "\n",
    "utf8",
  );

  console.log(`Built ${artifacts.length} deterministic archives in dist/:`);
  for (const item of artifacts) {
    console.log(`  - ${item.filename} (${item.sizeBytes} bytes, sha256=${item.sha256.slice(0, 16)}...)`);
  }
}

const isDirectRun =
  process.argv[1] && path.resolve(process.argv[1]) === fileURLToPath(import.meta.url);
if (isDirectRun) {
  main();
}
