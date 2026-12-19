package dev.tvisuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

public class MenuScreen extends Screen {
    private static final int W = 400;
    private static final int H = 270;
    private static final int SIDE = 96;
    private static final int ROW = 20;
    private static final int ACCENT = 0xFFB066FF;
    private static final int TEXT = 0xFFE6E6F0;

    // color picker geometry
    private static final int PW = 148;
    private static final int PH = 196;
    private static final int VW = 120;
    private static final int WR = 56;
    private static final int CELL = 2;
    private static final int[] CX = new int[(2 * WR / CELL) * (2 * WR / CELL)];
    private static final int[] CY = new int[CX.length];
    private static final float[] CH = new float[CX.length];
    private static final float[] CS = new float[CX.length];
    private static int cn = 0;

    static {
        int n = 2 * WR / CELL;
        for (int gy = 0; gy < n; gy++) {
            for (int gx = 0; gx < n; gx++) {
                double dx = (gx + 0.5) * CELL - WR;
                double dy = (gy + 0.5) * CELL - WR;
                double d = Math.sqrt(dx * dx + dy * dy);
                if (d <= WR) {
                    CX[cn] = gx * CELL;
                    CY[cn] = gy * CELL;
                    float hh = (float) (Math.atan2(dy, dx) / (2.0 * Math.PI));
                    if (hh < 0f) hh += 1f;
                    CH[cn] = hh;
                    CS[cn] = (float) (d / WR);
                    cn++;
                }
            }
        }
    }

    private final Config cfg = Config.get();
    private final String[] tabNames = {"Хитбоксы", "Таргет ESP", "Таргет HUD", "Визуалы"};
    private final List<List<Row>> tabs = new ArrayList<>();
    private int tab = 0;
    private int scroll = 0;
    private Row active;
    private Picker picker;
    private int px;
    private int py;

    public MenuScreen() {
        super(Text.literal("Target Visuals"));
        build();
    }

    // ------------------------------------------------------------------ tabs content

    private void build() {
        Config k = cfg;

        List<Row> l0 = new ArrayList<>();
        l0.add(new Toggle("Хитбоксы", () -> k.hitboxEnabled, v -> k.hitboxEnabled = v));
        l0.add(new Mode("Цели", new String[]{"Игроки", "Живые", "Все"}, () -> k.hitboxTargets, v -> k.hitboxTargets = v));
        l0.add(new Toggle("Контур", () -> k.hitboxOutline, v -> k.hitboxOutline = v));
        l0.add(new Toggle("Заливка", () -> k.hitboxFill, v -> k.hitboxFill = v));
        l0.add(new Slider("Заливка, %", 0, 1, 100, 0, () -> k.hitboxFillOpacity, v -> k.hitboxFillOpacity = (float) v));
        l0.add(new ColorRow("Цвет", () -> k.hitboxColor, v -> k.hitboxColor = v));
        l0.add(new ColorRow("Цвет при ударе", () -> k.hitboxHitColor, v -> k.hitboxHitColor = v));
        l0.add(new Toggle("Смена цвета при ударе", () -> k.hitboxFlash, v -> k.hitboxFlash = v));
        l0.add(new Toggle("Радуга", () -> k.hitboxRainbow, v -> k.hitboxRainbow = v));
        l0.add(new Slider("Дальность", 8, 128, 1, 0, () -> k.hitboxRange, v -> k.hitboxRange = (float) v));
        tabs.add(l0);

        List<Row> l1 = new ArrayList<>();
        l1.add(new Toggle("Таргет ESP", () -> k.espEnabled, v -> k.espEnabled = v));
        l1.add(new Mode("Вид", new String[]{"Кольцо", "Сканер", "Орбита", "Нимб", "Бокс", "Спираль"}, () -> k.espStyle, v -> k.espStyle = v));
        l1.add(new ColorRow("Цвет 1", () -> k.espColor, v -> k.espColor = v));
        l1.add(new ColorRow("Цвет 2", () -> k.espColor2, v -> k.espColor2 = v));
        l1.add(new Toggle("Радуга", () -> k.espRainbow, v -> k.espRainbow = v));
        l1.add(new Slider("Скорость", 0.2, 4, 1, 1, () -> k.espSpeed, v -> k.espSpeed = (float) v));
        l1.add(new Slider("Размер", 0.5, 2, 1, 1, () -> k.espSize, v -> k.espSize = (float) v));
        l1.add(new Slider("Показ после удара, с", 1, 10, 1, 0, () -> k.espTimeout, v -> k.espTimeout = (float) v));
        l1.add(new Toggle("Цель под прицелом", () -> k.espCrosshair, v -> k.espCrosshair = v));
        tabs.add(l1);

        List<Row> l2 = new ArrayList<>();
        l2.add(new Toggle("Таргет HUD", () -> k.hudEnabled, v -> k.hudEnabled = v));
        l2.add(new Mode("Вид", new String[]{"Панель", "Сердца"}, () -> k.hudStyle, v -> k.hudStyle = v));
        l2.add(new Toggle("Иконка скина", () -> k.hudSkin, v -> k.hudSkin = v));
        l2.add(new Toggle("Броня и предметы", () -> k.hudItems, v -> k.hudItems = v));
        l2.add(new Slider("Смещение X", -200, 200, 1, 0, () -> k.hudOffX, v -> k.hudOffX = (int) Math.round(v)));
        l2.add(new Slider("Смещение Y", -200, 200, 1, 0, () -> k.hudOffY, v -> k.hudOffY = (int) Math.round(v)));
        l2.add(new ColorRow("Цвет фона", () -> k.hudBg, v -> k.hudBg = v));
        l2.add(new ColorRow("Акцент", () -> k.hudAccent, v -> k.hudAccent = v));
        tabs.add(l2);

        List<Row> l3 = new ArrayList<>();
        l3.add(new Toggle("Гамма", () -> k.gammaEnabled, v -> {
            k.gammaEnabled = v;
            VideoTweaks.applyGamma();
        }));
        l3.add(new Slider("Значение гаммы", 0.5, 15, 1, 1, () -> k.gammaValue, v -> {
            k.gammaValue = (float) v;
            VideoTweaks.applyGamma();
        }));
        l3.add(new Toggle("Цветокоррекция", () -> k.filterEnabled, v -> k.filterEnabled = v));
        l3.add(new Slider("Насыщенность, %", 0, 1, 100, 0, () -> k.saturation, v -> k.saturation = (float) v));
        l3.add(new ColorRow("Тонировка (альфа = сила)", () -> k.tint, v -> k.tint = v));
        l3.add(new Toggle("Оптимизация видео", () -> k.optimized, v -> VideoTweaks.setOptimized(v)));
        tabs.add(l3);
    }

    // ------------------------------------------------------------------ rows

    private abstract class Row {
        final String label;
        int x;
        int y;
        int w;

        Row(String label) {
            this.label = label;
        }

        abstract void draw(DrawContext c, TextRenderer tr);

        boolean click(int mx, int my, int btn) {
            return false;
        }

        void drag(int mx) {
        }

        boolean hit(int mx, int my) {
            return mx >= x && mx < x + w && my >= y && my < y + ROW;
        }
    }

    private final class Toggle extends Row {
        final BooleanSupplier get;
        final Consumer<Boolean> set;

        Toggle(String label, BooleanSupplier get, Consumer<Boolean> set) {
            super(label);
            this.get = get;
            this.set = set;
        }

        @Override
        void draw(DrawContext c, TextRenderer tr) {
            c.drawText(tr, label, x + 6, y + 6, TEXT, false);
            boolean on = get.getAsBoolean();
            int bx = x + w - 32;
            int by = y + 5;
            Gfx.rrect(c, bx, by, 26, 10, on ? ACCENT : 0xFF33333F);
            int kx = on ? bx + 16 : bx + 2;
            Gfx.rrect(c, kx, by + 2, 8, 6, 0xFFFFFFFF);
        }

        @Override
        boolean click(int mx, int my, int btn) {
            set.accept(!get.getAsBoolean());
            return true;
        }
    }

    private final class Slider extends Row {
        final DoubleSupplier get;
        final DoubleConsumer set;
        final double min;
        final double max;
        final double mul;
        final int dec;
        int tx;
        int tw;

        Slider(String label, double min, double max, double mul, int dec, DoubleSupplier get, DoubleConsumer set) {
            super(label);
            this.min = min;
            this.max = max;
            this.mul = mul;
            this.dec = dec;
            this.get = get;
            this.set = set;
        }

        @Override
        void draw(DrawContext c, TextRenderer tr) {
            c.drawText(tr, label, x + 6, y + 6, TEXT, false);
            tx = x + (int) (w * 0.50);
            tw = w - (int) (w * 0.50) - 46;
            double v = get.getAsDouble();
            float t = (float) ((v - min) / (max - min));
            if (t < 0f) t = 0f;
            if (t > 1f) t = 1f;
            c.fill(tx, y + 9, tx + tw, y + 11, 0xFF33333F);
            c.fill(tx, y + 9, tx + (int) (tw * t), y + 11, ACCENT);
            Gfx.rrect(c, tx + (int) (tw * t) - 3, y + 6, 6, 8, 0xFFFFFFFF);
            String s = dec == 0 ? String.valueOf(Math.round(v * mul))
                    : String.format(Locale.ROOT, "%." + dec + "f", v * mul);
            c.drawText(tr, s, tx + tw + 8, y + 6, 0xFFB8B8C8, false);
        }

        @Override
        boolean click(int mx, int my, int btn) {
            if (mx >= tx - 4 && mx <= tx + tw + 4) {
                active = this;
                drag(mx);
                return true;
            }
            return false;
        }

        @Override
        void drag(int mx) {
            double t = Math.max(0.0, Math.min(1.0, (mx - tx) / (double) tw));
            set.accept(min + t * (max - min));
        }
    }

    private final class Mode extends Row {
        final String[] names;
        final IntSupplier get;
        final IntConsumer set;

        Mode(String label, String[] names, IntSupplier get, IntConsumer set) {
            super(label);
            this.names = names;
            this.get = get;
            this.set = set;
        }

        @Override
        void draw(DrawContext c, TextRenderer tr) {
            c.drawText(tr, label, x + 6, y + 6, TEXT, false);
            int bw = 100;
            int bx = x + w - bw - 4;
            Gfx.rrect(c, bx, y + 3, bw, 14, 0xFF2A2A38);
            int i = Math.max(0, Math.min(names.length - 1, get.getAsInt()));
            String s = names[i];
            c.drawText(tr, s, bx + (bw - tr.getWidth(s)) / 2, y + 6, 0xFFFFFFFF, false);
        }

        @Override
        boolean click(int mx, int my, int btn) {
            int n = names.length;
            int i = get.getAsInt();
            i = btn == 1 ? (i + n - 1) % n : (i + 1) % n;
            set.accept(i);
            return true;
        }
    }

    private final class ColorRow extends Row {
        final IntSupplier get;
        final IntConsumer set;

        ColorRow(String label, IntSupplier get, IntConsumer set) {
            super(label);
            this.get = get;
            this.set = set;
        }

        @Override
        void draw(DrawContext c, TextRenderer tr) {
            c.drawText(tr, label, x + 6, y + 6, TEXT, false);
            int bx = x + w - 42;
            Gfx.rrect(c, bx, y + 3, 38, 14, 0xFF55556A);
            c.fill(bx + 2, y + 5, bx + 36, y + 15, 0xFF000000 | (get.getAsInt() & 0xFFFFFF));
        }

        @Override
        boolean click(int mx, int my, int btn) {
            picker = new Picker(get, set);
            return true;
        }
    }

    // ------------------------------------------------------------------ color picker

    private final class Picker {
        final IntSupplier get;
        final IntConsumer set;
        float h;
        float s;
        float v;
        int a;
        int drag;
        int ppx;
        int ppy;
        int wcx;
        int wcy;
        int vx;
        int vy;
        int ay;
        final int[] cache = new int[cn];
        float cacheV = -1f;

        Picker(IntSupplier get, IntConsumer set) {
            this.get = get;
            this.set = set;
            int col = get.getAsInt();
            a = col >>> 24;
            float[] hsv = ColorUtil.toHsv(col & 0xFFFFFF);
            h = hsv[0];
            s = hsv[1];
            v = hsv[2];
        }

        void layout() {
            ppx = px + (W - PW) / 2;
            ppy = py + (H - PH) / 2;
            wcx = ppx + PW / 2;
            wcy = ppy + 20 + WR;
            vx = ppx + (PW - VW) / 2;
            vy = ppy + 142;
            ay = ppy + 158;
        }

        boolean inside(int mx, int my) {
            layout();
            return mx >= ppx && mx < ppx + PW && my >= ppy && my < ppy + PH;
        }

        boolean click(int mx, int my) {
            layout();
            double dx = mx - wcx;
            double dy = my - wcy;
            if (dx * dx + dy * dy <= (WR + 4) * (WR + 4)) {
                drag = 1;
            } else if (mx >= vx - 2 && mx <= vx + VW + 2 && my >= vy - 2 && my <= vy + 12) {
                drag = 2;
            } else if (mx >= vx - 2 && mx <= vx + VW + 2 && my >= ay - 2 && my <= ay + 12) {
                drag = 3;
            } else {
                return false;
            }
            update(mx, my);
            return true;
        }

        void update(int mx, int my) {
            if (drag == 1) {
                double dx = mx - wcx;
                double dy = my - wcy;
                double d = Math.sqrt(dx * dx + dy * dy);
                s = (float) Math.min(1.0, d / WR);
                if (d > 1.0) {
                    float hh = (float) (Math.atan2(dy, dx) / (2.0 * Math.PI));
                    if (hh < 0f) hh += 1f;
                    h = hh;
                }
            } else if (drag == 2) {
                v = (float) Math.max(0.0, Math.min(1.0, (mx - vx) / (double) VW));
            } else if (drag == 3) {
                a = (int) Math.round(Math.max(0.0, Math.min(1.0, (mx - vx) / (double) VW)) * 255.0);
            } else {
                return;
            }
            set.accept(ColorUtil.withAlpha(ColorUtil.hsv(h, s, v), a));
        }

        void draw(DrawContext c, TextRenderer tr) {
            layout();
            Gfx.rrect(c, ppx - 1, ppy - 1, PW + 2, PH + 2, 0xFF3A3A52);
            Gfx.rrect(c, ppx, ppy, PW, PH, 0xFF14141C);
            c.drawText(tr, "Выбор цвета", ppx + 8, ppy + 7, ACCENT, false);

            int wx = wcx - WR;
            int wy = wcy - WR;
            if (cacheV != v) {
                for (int i = 0; i < cn; i++) {
                    cache[i] = 0xFF000000 | ColorUtil.hsv(CH[i], CS[i], v);
                }
                cacheV = v;
            }
            for (int i = 0; i < cn; i++) {
                int x0 = wx + CX[i];
                int y0 = wy + CY[i];
                c.fill(x0, y0, x0 + CELL, y0 + CELL, cache[i]);
            }

            double ang = h * 2.0 * Math.PI;
            int mkx = wcx + (int) Math.round(Math.cos(ang) * s * WR);
            int mky = wcy + (int) Math.round(Math.sin(ang) * s * WR);
            int rgb = ColorUtil.hsv(h, s, v);
            c.fill(mkx - 3, mky - 3, mkx + 4, mky + 4, 0xFFFFFFFF);
            c.fill(mkx - 2, mky - 2, mkx + 3, mky + 3, 0xFF000000 | rgb);

            for (int i = 0; i < VW; i += 2) {
                c.fill(vx + i, vy, vx + i + 2, vy + 10, 0xFF000000 | ColorUtil.hsv(h, s, i / (float) VW));
                c.fill(vx + i, ay, vx + i + 2, ay + 10, ColorUtil.lerp(0xFF202028, 0xFF000000 | rgb, i / (float) VW));
            }
            int vb = vx + (int) (v * VW);
            c.fill(vb - 1, vy - 2, vb + 1, vy + 12, 0xFFFFFFFF);
            int ab = vx + (int) (a / 255f * VW);
            c.fill(ab - 1, ay - 2, ab + 1, ay + 12, 0xFFFFFFFF);

            String hex = String.format(Locale.ROOT, "#%06X  A %d%%", rgb, Math.round(a / 2.55f));
            c.drawText(tr, hex, ppx + 10, ppy + 177, 0xFFD0D0E0, false);
            c.fill(ppx + PW - 30, ppy + 174, ppx + PW - 10, ppy + 186, 0xFF000000 | rgb);
        }
    }

    // ------------------------------------------------------------------ screen

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        TextRenderer tr = MinecraftClient.getInstance().textRenderer;
        c.fill(0, 0, width, height, 0x80000000);

        px = (width - W) / 2;
        py = (height - H) / 2;
        Gfx.rrect(c, px, py, W, H, 0xF2101018);
        c.fill(px, py + 1, px + SIDE, py + H - 1, 0xF20B0B12);
        c.drawText(tr, "TARGET", px + 12, py + 10, ACCENT, true);
        c.drawText(tr, "VISUALS", px + 12, py + 21, 0xFFFFFFFF, true);

        for (int i = 0; i < tabNames.length; i++) {
            int ty = py + 40 + i * 24;
            boolean sel = i == tab;
            boolean hover = picker == null && mx >= px + 6 && mx < px + SIDE - 6 && my >= ty && my < ty + 20;
            if (sel) c.fill(px + 6, ty, px + SIDE - 6, ty + 20, 0x40B066FF);
            else if (hover) c.fill(px + 6, ty, px + SIDE - 6, ty + 20, 0x20FFFFFF);
            if (sel) c.fill(px + 6, ty, px + 8, ty + 20, ACCENT);
            c.drawText(tr, tabNames[i], px + 14, ty + 6, sel ? 0xFFFFFFFF : 0xFFA8A8BC, false);
        }
        c.drawText(tr, "RShift - закрыть", px + 8, py + H - 16, 0xFF6C6C80, false);

        List<Row> rows = tabs.get(tab);
        int cx = px + SIDE + 10;
        int cw = W - SIDE - 20;
        int top = py + 10;
        int viewH = H - 20;
        int maxScroll = Math.max(0, rows.size() * ROW - viewH);
        scroll = Math.max(0, Math.min(maxScroll, scroll));

        c.enableScissor(cx - 2, top, cx + cw + 2, top + viewH);
        for (int i = 0; i < rows.size(); i++) {
            Row r = rows.get(i);
            r.x = cx;
            r.w = cw;
            r.y = top + i * ROW - scroll;
            if (r.y + ROW < top || r.y > top + viewH) continue;
            if ((i & 1) == 0) c.fill(r.x, r.y, r.x + r.w, r.y + ROW, 0x14FFFFFF);
            r.draw(c, tr);
        }
        c.disableScissor();

        if (picker != null) {
            c.fill(px, py, px + W, py + H, 0x90000000);
            picker.draw(c, tr);
        }
    }

    @Override
    public boolean mouseClicked(double dmx, double dmy, int button) {
        int mx = (int) dmx;
        int my = (int) dmy;
        if (picker != null) {
            if (picker.inside(mx, my)) {
                picker.click(mx, my);
            } else {
                picker = null;
            }
            return true;
        }
        for (int i = 0; i < tabNames.length; i++) {
            int ty = py + 40 + i * 24;
            if (mx >= px + 6 && mx < px + SIDE - 6 && my >= ty && my < ty + 20) {
                tab = i;
                scroll = 0;
                return true;
            }
        }
        if (my >= py + 10 && my <= py + H - 10) {
            for (Row r : tabs.get(tab)) {
                if (r.hit(mx, my) && r.click(mx, my, button)) {
                    return true;
                }
            }
        }
        return true;
    }

    @Override
    public boolean mouseDragged(double dmx, double dmy, int button, double dx, double dy) {
        if (picker != null) {
            picker.update((int) dmx, (int) dmy);
        } else if (active != null) {
            active.drag((int) dmx);
        }
        return true;
    }

    @Override
    public boolean mouseReleased(double dmx, double dmy, int button) {
        active = null;
        if (picker != null) picker.drag = 0;
        return true;
    }

    @Override
    public boolean mouseScrolled(double dmx, double dmy, double horizontal, double vertical) {
        if (picker == null) {
            scroll -= (int) Math.round(vertical * ROW);
            if (scroll < 0) scroll = 0;
        }
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            if (picker != null) {
                picker = null;
            } else {
                closeMenu();
            }
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            closeMenu();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private void closeMenu() {
        Config.save();
        MinecraftClient.getInstance().setScreen(null);
    }
}
