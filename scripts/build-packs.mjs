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
    const loaders =
      target.kind === "datapack"
        ? ["vanilla", "realms", "paper", "spigot", "purpur", "folia"]
        : target.band.includeQuilt
          ? ["fabric", "quilt", "forge", "neoforge"]
          : ["fabric", "forge", "neoforge"];
    const packFormatRange =
      target.band.minFormat !== null && target.band.maxFormat !== null
        ? {
            min_format: target.band.minFormat,
            max_format: target.band.maxFormat,
          }
        : {
            pack_format: target.band.packFormat,
            supported_formats: target.band.supportedFormats,
          };
    const requiredDependencies =
      target.kind === "datapack"
        ? {}
        : target.band.includeQuilt
          ? {
              fabric: ["fabric-api"],
              quilt: ["quilted_fabric_api"],
              forge: [],
              neoforge: [],
            }
          : {
              fabric: ["fabric-api"],
              forge: [],
              neoforge: [],
            };

    artifacts.push({
      filename: target.filename,
      kind: target.kind,
      versionBand: target.band.id,
      minecraftVersions: target.band.label,
      syntax: target.band.syntax,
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
