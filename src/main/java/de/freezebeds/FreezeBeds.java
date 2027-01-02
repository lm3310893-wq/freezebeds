package de.freezebeds;

import de.freezebeds.mixin.SplashOverlayAccessor;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class FreezeBeds implements ClientModInitializer {
    public static Config config;
    public static KeyBinding menuKey;

    @Override
    public void onInitializeClient() {
        config = Config.load();

        // Ladebildschirm in Eisblau statt Mojang-Rot
        SplashOverlayAccessor.freezebeds$setBrandColor(() -> 0xFF0B1F3A);

        menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.freezebeds.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT,
                KeyBinding.Category.create(Identifier.of("freezebeds", "main"))));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (menuKey.wasPressed()) {
                if (client.currentScreen == null) client.setScreen(new FreezeMenuScreen(null, false));
            }
            Presence.tick(client);
            HitColor.tick(client);
            Spotify.tick();
            PvpHud.tick(client);
            MaceSwitch.tick(client);
            SlamClicker.tick(client);
        });

        PauseExtras.register();

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            Tps.reset();
            Presence.reset();
        });

        HudElementRegistry.addLast(Identifier.of("freezebeds", "hud"), Hud::render);

        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (renderer instanceof PlayerEntityRenderer player) {
                helper.register(new CosmeticsFeature(player));
            }
        });
    }
}
