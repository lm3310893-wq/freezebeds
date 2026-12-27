package de.freezebeds;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;

import java.util.Collection;

public class CosmeticsFeature
        extends FeatureRenderer<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> {

    public CosmeticsFeature(
            FeatureRendererContext<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> context) {
        super(context);
    }

    @Override
    public void render(MatrixStack matrices, VertexConsumerProvider vertices, int light,
                       AbstractClientPlayerEntity player, float limbAngle, float limbDistance, float tickDelta,
                       float animationProgress, float headYaw, float headPitch) {
        if (player.isInvisible()) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        Collection<String> ids = mc.player != null && player.getUuid().equals(mc.player.getUuid())
                ? FreezeBeds.config.cosmetics.values()
                : Presence.cosmeticsOf(player.getUuid());
        if (ids.isEmpty()) return;

        VertexConsumer out = vertices.getBuffer(RenderLayer.getDebugQuads());
        for (String id : ids) {
            Cosmetic c = Cosmetic.byId(id);
            if (c == null) continue;
            matrices.push();
            boolean onHead = c.slot() == Cosmetic.Slot.HAT || c.slot() == Cosmetic.Slot.FACE;
            if (onHead) getContextModel().head.rotate(matrices);
            else getContextModel().body.rotate(matrices);

            if (c.slot() == Cosmetic.Slot.WINGS) {
                float flap = 25 + (float) Math.sin(animationProgress * 0.15f) * 18;
                for (int side : new int[]{1, -1}) {
                    matrices.push();
                    matrices.translate(0, 1 / 16f, 2.5f / 16f);
                    matrices.scale(side, 1, 1);
                    matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-flap));
                    boxes(matrices, out, c);
                    matrices.pop();
                }
            } else {
                if (c.slot() == Cosmetic.Slot.CAPE) {
                    // Umhang weht beim Laufen
                    float swing = 4 + Math.min(limbDistance, 1) * 45;
                    matrices.translate(0, 0, 2.3f / 16f);
                    matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(swing));
                    matrices.translate(0, 0, -2.3f / 16f);
                }
                boxes(matrices, out, c);
            }
            matrices.pop();
        }
    }

    private static void boxes(MatrixStack matrices, VertexConsumer out, Cosmetic c) {
        Matrix4f m = matrices.peek().getPositionMatrix();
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
