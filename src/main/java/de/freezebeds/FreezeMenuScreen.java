package de.freezebeds;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.joml.Quaternionf;
import org.joml.Vector3f;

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
    private int scroll, maxScroll;
    private int previewX1, previewX2, previewY1;
    private float spin = defaultSpin(slot);
    private boolean rotating;

    public FreezeMenuScreen() {
        super(Text.literal("Freeze Beds"));
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fillGradient(0, 0, width, height, 0xB0030A1A, 0xD0123A60);
        Snow.flakes(ctx, 0, 0, width, height, 180, 200);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        areas.clear();
        pw = Math.min(440, width - 8);
        ph = Math.min(250, height - 4);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        Config c = FreezeBeds.config;

        // Fenster aus Eis
        Ice.slab(ctx, px - 2, py - 2, pw + 4, ph + 4, 0xFF9FDCFF, 0xFF2E6F9E, 0xFFEAF7FF);
        ctx.fillGradient(px, py, px + pw, py + ph, 0xF5102C4C, 0xF5061020);
        ctx.fillGradient(px, py, px + pw, py + 38, 0xFF1F5C8C, 0xFF0E2A4A);
        Snow.flakes(ctx, px, py, pw, ph, 70, 110);
        Logo.draw(ctx, px + pw / 2, py + 8, 2.2f, 1f);
        Snow.star(ctx, px + 22, py + 18, 6, 0xFFBDE9FF);
        Snow.star(ctx, px + pw - 23, py + 18, 6, 0xFFBDE9FF);
        Ice.icicles(ctx, px - 2, px + pw + 2, py + 39, 7, 23);

        int y = py + 52;
        for (Tab t : Tab.values()) {
            boolean active = t == tab;
            pill(ctx, mouseX, mouseY, px + 6, y, 82, t.label, active, () -> {
                tab = t;
                scroll = 0;
                waitingForKey = false;
            });
            y += 24;
        }

        int x = px + 96;
        int w = pw - 102;
        int top = py + 50;
        switch (tab) {
            case MODULES -> {
                int cw = (w - 4) / 2;
                int right = x + cw + 4;
                card(ctx, mouseX, mouseY, x, top, cw, "FPS-Boost", "Grafik sparen", () -> c.fpsOptimizer, FpsOptimizer::set);
                card(ctx, mouseX, mouseY, right, top, cw, "FPS", "Anzeige", () -> c.showFps, v -> c.showFps = v);
                card(ctx, mouseX, mouseY, x, top + 40, cw, "Koordinaten", "Position", () -> c.showCoords, v -> c.showCoords = v);
                card(ctx, mouseX, mouseY, right, top + 40, cw, "Ping", "Verbindung", () -> c.showPing, v -> c.showPing = v);
                card(ctx, mouseX, mouseY, x, top + 80, cw, "Server-TPS", "Geschätzt", () -> c.showTps, v -> c.showTps = v);
                card(ctx, mouseX, mouseY, right, top + 80, cw, "Eis-Design", "Winterlook", () -> c.snowDesign, v -> c.snowDesign = v);
            }
            case PVP -> {
                card(ctx, mouseX, mouseY, x, top, w, "Anchor-Optimizer", "Anker sofort weg",
                        () -> c.anchorOptimizer, v -> c.anchorOptimizer = v);
                card(ctx, mouseX, mouseY, x, top + 40, w, "Crystal-Optimizer", "Kristall sofort weg",
                        () -> c.crystalOptimizer, v -> c.crystalOptimizer = v);
                ctx.drawTextWithShadow(textRenderer, "Achtung: Viele Server verbieten das.", x, top + 88, 0xFFFFC266);
                ctx.drawTextWithShadow(textRenderer, "Lies vorher die Regeln.", x, top + 100, 0xFFFFC266);
            }
            case COSMETICS -> cosmetics(ctx, mouseX, mouseY, x, top, w);
            case SETTINGS -> {
                ctx.drawTextWithShadow(textRenderer, "Taste für das Menü", x, top + 4, WHITE);
                String key = waitingForKey ? "> Taste drücken <"
                        : FreezeBeds.menuKey.getBoundKeyLocalizedText().getString();
                pill(ctx, mouseX, mouseY, x, top + 18, w, key, waitingForKey, () -> waitingForKey = true);
                ctx.drawTextWithShadow(textRenderer, "ESC bricht ab.", x, top + 44, GREY);
                pill(ctx, mouseX, mouseY, x, top + 62, w, "Standardtaste wiederherstellen", false,
                        () -> bind(FreezeBeds.menuKey.getDefaultKey()));
            }
        }
    }

    private void cosmetics(DrawContext ctx, int mouseX, int mouseY, int x, int top, int w) {
        // Kategorien in zwei Reihen
        Cosmetic.Slot[] slots = Cosmetic.Slot.values();
        for (int i = 0; i < slots.length; i++) {
            Cosmetic.Slot s = slots[i];
            int perRow = i < 4 ? 4 : 3;
            int sw = w / perRow;
            int col = i < 4 ? i : i - 4;
            pill(ctx, mouseX, mouseY, x + col * sw, top + (i < 4 ? 0 : 19), sw - 2, 17, s.label, s == slot, () -> {
                slot = s;
                scroll = 0;
                spin = defaultSpin(s);
            });
        }

        int listTop = top + 40;
        int bottom = py + ph - 6;
        int listWidth = Math.max(108, w * 9 / 20);
        List<Cosmetic> items = new ArrayList<>();
        items.add(null);
        for (Cosmetic item : Cosmetic.ALL) {
            if (item.slot() == slot) items.add(item);
        }
        int rows = Math.max(1, (bottom - listTop) / 18);
        maxScroll = Math.max(0, items.size() - rows);
        scroll = Math.max(0, Math.min(scroll, maxScroll));
        String selected = FreezeBeds.config.cosmetics.get(slot.name());
        for (int i = 0; i < rows && i + scroll < items.size(); i++) {
            Cosmetic item = items.get(i + scroll);
            boolean active = item == null ? selected == null : item.id().equals(selected);
            pill(ctx, mouseX, mouseY, x, listTop + i * 18, listWidth - 6, 17,
                    item == null ? "Keins" : item.name(), active, () -> wear(item));
        }
        if (maxScroll > 0) {
            int track = rows * 18;
            int bar = Math.max(10, track * rows / items.size());
            int barY = listTop + (track - bar) * scroll / maxScroll;
            ctx.fill(x + listWidth - 4, listTop, x + listWidth - 2, listTop + track, 0x60000000);
            ctx.fill(x + listWidth - 4, barY, x + listWidth - 2, barY + bar, ICE);
        }

        int left = x + listWidth + 2;
        Ice.slab(ctx, left, listTop, x + w - left, bottom - listTop, 0xFF1A4670, 0xFF081628, 0xFF5FA8D8);
        preview(ctx, left + 1, listTop + 1, x + w - 1, bottom - 1);
        ctx.drawCenteredTextWithShadow(textRenderer, "Ziehen: drehen", (left + x + w) / 2, bottom - 11, GREY);
        previewX1 = left;
        previewX2 = x + w;
        previewY1 = listTop;
    }

    /** Zeigt deinen Spieler, frei drehbar. */
    private void preview(DrawContext ctx, int x1, int y1, int x2, int y2) {
        if (client == null || client.player == null) return;
        EntityRenderState state = client.getEntityRenderDispatcher().getRenderer(client.player)
                .getAndUpdateRenderState(client.player, 1f);
        state.light = 15728880; // volle Helligkeit
        state.shadowPieces.clear();
        state.outlineColor = 0;
        if (state instanceof LivingEntityRenderState living) {
            living.bodyYaw = 180 + spin;
            living.relativeHeadYaw = 0;
            living.pitch = 0;
            living.width /= living.baseScale;
            living.height /= living.baseScale;
            living.baseScale = 1;
        }
        float size = Math.min((y2 - y1) / 2.9f, (x2 - x1) / 2.4f);
        Quaternionf flip = new Quaternionf().rotateZ((float) Math.PI);
        Quaternionf tilt = new Quaternionf().rotateX(0.12f);
        flip.mul(tilt);
        ctx.addEntity(state, size, new Vector3f(0, state.height / 2f + 0.1f, 0), flip, tilt, x1, y1, x2, y2);
    }

    private static float defaultSpin(Cosmetic.Slot s) {
        // Umhänge und Flügel sieht man von hinten
        return s == Cosmetic.Slot.CAPE || s == Cosmetic.Slot.WINGS ? 155 : 0;
    }

    private void card(DrawContext ctx, int mouseX, int mouseY, int x, int y, int w, String name, String info,
                      BooleanSupplier get, Consumer<Boolean> set) {
        boolean on = get.getAsBoolean();
        boolean hover = over(mouseX, mouseY, x, y, w, 36);
        Ice.slab(ctx, x, y, w, 36, hover ? 0xFF2A6394 : 0xFF1B4468, 0xFF0C2038, on ? 0xFF9FE3FF : 0xFF33526E);
        ctx.drawTextWithShadow(textRenderer, name, x + 7, y + 7, WHITE);
        ctx.drawTextWithShadow(textRenderer, info, x + 7, y + 21, GREY);
        int sx = x + w - 30;
        ctx.fill(sx, y + 20, sx + 24, y + 30, on ? 0xFF35B6FF : 0xFF3A4658);
        int knob = on ? sx + 15 : sx + 1;
        ctx.fill(knob, y + 21, knob + 8, y + 29, WHITE);
        areas.add(new Area(x, y, w, 36, () -> {
            set.accept(!on);
            FreezeBeds.config.save();
        }));
    }

    private void pill(DrawContext ctx, int mouseX, int mouseY, int x, int y, int w, String text, boolean active,
                      Runnable action) {
        pill(ctx, mouseX, mouseY, x, y, w, 19, text, active, action);
    }

    private void pill(DrawContext ctx, int mouseX, int mouseY, int x, int y, int w, int h, String text,
                      boolean active, Runnable action) {
        boolean hover = over(mouseX, mouseY, x, y, w, h);
        int upper = active ? 0xFF4FB4EC : hover ? 0xFF2A6394 : 0xFF173A5C;
        int lower = active ? 0xFF1F6CA8 : hover ? 0xFF17446C : 0xFF0C2038;
        Ice.slab(ctx, x, y, w, h, upper, lower, active ? 0xFFFFFFFF : 0xFF3E7CA8);
        ctx.drawCenteredTextWithShadow(textRenderer, textRenderer.trimToWidth(text, w - 4), x + w / 2,
                y + (h - 8) / 2, WHITE);
        areas.add(new Area(x, y, w, h, action));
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
        if (tab == Tab.COSMETICS && click.x() >= previewX1 && click.x() < previewX2 && click.y() >= previewY1
                && click.y() < py + ph) {
            rotating = true;
            return true;
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double dx, double dy) {
        if (rotating) {
            spin += (float) dx * 2.5f;
            return true;
        }
        return super.mouseDragged(click, dx, dy);
    }

    @Override
    public boolean mouseReleased(Click click) {
        rotating = false;
        return super.mouseReleased(click);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        if (tab == Tab.COSMETICS) {
            scroll = Math.max(0, Math.min(maxScroll, scroll - (int) Math.signum(vertical)));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontal, vertical);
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
