package de.freezebeds;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.render.RenderTickCounter;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class Hud {
    public static void render(DrawContext ctx, RenderTickCounter counter) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden || mc.getDebugHud().shouldShowDebugHud()) return;
        Config c = FreezeBeds.config;
        List<String> lines = new ArrayList<>();

        if (c.showFps) lines.add("FPS: " + mc.getCurrentFps());
        if (c.showCoords) lines.add(String.format(Locale.ROOT, "XYZ: %d / %d / %d",
                mc.player.getBlockX(), mc.player.getBlockY(), mc.player.getBlockZ()));
        if (c.showPing && mc.getNetworkHandler() != null) {
            PlayerListEntry entry = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
            lines.add("Ping: " + (entry == null ? "?" : entry.getLatency() + " ms"));
        }
        if (c.showTps) {
            double tps = Tps.get();
            lines.add("TPS: " + (tps < 0 ? "..." : String.format(Locale.ROOT, "%.1f", tps)));
        }

        if (c.showSpotify) Spotify.render(ctx, mc);
        PvpHud.render(ctx, mc);

        int y = 4;
        for (String line : lines) {
            int width = mc.textRenderer.getWidth(line);
            ctx.fill(2, y - 2, 8 + width, y + 10, 0x90081830);
            ctx.fill(2, y - 2, 3, y + 10, 0xFF8FD8FF);
            ctx.drawTextWithShadow(mc.textRenderer, line, 6, y, 0xFFE8F6FF);
            y += 13;
        }
    }
}
