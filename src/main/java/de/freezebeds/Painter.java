package de.freezebeds;

import net.minecraft.client.gui.DrawContext;

/** Rechtecke zeichnen: entweder direkt oder in ein fertiges Bild (viel schneller). */
public interface Painter {
    void fill(int x1, int y1, int x2, int y2, int color);

    void fillGradient(int x1, int y1, int x2, int y2, int top, int bottom);

    static Painter screen(DrawContext ctx) {
        return new Painter() {
            public void fill(int x1, int y1, int x2, int y2, int color) {
                ctx.fill(x1, y1, x2, y2, color);
            }

            public void fillGradient(int x1, int y1, int x2, int y2, int top, int bottom) {
                ctx.fillGradient(x1, y1, x2, y2, top, bottom);
            }
        };
    }
}
