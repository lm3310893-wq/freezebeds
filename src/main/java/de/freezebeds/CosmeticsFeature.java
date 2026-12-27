package de.freezebeds;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;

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
        float age = state.age;
        float speed = state.limbSwingAmplitude;
        for (String id : ids) {
            Cosmetic c = Cosmetic.byId(id);
            if (c == null) continue;
            matrices.push();
            boolean onHead = c.slot() == Cosmetic.Slot.HAT || c.slot() == Cosmetic.Slot.FACE;
            if (onHead) getContextModel().head.applyTransform(matrices);
            else getContextModel().body.applyTransform(matrices);
            queue.submitCustom(matrices, RenderLayers.debugQuads(), (entry, out) ->
                    CosmeticMath.emit(c, entry.getPositionMatrix(), age, speed,
                            (x, y, z, color) -> out.vertex(x, y, z).color(color)));
            matrices.pop();
        }
    }
}
