package dev.tvisuals;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

/** Hitboxes + target ESP. Everything is camera-relative, batched into two draw passes. */
public final class WorldVisuals {
    private WorldVisuals() {
    }

    private static final int SEG = 36;
    private static final float[] COS = new float[SEG + 1];
    private static final float[] SIN = new float[SEG + 1];

    static {
        for (int i = 0; i <= SEG; i++) {
            double a = Math.PI * 2.0 * i / SEG;
            COS[i] = (float) Math.cos(a);
            SIN[i] = (float) Math.sin(a);
        }
    }

    private static final int MAX = 64;
    private static final double[] BOX = new double[MAX * 6];
    private static final int[] COL = new int[MAX];

    public static void init() {
        WorldRenderEvents.AFTER_ENTITIES.register(WorldVisuals::render);
    }

    private static void render(WorldRenderContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        ClientWorld world = mc.world;
        if (world == null || mc.player == null) return;
        Config c = Config.get();
        LivingEntity target = c.espEnabled ? TargetTracker.target : null;
        if (!c.hitboxEnabled && target == null) return;

        MatrixStack ms = ctx.matrixStack();
        VertexConsumerProvider vcp = ctx.consumers();
        if (ms == null || vcp == null) return;

        Vec3d cam = ctx.camera().getPos();
        float td = mc.getRenderTickCounter().getTickDelta(false);
        double time = (System.currentTimeMillis() % 1000000L) / 1000.0;

        int n = c.hitboxEnabled ? collect(mc, world, cam, td, c, time) : 0;

        MatrixStack.Entry entry = ms.peek();
        Matrix4f mat = entry.getPositionMatrix();

        // pass 1: outlines
        if (n > 0 && c.hitboxOutline) {
            VertexConsumer lines = vcp.getBuffer(RenderLayer.getLines());
            for (int i = 0; i < n; i++) {
                outline(lines, entry, i * 6, COL[i]);
            }
        }

        // pass 2: fills + ESP
        boolean fill = n > 0 && c.hitboxFill;
        if (fill || target != null) {
            VertexConsumer q = vcp.getBuffer(RenderLayer.getLightning());
            if (fill) {
                int fa = Math.round(c.hitboxFillOpacity * 255f);
                for (int i = 0; i < n; i++) {
                    int o = i * 6;
                    fillBox(q, mat, (float) BOX[o], (float) BOX[o + 1], (float) BOX[o + 2],
                            (float) BOX[o + 3], (float) BOX[o + 4], (float) BOX[o + 5],
                            ColorUtil.withAlpha(COL[i], fa));
                }
            }
            if (target != null) {
                esp(q, mat, target, td, time, c, cam);
            }
        }
    }

    private static int collect(MinecraftClient mc, ClientWorld world, Vec3d cam, float td, Config c, double time) {
        int n = 0;
        double max2 = (double) c.hitboxRange * c.hitboxRange;
        for (Entity e : world.getEntities()) {
            if (n >= MAX) break;
            if (e == mc.player || e.isSpectator()) continue;
            if (c.hitboxTargets == 0 && !(e instanceof PlayerEntity)) continue;
            if (c.hitboxTargets == 1 && !(e instanceof LivingEntity)) continue;

            Vec3d p = e.getLerpedPos(td);
            double dx = p.x - cam.x;
            double dy = p.y - cam.y;
            double dz = p.z - cam.z;
            if (dx * dx + dy * dy + dz * dz > max2) continue;

            Box b = e.getBoundingBox();
            double ox = p.x - e.getX() - cam.x;
            double oy = p.y - e.getY() - cam.y;
            double oz = p.z - e.getZ() - cam.z;
            int o = n * 6;
            BOX[o] = b.minX + ox;
            BOX[o + 1] = b.minY + oy;
            BOX[o + 2] = b.minZ + oz;
            BOX[o + 3] = b.maxX + ox;
            BOX[o + 4] = b.maxY + oy;
            BOX[o + 5] = b.maxZ + oz;

            int col = c.hitboxColor;
            if (c.hitboxRainbow) {
                col = ColorUtil.rainbow(time * 0.3 + n * 0.07, ColorUtil.alpha(c.hitboxColor));
            }
            if (c.hitboxFlash && e instanceof LivingEntity le && le.hurtTime > 0) {
                col = ColorUtil.lerp(col, c.hitboxHitColor, Math.min(1f, le.hurtTime / 6f));
            }
            COL[n] = col;
            n++;
        }
        return n;
    }

    // ------------------------------------------------------------------ primitives

    private static void vert(VertexConsumer v, Matrix4f m, float x, float y, float z, int c) {
        v.vertex(m, x, y, z).color((c >> 16) & 255, (c >> 8) & 255, c & 255, c >>> 24);
    }

    /** Double-sided quad, so it does not matter which way culling goes. */
    private static void quad(VertexConsumer v, Matrix4f m,
                             float ax, float ay, float az, float bx, float by, float bz,
                             float cx, float cy, float cz, float dx, float dy, float dz,
                             int ca, int cb, int cc, int cd) {
        vert(v, m, ax, ay, az, ca);
        vert(v, m, bx, by, bz, cb);
        vert(v, m, cx, cy, cz, cc);
        vert(v, m, dx, dy, dz, cd);
        vert(v, m, dx, dy, dz, cd);
        vert(v, m, cx, cy, cz, cc);
        vert(v, m, bx, by, bz, cb);
        vert(v, m, ax, ay, az, ca);
    }

    private static void fillBox(VertexConsumer v, Matrix4f m,
                                float x0, float y0, float z0, float x1, float y1, float z1, int c) {
        quad(v, m, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, c, c, c, c); // bottom
        quad(v, m, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, c, c, c, c); // top
        quad(v, m, x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0, c, c, c, c); // north
        quad(v, m, x0, y0, z1, x0, y1, z1, x1, y1, z1, x1, y0, z1, c, c, c, c); // south
        quad(v, m, x0, y0, z0, x0, y1, z0, x0, y1, z1, x0, y0, z1, c, c, c, c); // west
        quad(v, m, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1, c, c, c, c); // east
    }

    private static void cube(VertexConsumer v, Matrix4f m, float x, float y, float z, float hs, int c) {
        fillBox(v, m, x - hs, y - hs, z - hs, x + hs, y + hs, z + hs, c);
    }

    private static void line(VertexConsumer v, MatrixStack.Entry en,
                             float x0, float y0, float z0, float x1, float y1, float z1, int c) {
        float dx = x1 - x0;
        float dy = y1 - y0;
        float dz = z1 - z0;
        float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1.0E-6f) return;
        dx /= len;
        dy /= len;
        dz /= len;
        Matrix4f m = en.getPositionMatrix();
        int r = (c >> 16) & 255;
        int g = (c >> 8) & 255;
        int b = c & 255;
        int a = c >>> 24;
        v.vertex(m, x0, y0, z0).color(r, g, b, a).normal(en, dx, dy, dz);
        v.vertex(m, x1, y1, z1).color(r, g, b, a).normal(en, dx, dy, dz);
    }

    private static void outline(VertexConsumer v, MatrixStack.Entry en, int o, int c) {
        float x0 = (float) BOX[o];
        float y0 = (float) BOX[o + 1];
        float z0 = (float) BOX[o + 2];
        float x1 = (float) BOX[o + 3];
        float y1 = (float) BOX[o + 4];
        float z1 = (float) BOX[o + 5];
        line(v, en, x0, y0, z0, x1, y0, z0, c);
        line(v, en, x1, y0, z0, x1, y0, z1, c);
        line(v, en, x1, y0, z1, x0, y0, z1, c);
        line(v, en, x0, y0, z1, x0, y0, z0, c);
        line(v, en, x0, y1, z0, x1, y1, z0, c);
        line(v, en, x1, y1, z0, x1, y1, z1, c);
        line(v, en, x1, y1, z1, x0, y1, z1, c);
        line(v, en, x0, y1, z1, x0, y1, z0, c);
        line(v, en, x0, y0, z0, x0, y1, z0, c);
        line(v, en, x1, y0, z0, x1, y1, z0, c);
        line(v, en, x1, y0, z1, x1, y1, z1, c);
        line(v, en, x0, y0, z1, x0, y1, z1, c);
    }

    // ------------------------------------------------------------------ ESP

    private static int espCol(Config c, double phase) {
        if (c.espRainbow) return ColorUtil.rainbow(phase, 255);
        float f = (float) (0.5 + 0.5 * Math.sin(phase * Math.PI * 2.0));
        return ColorUtil.lerp(c.espColor, c.espColor2, f);
    }

    private static void esp(VertexConsumer q, Matrix4f m, LivingEntity t, float td, double time, Config c, Vec3d cam) {
        Vec3d p = t.getLerpedPos(td);
        float cx = (float) (p.x - cam.x);
        float cy = (float) (p.y - cam.y);
        float cz = (float) (p.z - cam.z);
        float w = t.getWidth();
        float h = t.getHeight();
        float s = c.espSize;
        float r = (w * 0.5f + 0.3f) * s;
        double ts = time * c.espSpeed;
        switch (c.espStyle) {
            case 0 -> ring(q, m, c, cx, cy, cz, r, ts);
            case 1 -> scanner(q, m, c, cx, cy, cz, r, h, ts);
            case 2 -> orbit(q, m, c, cx, cy, cz, r, h, s, ts);
            case 3 -> halo(q, m, c, cx, cy, cz, h, s, ts);
            case 4 -> box(q, m, c, cx, cy, cz, w, h, s, ts);
            default -> helix(q, m, c, cx, cy, cz, r, h, s, ts);
        }
    }

    private static void annulus(VertexConsumer q, Matrix4f m, Config c, float cx, float y, float cz,
                                float ri, float ro, int ai, int ao, double ts) {
        int c0 = espCol(c, ts * 0.25);
        for (int i = 0; i < SEG; i++) {
            int c1 = espCol(c, ts * 0.25 + (i + 1) / (double) SEG);
            float x0 = COS[i];
            float z0 = SIN[i];
            float x1 = COS[i + 1];
            float z1 = SIN[i + 1];
            quad(q, m,
                    cx + x0 * ri, y, cz + z0 * ri,
                    cx + x0 * ro, y, cz + z0 * ro,
                    cx + x1 * ro, y, cz + z1 * ro,
                    cx + x1 * ri, y, cz + z1 * ri,
                    ColorUtil.withAlpha(c0, ai), ColorUtil.withAlpha(c0, ao),
                    ColorUtil.withAlpha(c1, ao), ColorUtil.withAlpha(c1, ai));
            c0 = c1;
        }
    }

    private static void band(VertexConsumer q, Matrix4f m, Config c, float cx, float cz,
                             float y0, float y1, float r, int a0, int a1, double ts) {
        int c0 = espCol(c, ts * 0.25);
        for (int i = 0; i < SEG; i++) {
            int c1 = espCol(c, ts * 0.25 + (i + 1) / (double) SEG);
            float x0 = COS[i] * r;
            float z0 = SIN[i] * r;
            float x1 = COS[i + 1] * r;
            float z1 = SIN[i + 1] * r;
            quad(q, m,
                    cx + x0, y0, cz + z0,
                    cx + x1, y0, cz + z1,
                    cx + x1, y1, cz + z1,
                    cx + x0, y1, cz + z0,
                    ColorUtil.withAlpha(c0, a0), ColorUtil.withAlpha(c1, a0),
                    ColorUtil.withAlpha(c1, a1), ColorUtil.withAlpha(c0, a1));
            c0 = c1;
        }
    }

    private static void ring(VertexConsumer q, Matrix4f m, Config c, float cx, float cy, float cz, float r, double ts) {
        float y = cy + 0.03f;
        annulus(q, m, c, cx, y, cz, Math.max(0.05f, r - 0.28f), r, 0, 230, ts);
        band(q, m, c, cx, cz, y, y + 0.22f, r, 200, 0, ts);
    }

    private static void scanner(VertexConsumer q, Matrix4f m, Config c, float cx, float cy, float cz,
                                float r, float h, double ts) {
        double ph = (ts * 0.45) % 2.0;
        boolean up = ph < 1.0;
        float k = (float) (up ? ph : 2.0 - ph);
        float y = cy + k * h;
        float y2 = up ? y - 0.55f : y + 0.55f;
        band(q, m, c, cx, cz, cy, cy + h, r, 26, 26, ts);       // faint cylinder
        band(q, m, c, cx, cz, y, y2, r, 235, 0, ts);            // moving trail
        annulus(q, m, c, cx, y, cz, Math.max(0.05f, r - 0.14f), r, 0, 255, ts); // scan line
    }

    private static void orbit(VertexConsumer q, Matrix4f m, Config c, float cx, float cy, float cz,
                              float r, float h, float s, double ts) {
        for (int k = 0; k < 3; k++) {
            for (int t = 0; t < 5; t++) {
                double ang = ts * 2.2 + k * (Math.PI * 2.0 / 3.0) - t * 0.14;
                double yy = cy + h * (0.5 + 0.4 * Math.sin(ts * 1.3 + k * 2.0 - t * 0.1));
                float x = cx + (float) Math.cos(ang) * r;
                float z = cz + (float) Math.sin(ang) * r;
                int col = ColorUtil.withAlpha(espCol(c, ts * 0.2 + k / 3.0), 255 - t * 48);
                cube(q, m, x, (float) yy, z, (0.09f - t * 0.009f) * s, col);
            }
        }
    }

    private static void halo(VertexConsumer q, Matrix4f m, Config c, float cx, float cy, float cz,
                             float h, float s, double ts) {
        float y = cy + h + 0.28f + (float) (0.05 * Math.sin(ts * 2.0));
        float rr = 0.32f * s;
        annulus(q, m, c, cx, y, cz, rr - 0.1f, rr, 0, 255, ts);
        annulus(q, m, c, cx, y, cz, rr, rr + 0.1f, 255, 0, ts);
    }

    private static void box(VertexConsumer q, Matrix4f m, Config c, float cx, float cy, float cz,
                            float w, float h, float s, double ts) {
        float e = 0.1f * s;
        float pulse = (float) (0.5 + 0.5 * Math.sin(ts * 2.0));
        int col = ColorUtil.withAlpha(espCol(c, ts * 0.2), Math.round(35f + 45f * pulse));
        float hw = w * 0.5f + e;
        fillBox(q, m, cx - hw, cy - e, cz - hw, cx + hw, cy + h + e, cz + hw, col);
    }

    private static void helix(VertexConsumer q, Matrix4f m, Config c, float cx, float cy, float cz,
                              float r, float h, float s, double ts) {
        int n = 26;
        for (int i = 0; i < n; i++) {
            float u = i / (float) n;
            double ang = ts * 2.0 + u * Math.PI * 4.0;
            float y = cy + u * h;
            for (int k = 0; k < 2; k++) {
                double a = ang + k * Math.PI;
                float x = cx + (float) Math.cos(a) * r;
                float z = cz + (float) Math.sin(a) * r;
                cube(q, m, x, y, z, 0.045f * s, espCol(c, u + ts * 0.15));
            }
        }
    }
}
