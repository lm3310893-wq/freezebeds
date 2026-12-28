package de.freezebeds.mixin;

import de.freezebeds.SkyDraw;
import net.minecraft.client.render.SkyRendering;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SkyRendering.class)
public class SkyRenderingMixin {
    // nach Sonne, Mond und Sternen: der eigene Himmel deckt alles ab
    @Inject(method = "renderCelestialBodies", at = @At("TAIL"))
    private void freezebeds$sky(CallbackInfo ci) {
        SkyDraw.render();
    }
}
