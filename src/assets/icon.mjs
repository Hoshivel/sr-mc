import zlib from "node:zlib";
import { crc32 } from "../../scripts/zip.mjs";

function pngChunk(type, data) {
  const len = Buffer.alloc(4);
  len.writeUInt32BE(data.length, 0);
  const typeBuf = Buffer.from(type, "ascii");
  const crcBuf = Buffer.alloc(4);
  crcBuf.writeUInt32BE(crc32(Buffer.concat([typeBuf, data])), 0);
  return Buffer.concat([len, typeBuf, data, crcBuf]);
}

function clamp(v) {
  return Math.max(0, Math.min(255, Math.round(v)));
}

function blend(bg, fg, alpha) {
  const a = Math.max(0, Math.min(1, alpha));
  return [
    clamp(bg[0] * (1 - a) + fg[0] * a),
    clamp(bg[1] * (1 - a) + fg[1] * a),
    clamp(bg[2] * (1 - a) + fg[2] * a),
  ];
}

// Pointy-top hex SDF centered at (0, 0) with radius r.
function hexSdf(x, y, r) {
  const kx = -0.866025404;
  const ky = 0.5;
  const kz = 0.577350269;
  let px = Math.abs(x);
  let py = Math.abs(y);
  const dot = kx * px + ky * py;
  if (dot < 0) {
    px -= 2 * dot * kx;
    py -= 2 * dot * ky;
  }
  const mx = Math.max(-kz * r, Math.min(kz * r, px));
  px -= mx;
  py -= r;
  return Math.hypot(px, py) * Math.sign(py);
}

/**
 * Generate a deterministic 64x64 RGBA PNG pack icon:
 * stylized split frost/flame hex emblem on dark slate background.
 */
export function generatePackIconPng() {
  const size = 64;
  const rows = Buffer.alloc(size * (1 + size * 4));
  const cx = (size - 1) / 2;
  const cy = (size - 1) / 2;

  for (let y = 0; y < size; y++) {
    const rowStart = y * (1 + size * 4);
    rows[rowStart] = 0; // Filter type: None

    for (let x = 0; x < size; x++) {
      const dx = x - cx;
      const dy = y - cy;
      const distNorm = Math.hypot(dx, dy) / 36;

      // Dark slate vignette background.
      let color = [
        clamp(18 + (1 - distNorm) * 14),
        clamp(24 + (1 - distNorm) * 20),
        clamp(38 + (1 - distNorm) * 28),
      ];

      // Subtle diagonal split glow behind emblem with smooth seam blend.
      const split = dx + dy * 0.16;
      const halo = Math.exp(-Math.pow((hexSdf(dx, dy, 21)) / 9, 2));
      const mix = Math.max(0, Math.min(1, (split + 3.5) / 7));
      const haloColor = [
        clamp(56 * (1 - mix) + 249 * mix),
        clamp(189 * (1 - mix) + 115 * mix),
        clamp(248 * (1 - mix) + 22 * mix),
      ];
      color = blend(color, haloColor, halo * 0.28);

      // Outer slate rune frame.
      const outer = hexSdf(dx, dy, 23);
      if (outer < 1.2) {
        color = blend(color, [30, 41, 59], Math.min(1, 1.2 - outer));
      }
      if (Math.abs(outer) < 1.4) {
        const rimColor = [
          clamp(125 * (1 - mix) + 253 * mix),
          clamp(211 * (1 - mix) + 186 * mix),
          clamp(252 * (1 - mix) + 116 * mix),
        ];
        color = blend(color, rimColor, (1.4 - Math.abs(outer)) / 1.4);
      }

      // Inner split tactical hex facets.
      const inner = hexSdf(dx, dy, 17.5);
      if (inner < 0.8) {
        const facetAlpha = Math.min(1, 0.8 - inner);
        const shade = 0.82 + 0.18 * (1 - (y / size));
        let fill;
        if (split < -1.1) {
          // Frost side (cyan / glacier blue).
          fill = dy < 0
            ? [clamp(103 * shade), clamp(232 * shade), clamp(249 * shade)]
            : [clamp(14 * shade), clamp(165 * shade), clamp(233 * shade)];
        } else if (split > 1.1) {
          // Flame side (amber / vermilion).
          fill = dy < 0
            ? [clamp(253 * shade), clamp(186 * shade), clamp(116 * shade)]
            : [clamp(234 * shade), clamp(88 * shade), clamp(12 * shade)];
        } else {
          // Crisp shattered fissure core.
          fill = [248, 250, 252];
        }
        color = blend(color, fill, facetAlpha);
      }

      // Central diamond rune accent.
      const diamond = Math.abs(dx) + Math.abs(dy);
      if (diamond < 6.5 && diamond > 4.2) {
        color = blend(color, [241, 245, 249], 0.9);
      } else if (diamond <= 4.2) {
        color = blend(color, [15, 23, 42], 0.92);
      }

      const px = rowStart + 1 + x * 4;
      rows[px] = color[0];
      rows[px + 1] = color[1];
      rows[px + 2] = color[2];
      rows[px + 3] = 255;
    }
  }

  const signature = Buffer.from([137, 80, 78, 71, 13, 10, 26, 10]);
  const ihdr = Buffer.alloc(13);
  ihdr.writeUInt32BE(size, 0);
  ihdr.writeUInt32BE(size, 4);
  ihdr[8] = 8; // Bit depth
  ihdr[9] = 6; // Color type: RGBA
  ihdr[10] = 0; // Compression
  ihdr[11] = 0; // Filter
  ihdr[12] = 0; // Interlace

  const idat = zlib.deflateSync(rows, { level: 9 });
  return Buffer.concat([
    signature,
    pngChunk("IHDR", ihdr),
    pngChunk("IDAT", idat),
    pngChunk("IEND", Buffer.alloc(0)),
  ]);
}
