package de.freezebeds;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Consumer;

/**
 * Selbst gemalte Umhänge. Gemalt wird viermal so groß und dann gemittelt, dadurch sind die Kanten weich.
 * Koordinaten beim Malen: x 0..96, y 0..152 (oben ist 0).
 */
public final class CapeArt {
    public static final int COLS = 24, ROWS = 38, W = COLS * 4, H = ROWS * 4;

    public record Design(String id, String name, int[] pixels, int lining) {
        public int at(int col, int row) {
            return pixels[row * COLS + col];
        }
    }

    public static final Map<String, Design> ALL = new LinkedHashMap<>();

    // ---------------------------------------------------------------- Pinsel

    private static final class P {
        final int[] px = new int[W * H];

        void set(int x, int y, int rgb, float alpha) {
            if (x < 0 || y < 0 || x >= W || y >= H || alpha <= 0) return;
            int old = px[y * W + x];
            px[y * W + x] = mix(old, rgb, Math.min(1, alpha));
        }

        /** Farbverlauf von oben nach unten über beliebig viele Farben. */
        P sky(int... stops) {
            for (int y = 0; y < H; y++) {
                float t = y / (float) (H - 1) * (stops.length - 1);
                int i = Math.min(stops.length - 2, (int) t);
                int c = mix(stops[i], stops[i + 1], t - i);
                for (int x = 0; x < W; x++) px[y * W + x] = c;
            }
            return this;
        }

        P oval(float cx, float cy, float rx, float ry, int rgb) {
            for (int y = (int) (cy - ry); y <= cy + ry; y++) {
                for (int x = (int) (cx - rx); x <= cx + rx; x++) {
                    float dx = (x + 0.5f - cx) / rx, dy = (y + 0.5f - cy) / ry;
                    if (dx * dx + dy * dy <= 1) set(x, y, rgb, 1);
                }
            }
            return this;
        }

        /** Weiches Leuchten. */
        P glow(float cx, float cy, float r, int rgb, float strength) {
            for (int y = (int) (cy - r); y <= cy + r; y++) {
                for (int x = (int) (cx - r); x <= cx + r; x++) {
                    float d = (float) Math.hypot(x - cx, y - cy) / r;
                    if (d < 1) set(x, y, rgb, (1 - d) * (1 - d) * strength);
                }
            }
            return this;
        }

        /** Vieleck aus x,y-Paaren. */
        P poly(int rgb, float... p) {
            for (int y = 0; y < H; y++) {
                for (int x = 0; x < W; x++) {
                    float sx = x + 0.5f, sy = y + 0.5f;
                    boolean in = false;
                    for (int i = 0, j = p.length - 2; i < p.length; j = i, i += 2) {
                        if ((p[i + 1] > sy) != (p[j + 1] > sy)
                                && sx < (p[j] - p[i]) * (sy - p[i + 1]) / (p[j + 1] - p[i + 1]) + p[i]) {
                            in = !in;
                        }
                    }
                    if (in) set(x, y, rgb, 1);
                }
            }
            return this;
        }

        /** Vieleck und sein Spiegelbild (Mitte x = 48). */
        P twin(int rgb, float... p) {
            poly(rgb, p);
            float[] m = p.clone();
            for (int i = 0; i < m.length; i += 2) m[i] = W - m[i];
            return poly(rgb, m);
        }

        P line(float x1, float y1, float x2, float y2, float width, int rgb) {
            int steps = (int) Math.max(1, Math.hypot(x2 - x1, y2 - y1) * 2);
            for (int i = 0; i <= steps; i++) {
                float t = i / (float) steps;
                oval(x1 + (x2 - x1) * t, y1 + (y2 - y1) * t, width / 2, width / 2, rgb);
            }
            return this;
        }

        P stars(long seed, int count, int maxY, int rgb) {
            Random r = new Random(seed);
            for (int i = 0; i < count; i++) {
                int x = r.nextInt(W), y = r.nextInt(maxY);
                float size = r.nextInt(6) == 0 ? 2.4f : 1.3f;
                oval(x, y, size, size, rgb);
                if (size > 2) glow(x, y, 8, rgb, 0.6f);
            }
            return this;
        }

        /** Bergkette: zufällig gezackt, nach unten gefüllt. */
        P ridge(long seed, float base, float height, int rgb, int snow) {
            Random r = new Random(seed);
            float[] top = new float[9];
            for (int i = 0; i < top.length; i++) top[i] = base - r.nextFloat() * height;
            for (int x = 0; x < W; x++) {
                float t = x / (float) W * (top.length - 1);
                int i = (int) t;
                float y = top[i] + (top[i + 1] - top[i]) * (t - i);
                for (int k = (int) y; k < H; k++) set(x, k, snow != 0 && k < y + 5 ? snow : rgb, 1);
            }
            return this;
        }

        P pine(float x, float y, float size, int rgb) {
            for (int i = 0; i < 3; i++) {
                float top = y - size + i * size * 0.24f, w = size * (0.22f + i * 0.08f);
                poly(rgb, x, top, x + w, top + size * 0.42f, x - w, top + size * 0.42f);
            }
            return line(x, y - size * 0.2f, x, y, size * 0.07f, rgb);
        }

        /** Verzierter Rand. */
        P trim(int metal, int shine, int gem) {
            for (int y = 0; y < H; y++) {
                for (int x = 0; x < W; x++) {
                    int d = Math.min(Math.min(x, W - 1 - x), Math.min(y, H - 1 - y));
                    if (d < 4) set(x, y, (x + y) % 24 < 8 ? shine : metal, 1);
                    else if (d >= 8 && d < 10) set(x, y, metal, 0.9f);
                }
            }
            for (float[] c : new float[][]{{8, 8}, {W - 8, 8}, {8, H - 8}, {W - 8, H - 8}}) {
                glow(c[0], c[1], 14, gem, 0.8f);
                poly(gem, c[0], c[1] - 6, c[0] + 5, c[1], c[0], c[1] + 6, c[0] - 5, c[1]);
                oval(c[0] - 1, c[1] - 2, 1.5f, 1.5f, 0xFFFFFF);
            }
            return this;
        }
    }

    private static int mix(int a, int b, float t) {
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return (r << 16) | (g << 8) | bl;
    }

    private static void add(String id, String name, int lining, Consumer<P> art) {
        P p = new P();
        art.accept(p);
        int[] small = new int[COLS * ROWS];
        for (int y = 0; y < ROWS; y++) {
            for (int x = 0; x < COLS; x++) {
                int r = 0, g = 0, b = 0;
                for (int k = 0; k < 16; k++) {
                    int c = p.px[(y * 4 + k / 4) * W + x * 4 + k % 4];
                    r += (c >> 16) & 255;
                    g += (c >> 8) & 255;
                    b += c & 255;
                }
                small[y * COLS + x] = 0xFF000000 | (r / 16 << 16) | (g / 16 << 8) | (b / 16);
            }
        }
        ALL.put(id, new Design(id, name, small, 0xFF000000 | lining));
    }

    private static final int GOLD = 0xE8A81C, SHINE = 0xFFE58A;

    static {
        gold();
        purple();
        blue();
        green();
    }

    // ---------------------------------------------------------------- Gold

    private static void gold() {
        add("cape_g_dragon", "Drachenkönig", 0x3A0806, p -> {
            p.sky(0x0A0104, 0x260406, 0x0A0102).glow(48, 70, 44, 0xB02008, 0.6f);
            p.twin(0xFF7A1E, 44, 62, 6, 24, 13, 60, 7, 78, 22, 72, 20, 98, 33, 84, 44, 94);
            p.twin(0xB01810, 42, 68, 16, 40, 20, 62, 17, 74, 27, 70, 27, 84, 36, 76, 43, 86);
            p.twin(0xD8B25A, 38, 52, 22, 20, 32, 30, 45, 48);
            p.poly(0xC9241A, 34, 50, 48, 42, 62, 50, 66, 74, 55, 98, 52, 118, 44, 118, 41, 98, 30, 74);
            p.poly(0xE8452A, 40, 52, 48, 46, 56, 52, 52, 96, 44, 96);
            p.twin(0x1A0203, 33, 66, 45, 72, 37, 76);
            p.twin(0xFFE23A, 35, 68, 43, 72, 38, 74);
            p.glow(39, 72, 9, 0xFFD020, 0.9f).glow(57, 72, 9, 0xFFD020, 0.9f);
            p.twin(0x2A0404, 44, 106, 46, 110, 43, 111).twin(0xFFF4DC, 42, 116, 46, 116, 44, 126);
            p.stars(3, 26, H, 0xFF9A30).trim(GOLD, SHINE, 0xFF2A2A);
        });
        add("cape_g_phoenix", "Phönix", 0x4A1604, p -> {
            p.sky(0x0C0418, 0x220628, 0x3A0A10).glow(48, 62, 40, 0xFF8020, 0.6f);
            int[] colors = {0xFF3214, 0xFF7A0E, 0xFFB416, 0xFFEC60};
            for (int i = 0; i < 4; i++) {
                float k = i * 9;
                p.twin(colors[i], 46, 72 + k / 2, 7 + k, 16 + k, 9 + k, 58 + k, 24 + k, 82 + k / 2, 46, 88);
            }
            p.oval(48, 62, 8, 9, 0xFFE87A).poly(0xFF8A10, 44, 66, 52, 66, 48, 76);
            p.poly(0xFFC828, 40, 68, 56, 68, 52, 98, 44, 98);
            p.poly(0xFF6A0A, 44, 94, 52, 94, 66, 138, 54, 124, 48, 142, 42, 124, 30, 138);
            p.oval(45, 60, 1.8f, 1.8f, 0x3A0A00).oval(51, 60, 1.8f, 1.8f, 0x3A0A00);
            p.stars(9, 30, H, 0xFFE9A0).trim(GOLD, SHINE, 0xFF7A1A);
        });
        add("cape_g_king", "Königscape", 0x2A0A42, p -> {
            p.sky(0x7A26B4, 0x4A1278, 0x1E0636).glow(48, 78, 46, 0xC070FF, 0.6f);
            p.poly(0xF4F0FA, 0, 0, 96, 0, 96, 26, 72, 34, 48, 26, 24, 34, 0, 26);
            for (int i = 0; i < 6; i++) p.poly(0x201420, 10 + i * 15, 12, 14 + i * 15, 18, 10 + i * 15, 22, 6 + i * 15, 18);
            p.poly(0xFFC93C, 24, 100, 20, 62, 34, 78, 48, 52, 62, 78, 76, 62, 72, 100);
            p.poly(0xE8A81C, 24, 100, 72, 100, 72, 110, 24, 110);
            p.oval(20, 60, 4, 4, SHINE).oval(48, 50, 5, 5, SHINE).oval(76, 60, 4, 4, SHINE);
            p.oval(48, 90, 5, 6, 0xE8243A).oval(33, 92, 3.5f, 4, 0x2A8AE8).oval(63, 92, 3.5f, 4, 0x2AC86A);
            p.line(48, 118, 48, 138, 3, GOLD).line(40, 128, 56, 128, 3, GOLD).stars(5, 14, H, 0xE8C8FF);
            p.trim(GOLD, SHINE, 0xC070FF);
        });
        add("cape_g_wolf", "Frostwolf", 0x0A1A36, p -> {
            p.sky(0x040A1E, 0x0E2A52, 0x123A5E).stars(11, 40, 80, 0xDCEEFF);
            p.line(0, 34, 40, 18, 9, 0x1E9A8A).line(40, 18, 96, 38, 7, 0x3CD8A8).glow(30, 24, 34, 0x40F0C0, 0.5f);
            p.twin(0xB8D0E8, 24, 84, 22, 40, 42, 60);
            p.twin(0x5A7A9E, 28, 74, 27, 52, 38, 64);
            p.poly(0xE8F2FC, 24, 74, 40, 58, 56, 58, 72, 74, 66, 98, 54, 116, 48, 122, 42, 116, 30, 98);
            p.twin(0xA9C2DC, 24, 76, 34, 96, 44, 112, 36, 88);
            p.twin(0x0A1830, 33, 80, 45, 86, 36, 89).twin(0x60E8FF, 36, 82, 43, 86, 37, 87);
            p.glow(39, 85, 8, 0x60E8FF, 0.8f).glow(57, 85, 8, 0x60E8FF, 0.8f);
            p.poly(0x0A1830, 42, 108, 54, 108, 48, 117).ridge(4, 148, 18, 0x0A1628, 0xBFD8F0);
            p.trim(0xC8D8EC, 0xFFFFFF, 0x50D8FF);
        });
        add("cape_g_galaxy", "Sternenherrscher", 0x0C0626, p -> {
            p.sky(0x0A0420, 0x1A0A48, 0x08031A).stars(21, 70, H, 0xFFFFFF);
            p.glow(48, 76, 52, 0x6A3CFF, 0.8f).glow(30, 100, 34, 0xFF3CA8, 0.55f).glow(66, 48, 34, 0x2AC8FF, 0.55f);
            for (int arm = 0; arm < 3; arm++) {
                for (int i = 0; i < 90; i++) {
                    float t = i / 90f, a = arm * 2.094f + t * 4.6f, r = 5 + t * 40;
                    p.oval(48 + (float) Math.cos(a) * r, 76 + (float) Math.sin(a) * r * 1.15f,
                            3.4f * (1 - t) + 0.8f, 3.4f * (1 - t) + 0.8f, mix(0xFFF0FF, 0x7C6CFF, t));
                }
            }
            p.glow(48, 76, 18, 0xFFFFFF, 1).trim(GOLD, SHINE, 0x9A6AFF);
        });
        add("cape_g_skull", "Schattenschädel", 0x101018, p -> {
            p.sky(0x08080E, 0x1C1230, 0x06040A).glow(48, 66, 50, 0x7A2CE8, 0.8f);
            p.poly(0xECE8F4, 24, 54, 32, 40, 48, 34, 64, 40, 72, 54, 70, 78, 62, 86, 62, 104, 34, 104, 34, 86, 26, 78);
            p.poly(0xC8C0D8, 60, 40, 72, 54, 70, 78, 62, 86, 62, 104, 55, 104, 62, 74);
            p.oval(37, 68, 8, 10, 0x0A0612).oval(59, 68, 8, 10, 0x0A0612);
            p.glow(37, 69, 11, 0xC060FF, 1).glow(59, 69, 11, 0xC060FF, 1);
            p.oval(37, 69, 2.5f, 3, 0xFFFFFF).oval(59, 69, 2.5f, 3, 0xFFFFFF);
            p.poly(0x1A1226, 48, 76, 53, 88, 43, 88);
            for (int x = 40; x <= 56; x += 8) p.line(x, 94, x, 104, 2.5f, 0x1A1226);
            p.line(18, 116, 78, 138, 6, 0xD8D0E8).line(78, 116, 18, 138, 6, 0xD8D0E8);
            p.stars(8, 24, H, 0xB080FF).trim(GOLD, SHINE, 0xC060FF);
        });
        add("cape_g_sword", "Goldklinge", 0x0E2A44, p -> {
            p.sky(0x06101E, 0x10365A, 0x06101E).glow(48, 70, 54, 0x30A8E8, 0.7f);
            for (int i = 0; i < 12; i++) {
                float a = i * 0.5236f;
                p.line(48, 64, 48 + (float) Math.cos(a) * 60, 64 + (float) Math.sin(a) * 60, 1.5f, 0x2A6A98);
            }
            p.glow(48, 60, 30, 0xC8F4FF, 0.8f);
            p.poly(0xF0FCFF, 48, 14, 56, 30, 54, 96, 42, 96, 40, 30).poly(0x8AD4F0, 48, 14, 56, 30, 54, 96, 48, 96);
            p.poly(GOLD, 26, 90, 34, 96, 62, 96, 70, 90, 66, 104, 30, 104);
            p.line(48, 104, 48, 128, 9, 0x6A3A14).line(44, 110, 52, 114, 2, SHINE).line(44, 118, 52, 122, 2, SHINE);
            p.oval(48, 132, 7, 7, GOLD).oval(48, 132, 3.5f, 3.5f, 0x30D8FF).oval(48, 100, 4, 4, 0xE8243A);
            p.stars(15, 22, H, 0xC8F4FF).trim(GOLD, SHINE, 0x30D8FF);
        });
        add("cape_g_freeze", "Freeze Legende", 0x0B3A66, p -> {
            p.sky(0x0A2A5A, 0x1470B8, 0x08204A).glow(48, 72, 52, 0xA8ECFF, 0.85f);
            for (int i = 0; i < 6; i++) {
                float a = i * 1.0472f + 1.5708f, dx = (float) Math.cos(a), dy = (float) Math.sin(a);
                p.line(48, 72, 48 + dx * 36, 72 + dy * 36, 5, 0xF4FDFF);
                for (int k = 1; k <= 2; k++) {
                    float bx = 48 + dx * 13 * k, by = 72 + dy * 13 * k;
                    for (float side : new float[]{0.8f, -0.8f}) {
                        p.line(bx, by, bx + (float) Math.cos(a + side) * 11, by + (float) Math.sin(a + side) * 11,
                                3.5f, 0xDDF6FF);
                    }
                }
                p.oval(48 + dx * 37, 72 + dy * 37, 3.5f, 3.5f, 0x8AE0FF);
            }
            p.glow(48, 72, 16, 0xFFFFFF, 1).ridge(12, 146, 22, 0x9AD8F8, 0xFFFFFF).stars(2, 30, 120, 0xFFFFFF);
            p.trim(0xDDF2FF, 0xFFFFFF, 0x38C8FF);
        });
    }

    // ---------------------------------------------------------------- Lila

    private static void purple() {
        add("cape_p_synth", "Synthwave", 0x240A40, p -> {
            p.sky(0x140428, 0x4A0A6A, 0xC8266A, 0x14042A).stars(31, 30, 50, 0xFFD8F8);
            p.glow(48, 74, 44, 0xFF7A30, 0.6f).oval(48, 74, 27, 27, 0xFFB020).oval(48, 66, 23, 18, 0xFFE050);
            for (int i = 0; i < 5; i++) p.line(14, 74 + i * 6, 82, 74 + i * 6, 1.4f + i * 0.5f, 0x8A165E);
            p.poly(0x12032A, 0, 102, 96, 102, 96, 152, 0, 152);
            for (int i = -5; i <= 5; i++) p.line(48 + i * 4, 102, 48 + i * 22, 152, 1.6f, 0xFF3CC8);
            for (int i = 0; i < 6; i++) p.line(0, 103 + i * i * 1.7f + i * 2, 96, 103 + i * i * 1.7f + i * 2, 1.6f, 0x30E8FF);
        });
        add("cape_p_sakura", "Sakura", 0x3A1236, p -> {
            p.sky(0x2A0E3A, 0x8A3A78, 0xF09AB8).oval(66, 40, 17, 17, 0xFFF0E0).glow(66, 40, 34, 0xFFD0E0, 0.6f);
            p.line(0, 128, 34, 92, 9, 0x2A0E18).line(34, 92, 44, 54, 6, 0x2A0E18).line(34, 92, 78, 78, 4.5f, 0x2A0E18)
                    .line(44, 68, 14, 40, 3.5f, 0x2A0E18);
            Random r = new Random(44);
            for (float[] c : new float[][]{{44, 52}, {14, 40}, {78, 76}, {58, 86}, {30, 58}}) {
                for (int i = 0; i < 22; i++) {
                    float x = c[0] + r.nextFloat() * 28 - 14, y = c[1] + r.nextFloat() * 20 - 10;
                    p.oval(x, y, 3.6f, 3.4f, r.nextBoolean() ? 0xFFB6D2 : 0xFF86B4).oval(x, y, 1.2f, 1.2f, 0xFFF0F6);
                }
            }
            for (int i = 0; i < 20; i++) p.oval(r.nextInt(96), 90 + r.nextInt(60), 2.6f, 1.8f, 0xFFD0E2);
        });
        add("cape_p_moon", "Vollmond", 0x0C0C2A, p -> {
            p.sky(0x06061C, 0x1C1650, 0x4A3A8A).stars(51, 55, 100, 0xFFFFFF);
            p.glow(48, 50, 44, 0xB8C0FF, 0.7f).oval(48, 50, 25, 25, 0xF4F0D8)
                    .oval(40, 44, 6, 6, 0xD8D0B0).oval(57, 60, 4.5f, 4.5f, 0xD8D0B0).oval(56, 40, 3, 3, 0xD8D0B0);
            p.ridge(3, 112, 30, 0x2E2460, 0x8A7ACC).ridge(7, 132, 28, 0x1A1340, 0).ridge(9, 150, 18, 0x0A0620, 0);
        });
        add("cape_p_portal", "Portal", 0x1A0630, p -> {
            p.sky(0x0A0214, 0x180630, 0x0A0214);
            for (int y = 0; y < H; y++) {
                for (int x = 0; x < W; x++) {
                    float dx = x - 48, dy = (y - 76) * 0.72f;
                    float d = (float) Math.hypot(dx, dy), a = (float) Math.atan2(dy, dx);
                    float swirl = (float) Math.max(0, Math.sin(a * 3 + d * 0.23f));
                    if (d < 52) p.set(x, y, mix(0x5A14A8, 0xF0A8FF, swirl * swirl), (1 - d / 52) * 1.4f);
                }
            }
            p.glow(48, 76, 22, 0xFFFFFF, 0.95f).stars(61, 34, H, 0xE8B8FF);
        });
        add("cape_p_storm", "Gewitter", 0x141430, p -> {
            p.sky(0x0C0C20, 0x2A2458, 0x10102A);
            Random r = new Random(5);
            for (int i = 0; i < 30; i++) p.oval(r.nextInt(96), r.nextInt(40), 11, 8, r.nextBoolean() ? 0x3A3468 : 0x50487E);
            p.glow(50, 70, 48, 0x8A80FF, 0.7f);
            p.poly(0xFFF6B0, 56, 30, 28, 82, 46, 82, 34, 134, 72, 68, 52, 68, 68, 30);
            p.poly(0xFFFFFF, 58, 34, 38, 74, 52, 74, 42, 112, 62, 72, 48, 72, 64, 34);
            for (int i = 0; i < 40; i++) {
                float x = r.nextInt(96), y = 40 + r.nextInt(108);
                p.line(x, y, x - 3, y + 9, 1.1f, 0x6A88D8);
            }
        });
        add("cape_p_lava", "Lava", 0x240604, p -> {
            p.sky(0x140404, 0x240806, 0x3A0C04).glow(48, 150, 90, 0xFF5A08, 0.9f);
            Random r = new Random(77);
            for (int i = 0; i < 9; i++) {
                float x = r.nextInt(96), y = 30 + r.nextInt(30);
                while (y < 152) {
                    float nx = x + r.nextInt(25) - 12, ny = y + 10 + r.nextInt(12);
                    p.line(x, y, nx, ny, 4.5f, 0xE83A06).line(x, y, nx, ny, 2, 0xFFC428);
                    x = nx;
                    y = ny;
                }
            }
            p.stars(70, 26, 70, 0xFF8A20);
        });
        add("cape_p_ender", "Leerenaugen", 0x0A0612, p -> {
            p.sky(0x030106, 0x14082A, 0x030106).glow(48, 70, 46, 0x6A18B8, 0.6f);
            p.twin(0xE060FF, 14, 64, 42, 68, 40, 76, 16, 72).twin(0xFFD8FF, 24, 67, 36, 69, 35, 73, 25, 71);
            p.glow(28, 70, 20, 0xD040FF, 0.8f).glow(68, 70, 20, 0xD040FF, 0.8f);
            Random r = new Random(8);
            for (int i = 0; i < 46; i++) {
                float x = r.nextInt(96), y = r.nextInt(152), s = 1.5f + r.nextInt(3);
                p.poly(r.nextBoolean() ? 0xB050F0 : 0x6A28A8, x, y, x + s, y, x + s, y + s, x, y + s);
            }
        });
        add("cape_p_sunset", "Abendrot", 0x3A1240, p -> {
            p.sky(0x2A1458, 0x8A2E78, 0xF0604A, 0xFFB858).oval(48, 92, 20, 20, 0xFFF0B0).glow(48, 92, 48, 0xFFD070, 0.7f);
            p.ridge(13, 112, 26, 0x6A2458, 0).ridge(17, 128, 22, 0x3A1240, 0).ridge(23, 144, 14, 0x1A0828, 0);
            for (float[] b : new float[][]{{24, 36}, {38, 28}, {68, 46}}) {
                p.line(b[0] - 7, b[1] - 3, b[0], b[1], 2, 0x240A30).line(b[0], b[1], b[0] + 7, b[1] - 3, 2, 0x240A30);
            }
        });
    }

    // ---------------------------------------------------------------- Blau

    private static void blue() {
        add("cape_b_aurora", "Polarlicht", 0x081430, p -> {
            p.sky(0x030818, 0x0A1E40, 0x10304A).stars(81, 40, 100, 0xFFFFFF);
            for (int x = 0; x < W; x++) {
                float a = 30 + (float) Math.sin(x * 0.07f) * 14, b = 58 + (float) Math.sin(x * 0.11f + 2) * 12;
                for (int y = 0; y < 60; y++) {
                    p.set(x, (int) a + y, 0x30F0A0, (1 - y / 60f) * (0.55f + 0.35f * (float) Math.sin(x * 0.5f)));
                    p.set(x, (int) b + y / 2, 0x7A60FF, (1 - y / 60f) * 0.55f);
                }
            }
            for (int i = 0; i < 9; i++) p.pine(i * 12, 150, 30 + (i * 7 % 18), 0x04101C);
        });
        add("cape_b_wave", "Große Welle", 0x0A2448, p -> {
            p.sky(0xF6E4C0, 0xE8D0A8).oval(68, 34, 15, 15, 0xE85038);
            for (int row = 0; row < 4; row++) {
                float y = 76 + row * 22;
                int color = new int[]{0x3A8AC8, 0x2468A8, 0x164A84, 0x0C2E5C}[row];
                for (int x = -10 + row % 2 * 16; x < 112; x += 32) {
                    p.oval(x, y + 14, 21, 20, 0xF4FAFF).oval(x + 2, y + 17, 20, 19, color).oval(x + 9, y + 9, 5, 5, 0xF4FAFF)
                            .oval(x + 11, y + 11, 4.5f, 4.5f, color);
                }
                p.poly(color, 0, y + 20, 96, y + 20, 96, 152, 0, 152);
            }
        });
        add("cape_b_ice", "Eisberge", 0x0E2A52, p -> {
            p.sky(0x123A70, 0x5AA8E0, 0xC8ECFF).oval(26, 32, 11, 11, 0xFFFFFF).glow(26, 32, 30, 0xFFFFFF, 0.6f);
            p.poly(0xF4FCFF, 6, 104, 34, 48, 48, 74, 62, 40, 92, 104);
            p.poly(0x8AC4EC, 34, 48, 48, 74, 44, 104, 30, 104).poly(0x8AC4EC, 62, 40, 92, 104, 66, 104, 72, 72);
            p.poly(0x1A5A94, 0, 104, 96, 104, 96, 152, 0, 152).poly(0x5AA0D0, 16, 104, 80, 104, 62, 136, 38, 130);
            for (int i = 0; i < 7; i++) p.line(6 + i * 13 % 70, 112 + i * 6, 22 + i * 13 % 70, 112 + i * 6, 1.6f, 0xBDE6FF);
        });
        add("cape_b_deep", "Tiefsee", 0x04182E, p -> {
            p.sky(0x0A5A8A, 0x06284E, 0x020A1A);
            for (int i = 0; i < 4; i++) p.line(14 + i * 24, 0, i * 30 - 6, 90, 5, 0x146A98);
            p.glow(50, 62, 36, 0x50F0FF, 0.6f).oval(50, 58, 21, 17, 0x78E8F8).oval(50, 54, 15, 10, 0xC8FAFF)
                    .poly(0x0E4A74, 28, 62, 72, 62, 72, 78, 28, 78);
            p.oval(50, 62, 21, 4, 0x78E8F8);
            for (int i = 0; i < 5; i++) {
                float x = 34 + i * 8;
                for (int y = 64; y < 120 - i % 2 * 14; y += 2) {
                    p.oval(x + (float) Math.sin(y * 0.18f + i) * 3.5f, y, 1.4f, 1.4f, 0x60D8F0);
                }
            }
            Random r = new Random(3);
            for (int i = 0; i < 24; i++) p.oval(r.nextInt(96), r.nextInt(152), 1.8f, 1.8f, 0x8AD8FF);
        });
        add("cape_b_city", "Nachtstadt", 0x0A1030, p -> {
            p.sky(0x08102E, 0x1E3A7A, 0x4A68B0).stars(91, 30, 60, 0xFFFFFF).oval(72, 28, 10, 10, 0xF0F4FF);
            Random r = new Random(15);
            for (int layer = 0; layer < 2; layer++) {
                for (int x = -4; x < 96; x += 14) {
                    int top = (layer == 0 ? 60 : 90) + r.nextInt(30);
                    p.poly(layer == 0 ? 0x16204E : 0x080C24, x, top, x + 14, top, x + 14, 152, x, 152);
                    for (int wy = top + 5; wy < 148; wy += 9) {
                        for (int wx = x + 3; wx < x + 12; wx += 6) {
                            if (r.nextInt(3) == 0) {
                                int c = r.nextBoolean() ? 0xFFE070 : 0x70E8FF;
                                p.poly(c, wx, wy, wx + 3, wy, wx + 3, wy + 4, wx, wy + 4);
                            }
                        }
                    }
                }
            }
        });
        add("cape_b_crystal", "Kristallhöhle", 0x0A1440, p -> {
            p.sky(0x060A24, 0x101E58, 0x060A24).glow(48, 120, 60, 0x3070FF, 0.7f);
            for (float[] c : new float[][]{{20, 150, 12, 70}, {48, 150, 16, 112}, {74, 150, 13, 86}, {4, 150, 8, 42},
                    {92, 150, 8, 50}, {32, 0, 9, 40}, {70, 0, 11, 54}}) {
                float x = c[0], base = c[1], w = c[2], tip = base == 0 ? c[3] : base - c[3];
                float shoulder = base == 0 ? tip - w : tip + w;
                p.poly(0x7AC8FF, x - w, base, x - w, shoulder, x, tip, x, base);
                p.poly(0x2A6AD8, x, base, x, tip, x + w, shoulder, x + w, base);
                p.line(x - w * 0.5f, base, x - w * 0.5f, shoulder, 1.8f, 0xE0F6FF).glow(x, tip, 14, 0xC8F0FF, 0.9f);
            }
            p.stars(19, 30, H, 0xC8E8FF);
        });
        add("cape_b_clouds", "Wolkenhimmel", 0x2A6AC0, p -> {
            p.sky(0x2A6AD8, 0x68B0F8, 0xD8F0FF).glow(72, 30, 34, 0xFFF6C0, 0.9f).oval(72, 30, 12, 12, 0xFFFBE0);
            for (float[] c : new float[][]{{28, 62}, {66, 96}, {22, 124}, {74, 142}}) {
                p.oval(c[0], c[1] + 3, 22, 8, 0xC8DCF4).oval(c[0] - 8, c[1] - 3, 11, 10, 0xFFFFFF)
                        .oval(c[0] + 5, c[1] - 7, 13, 12, 0xFFFFFF).oval(c[0] + 15, c[1], 9, 7, 0xFFFFFF)
                        .oval(c[0], c[1] + 1, 20, 6, 0xFFFFFF);
            }
        });
        add("cape_b_heart", "Herzschlag", 0x101E44, p -> {
            p.sky(0x081030, 0x14306A, 0x081030).glow(48, 70, 48, 0x40A0FF, 0.7f);
            p.oval(35, 60, 16, 16, 0x6AD0FF).oval(61, 60, 16, 16, 0x6AD0FF).poly(0x6AD0FF, 20, 66, 76, 66, 48, 102);
            p.oval(30, 54, 5, 4, 0xF0FCFF);
            p.line(0, 120, 28, 120, 2.5f, 0x8AF0FF).line(28, 120, 38, 102, 2.5f, 0x8AF0FF)
                    .line(38, 102, 52, 138, 2.5f, 0x8AF0FF).line(52, 138, 62, 120, 2.5f, 0x8AF0FF)
                    .line(62, 120, 96, 120, 2.5f, 0x8AF0FF);
        });
    }

    // ---------------------------------------------------------------- Grün

    private static void green() {
        add("cape_n_forest", "Glühwürmchen", 0x0A2018, p -> {
            p.sky(0x06141A, 0x104038, 0x1E6A48).oval(64, 30, 12, 12, 0xE8FFE8).glow(64, 30, 30, 0xC0FFD0, 0.6f);
            for (int i = 0; i < 8; i++) p.pine(i * 14, 110 + i % 3 * 6, 42, 0x145038);
            for (int i = 0; i < 7; i++) p.pine(6 + i * 15, 152, 54 + i % 2 * 12, 0x061A14);
            Random r = new Random(4);
            for (int i = 0; i < 16; i++) {
                float x = r.nextInt(96), y = 60 + r.nextInt(80);
                p.glow(x, y, 7, 0xD8FF60, 1).oval(x, y, 1.6f, 1.6f, 0xFFFFD0);
            }
        });
        add("cape_n_matrix", "Code-Regen", 0x041408, p -> {
            p.sky(0x010601, 0x04180A, 0x010601);
            Random r = new Random(6);
            for (int x = 2; x < 96; x += 8) {
                for (int k = 0; k < 2; k++) {
                    int head = r.nextInt(170), length = 30 + r.nextInt(50);
                    for (int y = head; y > head - length && y >= 0; y -= 6) {
                        float fade = 1 - (head - y) / (float) length;
                        int c = y == head ? 0xE0FFE8 : mix(0x0A4018, 0x30F060, fade);
                        p.poly(c, x, y - 4, x + 4 + r.nextInt(2), y - 4, x + 4, y, x, y);
                    }
                }
            }
        });
        add("cape_n_emerald", "Smaragd", 0x0A3020, p -> {
            p.sky(0x08281C, 0x146A48, 0x08281C).glow(48, 74, 50, 0x50F0A0, 0.6f);
            p.poly(0x1FA868, 48, 28, 74, 50, 74, 100, 48, 124, 22, 100, 22, 50);
            p.poly(0x8CF8C4, 48, 28, 74, 50, 60, 58, 48, 48).poly(0x4AD898, 48, 28, 48, 48, 36, 58, 22, 50);
            p.poly(0x34C080, 36, 58, 48, 48, 60, 58, 60, 94, 48, 104, 36, 94);
            p.poly(0x0E7048, 74, 100, 60, 94, 48, 104, 48, 124).poly(0x158A58, 22, 100, 36, 94, 48, 104, 48, 124);
            p.line(40, 62, 40, 86, 3, 0xD8FFEC).glow(60, 46, 14, 0xFFFFFF, 0.9f).stars(33, 24, H, 0xC8FFE0);
        });
        add("cape_n_clover", "Kleeblatt", 0x0E3A18, p -> {
            p.sky(0x1A6A2A, 0x3CA848, 0x14521E).glow(48, 66, 46, 0xC8FF90, 0.6f);
            p.line(48, 70, 58, 124, 5, 0x0E4A18);
            for (float[] c : new float[][]{{48, 46}, {48, 90}, {26, 68}, {70, 68}}) {
                p.oval(c[0], c[1], 17, 17, 0x0E4A18).oval(c[0], c[1], 14.5f, 14.5f, 0x5AE060)
                        .oval(c[0] - 3, c[1] - 4, 6, 5, 0xA8FF90);
            }
            p.oval(48, 68, 7, 7, 0x2A9A38).stars(12, 22, H, 0xF0FFB0);
        });
        add("cape_n_bamboo", "Bambus", 0x1A3018, p -> {
            p.sky(0xE8F4D0, 0xA8D090, 0x5A9058).oval(68, 34, 14, 14, 0xF8F8E0);
            for (float[] s : new float[][]{{16, 7}, {36, 10}, {78, 8}}) {
                p.line(s[0], 0, s[0] + 3, 152, s[1], 0x2A6A2A).line(s[0] - 1.5f, 0, s[0] + 1.5f, 152, 2, 0x6AB048);
                for (int y = 14 + (int) s[1]; y < 152; y += 28) p.line(s[0] - 6, y, s[0] + 9, y, 2.4f, 0x12401A);
            }
            for (float[] l : new float[][]{{40, 30}, {62, 76}, {20, 92}, {58, 124}, {84, 106}}) {
                p.poly(0x1E5A24, l[0], l[1], l[0] + 22, l[1] - 7, l[0] + 12, l[1] + 3);
                p.poly(0x2E7A30, l[0], l[1], l[0] + 16, l[1] + 12, l[0] + 5, l[1] + 7);
            }
        });
        add("cape_n_toxic", "Giftblasen", 0x143008, p -> {
            p.sky(0x0A1804, 0x1E4A08, 0x48A010).glow(48, 150, 80, 0xB8FF20, 0.8f);
            Random r = new Random(14);
            for (int i = 0; i < 26; i++) {
                float x = r.nextInt(96), y = 20 + r.nextInt(130), s = 3 + r.nextInt(9);
                p.glow(x, y, s * 1.8f, 0xA0FF20, 0.5f).oval(x, y, s, s, 0x7AD818).oval(x, y, s - 2, s - 2, 0x2E6A0A)
                        .oval(x - s / 3, y - s / 3, s / 4, s / 4, 0xF0FFC0);
            }
        });
        add("cape_n_meadow", "Sommerwiese", 0x1E4A14, p -> {
            p.sky(0x60B8F0, 0xC8ECF8, 0xF0F8C8).oval(26, 30, 12, 12, 0xFFF090).glow(26, 30, 30, 0xFFF6A0, 0.7f);
            p.ridge(41, 108, 20, 0x78C040, 0).ridge(43, 128, 16, 0x4A9A28, 0).ridge(47, 146, 10, 0x2A6A18, 0);
            Random r = new Random(9);
            for (int i = 0; i < 26; i++) {
                float x = r.nextInt(96), y = 112 + r.nextInt(38);
                int c = new int[]{0xFF6A88, 0xFFFFFF, 0xFFD838, 0xC890FF}[r.nextInt(4)];
                p.oval(x, y, 2.8f, 2.8f, c).oval(x, y, 1, 1, 0xB87810);
            }
        });
        add("cape_n_creek", "Smaragdnacht", 0x062820, p -> {
            p.sky(0x041418, 0x0A3A38, 0x147060).stars(57, 40, 90, 0xC8FFF0);
            p.glow(48, 44, 36, 0x60FFC0, 0.6f).oval(48, 44, 17, 17, 0xD8FFE8).oval(56, 39, 15, 15, 0x0A3634);
            p.ridge(31, 114, 34, 0x0C4438, 0x60D8A8).ridge(37, 136, 24, 0x062820, 0);
        });
    }

    static List<Design> list() {
        return new ArrayList<>(ALL.values());
    }
}
