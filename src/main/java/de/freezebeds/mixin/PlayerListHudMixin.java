package de.freezebeds.mixin;

import de.freezebeds.FreezeBeds;
import de.freezebeds.Presence;
import de.freezebeds.Snow;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.PlayerListHud;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.ScoreboardObjective;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Tab-Liste: Schneeflocke beim Namen und Schnee darüber. */
@Mixin(PlayerListHud.class)
public class PlayerListHudMixin {
    @Inject(method = "getPlayerName", at = @At("RETURN"), cancellable = true)
    private void freezebeds$snowflake(PlayerListEntry entry, CallbackInfoReturnable<Text> cir) {
        if (Presence.isUser(entry.getProfile().getId())) {
            cir.setReturnValue(Text.literal("§b❄ §r").append(cir.getReturnValue()));
        }
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void freezebeds$snow(DrawContext ctx, int width, Scoreboard scoreboard,
                                 ScoreboardObjective objective, CallbackInfo ci) {
        if (!FreezeBeds.config.snowDesign) return;
        ctx.fill(width / 2 - 100, 7, width / 2 + 100, 9, 0xFF8FD8FF);
        Snow.flakes(ctx, width / 2 - 100, 9, 200, 90, 35, 140);
    }
}
