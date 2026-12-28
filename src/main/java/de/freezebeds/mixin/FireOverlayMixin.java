package de.freezebeds.mixin;

import de.freezebeds.FreezeBeds;
import net.minecraft.client.gui.hud.InGameOverlayRenderer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Niedriges Feuer: die Flammen vor den Augen nach unten schieben. */
@Mixin(InGameOverlayRenderer.class)
public class FireOverlayMixin {
    @Inject(method = "renderFireOverlay", at = @At("HEAD"))
    private static void freezebeds$lower(MatrixStack matrices, VertexConsumerProvider vertices, Sprite sprite,
                                         CallbackInfo ci) {
        matrices.push();
        if (FreezeBeds.config.lowFire) matrices.translate(0, -0.3f, 0);
    }

    @Inject(method = "renderFireOverlay", at = @At("RETURN"))
    private static void freezebeds$restore(MatrixStack matrices, VertexConsumerProvider vertices, Sprite sprite,
                                           CallbackInfo ci) {
        matrices.pop();
    }
}
