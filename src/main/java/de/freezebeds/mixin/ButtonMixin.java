package de.freezebeds.mixin;

import de.freezebeds.FreezeBeds;
import de.freezebeds.Ice;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.PressableWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Alle Minecraft-Knöpfe im Eis-Look. */
@Mixin(PressableWidget.class)
public class ButtonMixin {
    @Inject(method = "drawButton", at = @At("HEAD"), cancellable = true)
    private void freezebeds$iceButton(DrawContext ctx, CallbackInfo ci) {
        if (!FreezeBeds.config.snowDesign) return;
        ClickableWidget b = (ClickableWidget) (Object) this;
        float alpha = ((ClickableWidgetAccessor) b).freezebeds$getAlpha();
        boolean hover = b.active && b.isSelected();
        int top = !b.active ? 0x2A3442 : hover ? 0x5FC4F5 : 0x2C6C9E;
        int bottom = !b.active ? 0x1A212C : hover ? 0x2477B5 : 0x123455;
        int border = !b.active ? 0x4A5666 : hover ? 0xFFFFFF : 0x9FDCFF;
        Ice.slab(ctx, b.getX(), b.getY(), b.getWidth(), b.getHeight(),
                argb(0.9f * alpha, top), argb(0.9f * alpha, bottom), argb(alpha, border));
        ci.cancel();
    }

    private static int argb(float alpha, int rgb) {
        return ((int) (alpha * 255) << 24) | rgb;
    }
}
