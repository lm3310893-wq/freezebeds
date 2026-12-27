package de.freezebeds;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** Das Menü mit den Reitern Module, PvP, Cosmetics und Einstellungen. */
public class FreezeMenuScreen extends Screen {
    private static final int ICE = 0xFF8FD8FF;
    private static final int WHITE = 0xFFEAF7FF;
    private static final int GREY = 0xFF8CA3BD;

    private enum Tab {
        MODULES("Module"), PVP("PvP"), COSMETICS("Cosmetics"), SETTINGS("Einstellungen");

        final String label;

        Tab(String label) {
            this.label = label;
        }
    }

    private record Area(int x, int y, int w, int h, Runnable action) {
        boolean contains(double px, double py) {
            return px >= x && px < x + w && py >= y && py < y + h;
        }
    }

    private static Tab tab = Tab.MODULES;
    private static Cosmetic.Slot slot = Cosmetic.Slot.HAT;
    private final List<Area> areas = new ArrayList<>();
    private boolean waitingForKey;
    private int px, py, pw, ph;

    public FreezeMenuScreen() {
        super(Text.literal("Freeze Beds"));
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fillGradient(0, 0, width, height, 0x99040A18, 0xCC0E2C4C);
        Snow.flakes(ctx, 0, 0, width, height, 70, 130);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        areas.clear();
        pw = Math.min(400, width - 16);
        ph = Math.min(220, height - 16);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        Config c = FreezeBeds.config;

        // Fenster mit Seitenleiste
        ctx.fill(px - 1, py - 1, px + pw + 1, py + ph + 1, 0xFF3E7CA8);
        ctx.fill(px, py, px + pw, py + ph, 0xF20A1628);
        ctx.fill(px, py, px + 96, py + ph, 0xFF0D2038);
        ctx.fill(px, py, px + pw, py + 2, ICE);
        ctx.drawTextWithShadow(textRenderer, "❄ Freeze Beds", px + 10, py + 11, ICE);

        int y = py + 34;
        for (Tab t : Tab.values()) {
            boolean active = t == tab;
            boolean hover = over(mouseX, mouseY, px + 4, y, 88, 20);
            if (active || hover) ctx.fill(px + 4, y, px + 92, y + 20, active ? 0xFF1C466C : 0xFF142E4C);
            if (active) ctx.fill(px + 4, y, px + 6, y + 20, ICE);
            ctx.drawTextWithShadow(textRenderer, t.label, px + 12, y + 6, active ? WHITE : GREY);
            areas.add(new Area(px + 4, y, 88, 20, () -> {
                tab = t;
                waitingForKey = false;
            }));
            y += 23;
        }

        int x = px + 104;
        int w = pw - 112;
        ctx.drawTextWithShadow(textRenderer, tab.label, x, py + 11, WHITE);
        ctx.fill(x, py + 24, x + w, py + 25, 0xFF23486E);

        switch (tab) {
            case MODULES -> {
                card(ctx, mouseX, mouseY, x, py + 32, w, "FPS-Optimizer", "Senkt Grafikoptionen",
                        () -> c.fpsOptimizer, FpsOptimizer::set);
                card(ctx, mouseX, mouseY, x, py + 62, w, "FPS-Anzeige", "Bilder pro Sekunde",
                        () -> c.showFps, v -> c.showFps = v);
                card(ctx, mouseX, mouseY, x, py + 92, w, "Koordinaten", "Deine Position",
                        () -> c.showCoords, v -> c.showCoords = v);
                card(ctx, mouseX, mouseY, x, py + 122, w, "Ping", "Verbindung zum Server",
                        () -> c.showPing, v -> c.showPing = v);
                card(ctx, mouseX, mouseY, x, py + 152, w, "Server-TPS", "Geschätzt",
                        () -> c.showTps, v -> c.showTps = v);
                card(ctx, mouseX, mouseY, x, py + 182, w, "Schnee-Design", "Menüs im Winterlook",
                        () -> c.snowDesign, v -> c.snowDesign = v);
            }
            case PVP -> {
                card(ctx, mouseX, mouseY, x, py + 32, w, "Anchor-Optimizer", "Anker sofort weg",
                        () -> c.anchorOptimizer, v -> c.anchorOptimizer = v);
                card(ctx, mouseX, mouseY, x, py + 62, w, "Crystal-Optimizer", "Kristall sofort weg",
                        () -> c.crystalOptimizer, v -> c.crystalOptimizer = v);
                ctx.drawTextWithShadow(textRenderer, "Achtung: Viele Server verbieten das.", x, py + 100, 0xFFFFC266);
                ctx.drawTextWithShadow(textRenderer, "Lies vorher die Regeln.", x, py + 112, 0xFFFFC266);
            }
            case COSMETICS -> cosmetics(ctx, mouseX, mouseY, x, w);
            case SETTINGS -> {
                ctx.drawTextWithShadow(textRenderer, "Taste für das Menü", x, py + 36, WHITE);
                String key = waitingForKey ? "> Taste drücken <"
                        : FreezeBeds.menuKey.getBoundKeyLocalizedText().getString();
                pill(ctx, mouseX, mouseY, x, py + 50, w, key, waitingForKey, () -> waitingForKey = true);
                ctx.drawTextWithShadow(textRenderer, "ESC bricht ab.", x, py + 76, GREY);
                pill(ctx, mouseX, mouseY, x, py + 94, w, "Auf rechte Umschalttaste zurücksetzen", false,
                        () -> bind(FreezeBeds.menuKey.getDefaultKey()));
            }
        }
    }

    private void cosmetics(DrawContext ctx, int mouseX, int mouseY, int x, int w) {
        int sw = w / Cosmetic.Slot.values().length;
        int i = 0;
        for (Cosmetic.Slot s : Cosmetic.Slot.values()) {
            pill(ctx, mouseX, mouseY, x + i++ * sw, py + 30, sw - 2, s.label, s == slot, () -> slot = s);
        }

        int listWidth = w - 90;
        String selected = FreezeBeds.config.cosmetics.get(slot.name());
        int y = py + 54;
        pill(ctx, mouseX, mouseY, x, y, listWidth, "Keins", selected == null, () -> wear(null));
        for (Cosmetic item : Cosmetic.ALL) {
            if (item.slot() != slot) continue;
            y += 21;
            pill(ctx, mouseX, mouseY, x, y, listWidth, item.name(), item.id().equals(selected), () -> wear(item));
        }

        // Vorschau mit deinem Spieler
        int left = x + listWidth + 6;
        ctx.fill(left, py + 54, x + w, py + ph - 8, 0xFF10243E);
        if (client != null && client.player != null) {
            InventoryScreen.drawEntity(ctx, left, py + 54, x + w, py + ph - 8, 45, 0.0625f,
                    mouseX, mouseY, client.player);
        }
    }

    private void card(DrawContext ctx, int mouseX, int mouseY, int x, int y, int w, String name, String info,
                      BooleanSupplier get, Consumer<Boolean> set) {
        boolean on = get.getAsBoolean();
        ctx.fill(x, y, x + w, y + 26, over(mouseX, mouseY, x, y, w, 26) ? 0xFF1A3A5C : 0xFF122A46);
        ctx.drawTextWithShadow(textRenderer, name, x + 8, y + 4, WHITE);
        ctx.drawTextWithShadow(textRenderer, info, x + 8, y + 15, GREY);
        // Schiebeschalter
        int sx = x + w - 34;
        ctx.fill(sx, y + 7, sx + 26, y + 19, on ? 0xFF2E9BE0 : 0xFF3A4658);
        int knob = on ? sx + 15 : sx + 1;
        ctx.fill(knob, y + 8, knob + 10, y + 18, WHITE);
        areas.add(new Area(x, y, w, 26, () -> {
            set.accept(!on);
            FreezeBeds.config.save();
        }));
    }

    private void pill(DrawContext ctx, int mouseX, int mouseY, int x, int y, int w, String text, boolean active,
                      Runnable action) {
        boolean hover = over(mouseX, mouseY, x, y, w, 19);
        ctx.fill(x, y, x + w, y + 19, active ? 0xFF2E7FB8 : hover ? 0xFF1A3A5C : 0xFF122A46);
        ctx.drawCenteredTextWithShadow(textRenderer, text, x + w / 2, y + 6, WHITE);
        areas.add(new Area(x, y, w, 19, action));
    }

    private static boolean over(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private static void wear(Cosmetic item) {
        if (item == null) FreezeBeds.config.cosmetics.remove(slot.name());
        else FreezeBeds.config.cosmetics.put(slot.name(), item.id());
        FreezeBeds.config.save();
    }

    private void bind(InputUtil.Key key) {
        FreezeBeds.menuKey.setBoundKey(key);
        KeyBinding.updateKeysByCode();
        if (client != null) client.options.write();
        waitingForKey = false;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() == 0) {
            for (Area area : areas) {
                if (area.contains(click.x(), click.y())) {
                    area.action().run();
                    return true;
                }
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (waitingForKey) {
            if (input.isEscape()) waitingForKey = false;
            else bind(InputUtil.fromKeyCode(input));
            return true;
        }
        if (FreezeBeds.menuKey.matchesKey(input)) {
            close();
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
