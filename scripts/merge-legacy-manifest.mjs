import crypto from "node:crypto";
import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";
import { VERSION } from "../src/pack/editions.mjs";

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const ROOT_DIR = path.resolve(__dirname, "..");
const DIST_DIR = path.join(ROOT_DIR, "dist");

const LEGACY_JARS = [
  {
    filename: `sr-mc-${VERSION}-mc1.7.10-forge-mod.jar`,
    kind: "legacy-forge-mod",
    versionBand: "mc1.7.10",
    minecraftVersions: "1.7.10",
    loaders: ["forge"],
    requiredDependencies: { forge: [] },
    javaVersion: 8,
    runtimeMode: "native-java-srg",
  },
  {
    filename: `sr-mc-${VERSION}-mc1.12.2-forge-mod.jar`,
    kind: "legacy-forge-mod",
    versionBand: "mc1.12.2",
    minecraftVersions: "1.12.2",
    loaders: ["forge", "cleanroom"],
    requiredDependencies: { forge: [] },
    javaVersion: 8,
    runtimeMode: "native-java-srg",
  },
  {
    filename: `sr-mc-${VERSION}-mc1.16.5-forge-mod.jar`,
    kind: "legacy-forge-mod",
    versionBand: "mc1.16.5",
    minecraftVersions: "1.16.5",
    loaders: ["forge"],
    requiredDependencies: { forge: [] },
    javaVersion: 8,
    runtimeMode: "java-wrapper-datapack",
  },
];

function sha256Hex(buffer) {
  return crypto.createHash("sha256").update(buffer).digest("hex");
}

function main() {
  const manifestPath = path.join(DIST_DIR, "manifest.json");
  const sumsPath = path.join(DIST_DIR, "SHA256SUMS.txt");

  const manifest = JSON.parse(fs.readFileSync(manifestPath, "utf8"));
  const baseArtifacts = manifest.artifacts.filter((a) => a.kind !== "legacy-forge-mod");

  const existingSums = fs
    .readFileSync(sumsPath, "utf8")
    .trim()
    .split(/\r?\n/)
    .filter(Boolean)
    .filter((line) => {
      const file = line.trim().split(/\s+/)[1];
      return !LEGACY_JARS.some((j) => j.filename === file);
    });

  const added = [];
  for (const jar of LEGACY_JARS) {
    const fullPath = path.join(DIST_DIR, jar.filename);
    if (!fs.existsSync(fullPath)) {
      throw new Error(`Missing compiled legacy JAR: ${fullPath}`);
    }
    const buf = fs.readFileSync(fullPath);
    const hash = sha256Hex(buf);
    existingSums.push(`${hash}  ${jar.filename}`);
    added.push({
      filename: jar.filename,
      kind: jar.kind,
      versionBand: jar.versionBand,
      minecraftVersions: jar.minecraftVersions,
      javaVersion: jar.javaVersion,
      runtimeMode: jar.runtimeMode,
      requiredDependencies: jar.requiredDependencies,
      sizeBytes: buf.length,
      sha256: hash,
      loaders: jar.loaders,
    });
  }

  manifest.artifacts = [...added, ...baseArtifacts];
  fs.writeFileSync(manifestPath, JSON.stringify(manifest, null, 2) + "\n", "utf8");
  fs.writeFileSync(sumsPath, existingSums.join("\n") + "\n", "utf8");
  console.log(`Merged ${added.length} compiled legacy Java JARs into dist/manifest.json and dist/SHA256SUMS.txt (${manifest.artifacts.length} total artifacts).`);
}

main();
