package dev.tvisuals;

import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;

import java.util.Locale;

/** Target HUD (panel / hearts) and the screen color filter. */
public final class HudVisuals {
    private HudVisuals() {
    }

    private static final EquipmentSlot[] SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS,
            EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND
    };

    private static LivingEntity shown;
    private static LivingEntity hpOwner;
    private static float alpha;
    private static float shownHp;

    public static void init() {
        HudRenderCallback.EVENT.register(HudVisuals::render);
    }

    private static void render(DrawContext ctx, RenderTickCounter tick) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden) return;
        Config c = Config.get();
        int sw = ctx.getScaledWindowWidth();
        int sh = ctx.getScaledWindowHeight();

        if (c.filterEnabled) {
            float desat = 1f - c.saturation;
            if (desat > 0.01f) {
                ctx.fill(0, 0, sw, sh, ColorUtil.withAlpha(0x808080, Math.round(desat * 150f)));
            }
            if (ColorUtil.alpha(c.tint) > 0) {
                ctx.fill(0, 0, sw, sh, c.tint);
            }
        }

        LivingEntity t = TargetTracker.target;
        if (c.hudEnabled && t != null) {
            shown = t;
            alpha = Math.min(1f, alpha + 0.12f);
        } else {
            alpha = Math.max(0f, alpha - 0.1f);
        }
        if (shown == null) return;
        if (alpha <= 0.05f) {
            if (alpha <= 0f) shown = null;
            return;
        }

        if (hpOwner != shown) {
            hpOwner = shown;
            shownHp = shown.getHealth();
        } else {
            shownHp += (shown.getHealth() - shownHp) * 0.2f;
        }

        TextRenderer tr = mc.textRenderer;
        float max = Math.max(1f, shown.getMaxHealth());
        float frac = Math.max(0f, Math.min(1f, shownHp / max));
        float dist = mc.player.distanceTo(shown);
        String name = shown.getName().getString();
        String distStr = String.format(Locale.ROOT, "%.1f m", dist);

        if (c.hudStyle == 1) {
            hearts(ctx, tr, c, sw, sh, name, distStr, frac);
        } else {
            panel(ctx, tr, c, sw, sh, name, distStr, frac, max);
        }
    }

    private static void panel(DrawContext ctx, TextRenderer tr, Config c, int sw, int sh,
                              String name, String distStr, float frac, float max) {
        int pw = 144;
        int ph = 40;
        int px = sw / 2 + 28 + c.hudOffX;
        int py = sh / 2 + 18 + c.hudOffY;

        Gfx.rrect(ctx, px, py, pw, ph, ColorUtil.mulAlpha(c.hudBg, alpha));
        ctx.fill(px, py + 4, px + 2, py + ph - 4, ColorUtil.mulAlpha(c.hudAccent, alpha));

        int tx = px + 8;
        if (c.hudSkin) {
            int fx = px + 8;
            int fy = py + 6;
            ctx.fill(fx - 1, fy - 1, fx + 29, fy + 29, ColorUtil.mulAlpha(0xFF000000, alpha));
            if (shown instanceof AbstractClientPlayerEntity pl) {
                PlayerSkinDrawer.draw(ctx, pl.getSkinTextures(), fx, fy, 28);
            } else {
                ctx.fill(fx, fy, fx + 28, fy + 28, ColorUtil.mulAlpha(0xFF2A2A38, alpha));
                String letter = name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase(Locale.ROOT);
                ctx.drawText(tr, letter, fx + 14 - tr.getWidth(letter) / 2, fy + 10,
                        ColorUtil.mulAlpha(0xFFFFFFFF, alpha), true);
            }
            tx = px + 42;
        }

        int right = px + pw - 6;
        int distW = tr.getWidth(distStr);
        String shownName = tr.trimToWidth(name, Math.max(10, right - tx - distW - 6));
        ctx.drawText(tr, shownName, tx, py + 6, ColorUtil.mulAlpha(0xFFFFFFFF, alpha), true);
        ctx.drawText(tr, distStr, right - distW, py + 6, ColorUtil.mulAlpha(0xFFB8B8C8, alpha), false);

        String hp = String.format(Locale.ROOT, "HP %.1f / %.1f", shownHp, max);
        ctx.drawText(tr, hp, tx, py + 17, ColorUtil.mulAlpha(0xFFD8D8E4, alpha), false);

        int bw = right - tx;
        int by = py + 29;
        ctx.fill(tx, by, tx + bw, by + 5, ColorUtil.mulAlpha(0x88000000, alpha));
        int fw = Math.round(bw * frac);
        if (fw > 0) {
            int col = ColorUtil.lerp(0xFFFF3B3B, 0xFF4CE06A, frac);
            ctx.fill(tx, by, tx + fw, by + 5, ColorUtil.mulAlpha(col, alpha));
        }

        if (c.hudItems) {
            int ix = px;
            int iy = py + ph + 3;
            for (EquipmentSlot slot : SLOTS) {
                ItemStack st = shown.getEquippedStack(slot);
                if (!st.isEmpty()) {
                    ctx.fill(ix, iy, ix + 20, iy + 20, ColorUtil.mulAlpha(c.hudBg, alpha));
                    ctx.drawItem(st, ix + 2, iy + 2);
                }
                ix += 22;
            }
        }
    }

    private static void hearts(DrawContext ctx, TextRenderer tr, Config c, int sw, int sh,
                               String name, String distStr, float frac) {
        int baseX = sw / 2 - 50 + c.hudOffX;
        int baseY = sh / 2 + 14 + c.hudOffY;
        float halves = frac * 20f;
        int full = ColorUtil.mulAlpha(0xFFE8323C, alpha);
        int empty = ColorUtil.mulAlpha(0xFF3A1A1E, alpha);
        for (int i = 0; i < 10; i++) {
            float v = halves - i * 2f;
            float f = v >= 1.5f ? 1f : (v >= 0.5f ? 0.5f : 0f);
            Gfx.heart(ctx, baseX + i * 10, baseY, f, full, empty);
        }
        String info = name + "  " + distStr;
        int w = tr.getWidth(info);
        ctx.drawText(tr, info, sw / 2 - w / 2 + c.hudOffX, baseY + 11,
                ColorUtil.mulAlpha(0xFFFFFFFF, alpha), true);
    }
}
