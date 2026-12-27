package de.freezebeds.mixin;

import de.freezebeds.PvpOptimizer;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientPlayerInteractionManager.class)
public class InteractionManagerMixin {
    @Unique
    private BlockPos freezebeds$explodingAnchor;

    // TAIL: erst nachdem das Angriffspaket an den Server geschickt wurde
    @Inject(method = "attackEntity", at = @At("TAIL"))
    private void freezebeds$crystal(PlayerEntity player, Entity target, CallbackInfo ci) {
        PvpOptimizer.onAttack(player, target);
    }

    // Vorher merken, ob dieser Klick den Anker sprengt
    @Inject(method = "interactBlock", at = @At("HEAD"))
    private void freezebeds$before(ClientPlayerEntity player, Hand hand, BlockHitResult hit,
                                   CallbackInfoReturnable<ActionResult> cir) {
        freezebeds$explodingAnchor = PvpOptimizer.willExplode(player, hand, hit) ? hit.getBlockPos() : null;
    }

    @Inject(method = "interactBlock", at = @At("RETURN"))
    private void freezebeds$after(ClientPlayerEntity player, Hand hand, BlockHitResult hit,
                                  CallbackInfoReturnable<ActionResult> cir) {
        if (freezebeds$explodingAnchor != null && cir.getReturnValue().isAccepted()) {
            PvpOptimizer.removeAnchor(freezebeds$explodingAnchor);
        }
        freezebeds$explodingAnchor = null;
    }
}
