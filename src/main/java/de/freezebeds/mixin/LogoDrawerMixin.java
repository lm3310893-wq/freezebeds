package de.freezebeds.mixin;

import de.freezebeds.FreezeBeds;
import de.freezebeds.Logo;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.LogoDrawer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Ersetzt das Minecraft-Logo im Hauptmenü durch den Eis-Schriftzug. */
@Mixin(LogoDrawer.class)
public class LogoDrawerMixin {
    @Inject(method = "draw(Lnet/minecraft/client/gui/DrawContext;IFI)V", at = @At("HEAD"), cancellable = true)
    private void freezebeds$logo(DrawContext ctx, int screenWidth, float alpha, int y, CallbackInfo ci) {
        if (!FreezeBeds.config.snowDesign) return;
        Logo.draw(ctx, screenWidth / 2, y - 6, 4, alpha);
        ci.cancel();
    }
}
