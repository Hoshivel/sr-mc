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

  // 1. Validate dist manifest and SHA256SUMS.txt exist and cover all 6 artifacts.
  const manifestPath = path.join(DIST_DIR, "manifest.json");
  const sumsPath = path.join(DIST_DIR, "SHA256SUMS.txt");
  assert.ok(fs.existsSync(manifestPath), "dist/manifest.json missing");
  assert.ok(fs.existsSync(sumsPath), "dist/SHA256SUMS.txt missing");
  const manifest = JSON.parse(fs.readFileSync(manifestPath, "utf8"));
  const sumsLines = fs
    .readFileSync(sumsPath, "utf8")
    .trim()
    .split(/\r?\n/)
    .map((line) => {
      const [hash, file] = line.split(/\s+/);
      return { hash, file };
    });

  assert.equal(manifest.artifacts.length, 6, "Expected exactly 6 artifacts in manifest.json");
  assert.equal(sumsLines.length, 6, "Expected exactly 6 entries in SHA256SUMS.txt");
  checks += 2;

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
    assert.ok(fs.existsSync(filePath), `Missing artifact: ${target.filename}`);
    const diskBuf = fs.readFileSync(filePath);
    assert.ok(diskBuf.length > 0, `Empty artifact: ${target.filename}`);

    const diskHash = sha256Hex(diskBuf);
    assert.equal(sumsMap.get(target.filename), diskHash, `SHA256SUMS mismatch for ${target.filename}`);
    const mEntry = manifestMap.get(target.filename);
    assert.ok(mEntry, `Manifest entry missing for ${target.filename}`);
    assert.equal(mEntry.sha256, diskHash, `Manifest SHA256 mismatch for ${target.filename}`);
    assert.equal(mEntry.sizeBytes, diskBuf.length, `Manifest size mismatch for ${target.filename}`);

    const rebuiltBuf = buildArchiveBuffer(target, licenseBuf, iconPngBuf);
    assert.equal(
      sha256Hex(rebuiltBuf),
      diskHash,
      `Non-deterministic archive output for ${target.filename}`,
    );
    checks += 5;

    // 3. Parse archive via central directory and verify entries.
    const entries = readZipBuffer(diskBuf);
    assert.ok(entries.has("pack.mcmeta"), `pack.mcmeta missing in ${target.filename}`);
    assert.ok(entries.has("pack.png"), `pack.png missing in ${target.filename}`);
    assert.ok(entries.has("LICENSE"), `LICENSE missing in ${target.filename}`);
    assert.ok(entries.has("data/minecraft/tags/function/load.json"), `load.json missing in ${target.filename}`);
    assert.ok(entries.has("data/minecraft/tags/function/tick.json"), `tick.json missing in ${target.filename}`);
    checks += 5;

    // 4. Validate pack.mcmeta version-band rules.
    const mcmeta = JSON.parse(entries.get("pack.mcmeta").toString("utf8"));
    assert.ok(mcmeta.pack, `pack.mcmeta missing "pack" object in ${target.filename}`);
    if (target.band.id === "mc1.21.9-26.x") {
      assert.equal(mcmeta.pack.min_format, 88, `1.21.9+ min_format must be 88 in ${target.filename}`);
      assert.equal(mcmeta.pack.max_format, 121, `1.21.9+ max_format must be 121 in ${target.filename}`);
      assert.equal("pack_format" in mcmeta.pack, false, `1.21.9+ must NOT contain pack_format in ${target.filename}`);
      assert.equal("supported_formats" in mcmeta.pack, false, `1.21.9+ must NOT contain supported_formats in ${target.filename}`);
    } else {
      assert.equal(mcmeta.pack.pack_format, target.band.packFormat, `pack_format mismatch in ${target.filename}`);
      assert.deepEqual(
        mcmeta.pack.supported_formats,
        target.band.supportedFormats,
        `supported_formats mismatch in ${target.filename}`,
      );
    }
    checks += 2;

    // 5. Validate all JSON and TOML files inside the archive.
    for (const [entryPath, data] of entries.entries()) {
      if (entryPath.endsWith(".json")) {
        const text = data.toString("utf8");
        JSON.parse(text);
        validateNoForbiddenContent(text, `${target.filename}:${entryPath}`);
        checks += 1;
      } else if (entryPath.endsWith(".toml")) {
        const text = data.toString("utf8");
        validateTomlSanity(text, `${target.filename}:${entryPath}`, [
          "modLoader",
          "loaderVersion",
          "license",
          "modId",
          "version",
          "displayName",
        ]);
        validateNoForbiddenContent(text, `${target.filename}:${entryPath}`);
        checks += 1;
      } else if (entryPath.endsWith(".MF") || entryPath.endsWith(".mcfunction")) {
        validateNoForbiddenContent(data.toString("utf8"), `${target.filename}:${entryPath}`);
      }
    }

    // 6. Validate mod-jar loader metadata presence.
    if (target.kind === "mod-jar") {
      for (const req of [
        "META-INF/MANIFEST.MF",
        "fabric.mod.json",
        "quilt.mod.json",
        "META-INF/mods.toml",
        "META-INF/neoforge.mods.toml",
      ]) {
        assert.ok(entries.has(req), `Missing ${req} in ${target.filename}`);
      }
      const fabric = JSON.parse(entries.get("fabric.mod.json").toString("utf8"));
      assert.equal(fabric.id, "sr_mc");
      assert.equal(fabric.license, "Apache-2.0");
      const quilt = JSON.parse(entries.get("quilt.mod.json").toString("utf8"));
      assert.equal(quilt.quilt_loader.id, "sr_mc");
      const forgeToml = entries.get("META-INF/mods.toml").toString("utf8");
      assert.ok(forgeToml.includes('modLoader="lowcodefml"'));
      const neoToml = entries.get("META-INF/neoforge.mods.toml").toString("utf8");
      assert.ok(neoToml.includes('modLoader="lowcodefml"'));
      checks += 5;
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
    checks += 8 + flammableTag.values.length * 3 + 5;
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
