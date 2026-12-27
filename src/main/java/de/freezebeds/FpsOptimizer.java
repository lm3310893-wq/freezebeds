package de.freezebeds;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.CloudRenderMode;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.GraphicsMode;
import net.minecraft.client.option.ParticlesMode;

/** Stellt leistungshungrige Grafikoptionen herunter und merkt sich die alten Werte. */
public final class FpsOptimizer {
    public static class Backup {
        int viewDistance;
        int simulationDistance;
        GraphicsMode graphics;
        CloudRenderMode clouds;
        ParticlesMode particles;
        boolean entityShadows;
        int biomeBlend;
        double entityDistance;
        boolean vsync;
    }

    public static void set(boolean enabled) {
        GameOptions o = MinecraftClient.getInstance().options;
        Config c = FreezeBeds.config;
        if (enabled && c.backup == null) {
            Backup b = new Backup();
            b.viewDistance = o.getViewDistance().getValue();
            b.simulationDistance = o.getSimulationDistance().getValue();
            b.graphics = o.getGraphicsMode().getValue();
            b.clouds = o.getCloudRenderMode().getValue();
            b.particles = o.getParticles().getValue();
            b.entityShadows = o.getEntityShadows().getValue();
            b.biomeBlend = o.getBiomeBlendRadius().getValue();
            b.entityDistance = o.getEntityDistanceScaling().getValue();
            b.vsync = o.getEnableVsync().getValue();
            c.backup = b;

            o.getViewDistance().setValue(Math.min(b.viewDistance, 8));
            o.getSimulationDistance().setValue(Math.min(b.simulationDistance, 6));
            o.getGraphicsMode().setValue(GraphicsMode.FAST);
            o.getCloudRenderMode().setValue(CloudRenderMode.OFF);
            o.getParticles().setValue(ParticlesMode.MINIMAL);
            o.getEntityShadows().setValue(false);
            o.getBiomeBlendRadius().setValue(0);
            o.getEntityDistanceScaling().setValue(0.75);
            o.getEnableVsync().setValue(false);
        } else if (!enabled && c.backup != null) {
            Backup b = c.backup;
            o.getViewDistance().setValue(b.viewDistance);
            o.getSimulationDistance().setValue(b.simulationDistance);
            o.getGraphicsMode().setValue(b.graphics);
            o.getCloudRenderMode().setValue(b.clouds);
            o.getParticles().setValue(b.particles);
            o.getEntityShadows().setValue(b.entityShadows);
            o.getBiomeBlendRadius().setValue(b.biomeBlend);
            o.getEntityDistanceScaling().setValue(b.entityDistance);
            o.getEnableVsync().setValue(b.vsync);
            c.backup = null;
        }
        c.fpsOptimizer = enabled;
        o.write();
        c.save();
    }
}
