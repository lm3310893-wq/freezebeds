package de.freezebeds;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;

import java.util.Collection;

public class CosmeticsFeature extends FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel> {

    public CosmeticsFeature(FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel> context) {
        super(context);
    }

    @Override
    public void render(MatrixStack matrices, OrderedRenderCommandQueue queue, int light,
                       PlayerEntityRenderState state, float headYaw, float headPitch) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (state.invisible || mc.world == null || mc.player == null) return;
        Entity player = mc.world.getEntityById(state.id);
        if (player == null) return;
        Collection<String> ids = player == mc.player
                ? FreezeBeds.config.cosmetics.values()
                : Presence.cosmeticsOf(player.getUuid());
        if (ids.isEmpty()) return;

        getContextModel().setAngles(state);
        for (String id : ids) {
            Cosmetic c = Cosmetic.byId(id);
            if (c == null) continue;
            matrices.push();
            boolean onHead = c.slot() == Cosmetic.Slot.HAT || c.slot() == Cosmetic.Slot.FACE;
            if (onHead) getContextModel().head.applyTransform(matrices);
            else getContextModel().body.applyTransform(matrices);

            if (c.slot() == Cosmetic.Slot.WINGS) {
                float flap = 25 + (float) Math.sin(state.age * 0.15f) * 18;
                for (int side : new int[]{1, -1}) {
                    matrices.push();
                    matrices.translate(0, 1 / 16f, 2.5f / 16f);
                    matrices.scale(side, 1, 1);
                    matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-flap));
                    submit(matrices, queue, c);
                    matrices.pop();
                }
            } else {
                if (c.slot() == Cosmetic.Slot.CAPE) {
                    // Umhang weht beim Laufen
                    float swing = 4 + Math.min(state.limbSwingAmplitude, 1) * 45;
                    matrices.translate(0, 0, 2.3f / 16f);
                    matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(swing));
                    matrices.translate(0, 0, -2.3f / 16f);
                }
                submit(matrices, queue, c);
            }
            matrices.pop();
        }
    }

    private static void submit(MatrixStack matrices, OrderedRenderCommandQueue queue, Cosmetic c) {
        queue.submitCustom(matrices, RenderLayers.debugQuads(),
                (entry, out) -> boxes(entry.getPositionMatrix(), out, c));
    }

    private static void boxes(Matrix4f m, VertexConsumer out, Cosmetic c) {
        for (Cosmetic.Box b : c.boxes()) {
            float x1 = b.x1() / 16f, y1 = b.y1() / 16f, z1 = b.z1() / 16f;
            float x2 = b.x2() / 16f, y2 = b.y2() / 16f, z2 = b.z2() / 16f;
            int top = b.color();
            int side = shade(top, 0.8f);
            int front = shade(top, 0.9f);
            int bottom = shade(top, 0.6f);
            quad(out, m, top, x1, y1, z1, x2, y1, z1, x2, y1, z2, x1, y1, z2);
            quad(out, m, bottom, x1, y2, z2, x2, y2, z2, x2, y2, z1, x1, y2, z1);
            quad(out, m, front, x1, y1, z1, x1, y2, z1, x2, y2, z1, x2, y1, z1);
            quad(out, m, front, x2, y1, z2, x2, y2, z2, x1, y2, z2, x1, y1, z2);
            quad(out, m, side, x1, y1, z2, x1, y2, z2, x1, y2, z1, x1, y1, z1);
            quad(out, m, side, x2, y1, z1, x2, y2, z1, x2, y2, z2, x2, y1, z2);
        }
    }

    private static int shade(int argb, float f) {
        int r = (int) (((argb >> 16) & 255) * f);
        int g = (int) (((argb >> 8) & 255) * f);
        int b = (int) ((argb & 255) * f);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    private static void quad(VertexConsumer out, Matrix4f m, int color, float... p) {
        for (int i = 0; i < 12; i += 3) {
            out.vertex(m, p[i], p[i + 1], p[i + 2]).color(color);
        }
    }
}
