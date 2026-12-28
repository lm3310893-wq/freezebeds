package de.freezebeds;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import java.util.function.IntPredicate;

/** Das Freeze-Tweaks-Menü. */
public class FreezeMenuScreen extends Screen {
    private static final int ICE = 0xFF8FD8FF;
    private static final int WHITE = 0xFFEAF7FF;
    private static final int GREY = 0xFF8CA3BD;
    private static final int[] SWATCHES = {0xFF0000, 0xFF7A00, 0xFFE000, 0x20E040, 0x00D8FF, 0x2050FF, 0xB030FF, 0xFF40B0, 0xFFFFFF};

    private enum Tab {
        MODULES("Module"), PVP("PvP"), COSMETICS("Cosmetics"), CRYSTALS("Crystals"), SKIES("Skies"), SPOTIFY("Spotify"), SETTINGS("Einstellungen"), INFO("Info");

        final String label;

        Tab(String label) {
            this.label = label;
        }
    }

    /** left = Linksklick, right = Rechtsklick (darf null sein) */
    private record Area(int x, int y, int w, int h, Runnable left, Runnable right) {
        boolean contains(double px, double py) {
            return px >= x && px < x + w && py >= y && py < y + h;
        }
    }

    private record Slider(int x, int y, int w, IntConsumer set) {
        void apply(double mouseX) {
            set.accept((int) Math.max(0, Math.min(255, (mouseX - x) * 255 / (w - 1))));
        }
    }

    private static Tab tab = Tab.MODULES;
    private static Cosmetic.Slot slot = Cosmetic.Slot.HAT;
    private final Screen parent;
    private final List<Area> areas = new ArrayList<>();
    private final List<Slider> sliders = new ArrayList<>();
    private Slider dragged;
    private boolean waitingForKey;
    private boolean hitSettings;
    private int px, py, pw, ph;
    private int scroll, maxScroll;

    public FreezeMenuScreen(Screen parent, boolean cosmetics) {
        super(Text.literal("Freeze Tweaks"));
        this.parent = parent;
        if (cosmetics) tab = Tab.COSMETICS;
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        if (client == null || client.world == null) {
            Ice.scene(ctx, width, height);
        } else {
            ctx.fillGradient(0, 0, width, height, 0xB0030A1A, 0xD0123A60);
            Snow.flakes(ctx, 0, 0, width, height, 180, 200);
        }
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        areas.clear();
        sliders.clear();
        boolean big = tab == Tab.COSMETICS || tab == Tab.CRYSTALS || tab == Tab.SKIES;
        pw = Math.min(big ? 620 : 440, width - 8);
        ph = Math.min(big ? 390 : 250, height - 8);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        Config c = FreezeBeds.config;

        // Rundes Fenster aus Eis mit Leuchtrand
        Ice.round(ctx, px - 4, py - 4, pw + 8, ph + 8, 22, 0x309FDCFF, 0x302E6F9E, 0x409FDCFF);
        Ice.round(ctx, px - 1, py - 1, pw + 2, ph + 2, 19, 0xF5143658, 0xF5050E1C, 0xFFBDE9FF);
        Snow.flakes(ctx, px + 6, py + 6, pw - 12, ph - 12, 70, 100);
        Ice.round(ctx, px + 6, py + 5, pw - 12, 36, 18, 0xFF2C77AE, 0xFF0E2A4A, 0xFF7FC4EA);
        Logo.draw(ctx, px + pw / 2, py + 9, 2.1f, 1f);
        Snow.star(ctx, px + 30, py + 23, 6, 0xFFBDE9FF);
        Snow.star(ctx, px + pw - 31, py + 23, 6, 0xFFBDE9FF);

        int y = py + 50;
        for (Tab t : Tab.values()) {
            pill(ctx, mouseX, mouseY, px + 8, y, 84, 19, t.label, t == tab, () -> {
                tab = t;
                scroll = 0;
                waitingForKey = false;
                hitSettings = false;
            });
            y += 22;
        }

        int x = px + 100;
        int w = pw - 110;
        int top = py + 50;
        switch (tab) {
            case MODULES -> {
                int cw = (w - 4) / 2;
                int right = x + cw + 4;
                card(ctx, mouseX, mouseY, x, top, cw, "FPS-Boost", "Grafik sparen", () -> c.fpsOptimizer, FpsOptimizer::set, null);
                card(ctx, mouseX, mouseY, right, top, cw, "FPS", "Anzeige", () -> c.showFps, v -> c.showFps = v, null);
                card(ctx, mouseX, mouseY, x, top + 40, cw, "Koordinaten", "Position", () -> c.showCoords, v -> c.showCoords = v, null);
                card(ctx, mouseX, mouseY, right, top + 40, cw, "Ping", "Verbindung", () -> c.showPing, v -> c.showPing = v, null);
                card(ctx, mouseX, mouseY, x, top + 80, cw, "Server-TPS", "Geschätzt", () -> c.showTps, v -> c.showTps = v, null);
                card(ctx, mouseX, mouseY, right, top + 80, cw, "Eis-Design", "Winterlook", () -> c.snowDesign, v -> c.snowDesign = v, null);
            }
            case PVP -> {
                if (hitSettings) hitSettings(ctx, mouseX, mouseY, x, top, w);
                else {
                    int cw = (w - 4) / 2;
                    int right = x + cw + 4;
                    card(ctx, mouseX, mouseY, x, top, cw, "Hit-Color", "Rechtsklick: Farbe",
                            () -> c.hitColorEnabled, v -> c.hitColorEnabled = v, () -> hitSettings = true);
                    card(ctx, mouseX, mouseY, right, top, cw, "Toggle-Sprint", "Immer sprinten",
                            () -> c.toggleSprint, v -> c.toggleSprint = v, null);
                    card(ctx, mouseX, mouseY, x, top + 40, cw, "Anchor-Opt.", "Oft verboten!",
                            () -> c.anchorOptimizer, v -> c.anchorOptimizer = v, null);
                    card(ctx, mouseX, mouseY, right, top + 40, cw, "Crystal-Opt.", "Oft verboten!",
                            () -> c.crystalOptimizer, v -> c.crystalOptimizer = v, null);
                    card(ctx, mouseX, mouseY, x, top + 80, cw, "Keystrokes", "Tasten und CPS",
                            () -> c.keystrokes, v -> c.keystrokes = v, null);
                    card(ctx, mouseX, mouseY, right, top + 80, cw, "Rüstung", "Haltbarkeit",
                            () -> c.armorHud, v -> c.armorHud = v, null);
                    card(ctx, mouseX, mouseY, x, top + 120, cw, "Totem-Zähler", "Deine Totems",
                            () -> c.totemCounter, v -> c.totemCounter = v, null);
                    card(ctx, mouseX, mouseY, right, top + 120, cw, "Low Fire", "Feuer tiefer",
                            () -> c.lowFire, v -> c.lowFire = v, null);
                }
            }
            case COSMETICS -> cosmetics(ctx, mouseX, mouseY, x, top, w);
            case CRYSTALS -> crystals(ctx, mouseX, mouseY, x, top, w);
            case SKIES -> skies(ctx, mouseX, mouseY, x, top, w);
            case SPOTIFY -> {
                card(ctx, mouseX, mouseY, x, top, w, "Spotify-Anzeige", "Lied oben rechts",
                        () -> c.showSpotify, v -> c.showSpotify = v, null);
                String[] now = Spotify.now();
                ctx.drawTextWithShadow(textRenderer, "1. Spotify-App am PC öffnen", x + 4, top + 46, WHITE);
                ctx.drawTextWithShadow(textRenderer, "2. Anzeige einschalten", x + 4, top + 58, WHITE);
                ctx.drawTextWithShadow(textRenderer, "Kein Login und kein Passwort.", x + 4, top + 74, GREY);
                if (c.showSpotify) {
                    Ice.round(ctx, x, top + 90, w, 30, 10, 0xFF12382A, 0xFF081810, 0xFF1ED760);
                    ctx.drawTextWithShadow(textRenderer, textRenderer.trimToWidth("♪ " + now[0], w - 16), x + 8, top + 95, WHITE);
                    ctx.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(now[1], w - 16), x + 8, top + 107, GREY);
                }
            }
            case SETTINGS -> {
                ctx.drawTextWithShadow(textRenderer, "Taste für das Menü", x + 4, top + 4, WHITE);
                String key = waitingForKey ? "> Taste drücken <"
                        : FreezeBeds.menuKey.getBoundKeyLocalizedText().getString();
                pill(ctx, mouseX, mouseY, x, top + 18, w, 19, key, waitingForKey, () -> waitingForKey = true);
                ctx.drawTextWithShadow(textRenderer, "ESC bricht ab.", x + 4, top + 44, GREY);
                pill(ctx, mouseX, mouseY, x, top + 62, w, 19, "Standardtaste wiederherstellen", false,
                        () -> bind(FreezeBeds.menuKey.getDefaultKey()));
            }
            case INFO -> {
                Ice.slab(ctx, x, top, w, 110, 0xFF1F5C8C, 0xFF0C2038, ICE);
                int mid = x + w / 2;
                Logo.draw(ctx, mid, top + 10, 1.6f, 1f);
                ctx.drawCenteredTextWithShadow(textRenderer, "Owner", mid, top + 38, GREY);
                ctx.getMatrices().pushMatrix();
                ctx.getMatrices().translate(mid, top + 50);
                ctx.getMatrices().scale(2f, 2f);
                ctx.drawCenteredTextWithShadow(textRenderer, "Asax", 0, 0, 0xFFFFD54F);
                ctx.getMatrices().popMatrix();
                ctx.drawCenteredTextWithShadow(textRenderer, "Version 1.5.0 für 1.21.11", mid, top + 76, WHITE);
                ctx.drawCenteredTextWithShadow(textRenderer, "Cosmetics sind gratis.", mid, top + 90, GREY);
            }
        }
    }

    private void hitSettings(DrawContext ctx, int mouseX, int mouseY, int x, int top, int w) {
        Config c = FreezeBeds.config;
        pill(ctx, mouseX, mouseY, x, top, 54, 17, "Zurück", false, () -> hitSettings = false);
        pill(ctx, mouseX, mouseY, x + 58, top, w - 58, 17, c.hitColorEnabled ? "Hit-Color: AN" : "Hit-Color: AUS",
                c.hitColorEnabled, () -> {
                    c.hitColorEnabled = !c.hitColorEnabled;
                    c.save();
                });

        int size = w / SWATCHES.length;
        for (int i = 0; i < SWATCHES.length; i++) {
            int rgb = SWATCHES[i];
            int sx = x + i * size;
            boolean active = c.hitColor == rgb;
            Ice.round(ctx, sx, top + 23, size - 2, 18, 7, 0xFF000000 | rgb, 0xFF000000 | rgb,
                    active ? 0xFFFFFFFF : 0xFF23486E);
            areas.add(new Area(sx, top + 23, size - 2, 18, () -> {
                c.hitColor = rgb;
                c.hitColorEnabled = true;
                c.save();
            }, null));
        }

        slider(ctx, x, top + 50, w, "R", 16, 0xFFFF5050);
        slider(ctx, x, top + 66, w, "G", 8, 0xFF50FF70);
        slider(ctx, x, top + 82, w, "B", 0, 0xFF5090FF);

        String[] strengths = {"Leicht", "Mittel", "Stark"};
        for (int i = 0; i < 3; i++) {
            int level = i;
            pill(ctx, mouseX, mouseY, x + i * (w / 3), top + 100, w / 3 - 3, 17, strengths[i], c.hitStrength == i, () -> {
                c.hitStrength = level;
                c.save();
            });
        }
        Ice.round(ctx, x, top + 123, w, 20, 9, 0xFF000000 | c.hitColor, 0xFF000000 | c.hitColor, 0xFFFFFFFF);
    }

    private void slider(DrawContext ctx, int x, int y, int w, String name, int shift, int color) {
        Config c = FreezeBeds.config;
        int value = (c.hitColor >> shift) & 255;
        int sx = x + 14, sw = w - 16;
        ctx.drawTextWithShadow(textRenderer, name, x + 3, y + 2, WHITE);
        Ice.round(ctx, sx, y + 2, sw, 8, 4, 0xFF0C2038, 0xFF0C2038, 0xFF3E7CA8);
        int knob = sx + value * (sw - 8) / 255;
        Ice.round(ctx, knob, y, 8, 12, 4, color, color, 0xFFFFFFFF);
        sliders.add(new Slider(sx, y, sw, v -> c.hitColor = (c.hitColor & ~(255 << shift)) | (v << shift)));
    }

    private void cosmetics(DrawContext ctx, int mouseX, int mouseY, int x, int top, int w) {
        Cosmetic.Slot[] slots = Cosmetic.Slot.values();
        // Kategorien in einer Reihe, auf kleinen Bildschirmen in zwei
        boolean oneRow = w >= 420;
        for (int i = 0; i < slots.length; i++) {
            Cosmetic.Slot s = slots[i];
            int perRow = oneRow ? 7 : i < 4 ? 4 : 3;
            int sw = w / perRow;
            int col = oneRow || i < 4 ? i : i - 4;
            pill(ctx, mouseX, mouseY, x + col * sw, top + (oneRow || i < 4 ? 0 : 19), sw - 2, 17, s.label, s == slot, () -> {
                slot = s;
                scroll = 0;
            });
        }

        List<Cosmetic> items = new ArrayList<>();
        items.add(null);
        for (Cosmetic item : Cosmetic.ALL) {
            if (item.slot() == slot) items.add(item);
        }
        String selected = FreezeBeds.config.cosmetics.get(slot.name());
        float age = (System.currentTimeMillis() % 3_600_000L) / 50f;
        grid(ctx, mouseX, mouseY, x, top + (oneRow ? 22 : 40), w, items.size(),
                i -> items.get(i) == null ? "Keins" : items.get(i).name(),
                i -> items.get(i) == null ? selected == null : items.get(i).id().equals(selected),
                (i, x1, y1, x2, y2, hover) -> Mannequin.card(ctx, x1, y1, x2, y2, slot, items.get(i), hover ? age : 8f),
                i -> wear(items.get(i)));
    }

    private void crystals(DrawContext ctx, int mouseX, int mouseY, int x, int top, int w) {
        List<CrystalStyle> items = CrystalStyle.ALL;
        String selected = FreezeBeds.config.crystalStyle;
        float age = (System.currentTimeMillis() % 3_600_000L) / 50f;
        // Eintrag 0 ist der normale Kristall
        grid(ctx, mouseX, mouseY, x, top, w, items.size() + 1,
                i -> i == 0 ? "Vanilla" : items.get(i - 1).name(),
                i -> i == 0 ? CrystalStyle.byId(selected) == null : items.get(i - 1).id().equals(selected),
                (i, x1, y1, x2, y2, hover) -> Cards.crystal(ctx, x1, y1, x2, y2, i == 0 ? null : items.get(i - 1),
                        hover ? age : 12f),
                i -> {
                    FreezeBeds.config.crystalStyle = i == 0 ? "" : items.get(i - 1).id();
                    FreezeBeds.config.save();
                });
    }

    private void skies(DrawContext ctx, int mouseX, int mouseY, int x, int top, int w) {
        List<SkyStyle> items = SkyStyle.ALL;
        String selected = FreezeBeds.config.sky;
        grid(ctx, mouseX, mouseY, x, top, w, items.size() + 1,
                i -> i == 0 ? "Vanilla" : items.get(i - 1).name,
                i -> i == 0 ? SkyStyle.byId(selected) == null : items.get(i - 1).id.equals(selected),
                (i, x1, y1, x2, y2, hover) -> Cards.sky(ctx, x1, y1, x2, y2, i == 0 ? null : items.get(i - 1)),
                i -> {
                    FreezeBeds.config.sky = i == 0 ? "" : items.get(i - 1).id;
                    FreezeBeds.config.save();
                });
    }

    private interface Picture {
        void draw(int index, int x1, int y1, int x2, int y2, boolean hover);
    }

    /** Kartenraster mit Bild, Name und Markierung; blättert zeilenweise. */
    private void grid(DrawContext ctx, int mouseX, int mouseY, int x, int listTop, int w, int count,
                      IntFunction<String> names, IntPredicate isSelected, Picture picture, IntConsumer pick) {
        int areaW = w - 8;
        int areaH = py + ph - 9 - listTop;
        int cols = Math.max(2, Math.min(4, areaW / 105));
        int rows = Math.max(1, Math.min(3, areaH / 100));
        int cw = areaW / cols;
        int ch = areaH / rows;
        int total = (count + cols - 1) / cols;
        maxScroll = Math.max(0, total - rows);
        scroll = Math.max(0, Math.min(scroll, maxScroll));
        for (int i = scroll * cols; i < Math.min(count, (scroll + rows) * cols); i++) {
            int index = i;
            int cx = x + (i % cols) * cw;
            int cy = listTop + (i / cols - scroll) * ch;
            boolean active = isSelected.test(i);
            boolean hover = over(mouseX, mouseY, cx, cy, cw - 4, ch - 4);
            Ice.slab(ctx, cx, cy, cw - 4, ch - 4, active ? 0xFF2F80BC : hover ? 0xFF24598A : 0xFF173A5C,
                    active ? 0xFF164A74 : 0xFF081628, active ? 0xFFFFFFFF : 0xFF3E7CA8);
            ctx.drawCenteredTextWithShadow(textRenderer, textRenderer.trimToWidth(names.apply(i), cw - 10),
                    cx + (cw - 4) / 2, cy + 6, active ? 0xFFFFE9A8 : WHITE);
            picture.draw(i, cx + 4, cy + 18, cx + cw - 8, cy + ch - 8, hover);
            areas.add(new Area(cx, cy, cw - 4, ch - 4, () -> pick.accept(index), null));
        }
        if (maxScroll > 0) {
            int track = rows * ch - 4;
            int bar = Math.max(12, track * rows / total);
            int barY = listTop + (track - bar) * scroll / maxScroll;
            ctx.fill(x + w - 4, listTop, x + w - 2, listTop + track, 0x60000000);
            ctx.fill(x + w - 4, barY, x + w - 2, barY + bar, ICE);
        }
    }

    private void card(DrawContext ctx, int mouseX, int mouseY, int x, int y, int w, String name, String info,
                      BooleanSupplier get, Consumer<Boolean> set, Runnable settings) {
        boolean on = get.getAsBoolean();
        boolean hover = over(mouseX, mouseY, x, y, w, 36);
        Ice.slab(ctx, x, y, w, 36, hover ? 0xFF2A6394 : 0xFF1B4468, 0xFF0C2038, on ? 0xFF9FE3FF : 0xFF33526E);
        ctx.drawTextWithShadow(textRenderer, name, x + 9, y + 7, WHITE);
        ctx.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(info, w - 40), x + 9, y + 21, GREY);
        int sx = x + w - 33;
        int track = on ? 0xFF35B6FF : 0xFF3A4658;
        Ice.round(ctx, sx, y + 19, 26, 12, 6, track, track, track);
        Ice.round(ctx, on ? sx + 15 : sx + 1, y + 20, 10, 10, 5, WHITE, WHITE, WHITE);
        areas.add(new Area(x, y, w, 36, () -> {
            set.accept(!on);
            FreezeBeds.config.save();
        }, settings));
    }

    private void pill(DrawContext ctx, int mouseX, int mouseY, int x, int y, int w, int h, String text,
                      boolean active, Runnable action) {
        boolean hover = over(mouseX, mouseY, x, y, w, h);
        int upper = active ? 0xFF4FB4EC : hover ? 0xFF2A6394 : 0xFF173A5C;
        int lower = active ? 0xFF1F6CA8 : hover ? 0xFF17446C : 0xFF0C2038;
        Ice.slab(ctx, x, y, w, h, upper, lower, active ? 0xFFFFFFFF : 0xFF3E7CA8);
        ctx.drawCenteredTextWithShadow(textRenderer, textRenderer.trimToWidth(text, w - 4), x + w / 2,
                y + (h - 8) / 2, WHITE);
        areas.add(new Area(x, y, w, h, action, null));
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
            for (Slider s : sliders) {
                if (over(click.x(), click.y(), s.x(), s.y(), s.w(), 12)) {
                    dragged = s;
                    s.apply(click.x());
                    return true;
                }
            }
        }
        if (click.button() == 0 || click.button() == 1) {
            for (Area area : areas) {
                Runnable action = click.button() == 0 ? area.left() : area.right();
                if (action != null && area.contains(click.x(), click.y())) {
                    action.run();
                    return true;
                }
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double dx, double dy) {
        if (dragged != null) {
            dragged.apply(click.x());
            return true;
        }
        return super.mouseDragged(click, dx, dy);
    }

    @Override
    public boolean mouseReleased(Click click) {
        if (dragged != null) FreezeBeds.config.save();
        dragged = null;
        return super.mouseReleased(click);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        if (tab == Tab.COSMETICS || tab == Tab.CRYSTALS || tab == Tab.SKIES) {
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
    public void close() {
        if (client != null) client.setScreen(parent);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
