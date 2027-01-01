package de.freezebeds;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.AbstractTexture;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.entity.player.SkinTextures;
import net.minecraft.util.Identifier;

import java.io.InputStream;
import java.util.function.Supplier;

/** Holt die Bildpunkte des eigenen Skins (64 x 64). */
public final class SkinPixels {
    private static Supplier<SkinTextures> skin;
    private static Identifier loaded;
    private static int[] pixels;
    private static long retry;
    private static int version;

    /** Ändert sich, sobald ein anderer Skin geladen ist. */
    public static int version() {
        get();
        return version;
    }

    public static int[] get() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (skin == null) skin = mc.getSkinProvider().supplySkinTextures(mc.getGameProfile(), false);
        Identifier id = skin.get().body().texturePath();
        if (id.equals(loaded)) return pixels;
        if (pixels != null && System.currentTimeMillis() < retry) return pixels;
        int[] read = read(mc, id);
        if (read != null) {
            pixels = read;
            loaded = id;
            version++;
        } else {
            retry = System.currentTimeMillis() + 1000;
            if (pixels == null) pixels = fallback();
        }
        return pixels;
    }

    private static int[] read(MinecraftClient mc, Identifier id) {
        try {
            AbstractTexture texture = mc.getTextureManager().getTexture(id);
            if (texture instanceof NativeImageBackedTexture backed && backed.getImage() != null) {
                return copy(backed.getImage());
            }
            // Standard-Skins liegen als Datei in den Ressourcen
            try (InputStream in = mc.getResourceManager().getResourceOrThrow(id).getInputStream();
                 NativeImage image = NativeImage.read(in)) {
                return copy(image);
            }
        } catch (Exception e) {
            return null;
        }
    }

    private static int[] copy(NativeImage image) {
        if (image.getWidth() < 64 || image.getHeight() < 64) return null;
        int step = image.getWidth() / 64;
        int[] out = new int[64 * 64];
        for (int y = 0; y < 64; y++) {
            for (int x = 0; x < 64; x++) out[y * 64 + x] = image.getColorArgb(x * step, y * step);
        }
        return out;
    }

    /** Falls der Skin nicht lesbar ist: einfache Farben. */
    private static int[] fallback() {
        int[] out = new int[64 * 64];
        for (int y = 0; y < 64; y++) {
            for (int x = 0; x < 64; x++) {
                boolean head = y < 16 && x < 32, legs = y >= 16 && y < 32 && x < 16 || y >= 48 && x < 32;
                boolean overlay = x >= 32 && y < 16;
                out[y * 64 + x] = overlay ? 0 : head ? 0xFFC99A77 : legs ? 0xFF39456B : 0xFF4A8CA8;
            }
        }
        return out;
    }
}
