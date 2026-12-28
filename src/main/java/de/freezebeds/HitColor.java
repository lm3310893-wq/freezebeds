package de.freezebeds;

import de.freezebeds.mixin.OverlayTextureAccessor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;

/** Färbt das Aufleuchten getroffener Figuren um (normalerweise rot). */
public final class HitColor {
    private static final int VANILLA = 0xB2FF0000;
    /** Deckkraft im Overlay: je kleiner, desto kräftiger die Farbe. */
    private static final int[] ALPHA = {0xB2, 0x80, 0x45};
    private static int applied = VANILLA;

    public static int wanted() {
        Config c = FreezeBeds.config;
        if (!c.hitColorEnabled) return VANILLA;
        return (ALPHA[Math.max(0, Math.min(2, c.hitStrength))] << 24) | (c.hitColor & 0xFFFFFF);
    }

    public static void tick(MinecraftClient mc) {
        int color = wanted();
        if (color == applied || mc.gameRenderer == null) return;
        NativeImageBackedTexture texture =
                ((OverlayTextureAccessor) mc.gameRenderer.getOverlayTexture()).freezebeds$getTexture();
        NativeImage image = texture.getImage();
        if (image == null) return;
        // Die oberen 8 Zeilen sind die Trefferfarbe
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 16; x++) image.setColorArgb(x, y, color);
        }
        texture.upload();
        applied = color;
    }
}
