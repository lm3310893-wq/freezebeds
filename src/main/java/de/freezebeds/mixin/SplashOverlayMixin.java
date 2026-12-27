package de.freezebeds.mixin;

import de.freezebeds.Snow;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.SplashOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Schneefall auf dem Ladebildschirm. */
@Mixin(SplashOverlay.class)
public class SplashOverlayMixin {
    @Inject(method = "render", at = @At("TAIL"))
    private void freezebeds$snow(DrawContext ctx, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        de.freezebeds.Ice.icicles(ctx, 0, ctx.getScaledWindowWidth(), 0, 26, 11);
        Snow.flakes(ctx, 0, 0, ctx.getScaledWindowWidth(), ctx.getScaledWindowHeight(), 160, 200);
    }
}
