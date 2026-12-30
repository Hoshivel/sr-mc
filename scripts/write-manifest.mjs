#!/usr/bin/env node
// Writes dist/manifest.json summarizing all 9 compiled sr-mc v1.0.0 Mod JARs.

import crypto from 'node:crypto';
import fs from 'node:fs';
import path from 'node:path';

const ROOT = path.resolve(import.meta.dirname, '..');
const DIST = path.join(ROOT, 'dist');

const ARTIFACTS = [
  { file: 'sr-mc-1.0.0-mc26.3-fabric.jar', mc: '26.3', loader: 'fabric', java: 25, major: 69 },
  { file: 'sr-mc-1.0.0-mc26.3-neoforge.jar', mc: '26.3', loader: 'neoforge', java: 25, major: 69 },
  { file: 'sr-mc-1.0.0-mc1.21.1-fabric.jar', mc: '1.21.1', loader: 'fabric', java: 21, major: 65 },
  { file: 'sr-mc-1.0.0-mc1.21.1-neoforge.jar', mc: '1.21.1', loader: 'neoforge', java: 21, major: 65 },
  { file: 'sr-mc-1.0.0-mc1.20.1-fabric.jar', mc: '1.20.1', loader: 'fabric', java: 17, major: 61 },
  { file: 'sr-mc-1.0.0-mc1.20.1-forge.jar', mc: '1.20.1', loader: 'forge', java: 17, major: 61 },
  { file: 'sr-mc-1.0.0-mc1.16.5-forge.jar', mc: '1.16.5', loader: 'forge', java: 8, major: 52 },
  { file: 'sr-mc-1.0.0-mc1.12.2-forge.jar', mc: '1.12.2', loader: 'forge', java: 8, major: 52 },
  { file: 'sr-mc-1.0.0-mc1.7.10-forge.jar', mc: '1.7.10', loader: 'forge', java: 8, major: 52 },
];

const entries = [];
for (const a of ARTIFACTS) {
  const full = path.join(DIST, a.file);
  if (!fs.existsSync(full)) {
    throw new Error(`Missing release JAR: ${a.file}`);
  }
  const buf = fs.readFileSync(full);
  const sha256 = crypto.createHash('sha256').update(buf).digest('hex');
  entries.push({ ...a, size: buf.length, sha256 });
}

const manifest = {
  modId: 'sr_mc',
  name: 'Shattered Realms: Astral Sandbox',
  version: '1.0.0',
  artifacts: entries,
};

fs.writeFileSync(path.join(DIST, 'manifest.json'), `${JSON.stringify(manifest, null, 2)}\n`);
console.log(`Wrote dist/manifest.json (${entries.length} release JARs).`);
