
package dev.tvisuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.CloudRenderMode;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.GraphicsMode;
import net.minecraft.particle.ParticlesMode;
import net.minecraft.client.option.SimpleOption;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

public final class VideoTweaks {
    private VideoTweaks() {
    }

    private static boolean gammaActive;
    private static double savedGamma = 1.0;
    private static Field valueField;

    // ---------- gamma ----------
    public static void applyGamma() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null || mc.options == null) return;

        Config c = Config.get();
        SimpleOption<Double> g = mc.options.getGamma();

        if (c.gammaEnabled) {
            if (!gammaActive) {
                savedGamma = g.getValue();
                gammaActive = true;
            }
            setGamma(g, c.gammaValue);
        } else if (gammaActive) {
            setGamma(g, savedGamma);
            gammaActive = false;
        }
    }

    public static void restoreGammaOnExit() {
        MinecraftClient mc = MinecraftClient.getInstance();

        if (gammaActive && mc != null && mc.options != null) {
            setGamma(mc.options.getGamma(), savedGamma);
            gammaActive = false;
        }
    }

    private static void setGamma(SimpleOption<Double> opt, double v) {
        opt.setValue(Math.min(1.0, v));

        if (v > 1.0) {
            force(opt, v);
        }
    }

    private static void force(SimpleOption<Double> opt, double v) {
        try {
            if (valueField == null) {
                for (Field f : SimpleOption.class.getDeclaredFields()) {
                    int mod = f.getModifiers();

                    if (f.getType() == Object.class
                            && !Modifier.isFinal(mod)
                            && !Modifier.isStatic(mod)) {
                        f.setAccessible(true);
                        valueField = f;
                        break;
                    }
                }
            }

            if (valueField != null) {
                valueField.set(opt, v);
            }
        } catch (Throwable ignored) {
        }
    }

    // ---------- optimization of vanilla video options ----------
    public static void setOptimized(boolean on) {
        MinecraftClient mc = MinecraftClient.getInstance();

        if (mc == null || mc.options == null) return;

        GameOptions o = mc.options;
        Config c = Config.get();

        if (on && !c.optimized) {
            c.bView = o.getViewDistance().getValue();
            c.bSim = o.getSimulationDistance().getValue();
            c.bParticles = o.getParticles().getValue().ordinal();
            c.bClouds = o.getCloudRenderMode().getValue().ordinal();
            c.bShadows = o.getEntityShadows().getValue();
            c.bBlend = o.getBiomeBlendRadius().getValue();
            c.bGraphics = o.getGraphicsMode().getValue().ordinal();
            c.bEntDist = o.getEntityDistanceScaling().getValue().floatValue();

            o.getViewDistance().setValue(Math.min(c.bView, 8));
            o.getSimulationDistance().setValue(Math.min(c.bSim, 6));
            o.getParticles().setValue(ParticlesMode.MINIMAL);
            o.getCloudRenderMode().setValue(CloudRenderMode.OFF);
            o.getEntityShadows().setValue(false);
            o.getBiomeBlendRadius().setValue(0);
            o.getGraphicsMode().setValue(GraphicsMode.FAST);
            o.getEntityDistanceScaling().setValue(0.75);

            c.optimized = true;

        } else if (!on && c.optimized) {
            o.getViewDistance().setValue(c.bView);
            o.getSimulationDistance().setValue(c.bSim);
            o.getParticles().setValue(ParticlesMode.values()[c.bParticles]);
            o.getCloudRenderMode().setValue(CloudRenderMode.values()[c.bClouds]);
            o.getEntityShadows().setValue(c.bShadows);
            o.getBiomeBlendRadius().setValue(c.bBlend);
            o.getGraphicsMode().setValue(GraphicsMode.values()[c.bGraphics]);
            o.getEntityDistanceScaling().setValue((double) c.bEntDist);

            c.optimized = false;
        }
    }
}
