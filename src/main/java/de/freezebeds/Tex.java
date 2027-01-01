package de.freezebeds;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Zwischenspeicher für fertig berechnete Bilder. Ein Bild = ein einziger Zeichenbefehl. */
public final class Tex {
    private static final int LIMIT = 500;

    private static final class Entry {
        Identifier id;
        NativeImageBackedTexture texture;
        int w, h;
        long used, version;
    }

    private static final Map<String, Entry> CACHE = new LinkedHashMap<>(64, 0.75f, true);
    private static int counter;

    public static boolean has(String key) {
        return CACHE.containsKey(key);
    }

    /** Zeichnet das Bild zum Schlüssel; neu berechnet wird nur, wenn sich version ändert. */
    public static void draw(DrawContext ctx, String key, long version, int x, int y, int width, int height,
                            int texW, int texH, Supplier<int[]> pixels) {
        if (width <= 0 || height <= 0 || texW <= 0 || texH <= 0) return;
        Entry e = CACHE.get(key);
        long now = System.currentTimeMillis();
        if (e == null || e.w != texW || e.h != texH) {
            if (e != null) MinecraftClient.getInstance().getTextureManager().destroyTexture(e.id);
            e = new Entry();
            e.w = texW;
            e.h = texH;
            e.version = version;
            e.id = Identifier.of("freezebeds", "gen/" + counter++);
            NativeImage image = new NativeImage(texW, texH, false);
            write(image, pixels.get(), texW, texH);
            String label = e.id.toString();
            e.texture = new NativeImageBackedTexture(() -> label, image);
            MinecraftClient.getInstance().getTextureManager().registerTexture(e.id, e.texture);
            CACHE.put(key, e);
            trim(now);
        } else if (e.version != version) {
            e.version = version;
            write(e.texture.getImage(), pixels.get(), texW, texH);
            e.texture.upload();
        }
        e.used = now;
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, e.id, x, y, 0, 0, width, height, texW, texH, texW, texH);
    }

    private static void write(NativeImage image, int[] pixels, int w, int h) {
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) image.setColorArgb(x, y, pixels[y * w + x]);
        }
    }

    /** Lange nicht benutzte Bilder wieder freigeben. */
    private static void trim(long now) {
        Iterator<Entry> it = CACHE.values().iterator();
        while (CACHE.size() > LIMIT && it.hasNext()) {
            Entry old = it.next();
            if (now - old.used < 2000) break;
            MinecraftClient.getInstance().getTextureManager().destroyTexture(old.id);
            it.remove();
        }
    }

    /** Zeichnet Rechtecke einmal in ein Bild der Größe w x h. */
    public static void painted(DrawContext ctx, String key, int x, int y, int w, int h, Consumer<Painter> art) {
        draw(ctx, key, 0, x, y, w, h, w, h, () -> {
            int[] px = new int[w * h];
            art.accept(new Painter() {
                public void fill(int x1, int y1, int x2, int y2, int color) {
                    for (int py = Math.max(0, y1); py < Math.min(h, y2); py++) {
                        for (int qx = Math.max(0, x1); qx < Math.min(w, x2); qx++) {
                            px[py * w + qx] = blend(color, px[py * w + qx]);
                        }
                    }
                }

                public void fillGradient(int x1, int y1, int x2, int y2, int top, int bottom) {
                    for (int py = y1; py < y2; py++) {
                        fill(x1, py, x2, py + 1, mix(top, bottom, (py - y1 + 0.5f) / (y2 - y1)));
                    }
                }
            });
            return px;
        });
    }

    static int mix(int a, int b, float t) {
        int c = 0;
        for (int shift = 0; shift < 32; shift += 8) {
            c |= (int) (((a >>> shift) & 255) * (1 - t) + ((b >>> shift) & 255) * t) << shift;
        }
        return c;
    }

    private static int blend(int top, int bottom) {
        int a = top >>> 24, ba = bottom >>> 24;
        if (a == 255 || ba == 0) return top;
        int out = a + ba * (255 - a) / 255;
        if (out == 0) return 0;
        int result = out << 24;
        for (int shift = 0; shift <= 16; shift += 8) {
            int c = (((top >> shift) & 255) * a + ((bottom >> shift) & 255) * ba * (255 - a) / 255) / out;
            result |= Math.min(255, c) << shift;
        }
        return result;
    }
}
