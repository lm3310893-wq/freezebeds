package de.freezebeds;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** ESC-Menü und Hauptmenü: rechts deine Figur mit Cosmetics-Knopf. */
public final class PauseExtras {
    public static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof GameMenuScreen) && !(screen instanceof TitleScreen)) return;
            int left = width / 2 + 108;
            int w = Math.min(130, width - left - 4);
            if (w < 60) return;
            int top = Math.max(20, height / 2 - 100);
            int bottom = Math.min(height - 30, top + 180);

            Screens.getButtons(screen).add(ButtonWidget.builder(Text.literal("❄ Cosmetics"),
                            b -> client.setScreen(new FreezeMenuScreen(screen, true)))
                    .dimensions(left, bottom + 4, w, 20).build());

            ScreenEvents.afterRender(screen).register((s, ctx, mouseX, mouseY, delta) -> {
                Ice.slab(ctx, left, top, w, bottom - top, 0x90245A88, 0x90081628, 0xFF9FDCFF);
                // dreht sich langsam hin und her
                float spin = (float) Math.sin(System.currentTimeMillis() % 3_600_000L / 1400.0) * 60;
                Preview.draw(ctx, left + 2, top + 2, left + w - 2, bottom - 2, spin);
            });
        });
    }
}
