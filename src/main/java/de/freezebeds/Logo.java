package de.freezebeds;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

/** Großer Schriftzug "FREEZE TWEAKS" mit 3D-Tiefe und Eiszapfen. */
public final class Logo {
    public static void draw(DrawContext ctx, int centerX, int y, float scale, float alpha) {
        int a = (int) (alpha * 255);
        if (a < 8) return;
        TextRenderer font = MinecraftClient.getInstance().textRenderer;
        String text = "FREEZE TWEAKS";
        int w = font.getWidth(text);

        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(centerX - w * scale / 2f, y);
        ctx.getMatrices().scale(scale, scale);
        // Tiefe: mehrere versetzte Ebenen von dunkel nach hell
        int[] depth = {0x06203F, 0x0C3563, 0x17558F, 0x2E86C1};
        for (int i = 0; i < depth.length; i++) {
            ctx.getMatrices().pushMatrix();
            ctx.getMatrices().translate(0, (depth.length - i) * 0.5f);
            ctx.drawText(font, text, 0, 0, (a << 24) | depth[i], false);
            ctx.getMatrices().popMatrix();
        }
        ctx.drawText(font, text, 0, 0, (a << 24) | 0xF2FBFF, false);
        ctx.getMatrices().popMatrix();

        if (a > 200) {
            Ice.icicles(ctx, centerX - (int) (w * scale / 2), centerX + (int) (w * scale / 2),
                    y + (int) (9.5f * scale), (int) (scale * 2.5f), 5);
        }
    }
}
