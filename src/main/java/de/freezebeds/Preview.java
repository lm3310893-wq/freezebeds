package de.freezebeds;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Deine Figur mit Cosmetics. In der Welt die echte, im Hauptmenü eine nachgebaute. */
public final class Preview {
    public static void draw(DrawContext ctx, int x1, int y1, int x2, int y2, float spin) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) {
            Mannequin.draw(ctx, x1, y1, x2, y2, spin);
            return;
        }
        EntityRenderState state = client.getEntityRenderDispatcher().getRenderer(client.player)
                .getAndUpdateRenderState(client.player, 1f);
        state.light = 15728880; // volle Helligkeit
        state.shadowPieces.clear();
        state.outlineColor = 0;
        if (state instanceof LivingEntityRenderState living) {
            living.bodyYaw = 180 + spin;
            living.relativeHeadYaw = 0;
            living.pitch = 0;
            living.width /= living.baseScale;
            living.height /= living.baseScale;
            living.baseScale = 1;
        }
        float size = Math.min((y2 - y1) / 2.9f, (x2 - x1) / 2.4f);
        Quaternionf flip = new Quaternionf().rotateZ((float) Math.PI);
        Quaternionf tilt = new Quaternionf().rotateX(0.12f);
        flip.mul(tilt);
        ctx.addEntity(state, size, new Vector3f(0, state.height / 2f + 0.1f, 0), flip, tilt, x1, y1, x2, y2);
    }
}
