package de.freezebeds.mixin;

import de.freezebeds.Presence;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Schneeflocke am Namensschild von Freeze-Beds-Nutzern. */
@Mixin(EntityRenderer.class)
public class EntityRendererMixin {
    @Inject(method = "updateRenderState", at = @At("TAIL"))
    private void freezebeds$snowflake(Entity entity, EntityRenderState state, float tickDelta, CallbackInfo ci) {
        if (state.displayName != null && entity instanceof PlayerEntity player && Presence.isUser(player.getUuid())) {
            state.displayName = Text.literal("§b❄ §r").append(state.displayName);
        }
    }
}
