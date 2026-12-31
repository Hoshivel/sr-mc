#!/usr/bin/env node
// Generates bespoke hand-crafted pixel-art PNG assets for sr-mc v2.0.0.
// Pure Node built-ins (zero npm dependencies), 100% deterministic output.

import fs from 'node:fs';
import path from 'node:path';
import zlib from 'node:zlib';

const ROOT = path.resolve(import.meta.dirname, '..');
const MASTER_DIR = path.join(ROOT, 'assets', 'master');
const CORE_RES_DIR = path.join(ROOT, 'mods', 'core', 'src', 'main', 'resources', 'com', 'hoshivel', 'srmc', 'core');
const CHECK_ONLY = process.argv.includes('--check');

// --- CRC32 & PNG Encoder (RGBA8, deterministic zlib level 9) ---
const CRC_TABLE = new Uint32Array(256);
for (let i = 0; i < 256; i++) {
  let c = i;
  for (let k = 0; k < 8; k++) c = (c & 1) ? (0xedb88320 ^ (c >>> 1)) : (c >>> 1);
  CRC_TABLE[i] = c >>> 0;
}

function crc32(buf) {
  let c = 0xffffffff;
  for (let i = 0; i < buf.length; i++) c = CRC_TABLE[(c ^ buf[i]) & 0xff] ^ (c >>> 8);
  return (c ^ 0xffffffff) >>> 0;
}

function pngChunk(type, data) {
  const typeBuf = Buffer.from(type, 'ascii');
  const len = Buffer.alloc(4);
  len.writeUInt32BE(data.length, 0);
  const body = Buffer.concat([typeBuf, data]);
  const crc = Buffer.alloc(4);
  crc.writeUInt32BE(crc32(body), 0);
  return Buffer.concat([len, body, crc]);
}

function encodePng(img) {
  const { w, h, data } = img;
  const raw = Buffer.alloc((w * 4 + 1) * h);
  for (let y = 0; y < h; y++) {
    raw[y * (w * 4 + 1)] = 0; // filter: None
    data.copy(raw, y * (w * 4 + 1) + 1, y * w * 4, (y + 1) * w * 4);
  }
  const ihdr = Buffer.alloc(13);
  ihdr.writeUInt32BE(w, 0);
  ihdr.writeUInt32BE(h, 4);
  ihdr[8] = 8; // bit depth
  ihdr[9] = 6; // RGBA
  ihdr[10] = 0;
  ihdr[11] = 0;
  ihdr[12] = 0;
  const idat = zlib.deflateSync(raw, { level: 9 });
  return Buffer.concat([
    Buffer.from([137, 80, 78, 71, 13, 10, 26, 10]),
    pngChunk('IHDR', ihdr),
    pngChunk('IDAT', idat),
    pngChunk('IEND', Buffer.alloc(0)),
  ]);
}

// --- Deterministic PRNG ---
function rng(seed) {
  let s = seed >>> 0;
  return () => {
    s = (s + 0x6d2b79f5) >>> 0;
    let t = Math.imul(s ^ (s >>> 15), 1 | s);
    t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };
}

// --- Color & Drawing Helpers ---
function hex(str, alpha = 255) {
  const h = str.startsWith('#') ? str.slice(1) : str;
  const v = parseInt(h, 16);
  return [(v >> 16) & 255, (v >> 8) & 255, v & 255, alpha];
}

function mix(a, b, t) {
  const u = Math.max(0, Math.min(1, t));
  return [
    Math.round(a[0] + (b[0] - a[0]) * u),
    Math.round(a[1] + (b[1] - a[1]) * u),
    Math.round(a[2] + (b[2] - a[2]) * u),
    Math.round(a[3] + (b[3] - a[3]) * u),
  ];
}

class Canvas {
  constructor(w, h) {
    this.w = w;
    this.h = h;
    this.data = Buffer.alloc(w * h * 4);
  }
  px(x, y, c) {
    const ix = Math.round(x);
    const iy = Math.round(y);
    if (ix < 0 || iy < 0 || ix >= this.w || iy >= this.h) return;
    const i = (iy * this.w + ix) * 4;
    const sa = c[3] / 255;
    if (sa <= 0) return;
    if (sa >= 0.999) {
      this.data[i] = c[0];
      this.data[i + 1] = c[1];
      this.data[i + 2] = c[2];
      this.data[i + 3] = 255;
      return;
    }
    const da = this.data[i + 3] / 255;
    const oa = sa + da * (1 - sa);
    this.data[i] = Math.round((c[0] * sa + this.data[i] * da * (1 - sa)) / oa);
    this.data[i + 1] = Math.round((c[1] * sa + this.data[i + 1] * da * (1 - sa)) / oa);
    this.data[i + 2] = Math.round((c[2] * sa + this.data[i + 2] * da * (1 - sa)) / oa);
    this.data[i + 3] = Math.round(oa * 255);
  }
  get(x, y) {
    if (x < 0 || y < 0 || x >= this.w || y >= this.h) return [0, 0, 0, 0];
    const i = (y * this.w + x) * 4;
    return [this.data[i], this.data[i + 1], this.data[i + 2], this.data[i + 3]];
  }
  rect(x, y, w, h, c) {
    for (let dy = 0; dy < h; dy++) {
      for (let dx = 0; dx < w; dx++) this.px(x + dx, y + dy, c);
    }
  }
  strokeRect(x, y, w, h, c) {
    for (let dx = 0; dx < w; dx++) {
      this.px(x + dx, y, c);
      this.px(x + dx, y + h - 1, c);
    }
    for (let dy = 0; dy < h; dy++) {
      this.px(x, y + dy, c);
      this.px(x + w - 1, y + dy, c);
    }
  }
  disc(cx, cy, r, c) {
    const r2 = r * r;
    for (let y = Math.floor(cy - r); y <= Math.ceil(cy + r); y++) {
      for (let x = Math.floor(cx - r); x <= Math.ceil(cx + r); x++) {
        const dx = x - cx;
        const dy = y - cy;
        if (dx * dx + dy * dy <= r2) this.px(x, y, c);
      }
    }
  }
  ring(cx, cy, r, thickness, c) {
    const inner2 = (r - thickness) * (r - thickness);
    const outer2 = r * r;
    for (let y = Math.floor(cy - r - 1); y <= Math.ceil(cy + r + 1); y++) {
      for (let x = Math.floor(cx - r - 1); x <= Math.ceil(cx + r + 1); x++) {
        const d2 = (x - cx) * (x - cx) + (y - cy) * (y - cy);
        if (d2 >= inner2 && d2 <= outer2) this.px(x, y, c);
      }
    }
  }
  line(x0, y0, x1, y1, c) {
    let ix0 = Math.round(x0), iy0 = Math.round(y0);
    const ix1 = Math.round(x1), iy1 = Math.round(y1);
    const dx = Math.abs(ix1 - ix0), sx = ix0 < ix1 ? 1 : -1;
    const dy = -Math.abs(iy1 - iy0), sy = iy0 < iy1 ? 1 : -1;
    let err = dx + dy;
    for (;;) {
      this.px(ix0, iy0, c);
      if (ix0 === ix1 && iy0 === iy1) break;
      const e2 = 2 * err;
      if (e2 >= dy) { err += dy; ix0 += sx; }
      if (e2 <= dx) { err += dx; iy0 += sy; }
    }
  }
  poly(pts, c) {
    let minY = Infinity, maxY = -Infinity;
    for (const p of pts) { minY = Math.min(minY, p[1]); maxY = Math.max(maxY, p[1]); }
    for (let y = Math.floor(minY); y <= Math.ceil(maxY); y++) {
      const xs = [];
      for (let i = 0; i < pts.length; i++) {
        const a = pts[i], b = pts[(i + 1) % pts.length];
        if ((a[1] <= y && b[1] > y) || (b[1] <= y && a[1] > y)) {
          xs.push(a[0] + ((y - a[1]) / (b[1] - a[1])) * (b[0] - a[0]));
        }
      }
      xs.sort((u, v) => u - v);
      for (let i = 0; i + 1 < xs.length; i += 2) {
        for (let x = Math.ceil(xs[i]); x <= Math.floor(xs[i + 1]); x++) this.px(x, y, c);
      }
    }
  }
  blit(src, dx, dy) {
    for (let y = 0; y < src.h; y++) {
      for (let x = 0; x < src.w; x++) {
        const c = src.get(x, y);
        if (c[3] > 0) this.px(dx + x, dy + y, c);
      }
    }
  }
  outline(color) {
    const out = new Canvas(this.w, this.h);
    for (let y = 0; y < this.h; y++) {
      for (let x = 0; x < this.w; x++) {
        const c = this.get(x, y);
        if (c[3] > 0) continue;
        if (
          this.get(x - 1, y)[3] > 180 ||
          this.get(x + 1, y)[3] > 180 ||
          this.get(x, y - 1)[3] > 180 ||
          this.get(x, y + 1)[3] > 180
        ) {
          out.px(x, y, color);
        }
      }
    }
    out.blit(this, 0, 0);
    this.data = out.data;
  }
  // Draw an ASCII pixel grid with a palette map for super crisp pixel-art icons
  sprite(rows, pal, ox = 0, oy = 0) {
    for (let y = 0; y < rows.length; y++) {
      const row = rows[y];
      for (let x = 0; x < row.length; x++) {
        const ch = row[x];
        if (ch === '.' || ch === ' ') continue;
        const c = pal[ch];
        if (c) this.px(ox + x, oy + y, c);
      }
    }
  }
}

// --- Shared Astral Palette ---
const P = {
  ink: hex('#0b0f1b'),
  obsDark: hex('#111626'),
  obsMid: hex('#1b2338'),
  obsHi: hex('#2b3654'),
  obsRim: hex('#3c4b70'),
  brassDeep: hex('#5b4118'),
  brassDark: hex('#866126'),
  brassMid: hex('#be9243'),
  brassHi: hex('#e5c372'),
  brassGlow: hex('#fff0b3'),
  tealDeep: hex('#0b3545'),
  tealMid: hex('#18748b'),
  tealHi: hex('#43cbe0'),
  tealGlow: hex('#b5ffff'),
  fireDeep: hex('#5c1711'),
  fireMid: hex('#cc3e1d'),
  fireHi: hex('#ff8c24'),
  fireGlow: hex('#ffe670'),
  frostDeep: hex('#16385e'),
  frostMid: hex('#2d74b8'),
  frostHi: hex('#73c9ff'),
  frostGlow: hex('#e6f7ff'),
  voidDeep: hex('#1f1236'),
  voidMid: hex('#4c2685'),
  voidHi: hex('#9d5eff'),
  voidGlow: hex('#e2c4ff'),
  leafDeep: hex('#193d2d'),
  leafMid: hex('#2e7a48'),
  leafHi: hex('#64bd65'),
  leafGlow: hex('#b5eb8d'),
  sandDeep: hex('#6b522c'),
  sandMid: hex('#b38b4d'),
  sandHi: hex('#e0c27e'),
  white: hex('#f6f8ff'),
};

// 1. Astral Sandbox Table — Top (32x32)
function makeTableTop() {
  const c = new Canvas(32, 32);
  const r = rng(101);
  for (let y = 0; y < 32; y++) {
    for (let x = 0; x < 32; x++) {
      const n = r();
      c.px(x, y, n < 0.25 ? P.obsDark : n < 0.78 ? P.obsMid : P.obsHi);
    }
  }
  // Ornate brass frame
  c.strokeRect(0, 0, 32, 32, P.brassDeep);
  c.strokeRect(1, 1, 30, 30, P.brassMid);
  c.strokeRect(2, 2, 28, 28, P.brassHi);
  c.strokeRect(3, 3, 26, 26, P.brassDark);
  // Corner rivets
  for (const [cx, cy] of [[1, 1], [30, 1], [1, 30], [30, 30], [4, 4], [27, 4], [4, 27], [27, 27]]) {
    c.px(cx, cy, P.brassGlow);
  }
  // Recessed celestial star map pool
  const cx = 15.5, cy = 15.5;
  for (let y = 4; y < 28; y++) {
    for (let x = 4; x < 28; x++) {
      const d = Math.hypot(x - cx, y - cy);
      if (d <= 10.6) {
        const t = d / 10.6;
        let col = mix(P.tealHi, P.tealDeep, t * t);
        if (d < 3.6) col = mix(P.tealGlow, P.tealHi, d / 3.6);
        if (r() < 0.05 && d > 3) col = P.brassGlow;
        c.px(x, y, col);
      }
    }
  }
  // Engraved brass astrolabe rings
  c.ring(cx, cy, 11.2, 1.05, P.brassMid);
  c.ring(cx, cy, 7.6, 0.85, P.brassHi);
  // Cardinal crosshair bars (symmetric 2px centered)
  c.rect(15, 3, 2, 9, P.brassMid);
  c.rect(15, 20, 2, 9, P.brassMid);
  c.rect(3, 15, 9, 2, P.brassMid);
  c.rect(20, 15, 9, 2, P.brassMid);
  c.line(15, 3, 15, 11, P.brassHi);
  c.line(16, 20, 16, 28, P.brassHi);
  c.line(3, 15, 11, 15, P.brassHi);
  c.line(20, 16, 28, 16, P.brassHi);
  // Diagonal compass rays
  for (let i = 1; i < 8; i += 2) {
    const a = (i * Math.PI) / 4;
    c.line(cx + Math.cos(a) * 4.2, cy + Math.sin(a) * 4.2, cx + Math.cos(a) * 9.8, cy + Math.sin(a) * 9.8, P.brassDark);
  }
  // Center luminous diamond core
  c.poly([[15.5, 11.5], [19.5, 15.5], [15.5, 19.5], [11.5, 15.5]], P.tealGlow);
  c.poly([[15.5, 13], [18, 15.5], [15.5, 18], [13, 15.5]], P.brassGlow);
  c.px(15, 15, P.white);
  c.px(16, 15, P.white);
  c.px(15, 16, P.white);
  c.px(16, 16, P.white);
  return c;
}

// 2. Astral Sandbox Table — Side (32x32)
function makeTableSide() {
  const c = new Canvas(32, 32);
  const r = rng(202);
  // Stone/obsidian base
  for (let y = 0; y < 32; y++) {
    for (let x = 0; x < 32; x++) {
      const shade = y < 5 ? P.obsHi : y > 26 ? P.obsDark : (r() < 0.3 ? P.obsDark : P.obsMid);
      c.px(x, y, shade);
    }
  }
  // Top brass cornice
  c.rect(0, 0, 32, 1, P.brassGlow);
  c.rect(0, 1, 32, 2, P.brassHi);
  c.rect(0, 3, 32, 2, P.brassMid);
  c.rect(0, 5, 32, 1, P.brassDeep);
  // Cyan rune band inlaid across frieze
  for (let x = 3; x < 29; x += 4) {
    c.rect(x, 2, 2, 1, P.tealGlow);
    c.px(x, 3, P.tealHi);
  }
  // Side brass pilasters
  for (const px of [0, 30]) {
    c.rect(px, 6, 2, 20, P.brassDark);
    c.rect(px === 0 ? 1 : 30, 6, 1, 20, P.brassMid);
  }
  // Three symmetric arched recessed glowing alcoves
  for (const ax of [4, 13, 22]) {
    c.rect(ax, 10, 6, 15, P.ink);
    c.strokeRect(ax - 1, 9, 8, 17, P.brassMid);
    c.px(ax - 1, 9, P.brassHi);
    c.px(ax + 6, 9, P.brassHi);
    for (let y = 11; y < 24; y++) {
      for (let x = ax + 1; x < ax + 5; x++) {
        const t = (y - 11) / 13;
        c.px(x, y, mix(P.tealDeep, P.tealHi, 0.25 + 0.55 * (1 - Math.abs(t - 0.5) * 2)));
      }
    }
    // Tiny hanging star rune inside alcove
    c.rect(ax + 2, 14, 2, 2, P.brassGlow);
    c.px(ax + 2, 16, P.tealGlow);
    c.px(ax + 3, 16, P.tealGlow);
    c.rect(ax + 1, 17, 4, 1, P.brassHi);
    c.rect(ax + 2, 19, 2, 4, P.tealGlow);
  }
  // Bottom pedestal brass band
  c.rect(0, 26, 32, 1, P.brassHi);
  c.rect(0, 27, 32, 3, P.brassDark);
  c.rect(0, 30, 32, 2, P.brassDeep);
  // Corner feet highlights
  c.rect(0, 27, 5, 4, P.brassMid);
  c.rect(1, 27, 3, 1, P.brassGlow);
  c.rect(27, 27, 5, 4, P.brassMid);
  c.rect(28, 27, 3, 1, P.brassGlow);
  return c;
}

// 3. Astral Sandbox Table — Bottom (32x32)
function makeTableBottom() {
  const c = new Canvas(32, 32);
  const r = rng(303);
  for (let y = 0; y < 32; y++) {
    for (let x = 0; x < 32; x++) {
      c.px(x, y, r() < 0.35 ? P.ink : P.obsDark);
    }
  }
  c.strokeRect(0, 0, 32, 32, P.brassDeep);
  c.strokeRect(2, 2, 28, 28, P.brassDark);
  c.line(2, 2, 29, 29, P.brassDeep);
  c.line(29, 2, 2, 29, P.brassDeep);
  c.ring(15.5, 15.5, 7, 1.2, P.brassMid);
  c.disc(15.5, 15.5, 3, P.tealDeep);
  c.disc(15.5, 15.5, 1.4, P.tealHi);
  return c;
}

// 4. Astral Astrolabe Item (32x32 transparent)
function makeAstrolabe() {
  const c = new Canvas(32, 32);
  // Top hanging bail ring
  c.ring(15.5, 3.5, 2.8, 1.1, P.brassHi);
  c.rect(14, 6, 3, 2, P.brassMid);
  // Outer graduated brass meridian ring
  c.ring(15.5, 17, 11.2, 1.8, P.brassMid);
  c.ring(15.5, 17, 11.2, 0.85, P.brassHi);
  // Cardinal studs
  for (const [x, y] of [[15, 6], [16, 6], [15, 28], [16, 28], [4, 17], [27, 17]]) {
    c.rect(x, y, 1, 1, P.brassGlow);
  }
  // Tilted inner armillary ellipse 1
  for (let i = 0; i < 120; i++) {
    const a = (i / 120) * Math.PI * 2;
    const x = Math.cos(a) * 8.6;
    const y = Math.sin(a) * 3.8;
    const rx = x * Math.cos(-0.6) - y * Math.sin(-0.6);
    const ry = x * Math.sin(-0.6) + y * Math.cos(-0.6);
    c.px(15.5 + rx, 17 + ry, Math.sin(a) < 0 ? P.brassDark : P.brassHi);
  }
  // Tilted inner armillary ellipse 2
  for (let i = 0; i < 120; i++) {
    const a = (i / 120) * Math.PI * 2;
    const x = Math.cos(a) * 8.2;
    const y = Math.sin(a) * 3.4;
    const rx = x * Math.cos(0.75) - y * Math.sin(0.75);
    const ry = x * Math.sin(0.75) + y * Math.cos(0.75);
    c.px(15.5 + rx, 17 + ry, P.brassMid);
  }
  // Glowing sapphire-teal core lens
  c.disc(15.5, 17, 4.4, P.tealDeep);
  c.disc(15.5, 17, 3.3, P.tealMid);
  c.disc(15.5, 17, 2.2, P.tealHi);
  // Star glint in center
  c.line(15.5, 13.5, 15.5, 20.5, P.tealGlow);
  c.line(12, 17, 19, 17, P.tealGlow);
  c.px(15, 16, P.white);
  c.px(16, 17, P.white);
  // Tiny orbital star gems
  c.rect(24, 9, 2, 2, P.fireHi);
  c.px(24, 9, P.fireGlow);
  c.rect(6, 24, 2, 2, P.frostHi);
  c.px(6, 24, P.frostGlow);
  c.outline(P.ink);
  return c;
}

// 5. Elemental Wand Item (32x32 transparent)
function makeWand() {
  const c = new Canvas(32, 32);
  // Diagonal dark obsidian staff wrapped with high-contrast brass spiral bands
  for (let t = 0; t <= 18; t++) {
    const x = 4 + t;
    const y = 27 - t;
    c.rect(x - 1, y - 1, 2, 2, P.obsMid);
    const band = t % 4;
    if (band === 0) {
      c.px(x, y, P.brassGlow);
      c.px(x - 1, y, P.brassHi);
      c.px(x, y - 1, P.brassMid);
    } else if (band === 1) {
      c.px(x - 1, y + 1, P.brassMid);
      c.px(x, y, P.brassDark);
    } else {
      c.px(x, y, P.obsHi);
      c.px(x - 1, y + 1, P.obsDark);
    }
  }
  // Pommel gem
  c.disc(4.5, 26.5, 2.4, P.brassMid);
  c.px(4, 26, P.tealGlow);
  c.px(5, 25, P.brassGlow);
  // Ornate brass winged collar
  c.poly([[18, 9], [23, 14], [21, 16], [16, 11]], P.brassHi);
  c.line(17, 8, 22, 6, P.brassGlow);
  c.line(23, 14, 26, 11, P.brassMid);
  // Floating dual-element prism tip
  c.poly([[25.5, 2], [29.5, 6.5], [25.5, 11], [21.5, 6.5]], P.tealHi);
  c.poly([[25.5, 3.2], [28.2, 6.5], [25.5, 9.8], [22.8, 6.5]], P.tealGlow);
  c.poly([[25.5, 4.5], [27, 6.5], [25.5, 8.5], [24, 6.5]], P.white);
  // Orbiting ember & frost sparks
  c.rect(17, 3, 2, 2, P.fireHi);
  c.px(17, 3, P.fireGlow);
  c.rect(28, 13, 2, 2, P.frostHi);
  c.px(28, 13, P.frostGlow);
  c.px(21, 1, P.brassGlow);
  c.px(30, 3, P.voidGlow);
  c.outline(P.ink);
  return c;
}

// 6. Diorama White Tint Texture (16x16)
function makeDioramaWhite() {
  const c = new Canvas(16, 16);
  for (let y = 0; y < 16; y++) {
    for (let x = 0; x < 16; x++) {
      const edge = x === 0 || y === 0 || x === 15 || y === 15;
      const hi = x === 1 || y === 1;
      const v = edge ? 218 : hi ? 255 : 242;
      c.px(x, y, [v, v, v, 255]);
    }
  }
  return c;
}

// 7. Mod Pack Icon (128x128) — Celestial Floating Island + Shattered Realms Tree
function makePackIcon() {
  const c = new Canvas(128, 128);
  const r = rng(777);
  // Midnight celestial sky gradient
  for (let y = 0; y < 128; y++) {
    const t = y / 127;
    const base = t < 0.5 ? mix(hex('#0a0e22'), hex('#142442'), t * 2) : mix(hex('#142442'), hex('#1a1230'), (t - 0.5) * 2);
    for (let x = 0; x < 128; x++) c.px(x, y, base);
  }
  // Soft nebula glow behind island
  for (let y = 0; y < 128; y++) {
    for (let x = 0; x < 128; x++) {
      const d1 = Math.hypot(x - 64, y - 56);
      if (d1 < 54) c.px(x, y, hex('#239ab3', Math.round((1 - d1 / 54) * 78)));
      const d2 = Math.hypot(x - 86, y - 40);
      if (d2 < 36) c.px(x, y, hex('#ff8c24', Math.round((1 - d2 / 36) * 44)));
      const d3 = Math.hypot(x - 38, y - 46);
      if (d3 < 38) c.px(x, y, hex('#8f54f5', Math.round((1 - d3 / 38) * 52)));
    }
  }
  // Star field
  for (let i = 0; i < 95; i++) {
    const sx = Math.floor(r() * 128), sy = Math.floor(r() * 128);
    const bright = r() > 0.72;
    c.px(sx, sy, bright ? P.brassGlow : hex('#b8d4ff', 170));
    if (bright && r() > 0.5) {
      c.px(sx - 1, sy, hex('#b8d4ff', 110));
      c.px(sx + 1, sy, hex('#b8d4ff', 110));
      c.px(sx, sy - 1, hex('#b8d4ff', 110));
      c.px(sx, sy + 1, hex('#b8d4ff', 110));
    }
  }
  // Ornate rotating brass astrolabe halo
  c.ring(64, 62, 50, 3.2, P.brassDark);
  c.ring(64, 62, 50, 1.8, P.brassHi);
  c.ring(64, 62, 43, 1.0, P.tealHi);
  for (let i = 0; i < 16; i++) {
    const a = (i * Math.PI) / 8;
    const x0 = 64 + Math.cos(a) * 45;
    const y0 = 62 + Math.sin(a) * 45;
    const x1 = 64 + Math.cos(a) * (i % 4 === 0 ? 56 : 52);
    const y1 = 62 + Math.sin(a) * (i % 4 === 0 ? 56 : 52);
    c.line(x0, y0, x1, y1, P.brassGlow);
  }
  // Extruded floating island under-rock
  c.poly([[24, 68], [64, 88], [104, 68], [90, 96], [74, 108], [64, 118], [52, 104], [38, 92]], hex('#1e2438'));
  c.poly([[24, 68], [64, 88], [64, 118], [52, 104], [38, 92]], hex('#151a2b'));
  c.poly([[64, 88], [104, 68], [90, 96], [74, 108], [64, 118]], hex('#28324f'));
  // Left frost terrace & right ember terrace
  c.poly([[22, 66], [64, 46], [106, 66], [64, 86]], P.leafMid);
  c.poly([[22, 66], [64, 46], [64, 66], [42, 76]], P.frostMid);
  c.poly([[28, 66], [56, 52], [58, 62], [38, 72]], P.frostHi);
  c.poly([[64, 46], [106, 66], [84, 76], [64, 66]], P.fireDeep);
  c.poly([[74, 54], [99, 66], [82, 74], [69, 65]], P.fireHi);
  c.poly([[82, 60], [92, 65], [84, 69]], P.fireGlow);
  // Central emerald moss courtyard
  c.poly([[44, 65], [64, 55], [84, 65], [64, 75]], P.leafHi);
  // Cascading cyan waterfall over front lip
  c.poly([[52, 79], [60, 83], [59, 112], [54, 108]], P.tealHi);
  c.poly([[55, 81], [58, 82], [57, 110], [55, 108]], P.tealGlow);
  // Shattered Realms Tree (碎界樹) rising from center
  c.poly([[60, 66], [68, 66], [66, 44], [62, 44]], P.brassDark);
  c.poly([[62, 65], [64, 65], [64, 44], [62, 44]], P.brassHi);
  // Sweeping crystalline canopy
  c.disc(64, 38, 14, P.tealMid);
  c.disc(53, 41, 10, P.frostMid);
  c.disc(75, 41, 10, P.voidMid);
  c.disc(64, 34, 11, P.tealHi);
  c.disc(54, 38, 7, P.frostHi);
  c.disc(74, 38, 7, P.voidHi);
  c.disc(64, 32, 6, P.tealGlow);
  c.disc(64, 30, 3, P.white);
  // Floating glowing crystal shards around canopy
  for (const [fx, fy, col] of [[38, 32, P.frostGlow], [90, 32, P.fireGlow], [46, 20, P.tealGlow], [82, 22, P.voidGlow]]) {
    c.poly([[fx, fy - 4], [fx + 3, fy], [fx, fy + 4], [fx - 3, fy]], col);
  }
  // Ornate brass corner frame
  c.strokeRect(1, 1, 126, 126, P.brassDark);
  c.strokeRect(3, 3, 122, 122, P.brassHi);
  for (const [kx, ky] of [[2, 2], [122, 2], [2, 122], [122, 122]]) {
    c.rect(kx, ky, 4, 4, P.brassGlow);
  }
  return c;
}

// 8. Master Sprite Sheet Atlas (256x256, 16x16 grid of 16x16 cells)
function makeSpriteSheet() {
  const s = new Canvas(256, 256);
  const put = (cx, cy, fn) => {
    const cell = new Canvas(16, 16);
    fn(cell);
    s.blit(cell, cx * 16, cy * 16);
  };

  // --- Row 0: Terrain Material Swatches (16x16) ---
  const texNoise = (cell, seed, colors) => {
    const r = rng(seed);
    for (let y = 0; y < 16; y++) {
      for (let x = 0; x < 16; x++) {
        cell.px(x, y, colors[Math.floor(r() * colors.length)]);
      }
    }
  };
  put(0, 0, (c) => texNoise(c, 1, [P.ink, P.obsDark]));
  put(1, 0, (c) => { texNoise(c, 2, [P.leafMid, P.leafMid, P.leafHi, P.leafDeep]); c.px(3, 5, P.leafGlow); c.px(11, 10, P.leafGlow); });
  put(2, 0, (c) => { texNoise(c, 3, [P.leafDeep, P.leafMid, P.leafDeep]); c.disc(5, 6, 3, P.leafHi); c.disc(11, 10, 3, P.leafHi); });
  put(3, 0, (c) => { texNoise(c, 4, [P.frostGlow, hex('#d7ecff'), hex('#c0e0ff')]); c.px(4, 3, P.white); c.px(12, 9, P.white); });
  put(4, 0, (c) => { texNoise(c, 5, [P.tealMid, P.tealHi, P.tealDeep]); c.line(2, 5, 6, 5, P.tealGlow); c.line(8, 11, 13, 11, P.tealGlow); });
  put(5, 0, (c) => { texNoise(c, 6, [hex('#b8dce8'), hex('#e6f5fa'), P.white]); });
  put(6, 0, (c) => { texNoise(c, 7, [P.fireDeep, P.fireMid, P.fireHi]); c.rect(4, 6, 3, 3, P.fireGlow); c.rect(10, 3, 2, 2, P.fireGlow); });
  put(7, 0, (c) => { texNoise(c, 8, [hex('#4a5568'), hex('#637085'), hex('#374151')]); c.line(0, 8, 15, 8, hex('#2d3748')); });
  put(8, 0, (c) => { texNoise(c, 9, [P.sandMid, P.sandHi, P.sandDeep]); });
  put(9, 0, (c) => { texNoise(c, 10, [P.obsMid, P.obsHi]); c.strokeRect(2, 2, 12, 12, P.brassMid); c.rect(6, 6, 4, 4, P.tealHi); });
  put(10, 0, (c) => { texNoise(c, 11, [P.frostMid, P.frostHi, P.frostGlow]); c.line(2, 2, 12, 12, P.white); });
  put(11, 0, (c) => { texNoise(c, 12, [hex('#262020'), hex('#3d2f2b'), hex('#1a1414')]); c.px(6, 7, P.fireMid); c.px(11, 4, P.fireHi); });
  put(12, 0, (c) => { texNoise(c, 13, [P.leafMid, P.tealDeep]); c.rect(6, 6, 4, 4, P.tealGlow); });
  put(13, 0, (c) => { texNoise(c, 14, [P.sandDeep, P.fireDeep]); c.rect(4, 4, 8, 8, P.fireHi); c.rect(6, 6, 4, 4, P.brassGlow); });
  put(14, 0, (c) => { texNoise(c, 15, [P.frostDeep, P.obsMid]); c.rect(4, 4, 8, 8, P.frostHi); c.rect(6, 6, 4, 4, P.frostGlow); });
  put(15, 0, (c) => { texNoise(c, 16, [P.voidDeep, P.obsMid]); c.rect(4, 4, 8, 8, P.voidHi); c.rect(6, 6, 4, 4, P.voidGlow); });

  // --- Row 1: Crisp Character, Enemy & Prop Sprites (16x16 transparent) ---
  // (0,1) Hero: Hakuto (白棠 - Frost)
  put(0, 1, (c) => {
    c.sprite([
      '......WWWW......',
      '.....WCCCCW.....',
      '.....WSSSW.G....',
      '.....WKEKW.C....',
      '....CCBBBBCC.B..',
      '...CCWWBBWWC.B..',
      '...CCWCCCCWC.B..',
      '....CWCCCCW..B..',
      '....CWWCCWW..B..',
      '...CCWWCCWWC.B..',
      '...CWCC..CCW.B..',
      '...CWCC..CCW.B..',
      '....CCC..CCC....',
      '....BB....BB....',
      '................',
      '................',
    ], { W: P.white, C: P.frostHi, S: hex('#ffe4cf'), K: P.ink, E: P.tealHi, B: P.brassMid, G: P.tealGlow });
    c.outline(P.ink);
  });
  // (1,1) Hero: Sekien (赤炎 - Fire)
  put(1, 1, (c) => {
    c.sprite([
      '......Y..Y......',
      '.....YRYYRY.Y...',
      '.....RRRRRR.G...',
      '.....RSSSR..B...',
      '....RRKRRK..B...',
      '...RGGYYYYG.B...',
      '...RRGRRRRG.B...',
      '...RRGYYYYG.B...',
      '..RRRRRRRRR.B...',
      '..RR.RYYYYR.B...',
      '.....RRRRRR.B...',
      '.....RR..RR.....',
      '.....GG..GG.....',
      '.....BB..BB.....',
      '................',
      '................',
    ], { R: P.fireMid, Y: P.fireHi, G: P.brassGlow, S: hex('#ffdfc4'), K: P.ink, B: P.brassDark });
    c.outline(P.ink);
  });
  // (2,1) Hero: Shadow (暗影 - Void)
  put(2, 1, (c) => {
    c.sprite([
      '......VVVV......',
      '.....VPPPPPV....',
      '....VPDDDDPV....',
      '....VDPGGPDV....',
      '....VVDDDDVV..G.',
      '..G..VPPPPPV.V..',
      '...V.VDDDDDV.V..',
      '...V.VVPPPVV....',
      '....VVDDDDVVV...',
      '...VVVPPPPVVV...',
      '...VVDD..DDVV...',
      '...VVDD..DDVV...',
      '....VV....VV....',
      '................',
      '................',
      '................',
    ], { V: P.voidDeep, P: P.voidMid, D: P.obsDark, G: P.voidGlow });
    c.outline(P.ink);
  });
  // (3,1) Enemy: Ember Brute
  put(3, 1, (c) => {
    c.sprite([
      '...R........R...',
      '..RFR.FFFF.RFR..',
      '...RRFFFFFFRR...',
      '...RFFKYYKFFR...',
      '..RRFFFFFFFFRR..',
      '..RFFYYYYYYFFR..',
      '..RFFFRRRRFFFR..',
      '..R.RRRRRRRR.R..',
      '....RRFFFFRR....',
      '...RRRFFFFRRR...',
      '...RRR.RR.RRR...',
      '...RR..RR..RR...',
      '................',
      '................',
      '................',
      '................',
    ], { R: P.fireDeep, F: P.fireMid, Y: P.fireGlow, K: P.ink });
    c.outline(P.ink);
  });
  // (4,1) Enemy: Frost Sentinel
  put(4, 1, (c) => {
    c.sprite([
      '.....CCCCCC.....',
      '....CWWCCWWC....',
      '...CCBBBBBBCC...',
      '...CBBCGGCBBC...',
      '..CCCBBBBBBCCC..',
      '..CWWBCCCCBWWC..',
      '..CWWBCCCCBWWC..',
      '..CCCBBCCBBCCC..',
      '...CCBBBBBBCC...',
      '....CBB..BBC....',
      '....CBB..BBC....',
      '....CCC..CCC....',
      '................',
      '................',
      '................',
      '................',
    ], { C: P.frostMid, W: P.frostGlow, B: P.frostDeep, G: P.tealGlow });
    c.outline(P.ink);
  });
  // (5,1) Enemy: Rift Stalker
  put(5, 1, (c) => {
    c.sprite([
      '......V..V......',
      '.....VVVVVV.....',
      '....VPPGGPPV....',
      '...VVPPPPPPVV...',
      '..VVVDDDDDDVVV..',
      '..V.VVPPPPVV.V..',
      '.V..VVVVVVVV..V.',
      '.....VV..VV.....',
      '....VV....VV....',
      '....V..V...V....',
      '...V...V....V...',
      '................',
      '................',
      '................',
      '................',
      '................',
    ], { V: P.voidDeep, P: P.voidHi, G: P.voidGlow, D: P.ink });
    c.outline(P.ink);
  });
  // (6,1) Boss: Astral Colossus
  put(6, 1, (c) => {
    c.sprite([
      '..G..G.GG.G..G..',
      '...G.BBBBBB.G...',
      '...BBDDDDDDBB...',
      '..BBDGGDDGGDBB..',
      '.BBBBBBBBBBBBBB.',
      '.BDDBTTGGTTBDDB.',
      '.BDDBTTTTTTBDDB.',
      '..BBDDDDDDDDBB..',
      '..BB.BBTTBB.BB..',
      '..BB.BDDDDD.BB..',
      '.....BDDDDD.....',
      '....BBB..BBB....',
      '....BBB..BBB....',
      '....GGG..GGG....',
      '................',
      '................',
    ], { G: P.brassGlow, B: P.brassMid, D: P.obsDark, T: P.tealHi });
    c.outline(P.ink);
  });
  // (7,1)-(9,1) Faction Banners / Settlers
  const drawSettler = (c, main, hi) => {
    c.sprite([
      '......BBBBB.....',
      '......BMMMB.....',
      '......BHHHB.....',
      '......BMMMB.....',
      '......BBBBB.....',
      '......B.........',
      '....WWBWW.......',
      '....WMMMW.......',
      '....WMMMW.......',
      '.....MMM........',
      '.....D.D........',
      '.....D.D........',
      '................',
      '................',
      '................',
      '................',
    ], { B: P.brassHi, M: main, H: hi, W: P.white, D: P.obsDark });
    c.outline(P.ink);
  };
  put(7, 1, (c) => drawSettler(c, P.fireMid, P.fireGlow));
  put(8, 1, (c) => drawSettler(c, P.frostMid, P.frostGlow));
  put(9, 1, (c) => drawSettler(c, P.voidMid, P.voidGlow));

  // (10,1) Lush Pine Tree
  put(10, 1, (c) => {
    c.poly([[8, 1], [13, 7], [3, 7]], P.leafHi);
    c.poly([[8, 4], [14, 10], [2, 10]], P.leafMid);
    c.poly([[8, 7], [15, 12], [1, 12]], P.leafDeep);
    c.rect(7, 12, 2, 3, P.brassDark);
    c.outline(P.ink);
  });
  // (11,1) Snow Pine
  put(11, 1, (c) => {
    c.poly([[8, 1], [13, 7], [3, 7]], P.white);
    c.poly([[8, 4], [14, 10], [2, 10]], P.frostGlow);
    c.poly([[8, 7], [15, 12], [1, 12]], P.frostMid);
    c.rect(7, 12, 2, 3, P.brassDark);
    c.outline(P.ink);
  });
  // (12,1) Burning Tree
  put(12, 1, (c) => {
    c.poly([[8, 1], [13, 8], [3, 8]], P.fireGlow);
    c.poly([[8, 4], [14, 11], [2, 11]], P.fireHi);
    c.poly([[8, 7], [13, 12], [3, 12]], P.fireMid);
    c.rect(7, 12, 2, 3, P.ink);
    c.outline(P.ink);
  });
  // (13,1) Miniature World Tree (碎界樹)
  put(13, 1, (c) => {
    c.disc(8, 5, 5, P.tealHi);
    c.disc(4, 6, 3, P.frostHi);
    c.disc(12, 6, 3, P.voidHi);
    c.disc(8, 4, 3, P.tealGlow);
    c.rect(7, 9, 2, 5, P.brassHi);
    c.rect(6, 13, 4, 2, P.brassMid);
    c.px(8, 4, P.white);
    c.outline(P.ink);
  });
  // (14,1) Mana Crystal
  put(14, 1, (c) => {
    c.poly([[8, 1], [12, 7], [8, 14], [4, 7]], P.tealHi);
    c.poly([[8, 3], [10, 7], [8, 12], [6, 7]], P.tealGlow);
    c.px(7, 5, P.white);
    c.outline(P.ink);
  });
  // (15,1) Cloud Puff
  put(15, 1, (c) => {
    c.disc(5, 9, 3.5, P.frostGlow);
    c.disc(9, 8, 4, P.white);
    c.disc(12, 10, 2.5, P.frostGlow);
    c.rect(4, 10, 8, 3, hex('#b6cfe8'));
  });

  // --- Row 2: Element / Brush / Card Icons (16x16 transparent) ---
  put(0, 2, (c) => { // Fire
    c.poly([[8, 1], [13, 8], [11, 14], [5, 14], [3, 8]], P.fireMid);
    c.poly([[8, 4], [11, 9], [9, 13], [7, 13], [5, 9]], P.fireHi);
    c.poly([[8, 7], [10, 11], [8, 13], [6, 11]], P.fireGlow);
    c.outline(P.ink);
  });
  put(1, 2, (c) => { // Frost
    c.line(8, 2, 8, 14, P.frostGlow);
    c.line(2, 8, 14, 8, P.frostGlow);
    c.line(4, 4, 12, 12, P.frostHi);
    c.line(12, 4, 4, 12, P.frostHi);
    c.rect(7, 7, 2, 2, P.white);
    c.outline(P.ink);
  });
  put(2, 2, (c) => { // Water/Rain
    c.poly([[8, 1], [13, 9], [11, 14], [5, 14], [3, 9]], P.tealHi);
    c.rect(6, 7, 2, 4, P.tealGlow);
    c.px(6, 6, P.white);
    c.outline(P.ink);
  });
  put(3, 2, (c) => { // Wind/Push
    c.line(2, 5, 12, 5, P.tealGlow); c.px(11, 3, P.tealHi); c.px(12, 4, P.tealHi);
    c.line(3, 8, 14, 8, P.white);
    c.line(2, 11, 11, 11, P.frostHi); c.px(10, 13, P.frostMid);
    c.outline(P.ink);
  });
  put(4, 2, (c) => { // Lightning
    c.poly([[9, 1], [4, 8], [8, 8], [6, 15], [13, 7], [9, 7]], P.fireGlow);
    c.outline(P.ink);
  });
  put(5, 2, (c) => { // Shadow/Rift
    c.ring(8, 8, 5.5, 1.8, P.voidHi);
    c.disc(8, 8, 3.2, P.voidDeep);
    c.poly([[8, 4], [10, 8], [8, 12], [6, 8]], P.voidGlow);
    c.outline(P.ink);
  });
  put(6, 2, (c) => { // Growth/Forest
    c.poly([[8, 2], [13, 8], [9, 12], [7, 12], [3, 8]], P.leafHi);
    c.rect(7, 10, 2, 4, P.brassDark);
    c.px(7, 5, P.leafGlow);
    c.outline(P.ink);
  });
  put(7, 2, (c) => { // Raise/Mountain
    c.poly([[8, 2], [14, 13], [2, 13]], hex('#7d8aa3'));
    c.poly([[8, 2], [11, 7], [5, 7]], P.white);
    c.outline(P.ink);
  });
  put(8, 2, (c) => { // Lower/Carve
    c.poly([[2, 4], [14, 4], [8, 13]], P.brassMid);
    c.poly([[4, 5], [12, 5], [8, 11]], P.obsHi);
    c.outline(P.ink);
  });
  put(9, 2, (c) => drawSettler(c, P.fireMid, P.fireGlow));
  put(10, 2, (c) => drawSettler(c, P.frostMid, P.frostGlow));
  put(11, 2, (c) => drawSettler(c, P.voidMid, P.voidGlow));
  put(12, 2, (c) => { // Meteor
    c.disc(9, 9, 4, P.fireMid);
    c.disc(10, 10, 2.5, P.fireGlow);
    c.line(2, 2, 8, 8, P.fireHi);
    c.line(4, 2, 9, 7, P.fireGlow);
    c.outline(P.ink);
  });
  put(13, 2, (c) => { // Shield
    c.poly([[3, 2], [13, 2], [13, 9], [8, 14], [3, 9]], P.frostMid);
    c.poly([[5, 4], [11, 4], [11, 8], [8, 12], [5, 8]], P.frostHi);
    c.rect(7, 5, 2, 5, P.white);
    c.outline(P.ink);
  });
  put(14, 2, (c) => { // Sword
    c.line(3, 13, 12, 4, P.white);
    c.line(4, 13, 13, 4, P.frostHi);
    c.line(4, 8, 8, 12, P.brassHi);
    c.rect(2, 12, 2, 2, P.brassMid);
    c.outline(P.ink);
  });
  put(15, 2, (c) => { // Star/Mana
    c.poly([[8, 1], [10, 6], [15, 8], [10, 10], [8, 15], [6, 10], [1, 8], [6, 6]], P.brassGlow);
    c.rect(7, 7, 2, 2, P.white);
    c.outline(P.ink);
  });

  // --- Row 3: UI Ornaments, Intents & Controls ---
  put(0, 3, (c) => { c.line(3, 13, 13, 3, P.fireHi); c.line(3, 3, 13, 13, P.fireGlow); c.outline(P.ink); });
  put(1, 3, (c) => { c.disc(8, 8, 5, P.fireMid); c.disc(8, 8, 3, P.fireGlow); c.outline(P.ink); });
  put(2, 3, (c) => { c.poly([[3, 2], [13, 2], [13, 9], [8, 14], [3, 9]], P.tealHi); c.outline(P.ink); });
  put(3, 3, (c) => { c.line(2, 8, 13, 8, P.brassGlow); c.poly([[9, 4], [14, 8], [9, 12]], P.brassHi); c.outline(P.ink); });
  put(4, 3, (c) => { c.rect(0, 0, 10, 2, P.brassHi); c.rect(0, 0, 2, 10, P.brassHi); c.rect(2, 2, 3, 3, P.brassGlow); });
  put(5, 3, (c) => { c.rect(6, 0, 10, 2, P.brassHi); c.rect(14, 0, 2, 10, P.brassHi); c.rect(11, 2, 3, 3, P.brassGlow); });
  put(6, 3, (c) => { c.rect(0, 14, 10, 2, P.brassHi); c.rect(0, 6, 2, 10, P.brassHi); c.rect(2, 11, 3, 3, P.brassGlow); });
  put(7, 3, (c) => { c.rect(6, 14, 10, 2, P.brassHi); c.rect(14, 6, 2, 10, P.brassHi); c.rect(11, 11, 3, 3, P.brassGlow); });
  put(8, 3, (c) => { c.poly([[8, 1], [14, 8], [8, 15], [2, 8]], P.fireHi); c.rect(7, 5, 2, 6, P.brassGlow); c.outline(P.ink); });
  put(9, 3, (c) => { c.disc(8, 8, 6, P.tealMid); c.ring(8, 8, 6, 1.2, P.brassHi); c.disc(6, 6, 2, P.leafHi); c.disc(10, 9, 2, P.frostGlow); });
  put(10, 3, (c) => { c.rect(2, 2, 12, 12, P.brassMid); c.rect(3, 3, 10, 10, P.obsDark); c.rect(5, 5, 6, 1, P.tealGlow); c.rect(5, 8, 6, 1, P.tealHi); c.rect(5, 11, 4, 1, P.brassGlow); });
  put(11, 3, (c) => { c.poly([[4, 2], [13, 8], [4, 14]], P.brassGlow); c.outline(P.ink); });
  put(12, 3, (c) => { c.rect(3, 2, 4, 12, P.brassGlow); c.rect(9, 2, 4, 12, P.brassGlow); c.outline(P.ink); });
  put(13, 3, (c) => { c.poly([[2, 3], [8, 8], [2, 13]], P.brassGlow); c.poly([[8, 3], [14, 8], [8, 13]], P.tealGlow); c.outline(P.ink); });
  put(14, 3, (c) => { c.poly([[2, 3], [9, 8], [2, 13]], P.brassGlow); c.rect(11, 3, 3, 10, P.brassHi); c.outline(P.ink); });
  put(15, 3, (c) => { c.ring(8, 8, 6, 1.5, P.tealHi); c.poly([[8, 2], [10, 8], [8, 14], [6, 8]], P.brassGlow); });

  // --- Row 4: Animated Flames, Steam, Statuses ---
  for (let f = 0; f < 4; f++) {
    put(f, 4, (c) => {
      const sway = (f % 2 === 0 ? -1 : 1) * (f < 2 ? 1 : 0);
      c.poly([[8 + sway, 2 + (f % 2)], [13, 9], [10, 14], [6, 14], [3, 9]], P.fireMid);
      c.poly([[8 + sway, 5], [11, 10], [8, 13], [5, 10]], P.fireHi);
      c.rect(7, 10, 2, 3, P.fireGlow);
    });
  }
  put(4, 4, (c) => { c.disc(6, 9, 3, hex('#d7f0f7', 210)); c.disc(10, 7, 3, hex('#ffffff', 220)); });
  put(5, 4, (c) => { c.disc(5, 7, 2.5, hex('#ffffff', 180)); c.disc(9, 10, 3.5, hex('#c4e5f2', 190)); });
  put(6, 4, (c) => { c.poly([[8, 2], [11, 8], [8, 14], [5, 8]], P.frostGlow); c.px(8, 6, P.white); });
  put(7, 4, (c) => { c.line(4, 2, 9, 7, P.voidGlow); c.line(9, 7, 6, 11, P.voidHi); c.line(6, 11, 11, 15, P.voidGlow); });
  put(8, 4, (c) => { c.poly([[2, 12], [2, 5], [5, 8], [8, 3], [11, 8], [14, 5], [14, 12]], P.brassGlow); c.outline(P.ink); });
  put(9, 4, (c) => { c.disc(8, 7, 5, P.white); c.rect(5, 11, 6, 3, P.white); c.rect(5, 6, 2, 2, P.ink); c.rect(9, 6, 2, 2, P.ink); c.outline(P.ink); });
  put(10, 4, (c) => { c.disc(5, 6, 3, P.fireMid); c.disc(10, 6, 3, P.fireMid); c.poly([[2, 7], [13, 7], [8, 14]], P.fireMid); c.px(5, 5, P.white); c.outline(P.ink); });
  put(11, 4, (c) => { c.disc(8, 8, 5, P.tealHi); c.disc(8, 8, 3, P.tealGlow); c.px(7, 6, P.white); c.outline(P.ink); });
  put(12, 4, (c) => { c.line(3, 8, 6, 12, P.leafGlow); c.line(6, 12, 13, 4, P.leafHi); c.outline(P.ink); });
  put(13, 4, (c) => { c.line(4, 4, 12, 12, P.fireHi); c.line(12, 4, 4, 12, P.fireHi); c.outline(P.ink); });
  put(14, 4, (c) => { c.strokeRect(3, 4, 8, 8, P.tealHi); c.line(7, 9, 13, 3, P.brassGlow); c.line(9, 3, 13, 3, P.brassGlow); c.line(13, 3, 13, 7, P.brassGlow); });
  put(15, 4, (c) => { c.line(8, 2, 8, 14, P.brassGlow); c.line(2, 8, 14, 8, P.brassGlow); c.rect(7, 7, 2, 2, P.white); });

  // --- Row 5: New Heroes, Enemies, Settlers & Elemental Golem (16x16 transparent) ---
  // (0,5) Hero: Aoiro (青蘿 - Emerald Vine/Poison Archer)
  put(0, 5, (c) => {
    c.sprite([
      '................',
      '.....LLLLLL.....',
      '....LGGVVGGL....',
      '....LGSSSG.B....',
      '....LGKEKG..B...',
      '...LLBBBBLL.W...',
      '..LLGVVGGL..VB..',
      '..LLGLLGLLWVV...',
      '...LGLLGLL..VB..',
      '...LGGLLGL..B...',
      '...LGG..GGLB....',
      '...LL....LL.....',
      '....LL..LL......',
      '....DD..DD......',
      '................',
      '................',
    ], {
      L: P.leafMid,
      G: P.leafHi,
      V: hex('#79f249'),
      W: P.leafGlow,
      S: hex('#ffe4cf'),
      K: P.ink,
      E: P.leafDeep,
      B: P.brassHi,
      D: P.leafDeep,
    });
    c.outline(P.ink);
  });

  // (1,5) Hero: Kaijin (灰燼 - Ash/Ember Vanguard)
  put(1, 5, (c) => {
    c.sprite([
      '................',
      '....G..BB..G....',
      '....GBSSSSBG....',
      '....SDDDDDDS....',
      '....SDYYYYDS....',
      '..BBBBSSSSBBBB..',
      '..BSSDYYYYDSSB..',
      '..BS.SDFYDS.SB..',
      '..BS.SDFFDS.SB..',
      '..GG..SSSS..GG..',
      '.....SSBBSS.....',
      '.....SS..SS.....',
      '.....DD..DD.....',
      '.....BB..BB.....',
      '................',
      '................',
    ], {
      S: hex('#738299'),
      D: P.obsMid,
      B: P.brassMid,
      G: P.brassGlow,
      F: P.fireHi,
      Y: P.fireGlow,
    });
    c.outline(P.ink);
  });

  // (2,5) Enemy: Corrupted Wolf
  put(2, 5, (c) => {
    c.sprite([
      '................',
      '................',
      '....V..V........',
      '...VV..VV.G.....',
      '..VVPVVVVPV..G..',
      '.VVRFVPPVVPVV...',
      '.VWWWVVVVVVVVV..',
      '..VVVVVVVVVVPV..',
      '....VVVVVVVVV...',
      '....VVPPVVVV....',
      '...VVV..VVVV....',
      '...VV....VV.....',
      '..WW......WW....',
      '................',
      '................',
      '................',
    ], {
      V: P.voidDeep,
      P: P.voidHi,
      G: P.voidGlow,
      R: P.fireMid,
      F: P.fireGlow,
      W: P.white,
    });
    c.outline(P.ink);
  });

  // (3,5) Enemy: Magma Golem
  put(3, 5, (c) => {
    c.sprite([
      '................',
      '....DDDDDDDD....',
      '...DDSSDDSSDD...',
      '...DDYYDDYYDD...',
      '..DDDFFYYFFDDD..',
      '.DDSSDFFFFDSSDD.',
      '.DSFSDYYYYDSFSD.',
      '.DFYSDDFFDDDFYD.',
      '.DDSSDFFFFDSSDD.',
      '..DD.DDFFDD.DD..',
      '.....DDYYDD.....',
      '....DDD..DDD....',
      '....DFF..FFD....',
      '....DDD..DDD....',
      '................',
      '................',
    ], {
      D: hex('#2a2224'),
      S: hex('#4f3f42'),
      F: P.fireHi,
      Y: P.fireGlow,
    });
    c.outline(P.ink);
  });

  // (4,5) Sun Settler
  put(4, 5, (c) => {
    c.sprite([
      '................',
      '................',
      '.....YYYYYY.....',
      '....YFFFFFFY....',
      '....YFSSSSFY....',
      '....YFSKSKFY....',
      '....BBFFFFBB.G..',
      '...BFFYYYYFFB...',
      '...BF.FFFF.FB...',
      '......FFFF......',
      '.....FFBBFF.....',
      '.....FF..FF.....',
      '.....DD..DD.....',
      '................',
      '................',
      '................',
    ], {
      F: P.fireMid,
      Y: P.fireHi,
      G: P.fireGlow,
      B: P.brassHi,
      S: hex('#ffe4cf'),
      K: P.ink,
      D: P.brassDeep,
    });
    c.outline(P.ink);
  });

  // (5,5) Frost Settler
  put(5, 5, (c) => {
    c.sprite([
      '................',
      '................',
      '.....WWWWWW.....',
      '....WCCCCCCW....',
      '....WCSSSSCW....',
      '....WCSKSKCW....',
      '....WWCCCCWW.G..',
      '...WCCBBBBCCW...',
      '...WC.CCCC.CW...',
      '......CCCC......',
      '.....WWCCWW.....',
      '.....BB..BB.....',
      '.....DD..DD.....',
      '................',
      '................',
      '................',
    ], {
      W: P.white,
      C: P.frostHi,
      B: P.frostMid,
      G: P.tealGlow,
      S: hex('#ffe4cf'),
      K: P.ink,
      D: P.frostDeep,
    });
    c.outline(P.ink);
  });

  // (6,5) Void Settler
  put(6, 5, (c) => {
    c.sprite([
      '................',
      '.......HH.......',
      '......HVVH......',
      '.....HPPPPVH....',
      '....HPDDDDPH....',
      '....HDPGGPDH....',
      '....HHPPPPHH.G..',
      '...HPPDDDDPP....',
      '...HP.HPPPH.P...',
      '.....HPPPPPH....',
      '.....HHPPPHH....',
      '.....PP..PP.....',
      '.....DD..DD.....',
      '................',
      '................',
      '................',
    ], {
      V: P.voidDeep,
      P: P.voidMid,
      H: P.voidHi,
      G: P.voidGlow,
      D: P.obsDark,
    });
    c.outline(P.ink);
  });

  // (7,5) Elemental Golem
  put(7, 5, (c) => {
    c.sprite([
      '................',
      '.......WW.......',
      '.....BBBBBB.....',
      '....BBDDDDDB....',
      '....BDTGGTD.....',
      '..CCBBBBBBBBFF..',
      '.CCWBDTTTTDBYFF.',
      '.CCWBDTWWTDYYFF.',
      '..CC.BTTTTB.FF..',
      '.....BBBBBB.....',
      '....BBB..BBB....',
      '....BDD..DDB....',
      '....BBB..BBB....',
      '....GGG..GGG....',
      '................',
      '................',
    ], {
      B: P.brassMid,
      G: P.brassGlow,
      D: P.obsDark,
      T: P.tealHi,
      W: P.tealGlow,
      C: P.frostHi,
      F: P.fireHi,
      Y: P.fireGlow,
    });
    c.outline(P.ink);
  });

  // --- Row 6: Miniature Structures (cols 1..7 match STRUCTURE_CAMPFIRE..STRUCTURE_PORTAL) ---
  // (1,6) Campfire
  put(1, 6, (c) => {
    c.sprite([
      '................',
      '........Y.......',
      '.......YY.......',
      '......YFY.......',
      '......FFFY......',
      '.....FFWWF......',
      '.....FWWWF......',
      '....RFFWWFR.....',
      '....RRFFFRR.....',
      '...LLRRRRRLL....',
      '..LLWLRRRLWLL...',
      '...LLLLLLLLL....',
      '..LLWLL.LLWLL...',
      '...LL.....LL....',
      '................',
      '................',
    ], {
      R: P.fireMid,
      F: P.fireHi,
      Y: P.fireGlow,
      W: P.white,
      L: hex('#6e4220'),
      // Warm wood highlight on crossed logs
    });
    // Add crisp bark grain highlights before outline
    c.px(4, 10, P.brassMid);
    c.px(11, 10, P.brassMid);
    c.px(5, 12, P.brassDark);
    c.px(10, 12, P.brassDark);
    c.outline(P.ink);
  });

  // (2,6) Tower
  put(2, 6, (c) => {
    c.sprite([
      '................',
      '.......GG.......',
      '......GWWG......',
      '...BB..BB..BB...',
      '...BBBBBBBBBB...',
      '....GGGGGGGG....',
      '....SHHHHHHS....',
      '....SHSDDSHS....',
      '....SHSGGSHS....',
      '....SHHHHHHS....',
      '....SSSHHSSS....',
      '...SSSHHHHSSS...',
      '...SSDDDDDDSS...',
      '..BBBBBBBBBBBB..',
      '................',
      '................',
    ], {
      B: P.brassMid,
      G: P.brassGlow,
      W: P.white,
      S: hex('#4a5568'),
      H: hex('#738299'),
      D: P.obsDark,
    });
    c.outline(P.ink);
  });

  // (3,6) Bridge
  put(3, 6, (c) => {
    c.sprite([
      '................',
      '................',
      '................',
      '................',
      '..T..........T..',
      '..G..........G..',
      '..BGGGGGGGGGGB..',
      '.BBBBBBBBBBBBBB.',
      '.BDHHDHHDHHDHDB.',
      '.BDDDDDDDDDDDDB.',
      '.BDD........DDB.',
      '.BD..WWWWWW..DB.',
      '.BD.WTTTTTTW.DB.',
      '................',
      '................',
      '................',
    ], {
      B: P.brassMid,
      G: P.brassHi,
      H: P.brassGlow,
      D: P.brassDeep,
      T: P.tealHi,
      W: P.tealGlow,
    });
    c.outline(P.ink);
  });

  // (4,6) Spikes
  put(4, 6, (c) => {
    c.sprite([
      '................',
      '................',
      '.......W........',
      '.......WS.......',
      '...W..WSS..W....',
      '...WS.WSS..WS...',
      '..WSS.WSD.WSS...',
      '..WSD.WSD.WSD...',
      '..WSDWSSDWSSD...',
      '..WSDWSSDWSSD...',
      '..DDDSSDDSSDD...',
      '.BBBBBBBBBBBBBB.',
      '.BDDDDDDDDDDDDB.',
      '................',
      '................',
      '................',
    ], {
      W: P.white,
      S: hex('#9cb1cc'),
      D: P.obsHi,
      B: P.obsMid,
    });
    c.outline(P.ink);
  });

  // (5,6) Shrine
  put(5, 6, (c) => {
    c.sprite([
      '................',
      '.......W........',
      '......GGG.......',
      '.......G........',
      '................',
      '......TTT.......',
      '.....TTWTT......',
      '.....TWWWT......',
      '.....TTBTT......',
      '.....TTWTT......',
      '.....TTWTT......',
      '....BBBBBBB.....',
      '...BDDDDDDDB....',
      '..BBBBBBBBBBB...',
      '................',
      '................',
    ], {
      W: P.white,
      G: P.brassGlow,
      B: P.brassMid,
      T: P.tealHi,
      D: P.obsMid,
    });
    c.outline(P.ink);
  });

  // (6,6) Monster Den
  put(6, 6, (c) => {
    c.sprite([
      '................',
      '................',
      '.....HHPPPH.....',
      '...HPVDDDDVPH...',
      '..HVVDDDDDDVVH..',
      '..VDDDDDDDDDDV..',
      '.VDDDW.KK.WDDDV.',
      '.VDDKKKKKKKKDDV.',
      '.VDDKKFKKFKKDDV.',
      '.VDDKKYKKYKKDDV.',
      '.VDDKKKKKKKKDDV.',
      '.VDDKKKKKKKKDDV.',
      '.PVVKKKKKKKKVVP.',
      '................',
      '................',
      '................',
    ], {
      H: P.voidHi,
      P: P.voidMid,
      V: P.voidDeep,
      D: P.obsHi,
      K: P.ink,
      W: hex('#d4cce6'),
      F: P.fireMid,
      Y: P.fireGlow,
    });
    c.outline(P.ink);
  });

  // (7,6) Portal
  put(7, 6, (c) => {
    c.sprite([
      '................',
      '...GBBBBBBBBG...',
      '..BDDDDDDDDDDB..',
      '..BDVVVVVVVVDB..',
      '..BDVPPGGPPVDB..',
      '..BDVPGGGGPVDB..',
      '..BDVPGWWGPVDB..',
      '..BDVPGGGGPVDB..',
      '..BDVPPGGPPVDB..',
      '..BDVVPPPPVVDB..',
      '..BDVVVVVVVVDB..',
      '..BDDDDDDDDDDB..',
      '.BBBBBBBBBBBBBB.',
      '.BDDDDDDDDDDDDB.',
      '................',
      '................',
    ], {
      B: P.brassMid,
      G: P.voidGlow,
      D: P.obsMid,
      V: P.voidDeep,
      P: P.voidHi,
      W: P.white,
    });
    c.px(3, 1, P.brassGlow);
    c.px(12, 1, P.brassGlow);
    c.outline(P.ink);
  });

  // --- Row 7: Relics (0..5), Weather/Disasters (6..10), Statuses & Progression Icons (11..15) ---
  // (0,7) Frost Mirror Relic
  put(0, 7, (c) => {
    c.sprite([
      '................',
      '......GGGG......',
      '....BBCCCCBB....',
      '...BCWWCCCCCB...',
      '...BCWCCCCCCB...',
      '...BCCCCWWCCB...',
      '...BCCCWWCCCB...',
      '...BCCCCCCCCB...',
      '....BBCCCCBB....',
      '.....BBBBBB.....',
      '......BGBB......',
      '......BGBB......',
      '......BBBB......',
      '.....BBGGBB.....',
      '................',
      '................',
    ], {
      B: P.brassMid,
      G: P.brassGlow,
      C: P.frostHi,
      W: P.white,
    });
    c.outline(P.ink);
  });

  // (1,7) Phoenix Ash Relic
  put(1, 7, (c) => {
    c.sprite([
      '................',
      '..Y..........Y..',
      '..FY...W....YF..',
      '..FFY.YFY..YFF..',
      '...FFYFFFYFFF...',
      '....RFFYFFFR....',
      '....BBRRRRBB....',
      '...BGBAAAABGB...',
      '....BDDDDDDB....',
      '.....BBBBBB.....',
      '......BGBB......',
      '.....BBBBBB.....',
      '....BGGGGGGb....',
      '................',
      '................',
      '................',
    ], {
      Y: P.fireGlow,
      F: P.fireHi,
      R: P.fireMid,
      W: P.white,
      B: P.brassMid,
      G: P.brassGlow,
      b: P.brassDark,
      A: hex('#4f3f3d'),
      D: P.obsMid,
    });
    c.outline(P.ink);
  });

  // (2,7) Rift Compass Relic
  put(2, 7, (c) => {
    c.sprite([
      '................',
      '......GGGG......',
      '.....B.BB.B.....',
      '....BBBBBBBB....',
      '...BBDDDDDDBB...',
      '..BBDVDDDDGYBB..',
      '..BBDVVDDGGDBB..',
      '..BBDDVVGGDDBB..',
      '..BBDDPPWVDDBB..',
      '..BBDPPPVVDBBB..',
      '..BBPPDDDDDBBB..',
      '...BBDDDDDDBB...',
      '....BBBBBBBB....',
      '......GGGG......',
      '................',
      '................',
    ], {
      B: P.brassMid,
      G: P.brassGlow,
      Y: P.fireGlow,
      D: P.obsDark,
      V: P.voidMid,
      P: P.voidHi,
      W: P.white,
    });
    c.outline(P.ink);
  });

  // (3,7) Thorn Crown Relic
  put(3, 7, (c) => {
    c.sprite([
      '................',
      '.......W........',
      '......GGG.......',
      '..G....L....G...',
      '..GL..LLL..LG...',
      '..LL..LDL..LL...',
      '..LLL.LLL.LLL...',
      '..LLDLLGLLDLL...',
      '..LLGLLLLLGLL...',
      '..LLLDDDDDLLL...',
      '...LLGLLLGLL....',
      '...DDDDDDDDD....',
      '....BBBBBBB.....',
      '................',
      '................',
      '................',
    ], {
      L: P.leafHi,
      D: P.leafDeep,
      B: P.brassMid,
      G: P.brassGlow,
      W: P.white,
    });
    c.outline(P.ink);
  });

  // (4,7) Ember Watch Relic
  put(4, 7, (c) => {
    c.sprite([
      '................',
      '......BBBB......',
      '......B..B......',
      '.....BGGGGB.....',
      '...BBBBBBBBBB...',
      '..BBYYYYYYYYBB..',
      '..BYFFKFFFYFBB..',
      '..BYFFKFFKFFBB..',
      '..BYFFKKKFFFBB..',
      '..BYFFFFFFFFBB..',
      '..BBFFRRRRFFBB..',
      '...BBBBBBBBBB...',
      '.....BGGGGB.....',
      '................',
      '................',
      '................',
    ], {
      B: P.brassMid,
      G: P.brassGlow,
      Y: P.fireGlow,
      F: P.fireHi,
      R: P.fireMid,
      K: P.ink,
    });
    c.outline(P.ink);
  });

  // (5,7) Tree Sprout Relic
  put(5, 7, (c) => {
    c.sprite([
      '................',
      '.......WW.......',
      '......TTTT......',
      '.....TTWWTT.....',
      '..LLL..TT..LLL..',
      '.LLGLL.BB.LLGLL.',
      '.LLLLLLBBLLLLLL.',
      '..LLLL.BB.LLLL..',
      '.......BB.......',
      '......BBBB......',
      '.....BBGGBB.....',
      '....BB.BB.BB....',
      '...BB..BB..BB...',
      '................',
      '................',
      '................',
    ], {
      W: P.white,
      T: P.tealHi,
      L: P.leafMid,
      G: P.leafGlow,
      B: P.brassHi,
    });
    c.outline(P.ink);
  });

  // (6,7) Meteor Shower
  put(6, 7, (c) => {
    c.sprite([
      '................',
      '.Y......Y.......',
      '..FY.....FY.....',
      '...FFY....FFY...',
      '....RFF....RFF..',
      '....RWFF...RWF..',
      '.Y...RR.....RR..',
      '..FY............',
      '...FFY....Y.....',
      '....RFF....FY...',
      '....RWFF....FFY.',
      '.....RRR....RWF.',
      '.............RR.',
      '................',
      '................',
      '................',
    ], {
      R: P.fireMid,
      F: P.fireHi,
      Y: P.fireGlow,
      W: P.white,
    });
    c.outline(P.ink);
  });

  // (7,7) Polar Blizzard
  put(7, 7, (c) => {
    c.sprite([
      '................',
      '....CCCC.W......',
      '..CC....CWC.....',
      '.C...W..CWC..C..',
      '.....CW.W.WC....',
      '..CC..CWWWC..C..',
      '....C.WWWWW.CC..',
      '..WWWWWWCWWWW...',
      '....C.WWWWW.C...',
      '..C...CWWWC..C..',
      '.....CW.W.WC....',
      '..C..W..CWC.....',
      '........CWC.CC..',
      '......CCCC......',
      '................',
      '................',
    ], {
      C: P.frostHi,
      W: P.white,
    });
    c.outline(P.ink);
  });

  // (8,7) Solar Eclipse
  put(8, 7, (c) => {
    c.sprite([
      '................',
      '.......YY.......',
      '.....YFFFFY.....',
      '....FFKKKKFW....',
      '...FFKKKKKKWW...',
      '..YFFKKKKKKFFY..',
      '..FFKKKKKKKKFF..',
      '..FFKKKKKKKKFF..',
      '..YFFKKKKKKFFY..',
      '...FFKKKKKKFF...',
      '....FFKKKKFF....',
      '.....YFFFFY.....',
      '.......YY.......',
      '................',
      '................',
      '................',
    ], {
      Y: P.fireGlow,
      F: P.fireHi,
      W: P.white,
      K: P.obsDark,
    });
    c.outline(P.ink);
  });

  // (9,7) Tectonic Quake
  put(9, 7, (c) => {
    c.sprite([
      '................',
      '....SS....SS....',
      '..........SS....',
      '..SSSS..Y.SSSS..',
      '.SHHHHS.FYHHHHS.',
      '.SHHHHSFFYHHHHS.',
      '.SSSHSSFYSSHHSS.',
      '.SSDDSSFYSSDDSS.',
      '.SDDDDFY.SDDDDS.',
      '.SDDDFY..SDDDDS.',
      '.SDDDFY..SDDDDS.',
      '.SDDDDFY.SDDDDS.',
      '.DDDDDDFYDDDDDD.',
      '................',
      '................',
      '................',
    ], {
      S: hex('#637085'),
      H: hex('#8c9bb5'),
      D: P.obsMid,
      F: P.fireHi,
      Y: P.fireGlow,
    });
    c.outline(P.ink);
  });

  // (10,7) World Tree Bloom
  put(10, 7, (c) => {
    c.sprite([
      '................',
      '....G..WW..G....',
      '..C..TTTTTT..L..',
      '...CCTWWWWTTLL..',
      '..CCTWWGGWWTTLL.',
      '..CTTTWWWWTTTLL.',
      '...LLTTTTTTCC...',
      '....LLBBBBCC....',
      '......BBBB......',
      '.....BBGGBB.....',
      '.....BBBBBB.....',
      '....BB.BB.BB....',
      '...BB..BB..BB...',
      '................',
      '................',
      '................',
    ], {
      W: P.white,
      T: P.tealHi,
      C: P.frostHi,
      L: P.leafHi,
      G: P.brassGlow,
      B: P.brassMid,
    });
    c.outline(P.ink);
  });

  // (11,7) Burn icon
  put(11, 7, (c) => {
    c.sprite([
      '................',
      '........R.......',
      '.......RF.......',
      '......RFFR......',
      '.....RFFFR......',
      '....RFFYFFR.....',
      '...RFFYYYFFR....',
      '...RFFYWYFFR....',
      '...RFFYYYFFR....',
      '...RRFFYFFRR....',
      '....RRFFFRR.....',
      '.....RRRRR......',
      '................',
      '................',
      '................',
      '................',
    ], {
      R: P.fireMid,
      F: P.fireHi,
      Y: P.fireGlow,
      W: P.white,
    });
    c.outline(P.ink);
  });

  // (12,7) Freeze icon
  put(12, 7, (c) => {
    c.sprite([
      '................',
      '.......WW.......',
      '......WCCW......',
      '.....WCCCCW.....',
      '....WCCWWCCW....',
      '...WCCWWWWCCW...',
      '...WCCWWWWCCW...',
      '...WCCWWWWCCW...',
      '....WCCWWCCW....',
      '.....WCCCCW.....',
      '......WCCW......',
      '.......WW.......',
      '................',
      '................',
      '................',
      '................',
    ], {
      C: P.frostHi,
      W: P.white,
    });
    c.px(7, 6, P.frostMid);
    c.px(8, 7, P.frostMid);
    c.outline(P.ink);
  });

  // (13,7) Poison icon
  put(13, 7, (c) => {
    c.sprite([
      '................',
      '..........GG....',
      '.......G..GG....',
      '......GGG.......',
      '.....GLGGG......',
      '....GLLGGGG.....',
      '...GLLGGGGGG....',
      '...GLGGGGGGG....',
      '...GGGGGGDGG....',
      '...GGGGDDDGG....',
      '....GGDDDGG.....',
      '.....DDDDD......',
      '................',
      '................',
      '................',
      '................',
    ], {
      L: hex('#d4ff8a'),
      G: hex('#5ee63e'),
      D: hex('#1e7a2b'),
    });
    c.outline(P.ink);
  });

  // (14,7) Star Shard icon
  put(14, 7, (c) => {
    c.sprite([
      '................',
      '.......W.....W..',
      '......WGG...WWW.',
      '.....WGGGB...W..',
      '....WGGTTGB.....',
      '...WGGWTTTGB....',
      '...WGGTTTTGB....',
      '....GGTTTTB.....',
      '.....GTTTB......',
      '......GGB.......',
      '.......B........',
      '..W.............',
      '.WWW............',
      '..W.............',
      '................',
      '................',
    ], {
      W: P.white,
      G: P.brassGlow,
      B: P.brassMid,
      T: P.tealGlow,
    });
    c.outline(P.ink);
  });

  // (15,7) MC Biome Scanner icon
  put(15, 7, (c) => {
    c.sprite([
      '................',
      '..GGG......GGG..',
      '..GBBBBBBBBBBG..',
      '..BDDDDDDDDDDB..',
      '..BDLLDTTDWWDB..',
      '..BDLLDTTTWDBB..',
      '..BDDDDTTWDDDB..',
      '..BDTTWWTTTTDB..',
      '..BDDDDWDDDDDB..',
      '..BDCCCDLLLDDB..',
      '..BDCCCDLLLDDB..',
      '..BDDDDDDDDDDB..',
      '..GBBBBBBBBBBG..',
      '..GGG......GGG..',
      '................',
      '................',
    ], {
      G: P.brassGlow,
      B: P.brassMid,
      D: P.obsDark,
      L: P.leafHi,
      T: P.tealHi,
      W: P.tealGlow,
      C: P.frostHi,
    });
    c.outline(P.ink);
  });

  return s;
}

const assets = {
  'astral_table_top.png': makeTableTop(),
  'astral_table_side.png': makeTableSide(),
  'astral_table_bottom.png': makeTableBottom(),
  'astral_astrolabe.png': makeAstrolabe(),
  'elemental_wand.png': makeWand(),
  'diorama_white.png': makeDioramaWhite(),
  'pack.png': makePackIcon(),
  'astral_sheet.png': makeSpriteSheet(),
};

let drift = false;
if (!CHECK_ONLY) {
  fs.mkdirSync(MASTER_DIR, { recursive: true });
  fs.mkdirSync(CORE_RES_DIR, { recursive: true });
}

for (const [name, canvas] of Object.entries(assets)) {
  const buf = encodePng(canvas);
  const targets = [path.join(MASTER_DIR, name)];
  if (name === 'astral_sheet.png') {
    targets.push(path.join(CORE_RES_DIR, name));
  }
  for (const target of targets) {
    if (CHECK_ONLY) {
      if (!fs.existsSync(target) || !fs.readFileSync(target).equals(buf)) {
        console.error(`Asset drift detected: ${path.relative(ROOT, target)}`);
        drift = true;
      }
    } else {
      fs.writeFileSync(target, buf);
      console.log(`Generated ${path.relative(ROOT, target)} (${canvas.w}x${canvas.h}, ${buf.length} bytes)`);
    }
  }
}

if (drift) {
  console.error('Run `node scripts/gen-assets.mjs` to regenerate assets.');
  process.exit(1);
}
if (CHECK_ONLY) {
  console.log(`Verified ${Object.keys(assets).length} master pixel-art assets.`);
}
