package de.freezebeds.mixin;

import de.freezebeds.CrystalStyle;
import de.freezebeds.FreezeBeds;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.EndCrystalEntityRenderer;
import net.minecraft.client.render.entity.state.EndCrystalEntityRenderState;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Ersetzt das Aussehen der End-Kristalle durch das gewählte Design. */
@Mixin(EndCrystalEntityRenderer.class)
public class EndCrystalRendererMixin {
    @Inject(method = "render(Lnet/minecraft/client/render/entity/state/EndCrystalEntityRenderState;"
            + "Lnet/minecraft/client/util/math/MatrixStack;"
            + "Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;"
            + "Lnet/minecraft/client/render/state/CameraRenderState;)V", at = @At("HEAD"), cancellable = true)
    private void freezebeds$style(EndCrystalEntityRenderState state, MatrixStack matrices,
                                  OrderedRenderCommandQueue queue, CameraRenderState camera, CallbackInfo ci) {
        CrystalStyle style = CrystalStyle.byId(FreezeBeds.config.crystalStyle);
        // Kristalle mit Heilstrahl (Drachenkampf) bleiben normal, damit der Strahl sichtbar ist
        if (style == null || state.beamOffset != null) return;
        float age = state.age;
        float height = 1.2f + (EndCrystalEntityRenderer.getYOffset(age) + 1.0f);
        matrices.push();
        matrices.translate(0, height, 0);
        queue.submitCustom(matrices, RenderLayers.debugQuads(), (entry, out) ->
                style.emit(entry.getPositionMatrix(), age, (x, y, z, color) -> out.vertex(x, y, z).color(color)));
        matrices.pop();
        ci.cancel();
    }
}
