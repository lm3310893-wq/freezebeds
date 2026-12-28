package de.freezebeds;

import net.minecraft.client.gui.DrawContext;

import java.util.Random;

/** Alle Eis-Zeichnungen: Winterlandschaft, Eiszapfen und Eisflächen. */
public final class Ice {
    /** Eiszapfen, die von der Kante y nach unten hängen. */
    public static void icicles(DrawContext ctx, int x1, int x2, int y, int maxLength, long seed) {
        Random r = new Random(seed);
        for (int x = x1; x < x2 - 3; ) {
            int w = 3 + r.nextInt(5);
            int len = 3 + r.nextInt(Math.max(1, maxLength - 2));
            if (x + w > x2) break;
            for (int i = 0; i < w; i++) {
                // Spitze in der Mitte, links hell, rechts dunkler
                int l = (int) (len * (1 - Math.abs(i - (w - 1) / 2.0) / (w / 2.0 + 0.3)));
                int color = i < w / 2 ? 0xF0E6F8FF : i == w / 2 ? 0xF0A9DDFB : 0xE06DB6E8;
                if (l > 0) ctx.fill(x + i, y, x + i + 1, y + l, color);
            }
            x += w + r.nextInt(4);
        }
        ctx.fill(x1, y - 2, x2, y + 1, 0xFFDDF4FF);
    }

    private static int inset(int row, int height, int radius) {
        int edge = Math.min(row, height - 1 - row);
        if (edge >= radius) return 0;
        double d = radius - edge - 0.5;
        return (int) Math.round(radius - Math.sqrt(radius * radius - d * d));
    }

    private static int mix(int a, int b, float t) {
        int c = 0;
        for (int shift = 0; shift < 32; shift += 8) {
            c |= (int) (((a >>> shift) & 255) * (1 - t) + ((b >>> shift) & 255) * t) << shift;
        }
        return c;
    }

    /** Abgerundete Fläche mit Farbverlauf und Rand. */
    public static void round(DrawContext ctx, int x, int y, int w, int h, int radius, int top, int bottom, int border) {
        radius = Math.max(0, Math.min(radius, Math.min(w, h) / 2));
        for (int i = 0; i < h; i++) {
            int in = inset(i, h, radius);
            int x1 = x + in, x2 = x + w - in;
            if (i == 0 || i == h - 1) {
                ctx.fill(x1, y + i, x2, y + i + 1, border);
                continue;
            }
            // Rand so breit, dass die Rundung geschlossen bleibt
            int edge = Math.max(1, Math.max(inset(i - 1, h, radius), inset(i + 1, h, radius)) - in);
            ctx.fill(x1, y + i, x1 + edge, y + i + 1, border);
            ctx.fill(x2 - edge, y + i, x2, y + i + 1, border);
            ctx.fill(x1 + edge, y + i, x2 - edge, y + i + 1, mix(top, bottom, i / (float) h));
        }
    }

    /** Eisfläche mit Glanz und hellem Rand. */
    public static void slab(DrawContext ctx, int x, int y, int w, int h, int top, int bottom, int border) {
        int radius = Math.min(9, h / 2);
        round(ctx, x, y, w, h, radius, top, bottom, border);
        ctx.fill(x + radius, y + 2, x + w - radius, y + 3, 0x45FFFFFF);
    }

    private static void mountains(DrawContext ctx, int width, int height, int base, int amplitude, double seed,
                                  int rock, int snow) {
        for (int x = 0; x < width; x += 2) {
            double a = Math.abs((x / 93.0 + seed) % 2 - 1);
            double b = Math.abs((x / 41.0 + seed * 3) % 2 - 1);
            int top = (int) (height - base - a * amplitude - b * amplitude * 0.35);
            ctx.fill(x, top, x + 2, height, rock);
            int cap = (int) (3 + a * amplitude * 0.28 + ((x / 4) % 3));
            ctx.fill(x, top, x + 2, top + cap, snow);
        }
    }

    private static void tree(DrawContext ctx, int x, int ground, int size) {
        ctx.fill(x - 1, ground - 3, x + 2, ground + 1, 0xFF3A2A24);
        for (int layer = 0; layer < 3; layer++) {
            int bottom = ground - 2 - layer * size / 4;
            int half = size / 3 - layer * size / 14;
            for (int i = 0; i < size / 3 && half - i / 2 >= 0; i++) {
                int hw = Math.max(0, half - i * half / (size / 3));
                ctx.fill(x - hw, bottom - i - 1, x + hw + 1, bottom - i, i < 1 ? 0xFFE8F6FF : 0xFF123B4C);
            }
        }
    }

    private static void crystal(DrawContext ctx, int x, int ground, int h, int w) {
        for (int i = -w; i <= w; i++) {
            int top = ground - h + Math.abs(i) * h / (w * 3);
            ctx.fillGradient(x + i, top, x + i + 1, ground, i < 0 ? 0xF0D8F6FF : 0xF07FCBF5, 0xC02A78B8);
        }
        ctx.fill(x, ground - h, x + 1, ground, 0x90FFFFFF);
    }

    /** Das komplette Winterbild für die Menüs. */
    public static void scene(DrawContext ctx, int width, int height) {
        double t = System.currentTimeMillis() % 3_600_000L / 1000.0;
        ctx.fillGradient(0, 0, width, height, 0xFF020617, 0xFF1D5C8F);

        Random r = new Random(3);
        for (int i = 0; i < 90; i++) {
            int x = r.nextInt(Math.max(1, width)), y = r.nextInt(Math.max(1, height / 2));
            int a = (int) (120 + 110 * Math.sin(t * 1.5 + i));
            ctx.fill(x, y, x + 1, y + 1, (Math.max(20, a) << 24) | 0xFFFFFF);
        }

        // Polarlicht
        for (int x = 0; x < width; x += 3) {
            for (int band = 0; band < 2; band++) {
                int y = (int) (height * (0.16 + band * 0.11)
                        + Math.sin(x / 61.0 + t * 0.35 + band * 2) * 14 + Math.sin(x / 23.0 - t * 0.6) * 4);
                int color = band == 0 ? 0x3CF2B0 : 0x8A7CFF;
                int a = (int) (44 + 30 * Math.sin(x / 37.0 + t + band));
                ctx.fillGradient(x, y - 26, x + 3, y, color, (a << 24) | color);
                ctx.fillGradient(x, y, x + 3, y + 7, (a << 24) | color, color);
            }
        }

        // Mond mit Lichthof
        int mx = width - 52, my = 34;
        for (int ring = 3; ring >= 0; ring--) disc(ctx, mx, my, 13 + ring * 4, ring == 0 ? 0xFFEAF7FF : 0x14BDE6FF);
        disc(ctx, mx - 4, my - 3, 3, 0xFFCFE4F2);
        disc(ctx, mx + 5, my + 4, 2, 0xFFCFE4F2);

        mountains(ctx, width, height, height / 5, height / 4, 0.3, 0xFF173B66, 0xFF9CC8E8);
        mountains(ctx, width, height, height / 10, height / 6, 1.1, 0xFF0F2A4A, 0xFFD6EEFC);

        // Schneeboden
        for (int x = 0; x < width; x += 2) {
            int h = (int) (20 + Math.sin(x / 47.0) * 7 + Math.sin(x / 19.0) * 2);
            ctx.fillGradient(x, height - h, x + 2, height, 0xFFF2FAFF, 0xFF9CC3E0);
        }
        int ground = height - 14;
        tree(ctx, 20, ground, 40);
        tree(ctx, 44, ground + 6, 28);
        tree(ctx, width - 62, ground + 4, 32);
        tree(ctx, width - 30, ground, 46);
        crystal(ctx, width / 9 + 40, height - 2, 34, 5);
        crystal(ctx, width / 9 + 52, height - 2, 20, 4);
        crystal(ctx, width - width / 9 - 46, height - 2, 28, 5);
        crystal(ctx, width - width / 9 - 58, height - 2, 16, 3);

        icicles(ctx, 0, width, 0, 20, 11);
        Snow.flakes(ctx, 0, 0, width, height, 200, 225);
    }

    private static void disc(DrawContext ctx, int cx, int cy, int radius, int color) {
        for (int y = -radius; y <= radius; y++) {
            int half = (int) Math.sqrt(radius * radius - y * y);
            ctx.fill(cx - half, cy + y, cx + half + 1, cy + y + 1, color);
        }
    }
}
