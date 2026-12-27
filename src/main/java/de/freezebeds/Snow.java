package de.freezebeds;

import net.minecraft.client.gui.DrawContext;

import java.util.Random;

/** Fallender Schnee für Menüs. Die Positionen hängen nur von der Zeit ab. */
public final class Snow {
    private static final int FLAKES = 120;
    private static final float[][] SEEDS = new float[FLAKES][4];

    static {
        Random r = new Random(7);
        for (float[] s : SEEDS) {
            for (int i = 0; i < 4; i++) s[i] = r.nextFloat();
        }
    }

    public static void flakes(DrawContext ctx, int x, int y, int width, int height, int count, int alpha) {
        if (width <= 0 || height <= 0 || alpha <= 0) return;
        double t = System.currentTimeMillis() % 3_600_000L / 1000.0;
        for (int i = 0; i < Math.min(count, FLAKES); i++) {
            float[] s = SEEDS[i];
            int size = s[3] > 0.85f ? 3 : s[3] > 0.5f ? 2 : 1;
            double fall = (s[1] * height + t * (12 + s[2] * 28)) % height;
            double sway = Math.sin(t * (0.5 + s[2]) + s[1] * 6.28) * 8;
            int px = x + (int) Math.floorMod((long) (s[0] * width + sway), (long) width);
            int py = y + (int) fall;
            ctx.fill(px, py, px + size, py + size, (alpha << 24) | 0xFFFFFF);
        }
    }

    public static void background(DrawContext ctx, int width, int height) {
        ctx.fillGradient(0, 0, width, height, 0xFF050D24, 0xFF2B5C8A);
        // Schneehügel am unteren Rand
        for (int x = 0; x < width; x += 2) {
            int h = (int) (22 + Math.sin(x / 47.0) * 9 + Math.sin(x / 19.0) * 3);
            ctx.fill(x, height - h, x + 2, height, 0xFFDCEEFA);
        }
        flakes(ctx, 0, 0, width, height, FLAKES, 210);
    }
}
