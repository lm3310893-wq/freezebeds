package de.freezebeds;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** Das Right-Shift-Menü. */
public class FreezeMenuScreen extends Screen {
    public FreezeMenuScreen() {
        super(Text.literal("❄ Freeze Beds ❄"));
    }

    @Override
    protected void init() {
        Config c = FreezeBeds.config;
        int left = width / 2 - 155;
        int right = width / 2 + 5;
        int top = 40;

        toggle(left, top, "FPS-Optimizer", () -> c.fpsOptimizer, FpsOptimizer::set);
        toggle(left, top + 24, "FPS-Anzeige", () -> c.showFps, v -> c.showFps = v);
        toggle(left, top + 48, "Koordinaten", () -> c.showCoords, v -> c.showCoords = v);
        toggle(left, top + 72, "Ping", () -> c.showPing, v -> c.showPing = v);
        toggle(left, top + 96, "Server-TPS", () -> c.showTps, v -> c.showTps = v);
        toggle(left, top + 120, "Schnee-Design", () -> c.snowDesign, v -> c.snowDesign = v);

        int y = top;
        for (Cosmetic.Slot slot : Cosmetic.Slot.values()) {
            addDrawableChild(ButtonWidget.builder(label(slot), button -> {
                cycle(slot);
                button.setMessage(label(slot));
            }).dimensions(right, y, 150, 20).build());
            y += 24;
        }

        addDrawableChild(ButtonWidget.builder(Text.literal("Fertig"), b -> close())
                .dimensions(width / 2 - 75, top + 152, 150, 20).build());
    }

    private void toggle(int x, int y, String name, BooleanSupplier get, Consumer<Boolean> set) {
        addDrawableChild(ButtonWidget.builder(state(name, get.getAsBoolean()), button -> {
            set.accept(!get.getAsBoolean());
            FreezeBeds.config.save();
            button.setMessage(state(name, get.getAsBoolean()));
        }).dimensions(x, y, 150, 20).build());
    }

    private static Text state(String name, boolean on) {
        return Text.literal(name + ": " + (on ? "§aAN" : "§cAUS"));
    }

    private static Text label(Cosmetic.Slot slot) {
        Cosmetic c = Cosmetic.byId(FreezeBeds.config.cosmetics.get(slot.name()));
        return Text.literal(slot.label + ": " + (c == null ? "§7keins" : "§b" + c.name()));
    }

    private static void cycle(Cosmetic.Slot slot) {
        var options = Cosmetic.ALL.stream().filter(c -> c.slot() == slot).toList();
        Cosmetic current = Cosmetic.byId(FreezeBeds.config.cosmetics.get(slot.name()));
        int next = current == null ? 0 : options.indexOf(current) + 1;
        if (next >= options.size()) FreezeBeds.config.cosmetics.remove(slot.name());
        else FreezeBeds.config.cosmetics.put(slot.name(), options.get(next).id());
        FreezeBeds.config.save();
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawCenteredTextWithShadow(textRenderer, title, width / 2, 18, 0xFF8FD8FF);
        ctx.drawCenteredTextWithShadow(textRenderer,
                Text.literal("Cosmetics sind gratis. Ansehen: F5 drücken."), width / 2, 222, 0xFFB0C8E0);
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fillGradient(0, 0, width, height, 0xC0050D24, 0xC02B5C8A);
        Snow.flakes(ctx, 0, 0, width, height, 70, 150);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
