import assert from "node:assert/strict";
import crypto from "node:crypto";
import { execFileSync } from "node:child_process";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import { fileURLToPath } from "node:url";
import { VERSION } from "../src/pack/editions.mjs";
import { readZipBuffer } from "./zip.mjs";

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const ROOT_DIR = path.resolve(__dirname, "..");
const DIST_DIR = path.join(ROOT_DIR, "dist");

const FORBIDDEN_PATTERNS = [
  /-----BEGIN [A-Z ]*PRIVATE KEY-----/,
  /\bsess(?:ion)_[a-zA-Z0-9_-]{8,}/,
  /\bgh[pousr]_[A-Za-z0-9_]{20,}\b/,
  /\b10\.\d{1,3}\.\d{1,3}\.\d{1,3}\b/,
  /\b192\.168\.\d{1,3}\.\d{1,3}\b/,
  /\b172\.(?:1[6-9]|2\d|3[01])\.\d{1,3}\.\d{1,3}\b/,
  /\bhoshi-(?:data|svc|admin|mail|identity|deploy|platform)\b/i,
];

function walkFiles(dir, result = []) {
  for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
    if (entry.name === ".gradle" || entry.name === "build" || entry.name === "run") continue;
    const full = path.join(dir, entry.name);
    if (entry.isDirectory()) {
      walkFiles(full, result);
    } else {
      result.push(full);
    }
  }
  return result;
}

const CLIENT_ONLY_CLASS_RE =
  /(?:^|\/)(?:ClientProxy|SrModGuiFactory|GuiShatteredBoard|ClientSetup1165|ShatteredBoardScreen)(?:\$[^/]*)?\.class$/;

function inspectBytecode(jarName, entries, expectSrg, requiredClass, requiredAnnotation) {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), "sr-mc-javap-"));
  try {
    let sawClass = false;
    let sawSrgRef = false;
    let sawRequiredClass = false;
    let sawAnnotation = false;
    let sawMiniBoard = false;
    let sawDisplayTest = false;
    let sawDistExecutor = false;
    let checkedClasses = 0;
    let commonSideChecked = 0;

    for (const [entryPath, buf] of entries.entries()) {
      if (!entryPath.endsWith(".class")) continue;
      sawClass = true;
      // Check JVM class file magic (0xCAFEBABE) and Java 8 major version (52).
      assert.equal(buf.readUInt32BE(0), 0xcafebabe, `Invalid class magic in ${jarName}:${entryPath}`);
      const major = buf.readUInt16BE(6);
      assert.equal(major, 52, `Expected Java 8 bytecode (major 52) in ${jarName}:${entryPath}, got ${major}`);

      if (entryPath === "com/hoshivel/srmc/core/MiniBoardGame.class") {
        sawMiniBoard = true;
      }

      const outPath = path.join(tmpDir, entryPath);
      fs.mkdirSync(path.dirname(outPath), { recursive: true });
      fs.writeFileSync(outPath, buf);
      const disasm = execFileSync("javap", ["-v", "-p", outPath], { encoding: "utf8" });

      // Strict side-safety check: non-client classes must NEVER reference client or LWJGL bytecode.
      if (!CLIENT_ONLY_CLASS_RE.test(entryPath)) {
        commonSideChecked += 1;
        for (const forbidden of [
          "net/minecraft/client/",
          "org/lwjgl/",
          "cpw/mods/fml/client/",
          "net/minecraftforge/fml/client/",
          "com/mojang/blaze3d/",
          "GuiShatteredBoard",
          "ShatteredBoardScreen",
        ]) {
          assert.equal(
            disasm.includes(forbidden),
            false,
            `Side-safety violation: non-client class ${jarName}:${entryPath} references ${forbidden}`,
          );
        }
      }

      if (/\b(?:func|field)_\d+_[a-zA-Z0-9_]+/.test(disasm)) {
        sawSrgRef = true;
      }
      if (requiredClass && entryPath === requiredClass) {
        sawRequiredClass = true;
        if (requiredAnnotation && disasm.includes(requiredAnnotation)) {
          sawAnnotation = true;
        }
        if (disasm.includes("DISPLAYTEST")) {
          sawDisplayTest = true;
        }
        if (disasm.includes("DistExecutor")) {
          sawDistExecutor = true;
        }
      }
      checkedClasses += 1;
    }

    assert.ok(sawClass && checkedClasses > 0, `No .class files found in ${jarName}`);
    assert.ok(sawMiniBoard, `Missing com/hoshivel/srmc/core/MiniBoardGame.class in ${jarName}`);
    if (expectSrg) {
      assert.ok(
        sawSrgRef,
        `Expected genuine SRG-reobfuscated func_/field_ references in ${jarName} (check reobfJar output)`,
      );
    }
    if (requiredClass) {
      assert.ok(sawRequiredClass, `Missing required class ${requiredClass} in ${jarName}`);
    }
    if (requiredAnnotation) {
      assert.ok(sawAnnotation, `Missing annotation ${requiredAnnotation} on ${requiredClass} in ${jarName}`);
    }
    if (requiredClass === "com/hoshivel/srmc/forge1165/SrMcForge1165Mod.class") {
      assert.ok(sawDisplayTest, `Missing DISPLAYTEST wiring in ${jarName}`);
      assert.ok(sawDistExecutor, `Missing DistExecutor safe client wiring in ${jarName}`);
    }
    return { checkedClasses, commonSideChecked };
  } finally {
    fs.rmSync(tmpDir, { recursive: true, force: true });
  }
}

function main() {
  const specs = [
    {
      filename: `sr-mc-${VERSION}-mc1.7.10-forge-mod.jar`,
      metaFile: "mcmod.info",
      expectSrg: true,
      requiredClass: "com/hoshivel/srmc/forge1710/SrMcMod.class",
      requiredAnnotation: "Lcpw/mods/fml/common/Mod;",
      expectDatapack: false,
    },
    {
      filename: `sr-mc-${VERSION}-mc1.12.2-forge-mod.jar`,
      metaFile: "mcmod.info",
      expectSrg: true,
      requiredClass: "com/hoshivel/srmc/forge1122/SrMcMod.class",
      requiredAnnotation: "Lnet/minecraftforge/fml/common/Mod;",
      expectDatapack: false,
    },
    {
      filename: `sr-mc-${VERSION}-mc1.16.5-forge-mod.jar`,
      metaFile: "META-INF/mods.toml",
      expectSrg: false,
      requiredClass: "com/hoshivel/srmc/forge1165/SrMcForge1165Mod.class",
      requiredAnnotation: "Lnet/minecraftforge/fml/common/Mod;",
      expectDatapack: true,
    },
  ];

  for (const spec of specs) {
    const fullPath = path.join(DIST_DIR, spec.filename);
    assert.ok(fs.existsSync(fullPath), `Missing JAR: ${spec.filename}`);
    const entries = readZipBuffer(fs.readFileSync(fullPath));
    assert.ok(entries.has("LICENSE"), `Missing LICENSE in ${spec.filename}`);
    assert.ok(entries.has("pack.png"), `Missing pack.png in ${spec.filename}`);
    assert.ok(entries.has(spec.metaFile), `Missing ${spec.metaFile} in ${spec.filename}`);

    if (spec.metaFile === "mcmod.info") {
      const info = JSON.parse(entries.get("mcmod.info").toString("utf8"));
      assert.ok(Array.isArray(info) && info[0]?.modid === "sr_mc", `Invalid mcmod.info in ${spec.filename}`);
      assert.equal(info[0].version, VERSION, `mcmod.info version mismatch in ${spec.filename}`);
      assert.ok(info[0].url?.includes("utm_medium=mod_about"), `mcmod.info missing mod_about UTM in ${spec.filename}`);
    } else {
      const toml = entries.get("META-INF/mods.toml").toString("utf8");
      assert.ok(toml.includes('modLoader="javafml"'), `1.16.5 Forge mods.toml must use javafml`);
      assert.ok(toml.includes('modId="sr_mc"'), `1.16.5 Forge mods.toml missing modId`);
      assert.ok(toml.includes(`version="${VERSION}"`), `1.16.5 Forge mods.toml version mismatch`);
      assert.ok(toml.includes("utm_medium=mod_about"), `1.16.5 Forge mods.toml missing mod_about UTM`);
    }

    if (spec.expectDatapack) {
      assert.ok(entries.has("pack.mcmeta"), `Missing pack.mcmeta in ${spec.filename}`);
      const mcmeta = JSON.parse(entries.get("pack.mcmeta").toString("utf8"));
      assert.equal(mcmeta.pack.pack_format, 6, `Expected pack_format 6 inside 1.16.5 Forge JAR`);
      assert.ok(entries.has("data/minecraft/tags/functions/load.json"));
      assert.ok(entries.has("data/minecraft/tags/functions/tick.json"));
      assert.ok(entries.has("data/sr_mc/functions/load.mcfunction"));
      assert.ok(entries.has("data/sr_mc/tags/entity_types/undead.json"));
    }

    const { checkedClasses, commonSideChecked } = inspectBytecode(
      spec.filename,
      entries,
      spec.expectSrg,
      spec.requiredClass,
      spec.requiredAnnotation,
    );
    console.log(
      `Verified ${spec.filename}: ${checkedClasses} Java 8 classes (${commonSideChecked} side-safe common, srg=${spec.expectSrg}, datapack=${spec.expectDatapack}).`,
    );
  }

  // Verify merged manifest.json and SHA256SUMS.txt integrity across all 25 artifacts.
  const manifestPath = path.join(DIST_DIR, "manifest.json");
  const sumsPath = path.join(DIST_DIR, "SHA256SUMS.txt");
  assert.ok(fs.existsSync(manifestPath), "Missing dist/manifest.json");
  assert.ok(fs.existsSync(sumsPath), "Missing dist/SHA256SUMS.txt");
  const manifest = JSON.parse(fs.readFileSync(manifestPath, "utf8"));
  assert.equal(manifest.artifacts.length, 25, `Expected 25 artifacts in dist/manifest.json, got ${manifest.artifacts.length}`);
  const sumsMap = new Map(
    fs
      .readFileSync(sumsPath, "utf8")
      .trim()
      .split(/\r?\n/)
      .filter(Boolean)
      .map((line) => {
        const [hash, file] = line.trim().split(/\s+/);
        return [file, hash];
      }),
  );
  assert.equal(sumsMap.size, 25, `Expected 25 entries in dist/SHA256SUMS.txt, got ${sumsMap.size}`);
  for (const spec of specs) {
    const buf = fs.readFileSync(path.join(DIST_DIR, spec.filename));
    const expectedHash = crypto.createHash("sha256").update(buf).digest("hex");
    assert.equal(sumsMap.get(spec.filename), expectedHash, `SHA256SUMS mismatch for ${spec.filename}`);
    const entry = manifest.artifacts.find((a) => a.filename === spec.filename);
    assert.ok(entry, `Manifest entry missing for ${spec.filename}`);
    assert.equal(entry.sha256, expectedHash, `Manifest SHA256 mismatch for ${spec.filename}`);
    assert.equal(entry.sizeBytes, buf.length, `Manifest size mismatch for ${spec.filename}`);
  }

  // Boundary scan across mods/ sources.
  const modFiles = walkFiles(path.join(ROOT_DIR, "mods"));
  for (const fullPath of modFiles) {
    if (fullPath.endsWith(".png") || fullPath.endsWith(".jar")) continue;
    const text = fs.readFileSync(fullPath, "utf8");
    for (const pattern of FORBIDDEN_PATTERNS) {
      assert.ok(!pattern.test(text), `Forbidden pattern ${pattern} matched in ${path.relative(ROOT_DIR, fullPath)}`);
    }
  }
  console.log(`Legacy JAR verification passed (${specs.length} compiled Forge JARs + ${manifest.artifacts.length} manifest entries + ${modFiles.length} source files).`);
}

main();
