package de.freezebeds.mixin;

import de.freezebeds.FreezeBeds;
import de.freezebeds.Ice;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Ersetzt das Panorama in Hauptmenü und Untermenüs durch die Eislandschaft. */
@Mixin(Screen.class)
public class ScreenMixin {
    @Shadow public int width;
    @Shadow public int height;

    @Inject(method = "renderPanoramaBackground", at = @At("HEAD"), cancellable = true)
    private void freezebeds$background(DrawContext ctx, float delta, CallbackInfo ci) {
        if (!FreezeBeds.config.snowDesign) return;
        Ice.scene(ctx, width, height);
        ci.cancel();
    }
}
