import assert from "node:assert/strict";
import crypto from "node:crypto";
import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";
import { generatePackIconPng } from "../src/assets/icon.mjs";
import { ARTIFACT_TARGETS } from "../src/pack/editions.mjs";
import { buildArchiveBuffer } from "./build-packs.mjs";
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
    // Verify double-quoted string values are properly balanced.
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
    if (entry.name === ".git" || entry.name === "dist" || entry.name === "node_modules") {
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

  // 1. Validate dist manifest and SHA256SUMS.txt exist and cover all 8 artifacts (4 zip + 4 jar).
  const manifestPath = path.join(DIST_DIR, "manifest.json");
  const sumsPath = path.join(DIST_DIR, "SHA256SUMS.txt");
  const manifest = JSON.parse(fs.readFileSync(manifestPath, "utf8"));
  const sumsLines = fs
    .readFileSync(sumsPath, "utf8")
    .trim()
    .split(/\r?\n/)
    .map((line) => {
      const [hash, file] = line.split(/\s+/);
      return { hash, file };
    });

  assert.equal(manifest.artifacts.length, 8, "Expected exactly 8 artifacts in manifest.json");
  assert.equal(sumsLines.length, 8, "Expected exactly 8 entries in SHA256SUMS.txt");
  assert.equal(
    manifest.artifacts.filter((a) => a.kind === "datapack").length,
    4,
    "Expected exactly 4 datapack .zip artifacts",
  );
  assert.equal(
    manifest.artifacts.filter((a) => a.kind === "mod-jar").length,
    4,
    "Expected exactly 4 mod .jar artifacts",
  );
  checks += 4;

  const sumsMap = new Map(sumsLines.map((x) => [x.file, x.hash]));
  const manifestMap = new Map(manifest.artifacts.map((x) => [x.filename, x]));

  const licenseBuf = fs.readFileSync(path.join(ROOT_DIR, "LICENSE"));
  const iconPngBuf = generatePackIconPng();

  // Verify PNG signature and IHDR dimensions (64x64).
  assert.deepEqual(
    iconPngBuf.subarray(0, 8),
    Buffer.from([137, 80, 78, 71, 13, 10, 26, 10]),
    "Invalid PNG signature for pack.png",
  );
  assert.equal(iconPngBuf.readUInt32BE(16), 64, "pack.png width must be 64");
  assert.equal(iconPngBuf.readUInt32BE(20), 64, "pack.png height must be 64");
  checks += 3;

  // 2. Determinism check: rebuild every target in memory and assert identical SHA256.
  for (const target of ARTIFACT_TARGETS) {
    const filePath = path.join(DIST_DIR, target.filename);
    const diskBuf = fs.readFileSync(filePath);
    assert.ok(diskBuf.length > 0, `Empty artifact: ${target.filename}`);

    const diskHash = sha256Hex(diskBuf);
    assert.equal(sumsMap.get(target.filename), diskHash, `SHA256SUMS mismatch for ${target.filename}`);
    const mEntry = manifestMap.get(target.filename);
    assert.ok(mEntry, `Manifest entry missing for ${target.filename}`);
    assert.equal(mEntry.sha256, diskHash, `Manifest SHA256 mismatch for ${target.filename}`);
    assert.equal(mEntry.sizeBytes, diskBuf.length, `Manifest size mismatch for ${target.filename}`);

    const expectedLoaders =
      target.kind === "datapack"
        ? ["vanilla", "realms", "paper", "spigot", "purpur", "folia"]
        : target.band.includeQuilt
          ? ["fabric", "quilt", "forge", "neoforge"]
          : ["fabric", "forge", "neoforge"];
    assert.deepEqual(mEntry.loaders, expectedLoaders, `Manifest loaders mismatch for ${target.filename}`);

    const expectedRange =
      target.band.minFormat !== null && target.band.maxFormat !== null
        ? { min_format: target.band.minFormat, max_format: target.band.maxFormat }
        : { pack_format: target.band.packFormat, supported_formats: target.band.supportedFormats };
    assert.deepEqual(
      mEntry.packFormatRange,
      expectedRange,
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

    // 3. Parse archive via central directory and verify entries.
    const entries = readZipBuffer(diskBuf);
    assert.ok(entries.has("pack.mcmeta"), `pack.mcmeta missing in ${target.filename}`);
    assert.ok(entries.has("pack.png"), `pack.png missing in ${target.filename}`);
    assert.ok(entries.has("LICENSE"), `LICENSE missing in ${target.filename}`);
    assert.ok(entries.has("data/minecraft/tags/function/load.json"), `load.json missing in ${target.filename}`);
    assert.ok(entries.has("data/minecraft/tags/function/tick.json"), `tick.json missing in ${target.filename}`);
    assert.ok(entries.has("data/sr_mc/tags/block/clear_air.json"), `clear_air.json missing in ${target.filename}`);
    checks += 6;

    // 4. Validate pack.mcmeta version-band rules.
    const mcmeta = JSON.parse(entries.get("pack.mcmeta").toString("utf8"));
    assert.ok(mcmeta.pack, `pack.mcmeta missing "pack" object in ${target.filename}`);
    if (target.band.minFormat !== null && target.band.maxFormat !== null) {
      assert.equal(
        mcmeta.pack.min_format,
        target.band.minFormat,
        `min_format mismatch in ${target.filename}`,
      );
      assert.equal(
        mcmeta.pack.max_format,
        target.band.maxFormat,
        `max_format mismatch in ${target.filename}`,
      );
      assert.equal("pack_format" in mcmeta.pack, false, `1.21.9+ must NOT contain pack_format in ${target.filename}`);
      assert.equal("supported_formats" in mcmeta.pack, false, `1.21.9+ must NOT contain supported_formats in ${target.filename}`);
    } else {
      assert.equal(mcmeta.pack.pack_format, target.band.packFormat, `pack_format mismatch in ${target.filename}`);
      assert.deepEqual(
        mcmeta.pack.supported_formats,
        target.band.supportedFormats,
        `supported_formats mismatch in ${target.filename}`,
      );
      assert.equal("min_format" in mcmeta.pack, false, `1.21-1.21.8 must NOT contain min_format in ${target.filename}`);
      assert.equal("max_format" in mcmeta.pack, false, `1.21-1.21.8 must NOT contain max_format in ${target.filename}`);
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
          entryPath === "META-INF/neoforge.mods.toml" && !target.band.neoForgeUsesLowcode;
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
      for (const req of [
        "META-INF/MANIFEST.MF",
        "fabric.mod.json",
        "META-INF/mods.toml",
        "META-INF/neoforge.mods.toml",
      ]) {
        assert.ok(entries.has(req), `Missing ${req} in ${target.filename}`);
      }
      const fabric = JSON.parse(entries.get("fabric.mod.json").toString("utf8"));
      assert.equal(fabric.id, "sr_mc");
      assert.equal(fabric.license, "Apache-2.0");
      assert.equal(fabric.depends.minecraft, target.band.mcFabricRange);

      if (target.band.includeQuilt) {
        assert.ok(entries.has("quilt.mod.json"), `Expected quilt.mod.json in ${target.filename}`);
        const quilt = JSON.parse(entries.get("quilt.mod.json").toString("utf8"));
        assert.equal(quilt.quilt_loader.id, "sr_mc");
        const quiltMcDep = quilt.quilt_loader.depends.find((d) => d.id === "minecraft");
        assert.ok(quiltMcDep, `Missing minecraft dep in quilt.mod.json for ${target.filename}`);
        assert.equal(quiltMcDep.versions, ">=1.21 <=1.21.1");
        assert.equal(target.band.id, "mc1.21-1.21.4");
      } else {
        assert.equal(
          entries.has("quilt.mod.json"),
          false,
          `quilt.mod.json must NOT be included in ${target.filename}`,
        );
      }

      const forgeToml = entries.get("META-INF/mods.toml").toString("utf8");
      assert.ok(forgeToml.includes('modLoader="lowcodefml"'));
      const neoToml = entries.get("META-INF/neoforge.mods.toml").toString("utf8");
      if (target.band.neoForgeUsesLowcode) {
        assert.ok(
          neoToml.includes('modLoader="lowcodefml"') && neoToml.includes('loaderVersion="[1,)"'),
          `NeoForge 1.21-1.21.8 must declare lowcodefml in ${target.filename}`,
        );
      } else {
        assert.equal(
          neoToml.includes("lowcodefml"),
          false,
          `NeoForge 1.21.9+ must omit deprecated lowcodefml in ${target.filename}`,
        );
        assert.equal(
          /^\s*modLoader\s*=/m.test(neoToml),
          false,
          `NeoForge 1.21.9+ must omit modLoader in ${target.filename}`,
        );
        assert.equal(
          /^\s*loaderVersion\s*=/m.test(neoToml),
          false,
          `NeoForge 1.21.9+ must omit loaderVersion in ${target.filename}`,
        );
      }
      checks += 8;
    }

    // 7. Strict .mcfunction validation.
    const functionFiles = new Set();
    for (const entryPath of entries.keys()) {
      const m = /^data\/sr_mc\/function\/(.+)\.mcfunction$/.exec(entryPath);
      if (m) {
        functionFiles.add(m[1]);
      }
    }
    assert.ok(functionFiles.has("load"), `Missing load.mcfunction in ${target.filename}`);
    assert.ok(functionFiles.has("tick"), `Missing tick.mcfunction in ${target.filename}`);

    // Collect declared scoreboard objectives from load.mcfunction.
    const loadText = entries.get("data/sr_mc/function/load.mcfunction").toString("utf8");
    const declaredObjectives = new Set();
    for (const line of loadText.split(/\r?\n/)) {
      const m = /^scoreboard objectives add (\S+)\s+/.exec(line.trim());
      if (m) {
        declaredObjectives.add(m[1]);
      }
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

        // Version-band text event / item component strictness.
        if (target.band.syntax === "json") {
          assert.ok(!/\bclick_event\b/.test(line), `click_event forbidden in 1.21-1.21.4 at ${ctx}`);
          assert.ok(!/\bhover_event\b/.test(line), `hover_event forbidden in 1.21-1.21.4 at ${ctx}`);
          assert.ok(!/item_model/.test(line), `item_model forbidden in 1.21-1.21.4 at ${ctx}`);
          assert.ok(!/\bequipment:\{/.test(line), `equipment map forbidden in 1.21-1.21.4 at ${ctx}`);
        } else {
          assert.ok(!/\bclickEvent\b/.test(line), `clickEvent forbidden in 1.21.5+ at ${ctx}`);
          assert.ok(!/\bhoverEvent\b/.test(line), `hoverEvent forbidden in 1.21.5+ at ${ctx}`);
          assert.ok(!/\bHandItems:/.test(line), `HandItems forbidden in 1.21.5+ at ${ctx}`);
          assert.ok(!/\bArmorItems:/.test(line), `ArmorItems forbidden in 1.21.5+ at ${ctx}`);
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
          assert.ok(
            declaredObjectives.has(sbMatch[1]),
            `Undeclared scoreboard objective "${sbMatch[1]}" at ${ctx}`,
          );
        }
        for (const opMatch of line.matchAll(/scoreboard players operation\s+\S+\s+(\S+)\s+\S+\s+\S+\s+(\S+)/g)) {
          assert.ok(
            declaredObjectives.has(opMatch[1]),
            `Undeclared scoreboard objective "${opMatch[1]}" at ${ctx}`,
          );
          assert.ok(
            declaredObjectives.has(opMatch[2]),
            `Undeclared scoreboard objective "${opMatch[2]}" at ${ctx}`,
          );
        }
        for (const scMatch of line.matchAll(/scores=\{([^}]+)\}/g)) {
          for (const pair of scMatch[1].split(",")) {
            const obj = pair.split("=")[0].trim();
            assert.ok(
              declaredObjectives.has(obj),
              `Undeclared selector scoreboard objective "${obj}" at ${ctx}`,
            );
          }
        }
        for (const ifScMatch of line.matchAll(/\bscore\s+\S+\s+(\S+)\s+(?:matches|=|<|<=|>|>=)/g)) {
          assert.ok(
            declaredObjectives.has(ifScMatch[1]),
            `Undeclared execute-score objective "${ifScMatch[1]}" at ${ctx}`,
          );
        }
        for (const jsonScMatch of line.matchAll(/score:\{name:"[^"]+",objective:"([^"]+)"\}/g)) {
          assert.ok(
            declaredObjectives.has(jsonScMatch[1]),
            `Undeclared SNBT score objective "${jsonScMatch[1]}" at ${ctx}`,
          );
        }
        for (const jsonScMatch of line.matchAll(/"score":\{"name":"[^"]+","objective":"([^"]+)"\}/g)) {
          assert.ok(
            declaredObjectives.has(jsonScMatch[1]),
            `Undeclared JSON score objective "${jsonScMatch[1]}" at ${ctx}`,
          );
        }
        checks += 1;
      }
    }

    // 7b. Targeted gameplay & safety regression checks.
    const getFn = (name) => entries.get(`data/sr_mc/function/${name}.mcfunction`).toString("utf8");

    // (a) Open-world wildfire spread timer must be >= 85 and tick_marker must guard with ..84 + !sr_spread_done.
    const spawnOpen = getFn("runes/flame/spawn_fire_open");
    const openTimerMatch = /scoreboard players set @s sr_timer (\d+)/.exec(spawnOpen);
    assert.ok(openTimerMatch && Number(openTimerMatch[1]) >= 85, `spawn_fire_open sr_timer must be >= 85 in ${target.filename}`);
    const tickMarker = getFn("world/tick_marker");
    assert.ok(
      tickMarker.includes("tag=!sr_spread_done,scores={sr_timer=..84}"),
      `tick_marker must guard spread_ring with tag=!sr_spread_done and sr_timer=..84 in ${target.filename}`,
    );

    // (b) Continuous fire burn must not pin sr_burn at 40 -> 39 every tick.
    assert.ok(
      !tickMarker.includes("scoreboard players set @s sr_burn 40"),
      `tick_marker must not unconditionally reset sr_burn to 40 in ${target.filename}`,
    );
    const fireTouch = getFn("world/fire_touch");
    assert.ok(
      fireTouch.includes("unless score @s sr_burn matches 21.. run scoreboard players set @s sr_burn 40"),
      `fire_touch must refresh sr_burn only when below 21 in ${target.filename}`,
    );

    // (c) 100% of flammable_terrain.json blocks must be tagged on ignite/spread and restored on expire/extinguish.
    const flammableTag = JSON.parse(entries.get("data/sr_mc/tags/block/flammable_terrain.json").toString("utf8"));
    const spawnSafe = getFn("runes/flame/spawn_fire_safe");
    const spreadChild = getFn("runes/flame/spread_child");
    const restoreFire = getFn("world/restore_fire_block");
    const expireFire = getFn("world/expire_fire");
    const steamFromFire = getFn("reactions/steam_from_fire");
    assert.ok(expireFire.includes("function sr_mc:world/restore_fire_block"), `expire_fire must call restore_fire_block in ${target.filename}`);
    assert.ok(steamFromFire.includes("function sr_mc:world/restore_fire_block"), `steam_from_fire must call restore_fire_block before kill in ${target.filename}`);
    for (const blockId of flammableTag.values) {
      const shortName = blockId.replace(/^minecraft:/, "");
      const tagName = `sr_was_${shortName}`;
      assert.ok(
        spawnSafe.includes(`if block ~ ~ ~ ${blockId} `) && spawnSafe.includes(`add ${tagName}`),
        `spawn_fire_safe missing tag ${tagName} for ${blockId} in ${target.filename}`,
      );
      assert.ok(
        spreadChild.includes(`if block ~ ~ ~ ${blockId} `) && spreadChild.includes(`add ${tagName}`),
        `spread_child missing tag ${tagName} for ${blockId} in ${target.filename}`,
      );
      assert.ok(
        restoreFire.includes(`tag=${tagName}] run setblock ~ ~ ~ ${blockId}`),
        `restore_fire_block missing restore for ${blockId} in ${target.filename}`,
      );
    }

    // (d) Exclude non-living entities from tick burn/status and marker aura selectors.
    const tickFn = getFn("tick");
    for (const excluded of [
      "type=!minecraft:item",
      "type=!minecraft:experience_orb",
      "type=!minecraft:arrow",
      "type=!minecraft:spectral_arrow",
    ]) {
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
    assert.equal(angleRanges.length, 5, `Expected 5 wall angle sectors in ${target.filename}`);
    for (let a = 0; a < angleRanges.length; a++) {
      for (let b = a + 1; b < angleRanges.length; b++) {
        const [a0, a1] = angleRanges[a];
        const [b0, b1] = angleRanges[b];
        const overlap = Math.max(a0, b0) <= Math.min(a1, b1);
        assert.equal(
          overlap,
          false,
          `Overlapping wall y_rotation ranges [${a0}, ${a1}] and [${b0}, ${b1}] in ${target.filename}`,
        );
      }
    }

    // (f) Arena overwrite guard, sky clearance check, and return anchor safety.
    const tryStart = getFn("arena/try_start");
    assert.ok(tryStart.includes("sr_mc:arena/busy"), `try_start must guard active arena with arena/busy in ${target.filename}`);
    assert.ok(tryStart.includes("sr_mc:arena/check_sky"), `try_start must check sky clearance in ${target.filename}`);
    const leaveFn = getFn("arena/leave");
    assert.ok(
      leaveFn.includes("unless entity @e[type=minecraft:marker,tag=sr_return_pos] run return run function sr_mc:arena/return_missing"),
      `arena/leave must refuse teardown if sr_return_pos is missing in ${target.filename}`,
    );

    // (g) Safe-mode persistence wired across frost, wall, vine, and steam.
    for (const [fnName, marker] of [
      ["runes/frost/freeze_blue", "tag=!sr_safe_mode"],
      ["runes/frost/freeze_packed", "tag=!sr_safe_mode"],
      ["runes/wall/place_in_air", "tag=!sr_safe_mode"],
      ["runes/wall/place_in_water", "tag=!sr_safe_mode"],
      ["runes/vine/spawn_tile", "tag=!sr_safe_mode"],
      ["reactions/steam_from_water", "tag=!sr_safe_mode"],
    ]) {
      const fnText = getFn(fnName);
      assert.ok(
        fnText.includes("tag=sr_safe_mode") || fnText.includes(marker),
        `${fnName} must check sr_safe_mode in ${target.filename}`,
      );
    }

    // (h) Reload welcome banner guard.
    assert.ok(
      loadText.includes("tag=sr_welcomed") && loadText.includes("tag=!sr_welcomed"),
      `load.mcfunction must guard welcome banner with sr_welcomed in ${target.filename}`,
    );

    // (i) Relative-only coordinates in ALL arena/*.mcfunction fill/setblock commands + 4-origin simulation.
    const parseRelCoord = (token, context) => {
      assert.match(token, /^~(-?\d+)?$/, `Non-relative coordinate "${token}" at ${context}`);
      return token === "~" ? 0 : Number(token.slice(1));
    };
    const arenaBuildCmds = [];
    const arenaCleanupCmds = [];
    for (const [entryPath, data] of entries.entries()) {
      if (!/^data\/sr_mc\/function\/arena\/.+\.mcfunction$/.test(entryPath)) continue;
      const text = data.toString("utf8");
      for (const [idx, raw] of text.split(/\r?\n/).entries()) {
        const line = raw.trim();
        if (line === "" || line.startsWith("#")) continue;
        const ctx = `${target.filename}:${entryPath}:${idx + 1}`;
        const m = /(?:^|\brun\s+)(fill|setblock)\s+(\S+)\s+(\S+)\s+(\S+)(?:\s+(\S+)\s+(\S+)\s+(\S+))?\s+(\S+)/.exec(
          line,
        );
        if (!m) continue;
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
          if (entryPath.endsWith("/arena/build.mcfunction")) arenaBuildCmds.push(cmd);
          if (entryPath.endsWith("/arena/cleanup_blocks.mcfunction")) arenaCleanupCmds.push(cmd);
        } else {
          const cmd = {
            kind: "setblock",
            x1: parseRelCoord(m[2], ctx),
            y1: parseRelCoord(m[3], ctx),
            z1: parseRelCoord(m[4], ctx),
            block: m[5],
          };
          if (entryPath.endsWith("/arena/build.mcfunction")) arenaBuildCmds.push(cmd);
          if (entryPath.endsWith("/arena/cleanup_blocks.mcfunction")) arenaCleanupCmds.push(cmd);
        }
      }
    }
    assert.equal(arenaBuildCmds.length, 57, `Expected 57 relative fill/setblock commands in arena/build for ${target.filename}`);
    assert.equal(arenaCleanupCmds.length, 1, `Expected 1 relative fill command in arena/cleanup_blocks for ${target.filename}`);

    // Simulate 4 start origins including negative coordinates and origin-above-zero check.
    const simOrigins = [
      [100, 64, 100],
      [-240, 72, -180],
      [0, 100, 0],
      [0, -24, 0],
    ];
    const clearAirTag = JSON.parse(entries.get("data/sr_mc/tags/block/clear_air.json").toString("utf8"));
    const clearAirSet = new Set(clearAirTag.values);
    assert.ok(clearAirSet.has("minecraft:air"), `clear_air.json must include minecraft:air in ${target.filename}`);
    assert.ok(clearAirSet.has("minecraft:cave_air"), `clear_air.json must include minecraft:cave_air in ${target.filename}`);
    assert.equal(clearAirSet.has("minecraft:void_air"), false, `clear_air.json must exclude minecraft:void_air in ${target.filename}`);

    const buildFn = getFn("arena/build");
    for (let oi = 0; oi < simOrigins.length; oi++) {
      const [sx, sy, sz] = simOrigins[oi];
      const cx = Math.floor(sx);
      const cy = Math.floor(sy) + 24;
      const cz = Math.floor(sz);
      let touchedZero = false;
      const world = new Map();
      const checkAndSet = (x, y, z, block) => {
        assert.ok(x >= cx - 11 && x <= cx + 11, `X out of bounds: ${x} for origin (${sx},${sy},${sz})`);
        assert.ok(y >= cy - 4 && y <= cy + 9, `Y out of bounds: ${y} for origin (${sx},${sy},${sz})`);
        assert.ok(z >= cz - 11 && z <= cz + 11, `Z out of bounds: ${z} for origin (${sx},${sy},${sz})`);
        if (x === 0 && y === 0 && z === 0) touchedZero = true;
        world.set(`${x},${y},${z}`, block);
      };
      for (const cmd of [...arenaBuildCmds, ...arenaCleanupCmds]) {
        if (cmd.kind === "fill") {
          const minX = Math.min(cmd.x1, cmd.x2);
          const maxX = Math.max(cmd.x1, cmd.x2);
          const minY = Math.min(cmd.y1, cmd.y2);
          const maxY = Math.max(cmd.y1, cmd.y2);
          const minZ = Math.min(cmd.z1, cmd.z2);
          const maxZ = Math.max(cmd.z1, cmd.z2);
          for (let x = minX; x <= maxX; x++) {
            for (let y = minY; y <= maxY; y++) {
              for (let z = minZ; z <= maxZ; z++) {
                if (cmd !== arenaCleanupCmds[0]) {
                  checkAndSet(cx + x, cy + y, cz + z, cmd.block);
                } else {
                  assert.ok(cx + x >= cx - 11 && cx + x <= cx + 11);
                  assert.ok(cy + y >= cy - 4 && cy + y <= cy + 9);
                  assert.ok(cz + z >= cz - 11 && cz + z <= cz + 11);
                  if (cx + x === 0 && cy + y === 0 && cz + z === 0) touchedZero = true;
                }
              }
            }
          }
        } else {
          checkAndSet(cx + cmd.x1, cy + cmd.y1, cz + cmd.z1, cmd.block);
        }
      }
      if (oi < 3) {
        assert.equal(touchedZero, false, `Origin (${sx},${sy},${sz}) must never touch (0,0,0) in ${target.filename}`);
      }
      // Verify the landing pad guard in arena/build matches the actual built block at (~-7, ~0, ~0) and (~-7, ~1, ~0).
      const padMatch = /execute if block ~-7 ~ ~ (\S+) if block ~-7 ~1 ~ #sr_mc:clear_air run scoreboard players set #arena_built sr_step 1/.exec(
        buildFn,
      );
      assert.ok(padMatch, `arena/build missing landing pad guard in ${target.filename}`);
      assert.equal(
        world.get(`${cx - 7},${cy},${cz}`),
        padMatch[1],
        `arena/build landing pad block mismatch at (~-7,~0,~0) in ${target.filename}`,
      );
      assert.ok(
        clearAirSet.has(world.get(`${cx - 7},${cy + 1},${cz}`)),
        `arena/build landing headroom (~-7,~1,~0) must be clear air in ${target.filename}`,
      );
    }

    // (j) Verify integer-block-center alignment, corner loaded checks, and build-before-teleport guards.
    const startFn = getFn("arena/start");
    const restartFn = getFn("arena/restart_existing");
    const checkSkyFn = getFn("arena/check_sky");
    const checkLayerFn = getFn("arena/check_layer");
    const checkRowFn = getFn("arena/check_row");
    const checkLoadedFn = getFn("arena/check_loaded");
    const abortStartFn = getFn("arena/abort_start");
    assert.ok(
      tryStart.includes("execute align xyz positioned ~0.5 ~24 ~0.5 run function sr_mc:arena/check_sky"),
      `try_start must align to integer block center before check_sky in ${target.filename}`,
    );
    assert.ok(
      startFn.includes('execute align xyz positioned ~0.5 ~24 ~0.5 run summon minecraft:marker ~ ~ ~ {Tags:["sr_marker","sr_arena_origin"]}'),
      `start must align to integer block center when summoning sr_arena_origin in ${target.filename}`,
    );
    assert.ok(
      startFn.includes("execute unless score #arena_built sr_step matches 1 run return run function sr_mc:arena/abort_start"),
      `start must abort before begin_player if #arena_built != 1 in ${target.filename}`,
    );
    assert.ok(
      abortStartFn.includes("kill @e[type=minecraft:marker,tag=sr_arena_origin]") &&
        abortStartFn.includes("tag=sr_return_new"),
      `abort_start must roll back newly summoned arena and return markers in ${target.filename}`,
    );
    assert.ok(
      restartFn.includes("function sr_mc:arena/check_loaded") &&
        restartFn.includes("execute unless score #arena_loaded sr_step matches 1 run return run function sr_mc:arena/build_failed") &&
        restartFn.includes("execute unless score #arena_built sr_step matches 1 run return run function sr_mc:arena/build_failed"),
      `restart_existing must guard loaded corners and #arena_built before teleporting in ${target.filename}`,
    );

    const expectedCorners = [
      [-11, -4, -11],
      [-11, -4, 11],
      [-11, 9, -11],
      [-11, 9, 11],
      [11, -4, -11],
      [11, -4, 11],
      [11, 9, -11],
      [11, 9, 11],
    ];
    for (const [cx, cy, cz] of expectedCorners) {
      const token = `execute unless loaded ${cx === 0 ? "~" : `~${cx}`} ${cy === 0 ? "~" : `~${cy}`} ${cz === 0 ? "~" : `~${cz}`}`;
      assert.ok(checkSkyFn.includes(token), `check_sky missing corner loaded guard ${token} in ${target.filename}`);
      assert.ok(buildFn.includes(token), `build missing corner loaded guard ${token} in ${target.filename}`);
      assert.ok(checkLoadedFn.includes(token), `check_loaded missing corner loaded guard ${token} in ${target.filename}`);
    }

    // Parse and simulate check_sky -> check_layer -> check_row over all 7,406 blocks.
    const layerOffsets = [...checkSkyFn.matchAll(/execute positioned ~ (~(?:-?\d+)?) ~ run function sr_mc:arena\/check_layer/g)].map(
      (m) => parseRelCoord(m[1], `${target.filename}:arena/check_sky`),
    );
    const rowOffsets = [...checkLayerFn.matchAll(/execute positioned (~(?:-?\d+)?) ~ ~ run function sr_mc:arena\/check_row/g)].map(
      (m) => parseRelCoord(m[1], `${target.filename}:arena/check_layer`),
    );
    const zOffsets = [...checkRowFn.matchAll(/execute unless block ~ ~ (~(?:-?\d+)?) #sr_mc:clear_air run return run scoreboard players set #sky_blocked sr_step 1/g)].map(
      (m) => parseRelCoord(m[1], `${target.filename}:arena/check_row`),
    );
    const simulateSkyCheck = (isLoaded, getBlock) => {
      let skyBlocked = 0;
      const visited = new Set();
      for (const [lx, ly, lz] of expectedCorners) {
        if (!isLoaded(lx, ly, lz)) {
          skyBlocked = 1;
          return { skyBlocked, skyOk: false, visited };
        }
      }
      for (const dy of layerOffsets) {
        if (skyBlocked >= 1) continue;
        for (const dx of rowOffsets) {
          if (skyBlocked >= 1) continue;
          for (const dz of zOffsets) {
            visited.add(`${dx},${dy},${dz}`);
            if (!clearAirSet.has(getBlock(dx, dy, dz))) {
              skyBlocked = 1;
              break;
            }
          }
        }
      }
      return { skyBlocked, skyOk: skyBlocked === 0, visited };
    };
    const allClear = simulateSkyCheck(() => true, () => "minecraft:air");
    assert.equal(allClear.skyOk, true, `Empty sky volume must pass check_sky in ${target.filename}`);
    assert.equal(allClear.visited.size, 23 * 14 * 23, `check_sky must inspect all 7,406 blocks in ${target.filename}`);
    const blockedMid = simulateSkyCheck(
      () => true,
      (x, y, z) => (x === 1 && y === 2 && z === 1 ? "minecraft:stone" : "minecraft:air"),
    );
    assert.equal(blockedMid.skyOk, false, `Obstacle at (+1,+2,+1) must block check_sky in ${target.filename}`);
    assert.equal(blockedMid.skyBlocked, 1);
    const voidAirBlocked = simulateSkyCheck(() => true, () => "minecraft:void_air");
    assert.equal(voidAirBlocked.skyOk, false, `void_air must block check_sky in ${target.filename}`);
    const unloadedCornerBlocked = simulateSkyCheck(
      (x, y, z) => !(x === 11 && y === 9 && z === 11),
      () => "minecraft:air",
    );
    assert.equal(unloadedCornerBlocked.skyOk, false, `Unloaded corner must block check_sky in ${target.filename}`);

    // (k) Arena marker isolation: no unscoped global kills and every arena spawner tags sr_arena_marker.
    const cleanupFn = getFn("arena/cleanup_blocks");
    for (const [fnName, fnBody] of [
      ["arena/restart_existing", restartFn],
      ["arena/cleanup_blocks", cleanupFn],
    ]) {
      for (const tempTag of [
        "sr_wall_block",
        "sr_fire_tile",
        "sr_steam_tile",
        "sr_ice_tile",
        "sr_vine_tile",
        "sr_melt_tile",
      ]) {
        assert.equal(
          fnBody.includes(`kill @e[type=minecraft:marker,tag=${tempTag}]`),
          false,
          `${fnName} must NOT globally kill ${tempTag} in ${target.filename}`,
        );
      }
      assert.ok(
        fnBody.includes("execute at @e[type=minecraft:marker,tag=sr_arena_origin] run kill @e[type=minecraft:marker,tag=sr_arena_marker,distance=..24]"),
        `${fnName} must kill only sr_arena_marker within distance=..24 of sr_arena_origin in ${target.filename}`,
      );
    }
    for (const spawnerFn of [
      "runes/flame/spawn_fire_safe",
      "runes/flame/spread_child",
      "runes/frost/mark_ice_temp",
      "runes/wall/mark_air_temp",
      "runes/wall/mark_water_temp",
      "runes/vine/mark_vine_temp",
      "reactions/mark_steam_water_safe",
      "reactions/steam_from_fire",
      "reactions/mark_melt_safe",
    ]) {
      assert.ok(
        getFn(spawnerFn).includes("add sr_arena_marker"),
        `${spawnerFn} must tag/propagate sr_arena_marker in ${target.filename}`,
      );
    }

    // (l) 100% of ice_blocks.json entries covered by melt_ice -> mark_melt_safe and expire_melt.
    const iceTag = JSON.parse(entries.get("data/sr_mc/tags/block/ice_blocks.json").toString("utf8"));
    const meltIceFn = getFn("reactions/melt_ice");
    const markMeltSafeFn = getFn("reactions/mark_melt_safe");
    const expireMeltFn = getFn("world/expire_melt");
    const steamFromWaterFn = getFn("reactions/steam_from_water");
    assert.ok(
      meltIceFn.includes("function sr_mc:reactions/melt_temp_ice") &&
        meltIceFn.includes("function sr_mc:reactions/mark_melt_safe"),
      `melt_ice must branch between temp ice and native ice in ${target.filename}`,
    );
    assert.ok(
      steamFromWaterFn.includes("execute as @e[type=minecraft:marker,tag=sr_melt_tile,distance=..0.7] run scoreboard players set @s sr_timer 180"),
      `steam_from_water must refresh sr_melt_tile timer to 180 in ${target.filename}`,
    );
    const markIceTempFn = getFn("runes/frost/mark_ice_temp");
    assert.ok(
      markIceTempFn.includes("execute as @e[type=minecraft:marker,tag=sr_melt_tile,distance=..0.7] run scoreboard players set @s sr_timer 220"),
      `mark_ice_temp must extend sr_melt_tile timer to 220 when refreezing melted native ice/snow in ${target.filename}`,
    );
    assert.ok(
      abortStartFn.includes("execute at @e[type=minecraft:marker,tag=sr_arena_origin] run fill ~-11 ~-4 ~-11 ~11 ~9 ~11 minecraft:air"),
      `abort_start must clear partial arena blocks relative to sr_arena_origin in ${target.filename}`,
    );
    assert.ok(
      tickMarker.includes("execute if entity @s[tag=sr_melt_tile,scores={sr_timer=0}] run function sr_mc:world/expire_melt"),
      `tick_marker must expire sr_melt_tile in ${target.filename}`,
    );
    for (const blockId of iceTag.values) {
      const shortName = blockId.replace(/^minecraft:/, "");
      const tagName = `sr_was_${shortName}`;
      assert.ok(
        markMeltSafeFn.includes(`if block ~ ~ ~ ${blockId} `) && markMeltSafeFn.includes(`add ${tagName}`),
        `mark_melt_safe missing tag ${tagName} for ${blockId} in ${target.filename}`,
      );
      assert.ok(
        expireMeltFn.includes(`tag=${tagName}] if block ~ ~ ~ minecraft:water run setblock ~ ~ ~ ${blockId}`) &&
          expireMeltFn.includes(`tag=${tagName}] if block ~ ~ ~ minecraft:air run setblock ~ ~ ~ ${blockId}`),
        `expire_melt missing water/air restore for ${blockId} in ${target.filename}`,
      );
    }

    // (m) trigger/leave must return after arena/leave so leave_idle cannot fire after exit.
    const triggerLeaveFn = getFn("trigger/leave");
    assert.ok(
      triggerLeaveFn.includes("execute if score @s sr_in_arena matches 1.. run return run function sr_mc:arena/leave"),
      `trigger/leave must use return run on arena/leave in ${target.filename}`,
    );

    // (n) Single-settlement victory auto-return countdown.
    const victoryFn = getFn("arena/victory");
    const arenaTickFn = getFn("arena/tick");
    const finishReturnFn = getFn("arena/finish_return");
    assert.ok(
      victoryFn.includes("execute unless entity @a[scores={sr_in_arena=1..,sr_wave=3}] run return 0") &&
        victoryFn.includes("scoreboard players set @s sr_victory_cd 100"),
      `arena/victory must guard sr_wave=3 and set sr_victory_cd=100 in ${target.filename}`,
    );
    assert.ok(
      arenaTickFn.includes("scoreboard players remove @a[scores={sr_in_arena=1..,sr_wave=4,sr_victory_cd=1..}] sr_victory_cd 1") &&
        arenaTickFn.includes("execute as @a[scores={sr_in_arena=1..,sr_wave=4,sr_victory_cd=0}] run function sr_mc:arena/finish_return"),
      `arena/tick must decrement sr_victory_cd and invoke finish_return in ${target.filename}`,
    );
    assert.ok(
      finishReturnFn.includes("scoreboard players set @s sr_victory_cd -1") &&
        finishReturnFn.includes("function sr_mc:arena/leave"),
      `arena/finish_return must set sentinel -1 before calling arena/leave in ${target.filename}`,
    );

    checks += 8 + flammableTag.values.length * 3 + 5 + 28 + iceTag.values.length * 2;
  }

  // 8. Public repository boundary scan across all source files.
  const sourceFiles = walkSourceFiles(ROOT_DIR);
  for (const fullPath of sourceFiles) {
    const rel = path.relative(ROOT_DIR, fullPath);
    if (fullPath.endsWith(".png") || fullPath.endsWith(".zip") || fullPath.endsWith(".jar")) {
      continue;
    }
    const content = fs.readFileSync(fullPath, "utf8");
    validateNoForbiddenContent(content, rel);
    checks += 1;
  }

  console.log(`Validated ${ARTIFACT_TARGETS.length} archives + ${sourceFiles.length} source files (${checks} checks passed).`);
}

main();
