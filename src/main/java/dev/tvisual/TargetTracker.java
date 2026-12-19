package dev.tvisuals;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.EntityHitResult;

public final class TargetTracker {
    private TargetTracker() {
    }

    public static LivingEntity target;
    private static long lastActive;

    public static void init() {
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient() && entity instanceof LivingEntity le) {
                target = le;
                lastActive = System.currentTimeMillis();
            }
            return ActionResult.PASS;
        });
        ClientTickEvents.END_CLIENT_TICK.register(TargetTracker::tick);
    }

    private static void tick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null) {
            target = null;
            return;
        }
        Config c = Config.get();
        long now = System.currentTimeMillis();
        if (c.espCrosshair && mc.crosshairTarget instanceof EntityHitResult ehr
                && ehr.getEntity() instanceof LivingEntity le && le != mc.player) {
            target = le;
            lastActive = now;
        }
        if (target != null) {
            if (!target.isAlive()
                    || now - lastActive > (long) (c.espTimeout * 1000f)
                    || mc.player.distanceTo(target) > 96f) {
                target = null;
            }
        }
    }
}
