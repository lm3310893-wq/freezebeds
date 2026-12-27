package de.freezebeds.mixin;

import net.minecraft.client.gui.screen.SplashOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.function.IntSupplier;

@Mixin(SplashOverlay.class)
public interface SplashOverlayAccessor {
    @Mutable
    @Accessor("BRAND_ARGB")
    static void freezebeds$setBrandColor(IntSupplier color) {
        throw new AssertionError();
    }
}
