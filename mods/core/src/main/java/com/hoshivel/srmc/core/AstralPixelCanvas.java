package com.hoshivel.srmc.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Software ARGB pixel framebuffer (480x270) plus a deferred TextCommand queue
 * so Minecraft renders crisp native CJK/Latin typography over our custom canvas.
 */
public final class AstralPixelCanvas {
    public static final class TextCommand {
        public final int x;
        public final int y;
        public final String text;
        public final int argb;
        public final int align; // 0=left, 1=center, 2=right
        public final float scale;
        public final boolean shadow;

        public TextCommand(int x, int y, String text, int argb, int align, float scale, boolean shadow) {
            this.x = x;
            this.y = y;
            this.text = text;
            this.argb = argb;
            this.align = align;
            this.scale = scale;
            this.shadow = shadow;
        }
    }

    public final int width;
    public final int height;
    public final int[] pixels; // 0xAARRGGBB
    private final List<TextCommand> textCommands = new ArrayList<TextCommand>(96);

    public AstralPixelCanvas(int width, int height) {
        this.width = width;
        this.height = height;
        this.pixels = new int[width * height];
    }

    public void clear(int argb) {
        Arrays.fill(pixels, argb);
        textCommands.clear();
    }

    public List<TextCommand> getTextCommands() {
        return textCommands;
    }

    public void text(int x, int y, String text, int argb, int align, float scale, boolean shadow) {
        if (text == null || text.isEmpty()) {
            return;
        }
        textCommands.add(new TextCommand(x, y, text, argb, align, scale, shadow));
    }

    public void text(int x, int y, String text, int argb, int align) {
        text(x, y, text, argb, align, 1.0f, true);
    }

    /**
     * Returns a copy in 0xAABBGGRR format for NativeImage.setPixelRGBA (MC 1.16.5-1.21.1).
     */
    public int[] toAbgrPixels() {
        int[] out = new int[pixels.length];
        for (int i = 0; i < pixels.length; i++) {
            out[i] = argbToAbgr(pixels[i]);
        }
        return out;
    }

    public static int argbToAbgr(int argb) {
        int a = (argb >>> 24) & 0xFF;
        int r = (argb >>> 16) & 0xFF;
        int g = (argb >>> 8) & 0xFF;
        int b = argb & 0xFF;
        return (a << 24) | (b << 16) | (g << 8) | r;
    }

    public static int mixColor(int c1, int c2, float t) {
        float u = t < 0f ? 0f : (t > 1f ? 1f : t);
        int a1 = (c1 >>> 24) & 0xFF, r1 = (c1 >>> 16) & 0xFF, g1 = (c1 >>> 8) & 0xFF, b1 = c1 & 0xFF;
        int a2 = (c2 >>> 24) & 0xFF, r2 = (c2 >>> 16) & 0xFF, g2 = (c2 >>> 8) & 0xFF, b2 = c2 & 0xFF;
        int a = (int) (a1 + (a2 - a1) * u);
        int r = (int) (r1 + (r2 - r1) * u);
        int g = (int) (g1 + (g2 - g1) * u);
        int b = (int) (b1 + (b2 - b1) * u);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    public void blendPx(int x, int y, int argb) {
        if (x < 0 || y < 0 || x >= width || y >= height) {
            return;
        }
        int sa = (argb >>> 24) & 0xFF;
        if (sa == 0) {
            return;
        }
        int idx = y * width + x;
        if (sa == 255) {
            pixels[idx] = argb;
            return;
        }
        int dst = pixels[idx];
        int dr = (dst >>> 16) & 0xFF, dg = (dst >>> 8) & 0xFF, db = dst & 0xFF;
        int sr = (argb >>> 16) & 0xFF, sg = (argb >>> 8) & 0xFF, sb = argb & 0xFF;
        int inv = 255 - sa;
        int r = (sr * sa + dr * inv) / 255;
        int g = (sg * sa + dg * inv) / 255;
        int b = (sb * sa + db * inv) / 255;
        pixels[idx] = 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    public void fillRect(int x, int y, int w, int h, int argb) {
        int x0 = Math.max(0, x);
        int y0 = Math.max(0, y);
        int x1 = Math.min(width, x + w);
        int y1 = Math.min(height, y + h);
        int sa = (argb >>> 24) & 0xFF;
        if (sa == 0 || x0 >= x1 || y0 >= y1) {
            return;
        }
        if (sa == 255) {
            for (int yy = y0; yy < y1; yy++) {
                Arrays.fill(pixels, yy * width + x0, yy * width + x1, argb);
            }
        } else {
            for (int yy = y0; yy < y1; yy++) {
                for (int xx = x0; xx < x1; xx++) {
                    blendPx(xx, yy, argb);
                }
            }
        }
    }

    public void strokeRect(int x, int y, int w, int h, int argb) {
        fillRect(x, y, w, 1, argb);
        fillRect(x, y + h - 1, w, 1, argb);
        fillRect(x, y, 1, h, argb);
        fillRect(x + w - 1, y, 1, h, argb);
    }

    public void gradientV(int x, int y, int w, int h, int topArgb, int botArgb) {
        if (h <= 1) {
            fillRect(x, y, w, h, topArgb);
            return;
        }
        for (int dy = 0; dy < h; dy++) {
            float t = dy / (float) (h - 1);
            fillRect(x, y + dy, w, 1, mixColor(topArgb, botArgb, t));
        }
    }

    public void line(int x0, int y0, int x1, int y1, int argb) {
        int dx = Math.abs(x1 - x0), sx = x0 < x1 ? 1 : -1;
        int dy = -Math.abs(y1 - y0), sy = y0 < y1 ? 1 : -1;
        int err = dx + dy;
        while (true) {
            blendPx(x0, y0, argb);
            if (x0 == x1 && y0 == y1) {
                break;
            }
            int e2 = 2 * err;
            if (e2 >= dy) {
                err += dy;
                x0 += sx;
            }
            if (e2 <= dx) {
                err += dx;
                y0 += sy;
            }
        }
    }

    public void dashedLine(int x0, int y0, int x1, int y1, int argb, int dash) {
        int dx = x1 - x0, dy = y1 - y0;
        int steps = Math.max(Math.abs(dx), Math.abs(dy));
        if (steps == 0) {
            return;
        }
        for (int i = 0; i <= steps; i++) {
            if ((i / Math.max(1, dash)) % 2 == 0) {
                int x = x0 + Math.round(dx * (i / (float) steps));
                int y = y0 + Math.round(dy * (i / (float) steps));
                blendPx(x, y, argb);
            }
        }
    }

    public void disc(int cx, int cy, int r, int argb) {
        int r2 = r * r;
        for (int y = cy - r; y <= cy + r; y++) {
            for (int x = cx - r; x <= cx + r; x++) {
                int dx = x - cx, dy = y - cy;
                if (dx * dx + dy * dy <= r2) {
                    blendPx(x, y, argb);
                }
            }
        }
    }

    public void glowDisc(int cx, int cy, int r, int rgb, int maxAlpha) {
        if (r <= 0) {
            return;
        }
        for (int y = Math.max(0, cy - r); y <= Math.min(height - 1, cy + r); y++) {
            for (int x = Math.max(0, cx - r); x <= Math.min(width - 1, cx + r); x++) {
                float d = (float) Math.hypot(x - cx, y - cy);
                if (d < r) {
                    float f = 1f - d / r;
                    int a = (int) (maxAlpha * f * f);
                    if (a > 0) {
                        blendPx(x, y, (a << 24) | (rgb & 0x00FFFFFF));
                    }
                }
            }
        }
    }

    public void ring(float cx, float cy, float r, float thickness, int argb) {
        float inner2 = Math.max(0f, r - thickness);
        inner2 *= inner2;
        float outer2 = (r + thickness * 0.5f);
        outer2 *= outer2;
        int minY = Math.max(0, (int) Math.floor(cy - r - 2));
        int maxY = Math.min(height - 1, (int) Math.ceil(cy + r + 2));
        int minX = Math.max(0, (int) Math.floor(cx - r - 2));
        int maxX = Math.min(width - 1, (int) Math.ceil(cx + r + 2));
        for (int y = minY; y <= maxY; y++) {
            for (int x = minX; x <= maxX; x++) {
                float dx = x - cx, dy = y - cy;
                float d2 = dx * dx + dy * dy;
                if (d2 >= inner2 && d2 <= outer2) {
                    blendPx(x, y, argb);
                }
            }
        }
    }

    public void fillQuad(int x0, int y0, int x1, int y1, int x2, int y2, int x3, int y3, int argb) {
        int[] xs = {x0, x1, x2, x3};
        int[] ys = {y0, y1, y2, y3};
        int minY = Math.max(0, Math.min(Math.min(y0, y1), Math.min(y2, y3)));
        int maxY = Math.min(height - 1, Math.max(Math.max(y0, y1), Math.max(y2, y3)));
        float[] hits = new float[4];
        for (int y = minY; y <= maxY; y++) {
            int n = 0;
            for (int i = 0; i < 4; i++) {
                int j = (i + 1) & 3;
                if ((ys[i] <= y && ys[j] > y) || (ys[j] <= y && ys[i] > y)) {
                    hits[n++] = xs[i] + ((y - ys[i]) / (float) (ys[j] - ys[i])) * (xs[j] - xs[i]);
                }
            }
            if (n >= 2) {
                // Sort 2-4 hits
                for (int i = 0; i < n - 1; i++) {
                    for (int j = i + 1; j < n; j++) {
                        if (hits[j] < hits[i]) {
                            float tmp = hits[i];
                            hits[i] = hits[j];
                            hits[j] = tmp;
                        }
                    }
                }
                for (int i = 0; i + 1 < n; i += 2) {
                    int lx = Math.max(0, (int) Math.ceil(hits[i]));
                    int rx = Math.min(width - 1, (int) Math.floor(hits[i + 1]));
                    for (int x = lx; x <= rx; x++) {
                        blendPx(x, y, argb);
                    }
                }
            }
        }
    }

    /**
     * Draws an obsidian panel with antique-brass beveled border and corner rivets.
     */
    public void brassPanel(int x, int y, int w, int h, int bgTop, int bgBot, boolean highlight) {
        gradientV(x, y, w, h, bgTop, bgBot);
        strokeRect(x, y, w, h, 0xFF0B0F1B);
        strokeRect(x + 1, y + 1, w - 2, h - 2, highlight ? 0xFFFFF0B3 : 0xFFBE9243);
        fillRect(x + 2, y + 1, Math.max(0, w - 4), 1, highlight ? 0xFFFFFFFF : 0xFFE5C372);
        // Corner studs
        blendPx(x + 2, y + 2, 0xFFFFF0B3);
        blendPx(x + w - 3, y + 2, 0xFFFFF0B3);
        blendPx(x + 2, y + h - 3, 0xFFE5C372);
        blendPx(x + w - 3, y + h - 3, 0xFFE5C372);
    }

    public void blitSprite(AstralSpriteSheet sheet, int cellX, int cellY, int dx, int dy, int size) {
        blitSprite(sheet, cellX, cellY, dx, dy, size, 1.0f);
    }

    public void blitSprite(AstralSpriteSheet sheet, int cellX, int cellY, int dx, int dy, int size, float alphaScale) {
        if (sheet == null || size <= 0) {
            return;
        }
        int sx0 = cellX * AstralSpriteSheet.CELL;
        int sy0 = cellY * AstralSpriteSheet.CELL;
        for (int py = 0; py < size; py++) {
            int sy = sy0 + (py * AstralSpriteSheet.CELL) / size;
            for (int px = 0; px < size; px++) {
                int sx = sx0 + (px * AstralSpriteSheet.CELL) / size;
                int c = sheet.pixel(sx, sy);
                int a = (c >>> 24) & 0xFF;
                if (a == 0) {
                    continue;
                }
                if (alphaScale < 0.999f) {
                    a = Math.max(0, Math.min(255, Math.round(a * alphaScale)));
                    c = (a << 24) | (c & 0x00FFFFFF);
                }
                blendPx(dx + px, dy + py, c);
            }
        }
    }
}
