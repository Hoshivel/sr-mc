import assert from "node:assert/strict";
import crypto from "node:crypto";
import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";
import { generatePackIconPng } from "../src/assets/icon.mjs";
import { ARTIFACT_TARGETS, VERSION_BANDS } from "../src/pack/editions.mjs";
import {
  buildArchiveBuffer,
  getExpectedLoaders,
  getExpectedPackFormatRange,
} from "./build-packs.mjs";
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

function sha256Hex(buffer) {
  return crypto.createHash("sha256").update(buffer).digest("hex");
}

function checkBalancedDelimiters(line, context) {
  const stack = [];
  let quote = null;
  let escaped = false;

  for (let i = 0; i < line.length; i++) {
    const ch = line[i];
    if (escaped) {
      escaped = false;
      continue;
    }
    if (quote) {
      if (ch === "\\") {
        escaped = true;
      } else if (ch === quote) {
        quote = null;
      }
      continue;
    }
    if (ch === '"' || ch === "'") {
      quote = ch;
    } else if (ch === "{" || ch === "[") {
      stack.push(ch);
    } else if (ch === "}" || ch === "]") {
      const open = stack.pop();
      const ok = (open === "{" && ch === "}") || (open === "[" && ch === "]");
      assert.ok(ok, `Unbalanced delimiter '${ch}' at ${context}: ${line}`);
    }
  }

  assert.equal(quote, null, `Unclosed quote ${quote} at ${context}: ${line}`);
  assert.equal(stack.length, 0, `Unclosed delimiters [${stack.join("")}] at ${context}: ${line}`);
}

function validateTomlSanity(content, filename, requiredKeys) {
  const lines = content.split(/\r?\n/);
  let inTripleSingle = false;

  for (let idx = 0; idx < lines.length; idx++) {
    const line = lines[idx];
    const trimmed = line.trim();
    if (!inTripleSingle && (trimmed === "" || trimmed.startsWith("#"))) {
      continue;
    }
    if (inTripleSingle) {
      if (line.includes("'''")) {
        inTripleSingle = false;
      }
      continue;
    }
    if (trimmed.startsWith("[")) {
      assert.match(trimmed, /^\[{1,2}[A-Za-z0-9_.-]+\]{1,2}$/, `Invalid TOML section header in ${filename}:${idx + 1}: ${trimmed}`);
      continue;
    }
    assert.ok(trimmed.includes("="), `Expected key=value in ${filename}:${idx + 1}: ${trimmed}`);
    const eqIdx = trimmed.indexOf("=");
    const rhs = trimmed.slice(eqIdx + 1).trim();
    if (rhs.startsWith("'''")) {
      const rest = rhs.slice(3);
      if (!rest.includes("'''")) {
        inTripleSingle = true;
      }
      continue;
    }
    if (rhs.startsWith('"')) {
      assert.ok(rhs.endsWith('"') && rhs.length >= 2, `Unbalanced quotes in ${filename}:${idx + 1}: ${trimmed}`);
    }
  }
  assert.equal(inTripleSingle, false, `Unclosed triple-quoted string in ${filename}`);

  for (const key of requiredKeys) {
    assert.ok(
      new RegExp(`(^|\\n)${key}\\s*=`).test(content),
      `Missing required TOML key "${key}" in ${filename}`,
    );
  }
}

function validateNoForbiddenContent(text, label) {
  for (const pattern of FORBIDDEN_PATTERNS) {
    assert.ok(
      !pattern.test(text),
      `Forbidden internal pattern ${pattern} matched in ${label}`,
    );
  }
}

function walkSourceFiles(dir, result = []) {
  for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
    if (
      entry.name === ".git" ||
      entry.name === "dist" ||
      entry.name === "node_modules" ||
      entry.name === ".gradle" ||
      entry.name === "build" ||
      entry.name === "run"
    ) {
      continue;
    }
    const full = path.join(dir, entry.name);
    if (entry.isDirectory()) {
      walkSourceFiles(full, result);
    } else {
      result.push(full);
    }
  }
  return result;
}

function main() {
  let checks = 0;

  // 1. Validate dist manifest and SHA256SUMS.txt cover all 22 Node-built archives (11 bands x 2).
  const expectedCount = VERSION_BANDS.length * 2;
  assert.equal(VERSION_BANDS.length, 11, "Expected 11 version bands covering 1.16.5-26.4");
  const manifestPath = path.join(DIST_DIR, "manifest.json");
  const sumsPath = path.join(DIST_DIR, "SHA256SUMS.txt");
  const manifest = JSON.parse(fs.readFileSync(manifestPath, "utf8"));
  assert.equal(manifest.version, "0.3.0", `Expected manifest version 0.3.0, got ${manifest.version}`);
  const sumsLines = fs
    .readFileSync(sumsPath, "utf8")
    .trim()
    .split(/\r?\n/)
    .map((line) => {
      const [hash, file] = line.split(/\s+/);
      return { hash, file };
    });

  // Allow optional legacy Java JAR entries merged into manifest/SHA256SUMS later.
  const nodeManifestEntries = manifest.artifacts.filter((a) => a.kind === "datapack" || a.kind === "mod-jar");
  assert.equal(nodeManifestEntries.length, expectedCount, `Expected exactly ${expectedCount} Node artifacts in manifest.json`);
  assert.ok(sumsLines.length >= expectedCount, `Expected at least ${expectedCount} entries in SHA256SUMS.txt`);
  assert.equal(
    nodeManifestEntries.filter((a) => a.kind === "datapack").length,
    VERSION_BANDS.length,
    `Expected ${VERSION_BANDS.length} datapack .zip artifacts`,
  );
  assert.equal(
    nodeManifestEntries.filter((a) => a.kind === "mod-jar").length,
    VERSION_BANDS.length,
    `Expected ${VERSION_BANDS.length} mod .jar artifacts`,
  );
  checks += 5;

  const sumsMap = new Map(sumsLines.map((x) => [x.file, x.hash]));
  const manifestMap = new Map(manifest.artifacts.map((x) => [x.filename, x]));

  const licenseBuf = fs.readFileSync(path.join(ROOT_DIR, "LICENSE"));
  const iconPngBuf = generatePackIconPng();

  assert.deepEqual(
    iconPngBuf.subarray(0, 8),
    Buffer.from([137, 80, 78, 71, 13, 10, 26, 10]),
    "Invalid PNG signature for pack.png",
  );
  assert.equal(iconPngBuf.readUInt32BE(16), 64, "pack.png width must be 64");
  assert.equal(iconPngBuf.readUInt32BE(20), 64, "pack.png height must be 64");
  checks += 3;

  // 2. Determinism & deep per-era validation across all 22 archives.
  for (const target of ARTIFACT_TARGETS) {
    const band = target.band;
    const isPlural = band.folderStyle === "plural";
    const fnDir = isPlural ? "functions" : "function";
    const fnTagDir = isPlural ? "tags/functions" : "tags/function";
    const blockTagDir = isPlural ? "tags/blocks" : "tags/block";
    const entityTagDir = isPlural ? "tags/entity_types" : "tags/entity_type";
    const markerId = band.markerType === "armor_stand" ? "minecraft:armor_stand" : "minecraft:marker";
    const mossBlockId = band.blockEra === "legacy116" ? "minecraft:green_wool" : "minecraft:moss_block";
    const vineCarpetId = band.blockEra === "legacy116" ? "minecraft:green_carpet" : "minecraft:moss_carpet";

    const filePath = path.join(DIST_DIR, target.filename);
    const diskBuf = fs.readFileSync(filePath);
    assert.ok(diskBuf.length > 0, `Empty artifact: ${target.filename}`);

    const diskHash = sha256Hex(diskBuf);
    assert.equal(sumsMap.get(target.filename), diskHash, `SHA256SUMS mismatch for ${target.filename}`);
    const mEntry = manifestMap.get(target.filename);
    assert.ok(mEntry, `Manifest entry missing for ${target.filename}`);
    assert.equal(mEntry.sha256, diskHash, `Manifest SHA256 mismatch for ${target.filename}`);
    assert.equal(mEntry.sizeBytes, diskBuf.length, `Manifest size mismatch for ${target.filename}`);
    assert.deepEqual(mEntry.loaders, getExpectedLoaders(target), `Manifest loaders mismatch for ${target.filename}`);
    assert.deepEqual(
      mEntry.packFormatRange,
      getExpectedPackFormatRange(band),
      `Manifest packFormatRange mismatch for ${target.filename}`,
    );
    assert.ok(
      mEntry.requiredDependencies && typeof mEntry.requiredDependencies === "object",
      `Manifest requiredDependencies missing for ${target.filename}`,
    );

    const rebuiltBuf = buildArchiveBuffer(target, licenseBuf, iconPngBuf);
    assert.equal(
      sha256Hex(rebuiltBuf),
      diskHash,
      `Non-deterministic archive output for ${target.filename}`,
    );
    checks += 8;

    // 3. Parse archive via central directory and verify folder style strictness.
    const entries = readZipBuffer(diskBuf);
    assert.ok(entries.has("pack.mcmeta"), `pack.mcmeta missing in ${target.filename}`);
    assert.ok(entries.has("pack.png"), `pack.png missing in ${target.filename}`);
    assert.ok(entries.has("LICENSE"), `LICENSE missing in ${target.filename}`);
    assert.ok(entries.has(`data/minecraft/${fnTagDir}/load.json`), `load.json missing in ${target.filename}`);
    assert.ok(entries.has(`data/minecraft/${fnTagDir}/tick.json`), `tick.json missing in ${target.filename}`);
    assert.ok(entries.has(`data/sr_mc/${blockTagDir}/clear_air.json`), `clear_air.json missing in ${target.filename}`);

    for (const entryPath of entries.keys()) {
      if (isPlural) {
        assert.equal(entryPath.startsWith("data/sr_mc/function/"), false, `Plural band must not have singular function/ dir: ${entryPath}`);
        assert.equal(entryPath.startsWith("data/sr_mc/tags/block/"), false, `Plural band must not have singular tags/block/ dir: ${entryPath}`);
        assert.equal(entryPath.startsWith("data/minecraft/tags/function/"), false, `Plural band must not have singular tags/function/ dir: ${entryPath}`);
      } else {
        assert.equal(entryPath.startsWith("data/sr_mc/functions/"), false, `Singular band must not have plural functions/ dir: ${entryPath}`);
        assert.equal(entryPath.startsWith("data/sr_mc/tags/blocks/"), false, `Singular band must not have plural tags/blocks/ dir: ${entryPath}`);
        assert.equal(entryPath.startsWith("data/minecraft/tags/functions/"), false, `Singular band must not have plural tags/functions/ dir: ${entryPath}`);
      }
    }
    checks += 6;

    // 4. Validate pack.mcmeta version-band rules.
    const mcmeta = JSON.parse(entries.get("pack.mcmeta").toString("utf8"));
    assert.ok(mcmeta.pack, `pack.mcmeta missing "pack" object in ${target.filename}`);
    if (band.minFormat !== null && band.maxFormat !== null) {
      assert.equal(mcmeta.pack.min_format, band.minFormat, `min_format mismatch in ${target.filename}`);
      assert.equal(mcmeta.pack.max_format, band.maxFormat, `max_format mismatch in ${target.filename}`);
      assert.equal("pack_format" in mcmeta.pack, false, `1.21.9+ must NOT contain pack_format in ${target.filename}`);
      assert.equal("supported_formats" in mcmeta.pack, false, `1.21.9+ must NOT contain supported_formats in ${target.filename}`);
    } else if (band.supportedFormats !== null) {
      assert.equal(mcmeta.pack.pack_format, band.packFormat, `pack_format mismatch in ${target.filename}`);
      assert.deepEqual(mcmeta.pack.supported_formats, band.supportedFormats, `supported_formats mismatch in ${target.filename}`);
      assert.equal("min_format" in mcmeta.pack, false, `Must NOT contain min_format in ${target.filename}`);
      assert.equal("max_format" in mcmeta.pack, false, `Must NOT contain max_format in ${target.filename}`);
    } else {
      assert.equal(mcmeta.pack.pack_format, band.packFormat, `pack_format mismatch in ${target.filename}`);
      assert.equal("supported_formats" in mcmeta.pack, false, `Pre-1.20.2 must NOT contain supported_formats in ${target.filename}`);
      assert.equal("min_format" in mcmeta.pack, false, `Must NOT contain min_format in ${target.filename}`);
      assert.equal("max_format" in mcmeta.pack, false, `Must NOT contain max_format in ${target.filename}`);
    }
    checks += 4;

    // 5. Validate all JSON and TOML files inside the archive.
    for (const [entryPath, data] of entries.entries()) {
      if (entryPath.endsWith(".json")) {
        const text = data.toString("utf8");
        JSON.parse(text);
        validateNoForbiddenContent(text, `${target.filename}:${entryPath}`);
        checks += 1;
      } else if (entryPath.endsWith(".toml")) {
        const text = data.toString("utf8");
        const isNeoForgeModern =
          entryPath === "META-INF/neoforge.mods.toml" && !band.neoForgeUsesLowcode;
        const requiredKeys = isNeoForgeModern
          ? ["license", "modId", "version", "displayName"]
          : ["modLoader", "loaderVersion", "license", "modId", "version", "displayName"];
        validateTomlSanity(text, `${target.filename}:${entryPath}`, requiredKeys);
        validateNoForbiddenContent(text, `${target.filename}:${entryPath}`);
        checks += 1;
      } else if (entryPath.endsWith(".MF") || entryPath.endsWith(".mcfunction")) {
        validateNoForbiddenContent(data.toString("utf8"), `${target.filename}:${entryPath}`);
      }
    }

    // 6. Validate mod-jar loader metadata presence and scoping.
    if (target.kind === "mod-jar") {
      assert.ok(entries.has("META-INF/MANIFEST.MF"), `Missing MANIFEST.MF in ${target.filename}`);
      assert.ok(entries.has("fabric.mod.json"), `Missing fabric.mod.json in ${target.filename}`);
      const fabric = JSON.parse(entries.get("fabric.mod.json").toString("utf8"));
      assert.equal(fabric.id, "sr_mc");
      assert.equal(fabric.license, "Apache-2.0");
      assert.equal(fabric.depends.minecraft, band.mcFabricRange);
      assert.ok(fabric.version.startsWith("0.3.0+"), `Expected fabric version 0.3.0+ in ${target.filename}`);
      assert.ok(
        fabric.contact?.homepage?.includes("utm_medium=mod_about"),
        `Expected fabric contact.homepage to carry utm_medium=mod_about in ${target.filename}`,
      );
      const mmLinks = fabric.custom?.modmenu?.links;
      assert.ok(mmLinks, `Missing custom.modmenu.links in ${target.filename}`);
      assert.ok(mmLinks["modmenu.homepage"]?.includes("utm_medium=mod_about"));
      assert.equal(mmLinks["modmenu.issues"], "https://github.com/Hoshivel/sr-mc/issues");
      assert.ok(mmLinks.Demo?.includes("utm_medium=mod_about"));
      assert.equal(mmLinks["sr-mini"], "https://github.com/Hoshivel/sr-mini");
      assert.equal(mmLinks["sr-wallpaper"], "https://github.com/Hoshivel/sr-wallpaper");

      assert.equal(
        entries.has("quilt.mod.json"),
        band.includeQuilt,
        `quilt.mod.json presence mismatch in ${target.filename}`,
      );
      if (band.includeQuilt) {
        const quilt = JSON.parse(entries.get("quilt.mod.json").toString("utf8"));
        assert.equal(quilt.quilt_loader.id, "sr_mc");
        assert.ok(quilt.quilt_loader.metadata?.contact?.homepage?.includes("utm_medium=mod_about"));
        const quiltMcDep = quilt.quilt_loader.depends.find((d) => d.id === "minecraft");
        assert.ok(quiltMcDep, `Missing minecraft dep in quilt.mod.json for ${target.filename}`);
        assert.equal(quiltMcDep.versions, band.mcQuiltRange);
      }

      assert.equal(
        entries.has("META-INF/mods.toml"),
        band.includeForgeModsToml,
        `META-INF/mods.toml presence mismatch in ${target.filename}`,
      );
      if (band.includeForgeModsToml) {
        const forgeToml = entries.get("META-INF/mods.toml").toString("utf8");
        assert.ok(forgeToml.includes('modLoader="lowcodefml"'));
        assert.ok(
          forgeToml.includes(`loaderVersion="${band.forgeLoaderRange}"`),
          `Forge loaderVersion mismatch in ${target.filename}`,
        );
        if (band.forgeModsTomlDualNeoForge) {
          assert.ok(
            forgeToml.includes("mandatory=true") && forgeToml.includes('type="required"'),
            `1.20.3-1.20.4 mods.toml must declare both mandatory=true and type="required"`,
          );
        }
      }

      assert.equal(
        entries.has("META-INF/neoforge.mods.toml"),
        band.includeNeoForgeModsToml,
        `META-INF/neoforge.mods.toml presence mismatch in ${target.filename}`,
      );
      if (band.includeNeoForgeModsToml) {
        const neoToml = entries.get("META-INF/neoforge.mods.toml").toString("utf8");
        if (band.neoForgeUsesLowcode) {
          assert.ok(
            neoToml.includes('modLoader="lowcodefml"') && neoToml.includes('loaderVersion="[1,)"'),
            `NeoForge must declare lowcodefml in ${target.filename}`,
          );
        } else {
          assert.equal(neoToml.includes("lowcodefml"), false, `NeoForge 1.21.9+ must omit lowcodefml in ${target.filename}`);
          assert.equal(/^\s*modLoader\s*=/m.test(neoToml), false, `NeoForge 1.21.9+ must omit modLoader in ${target.filename}`);
          assert.equal(/^\s*loaderVersion\s*=/m.test(neoToml), false, `NeoForge 1.21.9+ must omit loaderVersion in ${target.filename}`);
        }
      }
      checks += 8;
    }

    // 7. Strict .mcfunction validation across all eras.
    const fnRegex = new RegExp(`^data/sr_mc/${fnDir}/(.+)\\.mcfunction$`);
    const functionFiles = new Set();
    for (const entryPath of entries.keys()) {
      const m = fnRegex.exec(entryPath);
      if (m) functionFiles.add(m[1]);
    }
    assert.ok(functionFiles.has("load"), `Missing load.mcfunction in ${target.filename}`);
    assert.ok(functionFiles.has("tick"), `Missing tick.mcfunction in ${target.filename}`);

    const getFn = (name) => entries.get(`data/sr_mc/${fnDir}/${name}.mcfunction`).toString("utf8");
    const loadText = getFn("load");
    const declaredObjectives = new Set();
    for (const line of loadText.split(/\r?\n/)) {
      const m = /^scoreboard objectives add (\S+)\s+/.exec(line.trim());
      if (m) declaredObjectives.add(m[1]);
    }
    assert.ok(declaredObjectives.size >= 15, `Expected >= 15 scoreboard objectives in ${target.filename}`);

    for (const [entryPath, data] of entries.entries()) {
      if (!entryPath.endsWith(".mcfunction")) continue;
      const lines = data.toString("utf8").split(/\r?\n/);
      for (let i = 0; i < lines.length; i++) {
        const rawLine = lines[i];
        const line = rawLine.trim();
        if (line === "" || line.startsWith("#")) continue;

        const ctx = `${target.filename}:${entryPath}:${i + 1}`;
        assert.ok(!line.startsWith("/"), `Leading slash forbidden at ${ctx}: ${line}`);
        assert.ok(!/\bgamerule\b/i.test(line), `gamerule command forbidden at ${ctx}: ${line}`);
        checkBalancedDelimiters(line, ctx);

        // Text component & equipment syntax strictness.
        if (band.syntax === "json") {
          assert.ok(!/\bclick_event\b/.test(line), `click_event forbidden in JSON era at ${ctx}`);
          assert.ok(!/\bhover_event\b/.test(line), `hover_event forbidden in JSON era at ${ctx}`);
          assert.ok(!/item_model/.test(line), `item_model forbidden in JSON era at ${ctx}`);
          assert.ok(!/wind_charge/.test(line), `wind_charge forbidden in pre-1.21.5 era at ${ctx}`);
          assert.ok(!/\bequipment:\{/.test(line), `equipment map forbidden in JSON era at ${ctx}`);
        } else {
          assert.ok(!/\bclickEvent\b/.test(line), `clickEvent forbidden in SNBT era at ${ctx}`);
          assert.ok(!/\bhoverEvent\b/.test(line), `hoverEvent forbidden in SNBT era at ${ctx}`);
          assert.ok(!/\bHandItems:/.test(line), `HandItems forbidden in SNBT era at ${ctx}`);
          assert.ok(!/\bArmorItems:/.test(line), `ArmorItems forbidden in SNBT era at ${ctx}`);
        }

        // Item format strictness (NBT vs data components).
        if (band.itemFormat === "nbt") {
          assert.ok(!/\bif items\b/.test(line), `if items forbidden pre-1.20.5 at ${ctx}`);
          assert.ok(!/minecraft:custom_data/.test(line), `custom_data forbidden pre-1.20.5 at ${ctx}`);
          assert.ok(!/enchantment_glint_override/.test(line), `enchantment_glint_override forbidden pre-1.20.5 at ${ctx}`);
          if (line.includes("HandItems:") || line.includes("ArmorItems:")) {
            assert.ok(!/count:1\b/.test(line), `lowercase count:1 forbidden pre-1.20.5 at ${ctx}`);
          }
        } else {
          if (line.includes("HandItems:") || line.includes("ArmorItems:")) {
            assert.ok(!/Count:1b\b/.test(line), `Count:1b forbidden in 1.20.5+ at ${ctx}`);
          }
        }

        // Nearest selector (@n added in 1.21).
        if (!band.hasNearestSelector) {
          assert.ok(!/@n\[/.test(line), `@n selector forbidden pre-1.21 at ${ctx}`);
        }

        // /return and /return run forbidden pre-1.20.3.
        if (band.returnMode === "none") {
          assert.ok(!/\breturn\s+(?:run|\d)/.test(line), `/return forbidden pre-1.20.3 at ${ctx}: ${line}`);
        }

        // /damage and execute if/unless loaded forbidden pre-1.19.4.
        if (!band.hasDamageCmd) {
          assert.ok(!/^damage\s+/.test(line) && !/\brun\s+damage\s+/.test(line), `/damage forbidden pre-1.19.4 at ${ctx}: ${line}`);
        }
        if (!band.hasIfLoaded) {
          assert.ok(!/\b(?:if|unless)\s+loaded\b/.test(line), `execute if/unless loaded forbidden pre-1.19.4 at ${ctx}: ${line}`);
        }

        // Grass rename (1.20.3: grass -> short_grass).
        if (band.grassBlock === "minecraft:grass") {
          assert.ok(!/minecraft:short_grass\b/.test(line), `short_grass forbidden pre-1.20.3 at ${ctx}`);
        } else {
          assert.ok(!/minecraft:grass(?![_a-z])/.test(line), `legacy minecraft:grass forbidden in 1.20.3+ at ${ctx}`);
        }

        // 1.16.5 forbidden modern entities/blocks/particles/sounds.
        if (band.blockEra === "legacy116") {
          for (const forbidden of [
            "minecraft:marker",
            "minecraft:moss_block",
            "minecraft:moss_carpet",
            "minecraft:snowflake",
            "minecraft:small_flame",
            "minecraft:spore_blossom_air",
            "minecraft:entity.player.hurt_freeze",
            "minecraft:block.moss.place",
          ]) {
            assert.ok(!line.includes(forbidden), `${forbidden} forbidden in 1.16.5 at ${ctx}`);
          }
        }

        // Verify all `function sr_mc:<path>` references exist inside the same archive.
        for (const fnMatch of line.matchAll(/\bfunction\s+sr_mc:([a-z0-9_/]+)/g)) {
          assert.ok(
            functionFiles.has(fnMatch[1]),
            `Unresolved function reference sr_mc:${fnMatch[1]} at ${ctx}`,
          );
        }

        // Verify scoreboard objectives used exist in load.mcfunction.
        for (const sbMatch of line.matchAll(/scoreboard players (?:add|set|remove|enable|get|reset)\s+\S+\s+(\S+)/g)) {
          assert.ok(declaredObjectives.has(sbMatch[1]), `Undeclared scoreboard objective "${sbMatch[1]}" at ${ctx}`);
        }
        for (const opMatch of line.matchAll(/scoreboard players operation\s+\S+\s+(\S+)\s+\S+\s+\S+\s+(\S+)/g)) {
          assert.ok(declaredObjectives.has(opMatch[1]), `Undeclared scoreboard objective "${opMatch[1]}" at ${ctx}`);
          assert.ok(declaredObjectives.has(opMatch[2]), `Undeclared scoreboard objective "${opMatch[2]}" at ${ctx}`);
        }
        for (const scMatch of line.matchAll(/scores=\{([^}]+)\}/g)) {
          for (const pair of scMatch[1].split(",")) {
            const obj = pair.split("=")[0].trim();
            assert.ok(declaredObjectives.has(obj), `Undeclared selector scoreboard objective "${obj}" at ${ctx}`);
          }
        }
        for (const ifScMatch of line.matchAll(/\bscore\s+\S+\s+(\S+)\s+(?:matches|=|<|<=|>|>=)/g)) {
          assert.ok(declaredObjectives.has(ifScMatch[1]), `Undeclared execute-score objective "${ifScMatch[1]}" at ${ctx}`);
        }
        for (const jsonScMatch of line.matchAll(/score:\{name:"[^"]+",objective:"([^"]+)"\}/g)) {
          assert.ok(declaredObjectives.has(jsonScMatch[1]), `Undeclared SNBT score objective "${jsonScMatch[1]}" at ${ctx}`);
        }
        for (const jsonScMatch of line.matchAll(/"score":\{"name":"[^"]+","objective":"([^"]+)"\}/g)) {
          assert.ok(declaredObjectives.has(jsonScMatch[1]), `Undeclared JSON score objective "${jsonScMatch[1]}" at ${ctx}`);
        }
        checks += 1;
      }
    }

    // 7b. Targeted gameplay & safety regression checks across all 11 bands.
    if (!band.hasDamageCmd) {
      assert.ok(entries.has(`data/sr_mc/${entityTagDir}/undead.json`), `Missing undead.json tag in ${target.filename}`);
      assert.ok(functionFiles.has("combat/deal_light"), `Missing combat/deal_light in ${target.filename}`);
      assert.ok(functionFiles.has("combat/deal_heavy"), `Missing combat/deal_heavy in ${target.filename}`);
      const lightFn = getFn("combat/deal_light");
      assert.ok(
        lightFn.includes("instant_health 1 0 true") && lightFn.includes("instant_damage 1 0 true"),
        `combat/deal_light must handle undead inversion in ${target.filename}`,
      );
    }

    // (a) Open-world wildfire spread timer & guard.
    const spawnOpen = getFn("runes/flame/spawn_fire_open");
    const openTimerMatch = /scoreboard players set @s sr_timer (\d+)/.exec(spawnOpen);
    assert.ok(openTimerMatch && Number(openTimerMatch[1]) >= 85, `spawn_fire_open sr_timer must be >= 85 in ${target.filename}`);
    const tickMarker = getFn("world/tick_marker");
    assert.ok(
      tickMarker.includes("tag=!sr_spread_done,scores={sr_timer=..84}"),
      `tick_marker must guard spread_ring with tag=!sr_spread_done and sr_timer=..84 in ${target.filename}`,
    );

    // (b) Continuous fire burn must not pin sr_burn at 40.
    assert.ok(!tickMarker.includes("scoreboard players set @s sr_burn 40"));
    const fireTouch = getFn("world/fire_touch");
    assert.ok(fireTouch.includes("unless score @s sr_burn matches 21.. run scoreboard players set @s sr_burn 40"));

    // (c) 100% of flammable_terrain.json blocks tagged on ignite/spread and restored on expire/extinguish.
    const flammableTag = JSON.parse(entries.get(`data/sr_mc/${blockTagDir}/flammable_terrain.json`).toString("utf8"));
    assert.equal(flammableTag.values.includes(band.grassBlock), true, `flammable_terrain missing ${band.grassBlock}`);
    assert.equal(flammableTag.values.includes(mossBlockId), true, `flammable_terrain missing ${mossBlockId}`);
    assert.equal(flammableTag.values.includes(vineCarpetId), true, `flammable_terrain missing ${vineCarpetId}`);
    const spawnSafe = getFn("runes/flame/spawn_fire_safe");
    const spreadChild =
      band.returnMode === "return_run"
        ? getFn("runes/flame/spread_child")
        : getFn("runes/flame/spread_child_spawn");
    const restoreFire =
      band.returnMode === "return_run"
        ? getFn("world/restore_fire_block")
        : getFn("world/restore_fire_block_do");
    const expireFire = getFn("world/expire_fire");
    const steamFromFire = getFn("reactions/steam_from_fire");
    assert.ok(expireFire.includes("function sr_mc:world/restore_fire_block"));
    assert.ok(steamFromFire.includes("function sr_mc:world/restore_fire_block"));
    for (const blockId of flammableTag.values) {
      const shortName = blockId.replace(/^minecraft:/, "");
      const tagName = `sr_was_${shortName}`;
      assert.ok(spawnSafe.includes(`if block ~ ~ ~ ${blockId} `) && spawnSafe.includes(`add ${tagName}`));
      assert.ok(spreadChild.includes(`if block ~ ~ ~ ${blockId} `) && spreadChild.includes(`add ${tagName}`));
      assert.ok(restoreFire.includes(`tag=${tagName}] run setblock ~ ~ ~ ${blockId}`));
    }

    // (d) Exclude non-living entities from tick burn/status and marker aura selectors.
    const tickFn = getFn("tick");
    const requiredExclusions =
      band.markerType === "armor_stand"
        ? ["type=!minecraft:armor_stand", "type=!minecraft:item", "type=!minecraft:experience_orb", "type=!minecraft:arrow", "type=!minecraft:spectral_arrow"]
        : ["type=!minecraft:marker", "type=!minecraft:armor_stand", "type=!minecraft:item", "type=!minecraft:experience_orb", "type=!minecraft:arrow", "type=!minecraft:spectral_arrow"];
    for (const excluded of requiredExclusions) {
      for (const line of tickFn.split(/\r?\n/)) {
        if (line.includes("status/tick_burn") || line.includes("status/tick_frost") || line.includes("status/tick_vine")) {
          assert.ok(line.includes(excluded), `Missing ${excluded} in tick selector: ${line}`);
        }
      }
      for (const line of tickMarker.split(/\r?\n/)) {
        if (line.includes("world/fire_touch") || line.includes("world/vine_touch") || (line.includes("sr_steam_tile") && line.includes("slowness"))) {
          assert.ok(line.includes(excluded), `Missing ${excluded} in tick_marker selector: ${line}`);
        }
      }
    }

    // (e) Non-overlapping y_rotation angle sectors in wall/impact.mcfunction.
    const wallImpact = getFn("runes/wall/impact");
    const angleRanges = [...wallImpact.matchAll(/y_rotation=(-?\d+(?:\.\d+)?)\.\.(-?\d+(?:\.\d+)?)/g)].map(
      (m) => [Number(m[1]), Number(m[2])],
    );
    assert.equal(angleRanges.length, 5);
    for (let a = 0; a < angleRanges.length; a++) {
      for (let b = a + 1; b < angleRanges.length; b++) {
        const [a0, a1] = angleRanges[a];
        const [b0, b1] = angleRanges[b];
        assert.equal(Math.max(a0, b0) <= Math.min(a1, b1), false);
      }
    }

    // (f) Arena overwrite guard, sky clearance check, and return anchor safety.
    const tryStart = getFn("arena/try_start");
    const tryStartNew = band.returnMode === "return_run" ? tryStart : getFn("arena/try_start_sky");
    assert.ok(tryStart.includes("sr_mc:arena/busy") || getFn("arena/try_start_busy").includes("sr_mc:arena/busy"));
    assert.ok(tryStartNew.includes("sr_mc:arena/check_sky"));
    const leaveFn = getFn("arena/leave");
    assert.ok(
      leaveFn.includes("sr_return_pos") && leaveFn.includes("sr_mc:arena/return_missing") ||
        (leaveFn.includes("sr_return_pos") && leaveFn.includes("sr_mc:arena/leave_return_missing") && getFn("arena/leave_return_missing").includes("sr_mc:arena/return_missing")) ||
        (leaveFn.includes("sr_return_pos") && leaveFn.includes("sr_mc:arena/leave_missing") && getFn("arena/leave_missing").includes("sr_mc:arena/return_missing")),
      `arena/leave must refuse teardown if owner's sr_return_pos is missing in ${target.filename}`,
    );

    // (g) Safe-mode persistence wired across frost, wall, vine, and steam.
    for (const fnName of [
      "runes/frost/freeze_blue",
      "runes/frost/freeze_packed",
      "runes/wall/place_in_air",
      "runes/wall/place_in_water",
      "runes/vine/spawn_tile",
      "reactions/steam_from_water",
    ]) {
      assert.ok(getFn(fnName).includes("tag=sr_safe_mode"), `${fnName} must check sr_safe_mode in ${target.filename}`);
    }

    // (h) Reload welcome banner guard.
    assert.ok(loadText.includes("tag=sr_welcomed") && loadText.includes("tag=!sr_welcomed"));

    // (i) Relative-only coordinates in ALL arena/*.mcfunction fill/setblock commands + 4-origin simulation.
    const parseRelCoord = (token, context) => {
      assert.match(token, /^~(-?\d+)?$/, `Non-relative coordinate "${token}" at ${context}`);
      return token === "~" ? 0 : Number(token.slice(1));
    };
    const buildFnName = band.hasIfLoaded && band.returnMode === "return_run" ? "arena/build" : "arena/build_do";
    const buildFn = getFn(buildFnName);
    const arenaBuildCmds = [];
    const arenaCleanupCmds = [];
    const arenaRegex = new RegExp(`^data/sr_mc/${fnDir}/arena/.+\\.mcfunction$`);
    for (const [entryPath, data] of entries.entries()) {
      if (!arenaRegex.test(entryPath)) continue;
      const text = data.toString("utf8");
      for (const [idx, raw] of text.split(/\r?\n/).entries()) {
        const line = raw.trim();
        if (line === "" || line.startsWith("#")) continue;
        const ctx = `${target.filename}:${entryPath}:${idx + 1}`;
        const m = /(?:^|\brun\s+)(fill|setblock)\s+(\S+)\s+(\S+)\s+(\S+)(?:\s+(\S+)\s+(\S+)\s+(\S+))?\s+(\S+)/.exec(line);
        if (!m) continue;
        const isBuild = entryPath.endsWith(`/arena/${buildFnName.split("/")[1]}.mcfunction`);
        const isClean = entryPath.endsWith("/arena/cleanup_blocks.mcfunction");
        if (m[1] === "fill") {
          const cmd = {
            kind: "fill",
            x1: parseRelCoord(m[2], ctx),
            y1: parseRelCoord(m[3], ctx),
            z1: parseRelCoord(m[4], ctx),
            x2: parseRelCoord(m[5], ctx),
            y2: parseRelCoord(m[6], ctx),
            z2: parseRelCoord(m[7], ctx),
            block: m[8],
          };
          if (isBuild) arenaBuildCmds.push(cmd);
          if (isClean) arenaCleanupCmds.push(cmd);
        } else {
          const cmd = {
            kind: "setblock",
            x1: parseRelCoord(m[2], ctx),
            y1: parseRelCoord(m[3], ctx),
            z1: parseRelCoord(m[4], ctx),
            block: m[5],
          };
          if (isBuild) arenaBuildCmds.push(cmd);
          if (isClean) arenaCleanupCmds.push(cmd);
        }
      }
    }
    assert.equal(arenaBuildCmds.length, 59, `Expected 59 fill/setblock commands in ${buildFnName} for ${target.filename}`);
    assert.equal(arenaCleanupCmds.length, 1);

    const clearAirTag = JSON.parse(entries.get(`data/sr_mc/${blockTagDir}/clear_air.json`).toString("utf8"));
    const clearAirSet = new Set(clearAirTag.values);
    assert.ok(clearAirSet.has("minecraft:air") && clearAirSet.has("minecraft:cave_air") && !clearAirSet.has("minecraft:void_air"));

    const simOrigins = [
      [100, 64, 100],
      [-240, 72, -180],
      [0, 100, 0],
      [0, -24, 0],
    ];
    for (let oi = 0; oi < simOrigins.length; oi++) {
      const [sx, sy, sz] = simOrigins[oi];
      const cx = Math.floor(sx);
      const cy = Math.floor(sy) + 24;
      const cz = Math.floor(sz);
      let touchedZero = false;
      const world = new Map();
      const checkAndSet = (x, y, z, block) => {
        assert.ok(x >= cx - 11 && x <= cx + 11);
        assert.ok(y >= cy - 4 && y <= cy + 9);
        assert.ok(z >= cz - 11 && z <= cz + 11);
        if (x === 0 && y === 0 && z === 0) touchedZero = true;
        world.set(`${x},${y},${z}`, block);
      };
      for (const cmd of arenaBuildCmds) {
        if (cmd.kind === "fill") {
          for (let x = Math.min(cmd.x1, cmd.x2); x <= Math.max(cmd.x1, cmd.x2); x++) {
            for (let y = Math.min(cmd.y1, cmd.y2); y <= Math.max(cmd.y1, cmd.y2); y++) {
              for (let z = Math.min(cmd.z1, cmd.z2); z <= Math.max(cmd.z1, cmd.z2); z++) {
                checkAndSet(cx + x, cy + y, cz + z, cmd.block);
              }
            }
          }
        } else {
          checkAndSet(cx + cmd.x1, cy + cmd.y1, cz + cmd.z1, cmd.block);
        }
      }
      if (oi < 3) assert.equal(touchedZero, false, `Origin (${sx},${sy},${sz}) must never touch (0,0,0)`);
      const padMatch = /execute if block ~-7 ~ ~ (\S+) if block ~-7 ~1 ~ #sr_mc:clear_air run scoreboard players set #arena_built sr_step 1/.exec(buildFn);
      assert.ok(padMatch);
      assert.equal(world.get(`${cx - 7},${cy},${cz}`), padMatch[1]);
      assert.ok(clearAirSet.has(world.get(`${cx - 7},${cy + 1},${cz}`)));
    }

    // (j) Full 7,406-block sky-check simulation (all 3 era modes!).
    const expectedCorners = [
      [-11, -4, -11], [-11, -4, 11], [-11, 9, -11], [-11, 9, 11],
      [11, -4, -11], [11, -4, 11], [11, 9, -11], [11, 9, 11],
    ];
    const checkSkyFn = getFn("arena/check_sky");
    const checkLoadedFn = getFn("arena/check_loaded");
    const layerText = band.returnMode === "return_run" || !band.hasIfLoaded
      ? getFn("arena/check_layer")
      : getFn("arena/check_layer_body");
    const rowText = band.returnMode === "return_run" || !band.hasIfLoaded
      ? getFn("arena/check_row")
      : getFn("arena/check_row_body");
    const scanText = band.hasIfLoaded && band.returnMode === "return_run" ? checkSkyFn : getFn("arena/check_sky_scan");

    const layerOffsets = [...scanText.matchAll(/execute positioned ~ (~(?:-?\d+)?) ~ run function sr_mc:arena\/check_layer/g)].map((m) => parseRelCoord(m[1], `${target.filename}:check_layer`));
    const rowOffsets = [...layerText.matchAll(/execute positioned (~(?:-?\d+)?) ~ ~ run function sr_mc:arena\/check_row/g)].map((m) => parseRelCoord(m[1], `${target.filename}:check_row`));
    const zOffsets = [...rowText.matchAll(/execute (?:if|unless) block ~ ~ (~(?:-?\d+)?) #sr_mc:clear_air/g)].map((m) => parseRelCoord(m[1], `${target.filename}:check_z`));
    assert.equal(layerOffsets.length, 14);
    assert.equal(rowOffsets.length, 23);
    assert.equal(zOffsets.length, 23);

    for (const [cx, cy, cz] of expectedCorners) {
      const rx = cx === 0 ? "~" : `~${cx}`;
      const ry = cy === 0 ? "~" : `~${cy}`;
      const rz = cz === 0 ? "~" : `~${cz}`;
      if (band.hasIfLoaded) {
        assert.ok(checkLoadedFn.includes(`execute unless loaded ${rx} ${ry} ${rz}`));
      } else {
        assert.ok(
          checkLoadedFn.includes(`execute if block ${rx} ${ry} ${rz} minecraft:air run scoreboard players set #corner_ok sr_step 1`) &&
            checkLoadedFn.includes(`execute unless block ${rx} ${ry} ${rz} minecraft:air run scoreboard players set #corner_ok sr_step 1`),
          `Pre-1.19.4 check_loaded missing corner probe (${rx},${ry},${rz}) in ${target.filename}`,
        );
      }
    }

    const simulateSkyCheck = (isLoaded, getBlock) => {
      const visited = new Set();
      let loadedOk = true;
      for (const [lx, ly, lz] of expectedCorners) {
        if (!isLoaded(lx, ly, lz)) {
          loadedOk = false;
          break;
        }
      }
      if (!loadedOk) return { skyOk: false, visited };

      if (!band.hasIfLoaded) {
        let clearCount = 0;
        for (const dy of layerOffsets) {
          for (const dx of rowOffsets) {
            for (const dz of zOffsets) {
              visited.add(`${dx},${dy},${dz}`);
              if (isLoaded(dx, dy, dz) && clearAirSet.has(getBlock(dx, dy, dz))) {
                clearCount += 1;
              }
            }
          }
        }
        return { skyOk: clearCount === 7406, visited };
      }

      let skyBlocked = 0;
      for (const dy of layerOffsets) {
        if (skyBlocked >= 1) continue;
        for (const dx of rowOffsets) {
          if (skyBlocked >= 1) continue;
          for (const dz of zOffsets) {
            visited.add(`${dx},${dy},${dz}`);
            if (!isLoaded(dx, dy, dz) || !clearAirSet.has(getBlock(dx, dy, dz))) {
              skyBlocked = 1;
              break;
            }
          }
        }
      }
      return { skyOk: skyBlocked === 0, visited };
    };

    const allClear = simulateSkyCheck(() => true, () => "minecraft:air");
    assert.equal(allClear.skyOk, true);
    assert.equal(allClear.visited.size, 7406);
    assert.equal(
      simulateSkyCheck(() => true, (x, y, z) => (x === 1 && y === 2 && z === 1 ? "minecraft:stone" : "minecraft:air")).skyOk,
      false,
    );
    assert.equal(simulateSkyCheck(() => true, () => "minecraft:void_air").skyOk, false);
    assert.equal(simulateSkyCheck((x, y, z) => !(x === 11 && y === 9 && z === 11), () => "minecraft:air").skyOk, false);

    // Verify integer-block-center alignment on try_start / start.
    const startFn = getFn("arena/start");
    const startNewFn = band.returnMode === "return_run" ? startFn : getFn("arena/start_new");
    assert.ok(tryStartNew.includes("execute align xyz positioned ~0.5 ~24 ~0.5 run function sr_mc:arena/check_sky"));
    assert.ok(startNewFn.includes("execute align xyz positioned ~0.5 ~24 ~0.5 run summon " + markerId));

    // (k) Arena marker isolation & cleanup ordering (restore BEFORE deleting markers or clearing box).
    const cleanupFn = getFn("arena/cleanup_blocks");
    const restartFn = band.returnMode === "return_run" ? getFn("arena/restart_existing") : getFn("arena/restart_loaded");
    const restoreAndClearFn = getFn("arena/restore_and_clear_markers");
    for (const fnBody of [restartFn, cleanupFn]) {
      for (const tempTag of ["sr_wall_block", "sr_fire_tile", "sr_steam_tile", "sr_ice_tile", "sr_vine_tile", "sr_melt_tile"]) {
        assert.equal(fnBody.includes(`kill @e[type=${markerId},tag=${tempTag}]`), false);
      }
      assert.ok(
        fnBody.includes("function sr_mc:arena/restore_and_clear_markers"),
        `Cleanup/restart must invoke restore_and_clear_markers in ${target.filename}`,
      );
    }
    const idxRestoreCall = cleanupFn.indexOf("function sr_mc:arena/restore_and_clear_markers");
    const idxFillAir = cleanupFn.indexOf("fill ~-11 ~-4 ~-11 ~11 ~9 ~11 minecraft:air");
    const idxKillOrigin = cleanupFn.indexOf(`kill @e[type=${markerId},tag=sr_target_origin]`);
    assert.ok(
      idxRestoreCall >= 0 && idxFillAir > idxRestoreCall && idxKillOrigin > idxFillAir,
      `cleanup_blocks must restore markers -> fill verified 23x14x23 -> kill target origin in ${target.filename}`,
    );
    const expireOrder = [
      "world/expire_wall",
      "world/expire_ice",
      "world/expire_steam",
      "world/expire_vine",
      "world/expire_fire",
      "world/expire_melt",
      `kill @e[type=${markerId},tag=sr_target_marker]`,
    ];
    let prevPos = -1;
    for (const step of expireOrder) {
      const pos = restoreAndClearFn.indexOf(step);
      assert.ok(pos > prevPos, `restore_and_clear_markers out of order at "${step}" in ${target.filename}`);
      prevPos = pos;
    }

    // (l) Native ice/snow melt restoration coverage (including monotonic delays and wall interaction).
    const iceTag = JSON.parse(entries.get(`data/sr_mc/${blockTagDir}/ice_blocks.json`).toString("utf8"));
    const markMeltSafeFn = band.returnMode === "return_run" ? getFn("reactions/mark_melt_safe") : getFn("reactions/mark_melt_safe_spawn");
    const expireMeltFn = getFn("world/expire_melt");
    const steamFromWaterFn = getFn("reactions/steam_from_water");
    const markIceTempFn = getFn("runes/frost/mark_ice_temp");
    const markAirTempFn = getFn("runes/wall/mark_air_temp");
    const markWaterTempFn = getFn("runes/wall/mark_water_temp");
    assert.ok(steamFromWaterFn.includes(`execute as @e[type=${markerId},tag=sr_melt_tile,distance=..0.7] if score @s sr_timer matches ..179 run scoreboard players set @s sr_timer 180`));
    assert.ok(markIceTempFn.includes(`execute as @e[type=${markerId},tag=sr_melt_tile,distance=..0.7] if score @s sr_timer matches ..219 run scoreboard players set @s sr_timer 220`));
    assert.ok(markWaterTempFn.includes(`execute as @e[type=${markerId},tag=sr_melt_tile,distance=..0.7] if score @s sr_timer matches ..259 run scoreboard players set @s sr_timer 260`));
    assert.ok(markAirTempFn.includes(`execute as @e[type=${markerId},tag=sr_steam_tile,tag=sr_was_water,distance=..0.7] if score @s sr_timer matches ..249 run scoreboard players set @s sr_timer 250`));
    assert.ok(markAirTempFn.includes(`execute as @e[type=${markerId},tag=sr_melt_tile,distance=..0.7] if score @s sr_timer matches ..259 run scoreboard players set @s sr_timer 260`));
    for (const blockId of iceTag.values) {
      const tagName = `sr_was_${blockId.replace(/^minecraft:/, "")}`;
      assert.ok(markMeltSafeFn.includes(`if block ~ ~ ~ ${blockId} `) && markMeltSafeFn.includes(`add ${tagName}`));
      assert.ok(
        expireMeltFn.includes(`tag=${tagName}] if block ~ ~ ~ minecraft:water run setblock ~ ~ ~ ${blockId}`) &&
          expireMeltFn.includes(`tag=${tagName}] if block ~ ~ ~ minecraft:air run setblock ~ ~ ~ ${blockId}`),
      );
    }

    // (m) trigger/leave single-dispatch & wave_clear anti-cascade.
    const triggerLeaveFn = getFn("trigger/leave");
    if (band.returnMode === "return_run") {
      assert.ok(triggerLeaveFn.includes("execute if score @s sr_in_arena matches 1.. run return run function sr_mc:arena/leave"));
    } else {
      assert.ok(
        triggerLeaveFn.includes("sr_mc:trigger/leave_in_arena") &&
          triggerLeaveFn.includes("tag=!sr_leave_handled") &&
          getFn("trigger/leave_in_arena").includes("tag @s add sr_leave_handled"),
      );
      const waveClearFn = getFn("arena/wave_clear");
      assert.ok(waveClearFn.includes("#wave_adv sr_step 0") && getFn("arena/wave_advance_2").includes("#wave_adv sr_step 1"));
      const meltIceFn = getFn("reactions/melt_ice");
      assert.ok(
        meltIceFn.includes("scoreboard players set #melt_temp sr_step 0") &&
          meltIceFn.includes("execute if score #melt_temp sr_step matches 0 run function sr_mc:reactions/melt_native_ice") &&
          !meltIceFn.includes(`unless entity @e[type=${markerId},tag=sr_ice_tile`),
        `reactions/melt_ice must guard melt_native_ice with #melt_temp sr_step matches 0 in ${target.filename}`,
      );
      assert.ok(
        getFn("reactions/melt_temp_ice").includes("scoreboard players set #melt_temp sr_step 1"),
        `reactions/melt_temp_ice must set #melt_temp sr_step 1 in ${target.filename}`,
      );
    }

    // (n) Victory auto-return countdown.
    const victoryFn = getFn("arena/victory");
    const victoryBodyFn = band.returnMode === "return_run" ? victoryFn : getFn("arena/victory_do");
    assert.ok(victoryFn.includes("sr_wave=3") && victoryBodyFn.includes("scoreboard players set @s sr_victory_cd 100"));
    assert.ok(getFn("arena/finish_return").includes("scoreboard players set @s sr_victory_cd -1"));

    // (o) v0.3.0: 5th Rift rune, non-blocking wave blessings (sr_pick), and sr_about trigger.
    const kitFn = getFn("kit/give_all");
    assert.ok(kitFn.includes('sr_rune:"rift"'), `Missing rift rune in kit/give_all for ${target.filename}`);
    if (band.hasItemModel) {
      assert.ok(kitFn.includes('minecraft:item_model="minecraft:wind_charge"'), `1.21.5+ rift rune must use wind_charge item_model in ${target.filename}`);
    } else {
      assert.equal(kitFn.includes("wind_charge"), false, `Pre-1.21.5 kit must NOT use wind_charge in ${target.filename}`);
    }
    const detectFn = band.returnMode === "return_run" ? getFn("runes/detect") : getFn("runes/detect_ready");
    assert.ok(detectFn.includes("sr_mc:runes/rift/cast"), `Missing rift detection in ${target.filename}`);
    assert.ok(functionFiles.has("runes/rift/cast") && functionFiles.has("runes/rift/hit_mob") && functionFiles.has("runes/rift/wall_slam"));
    assert.ok(declaredObjectives.has("sr_pick") && declaredObjectives.has("sr_pick_ready") && declaredObjectives.has("sr_about") && declaredObjectives.has("sr_blessing"));
    assert.ok(tickFn.includes("sr_mc:trigger/pick") && tickFn.includes("sr_mc:trigger/about"));
    const pickFn = getFn("trigger/pick");
    assert.ok(
      pickFn.includes("sr_in_arena matches 1..") && pickFn.includes("sr_wave matches 2..") && pickFn.includes("sr_pick_ready matches 1.."),
      `trigger/pick must gate on arena, wave>=2, and sr_pick_ready in ${target.filename}`,
    );
    const pickApplyFn = getFn("trigger/pick_apply");
    assert.ok(pickApplyFn.includes("sr_mc:trigger/pick_wildfire") && pickApplyFn.includes("sr_mc:trigger/pick_permafrost") && pickApplyFn.includes("sr_mc:trigger/pick_swift"));
    assert.ok(getFn("arena/wave2").includes("/trigger sr_pick set 1") && getFn("arena/wave2").includes("sr_pick_ready 1"));
    assert.ok(getFn("arena/wave3").includes("/trigger sr_pick set 3") && getFn("arena/wave3").includes("sr_pick_ready 1"));
    assert.ok(getFn("arena/begin_player").includes("scoreboard players set @s sr_blessing 0"));
    const leaveBodyFn = band.returnMode === "return_run" ? getFn("arena/leave") : getFn("arena/leave_do");
    assert.ok(
      leaveBodyFn.includes("scoreboard players set @s sr_blessing 0") && leaveBodyFn.includes("scoreboard players set @s sr_pick_ready 0"),
      `arena/leave must reset sr_blessing and sr_pick_ready in ${target.filename}`,
    );
    const pushCheckFn = getFn("runes/rift/push_check");
    assert.ok(
      pushCheckFn.includes("if block ~ ~ ~ #sr_mc:passable if block ~ ~1 ~ #sr_mc:passable"),
      `runes/rift/push_check must check both feet and headroom in ${target.filename}`,
    );
    assert.equal(getFn("runes/rift/knockback_mob").includes("sr_rift_target"), false, `Dead tag sr_rift_target must be removed in ${target.filename}`);
    for (const [entryPath, data] of entries.entries()) {
      if (!entryPath.endsWith(".mcfunction")) continue;
      const text = data.toString("utf8");
      assert.equal(text.includes("4元素符印"), false, `Stale 4元素符印 found in ${target.filename}:${entryPath}`);
      assert.equal(text.includes("4 枚元素符印"), false, `Stale 4 枚元素符印 found in ${target.filename}:${entryPath}`);
    }
    const aboutFn = getFn("trigger/about");
    assert.ok(aboutFn.includes("0.3.0") && aboutFn.includes("utm_medium=chat") && aboutFn.includes("sr-mini") && aboutFn.includes("sr-wallpaper"));

    // (p) Blocker 1: Wall raycast & placement strictly clamped inside caster's verified 23x14x23 arena bounds.
    const wallCastFn = getFn("runes/wall/cast");
    const wallBindFn = getFn("runes/wall/bind_cast_origin");
    const wallStepFn = band.returnMode === "return_run" ? getFn("runes/wall/step") : getFn("runes/wall/step_body");
    const wallPlaceFn = band.returnMode === "return_run" ? getFn("runes/wall/place_block") : getFn("runes/wall/place_block_open");
    assert.ok(wallCastFn.includes("sr_mc:runes/wall/bind_cast_origin") && wallCastFn.includes("remove sr_cast_origin") && wallCastFn.includes("remove sr_wall_in_arena"));
    assert.ok(wallBindFn.includes("tag @s add sr_wall_in_arena") && wallBindFn.includes("if score @s sr_arena_id = #cast_arena_id sr_step run tag @s add sr_cast_origin"));
    assert.ok(
      wallStepFn.includes("scoreboard players set #wall_oob sr_step 0") &&
        wallStepFn.includes(`align xyz positioned ~-11 ~-7.5 ~-11 unless entity @e[type=${markerId},tag=sr_cast_origin,dx=22,dy=11,dz=22] run scoreboard players set #wall_oob sr_step 1`) &&
        wallStepFn.includes("execute if score #wall_oob sr_step matches 1 run function sr_mc:runes/wall/impact"),
      `wall/step must clamp via #wall_oob flag without shifting impact position in ${target.filename}`,
    );
    assert.ok(
      wallPlaceFn.includes("scoreboard players set #wall_block_ok sr_step 1") &&
        wallPlaceFn.includes(`align xyz positioned ~-11 ~-9.5 ~-11 unless entity @e[type=${markerId},tag=sr_cast_origin,dx=22,dy=13,dz=22] run scoreboard players set #wall_block_ok sr_step 0`) &&
        wallPlaceFn.includes("execute if score #wall_block_ok sr_step matches 1 if block ~ ~ ~ minecraft:air"),
      `wall/place_block must clamp placement strictly inside verified arena bounds in ${target.filename}`,
    );
    // Geometry check for Minecraft AABB selector boxes (strict < / > around integer-centered origin (0.5, 24, 0.5)).
    const originTest = { x: 0.5, y: 24.0, z: 0.5 };
    const inMcSelectorBox = (bx, by, bz, oxOff, oyOff, ozOff, dx, dy, dz, pt) => {
      const minX = bx + oxOff;
      const minY = by + oyOff;
      const minZ = bz + ozOff;
      return (
        pt.x > minX && pt.x < minX + dx + 1 &&
        pt.y > minY && pt.y < minY + dy + 1 &&
        pt.z > minZ && pt.z < minZ + dz + 1
      );
    };
    const canPlaceWallBlock = (rx, ry, rz) =>
      inMcSelectorBox(rx, 24 + ry, rz, -11, -9.5, -11, 22, 13, 22, originTest);
    assert.equal(canPlaceWallBlock(-11, -4, -11), true);
    assert.equal(canPlaceWallBlock(11, 9, 11), true);
    assert.equal(canPlaceWallBlock(-12, 0, 0), false);
    assert.equal(canPlaceWallBlock(12, 0, 0), false);
    assert.equal(canPlaceWallBlock(0, -5, 0), false);
    assert.equal(canPlaceWallBlock(0, 10, 0), false);
    assert.equal(canPlaceWallBlock(0, 11, 0), false);
    assert.equal(canPlaceWallBlock(0, 12, 0), false);
    assert.equal(canPlaceWallBlock(0, 0, -12), false);
    assert.equal(canPlaceWallBlock(0, 0, 12), false);
    // Simulate standing at (-7, 1, 0) looking straight up (eye 2.62, jumping eye 3.87).
    for (const startEyeY of [2.62, 3.87]) {
      let ry = startEyeY;
      for (let step = 1; step <= 8; step++) {
        ry += 1;
        const by = Math.floor(24 + ry);
        const insideStep = inMcSelectorBox(-7, by, 0, -11, -7.5, -11, 22, 11, 22, originTest);
        if (!insideStep || step === 8) {
          const impactY = Math.floor(ry + 0.2);
          for (const dy of [0, 1, 2]) {
            const placedRelY = impactY + dy;
            if (canPlaceWallBlock(-7, placedRelY, 0)) {
              assert.ok(placedRelY >= -4 && placedRelY <= 9, `Wall brick leaked to rel y=${placedRelY}`);
            }
          }
          break;
        }
      }
    }

    // (q) Blocker 2: River water containment (full orthogonal flood-fill from every water block).
    const arenaWorld = new Map();
    for (const cmd of arenaBuildCmds) {
      if (cmd.kind === "fill") {
        for (let x = Math.min(cmd.x1, cmd.x2); x <= Math.max(cmd.x1, cmd.x2); x++) {
          for (let y = Math.min(cmd.y1, cmd.y2); y <= Math.max(cmd.y1, cmd.y2); y++) {
            for (let z = Math.min(cmd.z1, cmd.z2); z <= Math.max(cmd.z1, cmd.z2); z++) {
              arenaWorld.set(`${x},${y},${z}`, cmd.block);
            }
          }
        }
      } else {
        arenaWorld.set(`${cmd.x1},${cmd.y1},${cmd.z1}`, cmd.block);
      }
    }
    const isAirLike = (blk) => !blk || blk === "minecraft:air" || blk === "minecraft:cave_air";
    const waterQueue = [];
    const waterSeen = new Set();
    for (let x = -2; x <= 2; x++) {
      for (const z of [-10, 10]) {
        assert.equal(arenaWorld.get(`${x},0,${z}`), "minecraft:water", `Expected river edge water at (${x},0,${z})`);
        const outerZ = z < 0 ? -11 : 11;
        assert.equal(arenaWorld.get(`${x},0,${outerZ}`), "minecraft:stone_bricks", `Expected stone_bricks cap at (${x},0,${outerZ})`);
        assert.equal(arenaWorld.get(`${x},-1,${outerZ}`), "minecraft:stone_bricks", `Expected stone_bricks support at (${x},-1,${outerZ})`);
      }
    }
    for (const [k, v] of arenaWorld.entries()) {
      if (v === "minecraft:water") {
        waterQueue.push(k);
        waterSeen.add(k);
      }
    }
    assert.ok(waterQueue.length > 0);
    while (waterQueue.length > 0) {
      const key = waterQueue.shift();
      const [wx, wy, wz] = key.split(",").map(Number);
      assert.ok(wx >= -2 && wx <= 2 && wy === 0 && wz >= -10 && wz <= 10, `Water leaked to (${wx},${wy},${wz}) in ${target.filename}`);
      for (const [dx, dy, dz] of [[1, 0, 0], [-1, 0, 0], [0, 0, 1], [0, 0, -1], [0, -1, 0]]) {
        const nx = wx + dx;
        const ny = wy + dy;
        const nz = wz + dz;
        const nk = `${nx},${ny},${nz}`;
        if (waterSeen.has(nk)) continue;
        const nblk = arenaWorld.get(nk);
        assert.equal(isAirLike(nblk), false, `Open air leak adjacent to water at (${nx},${ny},${nz}) from (${wx},${wy},${wz}) in ${target.filename}`);
        if (nblk === "minecraft:water") {
          waterSeen.add(nk);
          waterQueue.push(nk);
        }
      }
    }

    // (r) Blocker 3: Tick-by-tick simulation of all 6 native ice/snow blocks + wall/steam/refreeze interactions.
    for (const nativeBlock of iceTag.values) {
      const simTimeline = (events) => {
        let block = nativeBlock;
        let wallTimer = null;
        let wallWasWater = false;
        let iceTimer = null;
        let steamTimer = null;
        let steamWasWater = false;
        let meltTimer = null;
        let meltOrig = null;
        for (let t = 0; t <= 700; t++) {
          const ev = events[t];
          if (ev === "melt" && iceTag.values.includes(block)) {
            if (meltTimer === null) {
              meltTimer = 180;
              meltOrig = block;
            }
            block = "minecraft:water";
          } else if (ev === "steam" && block === "minecraft:water") {
            block = "minecraft:air";
            if (steamTimer === null) {
              steamTimer = 100;
              steamWasWater = true;
            }
            if (meltTimer !== null && meltTimer <= 179) meltTimer = 180;
          } else if (ev === "frost" && block === "minecraft:water") {
            block = "minecraft:packed_ice";
            if (iceTimer === null) iceTimer = 200;
            if (meltTimer !== null && meltTimer <= 219) meltTimer = 220;
          } else if (ev === "wall" && wallTimer === null) {
            if (block === "minecraft:water") {
              block = "minecraft:stone_bricks";
              wallTimer = 240;
              wallWasWater = true;
              if (meltTimer !== null && meltTimer <= 259) meltTimer = 260;
            } else if (block === "minecraft:air") {
              block = "minecraft:stone_bricks";
              wallTimer = 240;
              wallWasWater = false;
              if (steamTimer !== null && steamWasWater && steamTimer <= 249) steamTimer = 250;
              if (meltTimer !== null && meltTimer <= 259) meltTimer = 260;
            }
          }
          if (wallTimer !== null && --wallTimer === 0) {
            if (block === "minecraft:stone_bricks") block = wallWasWater ? "minecraft:water" : "minecraft:air";
            wallTimer = null;
          }
          if (iceTimer !== null && --iceTimer === 0) {
            if (block === "minecraft:packed_ice" || block === "minecraft:blue_ice") block = "minecraft:water";
            iceTimer = null;
          }
          if (steamTimer !== null && --steamTimer === 0) {
            if (steamWasWater && block === "minecraft:air") block = "minecraft:water";
            steamTimer = null;
          }
          if (meltTimer !== null && --meltTimer === 0) {
            if (block === "minecraft:water" || block === "minecraft:air") block = meltOrig;
            meltTimer = null;
          }
        }
        return block;
      };
      // Melt -> wall at t=50 and t=179 -> restores exact native ice/snow.
      assert.equal(simTimeline({ 0: "melt", 50: "wall" }), nativeBlock, `melt->wall(50) lost ${nativeBlock}`);
      assert.equal(simTimeline({ 0: "melt", 179: "wall" }), nativeBlock, `melt->wall(179) lost ${nativeBlock}`);
      // Melt -> steam(10) -> wall in air(50) -> restores air -> water -> native ice/snow.
      assert.equal(simTimeline({ 0: "melt", 10: "steam", 50: "wall" }), nativeBlock, `melt->steam->wall lost ${nativeBlock}`);
      // Melt -> wall(50) -> wall expires(290) -> frost refreeze(300) -> restores native ice/snow.
      assert.equal(simTimeline({ 0: "melt", 50: "wall", 300: "frost" }), nativeBlock, `melt->wall->frost lost ${nativeBlock}`);
      // Melt -> wall(50) -> recast wall(295) after wall #1 expires -> restores native ice/snow.
      assert.equal(simTimeline({ 0: "melt", 50: "wall", 295: "wall" }), nativeBlock, `melt->wall->recast wall lost ${nativeBlock}`);
    }

    // (s) Blocker 4: Multiplayer per-arena / per-owner isolation.
    assert.ok(declaredObjectives.has("sr_owner_id") && declaredObjectives.has("sr_arena_id") && declaredObjectives.has("sr_prev_mobs"));
    assert.ok(getFn("player/init").includes("sr_mc:player/assign_id") && getFn("player/init").includes("scoreboard players set @s sr_arena_id 0"));
    assert.ok(getFn("arena/check_overlap").includes("positioned ~-22.5 ~-13.5 ~-22.5 if entity") && getFn("arena/check_overlap").includes("dx=44,dy=26,dz=44"));
    assert.ok(getFn("arena/try_start_replay").includes("sr_target_origin") && getFn("arena/try_start_replay").includes("sr_mc:arena/busy"));
    assert.ok(getFn("arena/tick").includes("sr_mc:arena/tick_one"));
    assert.ok(getFn("arena/tick_one").includes("sr_prev_mobs") && getFn("arena/tick_one").includes("sr_tick_arena_id".replace("sr_tick_arena_id", "#tick_arena_id")));
    assert.ok(getFn("world/bind_arena_marker").includes("scoreboard players operation @s sr_arena_id = #cast_arena_id sr_step"));
    assert.ok(spreadChild.includes("#spread_arena_id sr_step"));
    const leaveCheckText = band.returnMode === "return_run" ? getFn("arena/leave") : getFn("arena/leave");
    assert.ok(leaveCheckText.includes("sr_target_return") && leaveCheckText.includes("sr_target_origin"));
    assert.ok(leaveBodyFn.includes(`execute unless entity @e[type=${markerId},tag=sr_arena_origin] run data merge storage sr_mc:state {active_arena:0b}`));
    // Ensure NO unscoped global kills remain on shared arena/return/mob/marker tags.
    for (const [entryPath, data] of entries.entries()) {
      if (!entryPath.endsWith(".mcfunction")) continue;
      const text = data.toString("utf8");
      for (const forbiddenKill of [
        `kill @e[type=${markerId},tag=sr_arena_origin]`,
        `kill @e[type=${markerId},tag=sr_return_pos]`,
        `kill @e[tag=sr_arena_mob]`,
        `kill @e[type=${markerId},tag=sr_arena_marker]`,
      ]) {
        assert.equal(text.includes(forbiddenKill), false, `Unscoped multiplayer kill "${forbiddenKill}" in ${target.filename}:${entryPath}`);
      }
    }

    checks += 95 + flammableTag.values.length * 3 + iceTag.values.length * 7;
  }

  // 8. Public repository boundary scan across all source files.
  const sourceFiles = walkSourceFiles(ROOT_DIR);
  for (const fullPath of sourceFiles) {
    const relPath = path.relative(ROOT_DIR, fullPath);
    if (fullPath.endsWith(".png") || fullPath.endsWith(".zip") || fullPath.endsWith(".jar")) {
      continue;
    }
    const content = fs.readFileSync(fullPath, "utf8");
    validateNoForbiddenContent(content, relPath);
    checks += 1;
  }

  console.log(`Validated ${ARTIFACT_TARGETS.length} archives (${VERSION_BANDS.length} bands) + ${sourceFiles.length} source files (${checks} checks passed).`);
}

main();
