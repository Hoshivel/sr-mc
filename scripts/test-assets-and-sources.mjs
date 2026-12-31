#!/usr/bin/env node
// Fast repo-level static checks (zero npm deps): assets fresh, zero legacy datapacks,
// zero AWT/ImageIO in mod/core main sources, and strict public boundary scan.

import { execFileSync } from 'node:child_process';
import fs from 'node:fs';
import path from 'node:path';

const ROOT = path.resolve(import.meta.dirname, '..');

function walk(dir, out = []) {
  if (!fs.existsSync(dir)) return out;
  for (const ent of fs.readdirSync(dir, { withFileTypes: true })) {
    if (['.git', 'node_modules', 'build', '.gradle', 'run', 'dist'].includes(ent.name)) continue;
    const full = path.join(dir, ent.name);
    if (ent.isDirectory()) walk(full, out);
    else out.push(full);
  }
  return out;
}

let failures = 0;
function fail(msg) {
  console.error(`FAIL: ${msg}`);
  failures++;
}

// 1. Deterministic asset check
execFileSync('node', [path.join(ROOT, 'scripts', 'gen-assets.mjs'), '--check'], { stdio: 'inherit' });

// 2. Scan sources for forbidden legacy artifacts, AWT imports, and private boundary leaks
const FORBIDDEN = [
  'carrot_on_a_stick',
  'hoshi-data',
  'hoshi-identity',
  'hoshi-mail',
  'hoshi-admin',
  'hoshi-deploy',
  'hoshi-svc',
  'internal-secret',
  'session_',
];

const WORLD_TERRAIN_MUTATION_APIS = [
  { label: 'setBlock(', re: /\bsetBlock\s*\(/ },
  { label: 'setBlockState(', re: /\bsetBlockState\s*\(/ },
  { label: 'setBlockAndUpdate(', re: /\bsetBlockAndUpdate\s*\(/ },
  { label: 'setBlockToAir(', re: /\bsetBlockToAir\s*\(/ },
  { label: 'destroyBlock(', re: /\bdestroyBlock\s*\(/ },
  { label: 'removeBlock(', re: /\bremoveBlock\s*\(/ },
  { label: 'breakBlock(', re: /\bbreakBlock\s*\(/ },
];

const AUTO_CAPTURE_ALLOWLIST = new Set([
  'mods/fabric-26.3/src/client/java/com/hoshivel/srmc/fabric26/AutoCaptureController.java',
  'mods/forge-1.12.2/src/main/java/com/hoshivel/srmc/forge112/AutoCapture1122.java',
]);

const LEGACY_ARENA_TOKENS = [
  'SafeRestoreTracker',
  'leaveArena',
  'sr_arena_id',
  'data/sr/functions',
];

const DEVBOX_PATH_LEAKS = [
  '/home/' + 'antigravity',
  '.gem' + 'ini',
];

const files = walk(ROOT);
for (const f of files) {
  const rel = path.relative(ROOT, f).split(path.sep).join('/');
  if (f.endsWith('.mcfunction')) fail(`Forbidden .mcfunction file: ${rel}`);
  if (f.endsWith('.zip') && !rel.startsWith('docs/')) fail(`Forbidden .zip file: ${rel}`);

  if (/\.(java|kt|kts|gradle|mjs|sh|json|toml|info|yml|yaml|md)$/i.test(f)) {
    const content = fs.readFileSync(f, 'utf8');
    if (rel !== 'scripts/test-assets-and-sources.mjs') {
      for (const leak of DEVBOX_PATH_LEAKS) {
        if (content.includes(leak)) {
          fail(`Forbidden devbox path leak "${leak}" in ${rel}`);
        }
      }
    }
    if (rel.endsWith('.java') && !rel.includes('/test/')) {
      if (/\bimport\s+java\.awt\b/.test(content) || /\bimport\s+javax\.imageio\b/.test(content)) {
        fail(`Forbidden AWT/ImageIO import in ${rel}`);
      }
      if (rel.startsWith('mods/') && !AUTO_CAPTURE_ALLOWLIST.has(rel)) {
        for (const api of WORLD_TERRAIN_MUTATION_APIS) {
          if (api.re.test(content)) {
            fail(`Forbidden world-terrain mutation API "${api.label}" in shipped mod source ${rel}`);
          }
        }
        for (const token of LEGACY_ARENA_TOKENS) {
          if (content.includes(token)) {
            fail(`Forbidden legacy floating-island arena token "${token}" in shipped mod source ${rel}`);
          }
        }
      }
    }
    if (!rel.endsWith('verify-mod-jars.mjs') && !rel.endsWith('test-assets-and-sources.mjs') && !rel.endsWith('.md')) {
      for (const bad of FORBIDDEN) {
        if (content.includes(bad)) {
          fail(`Forbidden token "${bad}" in ${rel}`);
        }
      }
    }
  }
}

// 3. Zero npm dependencies check
const pkg = JSON.parse(fs.readFileSync(path.join(ROOT, 'package.json'), 'utf8'));
if (Object.keys(pkg.dependencies || {}).length > 0 || Object.keys(pkg.devDependencies || {}).length > 0) {
  fail('package.json must have zero dependencies and zero devDependencies');
}

if (failures > 0) {
  console.error(`Source audit FAILED (${failures} error(s)).`);
  process.exit(1);
}
console.log(`Source audit passed (${files.length} files scanned, zero legacy leftovers, zero deps).`);
