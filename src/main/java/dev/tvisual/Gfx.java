package dev.tvisuals;

import net.minecraft.client.gui.DrawContext;

public final class Gfx {
    private Gfx() {
    }

    /** Rectangle with cut corners (cheap "rounded" look). */
    public static void rrect(DrawContext c, int x, int y, int w, int h, int col) {
        c.fill(x + 1, y, x + w - 1, y + h, col);
        c.fill(x, y + 1, x + w, y + h - 1, col);
    }

    // {row, startCol, endCol}
    private static final int[][] HEART = {
            {0, 1, 3}, {0, 5, 7}, {1, 0, 8}, {2, 0, 8}, {3, 0, 8},
            {4, 1, 7}, {5, 2, 6}, {6, 3, 5}, {7, 4, 4}
    };

    /** 9x8 pixel heart. fill: 0 empty, 0.5 half, 1 full. */
    public static void heart(DrawContext c, int x, int y, float fill, int full, int empty) {
        for (int[] sg : HEART) {
            int row = sg[0];
            int s = sg[1];
            int e = sg[2];
            c.fill(x + s, y + row, x + e + 1, y + row + 1, empty);
            if (fill > 0f) {
                int e2 = fill >= 1f ? e : Math.min(e, 4);
                if (s <= e2) c.fill(x + s, y + row, x + e2 + 1, y + row + 1, full);
            }
        }
    }
}
