package de.freezebeds;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.util.ArrayDeque;
import java.util.Deque;

/** Toggle-Sprint, Keystrokes mit CPS, Rüstungsanzeige und Totem-Zähler. */
public final class PvpHud {
    private static final Deque<Long> LEFT = new ArrayDeque<>(), RIGHT = new ArrayDeque<>();
    private static boolean leftDown, rightDown, forcing;

    public static void tick(MinecraftClient mc) {
        boolean wanted = FreezeBeds.config.toggleSprint && mc.player != null
                && !mc.options.getSprintToggled().getValue();
        if (wanted && mc.currentScreen == null) {
            mc.options.sprintKey.setPressed(true);
            forcing = true;
        } else if (!wanted && forcing) {
            mc.options.sprintKey.setPressed(false);
            forcing = false;
        }
    }

    private static int cps(Deque<Long> clicks, boolean down, boolean before) {
        long now = System.currentTimeMillis();
        if (down && !before) clicks.add(now);
        while (!clicks.isEmpty() && now - clicks.peek() > 1000) clicks.poll();
        return clicks.size();
    }

    public static void render(DrawContext ctx, MinecraftClient mc) {
        Config c = FreezeBeds.config;
        int w = ctx.getScaledWindowWidth(), h = ctx.getScaledWindowHeight();

        if (c.keystrokes) {
            boolean l = mc.options.attackKey.isPressed(), r = mc.options.useKey.isPressed();
            int lc = cps(LEFT, l, leftDown), rc = cps(RIGHT, r, rightDown);
            leftDown = l;
            rightDown = r;
            int x = 6, y = h - 92;
            key(ctx, mc, x + 22, y, 20, "W", mc.options.forwardKey);
            key(ctx, mc, x, y + 22, 20, "A", mc.options.leftKey);
            key(ctx, mc, x + 22, y + 22, 20, "S", mc.options.backKey);
            key(ctx, mc, x + 44, y + 22, 20, "D", mc.options.rightKey);
            box(ctx, mc, x, y + 44, 31, "L " + lc, l);
            box(ctx, mc, x + 33, y + 44, 31, "R " + rc, r);
            key(ctx, mc, x, y + 66, 64, "—", mc.options.jumpKey);
        }

        if (c.armorHud) {
            int x = w / 2 + 96, y = h - 20;
            if (w - x < 100) y = h - 64; // schmaler Bildschirm: über die Leiste
            x = Math.min(x, w - 100);
            for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                    EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                ItemStack stack = mc.player.getEquippedStack(slot);
                if (!stack.isEmpty()) {
                    ctx.drawItem(stack, x + 4, y - 2);
                    if (stack.isDamageable()) {
                        int left = 100 * (stack.getMaxDamage() - stack.getDamage()) / stack.getMaxDamage();
                        int color = left > 50 ? 0xFF70FF80 : left > 20 ? 0xFFFFD040 : 0xFFFF5050;
                        ctx.drawCenteredTextWithShadow(mc.textRenderer, left + "%", x + 12, y - 12, color);
                    }
                }
                x += 25;
            }
        }

        if (c.totemCounter) {
            int totems = 0;
            for (int i = 0; i < mc.player.getInventory().size(); i++) {
                ItemStack stack = mc.player.getInventory().getStack(i);
                if (stack.isOf(Items.TOTEM_OF_UNDYING)) totems += stack.getCount();
            }
            int x = w / 2 - 118, y = h - 20;
            ctx.drawItem(new ItemStack(Items.TOTEM_OF_UNDYING), x, y - 2);
            ctx.drawTextWithShadow(mc.textRenderer, String.valueOf(totems), x - 10, y + 2,
                    totems > 1 ? 0xFFFFFFFF : 0xFFFF5050);
        }
    }

    private static void key(DrawContext ctx, MinecraftClient mc, int x, int y, int w, String label, KeyBinding key) {
        box(ctx, mc, x, y, w, label, key.isPressed());
    }

    private static void box(DrawContext ctx, MinecraftClient mc, int x, int y, int w, String label, boolean down) {
        Ice.round(ctx, x, y, w, 20, 5, down ? 0xE08FD8FF : 0x90081830, down ? 0xE04FB4EC : 0x90081830, 0xFF5FA8D8);
        ctx.drawCenteredTextWithShadow(mc.textRenderer, label, x + w / 2, y + 6, down ? 0xFF08203A : 0xFFE8F6FF);
    }
}
