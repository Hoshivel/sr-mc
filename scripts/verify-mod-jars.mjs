#!/usr/bin/env node
// Verifies all 9 release JARs in dist/: bytecode major versions, assets, lang,
// zero AWT/ImageIO, zero client refs in common/server classes, zero legacy datapack leftovers,
// and public repository boundary scan.

import { execFileSync } from 'node:child_process';
import fs from 'node:fs';
import path from 'node:path';

const ROOT = path.resolve(import.meta.dirname, '..');
const DIST = path.join(ROOT, 'dist');

const EXPECTED = [
  { file: 'sr-mc-2.0.0-mc26.3-fabric.jar', era: '26.3', loader: 'fabric', major: 69 },
  { file: 'sr-mc-2.0.0-mc26.3-neoforge.jar', era: '26.3', loader: 'neoforge', major: 69 },
  { file: 'sr-mc-2.0.0-mc1.21.1-fabric.jar', era: '1.21.1', loader: 'fabric', major: 65 },
  { file: 'sr-mc-2.0.0-mc1.21.1-neoforge.jar', era: '1.21.1', loader: 'neoforge', major: 65 },
  { file: 'sr-mc-2.0.0-mc1.20.1-fabric.jar', era: '1.20.1', loader: 'fabric', major: 61 },
  { file: 'sr-mc-2.0.0-mc1.20.1-forge.jar', era: '1.20.1', loader: 'forge', major: 61 },
  { file: 'sr-mc-2.0.0-mc1.16.5-forge.jar', era: '1.16.5', loader: 'forge', major: 52 },
  { file: 'sr-mc-2.0.0-mc1.12.2-forge.jar', era: '1.12.2', loader: 'forge', major: 52 },
  { file: 'sr-mc-2.0.0-mc1.7.10-forge.jar', era: '1.7.10', loader: 'forge', major: 52 },
];

const FORBIDDEN_STRINGS = [
  'carrot_on_a_stick',
  'hoshi-data',
  'hoshi-identity',
  'hoshi-mail',
  'hoshi-admin',
  'hoshi-deploy',
  'hoshi-svc',
  'session_',
];

function listZip(jarPath) {
  const out = execFileSync('unzip', ['-Z1', jarPath], { encoding: 'utf8' });
  return out.split('\n').filter(Boolean);
}

function readZipEntry(jarPath, entry) {
  return execFileSync('unzip', ['-p', jarPath, entry], { maxBuffer: 8 * 1024 * 1024 });
}

function isClientOnlyClass(entry) {
  return (
    entry.includes('Client') ||
    entry.includes('Screen') ||
    entry.includes('Renderer') ||
    entry.includes('Tesr') ||
    entry.includes('TESR') ||
    entry.includes('AutoCapture') ||
    entry.endsWith('AstralIsoRenderer.class') ||
    entry.endsWith('AstralSpriteSheet.class') ||
    entry.endsWith('AstralPixelCanvas.class') ||
    entry.endsWith('AstralSandboxApp.class')
  );
}

let failures = 0;
function fail(msg) {
  console.error(`FAIL: ${msg}`);
  failures++;
}

// Verify zero legacy zips or universal empty jars exist in dist/
const distFiles = fs.existsSync(DIST) ? fs.readdirSync(DIST) : [];
for (const f of distFiles) {
  if (f.endsWith('.zip') || f.includes('universal-mod') || f.includes('datapack')) {
    fail(`Legacy artifact left in dist/: ${f}`);
  }
}

for (const exp of EXPECTED) {
  const jarPath = path.join(DIST, exp.file);
  if (!fs.existsSync(jarPath)) {
    fail(`Missing JAR: ${exp.file}`);
    continue;
  }
  const entries = listZip(jarPath);
  const entrySet = new Set(entries);

  // Check forbidden entries
  for (const e of entries) {
    if (e.endsWith('.mcfunction')) fail(`${exp.file}: contains forbidden .mcfunction (${e})`);
    if (e.endsWith('.zip')) fail(`${exp.file}: contains nested .zip (${e})`);
    if (e.includes('AutoCapture')) fail(`${exp.file}: contains forbidden AutoCapture harness class (${e})`);
  }

  // Check loader metadata
  if (exp.loader === 'fabric' && !entrySet.has('fabric.mod.json')) fail(`${exp.file}: missing fabric.mod.json`);
  if (exp.loader === 'neoforge' && !entrySet.has('META-INF/neoforge.mods.toml')) fail(`${exp.file}: missing META-INF/neoforge.mods.toml`);
  if (exp.loader === 'forge' && (exp.era === '1.20.1' || exp.era === '1.16.5') && !entrySet.has('META-INF/mods.toml')) fail(`${exp.file}: missing META-INF/mods.toml`);
  if (exp.loader === 'forge' && (exp.era === '1.12.2' || exp.era === '1.7.10') && !entrySet.has('mcmod.info')) fail(`${exp.file}: missing mcmod.info`);

  // Check textures & lang & 26.3 items/*.json
  const isLegacy = exp.era === '1.7.10' || exp.era === '1.12.2';
  const blockDir = isLegacy ? 'blocks' : 'block';
  const itemDir = isLegacy ? 'items' : 'item';
  const reqAssets = [
    `assets/sr_mc/textures/${blockDir}/astral_table_top.png`,
    `assets/sr_mc/textures/${blockDir}/astral_table_side.png`,
    `assets/sr_mc/textures/${blockDir}/astral_table_bottom.png`,
    `assets/sr_mc/textures/${itemDir}/astral_astrolabe.png`,
    `assets/sr_mc/textures/${itemDir}/elemental_wand.png`,
    'assets/sr_mc/textures/misc/diorama_white.png',
    'com/hoshivel/srmc/core/astral_sheet.png',
  ];
  if (isLegacy) {
    reqAssets.push(
      'assets/sr_mc/lang/en_US.lang',
      'assets/sr_mc/lang/zh_TW.lang',
      'assets/sr_mc/lang/zh_CN.lang',
      'assets/sr_mc/lang/ja_JP.lang',
    );
  } else {
    reqAssets.push(
      'assets/sr_mc/lang/en_us.json',
      'assets/sr_mc/lang/zh_tw.json',
      'assets/sr_mc/lang/zh_cn.json',
      'assets/sr_mc/lang/ja_jp.json',
    );
  }
  if (exp.era === '26.3') {
    reqAssets.push(
      'assets/sr_mc/items/astral_sandbox_table.json',
      'assets/sr_mc/items/astral_astrolabe.json',
      'assets/sr_mc/items/elemental_wand.json',
    );
  }
  for (const r of reqAssets) {
    if (!entrySet.has(r)) fail(`${exp.file}: missing required asset ${r}`);
  }

  // Inspect classfiles
  const classes = entries.filter((e) => e.endsWith('.class'));
  if (classes.length < 15) fail(`${exp.file}: suspiciously few classes (${classes.length})`);

  let sawIntermediary = false;
  let sawSrg = false;
  for (const cls of classes) {
    const buf = readZipEntry(jarPath, cls);
    if (buf.length < 8 || buf.readUInt32BE(0) !== 0xcafebabe) {
      fail(`${exp.file}: invalid class header in ${cls}`);
      continue;
    }
    const major = buf.readUInt16BE(6);
    if (major > exp.major) {
      fail(`${exp.file}: ${cls} classfile major ${major} exceeds target ${exp.major}`);
    }
    const rawLatin = buf.toString('latin1');
    if (rawLatin.includes('java/awt/') || rawLatin.includes('javax/imageio/')) {
      fail(`${exp.file}: forbidden AWT/ImageIO reference in ${cls}`);
    }
    const isLegacySideOnlyIcon = exp.era === '1.7.10' && (
      cls.endsWith('AstralTableBlock.class') ||
      cls.endsWith('AstralAstrolabeItem.class') ||
      cls.endsWith('ElementalWandItem.class')
    );
    if (!isClientOnlyClass(cls) && !isLegacySideOnlyIcon && rawLatin.includes('net/minecraft/client/')) {
      fail(`${exp.file}: common/server class references net/minecraft/client/ (${cls})`);
    }
    for (const bad of FORBIDDEN_STRINGS) {
      if (rawLatin.includes(bad)) {
        fail(`${exp.file}: forbidden token "${bad}" in ${cls}`);
      }
    }
    if (rawLatin.includes('net/minecraft/class_')) sawIntermediary = true;
    if (rawLatin.includes('func_') || rawLatin.includes('field_') || rawLatin.includes('m_')) sawSrg = true;
  }

  if (exp.loader === 'fabric' && (exp.era === '1.20.1' || exp.era === '1.21.1') && !sawIntermediary) {
    fail(`${exp.file}: expected Intermediary remapped references (net/minecraft/class_*)`);
  }
  if (exp.loader === 'forge' && !sawSrg) {
    fail(`${exp.file}: expected SRG remapped references (func_/field_/m_*)`);
  }

  console.log(`OK: ${exp.file} (${classes.length} classes, major <= ${exp.major}, assets verified)`);
}

if (failures > 0) {
  console.error(`\nVerification FAILED with ${failures} error(s).`);
  process.exit(1);
}
console.log(`\nALL ${EXPECTED.length} sr-mc v2.0.0 release JARs PASSED verification.`);
