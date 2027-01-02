package de.freezebeds;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.RespawnAnchorBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Zeigt das Ergebnis eines eigenen Klicks sofort an, statt auf den Server zu warten.
 * Die Optimizer klicken nichts automatisch (der Slam-Clicker ist getrennt davon).
 */
public final class PvpOptimizer {
    public static void onAttack(PlayerEntity player, Entity target) {
        MaceSwitch.onAttack(player, target);
        SlamClicker.onAttack(target);
        if (!FreezeBeds.config.crystalOptimizer || !(target instanceof EndCrystalEntity)) return;
        // Mit Schwäche zählt der Schlag vielleicht nicht, dann lieber auf den Server warten
        if (player.isSpectator() || player.hasStatusEffect(StatusEffects.WEAKNESS)) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world != null) mc.world.removeEntity(target.getId(), Entity.RemovalReason.KILLED);
    }

    public static boolean willExplode(ClientPlayerEntity player, Hand hand, BlockHitResult hit) {
        if (!FreezeBeds.config.anchorOptimizer || player.isSpectator()) return false;
        MinecraftClient mc = MinecraftClient.getInstance();
        // Im Nether explodiert ein Anker nicht
        if (mc.world == null || mc.world.getRegistryKey() == World.NETHER) return false;
        BlockState state = mc.world.getBlockState(hit.getBlockPos());
        if (!state.isOf(Blocks.RESPAWN_ANCHOR)) return false;
        int charges = state.get(RespawnAnchorBlock.CHARGES);
        if (charges == 0) return false;
        // Glowstone lädt den Anker auf, statt ihn zu sprengen
        if (charges < 4 && (player.getStackInHand(hand).isOf(Items.GLOWSTONE)
                || (hand == Hand.MAIN_HAND && player.getOffHandStack().isOf(Items.GLOWSTONE)))) return false;
        // Beim Schleichen mit Item wird der Block nicht benutzt
        return !(player.shouldCancelInteraction()
                && !(player.getMainHandStack().isEmpty() && player.getOffHandStack().isEmpty()));
    }

    public static void removeAnchor(BlockPos pos) {
        MinecraftClient mc = MinecraftClient.getInstance();
        // Lehnt der Server ab, schickt er den Block wieder zurück
        if (mc.world != null) mc.world.setBlockState(pos, Blocks.AIR.getDefaultState(), 11);
    }
}
