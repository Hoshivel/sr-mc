package com.hoshivel.srmc.core;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.zip.DataFormatException;
import java.util.zip.Inflater;

/**
 * Pure-Java client-side RGBA8 PNG atlas loader (zero java.awt / javax.imageio imports).
 * Prevents macOS -XstartOnFirstThread GLFW/AWT deadlocks and headless server issues.
 */
public final class AstralSpriteSheet {
    public static final int SIZE = 256;
    public static final int CELL = 16;

    private final int[] argb = new int[SIZE * SIZE];

    public AstralSpriteSheet() {
        loadFromResource("/com/hoshivel/srmc/core/astral_sheet.png");
    }

    private void loadFromResource(String path) {
        InputStream in = AstralSpriteSheet.class.getResourceAsStream(path);
        if (in == null) {
            fillFallback();
            return;
        }
        try {
            if (!decodeRgba8Png(in, argb, SIZE, SIZE)) {
                fillFallback();
            }
        } catch (IOException ex) {
            fillFallback();
        } finally {
            try {
                in.close();
            } catch (IOException ignored) {
            }
        }
    }

    private static boolean decodeRgba8Png(InputStream rawIn, int[] outArgb, int expectedW, int expectedH) throws IOException {
        DataInputStream in = new DataInputStream(rawIn);
        byte[] sig = new byte[8];
        in.readFully(sig);
        if ((sig[0] & 0xFF) != 137 || sig[1] != 80 || sig[2] != 78 || sig[3] != 71
                || sig[4] != 13 || sig[5] != 10 || sig[6] != 26 || sig[7] != 10) {
            return false;
        }

        int width = 0;
        int height = 0;
        boolean ihdrSeen = false;
        ByteArrayOutputStream idat = new ByteArrayOutputStream(8192);

        while (true) {
            int len;
            try {
                len = in.readInt();
            } catch (IOException eof) {
                break;
            }
            if (len < 0) {
                return false;
            }
            byte[] typeBytes = new byte[4];
            in.readFully(typeBytes);
            String type = new String(typeBytes, "US-ASCII");

            if ("IHDR".equals(type)) {
                if (len != 13) {
                    return false;
                }
                width = in.readInt();
                height = in.readInt();
                int bitDepth = in.readUnsignedByte();
                int colorType = in.readUnsignedByte();
                int compression = in.readUnsignedByte();
                int filterMethod = in.readUnsignedByte();
                int interlace = in.readUnsignedByte();
                in.readInt(); // crc
                if (width != expectedW || height != expectedH || bitDepth != 8 || colorType != 6
                        || compression != 0 || filterMethod != 0 || interlace != 0) {
                    return false;
                }
                ihdrSeen = true;
            } else if ("IDAT".equals(type)) {
                byte[] chunk = new byte[len];
                in.readFully(chunk);
                idat.write(chunk);
                in.readInt(); // crc
            } else if ("IEND".equals(type)) {
                break;
            } else {
                skipFully(in, len + 4L);
            }
        }

        if (!ihdrSeen) {
            return false;
        }

        int bpp = 4;
        int stride = width * bpp;
        byte[] scanlines = new byte[(stride + 1) * height];
        Inflater inflater = new Inflater();
        try {
            byte[] compressed = idat.toByteArray();
            inflater.setInput(compressed);
            int offset = 0;
            while (offset < scanlines.length && !inflater.finished()) {
                int got = inflater.inflate(scanlines, offset, scanlines.length - offset);
                if (got == 0 && inflater.needsInput()) {
                    return false;
                }
                offset += got;
            }
            if (offset != scanlines.length) {
                return false;
            }
        } catch (DataFormatException ex) {
            return false;
        } finally {
            inflater.end();
        }

        byte[] prev = new byte[stride];
        byte[] curr = new byte[stride];
        for (int y = 0; y < height; y++) {
            int rowStart = y * (stride + 1);
            int filter = scanlines[rowStart] & 0xFF;
            for (int i = 0; i < stride; i++) {
                int raw = scanlines[rowStart + 1 + i] & 0xFF;
                int a = i >= bpp ? (curr[i - bpp] & 0xFF) : 0;
                int b = prev[i] & 0xFF;
                int c = i >= bpp ? (prev[i - bpp] & 0xFF) : 0;
                int val;
                switch (filter) {
                    case 0:
                        val = raw;
                        break;
                    case 1:
                        val = (raw + a) & 0xFF;
                        break;
                    case 2:
                        val = (raw + b) & 0xFF;
                        break;
                    case 3:
                        val = (raw + ((a + b) >>> 1)) & 0xFF;
                        break;
                    case 4:
                        val = (raw + paeth(a, b, c)) & 0xFF;
                        break;
                    default:
                        return false;
                }
                curr[i] = (byte) val;
            }
            int dstRow = y * width;
            for (int x = 0; x < width; x++) {
                int si = x * 4;
                int r = curr[si] & 0xFF;
                int g = curr[si + 1] & 0xFF;
                int b = curr[si + 2] & 0xFF;
                int a = curr[si + 3] & 0xFF;
                outArgb[dstRow + x] = (a << 24) | (r << 16) | (g << 8) | b;
            }
            byte[] swap = prev;
            prev = curr;
            curr = swap;
        }
        return true;
    }

    private static int paeth(int a, int b, int c) {
        int p = a + b - c;
        int pa = Math.abs(p - a);
        int pb = Math.abs(p - b);
        int pc = Math.abs(p - c);
        if (pa <= pb && pa <= pc) {
            return a;
        }
        return pb <= pc ? b : c;
    }

    private static void skipFully(DataInputStream in, long count) throws IOException {
        long rem = count;
        while (rem > 0) {
            long skipped = in.skip(rem);
            if (skipped <= 0) {
                if (in.read() < 0) {
                    break;
                }
                rem--;
            } else {
                rem -= skipped;
            }
        }
    }

    private void fillFallback() {
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                boolean border = (x % CELL == 0 || y % CELL == 0);
                argb[y * SIZE + x] = border ? 0xFFE5C372 : 0xFF287343;
            }
        }
    }

    public int pixel(int x, int y) {
        if (x < 0 || y < 0 || x >= SIZE || y >= SIZE) {
            return 0;
        }
        return argb[y * SIZE + x];
    }
}
