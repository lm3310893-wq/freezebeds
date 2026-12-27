package de.freezebeds.mixin;

import de.freezebeds.Presence;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Schneeflocke am Namensschild von Freeze-Beds-Nutzern. */
@Mixin(EntityRenderer.class)
public class EntityRendererMixin {
    @ModifyVariable(method = "renderLabelIfPresent", at = @At("HEAD"), argsOnly = true)
    private Text freezebeds$snowflake(Text text, Entity entity) {
        if (entity instanceof PlayerEntity player && Presence.isUser(player.getUuid())
                && text.getString().contains(player.getName().getString())) {
            return Text.literal("§b❄ §r").append(text);
        }
        return text;
    }
}
