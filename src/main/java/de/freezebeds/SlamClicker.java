package de.freezebeds;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;

import java.util.Locale;

/**
 * Ein Linksklick schlägt zweimal. Läuft nur in der Einzelspielerwelt und auf Servern,
 * die man selbst erlaubt hat, weil so etwas auf vielen Servern zum Bann führt.
 */
public final class SlamClicker {
    private static Entity target;
    private static int wait;
    /** Damit der zweite Schlag nicht selbst wieder einen Schlag auslöst. */
    private static boolean hitting;

    /** Adresse des aktuellen Servers, ohne den Standard-Port. Leer in der Einzelspielerwelt. */
    public static String server() {
        ServerInfo info = MinecraftClient.getInstance().getCurrentServerEntry();
        if (info == null) return "";
        String address = info.address.trim().toLowerCase(Locale.ROOT);
        return address.endsWith(":25565") ? address.substring(0, address.length() - 6) : address;
    }

    public static boolean allowedHere() {
        if (MinecraftClient.getInstance().isInSingleplayer()) return true;
        return FreezeBeds.config.slamServers.contains(server());
    }

    public static void onAttack(Entity entity) {
        if (hitting || !FreezeBeds.config.slamClicker || !(entity instanceof LivingEntity) || !allowedHere()) return;
        target = entity;
        wait = Math.max(0, Math.min(6, FreezeBeds.config.slamDelay));
    }

    public static void tick(MinecraftClient client) {
        if (target == null) return;
        if (client.player == null || client.interactionManager == null || client.currentScreen != null) {
            target = null;
            return;
        }
        if (wait > 0) {
            wait--;
            return;
        }
        // Nur wenn das Ziel noch im Fadenkreuz ist, also in normaler Reichweite
        if (client.crosshairTarget instanceof EntityHitResult hit && hit.getEntity() == target && target.isAlive()
                && !client.player.isSpectator() && !client.player.isUsingItem()) {
            hitting = true;
            client.interactionManager.attackEntity(client.player, target);
            client.player.swingHand(Hand.MAIN_HAND);
            hitting = false;
        }
        target = null;
    }
}
