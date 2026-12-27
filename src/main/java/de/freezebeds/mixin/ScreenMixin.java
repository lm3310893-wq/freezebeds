package de.freezebeds.mixin;

import de.freezebeds.FreezeBeds;
import de.freezebeds.Snow;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Ersetzt das Panorama in Hauptmenü und Untermenüs durch eine Schneelandschaft. */
@Mixin(Screen.class)
public class ScreenMixin {
    @Shadow public int width;
    @Shadow public int height;

    @Inject(method = "renderPanoramaBackground", at = @At("HEAD"), cancellable = true)
    private void freezebeds$background(DrawContext ctx, float delta, CallbackInfo ci) {
        if (!FreezeBeds.config.snowDesign) return;
        Snow.background(ctx, width, height);
        if ((Object) this instanceof TitleScreen) {
            ctx.drawTextWithShadow(net.minecraft.client.MinecraftClient.getInstance().textRenderer,
                    "❄ Freeze Beds", 4, 4, 0xFF8FD8FF);
        }
        ci.cancel();
    }
}
