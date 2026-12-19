package dev.tvisuals;

public final class ColorUtil {
    private ColorUtil() {
    }

    public static int alpha(int c) {
        return c >>> 24;
    }

    public static int withAlpha(int c, int a) {
        return (Math.max(0, Math.min(255, a)) << 24) | (c & 0xFFFFFF);
    }

    public static int mulAlpha(int c, float m) {
        return withAlpha(c, Math.round((c >>> 24) * m));
    }

    private static int ch(int c, int shift) {
        return (c >>> shift) & 255;
    }

    public static int lerp(int c1, int c2, float t) {
        if (t < 0f) t = 0f;
        if (t > 1f) t = 1f;
        int a = Math.round(ch(c1, 24) + (ch(c2, 24) - ch(c1, 24)) * t);
        int r = Math.round(ch(c1, 16) + (ch(c2, 16) - ch(c1, 16)) * t);
        int g = Math.round(ch(c1, 8) + (ch(c2, 8) - ch(c1, 8)) * t);
        int b = Math.round(ch(c1, 0) + (ch(c2, 0) - ch(c1, 0)) * t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    /** Returns 0xRRGGBB. */
    public static int hsv(float h, float s, float v) {
        h = h - (float) Math.floor(h);
        float x = h * 6f;
        int i = (int) x;
        float f = x - i;
        float p = v * (1f - s);
        float q = v * (1f - f * s);
        float t = v * (1f - (1f - f) * s);
        float r;
        float g;
        float b;
        switch (i % 6) {
            case 0: r = v; g = t; b = p; break;
            case 1: r = q; g = v; b = p; break;
            case 2: r = p; g = v; b = t; break;
            case 3: r = p; g = q; b = v; break;
            case 4: r = t; g = p; b = v; break;
            default: r = v; g = p; b = q; break;
        }
        return (Math.round(r * 255f) << 16) | (Math.round(g * 255f) << 8) | Math.round(b * 255f);
    }

    public static float[] toHsv(int rgb) {
        float r = ((rgb >> 16) & 255) / 255f;
        float g = ((rgb >> 8) & 255) / 255f;
        float b = (rgb & 255) / 255f;
        float max = Math.max(r, Math.max(g, b));
        float min = Math.min(r, Math.min(g, b));
        float d = max - min;
        float h;
        if (d == 0f) h = 0f;
        else if (max == r) h = ((g - b) / d) % 6f;
        else if (max == g) h = (b - r) / d + 2f;
        else h = (r - g) / d + 4f;
        h /= 6f;
        if (h < 0f) h += 1f;
        return new float[]{h, max == 0f ? 0f : d / max, max};
    }

    public static int rainbow(double phase, int alpha) {
        return withAlpha(hsv((float) (phase - Math.floor(phase)), 0.7f, 1f), alpha);
    }
}
