package de.freezebeds;

import net.minecraft.client.gui.DrawContext;

import java.util.Random;

/** Fallender Schnee in drei Größen. Die Positionen hängen nur von der Zeit ab. */
public final class Snow {
    private static final int FLAKES = 220;
    private static final float[][] SEEDS = new float[FLAKES][4];

    static {
        Random r = new Random(7);
        for (float[] s : SEEDS) {
            for (int i = 0; i < 4; i++) s[i] = r.nextFloat();
        }
    }

    public static void flakes(DrawContext ctx, int x, int y, int width, int height, int count, int alpha) {
        if (width <= 8 || height <= 8 || alpha <= 0) return;
        double t = System.currentTimeMillis() % 3_600_000L / 1000.0;
        for (int i = 0; i < Math.min(count, FLAKES); i++) {
            float[] s = SEEDS[i];
            int r = s[3] > 0.93f ? 3 : s[3] > 0.78f ? 2 : 0;
            double fall = (s[1] * height + t * (10 + s[2] * 20 + r * 6)) % height;
            double sway = Math.sin(t * (0.4 + s[2]) + s[1] * 6.28) * (4 + r * 3);
            int px = x + 3 + (int) Math.floorMod((long) (s[0] * width + sway), (long) (width - 6));
            int py = y + 3 + (int) (fall * (height - 6) / height);
            if (r == 0) {
                int size = s[3] > 0.45f ? 2 : 1;
                ctx.fill(px, py, px + size, py + size, (alpha * 3 / 4 << 24) | 0xFFFFFF);
            } else {
                star(ctx, px, py, r, (alpha << 24) | (r == 3 ? 0xFFFFFF : 0xD6F1FF));
            }
        }
    }

    /** Schneeflocke mit acht Armen. */
    public static void star(DrawContext ctx, int x, int y, int r, int color) {
        ctx.fill(x - r, y, x + r + 1, y + 1, color);
        ctx.fill(x, y - r, x + 1, y + r + 1, color);
        for (int i = 1; i < r; i++) {
            ctx.fill(x - i, y - i, x - i + 1, y - i + 1, color);
            ctx.fill(x + i, y - i, x + i + 1, y - i + 1, color);
            ctx.fill(x - i, y + i, x - i + 1, y + i + 1, color);
            ctx.fill(x + i, y + i, x + i + 1, y + i + 1, color);
        }
    }
}
