package de.freezebeds;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;

/**
 * Wechselt nach einem Treffer mit Schwert oder Axt in der Hotbar zur Mace.
 * Gilt wie der Slam-Clicker nur in der Einzelspielerwelt und auf erlaubten Servern.
 */
public final class MaceSwitch {
    private static boolean pending;
    private static int wait;

    private static boolean weapon(ItemStack stack) {
        Config c = FreezeBeds.config;
        return c.maceFromSword && stack.isIn(ItemTags.SWORDS) || c.maceFromAxe && stack.isIn(ItemTags.AXES);
    }

    public static void onAttack(PlayerEntity player, Entity target) {
        if (!FreezeBeds.config.maceSwitch || !(target instanceof LivingEntity) || !SlamClicker.allowedHere()) return;
        if (!weapon(player.getMainHandStack())) return;
        pending = true;
        wait = Math.max(0, Math.min(6, FreezeBeds.config.maceDelay));
    }

    public static void tick(MinecraftClient client) {
        if (!pending) return;
        if (client.player == null || client.currentScreen != null) {
            pending = false;
            return;
        }
        if (wait > 0) {
            wait--;
            return;
        }
        pending = false;
        // Wer inzwischen selbst gewechselt hat, behält seine Wahl
        if (!weapon(client.player.getMainHandStack())) return;
        var inventory = client.player.getInventory();
        for (int slot = 0; slot < 9; slot++) {
            if (inventory.getStack(slot).isOf(Items.MACE)) {
                inventory.setSelectedSlot(slot);
                return;
            }
        }
    }
}
