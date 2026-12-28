package de.freezebeds;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Eigene Himmel, komplett berechnet (keine fremden Bilder).
 * Richtung: y zeigt nach oben.
 */
public final class SkyStyle {
    public final String id, name;
    private final int horizon, middle, zenith;
    private int cloud, aurora, nebula, mountain, disc, rainbow;
    private float cloudCover, discX, discY, discZ, discSize;
    private int stars;
    private boolean stripes;

    private SkyStyle(String id, String name, int horizon, int middle, int zenith) {
        this.id = id;
        this.name = name;
        this.horizon = horizon;
        this.middle = middle;
        this.zenith = zenith;
    }

    private SkyStyle clouds(int color, float cover) { cloud = color; cloudCover = cover; return this; }
    private SkyStyle stars(int count) { stars = count; return this; }
    private SkyStyle aurora(int color) { aurora = color; return this; }
    private SkyStyle nebula(int color) { nebula = color; return this; }
    private SkyStyle mountains(int color) { mountain = color; return this; }
    private SkyStyle rainbow() { rainbow = 1; return this; }
    private SkyStyle stripes() { stripes = true; return this; }

    private SkyStyle disc(int color, float size, float height) {
        disc = color;
        discSize = size;
        double e = Math.toRadians(height);
        discX = 0;
        discY = (float) Math.sin(e);
        discZ = (float) Math.cos(e);
        return this;
    }

    public static final List<SkyStyle> ALL = List.of(
            new SkyStyle("aurora", "Polarlicht", 0x1B4A66, 0x0B1F3F, 0x030716).aurora(0x3CF2A0).stars(500),
            new SkyStyle("stars", "Sternennacht", 0x232A55, 0x0C1030, 0x020208).stars(1400).disc(0xF4F1DC, 5, 38),
            new SkyStyle("galaxy", "Galaxie", 0x2A1650, 0x130A30, 0x03020C).nebula(0x9A4CFF).stars(1500),
            new SkyStyle("sunset", "Sonnenuntergang", 0xFF9A4D, 0xD0567A, 0x2B2A66).clouds(0xFFC9A0, 0.45f).disc(0xFFE7A0, 8, 9),
            new SkyStyle("pink", "Rosa Wolken", 0xFFD1E3, 0xD9A6F0, 0x7F8FE0).clouds(0xFFFFFF, 0.6f),
            new SkyStyle("dream", "Lila Träume", 0xC9B6FF, 0x8A72E0, 0x3D2E8C).clouds(0xEDE4FF, 0.55f).stars(200),
            new SkyStyle("blood", "Blutrot", 0xFF6A3D, 0x9E1B1B, 0x24040A).clouds(0xFFB08A, 0.5f),
            new SkyStyle("synth", "Synthwave", 0xFF4F7B, 0x8A1E6E, 0x120A2E).disc(0xFFD03A, 16, 10).stripes().mountains(0x1A0B30).stars(250),
            new SkyStyle("sea", "Wolkenmeer", 0xF4FBFF, 0x9FD0F0, 0x3F7FC8).clouds(0xFFFFFF, 0.65f),
            new SkyStyle("golden", "Goldene Stunde", 0xFFE7A8, 0xF2B25C, 0x4F78A8).clouds(0xFFF0C8, 0.5f).disc(0xFFFFFF, 6, 16),
            new SkyStyle("icenight", "Eisnacht", 0x7FB4D8, 0x274F7C, 0x081530).stars(600).disc(0xEAF7FF, 9, 30).mountains(0xBFD9EC),
            new SkyStyle("rainbow", "Regenbogen", 0xCDEBFF, 0x7FBDF2, 0x3A74D0).clouds(0xFFFFFF, 0.4f).rainbow(),
            new SkyStyle("purplepeaks", "Lila Berge", 0xE06FD0, 0x6A2FB0, 0x14083A).mountains(0x2A1152).stars(400),
            new SkyStyle("desert", "Rote Wüste", 0xF0778A, 0xA83A68, 0x3A1A48).mountains(0x1F2A55),
            new SkyStyle("forest", "Dunkelwald", 0x3A3F9A, 0x20226A, 0x0A0A2A).mountains(0x0B0D2C).stars(300),
            new SkyStyle("dark", "Finsternis", 0xB8B8B8, 0x3A3A3A, 0x050505).clouds(0x8A8A8A, 0.55f),
            new SkyStyle("fairy", "Feenland", 0xFFB29A, 0x9C4A7A, 0x1C1030).clouds(0xFFD0B8, 0.4f).stars(500),
            new SkyStyle("emerald", "Smaragdnebel", 0x14453A, 0x072218, 0x010806).nebula(0x2BE08C).stars(900),
            new SkyStyle("day", "Klarer Tag", 0xBFE3FF, 0x6FB4FF, 0x2A6FE0).clouds(0xFFFFFF, 0.25f).disc(0xFFFBE0, 6, 50),
            new SkyStyle("storm", "Schneesturm", 0xE4ECF4, 0xA8B8CA, 0x5F7086).clouds(0xF8FBFF, 0.75f).stars(350));

    public static SkyStyle byId(String id) {
        for (SkyStyle s : ALL) {
            if (s.id.equals(id)) return s;
        }
        return null;
    }

    private static float hash(int x, int y, int z) {
        int h = x * 374761393 + y * 668265263 + z * 1274126177;
        h = (h ^ (h >>> 13)) * 1274126177;
        return ((h ^ (h >>> 16)) & 0xFFFF) / 65535f;
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    private static float noise(float x, float y, float z) {
        int ix = (int) Math.floor(x), iy = (int) Math.floor(y), iz = (int) Math.floor(z);
        float fx = x - ix, fy = y - iy, fz = z - iz;
        fx = fx * fx * (3 - 2 * fx);
        fy = fy * fy * (3 - 2 * fy);
        fz = fz * fz * (3 - 2 * fz);
        return lerp(lerp(lerp(hash(ix, iy, iz), hash(ix + 1, iy, iz), fx),
                        lerp(hash(ix, iy + 1, iz), hash(ix + 1, iy + 1, iz), fx), fy),
                lerp(lerp(hash(ix, iy, iz + 1), hash(ix + 1, iy, iz + 1), fx),
                        lerp(hash(ix, iy + 1, iz + 1), hash(ix + 1, iy + 1, iz + 1), fx), fy), fz);
    }

    private static float clouds(float x, float y, float z) {
        return noise(x, y, z) * 0.55f + noise(x * 2.1f, y * 2.1f, z * 2.1f) * 0.3f
                + noise(x * 4.3f, y * 4.3f, z * 4.3f) * 0.15f;
    }

    private static int blend(int a, int b, float t) {
        t = Math.max(0, Math.min(1, t));
        int r = (int) lerp((a >> 16) & 255, (b >> 16) & 255, t);
        int g = (int) lerp((a >> 8) & 255, (b >> 8) & 255, t);
        int bl = (int) lerp(a & 255, b & 255, t);
        return (r << 16) | (g << 8) | bl;
    }

    /** Farbe in Blickrichtung (ohne Sterne und Sonne). */
    public int color(float x, float y, float z) {
        float up = Math.max(0, y);
        int c = up < 0.35f ? blend(horizon, middle, up / 0.35f) : blend(middle, zenith, (up - 0.35f) / 0.65f);
        if (nebula != 0) {
            float n = clouds(x * 2.2f + 9, y * 2.2f, z * 2.2f);
            c = blend(c, nebula, (n - 0.45f) * 2.6f);
        }
        if (aurora != 0 && y > 0.05f) {
            double az = Math.atan2(x, z);
            for (int band = 0; band < 2; band++) {
                float base = 0.28f + band * 0.2f + (float) Math.sin(az * (3 + band) + band * 2) * 0.09f;
                float d = y - base;
                if (d > 0 && d < 0.26f) {
                    float streak = 0.55f + 0.45f * noise((float) az * 14, band * 7, 0);
                    c = blend(c, band == 0 ? aurora : 0x8A6CFF, (1 - d / 0.26f) * streak);
                }
            }
        }
        if (cloud != 0) {
            float n = clouds(x * 3f, y * 7f, z * 3f);
            c = blend(c, cloud, (n - (1 - cloudCover)) * 2.8f);
        }
        if (rainbow != 0) {
            double d = Math.acos(Math.max(-1, Math.min(1, x * 0.0 - y * 0.25 + z * 0.968)));
            int[] bow = {0xFF3030, 0xFF9020, 0xFFE030, 0x40D050, 0x3090FF, 0x8040E0};
            int i = (int) Math.floor((0.84 - d) / 0.022);
            if (i >= 0 && i < bow.length && y > 0) c = blend(c, bow[i], 0.6f);
        }
        if (mountain != 0) {
            double az = Math.atan2(x, z);
            float ax = (float) Math.sin(az) * 4, azz = (float) Math.cos(az) * 4;
            float ridge = 0.04f + noise(ax + 3, 1, azz) * 0.17f + noise(ax * 3, 5, azz * 3) * 0.05f;
            if (y < ridge) c = blend(mountain, horizon, 0.15f * (1 - y / ridge));
        }
        return c;
    }

    /** {x, y, z, Größe in Grad, Farbe} für Sterne (bzw. Schneeflocken) und Sonne/Mond. */
    public List<float[]> dots() {
        List<float[]> out = new ArrayList<>();
        Random r = new Random(id.hashCode());
        while (out.size() < stars) {
            float x = r.nextFloat() * 2 - 1, y = r.nextFloat(), z = r.nextFloat() * 2 - 1;
            float len = (float) Math.sqrt(x * x + y * y + z * z);
            if (len > 1 || len < 0.2f || y / len < 0.08f) continue;
            float size = 0.12f + r.nextFloat() * r.nextFloat() * 0.35f;
            out.add(new float[]{x / len, y / len, z / len, size, Float.intBitsToFloat(0xFFFFFF)});
        }
        return out;
    }

    public boolean hasDisc() { return disc != 0; }
    public int discColor() { return disc; }
    public float discSize() { return discSize; }
    public float[] discDirection() { return new float[]{discX, discY, discZ}; }
    public boolean discStriped() { return stripes; }
}
