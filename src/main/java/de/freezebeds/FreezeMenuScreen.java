package de.freezebeds;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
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
    private static Cosmetic.Slot slot = Cosmetic.Slot.CAPE;
    private static float previewSpin = 200;
    /** {x, y, Breite, Höhe} der drehbaren Figur */
    private int[] preview;
    private boolean turning;
    private final Screen parent;
    private final List<Area> areas = new ArrayList<>();
    private final List<Slider> sliders = new ArrayList<>();
    private Slider dragged;
    private boolean waitingForKey;
    private boolean hitSettings;
    private boolean slamSettings;
    private boolean maceSettings;
    private int px, py, pw, ph;
    private int scroll, maxScroll;
    private final long opened = System.currentTimeMillis();
    /** Schieberegler der Schalter: 0 = aus, 1 = an, dazwischen wird geschoben. */
    private final Map<String, Float> knobs = new HashMap<>();
    private long lastFrame = System.currentTimeMillis();
    private float step;
    /** Cosmetic unter der Maus, für das Info-Fenster. */
    private Cosmetic hovered;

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
        preview = null;
        hovered = null;
        long now = System.currentTimeMillis();
        step = Math.min(1f, (now - lastFrame) / 90f);
        lastFrame = now;

        // Fenster wächst beim Öffnen kurz auf
        float open = Math.min(1f, (now - opened) / 160f);
        float zoom = 0.93f + 0.07f * (1 - (1 - open) * (1 - open));
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(width / 2f, height / 2f);
        ctx.getMatrices().scale(zoom, zoom);
        ctx.getMatrices().translate(-width / 2f, -height / 2f);
        if (tab == Tab.COSMETICS) cosmeticsWindow(ctx, mouseX, mouseY);
        else mainWindow(ctx, mouseX, mouseY);
        ctx.getMatrices().popMatrix();
        if (hovered != null) tooltip(ctx, mouseX, mouseY, hovered);
    }

    private void frame(DrawContext ctx, int accent) {
        // weicher Leuchtrand in drei Stufen
        for (int i = 3; i >= 1; i--) {
            int glow = ((0x14 + (3 - i) * 0x14) << 24) | (accent & 0xFFFFFF);
            Ice.round(ctx, px - i * 2, py - i * 2, pw + i * 4, ph + i * 4, 14 + i * 2, 0, 0, glow);
        }
        Ice.round(ctx, px, py, pw, ph, 14, 0xFA151A2A, 0xFA090B14, accent);
        // Glanz wandert über die Oberkante
        int shine = px + 14 + (int) ((System.currentTimeMillis() % 4000L) / 4000f * (pw + 60)) - 60;
        int from = Math.max(px + 14, shine), to = Math.min(px + pw - 14, shine + 60);
        for (int sx = from; sx < to; sx += 3) {
            int a = (int) (200 * Math.sin((sx - shine) / 60.0 * Math.PI));
            if (a > 0) ctx.fill(sx, py, Math.min(to, sx + 3), py + 1, (a << 24) | 0xFFFFFF);
        }
    }

    private void mainWindow(DrawContext ctx, int mouseX, int mouseY) {
        boolean big = tab == Tab.CRYSTALS || tab == Tab.SKIES;
        pw = Math.min(big ? 620 : 450, width - 12);
        ph = Math.min(big ? 390 : 262, height - 12);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        Config c = FreezeBeds.config;

        frame(ctx, 0xFF5CC8FF);
        Snow.flakes(ctx, px + 8, py + 34, pw - 16, ph - 40, 45, 70);
        Logo.draw(ctx, px + pw / 2, py + 6, 1.8f, 1f);
        Snow.star(ctx, px + 18, py + 17, 5, 0xFF9FE3FF);
        Snow.star(ctx, px + pw - 19, py + 17, 5, 0xFF9FE3FF);
        ctx.fillGradient(px + 10, py + 34, px + pw - 10, py + 35, 0x805CC8FF, 0x805CC8FF);

        // Seitenleiste
        Ice.round(ctx, px + 6, py + 39, 96, ph - 45, 10, 0x60000000, 0x40000000, 0x305CC8FF);
        int y = py + 44;
        int gap = Math.min(22, (ph - 62) / Tab.values().length);
        for (Tab t : Tab.values()) {
            sideTab(ctx, mouseX, mouseY, px + 9, y, 90, gap - 2, t);
            y += gap;
        }
        if (y + 10 < py + ph - 6) {
            ctx.drawCenteredTextWithShadow(textRenderer, "v2.2.0 · Asax", px + 54, py + ph - 17, 0xFF55627A);
        }

        int x = px + 108;
        int w = pw - 116;
        int top = py + 52;
        ctx.drawTextWithShadow(textRenderer, title(tab), x + 2, py + 40, 0xFFDDF4FF);
        String right = status(tab);
        ctx.drawTextWithShadow(textRenderer, right, x + w - textRenderer.getWidth(right) - 2, py + 40, 0xFF6F86A6);
        content(ctx, mouseX, mouseY, c, x, top, w);
    }

    private static String title(Tab t) {
        return switch (t) {
            case MODULES -> "Anzeigen im Spiel";
            case PVP -> "PvP-Helfer";
            case CRYSTALS -> "End-Kristall wählen";
            case SKIES -> "Himmel wählen";
            case SPOTIFY -> "Musik";
            case SETTINGS -> "Einstellungen";
            case INFO -> "Über die Mod";
            case COSMETICS -> "";
        };
    }

    private static String status(Tab t) {
        Config c = FreezeBeds.config;
        return switch (t) {
            case MODULES -> count(c.fpsOptimizer, c.showFps, c.showCoords, c.showPing, c.showTps, c.snowDesign) + "/6 an";
            case PVP -> count(c.hitColorEnabled, c.toggleSprint, c.anchorOptimizer, c.crystalOptimizer, c.keystrokes,
                    c.armorHud, c.totemCounter, c.lowFire, c.slamClicker, c.maceSwitch) + "/10 an";
            case CRYSTALS -> CrystalStyle.ALL.size() + " Designs";
            case SKIES -> SkyStyle.ALL.size() + " Himmel";
            default -> "";
        };
    }

    private static int count(boolean... values) {
        int n = 0;
        for (boolean v : values) {
            if (v) n++;
        }
        return n;
    }

    private void sideTab(DrawContext ctx, int mouseX, int mouseY, int x, int y, int w, int h, Tab t) {
        boolean active = t == tab;
        boolean hover = over(mouseX, mouseY, x, y, w, h);
        if (active) Ice.round(ctx, x, y, w, h, 6, 0xFF235C8C, 0xFF163A5E, 0xFF8FD8FF);
        else if (hover) Ice.round(ctx, x, y, w, h, 6, 0xFF1C2A40, 0xFF152033, 0xFF34527A);
        if (active) ctx.fill(x + 2, y + 4, x + 4, y + h - 4, 0xFFFFFFFF);
        int color = active ? 0xFFFFFFFF : hover ? 0xFFBDE9FF : 0xFF7F96B5;
        Icons.draw(ctx, t.label, x + 7, y + (h - 9) / 2, color);
        String label = textRenderer.trimToWidth(t.label, w - 22);
        ctx.drawTextWithShadow(textRenderer, label, x + 20, y + (h - 8) / 2, color);
        areas.add(new Area(x, y, w, h, () -> {
            tab = t;
            scroll = 0;
            waitingForKey = false;
            hitSettings = false;
            slamSettings = false;
            maceSettings = false;
        }, null));
    }

    private void content(DrawContext ctx, int mouseX, int mouseY, Config c, int x, int top, int w) {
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
                else if (slamSettings) slamSettings(ctx, mouseX, mouseY, x, top, w);
                else if (maceSettings) maceSettings(ctx, mouseX, mouseY, x, top, w);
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
                    card(ctx, mouseX, mouseY, x, top + 160, cw, "Slam-Clicker",
                            c.slamClicker && !SlamClicker.allowedHere() ? "Nicht erlaubt" : "1 Klick = 2 Hits",
                            () -> c.slamClicker, v -> c.slamClicker = v, () -> slamSettings = true);
                    card(ctx, mouseX, mouseY, right, top + 160, cw, "Mace-Switch",
                            c.maceSwitch && !SlamClicker.allowedHere() ? "Nicht erlaubt" : "Zur Mace",
                            () -> c.maceSwitch, v -> c.maceSwitch = v, () -> maceSettings = true);
                }
            }
            case COSMETICS -> {
            }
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
                ctx.drawCenteredTextWithShadow(textRenderer, "Version 2.2.0 für 1.21.11", mid, top + 76, WHITE);
                ctx.drawCenteredTextWithShadow(textRenderer, "Cosmetics sind gratis.", mid, top + 90, GREY);
            }
        }
    }

    private void slamSettings(DrawContext ctx, int mouseX, int mouseY, int x, int top, int w) {
        Config c = FreezeBeds.config;
        pill(ctx, mouseX, mouseY, x, top, 54, 17, "Zurück", false, () -> slamSettings = false);
        pill(ctx, mouseX, mouseY, x + 58, top, w - 58, 17, c.slamClicker ? "Slam-Clicker: AN" : "Slam-Clicker: AUS",
                c.slamClicker, () -> {
                    c.slamClicker = !c.slamClicker;
                    c.save();
                });

        ctx.drawTextWithShadow(textRenderer, "Pause bis zum 2. Hit (zum Mace-Wechseln)", x + 2, top + 26, WHITE);
        int[] delays = {0, 2, 3, 4, 6};
        String[] labels = {"Sofort", "0,1 s", "0,15 s", "0,2 s", "0,3 s"};
        int dw = w / delays.length;
        for (int i = 0; i < delays.length; i++) {
            int ticks = delays[i];
            pill(ctx, mouseX, mouseY, x + i * dw, top + 38, dw - 3, 17, labels[i], c.slamDelay == ticks, () -> {
                c.slamDelay = ticks;
                c.save();
            });
        }

        serverSection(ctx, mouseX, mouseY, x, top + 66, w);
    }

    private void maceSettings(DrawContext ctx, int mouseX, int mouseY, int x, int top, int w) {
        Config c = FreezeBeds.config;
        pill(ctx, mouseX, mouseY, x, top, 54, 17, "Zurück", false, () -> maceSettings = false);
        pill(ctx, mouseX, mouseY, x + 58, top, w - 58, 17, c.maceSwitch ? "Mace-Switch: AN" : "Mace-Switch: AUS",
                c.maceSwitch, () -> {
                    c.maceSwitch = !c.maceSwitch;
                    c.save();
                });

        int half = w / 2;
        pill(ctx, mouseX, mouseY, x, top + 23, half - 3, 17, c.maceFromSword ? "Vom Schwert ✔" : "Vom Schwert ✘",
                c.maceFromSword, () -> {
                    c.maceFromSword = !c.maceFromSword;
                    c.save();
                });
        pill(ctx, mouseX, mouseY, x + half, top + 23, half - 3, 17, c.maceFromAxe ? "Von der Axt ✔" : "Von der Axt ✘",
                c.maceFromAxe, () -> {
                    c.maceFromAxe = !c.maceFromAxe;
                    c.save();
                });

        int[] delays = {0, 2, 4};
        String[] labels = {"Sofort", "0,1 s", "0,2 s"};
        for (int i = 0; i < delays.length; i++) {
            int ticks = delays[i];
            pill(ctx, mouseX, mouseY, x + i * (w / 3), top + 44, w / 3 - 3, 17, labels[i], c.maceDelay == ticks, () -> {
                c.maceDelay = ticks;
                c.save();
            });
        }
        serverSection(ctx, mouseX, mouseY, x, top + 70, w);
    }

    /** Gemeinsame Server-Freigabe für Slam-Clicker und Mace-Switch. */
    private void serverSection(DrawContext ctx, int mouseX, int mouseY, int x, int y, int w) {
        Config c = FreezeBeds.config;
        String server = SlamClicker.server();
        ctx.drawTextWithShadow(textRenderer, "Nur auf Servern, die du erlaubst:", x + 2, y, WHITE);
        if (server.isEmpty()) {
            ctx.drawTextWithShadow(textRenderer, "Einzelspieler geht immer. Für einen Server:", x + 2, y + 14, GREY);
            ctx.drawTextWithShadow(textRenderer, "erst joinen, dann hier erlauben.", x + 2, y + 25, GREY);
        } else {
            boolean allowed = c.slamServers.contains(server);
            ctx.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(server, w - 4), x + 2, y + 12,
                    allowed ? 0xFF7CFF9A : 0xFFFF9C7A);
            pill(ctx, mouseX, mouseY, x, y + 24, w, 18,
                    allowed ? "Erlaubt ✔ (klicken zum Entfernen)" : "Diesen Server erlauben", allowed, () -> {
                        if (!c.slamServers.remove(server)) c.slamServers.add(server);
                        c.save();
                    });
        }
        ctx.drawTextWithShadow(textRenderer, "Auf vielen Servern gibt das einen Bann.", x + 2, y + 52, 0xFFFF9C7A);
        ctx.drawTextWithShadow(textRenderer, "Prüf vorher die Regeln.", x + 2, y + 64, 0xFFFF9C7A);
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

    private static final Cosmetic.Slot[] CATEGORIES = {Cosmetic.Slot.CAPE, Cosmetic.Slot.WINGS,
            Cosmetic.Slot.PET, Cosmetic.Slot.HAT, Cosmetic.Slot.FACE, Cosmetic.Slot.NECK, Cosmetic.Slot.AURA};
    private static final int PURPLE = 0xFF8A5CF0;
    /** Pro Kategorie: "Nichts", dann Gold, Lila, Blau, Grün. */
    private static final Map<Cosmetic.Slot, List<Cosmetic>> BY_SLOT = bySlot();

    private static Map<Cosmetic.Slot, List<Cosmetic>> bySlot() {
        Map<Cosmetic.Slot, List<Cosmetic>> map = new HashMap<>();
        for (Cosmetic.Slot s : Cosmetic.Slot.values()) {
            List<Cosmetic> items = new ArrayList<>(Cosmetic.ALL.stream().filter(item -> item.slot() == s)
                    .sorted(Comparator.comparing(Rarity::of)).toList());
            items.add(0, null);
            map.put(s, items);
        }
        return map;
    }

    /** Eigenes, großes Fenster: links die Figur, rechts Kategorien und Karten. */
    private void cosmeticsWindow(DrawContext ctx, int mouseX, int mouseY) {
        Config c = FreezeBeds.config;
        pw = Math.min(660, width - 8);
        ph = Math.min(400, height - 8);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        frame(ctx, PURPLE);

        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(px + 10, py + 8);
        ctx.getMatrices().scale(1.5f, 1.5f);
        ctx.drawTextWithShadow(textRenderer, "✦ COSMETICS", 0, 0, 0xFFFFFFFF);
        ctx.getMatrices().popMatrix();
        darkButton(ctx, mouseX, mouseY, px + pw - 62, py + 6, 54, 15, "‹ Menü", false, () -> {
            tab = Tab.MODULES;
            scroll = 0;
        }, null);
        // Legende der Seltenheiten
        int legend = px + pw - 70;
        Rarity[] all = Rarity.values();
        for (int i = all.length - 1; i >= 0; i--) {
            legend -= textRenderer.getWidth(all[i].label) + 14;
            if (legend < px + 130) break;
            Ice.round(ctx, legend, py + 10, 7, 7, 3, all[i].border, all[i].border, all[i].border);
            ctx.drawTextWithShadow(textRenderer, all[i].label, legend + 10, py + 10, 0xFF9C96AC);
        }

        // ---- linke Seite
        int lw = Math.max(108, Math.min(160, pw / 4));
        int lx = px + 8;
        int top = py + 27;
        int bottom = py + ph - 8;
        int previewH = bottom - top - 84;
        Ice.round(ctx, lx, top, lw, previewH, 8, 0xFF1A1724, 0xFF100E17, 0xFF34303F);
        // leuchtender Ring unter den Füßen
        int ringY = top + previewH - 20;
        for (int i = 0; i < 48; i++) {
            double a = i * Math.PI / 24 + (System.currentTimeMillis() % 3_600_000L) / 1500.0;
            int rx = lx + lw / 2 + (int) (Math.cos(a) * lw * 0.36);
            int ry = ringY + (int) (Math.sin(a) * 6);
            ctx.fill(rx - 1, ry, rx + 2, ry + 1, i % 4 == 0 ? 0xFFC9A8FF : PURPLE);
        }
        // dreht sich langsam von selbst, solange man nicht zieht
        if (!turning) previewSpin = (previewSpin + step * 1.1f) % 360;
        // Figur unterhalb der beiden Textzeilen
        ctx.enableScissor(lx + 2, top + 26, lx + lw - 2, top + previewH - 2);
        Mannequin.draw(ctx, lx + 2, top + 28, lx + lw - 2, top + previewH - 10, previewSpin);
        ctx.disableScissor();
        ctx.drawCenteredTextWithShadow(textRenderer,
                textRenderer.trimToWidth(client.getSession().getUsername(), lw - 8), lx + lw / 2, top + 5, 0xFFFFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, c.cosmetics.size() + "/" + Cosmetic.Slot.values().length + " angezogen",
                lx + lw / 2, top + 16, 0xFF9C8CC8);
        ctx.drawCenteredTextWithShadow(textRenderer, "Ziehen zum Drehen", lx + lw / 2, top + previewH - 11, 0xFF6E687C);
        preview = new int[]{lx, top, lw, previewH};

        int y = top + previewH + 4;
        darkButton(ctx, mouseX, mouseY, lx, y, lw, 18, "Zufalls-Outfit", false, FreezeMenuScreen::randomOutfit, null);
        int third = (lw - 4) / 3;
        for (int i = 0; i < 3; i++) {
            int n = i;
            boolean saved = n < c.outfits.size() && !c.outfits.get(n).isEmpty();
            boolean worn = saved && c.outfits.get(n).equals(c.cosmetics);
            darkButton(ctx, mouseX, mouseY, lx + i * (third + 2), y + 20, third, 18,
                    saved ? "Set " + (n + 1) : "Set +", worn, () -> {
                        if (saved) {
                            c.cosmetics.clear();
                            c.cosmetics.putAll(c.outfits.get(n));
                            c.save();
                        } else {
                            saveOutfit(n);
                        }
                    }, () -> saveOutfit(n));
        }
        darkButton(ctx, mouseX, mouseY, lx, y + 40, lw, 18, "Alles ausziehen", false, () -> {
            c.cosmetics.clear();
            c.save();
        }, null);
        darkButton(ctx, mouseX, mouseY, lx, y + 60, lw, 18, c.petWalks ? "Tier: läuft mit" : "Tier: Schulter",
                c.petWalks, () -> {
                    c.petWalks = !c.petWalks;
                    c.save();
                }, null);

        // ---- Kategorien
        int rx = lx + lw + 8;
        int rw = px + pw - 8 - rx;
        int tw = rw / 4;
        for (int i = 0; i < CATEGORIES.length; i++) {
            Cosmetic.Slot s = CATEGORIES[i];
            int count = BY_SLOT.get(s).size() - 1;
            darkButton(ctx, mouseX, mouseY, rx + i % 4 * tw, top + i / 4 * 17, tw - 2, 15, s.label + " " + count,
                    s == slot, () -> {
                        slot = s;
                        scroll = 0;
                    }, null);
        }

        // ---- Karten
        List<Cosmetic> items = BY_SLOT.get(slot);
        String selected = c.cosmetics.get(slot.name());
        int listTop = top + 37;
        int areaW = rw - 7;
        int areaH = bottom - listTop;
        int cols = Math.max(3, Math.min(5, areaW / 80));
        int rows = Math.max(2, Math.min(3, areaH / 68));
        int cw = areaW / cols;
        int ch = areaH / rows;
        int totalRows = (items.size() + cols - 1) / cols;
        maxScroll = Math.max(0, totalRows - rows);
        scroll = Math.max(0, Math.min(scroll, maxScroll));
        for (int i = scroll * cols; i < Math.min(items.size(), (scroll + rows) * cols); i++) {
            Cosmetic item = items.get(i);
            int cx = rx + i % cols * cw;
            int cy = listTop + (i / cols - scroll) * ch;
            int w = cw - 4, h = ch - 4;
            boolean active = item == null ? selected == null : item.id().equals(selected);
            boolean hover = over(mouseX, mouseY, cx, cy, w, h);
            Rarity rarity = item == null ? null : Rarity.of(item);
            int border = active ? 0xFFFFFFFF : rarity == null ? 0xFF3A3646 : rarity.border;
            Ice.round(ctx, cx, cy, w, h, 6, hover ? 0xFF2A2636 : 0xFF17141F,
                    rarity == null ? 0xFF121018 : rarity.glow, border);
            if (rarity == Rarity.GOLD) sparkles(ctx, cx, cy, w, h, item.id().hashCode());
            if (hover) hovered = item;
            String name = item == null ? "Nichts" : item.name();
            if (item == null) {
                ctx.getMatrices().pushMatrix();
                ctx.getMatrices().translate(cx + w / 2f, cy + h / 2f - 12);
                ctx.getMatrices().scale(2.5f, 2.5f);
                ctx.drawCenteredTextWithShadow(textRenderer, "✕", 0, -4, 0xFFB8B2C8);
                ctx.getMatrices().popMatrix();
            } else {
                ctx.enableScissor(cx + 2, cy + 2, cx + w - 2, cy + h - 12);
                Mannequin.item(ctx, cx + 3, cy + 3, cx + w - 3, cy + h - 12, item, hover);
                ctx.disableScissor();
            }
            // lange Namen verkleinern statt abschneiden
            float small = Math.min(1f, (w - 4f) / textRenderer.getWidth(name));
            ctx.getMatrices().pushMatrix();
            ctx.getMatrices().translate(cx + w / 2f, cy + h - 10);
            ctx.getMatrices().scale(small, small);
            ctx.drawCenteredTextWithShadow(textRenderer, name, 0, 0, active ? 0xFFFFFFFF : rarity == null ? 0xFFD8D4E4 : rarity.border);
            ctx.getMatrices().popMatrix();
            if (active && item != null) badge(ctx, cx + w - 13, cy + 3);
            areas.add(new Area(cx, cy, w, h, () -> wear(item), null));
        }
        if (maxScroll > 0) {
            int bar = Math.max(12, areaH * rows / totalRows);
            int barY = listTop + (areaH - bar) * scroll / maxScroll;
            ctx.fill(rx + rw - 3, listTop, rx + rw - 1, bottom, 0x40FFFFFF);
            ctx.fill(rx + rw - 3, barY, rx + rw - 1, barY + bar, PURPLE);
        }
    }

    /** Grüner Haken für "ausgewählt". */
    private void badge(DrawContext ctx, int x, int y) {
        Ice.round(ctx, x, y, 10, 10, 5, 0xFF35D070, 0xFF1C9A4C, 0xFFFFFFFF);
        ctx.fill(x + 2, y + 5, x + 4, y + 7, 0xFFFFFFFF);
        ctx.fill(x + 4, y + 6, x + 5, y + 8, 0xFFFFFFFF);
        ctx.fill(x + 5, y + 4, x + 6, y + 6, 0xFFFFFFFF);
        ctx.fill(x + 6, y + 3, x + 8, y + 5, 0xFFFFFFFF);
    }

    /** Funkeln auf den Gold-Karten. */
    private static void sparkles(DrawContext ctx, int x, int y, int w, int h, int seed) {
        double t = System.currentTimeMillis() % 3_600_000L / 500.0;
        Random r = new Random(seed);
        for (int i = 0; i < 3; i++) {
            int sx = x + 7 + r.nextInt(Math.max(1, w - 14));
            int sy = y + 7 + r.nextInt(Math.max(1, h - 24));
            double blink = Math.sin(t + i * 2.1 + r.nextFloat() * 6);
            if (blink > 0.55) Snow.star(ctx, sx, sy, blink > 0.85 ? 3 : 2, 0xFFFFF0B0);
        }
    }

    private void tooltip(DrawContext ctx, int mouseX, int mouseY, Cosmetic item) {
        Rarity rarity = Rarity.of(item);
        boolean worn = item.id().equals(FreezeBeds.config.cosmetics.get(item.slot().name()));
        String second = rarity.label + " · " + item.slot().label;
        String third = worn ? "Angezogen" : "Klick zum Anziehen";
        int w = Math.max(textRenderer.getWidth(item.name()),
                Math.max(textRenderer.getWidth(second), textRenderer.getWidth(third))) + 14;
        int x = Math.min(mouseX + 10, width - w - 4);
        int y = Math.min(mouseY + 8, height - 40);
        Ice.round(ctx, x, y, w, 36, 6, 0xFF1C1828, 0xFF0E0C16, rarity.border);
        ctx.drawTextWithShadow(textRenderer, item.name(), x + 7, y + 4, 0xFFFFFFFF);
        ctx.drawTextWithShadow(textRenderer, second, x + 7, y + 15, rarity.border);
        ctx.drawTextWithShadow(textRenderer, third, x + 7, y + 25, 0xFF8E889C);
    }

    private void darkButton(DrawContext ctx, int mouseX, int mouseY, int x, int y, int w, int h, String text,
                            boolean active, Runnable left, Runnable right) {
        boolean hover = over(mouseX, mouseY, x, y, w, h);
        Ice.round(ctx, x, y, w, h, 5, active ? 0xFF4A4458 : hover ? 0xFF38324A : 0xFF25212F,
                active ? 0xFF2C2838 : 0xFF17141F, active ? 0xFFE8E4F8 : hover ? PURPLE : 0xFF3A3646);
        float small = Math.min(1f, (w - 4f) / textRenderer.getWidth(text));
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(x + w / 2f, y + h / 2f);
        ctx.getMatrices().scale(small, small);
        ctx.drawCenteredTextWithShadow(textRenderer, text, 0, -4, active || hover ? 0xFFFFFFFF : 0xFFB8B2C8);
        ctx.getMatrices().popMatrix();
        areas.add(new Area(x, y, w, h, left, right));
    }

    private static void saveOutfit(int n) {
        Config c = FreezeBeds.config;
        while (c.outfits.size() <= n) c.outfits.add(new HashMap<>());
        c.outfits.set(n, new HashMap<>(c.cosmetics));
        c.save();
    }

    private static void randomOutfit() {
        Config c = FreezeBeds.config;
        Random random = new Random();
        c.cosmetics.clear();
        for (Cosmetic.Slot s : Cosmetic.Slot.values()) {
            // Gesicht, Körper und Aura nur manchmal
            boolean extra = s == Cosmetic.Slot.FACE || s == Cosmetic.Slot.NECK || s == Cosmetic.Slot.AURA;
            if (extra && random.nextBoolean()) continue;
            List<Cosmetic> items = Cosmetic.ALL.stream().filter(item -> item.slot() == s).toList();
            if (!items.isEmpty()) c.cosmetics.put(s.name(), items.get(random.nextInt(items.size())).id());
        }
        c.save();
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
                        hover ? age : 12f, hover),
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
            ctx.enableScissor(cx + 4, cy + 18, cx + cw - 8, cy + ch - 8);
            picture.draw(i, cx + 4, cy + 18, cx + cw - 8, cy + ch - 8, hover);
            ctx.disableScissor();
            if (active) badge(ctx, cx + cw - 17, cy + ch - 17);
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
        float knob = knobs.getOrDefault(name, on ? 1f : 0f);
        knob += Math.max(-step, Math.min(step, (on ? 1f : 0f) - knob));
        knobs.put(name, knob);
        int lift = hover ? 1 : 0;
        Ice.round(ctx, x, y - lift, w, 36, 9, hover ? 0xFF22344F : 0xFF1A2438, hover ? 0xFF17263D : 0xFF111827,
                on ? 0xFF5CC8FF : hover ? 0xFF46628A : 0xFF2A3852);
        // Symbol in eigenem Kästchen
        Ice.round(ctx, x + 6, y + 8 - lift, 21, 21, 6, on ? 0xFF2D86C4 : 0xFF273349, on ? 0xFF1A5C8E : 0xFF1C2536,
                on ? 0xFF9FE3FF : 0xFF3A4A66);
        Icons.draw(ctx, name, x + 12, y + 14 - lift, on ? 0xFFFFFFFF : 0xFF8598B4);
        ctx.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(name, w - 36), x + 32, y + 7 - lift, WHITE);
        ctx.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(info, w - 66), x + 32, y + 21 - lift,
                info.startsWith("Oft verboten") ? 0xFFFF9C7A : GREY);
        int sx = x + w - 30;
        int track = knob > 0.5f ? 0xFF35B6FF : 0xFF3A4658;
        Ice.round(ctx, sx, y + 20 - lift, 24, 11, 5, track, track, track);
        Ice.round(ctx, sx + 1 + (int) (knob * 13), y + 21 - lift, 9, 9, 4, WHITE, WHITE, WHITE);
        if (settings != null) ctx.drawTextWithShadow(textRenderer, "…", sx - 10, y + 20 - lift, 0xFF9FE3FF);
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
        if (click.button() == 0 && preview != null
                && over(click.x(), click.y(), preview[0], preview[1], preview[2], preview[3])) {
            turning = true;
            return true;
        }
        if (click.button() == 0 || click.button() == 1) {
            for (Area area : areas) {
                Runnable action = click.button() == 0 ? area.left() : area.right();
                if (action != null && area.contains(click.x(), click.y())) {
                    if (client != null) {
                        ClickableWidget.playClickSound(client.getSoundManager());
                    }
                    action.run();
                    return true;
                }
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double dx, double dy) {
        if (turning) {
            previewSpin = (previewSpin + (float) dx * 2.5f) % 360;
            return true;
        }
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
        turning = false;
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
